package net.ofatech.sciencecore.domain.science;

import java.util.EnumSet;
import java.util.Locale;
import net.ofatech.sciencecore.domain.guard.DomainException;
import net.ofatech.sciencecore.domain.guard.Guard;

/**
 * Units and how to convert them. Numbers are from NIST Special Publication 811, appendix B.8, and the astronomical unit
 * from Special Publication 330, table 8.
 *
 * @since API 1.0.0
 */
public enum Unit {
    KELVIN(Quantity.TEMPERATURE, "K", 1),
    /** 0 is 273.15 K. NIST Special Publication 330, section 2. */
    CELSIUS(Quantity.TEMPERATURE, "°C", 1, 273.15),
    FAHRENHEIT(Quantity.TEMPERATURE, "°F", 5.0 / 9, 459.67),

    PASCAL(Quantity.PRESSURE, "Pa", 1),
    KILOPASCAL(Quantity.PRESSURE, "kPa", 1e3),
    BAR(Quantity.PRESSURE, "bar", 1e5),
    /** The standard atmosphere. */
    ATMOSPHERE(Quantity.PRESSURE, "atm", 101_325),
    PSI(Quantity.PRESSURE, "psi", 6_894.757),
    MILLIMETRE_OF_MERCURY(Quantity.PRESSURE, "mmHg", 133.3224),

    JOULE(Quantity.ENERGY, "J", 1),
    KILOJOULE(Quantity.ENERGY, "kJ", 1e3),
    KILOWATT_HOUR(Quantity.ENERGY, "kWh", 3.6e6),
    /** The thermochemical calorie. */
    CALORIE(Quantity.ENERGY, "cal", 4.184),
    /** The British thermal unit of the International Table. */
    BTU(Quantity.ENERGY, "Btu", 1_055.056),

    WATT(Quantity.POWER, "W", 1),
    KILOWATT(Quantity.POWER, "kW", 1e3),
    /** 550 foot-pounds a second. */
    HORSEPOWER(Quantity.POWER, "hp", 745.6999),

    METRE(Quantity.LENGTH, "m", 1),
    CENTIMETRE(Quantity.LENGTH, "cm", 1e-2),
    KILOMETRE(Quantity.LENGTH, "km", 1e3),
    INCH(Quantity.LENGTH, "in", 0.0254),
    FOOT(Quantity.LENGTH, "ft", 0.3048),
    MILE(Quantity.LENGTH, "mi", 1_609.344),
    ASTRONOMICAL_UNIT(Quantity.LENGTH, "au", 149_597_870_700.0),
    LIGHT_YEAR(Quantity.LENGTH, "ly", 9.46073e15),

    KILOGRAM(Quantity.MASS, "kg", 1),
    GRAM(Quantity.MASS, "g", 1e-3),
    TONNE(Quantity.MASS, "t", 1e3),
    POUND(Quantity.MASS, "lb", 0.4535924),

    SECOND(Quantity.TIME, "s", 1),
    MINUTE(Quantity.TIME, "min", 60),
    HOUR(Quantity.TIME, "h", 3_600),
    DAY(Quantity.TIME, "d", 86_400),

    /** Energy of radiation taken in by each kilogram. NIST Special Publication 330, section 2, for the gray, the sievert and the becquerel. */
    GRAY(Quantity.ABSORBED_DOSE, "Gy", 1),
    /** A thousandth of a gray. NIST Special Publication 330, section 2, for the gray. */
    MILLIGRAY(Quantity.ABSORBED_DOSE, "mGy", 1e-3),
    /**
     * An absorbed dose of 0.01 gray. NIST Special Publication 811, appendix B.8. The symbol is "rd" because "rad" is the radian's: NIST Special
     * Publication 811, chapter 5, table 9, allows it where the two could be confused.
     */
    RAD(Quantity.ABSORBED_DOSE, "rd", 0.01),
    /** A dose weighed by the harm it does. Also J/kg, but never the same as a gray. */
    SIEVERT(Quantity.DOSE_EQUIVALENT, "Sv", 1),
    /** A thousandth of a sievert. NIST Special Publication 330, section 2, for the sievert. */
    MILLISIEVERT(Quantity.DOSE_EQUIVALENT, "mSv", 1e-3),
    /** A dose equivalent of 0.01 sievert. NIST Special Publication 811, appendix B.8. */
    REM(Quantity.DOSE_EQUIVALENT, "rem", 0.01),
    /** One decay a second. */
    BECQUEREL(Quantity.ACTIVITY, "Bq", 1),
    /** A thousand becquerels. NIST Special Publication 330, section 2, for the becquerel. */
    KILOBECQUEREL(Quantity.ACTIVITY, "kBq", 1e3),
    /** 3.7e10 decays a second. NIST Special Publication 811, appendix B.8. */
    CURIE(Quantity.ACTIVITY, "Ci", 3.7e10),

