package net.ofatech.sciencecore.domain.model.radiation;

/** Saves up one player's small losses of health, because Hytale rounds every hit to whole points. */
public final class WholeHits {

    private static final double ROUNDING = 1e-9;

    private double saved;

    /**
     * @param health points now
     * @param most points of full health
     * @param share of full health to take
     * @param floor share of full health below which nothing more is taken; 0 can kill
     * @return whole points to take now
     */
    public int next(double health, double most, double share, double floor) {
        if (floor == 0 && share >= 1) {
            return (int) Math.ceil(health);
        }
        saved += most * share;
        int whole = (int) (saved + ROUNDING);
        saved = Math.max(0, saved - whole);
        return (int) Math.clamp(health - most * floor + ROUNDING, 0, whole);
    }
}
