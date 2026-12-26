package net.ofatech.sciencecore.domain.model.radiation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.sciencecore.domain.guard.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The numbers are those of sections 4.1, 4.2 and 5.3 of the radiation design. */
class DoseTest {

    private static final double MARS = 0.67;
    private static final double HOT_WASTE = 6;

    private float health = 100;

    @Test
    void theStagesComeInOrderAndLastAsLongAsDesigned() {
        Dose dose = Dose.NONE.withQuick(1);

        dose = pass(dose, 1);
        assertEquals(Stage.BEFORE_SICKNESS, dose.stage());
        dose = pass(dose, 30);
        assertEquals(Stage.FIRST_SICKNESS, dose.stage());
        dose = pass(dose, 120);
        assertEquals(Stage.FALSE_RECOVERY, dose.stage());
        dose = pass(dose, 600);
        assertEquals(Stage.ILLNESS, dose.stage());
        dose = pass(dose, 600);
        assertEquals(Stage.NONE, dose.stage());
        assertEquals(0, dose.quick());
        assertEquals(100, health);
    }

    @Test
    void aSmallQuickDoseFallsAwayWithoutSickness() {
        Dose dose = pass(Dose.NONE.withQuick(0.29), 60);

        assertEquals(Stage.NONE, dose.stage());
        assertEquals(0.27, dose.quick(), 1e-9);
    }

    @Test
    void belowSevenTenthsOnlyTheFirstSicknessComes() {
        Dose dose = pass(Dose.NONE.withQuick(0.69), 149);
        assertEquals(Stage.FIRST_SICKNESS, dose.stage());

        dose = pass(dose, 2);

        assertEquals(Stage.NONE, dose.stage());
        assertEquals(0, dose.quick());
    }

    @Test
    void nobodyRecoversWhileDoseComesInNorInTheMinuteAfter() {
        Dose dose = pass(Dose.NONE.withQuick(0.3), 1000, 0.1, 0, Rules.DEFAULT);
        assertEquals(Stage.FIRST_SICKNESS, dose.stage());

        dose = pass(dose, 59);
        assertEquals(Stage.FIRST_SICKNESS, dose.stage());
        dose = pass(dose, 1);
        assertEquals(Stage.NONE, dose.stage());
    }

    @Test
    void whoStaysBesideHotWasteDies() {
        pass(Dose.NONE, 3 * 3600, HOT_WASTE, 0, Rules.DEFAULT);

        assertEquals(0, health);
    }

    @Test
    void theFastestDeathBesideAFailedCoreTakes1368Seconds() {
        Dose dose = pass(Dose.NONE, 1360, 60, 0, Rules.DEFAULT);
        assertTrue(health > 0);

        pass(dose, 10, 60, 0, Rules.DEFAULT);

        assertEquals(0, health);
    }

    @ParameterizedTest
    @CsvSource({"2.4, true, 100", "2.5, true, 10", "9.9, true, 10", "10, true, 0", "10, false, 10"})
    void theIllnessTakesHealthDownToWhatTheDoseAllows(double quick, boolean deadly, double left) {
        pass(Dose.NONE.withQuick(quick), 1400, 0, 0, new Rules(290, 3, 1, 1, deadly));

        assertEquals(left, health, 1e-4);
    }

    @ParameterizedTest
    @CsvSource({
        "0.1, 0.3, 180",
        "0.1, 0.7, 420",
        "0.3, 0.3, 60",
        "0.3, 0.7, 140",
        "6, 0.3, 3",
        "6, 0.7, 7",
        "60, 2.5, 2.5"
    })
    void aDoseIsReachedAfterTheTimeInTheTable(double rate, double dose, double minutes) {
        int seconds = (int) Math.round(minutes * 60);

        assertTrue(pass(Dose.NONE, seconds - 1, rate, 0, Rules.DEFAULT).quick() < dose);
        assertEquals(dose, pass(Dose.NONE, seconds, rate, 0, Rules.DEFAULT).quick(), 1e-6);
    }

    @Test
    void lessThanAHundredthOfAGrayPerHourIsNoDose() {
        assertEquals(0, pass(Dose.NONE, 3600, 0.0099, 0, Rules.DEFAULT).quick());
        assertEquals(0.01, pass(Dose.NONE, 3600, 0.01, 0, Rules.DEFAULT).quick(), 1e-9);
    }

    /** Mars, 0.67 mSv per day: the share that gets through, and the hours until the bar is full. */
    @ParameterizedTest
    @CsvSource({"1, 19.62", "0.5, 95.4", "2, 7.58"})
    void theBarFillsOnMarsAfterTheHoursInTheTable(double share, double hours) {
        int seconds = (int) (hours * 3600);

        assertFalse(pass(Dose.NONE, (int) (seconds * 0.99), 0, MARS * share, Rules.DEFAULT)
                .healsSlowly());
        assertTrue(pass(Dose.NONE, (int) (seconds * 1.01), 0, MARS * share, Rules.DEFAULT)
                .healsSlowly());
    }

    @Test
    void slowHealingEndsOnlyBelowHalfTheBar() {
        Dose full = pass(Dose.NONE, 20 * 3600, 0, MARS, Rules.DEFAULT);

        assertTrue(pass(full, 16 * 3600).healsSlowly());
        assertFalse(pass(full, 18 * 3600).healsSlowly());
    }

    @Test
    void aCoveredBaseOnMarsHealsInTwentyHours() {
        Dose full = pass(Dose.NONE, 20 * 3600, 0, MARS, Rules.DEFAULT);

        assertEquals(50, pass(full, 20 * 3600, 0, MARS / 16, Rules.DEFAULT).bar(), 2.5);
    }

