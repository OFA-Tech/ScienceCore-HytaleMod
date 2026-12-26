package net.ofatech.sciencecore.domain.model.radiation;

import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * What radiation has done to one player. The quick dose of strong sources and the slow dose of places are never turned
 * into each other.
 *
 * @param quick Gy
 * @param stage of the sickness the quick dose causes
 * @param stageLeft seconds until the stage is over
 * @param restLeft seconds without quick dose that are still needed to recover
 * @param bar mSv in the game bar, from 0 to {@link #FULL_BAR}
 * @param healsSlowly from a full bar until it is under half
 * @param real mSv a body would really have received in the time played; it never falls
 * @param treated whether medicine was taken against the present sickness; always false without one
 */
public record Dose(
        double quick,
        Stage stage,
        double stageLeft,
        double restLeft,
        double bar,
        boolean healsSlowly,
        double real,
        boolean treated) {

    public static final Dose NONE = new Dose(0, Stage.NONE, 0, 0, 0, false, 0);

    /** mSv. Game rule. */
    public static final double FULL_BAR = 100;

    /** Gy per hour. Game rule: less counts as none, or a weak source far away would stop every recovery. */
    public static final double LEAST_RATE = 0.01;

    // Gy. Source: CDC, "Acute Radiation Syndrome: Information for Clinicians".
    private static final double FIRST_SYMPTOMS = 0.3;
    private static final double ALL_STAGES = 0.7;
    private static final double HALF_DIE = 2.5;
    private static final double NOBODY_SURVIVES = 10;

    // Game rules: Gy, seconds and share of full health.
    private static final double FALL_PER_SECOND = 0.02 / 60;
    private static final double REST = 60;
    private static final double LEAST_HEALTH = 0.1;

    /** Many small steps never add up to exactly a limit. */
    private static final double ROUNDING = 1e-9;

    public Dose {
        Guard.zeroOrMore(quick, "quick");
        Guard.notNull(stage, "stage");
        Guard.zeroOrMore(stageLeft, "stageLeft");
        Guard.zeroOrMore(restLeft, "restLeft");
        Guard.atMost(Guard.zeroOrMore(bar, "bar"), FULL_BAR, "bar");
        Guard.zeroOrMore(real, "real");
        treated = treated && makesSick(quick, stage);
    }

    /** A dose without medicine. */
    public Dose(
            double quick,
            Stage stage,
            double stageLeft,
            double restLeft,
            double bar,
            boolean healsSlowly,
            double real) {
        this(quick, stage, stageLeft, restLeft, bar, healsSlowly, real, false);
    }

    /**
     * @param grayPerHour quick dose that reaches the body
     * @param millisievertPerDay slow dose that reaches the body, in real time
     */
    public Dose after(double grayPerHour, double millisievertPerDay, Rules rules, double seconds) {
        Guard.zeroOrMore(grayPerHour, "grayPerHour");
        double comesIn = grayPerHour < LEAST_RATE ? 0 : grayPerHour * rules.speed() * seconds / 3600;
        return slow(millisievertPerDay, rules, seconds).sicken(comesIn, rules, seconds);
    }

    /** Time in which the body cannot be hurt: no dose comes in and the sickness waits, but the game bar still falls. */
    public Dose waiting(Rules rules, double seconds) {
        return slow(0, rules, seconds);
    }

    private Dose slow(double millisievertPerDay, Rules rules, double seconds) {
        Guard.aboveZero(seconds, "seconds");

        double change = (rules.barRate(millisievertPerDay) - rules.fall()) * seconds / 3600;
        double nextBar = Math.clamp(bar + change, 0, FULL_BAR);
        return new Dose(
                quick,
                stage,
                stageLeft,
                restLeft,
                nextBar,
                nextBar >= FULL_BAR - ROUNDING || healsSlowly && nextBar >= FULL_BAR / 2,
                real + millisievertPerDay * seconds / 86400,
                treated);
    }

    private Dose sicken(double comesIn, Rules rules, double seconds) {
        double rest = comesIn > 0 ? REST : Math.max(0, restLeft - seconds);
        double next = quick + comesIn;
        if (stage == Stage.NONE) {
            if (reaches(next, FIRST_SYMPTOMS)) {
                return with(next, Stage.BEFORE_SICKNESS, rules, rest);
            }
            double falls = comesIn > 0 ? 0 : FALL_PER_SECOND * seconds;
            return new Dose(Math.max(0, next - falls), stage, 0, rest, bar, healsSlowly, real, treated);
        }
        double left = Math.max(0, stageLeft - seconds);
        boolean illnessComes = reaches(next, ALL_STAGES);
        // Medicine can take the illness away after the first sickness is over.
        boolean over = left <= ROUNDING || !illnessComes && stage.compareTo(Stage.FIRST_SICKNESS) > 0;
        boolean last = stage == Stage.ILLNESS || !illnessComes && stage != Stage.BEFORE_SICKNESS;
        if (!over || last && rest > ROUNDING) {
            return new Dose(next, stage, left, rest, bar, healsSlowly, real, treated);
        }
        return last
                ? new Dose(0, Stage.NONE, 0, 0, bar, healsSlowly, real)
                : with(next, Stage.values()[stage.ordinal() + 1], rules, rest);
    }

    private Dose with(double nextQuick, Stage next, Rules rules, double rest) {
        return new Dose(nextQuick, next, next.seconds() * rules.length(), rest, bar, healsSlowly, real, treated);
    }

    /** Whether the illness follows the first sickness if nobody helps. */
    public boolean illnessComes() {
        return reaches(quick, ALL_STAGES);
    }

    /** Share of full health the illness takes in this time. The end of a deadly illness takes all of it. */
    public double harm(Rules rules, double seconds) {
        if (stage != Stage.ILLNESS || !reaches(quick, HALF_DIE)) {
            return 0;
        }
        // Many small hits leave a rest, and food can heal: only medicine saves from a deadly dose.
        boolean end = stageLeft <= seconds + ROUNDING;
        return end && healthFloor(rules) == 0 ? 1 : seconds / (Stage.ILLNESS.seconds() * rules.length());
    }

    /** How much of what heals still works with this dose. */
    public Healing healing() {
        if (stage == Stage.ILLNESS) {
            return new Healing(0, Healing.Cause.ILLNESS);
        }
        return healsSlowly ? new Healing(0.5, Healing.Cause.SLOW_DOSE) : Healing.FULL;
    }

    /** Share of full health below which the illness takes nothing more. */
    public double healthFloor(Rules rules) {
        if (!reaches(quick, HALF_DIE)) {
            return 1;
        }
        return rules.deadly() && reaches(quick, NOBODY_SURVIVES) ? 0 : LEAST_HEALTH;
    }

    /** Quick dose that comes in all at once. The rest needed to recover starts again. */
    public Dose plus(double gray) {
        Guard.aboveZero(gray, "gray");
        return new Dose(quick + gray, stage, stageLeft, REST, bar, healsSlowly, real, treated);
    }

    /** Under the first symptoms the sickness is over too. */
    public Dose withQuick(double gray) {
        boolean sick = reaches(gray, FIRST_SYMPTOMS);
        return new Dose(
                gray,
                sick ? stage : Stage.NONE,
                sick ? stageLeft : 0,
                sick ? restLeft : 0,
                bar,
                healsSlowly,
                real,
                treated);
    }

    /** The game bar at this many mSv. The real record stays. */
    public Dose withBar(double millisievert) {
        boolean slowly = millisievert >= FULL_BAR || healsSlowly && millisievert >= FULL_BAR / 2;
        return new Dose(quick, stage, stageLeft, restLeft, millisievert, slowly, real, treated);
    }

    /** Each medicine takes the quick dose to the lower limit of the next milder row. */
    public Dose treated(int medicines) {
        Dose now = this;
        for (int i = 0; i < medicines && now.quick > 0; i++) {
            now = now.withQuick(now.milder());
        }
        return new Dose(
                now.quick,
                now.stage,
                now.stageLeft,
                now.restLeft,
                now.bar,
                now.healsSlowly,
                now.real,
                medicines > 0 || treated);
    }

    /** Whether there is a sickness, or a quick dose that starts one in the next second. */
    public boolean makesSick() {
        return makesSick(quick, stage);
    }

    private static boolean makesSick(double quick, Stage stage) {
        return stage != Stage.NONE || reaches(quick, FIRST_SYMPTOMS);
    }

    private double milder() {
        if (reaches(quick, NOBODY_SURVIVES)) {
            return HALF_DIE;
        }
        if (reaches(quick, HALF_DIE)) {
            return ALL_STAGES;
        }
        return reaches(quick, ALL_STAGES) ? FIRST_SYMPTOMS : 0;
    }

    /** All but the real record. */
    public Dose cleared() {
        return new Dose(0, Stage.NONE, 0, 0, 0, false, real);
    }

    private static boolean reaches(double gray, double limit) {
        return gray >= limit - ROUNDING;
    }
}
