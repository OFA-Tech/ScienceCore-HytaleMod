package net.ofatech.sciencecore.application.radiation;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Emission;

/**
 * One source as it reaches a player.
 *
 * @param emission what is left of it at the player, before suit and race
 * @param itemId empty if it is not known
 * @param spot empty if the player carries it. Never show it to players: it would find hidden chests
 * @param owner empty if it is not known
 */
public record Reaching(
        Emission emission, From from, String itemId, Optional<BlockSpot> spot, Optional<PlayerId> owner) {

    public enum From {
        CARRIED,
        GROUND,
        CONTAINER,
        BLOCK
    }

    /** The ones that count, strongest first. */
    static List<Reaching> strongest(Collection<Reaching> reaching) {
        return reaching.stream()
                .sorted(Comparator.comparingDouble(
                                (Reaching source) -> source.emission().grayPerHour())
                        .reversed())
                .limit(Emission.MOST_SOURCES)
                .toList();
    }

    public static List<Emission> emissions(Collection<Reaching> reaching) {
        return reaching.stream().map(Reaching::emission).toList();
    }
}