    @Test
    void theRealRecordKnowsNoPaceAndNeverFalls() {
        Dose dose = pass(Dose.NONE, 24 * 3600, 0, MARS, Rules.DEFAULT);
        assertEquals(MARS, dose.real(), 1e-9);

        assertEquals(MARS, pass(dose, 24 * 3600).real(), 1e-9);
    }

    @Test
    void theSlowDoseNeverTakesHealthOrMakesSick() {
        Dose dose = pass(Dose.NONE, 200 * 3600, 0, MARS * 2, Rules.DEFAULT);

        assertEquals(100, health);
        assertEquals(Stage.NONE, dose.stage());
        assertEquals(0, dose.quick());
    }

    @ParameterizedTest
    @CsvSource({"12, 2.5", "10, 2.5", "5, 0.7", "1, 0.3", "0.5, 0", "0.1, 0"})
    void oneMedicineTakesTheDoseToTheRowBelow(double before, double after) {
        assertEquals(after, Dose.NONE.withQuick(before).treated(1).quick());
    }

    @Test
    void medicineAgainstTheOnlySicknessEndsItAtOnce() {
        Dose sick = pass(Dose.NONE.withQuick(0.5), 60);

        assertEquals(Stage.NONE, sick.treated(1).stage());
    }

    @Test
    void medicineIsRememberedUntilTheSicknessIsOverAndNotForTheNext() {
        Dose dose = pass(Dose.NONE.withQuick(5), 60);
        assertFalse(dose.treated());

        dose = dose.treated(1);
        assertTrue(dose.treated());
        dose = pass(dose, 800);
        assertEquals(Stage.ILLNESS, dose.stage());
        assertTrue(dose.treated());

        dose = pass(dose, 600);
        assertEquals(Stage.NONE, dose.stage());
        assertFalse(dose.treated());
        assertFalse(pass(dose.withQuick(5), 60).treated());
    }

    @Test
    void medicineTakenBeforeTheSicknessShowsCountsForIt() {
        Dose dose = pass(Dose.NONE.withQuick(5).treated(1), 1);

        assertEquals(Stage.BEFORE_SICKNESS, dose.stage());
        assertTrue(dose.treated());
    }

    @Test
    void whatDoesNotEndTheSicknessKeepsTheMedicine() {
        Dose dose = pass(Dose.NONE.withQuick(5), 60).treated(1);

        assertTrue(dose.plus(1).treated());
        assertTrue(dose.withQuick(3).treated());
        assertTrue(dose.withBar(40).treated());
        assertTrue(dose.waiting(Rules.DEFAULT, 1).treated());
        assertTrue(dose.after(HOT_WASTE, MARS, Rules.DEFAULT, 1).treated());
    }

    @Test
    void withoutASicknessNoMedicineIsRemembered() {
        Dose dose = pass(Dose.NONE.withQuick(5), 60).treated(1);

        assertFalse(dose.treated(2).treated());
        assertFalse(dose.withQuick(0.2).treated());
        assertFalse(dose.cleared().treated());
        assertFalse(Dose.NONE.withQuick(0.2).treated(1).treated());
        assertFalse(Dose.NONE.treated(1).withQuick(5).treated());
    }

    @Test
    void medicineLeavesTheSlowDoseAlone() {
        Dose dose = pass(Dose.NONE.withQuick(1), 3600, 0, MARS, Rules.DEFAULT);

        assertEquals(dose.bar(), dose.treated(4).bar());
    }

    @Test
    void deathClearsAllButTheRealRecord() {
        Dose dose = pass(Dose.NONE.withQuick(5), 3600, 0, MARS, Rules.DEFAULT);

        Dose after = dose.cleared();

        assertEquals(new Dose(0, Stage.NONE, 0, 0, 0, false, dose.real()), after);
        assertTrue(after.real() > 0);
    }

    @Test
    void speedMakesQuickDoseFasterAndLengthMakesStagesLonger() {
        assertEquals(
                12,
                pass(Dose.NONE, 3600, HOT_WASTE, 0, new Rules(290, 3, 2, 1, true))
                        .quick(),
                1e-6);

        Dose longer = pass(Dose.NONE.withQuick(1), 50, 0, 0, new Rules(290, 3, 1, 2, true));
        assertEquals(Stage.BEFORE_SICKNESS, longer.stage());
    }

    @Test
    void impossibleInputIsRefused() {
        assertThrows(DomainException.class, () -> Dose.NONE.withQuick(-1));
        assertThrows(DomainException.class, () -> Dose.NONE.withQuick(Double.NaN));
        assertThrows(DomainException.class, () -> Dose.NONE.after(-1, 0, Rules.DEFAULT, 1));
        assertThrows(DomainException.class, () -> Dose.NONE.after(0, Double.NaN, Rules.DEFAULT, 1));
        assertThrows(DomainException.class, () -> new Rules(0, 3, 1, 1, true));
    }

    private Dose pass(Dose dose, int seconds) {
        return pass(dose, seconds, 0, 0, Rules.DEFAULT);
    }

    /** Second by second, as in the game; takes the health of this test's player. */
    private Dose pass(Dose dose, int seconds, double grayPerHour, double millisievertPerDay, Rules rules) {
        Dose now = dose;
        for (int i = 0; i < seconds; i++) {
            now = now.after(grayPerHour, millisievertPerDay, rules, 1);
            double amount = Math.min(100 * now.harm(rules, 1), health - 100 * now.healthFloor(rules));
            health -= (float) Math.max(0, amount);
        }
        return now;
    }
}
