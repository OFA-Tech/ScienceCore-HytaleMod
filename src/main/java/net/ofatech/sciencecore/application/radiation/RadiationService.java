package net.ofatech.sciencecore.application.radiation;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import net.ofatech.sciencecore.domain.event.DomainEvent;
import net.ofatech.sciencecore.domain.event.RadiationDoseEnded;
import net.ofatech.sciencecore.domain.event.RadiationDoseStarted;
import net.ofatech.sciencecore.domain.event.RadiationStageChanged;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.model.radiation.Rules;
import net.ofatech.sciencecore.domain.model.radiation.Stage;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.event.EventPublisher;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.domain.ports.game.DoseStore;
import net.ofatech.sciencecore.domain.ports.mods.RadiationAnswers;

/** Keeps each player's dose and lets it act on their body. Worlds call it from their own threads. */
public final class RadiationService {

    /** The radiation of places. */
    public static final String COSMIC = "sciencecore:cosmic";

    private static final int SAVE_EVERY = 60;
    private static final int SAFE_AFTER_DEATH = 60;

    /** Seconds without dose before it has ended, so that nothing flickers at the edge of a source. */
    private static final int ENDS_AFTER = 10;

    private final Map<PlayerId, State> players = new ConcurrentHashMap<>();
    private final DoseStore store;
    private final RadiationSettings settings;
    private final RadiationAnswers answers;
    private final EventPublisher publisher;

    public RadiationService(
            DoseStore store, RadiationSettings settings, RadiationAnswers answers, EventPublisher publisher) {
        this.store = store;
        this.settings = settings;
        this.answers = answers;
        this.publisher = publisher;
    }

    /** Whether the player's next turn can bring dose. If not, nothing around them has to be looked at. */
    boolean takesDose(Bodies.Body body) {
        if (!settings.on() || body.dead() || !body.canBeHurt()) {
            return false;
        }
        State state = state(body.player());
        synchronized (state) {
            return state.safeSeconds == 0;
        }
    }

    /**
     * One second of one player's life.
     *
     * @param reaching what strong sources give at the player, before suit and race
     */
    public void turn(Bodies.Body body, Collection<Reaching> reaching) {
        PlayerId player = body.player();
        if (!settings.on() || body.dead()) {
            letGo(body);
            State known = players.get(player);
            if (known != null) {
                Optional<DomainEvent> dosing;
                boolean canBeHurt = body.canBeHurt();
                synchronized (known) {
                    known.canBeHurt = canBeHurt;
                    known.adding = Adding.NOTHING;
                    known.comingIn = false;
                    dosing = known.dosing(player);
                }
                dosing.ifPresent(publisher::publish);
            }
            return;
        }
        Rules rules = settings.rules();
        boolean canBeHurt = body.canBeHurt();
        State state = state(player);
        Dose before;
        Dose now;
        Optional<DomainEvent> dosing;
        synchronized (state) {
            boolean safe = state.safeSeconds > 0;
            if (safe) {
                state.safeSeconds--;
            }
            state.canBeHurt = canBeHurt;
            before = state.dose;
            boolean takesDose = canBeHurt && !safe;
            double quick = takesDose ? quickRate(player, reaching, state) : 0;
            double slow = takesDose ? slowRate(player, state) : 0;
            if (!takesDose) {
                state.adding = Adding.NOTHING;
            }
            dosing = state.dosing(player);
            now = canBeHurt ? before.after(quick, slow, rules, 1) : before.waiting(rules, 1);
            state.dose = now;
            state.comingIn = before.quick() > state.lastQuick
                    || now.quick() > before.quick()
                    || now.bar() > before.bar()
                    || now.bar() >= Dose.FULL_BAR;
            state.lastQuick = now.quick();
            if (++state.sinceSave >= SAVE_EVERY) {
                save(player, state);
            }
        }
        dosing.ifPresent(publisher::publish);
        tell(player, before, now);
        if (!canBeHurt) {
            letGo(body);
            return;
        }
        body.slow(now.stage() == Stage.FIRST_SICKNESS);
        double harm = now.harm(rules, 1);
        if (harm > 0) {
            body.takeHealth(harm, now.healthFloor(rules));
        }
    }

    public Dose dose(PlayerId player) {
        State state = state(player);
        synchronized (state) {
            return state.dose;
        }
    }

    /** How much of what heals works now: all of it while radiation is off or the player cannot be hurt. */
    public Healing healing(PlayerId player) {
        if (!settings.on()) {
            return Healing.FULL;
        }
        State state = state(player);
        synchronized (state) {
            return state.canBeHurt ? state.dose.healing() : Healing.FULL;
        }
    }

    /** Whether nothing could hurt the player in their last second, sick or not. */
    public boolean onHold(PlayerId player) {
        State state = state(player);
        synchronized (state) {
            return !state.canBeHurt;
        }
    }

    /** Whether the last second brought dose, or kept a full bar full. */
    public boolean comingIn(PlayerId player) {
        State state = state(player);
        synchronized (state) {
            return state.comingIn;
        }
    }

    /**
     * What brought dose in the last second.
     *
     * @param strong strongest first
     * @param place whether the place did
     */
    public record Adding(List<Reaching> strong, boolean place) {

