package net.ofatech.sciencecore.domain.model.radiation;

import java.util.function.Supplier;

/**
 * Finds what one player was healed by while the game's items and effects ran, and how much of it to take back. Health
 * that rises outside that moment, as at a respawn, is left alone.
 */
public final class HealingWatch {

    // Points of health. Game rule.
    private static final double LEAST_LEFT = 1;

    private boolean running;
    private double health;
    private double lost;

    public void before(double healthNow) {
        running = true;
        health = healthNow;
        lost = 0;
    }

    /** Health lost to a hit, which would hide a heal of the same moment. */
    public void hit(double amount) {
        lost += amount;
    }

    /** @return the health to take back now */
    public double after(double healthNow, Supplier<Healing> healing) {
        if (!running) {
            return 0;
        }
        running = false;
        double healed = healthNow - health + lost;
        if (healed <= 0) {
            return 0;
        }
        // At 0 the game would neither let the player live nor die.
        double most = Math.max(0, healthNow - Math.min(health, LEAST_LEFT));
        return Math.min(healed * (1 - healing.get().share()), most);
    }
}