    /** An absorbed dose each second: gray per second. NIST Special Publication 330, section 2, for the gray. */
    GRAY_PER_SECOND(Quantity.ABSORBED_DOSE_RATE, "Gy/s", 1),
    /** An absorbed dose each hour. NIST Special Publication 811, appendix B.8, for the hour. */
    GRAY_PER_HOUR(Quantity.ABSORBED_DOSE_RATE, "Gy/h", 1.0 / 3600),
    /** A dose equivalent each second: sievert per second. NIST Special Publication 330, section 2, for the sievert. */
    SIEVERT_PER_SECOND(Quantity.DOSE_EQUIVALENT_RATE, "Sv/s", 1),
    /** A thousandth of a sievert each day. NIST Special Publication 811, appendix B.8, for the day. */
    MILLISIEVERT_PER_DAY(Quantity.DOSE_EQUIVALENT_RATE, "mSv/d", 1e-3 / 86400),
    /**
     * Watt on each square metre: sunlight and heat on a surface. Never converts to lux, which counts only what the eye
     * sees and so depends on the colour of the light. NIST Special Publication 330, section 2, for the watt.
     */
    WATT_PER_SQUARE_METRE(Quantity.IRRADIANCE, "W/m²", 1),
    /** A thousand watt on each square metre. NIST Special Publication 330, section 2, for the watt. */
    KILOWATT_PER_SQUARE_METRE(Quantity.IRRADIANCE, "kW/m²", 1e3),
    /** Solid angle: a whole sphere is 4 pi steradians. NIST Special Publication 330, section 2, for the steradian. */
    STERADIAN(Quantity.SOLID_ANGLE, "sr", 1),
    /** Luminous intensity in a direction. NIST Special Publication 330, section 2, for the candela. */
    CANDELA(Quantity.LUMINOUS_INTENSITY, "cd", 1),
    /** Luminous flux: one candela through one steradian. NIST Special Publication 330, section 2, for the lumen. */
    LUMEN(Quantity.LUMINOUS_FLUX, "lm", 1),
    /** Lumen on each square metre. NIST Special Publication 330, section 2, for the lux. */
    LUX(Quantity.ILLUMINANCE, "lx", 1),
    /** A lumen on a square foot: 10.76391 lx. NIST Special Publication 811, appendix B.8, lumen per square foot. */
    FOOTCANDLE(Quantity.ILLUMINANCE, "fc", 10.76391),
    /** Candela on each square metre. NIST Special Publication 330, section 2, table 5, for luminance. */
    CANDELA_PER_SQUARE_METRE(Quantity.LUMINANCE, "cd/m²", 1),

    /** A change of temperature, not a temperature: no zero is moved. NIST Special Publication 811, appendix B.8. */
    KELVIN_DIFFERENCE(Quantity.TEMPERATURE_DIFFERENCE, "K", 1),
    /** The same size as a kelvin difference. */
    CELSIUS_DIFFERENCE(Quantity.TEMPERATURE_DIFFERENCE, "°C", 1),
    /** 5/9 of a kelvin difference. */
    FAHRENHEIT_DIFFERENCE(Quantity.TEMPERATURE_DIFFERENCE, "°F", 5.0 / 9),

