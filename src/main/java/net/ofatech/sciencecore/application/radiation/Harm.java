package net.ofatech.sciencecore.application.radiation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.SourcesHurt;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.domain.ports.game.Worlds;
import net.ofatech.sciencecore.domain.ports.mods.Claims;
import net.ofatech.sciencecore.domain.ports.mods.RadiationAnswers;

/** Whose sources may give a player a dose. */
public final class Harm {

    private final RadiationSettings settings;
    private final Worlds worlds;
    private final Claims claims;
    private final RadiationAnswers answers;

    /** Where players were in their last second. Only kept while it matters. */
    private final Map<PlayerId, Bodies.Eyes> places = new ConcurrentHashMap<>();

    public Harm(RadiationSettings settings, Worlds worlds, Claims claims, RadiationAnswers answers) {
        this.settings = settings;
        this.worlds = worlds;
        this.claims = claims;
        this.answers = answers;
    }

    /** Remembers where a player is, for a dose that comes outside their turn. Call it once a second for each player. */
    void see(Bodies.Body body) {
        if (settings.sourcesHurt() == SourcesHurt.WHERE_PVP) {
            places.put(body.player(), body.eyes());
        } else {
            forget(body.player());
        }
    }

    void forget(PlayerId player) {
        places.remove(player);
    }

    /** Whether a dose that the owner causes counts for a player where they are now. */
    boolean allows(PlayerId victim, Optional<PlayerId> owner) {
        return to(victim, places.get(victim)).test(owner);
    }

    /** Says for each owner, empty if unknown, whether their sources count. Good for one turn: it asks only once for each. */
    Predicate<Optional<PlayerId>> to(PlayerId victim, Bodies.Eyes eyes) {
        return switch (settings.sourcesHurt()) {
            case EVERYONE -> owner -> true;
            case ONLY_OWNER -> owner -> owner.equals(Optional.of(victim));
            case WHERE_PVP -> {
                Map<Optional<PlayerId>, Boolean> known = new HashMap<>();
                known.put(Optional.of(victim), true);
                yield owner -> known.computeIfAbsent(owner, whose -> allAllow(victim, eyes, whose));
            }
        };
    }

    private boolean allAllow(PlayerId victim, Bodies.Eyes eyes, Optional<PlayerId> owner) {
        // Nobody can be asked about a place that is not known, so that counts as a refusal.
        return eyes != null
                && worlds.isPvpOn(eyes.world())
                && claims.letHurt(victim, eyes.world(), (int) Math.floor(eyes.x()), (int) Math.floor(eyes.z()), owner)
                && answers.guardsAllow(victim, owner);
    }
}
