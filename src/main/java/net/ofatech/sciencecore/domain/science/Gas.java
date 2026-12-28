package net.ofatech.sciencecore.domain.science;

import java.util.Map;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Pressure, volume and temperature of an ideal gas, p V = n R T, and gases in a mix. Real gases come close unless they
 * are very cold or under high pressure. Source: NASA Glenn, "Equation of State (Ideal Gas)".
 *
 * @since API 1.0.0
 */
public final class Gas {

    /**
     * The shares by volume of the four main gases in the Earth's dry air, for {@link #share}. They are rounded and add up
     * to slightly more than 1. Real air also holds water, typically about 1%. Source: NASA, "Earth Fact Sheet",
     * "Atmospheric composition (by volume, dry air)".
     */
    public static final Map<String, Double> EARTH_AIR =
            Map.of("N2", 0.7808, "O2", 0.2095, "Ar", 0.00934, "CO2", 0.00042);

    /** Published shares are rounded, so a full mix can add up to slightly more than 1. */
    private static final double MOST = 1.001;

    Gas() {}

    /**
     * @param moles mol
     * @param volume m3
     * @param temperature K
     * @return Pa
     */
    public double pressure(double moles, double volume, double temperature) {
        return moles(moles) * Constants.GAS * temperature(temperature) / volume(volume);
    }

    /**
     * @param moles mol
     * @param pressure Pa
     * @param temperature K
     * @return m3
     */
    public double volume(double moles, double pressure, double temperature) {
        return moles(moles) * Constants.GAS * temperature(temperature) / Guard.aboveZero(pressure, "pressure");
    }

    /**
     * @param moles mol
     * @param pressure Pa
     * @param volume m3
     * @return K
     */
    public double temperature(double moles, double pressure, double volume) {
        return Guard.aboveZero(pressure, "pressure") * volume(volume) / (moles(moles) * Constants.GAS);
    }

    /**
     * @param pressure Pa
     * @param volume m3
     * @param temperature K
     * @return mol
     */
    public double moles(double pressure, double volume, double temperature) {
        return Guard.aboveZero(pressure, "pressure") * volume(volume) / (Constants.GAS * temperature(temperature));
    }

    /**
     * The share of one gas in a mix. A gas that is not listed is not 0: it can be anything up to what the list leaves
     * over. Source: arithmetic, all shares together are 1.
     *
     * @param mix the known shares by gas, each from 0, together at most 1
     * @param gas the gas, written as in the mix
     * @return the least and the most it can be
     */
    public GasShare share(Map<String, Double> mix, String gas) {
        mix.forEach((name, share) -> Guard.zeroOrMore(share, "share of " + name));
        double listed = mix.values().stream().mapToDouble(Double::doubleValue).sum();
        Guard.atMost(listed, MOST, "sum of the shares");
        Double known = mix.get(gas);
        return known != null ? new GasShare(known, known) : new GasShare(0, Math.max(0, 1 - listed));
    }

    /**
     * The part of the pressure that one gas makes: p times its share by volume. It follows from p V = n R T, because all
     * gases in the mix have the same volume and temperature.
     *
     * @param pressure Pa of the whole mix
     * @param share from 0 to 1
     * @return Pa
     */
    public double partialPressure(double pressure, double share) {
        return Guard.zeroOrMore(pressure, "pressure") * Guard.atMost(Guard.zeroOrMore(share, "share"), MOST, "share");
    }

    private static double moles(double value) {
        return Guard.aboveZero(value, "moles");
    }

    private static double volume(double value) {
        return Guard.aboveZero(value, "volume");
    }

    private static double temperature(double value) {
        return Guard.aboveZero(value, "temperature");
    }
}
