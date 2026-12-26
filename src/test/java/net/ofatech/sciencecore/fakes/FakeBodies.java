package net.ofatech.sciencecore.fakes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.model.radiation.BlockSpot;
import net.ofatech.sciencecore.domain.model.radiation.Healing;
import net.ofatech.sciencecore.domain.ports.game.Bodies;

public final class FakeBodies implements Bodies {

    private final Map<PlayerId, FakeBody> bodies = new LinkedHashMap<>();
    public final List<PlayerId> forgotten = new ArrayList<>();
    public final Set<PlayerId> failed = new HashSet<>();
    private Consumer<Body> turn = body -> {};
    private Consumer<PlayerId> revived = player -> {};
    public Function<PlayerId, Healing> healing = player -> Healing.FULL;

    public FakeBody of(PlayerId player) {
        return bodies.computeIfAbsent(player, FakeBody::new);
    }

    public void seconds(int count) {
        for (int i = 0; i < count; i++) {
            for (FakeBody body : List.copyOf(bodies.values())) {
                try {
                    turn.accept(body);
                } catch (BrokenRead e) {
                    failed.add(body.player()); // like HytaleBodies, which goes on with the next player
                }
            }
        }
    }

    public void revive(PlayerId player) {
        revived.accept(player);
    }

    @Override
    public void everySecond(Consumer<Body> listener) {
        turn = listener;
    }

    @Override
    public void onRevived(Consumer<PlayerId> listener) {
        revived = listener;
    }

    @Override
    public void weakenHealing(Function<PlayerId, Healing> healing) {
        this.healing = healing;
    }

    @Override
    public void forget(PlayerId player) {
        forgotten.add(player);
    }

    private static final class BrokenRead extends RuntimeException {

        private static final long serialVersionUID = 1;

        BrokenRead(String read) {
            super(read);
        }
    }

    public static final class FakeBody implements Body {

        private final PlayerId player;
        public List<String> carried = List.of();
        /** Nearest first. */
        public List<Dropped> dropped = List.of();

        public int droppedReads;
        public List<Container> containers = List.of();
        public int searches;
        public Eyes eyes = new Eyes("home", 0.5, 64.5, 0.5);
        public final Map<BlockSpot, Block> blocks = new HashMap<>();
        public final Set<BlockSpot> notLoaded = new HashSet<>();
        public int blockReads;
        public boolean slowed;
        public boolean dead;
        public boolean canBeHurt = true;
        public double healthTaken;
        /** The name of a read that fails, or empty. */
        public String broken = "";

        FakeBody(PlayerId player) {
            this.player = player;
        }

        private void read(String name) {
            if (broken.equals(name)) {
                throw new BrokenRead(name);
            }
        }

        @Override
        public PlayerId player() {
            return player;
        }

        @Override
        public boolean dead() {
            return dead;
        }

        @Override
        public boolean canBeHurt() {
            return canBeHurt;
        }

        @Override
        public List<String> carried() {
            return carried;
        }

        @Override
        public List<Dropped> dropped(int most) {
            List<Dropped> nearest = dropped.subList(0, Math.min(most, dropped.size()));
            droppedReads += nearest.size();
            return nearest;
        }

        @Override
        public List<Container> containers() {
            searches++;
            return containers;
        }

        @Override
        public Eyes eyes() {
            read("eyes");
            return eyes;
        }

        @Override
        public Optional<Block> block(BlockSpot spot) {
            read("block");
            blockReads++;
            return notLoaded.contains(spot)
                    ? Optional.empty()
                    : Optional.of(blocks.getOrDefault(spot, new Block("", false, "")));
        }

        @Override
        public void takeHealth(double share, double floor) {
            healthTaken += share;
        }

        @Override
        public void slow(boolean slow) {
            slowed = slow;
        }
    }
}
