package net.ofatech.sciencecore.domain.science;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;
import java.util.function.DoubleSupplier;
import net.ofatech.sciencecore.domain.guard.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class RadiationTest {

    private final Radiation radiation = Calculations.get().radiation();

    /** Worked out by hand: 90 (2/6)^2 = 90/9 = 10; 100 (1/2.5)^2 = 100/6.25 = 16; closer by, 50 (3/1)^2 = 450. */
    @ParameterizedTest
    @CsvSource({"90, 2, 6, 10", "100, 1, 2.5, 16", "50, 3, 1, 450"})
    void fallsWithTheSquareOfTheDistance(double rate, double measuredAt, double distance, double expected) {
        assertThat(radiation.atDistance(rate, measuredAt, distance)).isCloseTo(expected, within(1e-9));
    }

    /**
     * Carbon-14: half after 5,730 years (USGS), a quarter after 11,460 (NOAA Global Monitoring
     * Laboratory). Worked out by hand: after 30/10 = 3 half-lives 80/2/2/2 = 10; after half of one 100/sqrt(2) = 70.7107.
     */
    @ParameterizedTest
    @CsvSource({"1, 5730, 0, 1", "1, 5730, 5730, 0.5", "1, 5730, 11460, 0.25", "80, 10, 30, 10", "100, 2, 1, 70.7107"})
    void halvesWithEveryHalfLife(double amount, double halfLife, double time, double expected) {
        assertThat(radiation.left(amount, halfLife, time)).isCloseTo(expected, within(expected * 1e-6));
    }

    /**
     * Worked out by hand for lead at 1 MeV, 0.0684 cm2/g in National Bureau of Standards Circular 583: 0.0684 x 11.35 =
     * 0.77634 per cm, so ln 2 / 0.77634 = 0.89284 cm halves the rays, and twice that leaves a quarter.
     */
    @Test
    void aShieldHalvesTheRaysAtItsHalfValueThickness() {
        assertThat(radiation.behindShield(100, 0.0684, 11.35, 0.89284)).isCloseTo(50, within(1e-3));
        assertThat(radiation.behindShield(100, 0.0684, 11.35, 1.78568)).isCloseTo(25, within(1e-3));
    }

    /**
     * Worked out by hand: 1 cm of lead at 1 MeV, 0.0684 cm2/g in National Bureau of Standards Circular 583, lets through
     * e^-0.77634 = 0.46009. The same in SI units.
     */
    @Test
    void aShieldGivesTheSameInCentimetresAndInMetres() {
        assertThat(radiation.behindShield(1, 0.0684, 11.35, 1)).isCloseTo(0.46009, within(1e-5));
        assertThat(radiation.behindShield(1, 0.00684, 11_350, 0.01)).isCloseTo(0.46009, within(1e-5));
        assertThat(radiation.behindShield(7, 0.0684, 11.35, 0)).isEqualTo(7);
    }

    @Test
    void refusesWhatCannotBe() {
        refused(() -> radiation.atDistance(-1, 1, 1), "rate");
        refused(() -> radiation.atDistance(1, 0, 1), "measuredAt");
        refused(() -> radiation.atDistance(1, 1, 0), "distance");
        refused(() -> radiation.left(-1, 1, 1), "amount");
        refused(() -> radiation.left(1, 0, 1), "half-life");
        refused(() -> radiation.left(1, 1, -1), "time");
        refused(() -> radiation.behindShield(-1, 1, 1, 1), "rate");
        refused(() -> radiation.behindShield(1, 0, 1, 1), "coefficient");
        refused(() -> radiation.behindShield(1, 1, 0, 1), "density");
        refused(() -> radiation.behindShield(1, 1, 1, -1), "thickness");
        refused(() -> radiation.behindShield(1, 1, 1, Double.NaN), "thickness");
    }

    /** Worked out by hand: 299,792,458 squared is 89,875,517,873,681,764, the joules in 1 kg. */
    @Test
    void energyFromMassIsMassTimesLightSpeedSquared() {
        plainZero(() -> radiation.energyFromMass(0));
        plainZero(() -> radiation.energyFromMass(-0.0));
        answers(8.9875517873681764e16, () -> radiation.energyFromMass(1));
        // new BigDecimal(double) is the exact value of a double this small, which is not quite 1e-320
        BigDecimal tiny = new BigDecimal(1e-320).multiply(new BigDecimal("89875517873681764"));
        answers(tiny.doubleValue(), () -> radiation.energyFromMass(1e-320));
        answers(1.7975103574736353e308, () -> radiation.energyFromMass(2e291));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void energyFromMassRefusesBadMass(double bad) {
        refused(() -> radiation.energyFromMass(bad), "mass");
    }

    @Test
    void energyFromMassResultTooLargeIsRefusedWithItsName() {
        refused(() -> radiation.energyFromMass(2.001e291), "energy from mass");
        refused(() -> radiation.energyFromMass(Double.MAX_VALUE), "energy from mass");
    }

    /** 2 protons, 2 neutrons, atom 4.0026 u: missing mass 5.0447e-29 kg, worked out by hand. */
    @Test
    void missingMassOfTwoAndTwo() {
        double atomMass = Unit.ATOMIC_MASS_UNIT.toSi(4.0026);
        assertThat(radiation.missingMass(2, 2, atomMass))
                .isCloseTo(5.0447052503588e-29, within(Math.abs(5.0447052503588e-29) * 1e-9));
    }

    @Test
    void missingMassHydrogenGivesPlainZero() {
        plainZero(() -> radiation.missingMass(1, 0, Constants.PROTON_MASS + Constants.ELECTRON_MASS));
        plainZero(() -> radiation.missingMass(0, 1, Constants.NEUTRON_MASS));
    }

    @Test
    void bindingEnergyIsTheMissingMassTimesLightSpeedSquared() {
        double atomMass = Unit.ATOMIC_MASS_UNIT.toSi(4.0026);
        assertThat(radiation.bindingEnergy(2, 2, atomMass))
                .isCloseTo(4.533955e-12, within(Math.abs(4.533955e-12) * 1e-6));
        plainZero(() -> radiation.bindingEnergy(1, 0, Constants.PROTON_MASS + Constants.ELECTRON_MASS));
        plainZero(() -> radiation.bindingEnergy(0, 1, Constants.NEUTRON_MASS));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1})
    void missingMassRefusesNegativeProtons(int bad) {
        refused(() -> radiation.missingMass(bad, 1, 1), "protons");
    }

    @ParameterizedTest
    @ValueSource(ints = {-1})
    void missingMassRefusesNegativeNeutrons(int bad) {
        refused(() -> radiation.missingMass(1, bad, 1), "neutrons");
    }

    @Test
    void missingMassRefusesBothZero() {
        assertThatThrownBy(() -> radiation.missingMass(0, 0, 1))
                .isInstanceOf(DomainException.class)
                .hasMessage("protons and neutrons must not both be 0");
    }

    @Test
    void missingMassRefusesAtomHeavierThanItsParts() {
        refused(() -> radiation.missingMass(0, 1, 4e-27), "atom mass");
        refused(() -> radiation.missingMass(1, 0, 4e-27), "atom mass");
        refused(() -> radiation.missingMass(0, 1, Math.nextUp(Constants.NEUTRON_MASS)), "atom mass");
        refused(() -> radiation.bindingEnergy(0, 1, Math.nextUp(Constants.NEUTRON_MASS)), "atom mass");
    }

    @Test
    void missingMassNamesTheFirstWrongInput() {
        refused(() -> radiation.missingMass(-1, -1, Double.NaN), "protons");
        refused(() -> radiation.missingMass(0, -1, Double.NaN), "neutrons");
        refused(() -> radiation.missingMass(0, 0, Double.NaN), "protons and neutrons");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void missingMassRefusesBadAtomMass(double bad) {
        refused(() -> radiation.missingMass(1, 1, bad), "atom mass");
    }

    @Test
    void missingMassVeryLargeCountsDoNotWrapToNegative() {
        // 2,147,483,647 x (proton + electron + neutron)
        answers(7.19076387621043812e-18, () -> radiation.missingMass(Integer.MAX_VALUE, Integer.MAX_VALUE, 1e-300));
    }

    @Test
    void missingMassKeepsProtonsAndNeutronsApart() {
        // a made-up atom of 8.01 u, worked out by hand; swapped counts would give 9.152888e-29 kg
        double atomMass = Unit.ATOMIC_MASS_UNIT.toSi(8.01);
        assertThat(radiation.missingMass(3, 5, atomMass)).isCloseTo(9.431815371497e-29, within(1e-38));
        assertThat(radiation.bindingEnergy(3, 5, atomMass)).isCloseTo(8.47689291002e-12, within(1e-21));
    }

    /** The approved design's example: about 0.0304 u and 28.3 MeV. */
    @Test
    void twoAndTwoInAtomicUnits() {
        double atomMass = Unit.ATOMIC_MASS_UNIT.toSi(4.0026);
        assertThat(Unit.ATOMIC_MASS_UNIT.fromSi(radiation.missingMass(2, 2, atomMass)))
                .isCloseTo(0.0303799, within(1e-7));
        assertThat(Unit.ELECTRONVOLT.fromSi(radiation.bindingEnergy(2, 2, atomMass)))
                .isCloseTo(28.2987e6, within(100.0));
    }

    /** Precision: missingMass subtracts two close numbers, checked against BigDecimal with a stated tolerance. */
    @Test
    void missingMassPrecisionAgainstBigDecimal() {
        BigDecimal mp = new BigDecimal("1.67262192595e-27");
        BigDecimal me = new BigDecimal("9.1093837139e-31");
        BigDecimal mn = new BigDecimal("1.67492750056e-27");
        BigDecimal u = new BigDecimal("1.66053906892e-27");
        // 2 and 2, atom 4.0026 u
        BigDecimal parts22 = mp.add(me).multiply(BigDecimal.valueOf(2)).add(mn.multiply(BigDecimal.valueOf(2)));
        BigDecimal atom22 = new BigDecimal("4.0026").multiply(u);
        BigDecimal expected22 = parts22.subtract(atom22);
        assertThat(radiation.missingMass(2, 2, atom22.doubleValue()))
                .isCloseTo(expected22.doubleValue(), within(Math.abs(expected22.doubleValue()) * 1e-9));
        // one heavy made-up atom: 10 protons, 14 neutrons, atom 23 u
        BigDecimal partsHeavy = mp.add(me).multiply(BigDecimal.valueOf(10)).add(mn.multiply(BigDecimal.valueOf(14)));
        BigDecimal atomHeavy = new BigDecimal("23").multiply(u);
        BigDecimal expectedHeavy = partsHeavy.subtract(atomHeavy);
        assertThat(radiation.missingMass(10, 14, atomHeavy.doubleValue()))
                .isCloseTo(expectedHeavy.doubleValue(), within(Math.abs(expectedHeavy.doubleValue()) * 1e-9));
    }

    private static void refused(Runnable calculation, String name) {
        assertThatThrownBy(calculation::run).isInstanceOf(DomainException.class).hasMessageStartingWith(name + " must");
    }

    private static void answers(double expected, DoubleSupplier call) {
        assertThatCode(() -> assertThat(call.getAsDouble()).isCloseTo(expected, within(Math.abs(expected) * 1e-12)))
                .doesNotThrowAnyException();
    }

    private static void plainZero(DoubleSupplier call) {
        assertThatCode(() -> assertThat(Double.doubleToRawLongBits(call.getAsDouble()))
                        .isZero())
                .doesNotThrowAnyException();
    }
}
