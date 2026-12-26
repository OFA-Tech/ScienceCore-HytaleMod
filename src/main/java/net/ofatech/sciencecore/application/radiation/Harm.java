package net.ofatech.sciencecore.application.radiation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.ofatech.sciencecore.domain.model.PlayerId;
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

    public Harm(RadiationSettings settings, Worlds worlds, Claims claims, RadiationAnswers answers) {
        this.settings = settings;
        this.worlds = worlds;
        this.claims = claims;
        this.answers = answers;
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
        return worlds.isPvpOn(eyes.world())
                && claims.letHurt(victim, eyes.world(), (int) Math.floor(eyes.x()), (int) Math.floor(eyes.z()), owner)
                && answers.guardsAllow(victim, owner);
    }
}