    /** Joule per kilogram and kelvin. NIST Special Publication 811, appendix B.8. */
    JOULE_PER_KILOGRAM_KELVIN(Quantity.SPECIFIC_HEAT, "J/(kg·K)", 1),
    /** 1 000 J/(kg·K). */
    KILOJOULE_PER_KILOGRAM_KELVIN(Quantity.SPECIFIC_HEAT, "kJ/(kg·K)", 1e3),
    /** The thermochemical calorie per gram and degree Celsius: 4 184 J/(kg·K). */
    CALORIE_PER_GRAM_CELSIUS(Quantity.SPECIFIC_HEAT, "cal/(g·°C)", 4184),
    /** The British thermal unit of the International Table per pound and degree Fahrenheit: 4 186.8 J/(kg·K). */
    BTU_PER_POUND_FAHRENHEIT(Quantity.SPECIFIC_HEAT, "Btu/(lb·°F)", 4186.8),

    /** Heat to warm, melt or boil each kilogram. NIST Special Publication 811, appendix B.8. */
    JOULE_PER_KILOGRAM(Quantity.HEAT_PER_MASS, "J/kg", 1),
    /** 1 000 J/kg. */
    KILOJOULE_PER_KILOGRAM(Quantity.HEAT_PER_MASS, "kJ/kg", 1e3),
    /** 1 000 000 J/kg. */
    MEGAJOULE_PER_KILOGRAM(Quantity.HEAT_PER_MASS, "MJ/kg", 1e6),
    /** The British thermal unit of the International Table per pound: 2 326 J/kg. */
    BTU_PER_POUND(Quantity.HEAT_PER_MASS, "Btu/lb", 2326),

    SQUARE_METRE(Quantity.AREA, "m²", 1),
    SQUARE_CENTIMETRE(Quantity.AREA, "cm²", 1e-4),
    SQUARE_KILOMETRE(Quantity.AREA, "km²", 1e6),
    HECTARE(Quantity.AREA, "ha", 1e4),
    /** The acre of the U.S. survey foot. */
    ACRE(Quantity.AREA, "acre", 4_046.873),
    SQUARE_FOOT(Quantity.AREA, "ft²", 0.09290304),

    CUBIC_METRE(Quantity.VOLUME, "m³", 1),
    LITRE(Quantity.VOLUME, "L", 1e-3),
    MILLILITRE(Quantity.VOLUME, "mL", 1e-6),
    US_GALLON(Quantity.VOLUME, "US gal", 3.785412e-3),
    UK_GALLON(Quantity.VOLUME, "UK gal", 4.54609e-3),
    CUBIC_FOOT(Quantity.VOLUME, "ft³", 0.02831685),
    /** 42 US gallons of oil. */
    BARREL(Quantity.VOLUME, "bbl", 0.1589873),

    METRE_PER_SECOND(Quantity.SPEED, "m/s", 1),
    KILOMETRE_PER_HOUR(Quantity.SPEED, "km/h", 1.0 / 3.6),
    MILE_PER_HOUR(Quantity.SPEED, "mi/h", 0.44704),
    KNOT(Quantity.SPEED, "kn", 0.5144444),

    METRE_PER_SECOND_SQUARED(Quantity.ACCELERATION, "m/s²", 1),
    /** Symbol gₙ, so it does not look like the gram. */
    STANDARD_GRAVITY(Quantity.ACCELERATION, "gₙ", Constants.STANDARD_GRAVITY),

    KILOGRAM_PER_CUBIC_METRE(Quantity.DENSITY, "kg/m³", 1),
    GRAM_PER_CUBIC_CENTIMETRE(Quantity.DENSITY, "g/cm³", 1e3),
    POUND_PER_CUBIC_FOOT(Quantity.DENSITY, "lb/ft³", 16.01846),

    CUBIC_METRE_PER_SECOND(Quantity.VOLUME_FLOW, "m³/s", 1),
    LITRE_PER_SECOND(Quantity.VOLUME_FLOW, "L/s", 1e-3),
    LITRE_PER_MINUTE(Quantity.VOLUME_FLOW, "L/min", 1e-3 / 60),
    CUBIC_FOOT_PER_MINUTE(Quantity.VOLUME_FLOW, "ft³/min", 4.719474e-4),

    KILOGRAM_PER_SECOND(Quantity.MASS_FLOW, "kg/s", 1),
    TONNE_PER_HOUR(Quantity.MASS_FLOW, "t/h", 1e3 / 3600),

