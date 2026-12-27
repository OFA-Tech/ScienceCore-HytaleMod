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
    /** Distance light travels in one second: exactly 299 792 458 m. NIST Special Publication 330, section 2. Our symbol. */
    LIGHT_SECOND(Quantity.LENGTH, "ls", Constants.LIGHT_SPEED),
    /** Distance light travels in one minute: exactly 17 987 547 480 m. NIST Special Publication 330, section 2. Our symbol. */
    LIGHT_MINUTE(Quantity.LENGTH, "lmin", Constants.LIGHT_SPEED * 60),

    KILOGRAM(Quantity.MASS, "kg", 1),
    GRAM(Quantity.MASS, "g", 1e-3),
    TONNE(Quantity.MASS, "t", 1e3),
    POUND(Quantity.MASS, "lb", 0.4535924),
    /** The unified atomic mass unit. NIST, CODATA 2022, physics.nist.gov/cuu/Constants/Table/allascii.txt. */
    ATOMIC_MASS_UNIT(Quantity.MASS, "u", 1.66053906892e-27),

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
    /** The speed of light in vacuum: exactly 299 792 458 m/s. NIST Special Publication 330, section 2. */
    LIGHT_SPEED(Quantity.SPEED, "c", Constants.LIGHT_SPEED),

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
    MEBIBYTE(Quantity.DATA_SIZE, "MiB", 8 * 1048576),

    /** NIST Special Publication 811, chapter 4 table 4, energy density. */
    JOULE_PER_CUBIC_METRE(Quantity.ENERGY_DENSITY, "J/m³", 1),
    /** NIST Special Publication 811, chapter 4 tables 4 and 5 for joule per cubic metre and mega; NIST Special Publication 811, appendix B.9 for the litre (0.001 cubic metre). */
    MEGAJOULE_PER_LITRE(Quantity.ENERGY_DENSITY, "MJ/L", 1e9),
    /** NIST Special Publication 811, appendix B.9, Available Energy, for the International Table Btu per cubic foot. */
    BTU_PER_CUBIC_FOOT(Quantity.ENERGY_DENSITY, "Btu/ft³", BTU.size / CUBIC_FOOT.size),

    /** NIST Special Publication 811, chapter 4 table 4, surface tension. */
    NEWTON_PER_METRE(Quantity.SURFACE_TENSION, "N/m", 1),
    /** NIST Special Publication 811, chapter 4 tables 4 and 5 for newton per metre and milli. */
    MILLINEWTON_PER_METRE(Quantity.SURFACE_TENSION, "mN/m", 1e-3),

    /** NIST Special Publication 811, appendix B.9, Force Divided by Length, for newton per metre; NIST Special Publication 811, chapter 4 table 5 for kilo. */
    KILONEWTON_PER_METRE(Quantity.FORCE_PER_LENGTH, "kN/m", 1e3),
    /** NIST Special Publication 811, appendix B.9, Force Divided by Length, for pound-force per foot. */
    POUND_FORCE_PER_FOOT(Quantity.FORCE_PER_LENGTH, "lbf/ft", POUND_FORCE.size / FOOT.size),

    /** NIST Special Publication 811, appendix B.9, Density of Heat, for joule per square metre. */
    JOULE_PER_SQUARE_METRE(Quantity.ENERGY_PER_AREA, "J/m²", 1),
    /** NIST Special Publication 811, appendix B.9, Density of Heat, for the langley (one thermochemical calorie per square centimetre). Ly is our symbol. */
    LANGLEY(Quantity.ENERGY_PER_AREA, "Ly", 4.184e4),

    /** NIST Special Publication 811, appendix B.9, Kinematic Viscosity, for square metre per second. */
    SQUARE_METRE_PER_SECOND(Quantity.KINEMATIC_VISCOSITY, "m²/s", 1),
    /** NIST Special Publication 811, appendix B.9, Kinematic Viscosity, for the stokes. */
    STOKES(Quantity.KINEMATIC_VISCOSITY, "St", 1e-4),
    /** NIST Special Publication 811, appendix B.9, Kinematic Viscosity, for the centistokes. */
    CENTISTOKES(Quantity.KINEMATIC_VISCOSITY, "cSt", 1e-6),

    /** NIST Special Publication 811, appendix B.9, Thermal Diffusivity, for square metre per second; NIST Special Publication 811, chapter 4 table 5 for milli applied to both lengths. */
    SQUARE_MILLIMETRE_PER_SECOND(Quantity.THERMAL_DIFFUSIVITY, "mm²/s", 1e-6),
    /** NIST Special Publication 811, appendix B.9, Thermal Diffusivity, for square foot per hour. */
    SQUARE_FOOT_PER_HOUR(Quantity.THERMAL_DIFFUSIVITY, "ft²/h", SQUARE_FOOT.size / HOUR.size),

    /** NIST Special Publication 811, chapter 4 table 4, angular acceleration. */
    RADIAN_PER_SECOND_SQUARED(Quantity.ANGULAR_ACCELERATION, "rad/s²", 1),
    /** NIST Special Publication 811, appendix B.9, Angle, for degree to radian; the seconds are unchanged. */
    DEGREE_PER_SECOND_SQUARED(Quantity.ANGULAR_ACCELERATION, "°/s²", DEGREE.size),

    /** NIST Special Publication 811, appendix B.9, Mass and Moment of Inertia, for kilogram metre squared. */
    KILOGRAM_SQUARE_METRE(Quantity.MOMENT_OF_INERTIA, "kg·m²", 1),
    /** NIST Special Publication 811, appendix B.9, Mass and Moment of Inertia, for pound foot squared. */
    POUND_SQUARE_FOOT(Quantity.MOMENT_OF_INERTIA, "lb·ft²", POUND.size * SQUARE_FOOT.size),

    /** NIST Special Publication 811, appendix B.9, Area and Second Moment of Area, for metre to the fourth power. */
    METRE_TO_THE_FOURTH(Quantity.SECOND_MOMENT_OF_AREA, "m⁴", 1),
    /** NIST Special Publication 811, appendix B.9, Area and Second Moment of Area, for inch to the fourth power. */
    INCH_TO_THE_FOURTH(Quantity.SECOND_MOMENT_OF_AREA, "in⁴", Math.pow(INCH.size, 4)),

    /** NIST Special Publication 330, section 2 table 2 for kelvin, used here as a reciprocal temperature interval. */
    PER_KELVIN(Quantity.THERMAL_EXPANSION, "K⁻¹", 1),
    /** NIST Special Publication 330, section 2 table 2 for metre and kelvin; NIST Special Publication 811, chapter 4 table 5 for micro. */
    MICROMETRE_PER_METRE_KELVIN(Quantity.THERMAL_EXPANSION, "µm/(m·K)", 1e-6),
    /** NIST Special Publication 811, appendix B.9, Temperature Interval, for 5/9 K per degree Fahrenheit, inverted here. */
    PER_DEGREE_FAHRENHEIT(Quantity.THERMAL_EXPANSION, "°F⁻¹", 1 / FAHRENHEIT_DIFFERENCE.size),

    /** NIST Special Publication 811, appendix B.9, Coefficient of Heat Transfer, for watt per square metre kelvin. */
    WATT_PER_SQUARE_METRE_KELVIN(Quantity.HEAT_TRANSFER, "W/(m²·K)", 1),
    /** NIST Special Publication 811, appendix B.9, Coefficient of Heat Transfer, for the International Table Btu per hour square foot degree Fahrenheit. */
    BTU_PER_HOUR_SQUARE_FOOT_FAHRENHEIT(Quantity.HEAT_TRANSFER, "Btu/(h·ft²·°F)", 5.678263),

    /** NIST Special Publication 811, appendix B.9, Thermal Resistance, for kelvin per watt. */
    KELVIN_PER_WATT(Quantity.THERMAL_RESISTANCE, "K/W", 1),
    /** NIST Special Publication 811, appendix B.9, Thermal Resistance, for degree Fahrenheit hour per International Table Btu. */
    FAHRENHEIT_HOUR_PER_BTU(Quantity.THERMAL_RESISTANCE, "°F·h/Btu", FAHRENHEIT_DIFFERENCE.size * HOUR.size / BTU.size),

    /** NIST Special Publication 811, chapter 4 table 4, electric field strength. */
    VOLT_PER_METRE(Quantity.ELECTRIC_FIELD, "V/m", 1),
    /** NIST Special Publication 811, chapter 4 tables 4 and 5 for volt per metre and kilo. */
    KILOVOLT_PER_METRE(Quantity.ELECTRIC_FIELD, "kV/m", 1e3),

    /** NIST Special Publication 811, chapter 4 table 2, magnetic field strength. */
    AMPERE_PER_METRE(Quantity.MAGNETIC_FIELD_STRENGTH, "A/m", 1),
    /** NIST Special Publication 811, appendix B.9, Electricity and Magnetism, for the oersted. */
    OERSTED(Quantity.MAGNETIC_FIELD_STRENGTH, "Oe", 7.957747e1),

    /** NIST Special Publication 811, appendix B.9, Electricity and Magnetism, for ohm metre. */
    OHM_METRE(Quantity.RESISTIVITY, "Ω·m", 1),
    /** NIST Special Publication 811, appendix B.9, Electricity and Magnetism, for ohm centimetre. */
    OHM_CENTIMETRE(Quantity.RESISTIVITY, "Ω·cm", 1e-2),

    /** NIST Special Publication 330, section 2 tables 2 and 4 for metre and siemens. */
    SIEMENS_PER_METRE(Quantity.CONDUCTIVITY, "S/m", 1),
    /** NIST Special Publication 330, section 2 tables 2 and 4 for metre and siemens; NIST Special Publication 811, chapter 4 table 5 for centi in the denominator. */
    SIEMENS_PER_CENTIMETRE(Quantity.CONDUCTIVITY, "S/cm", 1e2),

    /** NIST Special Publication 811, chapter 4 table 2, current density. */
    AMPERE_PER_SQUARE_METRE(Quantity.CURRENT_DENSITY, "A/m²", 1),
    /** NIST Special Publication 811, chapter 4 tables 2 and 5 for ampere per square metre and milli applied to both lengths in the denominator. */
    AMPERE_PER_SQUARE_MILLIMETRE(Quantity.CURRENT_DENSITY, "A/mm²", 1e6),

    /** NIST Special Publication 811, chapter 4 table 4, electric charge density. */
    COULOMB_PER_CUBIC_METRE(Quantity.CHARGE_DENSITY, "C/m³", 1),

    /** NIST Special Publication 811, chapter 4 table 4 lists both surface charge density and electric flux density with this same unit. */
    COULOMB_PER_SQUARE_METRE(Quantity.CHARGE_PER_AREA, "C/m²", 1),

    /** NIST Special Publication 811, chapter 4 table 4, permittivity. */
    FARAD_PER_METRE(Quantity.PERMITTIVITY, "F/m", 1),

    /** NIST Special Publication 330, section 2 table 6, magnetic permeability. */
    HENRY_PER_METRE(Quantity.PERMEABILITY, "H/m", 1),

    /** NIST Special Publication 811, chapter 4 section 4.2 gives kilogram per mole as the example for molar mass. */
    KILOGRAM_PER_MOLE(Quantity.MOLAR_MASS, "kg/mol", 1),
    /** NIST Special Publication 811, chapter 4 section 4.2 for kilogram per mole and table 5 for kilo. */
    GRAM_PER_MOLE(Quantity.MOLAR_MASS, "g/mol", 1e-3),

    /** NIST Special Publication 811, chapter 4 table 4, molar energy. A reaction can give or take heat. */
    JOULE_PER_MOLE(Quantity.MOLAR_ENERGY, "J/mol", 1),
    /** NIST Special Publication 811, chapter 4 tables 4 and 5 for joule per mole and kilo. */
    KILOJOULE_PER_MOLE(Quantity.MOLAR_ENERGY, "kJ/mol", 1e3),
    /** NIST Special Publication 811, appendix B.9, Energy, for the thermochemical kilocalorie; NIST Special Publication 811, chapter 4 table 4 for joule per mole. */
    KILOCALORIE_PER_MOLE(Quantity.MOLAR_ENERGY, "kcal/mol", 4184),

    /** NIST Special Publication 811, chapter 4 table 4, molar heat capacity. */
    JOULE_PER_MOLE_KELVIN(Quantity.MOLAR_HEAT_CAPACITY, "J/(mol·K)", 1),

    /** NIST Special Publication 811, chapter 4 table 4, X-ray and gamma-ray exposure. */
    COULOMB_PER_KILOGRAM(Quantity.EXPOSURE, "C/kg", 1),
    /** NIST Special Publication 811, appendix B.9, Radiology, for the roentgen. */
    ROENTGEN(Quantity.EXPOSURE, "R", 2.58e-4),

    /** NIST Special Publication 811, chapter 4 table 4, radiant intensity. */
    WATT_PER_STERADIAN(Quantity.RADIANT_INTENSITY, "W/sr", 1),

    /** NIST Special Publication 811, chapter 4 table 4, radiance. */
    WATT_PER_SQUARE_METRE_STERADIAN(Quantity.RADIANCE, "W/(m²·sr)", 1),

    /** NIST Special Publication 811, chapter 4 table 4, catalytic activity concentration. */
    KATAL_PER_CUBIC_METRE(Quantity.CATALYTIC_CONCENTRATION, "kat/m³", 1),

    /** NIST Special Publication 811, chapter 4 table 2, wavenumber. */
    PER_METRE(Quantity.WAVENUMBER, "m⁻¹", 1),
    /** NIST Special Publication 811, appendix B.9, Length, prints this as the kayser (K). We use cm⁻¹ because K means kelvin. */
    PER_CENTIMETRE(Quantity.WAVENUMBER, "cm⁻¹", 1e2),

    /** NIST Special Publication 811, chapter 4 table 2, specific volume. */
    CUBIC_METRE_PER_KILOGRAM(Quantity.SPECIFIC_VOLUME, "m³/kg", 1),
    /** NIST Special Publication 811, chapter 4 table 2 for cubic metre per kilogram; NIST Special Publication 811, appendix B.9, Volume, for the litre. */
    LITRE_PER_KILOGRAM(Quantity.SPECIFIC_VOLUME, "L/kg", 1e-3),

    /** NIST Special Publication 330, section 2 table 5, surface density. */
    KILOGRAM_PER_SQUARE_METRE(Quantity.MASS_PER_AREA, "kg/m²", 1),
    /** NIST Special Publication 330, section 2 table 5 for surface density; NIST Special Publication 811, chapter 4 table 5 for kilo. */
    GRAM_PER_SQUARE_METRE(Quantity.MASS_PER_AREA, "g/m²", 1e-3),
    /** NIST Special Publication 811, appendix B.9, Mass Divided by Area, for pound per square foot. */
    POUND_PER_SQUARE_FOOT(Quantity.MASS_PER_AREA, "lb/ft²", POUND.size / SQUARE_FOOT.size),

    /** NIST Special Publication 811, appendix B.9, Mass Divided by Length, for kilogram per metre. */
    KILOGRAM_PER_METRE(Quantity.MASS_PER_LENGTH, "kg/m", 1),
    /** NIST Special Publication 811, appendix B.9, Mass Divided by Length, for tex. */
    TEX(Quantity.MASS_PER_LENGTH, "tex", 1e-6),
    /** NIST Special Publication 811, appendix B.9, Mass Divided by Length, for pound per foot. */
    POUND_PER_FOOT(Quantity.MASS_PER_LENGTH, "lb/ft", POUND.size / FOOT.size),

    /** NIST Special Publication 811, appendix B.9, Fuel Consumption, prints kilometre per litre and metre per cubic metre; Volume gives the litre, and NIST Special Publication 811, chapter 4 table 5 gives kilo. */
    KILOMETRE_PER_LITRE(Quantity.DISTANCE_PER_VOLUME, "km/L", 1e6),
    /** NIST Special Publication 811, appendix B.9, Fuel Consumption, for miles per US gallon (mpg). We add US to distinguish the gallon. */
    MILE_PER_US_GALLON(Quantity.DISTANCE_PER_VOLUME, "mpg US", MILE.size / US_GALLON.size);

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
        DATA_SIZE,
        ENERGY_DENSITY,
        SURFACE_TENSION,
        FORCE_PER_LENGTH,
        ENERGY_PER_AREA,
        KINEMATIC_VISCOSITY,
        THERMAL_DIFFUSIVITY,
        ANGULAR_ACCELERATION,
        MOMENT_OF_INERTIA,
        SECOND_MOMENT_OF_AREA,
        THERMAL_EXPANSION,
        HEAT_TRANSFER,
        THERMAL_RESISTANCE,
        ELECTRIC_FIELD,
        MAGNETIC_FIELD_STRENGTH,
        RESISTIVITY,
        CONDUCTIVITY,
        CURRENT_DENSITY,
        CHARGE_DENSITY,
        CHARGE_PER_AREA,
        PERMITTIVITY,
        PERMEABILITY,
        MOLAR_MASS,
        MOLAR_ENERGY,
        MOLAR_HEAT_CAPACITY,
        EXPOSURE,
        RADIANT_INTENSITY,
        RADIANCE,
        CATALYTIC_CONCENTRATION,
        WAVENUMBER,
        SPECIFIC_VOLUME,
        MASS_PER_AREA,
        MASS_PER_LENGTH,
        DISTANCE_PER_VOLUME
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
            Quantity.MOMENTUM,
            Quantity.ANGULAR_ACCELERATION,
            Quantity.THERMAL_EXPANSION,
            Quantity.ELECTRIC_FIELD,
            Quantity.MAGNETIC_FIELD_STRENGTH,
            Quantity.CURRENT_DENSITY,
            Quantity.CHARGE_DENSITY,
            Quantity.CHARGE_PER_AREA,
            Quantity.MOLAR_ENERGY);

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
     * @throws DomainException if the input or result is not finite, or the SI input is below zero where that cannot be
     */
    public double fromSi(double value) {
        return Guard.finite(
                checked(value) / size - absoluteZero, quantity.name().toLowerCase(Locale.ROOT));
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
