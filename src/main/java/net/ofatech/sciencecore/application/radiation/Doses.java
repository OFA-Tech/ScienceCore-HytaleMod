package net.ofatech.sciencecore.application.radiation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.ofatech.controlcore.domain.model.text.Text;
import net.ofatech.sciencecore.domain.event.RadiationCleared;
import net.ofatech.sciencecore.domain.event.RadiationTreated;
import net.ofatech.sciencecore.domain.guard.Guard;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.PlayerInfo;
import net.ofatech.sciencecore.domain.model.radiation.Dose;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.ports.event.EventPublisher;
import net.ofatech.sciencecore.domain.ports.game.ChangeHistory;
import net.ofatech.sciencecore.domain.ports.game.Permissions;
import net.ofatech.sciencecore.domain.ports.game.Players;
import net.ofatech.sciencecore.domain.ports.system.Log;
import net.ofatech.sciencecore.domain.result.Error;
import net.ofatech.sciencecore.domain.result.Result;

/** Reads and changes doses for a player, the console or a mod, with their rights. Empty means the console or a mod. */
public final class Doses {

    /** Gy. */
    static final double MOST_QUICK = 1000;

    private final RadiationService radiation;
    private final Harm harm;
    private final Players players;
    private final Permissions permissions;
    private final ChangeHistory history;
    private final EventPublisher publisher;
    private final Log log;

    public Doses(
            RadiationService radiation,
            Harm harm,
            Players players,
            Permissions permissions,
            ChangeHistory history,
            EventPublisher publisher,
            Log log) {
        this.radiation = radiation;
        this.harm = harm;
        this.players = players;
        this.permissions = permissions;
        this.history = history;
        this.publisher = publisher;
        this.log = log;
    }

    public boolean mayChange(Optional<PlayerId> who) {
        return who.isEmpty() || permissions.hasOwn(who.get(), "admin");
    }

    public Result<Dose> dose(PlayerId player, Optional<PlayerId> who) {
        if (!who.equals(Optional.of(player)) && !mayChange(who)) {
            return Result.failure(forbidden());
        }
        return online(player).map(found -> radiation.dose(player));
    }

    public Result<Healing> healing(PlayerId player, Optional<PlayerId> who) {
        return dose(player, who).map(dose -> healing(player));
    }

    public Result<Boolean> onHold(PlayerId player, Optional<PlayerId> who) {
        return dose(player, who).map(dose -> radiation.onHold(player));
    }

    Healing healing(PlayerId player) {
        return radiation.healing(player);
    }

    RadiationService.Adding adding(PlayerId player) {
        return radiation.adding(player);
    }

    public Optional<Double> placeRate(PlayerId player) {
        return radiation.placeRate(player);
    }

    public Result<Void> add(String modId, PlayerId player, double gray, Optional<PlayerId> who) {
        Guard.notBlank(modId, "modId");
        return allowed(player, who, gray > 0 && gray <= MOST_QUICK, MOST_QUICK).map(found -> {
            radiation.add(player, gray);
            log.debug(modId + " gave " + found.name() + " " + number(gray) + " Gy");
            return null;
        });
    }

    public Result<Void> add(
            String modId, PlayerId player, double gray, Optional<PlayerId> owner, Optional<PlayerId> who) {
        Guard.notBlank(modId, "modId");
        return allowed(player, who, gray > 0 && gray <= MOST_QUICK, MOST_QUICK).flatMap(found -> {
            if (!harm.allows(player, owner)) {
                return Result.failure(Error.forbidden(
                        "Radiation.Protected",
                        Text.key(
                                "sciencecore.errors.radiation.protected",
                                "No dose was given. This server protects that player from it.")));
            }
            radiation.add(player, gray);
            String cause = owner.map(id -> players.find(id)
                            .map(PlayerInfo::name)
                            .orElse(id.value().toString()))
                    .orElse("unknown");
            log.debug(modId + " gave " + found.name() + " " + number(gray) + " Gy, caused by " + cause);
            return Result.success();
        });
    }

    public Result<Void> treat(String modId, PlayerId player, int medicines, Optional<PlayerId> who) {
        Guard.notBlank(modId, "modId");
        return allowed(player, who, medicines > 0, Integer.MAX_VALUE).map(found -> {
            RadiationService.Change change = radiation.change(player, dose -> dose.treated(medicines));
            log.debug(modId + " treated " + found.name() + " with " + medicines + " medicine(s)");
            if (change.before().makesSick()) {
                publisher.publish(new RadiationTreated(player));
            }
            return null;
        });
    }

    public Result<Void> setQuick(PlayerId player, double gray, Optional<PlayerId> who) {
        return allowed(player, who, gray >= 0 && gray <= MOST_QUICK, MOST_QUICK)
                .map(found -> change(found, who, dose -> dose.withQuick(gray)));
    }

    public Result<Void> setSlow(PlayerId player, double millisievert, Optional<PlayerId> who) {
        return allowed(player, who, millisievert >= 0 && millisievert <= Dose.FULL_BAR, Dose.FULL_BAR)
                .map(found -> change(found, who, dose -> dose.withBar(millisievert)));
    }

    public Result<Void> clear(PlayerId player, Optional<PlayerId> who) {
        return allowed(player, who, true, 0).map(found -> {
            change(found, who, Dose::cleared);
            publisher.publish(new RadiationCleared(player));
            return null;
        });
    }

    private Void change(PlayerInfo player, Optional<PlayerId> who, UnaryOperator<Dose> how) {
        RadiationService.Change change = radiation.change(player.id(), how);
        history.record(
                who,
                "sciencecore:dose/" + player.id().value(),
                Text.key("sciencecore.history.what.dose", "{player}: radiation dose")
                        .with("player", player.name()),
                both(change.before()),
                both(change.now()),
                "");
        return null;
    }

    private Result<PlayerInfo> allowed(PlayerId player, Optional<PlayerId> who, boolean possible, double most) {
        if (!mayChange(who)) {
            return Result.failure(forbidden());
        }
        if (!possible) {
            return Result.failure(Error.validation(
                    "Radiation.BadNumber",
                    Text.key(
                                    "sciencecore.errors.radiation.bad_number",
                                    "That number can't be used. The most is {most}.")
                            .with("most", number(most))));
        }
        return online(player);
    }

    private Result<PlayerInfo> online(PlayerId player) {
        return players.find(player)
                .map(Result::success)
                .orElseGet(() -> Result.failure(Error.notFound(
                        "Radiation.NotOnline",
                        Text.key("sciencecore.errors.radiation.not_online", "That player is not online."))));
    }

    private static Error forbidden() {
        return Error.forbidden(
                "Radiation.Forbidden",
                Text.key(
                        "sciencecore.errors.radiation.forbidden",
                        "Only admins can see other players' doses and change doses."));
    }

    private static String both(Dose dose) {
        return number(dose.quick()) + " Gy, " + number(dose.bar()) + " mSv";
    }

    static String number(double value) {
        return BigDecimal.valueOf(value)
                .setScale(3, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }
}