    NEWTON(Quantity.FORCE, "N", 1),
    KILONEWTON(Quantity.FORCE, "kN", 1e3),
    KILOGRAM_FORCE(Quantity.FORCE, "kgf", Constants.STANDARD_GRAVITY),
    POUND_FORCE(Quantity.FORCE, "lbf", 4.448222),

    NEWTON_METRE(Quantity.TORQUE, "N·m", 1),
    POUND_FORCE_FOOT(Quantity.TORQUE, "lbf·ft", 1.355818),

    RADIAN_PER_SECOND(Quantity.ANGULAR_SPEED, "rad/s", 1),
    REVOLUTION_PER_MINUTE(Quantity.ANGULAR_SPEED, "rpm", 2 * Math.PI / 60),

    RADIAN(Quantity.ANGLE, "rad", 1),
    DEGREE(Quantity.ANGLE, "°", Math.PI / 180),
    REVOLUTION(Quantity.ANGLE, "rev", 2 * Math.PI),

    /** The SI base unit of electric current. NIST Special Publication 330, section 2, table 2, for the ampere. */
    AMPERE(Quantity.ELECTRIC_CURRENT, "A", 1),
    /** A thousandth of an ampere. NIST Special Publication 330, section 2, for the ampere. */
    MILLIAMPERE(Quantity.ELECTRIC_CURRENT, "mA", 1e-3),
    /** Electric charge: one ampere for one second (C = A s). NIST Special Publication 330, section 2, table 4, for the coulomb. */
    COULOMB(Quantity.ELECTRIC_CHARGE, "C", 1),
    /** One ampere for one hour: 3,600 coulombs. NIST Special Publication 811, appendix B.9, for the ampere hour (A·h). */
    AMPERE_HOUR(Quantity.ELECTRIC_CHARGE, "A·h", 3600),
    /** Electric potential difference, also called voltage. NIST Special Publication 330, section 2, table 4, for the volt. */
    VOLT(Quantity.VOLTAGE, "V", 1),
    /** A thousand volts. NIST Special Publication 330, section 2, for the volt. */
    KILOVOLT(Quantity.VOLTAGE, "kV", 1e3),
    /** Electric capacitance: one coulomb per volt. NIST Special Publication 330, section 2, table 4, for the farad. */
    FARAD(Quantity.CAPACITANCE, "F", 1),
    /** A millionth of a farad. NIST Special Publication 330, section 2, for the farad. */
    MICROFARAD(Quantity.CAPACITANCE, "µF", 1e-6),
    /** Electric resistance: one volt per ampere. NIST Special Publication 330, section 2, table 4, for the ohm. */
    OHM(Quantity.RESISTANCE, "Ω", 1),
    /** A thousand ohms. NIST Special Publication 330, section 2, for the ohm. */
    KILOHM(Quantity.RESISTANCE, "kΩ", 1e3),
    /** Electric conductance: one ampere per volt. NIST Special Publication 330, section 2, table 4, for the siemens. */
    SIEMENS(Quantity.CONDUCTANCE, "S", 1),
    /** Magnetic flux: one tesla through one square metre. NIST Special Publication 330, section 2, table 4, for the weber. */
    WEBER(Quantity.MAGNETIC_FLUX, "Wb", 1),
    /** Magnetic flux density: one weber per square metre. NIST Special Publication 330, section 2, table 4, for the tesla. */
    TESLA(Quantity.MAGNETIC_FIELD, "T", 1),
    /** One ten-thousandth of a tesla; the symbol is G. NIST Special Publication 811, appendix B.9, for the gauss (Gs, G). */
    GAUSS(Quantity.MAGNETIC_FIELD, "G", 1e-4),
    /** Inductance: one weber per ampere. NIST Special Publication 330, section 2, table 4, for the henry. */
    HENRY(Quantity.INDUCTANCE, "H", 1),

    /** A thousandth of a metre. NIST Special Publication 330, section 2, for the metre. */
    MILLIMETRE(Quantity.LENGTH, "mm", 1e-3),
    /** A yard: 0.9144 metre. NIST Special Publication 811, appendix B.9, for the yard (yd). */
    YARD(Quantity.LENGTH, "yd", 0.9144),
    /** A nautical mile: 1,852 metres. NIST Special Publication 811, appendix B.9, for the nautical mile. */
    NAUTICAL_MILE(Quantity.LENGTH, "nmi", 1852),
    /** A parsec: 3.085678e16 metres. NIST Special Publication 811, appendix B.9, for the parsec (pc). */
    PARSEC(Quantity.LENGTH, "pc", 3.085678e16),

