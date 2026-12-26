package net.ofatech.sciencecore.application.radiation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.game.Bodies;

/** The stacks around a player that nobody carries. Each world looks at a limited number of them a second. */
public final class FoundSources {

    /** Stacks on the ground that one world looks at in a second. */
    public static final int MOST_DROPPED = 512;

    private final Map<String, Round> rounds = new ConcurrentHashMap<>();
    private final Sources sources;

    public FoundSources(Sources sources) {
        this.sources = sources;
    }

    /** What reaches the player with nothing in between, in no order. Call it once a second, during their turn. */
    List<PlacedSources.Near> near(Bodies.Body body, Bodies.Eyes eyes) {
        Round round = rounds.computeIfAbsent(eyes.world(), world -> new Round());
        List<Bodies.Dropped> dropped = body.dropped(round.share(body.player()));
        round.left -= dropped.size();
        List<PlacedSources.Near> near = new ArrayList<>();
        for (Bodies.Dropped stack : dropped) {
            sources.ofItem(stack.itemId()).ifPresent(emission -> {
                var source = new PlacedSources.Placed(stack.spot(), emission);
                double rate = emission.at(PlacedSources.distance(stack.spot(), eyes.x(), eyes.y(), eyes.z()));
                if (rate > 0) {
                    near.add(new PlacedSources.Near(source, rate));
                }
            });
        }
        return near;
    }

    /** One second of one world: it ends when a player has their second turn. Only used on that world's thread. */
    private static final class Round {

        private final Set<PlayerId> served = new HashSet<>();
        private int players = 1;
        private int left = MOST_DROPPED;

        /** An equal part of what is left, for each player who has not had their turn yet. */
        int share(PlayerId player) {
            if (served.contains(player)) {
                players = served.size();
                served.clear();
                left = MOST_DROPPED;
            }
            int waiting = Math.max(1, players - served.size());
            served.add(player);
            return left / waiting;
        }
    }
}
