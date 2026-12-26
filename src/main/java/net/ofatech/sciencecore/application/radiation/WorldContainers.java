package net.ofatech.sciencecore.application.radiation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Emission;
import net.ofatech.sciencecore.domain.ports.game.Bodies;

/** What the containers near the players of one world give off. Players share it. Only used on that world's thread. */
final class WorldContainers {

    /** Containers that one world looks into in a second. The others keep their last result and go first next time. */
    static final int MOST_READ = 64;

    /** Seconds until a player's surroundings are searched again and a container is looked into again. */
    private static final int AGAIN = 5;

    private final Map<Bodies.Container, Held> known = new HashMap<>();
    private final PriorityQueue<Held> waiting = new PriorityQueue<>(Comparator.comparingLong(held -> held.due));
    private final Set<Held> radiating = new HashSet<>();
    private final Map<PlayerId, Long> searched = new HashMap<>();
    private long second;

    void nextSecond(Sources sources) {
        second++;
        searched.values().removeIf(last -> second - last > AGAIN);
        int read = 0;
        while (read < MOST_READ && !waiting.isEmpty() && waiting.peek().due <= second) {
            Held held = waiting.poll();
            if (second - held.seen > AGAIN) {
                known.remove(held.container);
                radiating.remove(held);
                continue;
            }
            read++;
            look(held, sources);
            held.due = second + AGAIN;
            waiting.add(held);
        }
    }

    private void look(Held held, Sources sources) {
        Optional<Bodies.Contents> contents = held.container.look();
        held.spot = contents.map(Bodies.Contents::spot).orElse(null);
        held.radiating =
                contents.map(inside -> strongest(sources.of(inside.stacks()))).orElse(List.of());
        if (held.radiating.isEmpty()) {
            radiating.remove(held);
        } else {
            radiating.add(held);
        }
    }

    private static List<Sources.Stack> strongest(List<Sources.Stack> stacks) {
        return stacks.stream()
                .sorted(Comparator.comparingDouble(
                                (Sources.Stack stack) -> stack.emission().grayPerHour())
                        .reversed())
                .limit(Emission.MOST_SOURCES)
                .toList();
    }

    void search(Bodies.Body body) {
        Long last = searched.get(body.player());
        if (last != null && second - last < AGAIN) {
            return;
        }
        searched.put(body.player(), second);
        for (Bodies.Container container : body.containers()) {
            Held held = known.get(container);
            if (held == null) {
                held = new Held(container, second);
                known.put(container, held);
                waiting.add(held);
            }
            held.seen = second;
        }
    }

    /** Adds every stack of the containers that reach a place most strongly. */
    void addNear(Bodies.Eyes eyes, List<PlacedSources.Near> near) {
        List<PlacedSources.Near> strongest = new ArrayList<>();
        Map<BlockSpot, Held> at = new HashMap<>();
        for (Held held : radiating) {
            Sources.Stack first = held.radiating.getFirst();
            double rate = first.emission().at(PlacedSources.distance(held.spot, eyes.x(), eyes.y(), eyes.z()));
            if (rate > 0) {
                at.put(held.spot, held);
                PlacedSources.insert(
                        strongest, new PlacedSources.Near(placed(held.spot, first), rate), Exposure.MOST_LINES);
            }
        }
        for (PlacedSources.Near container : strongest) {
            BlockSpot spot = container.source().spot();
            double distance = PlacedSources.distance(spot, eyes.x(), eyes.y(), eyes.z());
            for (Sources.Stack stack : at.get(spot).radiating) {
                near.add(new PlacedSources.Near(
                        placed(spot, stack), stack.emission().at(distance)));
            }
        }
    }

    private static PlacedSources.Placed placed(BlockSpot spot, Sources.Stack stack) {
        return new PlacedSources.Placed(
                spot, stack.emission(), Reaching.From.CONTAINER, stack.itemId(), Optional.empty());
    }

    void clear() {
        known.clear();
        waiting.clear();
        radiating.clear();
        searched.clear();
    }

    private static final class Held {

        private final Bodies.Container container;
        private BlockSpot spot;
        private List<Sources.Stack> radiating = List.of();
        private long due;
        private long seen;

        Held(Bodies.Container container, long due) {
            this.container = container;
            this.due = due;
        }
    }
}