    /** A thousandth of a gram. NIST Special Publication 330, section 2, for the kilogram. */
    MILLIGRAM(Quantity.MASS, "mg", 1e-6),
    /** An avoirdupois ounce: 0.02834952 kilogram. NIST Special Publication 811, appendix B.9, for the ounce (oz). */
    OUNCE(Quantity.MASS, "oz", 0.02834952),
    /** A metric carat: 0.2 gram. NIST Special Publication 811, appendix B.9, for the metric carat. */
    CARAT(Quantity.MASS, "ct", 2e-4),
    /** A short ton: 907.1847 kilogram. NIST Special Publication 811, appendix B.9, for the short ton. */
    SHORT_TON(Quantity.MASS, "short ton", 907.1847),

    /** A thousandth of a second. NIST Special Publication 330, section 2, for the second. */
    MILLISECOND(Quantity.TIME, "ms", 1e-3),
    /** A year of 365 days: 365 times 86,400 seconds. NIST Special Publication 811, appendix B.9, prints 3.1536e7 s for the year (365 days). */
    YEAR(Quantity.TIME, "yr", 365 * 86400.0),

    /** An inch of mercury, conventional: 3,386.389 pascal. NIST Special Publication 811, appendix B.9, for the inch of mercury, conventional (inHg). */
    INCH_OF_MERCURY(Quantity.PRESSURE, "inHg", 3386.389),

    /** A megajoule: 1,000,000 joule. NIST Special Publication 330, section 2, for the joule. */
    MEGAJOULE(Quantity.ENERGY, "MJ", 1e6),
    /** An electronvolt: 1.602176634e-19 joule, exact since 2019. NIST, CODATA 2022, physics.nist.gov/cuu/Constants/Table/allascii.txt; appendix B.9 prints an older rounded value. */
    ELECTRONVOLT(Quantity.ENERGY, "eV", 1.602176634e-19),

    /** A megawatt: 1,000,000 watt. NIST Special Publication 330, section 2, for the watt. */
    MEGAWATT(Quantity.POWER, "MW", 1e6),
    /** A metric horsepower: 735.4988 watt. NIST Special Publication 811, appendix B.9, for the metric horsepower. */
    METRIC_HORSEPOWER(Quantity.POWER, "hp (metric)", 735.4988),

    /** A gram per litre: the mass of a substance in each litre; the same kind as density, one kilogram per cubic metre. NIST Special Publication 811, appendix B.9, for the gram and the litre. */
    GRAM_PER_LITRE(Quantity.DENSITY, "g/L", 1),

    /** The SI base unit of amount of substance. NIST Special Publication 330, section 2, table 2, for the mole. */
    MOLE(Quantity.AMOUNT_OF_SUBSTANCE, "mol", 1),
    /** A thousand moles. NIST Special Publication 330, section 2, for the mole. */
    KILOMOLE(Quantity.AMOUNT_OF_SUBSTANCE, "kmol", 1e3),

    /** The SI unit of frequency: one cycle per second. NIST Special Publication 330, section 2, table 4, for the hertz. */
    HERTZ(Quantity.FREQUENCY, "Hz", 1),
    /** A thousand hertz. NIST Special Publication 330, section 2, for the hertz. */
    KILOHERTZ(Quantity.FREQUENCY, "kHz", 1e3),

    /** The SI unit of catalytic activity: one mole per second. NIST Special Publication 330, section 2, table 4, for the katal. */
    KATAL(Quantity.CATALYTIC_ACTIVITY, "kat", 1),

    /** Kilogram metre per second: momentum is mass times speed. NIST Special Publication 330, section 2, for the kilogram, metre and second. */
    KILOGRAM_METRE_PER_SECOND(Quantity.MOMENTUM, "kg·m/s", 1),

    /** Joule per kelvin: the SI unit of heat capacity of a thing. NIST Special Publication 330, section 2, table 6, for heat capacity. */
    JOULE_PER_KELVIN(Quantity.HEAT_CAPACITY, "J/K", 1),

