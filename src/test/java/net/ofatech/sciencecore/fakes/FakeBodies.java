package net.ofatech.sciencecore.fakes;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.ofatech.sciencecore.domain.model.PlayerId;
import net.ofatech.sciencecore.domain.ports.game.Bodies;

public final class FakeBodies implements Bodies {

    private final Map<PlayerId, FakeBody> bodies = new LinkedHashMap<>();
    private Consumer<Body> turn = body -> {};
    private Consumer<PlayerId> revived = player -> {};

    public FakeBody of(PlayerId player) {
        return bodies.computeIfAbsent(player, FakeBody::new);
    }

    public void seconds(int count) {
        for (int i = 0; i < count; i++) {
            bodies.values().forEach(turn);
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

    public static final class FakeBody implements Body {

        private final PlayerId player;
        public double health = 1;
        public boolean healingStopped;
        public boolean slowed;

        FakeBody(PlayerId player) {
            this.player = player;
        }

        @Override
        public PlayerId player() {
            return player;
        }

        @Override
        public boolean dead() {
            return false;
        }

        @Override
        public boolean canBeHurt() {
            return true;
        }

        @Override
        public void takeHealth(double share, double floor) {
            health = Math.max(Math.min(health, floor), health - share);
        }

        @Override
        public void stopHealing(boolean stop) {
            healingStopped = stop;
        }

        @Override
        public void slow(boolean slow) {
            slowed = slow;
        }
    }
}
