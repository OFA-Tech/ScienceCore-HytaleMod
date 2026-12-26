package net.ofatech.sciencecore.application.radiation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.config.RadiationSettings;
import net.ofatech.sciencecore.domain.ports.game.Bodies;
import net.ofatech.sciencecore.domain.ports.game.Worlds;

/** The stacks around a player that nobody carries. Each world looks at a limited number of them a second. */
public final class FoundSources {

    /** Stacks on the ground that one world looks at in a second. */
    public static final int MOST_DROPPED = 512;

    private final Map<String, Round> rounds = new ConcurrentHashMap<>();
    private final Sources sources;
    private final RadiationSettings settings;
    private final Worlds worlds;

    public FoundSources(Sources sources, RadiationSettings settings, Worlds worlds) {
        this.sources = sources;
        this.settings = settings;
        this.worlds = worlds;
    }

    /** What reaches the player with nothing in between, in no order. Call it once a second, during their turn. */
    List<PlacedSources.Near> near(Bodies.Body body, Bodies.Eyes eyes) {
        Round round = rounds.computeIfAbsent(eyes.world(), world -> new Round());
        if (round.begins(body.player())) {
            round.containers.nextSecond(sources);
        }
        List<Bodies.Dropped> dropped = body.dropped(round.share(body.player()));
        round.left -= dropped.size();
        List<PlacedSources.Near> near = new ArrayList<>();
        for (Bodies.Dropped stack : dropped) {
            sources.ofItem(stack.itemId()).ifPresent(emission -> {
                var source = new PlacedSources.Placed(
                        stack.spot(), emission, Reaching.From.GROUND, stack.itemId(), Optional.empty());
                double rate = emission.at(PlacedSources.distance(stack.spot(), eyes.x(), eyes.y(), eyes.z()));
                if (rate > 0) {
                    near.add(new PlacedSources.Near(source, rate));
                }
            });
        }
        if (settings.containersRadiate()) {
            round.containers.search(body);
            round.containers.addNear(eyes, near);
        } else {
            round.containers.clear();
        }
        return near;
    }

    /** Takes away what is left of an older world of the same name. */
    public void startWorld(String world) {
        rounds.remove(world);
    }

    /** Lets go of closed worlds. */
    public void dropClosed() {
        rounds.keySet().removeIf(world -> !worlds.isLoaded(world));
    }

    /** One second of one world: it ends when a player has their second turn. Only used on that world's thread. */
    private static final class Round {

        private final WorldContainers containers = new WorldContainers();
        private final Set<PlayerId> served = new HashSet<>();
        private int players = 1;
        private int left = MOST_DROPPED;

        /** Whether this turn starts the next second. */
        boolean begins(PlayerId player) {
            if (!served.contains(player)) {
                return false;
            }
            players = served.size();
            served.clear();
            left = MOST_DROPPED;
            return true;
        }

        /** An equal part of what is left, for each player who has not had their turn yet. */
        int share(PlayerId player) {
            int waiting = Math.max(1, players - served.size());
            served.add(player);
            return left / waiting;
        }
    }
}