    /** Watt per metre kelvin: the SI unit of thermal conductivity. NIST Special Publication 330, section 2, table 6, for thermal conductivity. */
    WATT_PER_METRE_KELVIN(Quantity.HEAT_CONDUCTION, "W/(m·K)", 1),

    /** Square metre kelvin per watt: the SI unit of thermal resistance. NIST Special Publication 811, appendix B.9, for the clo. */
    SQUARE_METRE_KELVIN_PER_WATT(Quantity.INSULATION, "m²·K/W", 1),
    /** A clo: 0.155 square metre kelvin per watt. NIST Special Publication 811, appendix B.9, prints 1.55E-01 m²·K/W for the clo. */
    CLO(Quantity.INSULATION, "clo", 0.155),

    /** Pascal second: the SI unit of dynamic viscosity. NIST Special Publication 330, section 2, table 6, for dynamic viscosity. */
    PASCAL_SECOND(Quantity.VISCOSITY, "Pa·s", 1),
    /** A poise: 0.1 pascal second. NIST Special Publication 811, appendix B.9, prints 1.0E-01 Pa·s for the poise (P). */
    POISE(Quantity.VISCOSITY, "P", 0.1),

    /** Mole per cubic metre: the SI unit of amount-of-substance concentration. NIST Special Publication 330, section 2, table 5. */
    MOLE_PER_CUBIC_METRE(Quantity.AMOUNT_CONCENTRATION, "mol/m³", 1),
    /** Mole per litre: 1,000 mole per cubic metre. NIST Special Publication 330, section 2, for the mole per cubic metre. */
    MOLE_PER_LITRE(Quantity.AMOUNT_CONCENTRATION, "mol/L", 1e3),

    /** The unit one: a share expressed as the number 1. NIST Special Publication 811, chapter 7, section 7.10. */
    ONE(Quantity.FRACTION, "1", 1),
    /** Percent: the symbol % means 0.01. NIST Special Publication 811, chapter 7, section 7.10.2. */
    PERCENT(Quantity.FRACTION, "%", 0.01),
    /** Part per million: 1e-6. NIST Special Publication 330, section 5. */
    PART_PER_MILLION(Quantity.FRACTION, "ppm", 1e-6),

    /** A bit. NIST, physics.nist.gov/cuu/Units/binary.html, for the byte and the binary prefixes. */
    BIT(Quantity.DATA_SIZE, "bit", 1),
    /** A byte: 8 bits. NIST, physics.nist.gov/cuu/Units/binary.html. */
    BYTE(Quantity.DATA_SIZE, "B", 8),
    /** A kilobyte: 1,000 bytes, not 1,024. NIST, physics.nist.gov/cuu/Units/binary.html. */
    KILOBYTE(Quantity.DATA_SIZE, "kB", 8e3),
    /** A kibibyte: 1,024 bytes. NIST, physics.nist.gov/cuu/Units/binary.html. */
    KIBIBYTE(Quantity.DATA_SIZE, "KiB", 8 * 1024),
    /** A megabyte: 1,000,000 bytes. NIST, physics.nist.gov/cuu/Units/binary.html. */
    MEGABYTE(Quantity.DATA_SIZE, "MB", 8e6),
    /** A mebibyte: 1,048,576 bytes. NIST, physics.nist.gov/cuu/Units/binary.html. */
    MEBIBYTE(Quantity.DATA_SIZE, "MiB", 8 * 1048576);

