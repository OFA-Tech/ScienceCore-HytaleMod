package net.ofatech.sciencecore.domain.model.radiation;

import java.util.Map;
import net.ofatech.sciencecore.domain.science.Calculations;

/** How much radiation one block lets through. */
public final class Shield {

    /** Game rule: for stone, soil and wood the real value is unknown. */
    public static final double FULL_BLOCK = 0.5;

    // Game rule: a block is one metre.
    private static final double BLOCK_CM = 100;

    // cm2/g for gamma rays of 1 MeV, from National Bureau of Standards Circular 583 (1957), and g/cm3.
    private static final Map<String, double[]> REAL = Map.of(
            "sciencecore:lead", new double[] {0.0684, 11.35},
            "sciencecore:iron", new double[] {0.0595, 7.874},
            "sciencecore:water", new double[] {0.0706, 1.0});

    private Shield() {}

    /** The share that one metre of a material lets through, or {@code otherwise} if we have no value for it. */
    public static double of(String materialId, double otherwise) {
        double[] known = REAL.get(materialId);
        return known == null ? otherwise : Calculations.get().radiation().behindShield(1, known[0], known[1], BLOCK_CM);
    }
}
