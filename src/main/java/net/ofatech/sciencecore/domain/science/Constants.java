package net.ofatech.sciencecore.domain.science;

/**
 * Constants of nature, in SI units.
 *
 * @since API 1.0.0
 */
public final class Constants {

    /** m/s2, standard gravity, exact. NIST Special Publication 811, appendix B.8, under kilogram-force. */
    public static final double STANDARD_GRAVITY = 9.80665;

    /**
     * W/m2, sunlight near Earth outside the air. Source: NASA, Earth Fact Sheet, row "Solar irradiance (W/m2)".
     */
    public static final double SUNLIGHT_AT_EARTH = 1361.0;

    /** m3/(kg s2), gravitational constant, +/- 0.00015e-11. CODATA value as given in NASA's planetary fact sheet notes. */
    public static final double GRAVITATION = 6.67430e-11;

    /** m/s, speed of light in vacuum, exact. NIST Special Publication 330, section 2. */
    public static final double LIGHT_SPEED = 299_792_458;

    /** J/K, Boltzmann constant, exact. NIST Special Publication 330, section 2. */
    public static final double BOLTZMANN = 1.380649e-23;

    /** 1/mol, Avogadro constant, exact. NIST Special Publication 330, section 2. */
    public static final double AVOGADRO = 6.02214076e23;

    /** J s, Planck constant, exact. NIST Special Publication 330, section 2. */
    public static final double PLANCK = 6.62607015e-34;

    /** kg, proton mass. NIST, CODATA 2022, physics.nist.gov/cuu/Constants/Table/allascii.txt. */
    public static final double PROTON_MASS = 1.67262192595e-27;

    /** kg, neutron mass. NIST, CODATA 2022, physics.nist.gov/cuu/Constants/Table/allascii.txt. */
    public static final double NEUTRON_MASS = 1.67492750056e-27;

    /** kg, electron mass. NIST, CODATA 2022, physics.nist.gov/cuu/Constants/Table/allascii.txt. */
    public static final double ELECTRON_MASS = 9.1093837139e-31;

    /** J/(mol K), gas constant: Boltzmann times Avogadro. NIST, CODATA 2022, prints 8.314462618... */
    public static final double GAS = BOLTZMANN * AVOGADRO;

    /** F/m, permittivity of empty space. NIST, CODATA 2022, "vacuum electric permittivity". */
    public static final double VACUUM_PERMITTIVITY = 8.8541878188e-12;

    /** H/m, permeability of empty space. NIST, CODATA 2022, "vacuum magnetic permeability". */
    public static final double VACUUM_PERMEABILITY = 1.25663706127e-6;

    /**
     * W/(m2 K4), Stefan-Boltzmann constant: 2 pi^5 k^4 / (15 h^3 c^2). Source: NASA, "Introduction to On-Orbit Thermal
     * Environments", 2014.
     */
    public static final double STEFAN_BOLTZMANN = 2
            * (Math.PI * Math.PI * Math.PI * Math.PI * Math.PI)
            * (BOLTZMANN * BOLTZMANN * BOLTZMANN * BOLTZMANN)
            / (15 * (PLANCK * PLANCK * PLANCK) * (LIGHT_SPEED * LIGHT_SPEED));

    /** W, all the light and heat the Sun gives off. Source: NASA, "Sun Fact Sheet", row "Luminosity (10^24 J/s)": 382.8. */
    public static final double SUN_POWER = 382.8e24;

    /** kg, mass of the Sun. Source: NASA, "Sun Fact Sheet", row "Mass (10^24 kg)": 1,988,400. */
    public static final double SUN_MASS = 1_988_400e24;

    /**
     * s, one turn of the Earth around the Sun against the stars: 365.256 days of 86,400 s. {@link Unit#YEAR} is another
     * year, of 365 days. Source: NASA, "Mars Fact Sheet", row "Sidereal orbit period (days)", column Earth.
     */
    public static final double EARTH_ORBIT_TIME = 365.256 * 86_400;

    /**
     * m, half the long axis of the Moon's orbit, between the centres. The Moon itself comes nearer and goes farther.
     * Source: NASA, "Moon Fact Sheet", row "Semimajor axis (10^6 km)": 0.3844.
     */
    public static final double MOON_DISTANCE = 384.4e6;

    /** m, mean radius of the Moon. Source: NASA, "Moon Fact Sheet", row "Volumetric mean radius (km)": 1737.4. */
    public static final double MOON_RADIUS = 1_737.4e3;

    /**
     * s, from one full moon to the next: 29.53 days of 86,400 s. One turn around the Earth against the stars is shorter.
     * Source: NASA, "Moon Fact Sheet", row "Synodic period (days)".
     */
    public static final double MOON_MONTH = 29.53 * 86_400;

    /**
     * Pa, 47 mmHg: below this pressure water boils at the temperature of the human body. Source: NASA, "Clinical Finding
     * Form (CliFF), Ebullism", 2023, pages 1 and 7.
     */
    public static final double BODY_WATER_BOILING_PRESSURE = 47 * 133.3224;

    private Constants() {}
}