    /** What a unit measures. */
    public enum Quantity {
        TEMPERATURE,
        PRESSURE,
        /** May be below 0: energy that is given off. */
        ENERGY,
        /** May be below 0: power that is given off. */
        POWER,
        LENGTH,
        MASS,
        TIME,
        ABSORBED_DOSE,
        DOSE_EQUIVALENT,
        ACTIVITY,
        ABSORBED_DOSE_RATE,
        DOSE_EQUIVALENT_RATE,
        IRRADIANCE,
        SOLID_ANGLE,
        LUMINOUS_INTENSITY,
        LUMINOUS_FLUX,
        ILLUMINANCE,
        LUMINANCE,
        /** May be below 0: a change of temperature, not a temperature. */
        TEMPERATURE_DIFFERENCE,
        /** Not below 0: joule per kilogram and kelvin. */
        SPECIFIC_HEAT,
        /** Not below 0: heat to warm, melt or boil each kilogram. */
        HEAT_PER_MASS,
        AREA,
        VOLUME,
        SPEED,
        ACCELERATION,
        DENSITY,
        /** May be below 0: flow the other way. */
        VOLUME_FLOW,
        /** May be below 0: flow the other way. */
        MASS_FLOW,
        FORCE,
        TORQUE,
        ANGULAR_SPEED,
        ANGLE,
        /** May be below 0: current that goes the other way. */
        ELECTRIC_CURRENT,
        /** May be below 0: the kind of charge. */
        ELECTRIC_CHARGE,
        /** May be below 0: the direction of the voltage. */
        VOLTAGE,
        CAPACITANCE,
        RESISTANCE,
        CONDUCTANCE,
        /** May be below 0: the direction of the flux. */
        MAGNETIC_FLUX,
        /** May be below 0: the direction of the field. */
        MAGNETIC_FIELD,
        INDUCTANCE,
        AMOUNT_OF_SUBSTANCE,
        FREQUENCY,
        CATALYTIC_ACTIVITY,
        /** May be below 0: movement the other way. */
        MOMENTUM,
        HEAT_CAPACITY,
        HEAT_CONDUCTION,
        INSULATION,
        VISCOSITY,
        AMOUNT_CONCENTRATION,
        FRACTION,
        DATA_SIZE
    }

    /** Kinds that may be below 0. Every other kind stops at 0. */
    private static final EnumSet<Quantity> MAY_BE_BELOW_ZERO = EnumSet.of(
            Quantity.ENERGY,
            Quantity.POWER,
            Quantity.TEMPERATURE_DIFFERENCE,
            Quantity.SPEED,
            Quantity.ACCELERATION,
            Quantity.VOLUME_FLOW,
            Quantity.MASS_FLOW,
            Quantity.FORCE,
            Quantity.TORQUE,
            Quantity.ANGULAR_SPEED,
            Quantity.ANGLE,
            Quantity.ELECTRIC_CURRENT,
            Quantity.ELECTRIC_CHARGE,
            Quantity.VOLTAGE,
            Quantity.MAGNETIC_FLUX,
            Quantity.MAGNETIC_FIELD,
            Quantity.MOMENTUM);

    private final Quantity quantity;
    private final String symbol;
    private final double size;
    private final double absoluteZero;

    Unit(Quantity quantity, String symbol, double size) {
        this(quantity, symbol, size, 0);
    }

    /** @param absoluteZero how far 0 K is below this unit's own zero */
    Unit(Quantity quantity, String symbol, double size, double absoluteZero) {
        this.quantity = quantity;
        this.symbol = symbol;
        this.size = size;
        this.absoluteZero = absoluteZero;
    }

    public Quantity quantity() {
        return quantity;
    }

    /** @return the unit as shown after a number, for example {@code kPa} */
    public String symbol() {
        return symbol;
    }

    /**
     * @param value a value in this unit
     * @return the same in the SI unit
     * @throws DomainException if it is not finite, or below zero where that cannot be
     */
    public double toSi(double value) {
        return checked((value + absoluteZero) * size);
    }

    /**
     * @param value a value in the SI unit
     * @return the same in this unit
     * @throws DomainException if it is not finite, or below zero where that cannot be
     */
    public double fromSi(double value) {
        return checked(value) / size - absoluteZero;
    }

    /**
     * @param other the unit to convert to
     * @param value a value in this unit
     * @return the same in the other unit
     * @throws DomainException if the units measure different things, or the value cannot be
     */
    public double to(Unit other, double value) {
        if (quantity != other.quantity) {
            throw new DomainException("cannot convert " + quantity + " to " + other.quantity);
        }
        return other.fromSi(toSi(value));
    }

    private double checked(double si) {
        String name = quantity.name().toLowerCase(Locale.ROOT);
        return MAY_BE_BELOW_ZERO.contains(quantity) ? Guard.finite(si, name) : Guard.zeroOrMore(si, name);
    }
}
