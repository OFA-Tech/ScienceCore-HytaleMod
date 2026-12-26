package net.ofatech.sciencecore.domain.model.radiation;

import java.util.ArrayList;
import java.util.List;

/** The straight line from a player's eyes to the middle of a block. */
public final class BlockLine {

    private BlockLine() {}

    /** Every block the line goes through, from the eyes on, without the one the eyes are in and the source's own. */
    public static List<BlockSpot> between(double eyeX, double eyeY, double eyeZ, BlockSpot source) {
        Axis x = new Axis(eyeX, source.x());
        Axis y = new Axis(eyeY, source.y());
        Axis z = new Axis(eyeZ, source.z());
        List<BlockSpot> blocks = new ArrayList<>();
        // Counting the steps on each axis ends the walk exactly at the source, whatever the rounding.
        for (int steps = x.left + y.left + z.left; steps > 1; steps--) {
            Axis next = x.next() <= y.next() ? x : y;
            (next.next() <= z.next() ? next : z).step();
            blocks.add(new BlockSpot(source.world(), x.block, y.block, z.block));
        }
        return blocks;
    }

    private static final class Axis {

        private final double from;
        private final double length;
        private final int direction;
        private int block;
        private int left;

        Axis(double from, int to) {
            this.from = from;
            block = (int) Math.floor(from);
            length = to + 0.5 - from;
            direction = Integer.signum(to - block);
            left = Math.abs(to - block);
        }

        /** The share of the line after which it enters the next block on this axis. */
        double next() {
            return left == 0 ? Double.POSITIVE_INFINITY : ((direction > 0 ? block + 1 : block) - from) / length;
        }

        void step() {
            block += direction;
            left--;
        }
    }
}
