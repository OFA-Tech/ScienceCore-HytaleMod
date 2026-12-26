package net.ofatech.sciencecore.domain.model.radiation;

import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * One block in a world.
 *
 * @param world the world's name in Hytale
 * @param x east and west
 * @param y height
 * @param z north and south
 * @since API 1.1.0
 */
public record BlockSpot(String world, int x, int y, int z) {

    /** Checks the values. */
    public BlockSpot {
        Guard.notBlank(world, "world");
    }
}
