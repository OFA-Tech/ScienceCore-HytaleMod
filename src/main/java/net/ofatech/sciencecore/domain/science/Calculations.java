package net.ofatech.sciencecore.domain.science;

/**
 * All calculations. {@code ScienceCoreApi.calculations()} gives the same object; {@link #get()} also works without a
 * server, for example in tests. {@link Constants} and {@link Unit} are used directly.
 *
 * @since API 1.0.0
 */
public final class Calculations {

    private static final Calculations ALL = new Calculations();

    private final Heat heat = new Heat();
    private final Gas gas = new Gas();
    private final Gravity gravity = new Gravity();
    private final Orbits orbits = new Orbits();
    private final Light light = new Light();
    private final Radiation radiation = new Radiation();
    private final Sound sound = new Sound();
    private final Acidity acidity = new Acidity();
    private final Fluids fluids = new Fluids();
    private final Motion motion = new Motion();
    private final Force force = new Force();
    private final Energy energy = new Energy();
    private final Turning turning = new Turning();
    private final Relativity relativity = new Relativity();
    private final Swinging swinging = new Swinging();
    private final Waves waves = new Waves();
    private final Electricity electricity = new Electricity();
    private final Magnetism magnetism = new Magnetism();

    private Calculations() {}

    public static Calculations get() {
        return ALL;
    }

    public Heat heat() {
        return heat;
    }

    public Gas gas() {
        return gas;
    }

    public Gravity gravity() {
        return gravity;
    }

    public Orbits orbits() {
        return orbits;
    }

    public Light light() {
        return light;
    }

    public Radiation radiation() {
        return radiation;
    }

    public Sound sound() {
        return sound;
    }

    public Acidity acidity() {
        return acidity;
    }

    public Fluids fluids() {
        return fluids;
    }

    public Motion motion() {
        return motion;
    }

    public Force force() {
        return force;
    }

    public Energy energy() {
        return energy;
    }

    public Turning turning() {
        return turning;
    }

    public Relativity relativity() {
        return relativity;
    }

    public Swinging swinging() {
        return swinging;
    }

    public Waves waves() {
        return waves;
    }

    public Electricity electricity() {
        return electricity;
    }

    public Magnetism magnetism() {
        return magnetism;
    }

    /** a b c / (d e), with the powers of two kept apart so that no middle step overflows or is lost. */
    static double ratio(double a, double b, double c, double d, double e) {
        int power = Math.getExponent(a)
                + Math.getExponent(b)
                + Math.getExponent(c)
                - Math.getExponent(d)
                - Math.getExponent(e);
        return Math.scalb(small(a) * small(b) * small(c) / (small(d) * small(e)), power);
    }

    private static double small(double value) {
        return Math.scalb(value, -Math.getExponent(value));
    }
}