        static final Adding NOTHING = new Adding(List.of(), false);
    }

    public Adding adding(PlayerId player) {
        State state = state(player);
        synchronized (state) {
            return state.adding;
        }
    }

    /** Real mSv per day where the player is, before suit and race; empty if unknown. */
    public Optional<Double> placeRate(PlayerId player) {
        return answers.place(player);
    }

    /**
     * Adds quick dose, in Gy. Does nothing while radiation is off, in the minute after a death, and for whoever could
     * not be hurt in their last second.
     */
    public void add(PlayerId player, double gray) {
        if (!settings.on()) {
            return;
        }
        State state = state(player);
        synchronized (state) {
            if (state.safeSeconds > 0 || !state.canBeHurt) {
                return;
            }
        }
        change(player, dose -> dose.plus(gray));
    }

    public void clear(PlayerId player) {
        change(player, Dose::cleared);
    }

    public void revive(PlayerId player) {
        State state = state(player);
        synchronized (state) {
            state.safeSeconds = SAFE_AFTER_DEATH;
        }
        clear(player);
    }

    public void leave(PlayerId player) {
        State state = players.remove(player);
        if (state != null) {
            boolean dosing;
            synchronized (state) {
                save(player, state);
                dosing = state.dosing;
            }
            if (dosing) {
                publisher.publish(new RadiationDoseEnded(player));
            }
        }
    }

    public void leaveAll() {
        players.keySet().forEach(this::leave);
    }

    record Change(Dose before, Dose now) {}

    Change change(PlayerId player, UnaryOperator<Dose> how) {
        State state = state(player);
        Dose before;
        Dose now;
        synchronized (state) {
            before = state.dose;
            now = how.apply(before);
            state.dose = now;
            save(player, state);
        }
        tell(player, before, now);
        return new Change(before, now);
    }

    private double quickRate(PlayerId player, Collection<Reaching> reaching, State state) {
        List<Reaching> strongest = Reaching.strongest(reaching);
        Set<String> stopped = new HashSet<>();
        double rate = 0;
        for (var kind : Emission.together(Reaching.emissions(strongest)).entrySet()) {
            double passes = passes(player, kind.getKey(), state);
            if (passes <= 0) {
                stopped.add(kind.getKey());
            }
            rate += kind.getValue() * passes;
        }
        state.adding = new Adding(
                strongest.stream()
                        .filter(source -> !stopped.contains(source.emission().kind()))
                        .toList(),
                false);
        return rate;
    }

    private double slowRate(PlayerId player, State state) {
        double place = answers.place(player).orElse(0.0);
        double rate = place == 0 ? 0 : place * passes(player, COSMIC, state);
        state.adding = new Adding(state.adding.strong(), rate > 0);
        return rate;
    }

    /** The share that a player's suit and race let through. */
    private double passes(PlayerId player, String kind, State state) {
        return (1 - answers.suit(player, kind)) * factor(player, kind, state);
    }

    /** If the mod that knows the race fails, its last good answer counts for as long as the player stays. */
    private double factor(PlayerId player, String kind, State state) {
        RadiationAnswers.Rating rating = answers.rating(player, kind);
        if (rating.factor().isPresent()) {
            state.factors.put(kind, rating.factor().get());
        } else if (!rating.failed()) {
            state.factors.remove(kind);
        }
        return state.factors.getOrDefault(kind, 1.0);
    }

    private State state(PlayerId player) {
        return players.computeIfAbsent(player, id -> new State(store.read(id).orElse(Dose.NONE)));
    }

    private void save(PlayerId player, State state) {
        state.sinceSave = 0;
        if (!state.dose.equals(state.saved)) {
            store.write(player, state.dose);
            state.saved = state.dose;
        }
    }

    /** Never called while a player's state is locked, because listeners may ask for it. */
    private void tell(PlayerId player, Dose before, Dose now) {
        if (before.stage() != now.stage()) {
            publisher.publish(new RadiationStageChanged(player, before.stage(), now.stage()));
        }
    }

    private static void letGo(Bodies.Body body) {
        body.slow(false);
    }

    private static final class State {

        private final Map<String, Double> factors = new HashMap<>();
        private Dose dose;
        private Dose saved;
        private int sinceSave;
        private int safeSeconds;
        private boolean canBeHurt = true;
        private boolean comingIn;
        private double lastQuick;
        private Adding adding = Adding.NOTHING;
        private boolean dosing;
        private int quietSeconds;

        State(Dose dose) {
            this.dose = dose;
            saved = dose;
            lastQuick = dose.quick();
        }

        /** Call it once a second. Whether a dose has just started or ended. */
        Optional<DomainEvent> dosing(PlayerId player) {
            if (!adding.equals(Adding.NOTHING)) {
                quietSeconds = 0;
                if (!dosing) {
                    dosing = true;
                    return Optional.of(new RadiationDoseStarted(player));
                }
            } else if (dosing && ++quietSeconds >= ENDS_AFTER) {
                dosing = false;
                return Optional.of(new RadiationDoseEnded(player));
            }
            return Optional.empty();
        }
    }
}
