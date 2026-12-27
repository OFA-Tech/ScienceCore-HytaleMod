package net.ofatech.sciencecore.domain.science;

import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Acidity as pH: the negative common logarithm of the effective hydrogen-ion concentration.
 * Source: U.S. Geological Survey, National Field Manual, Book 9, chapter A6, section 6.4
 * "pH", version 1.3 (2006), page 3: "{@code pH = -log10 [H], and H+ = 10-pH}", in moles per
 * liter. The page speaks of the effective concentration (activity). Our own note, not the page's:
 * that is close to the real concentration only in thin solutions.
 *
 * @since API 1.0.0
 */
public final class Acidity {

    Acidity() {}

    /**
     * Effective hydrogen-ion concentration for a pH: {@code [H] = 10^-pH} mol/L, converted
     * to the mole per cubic metre used everywhere in this library.
     *
     * @param ph below 0 and above 14 are allowed
     * @return mol/m3, above 0
     */
    public double concentration(double ph) {
        Guard.finite(ph, "ph");
        double concentration = Unit.MOLE_PER_LITRE.toSi(Math.pow(10, -ph));
        return Guard.aboveZero(concentration, "concentration");
    }

    /**
     * pH of an effective hydrogen-ion concentration: {@code pH = -log10 [H]}. A concentration
     * of 0 or less is refused: it has no pH.
     *
     * @param concentration mol/m3, above 0
     * @return pH
     */
    public double ph(double concentration) {
        Guard.aboveZero(concentration, "concentration");
        return Guard.finite(0 - Math.log10(Unit.MOLE_PER_LITRE.fromSi(concentration)), "ph");
    }
}
