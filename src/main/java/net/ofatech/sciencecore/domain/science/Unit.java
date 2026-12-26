package net.ofatech.sciencecore.domain.science;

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

    /** Energy of radiation taken in by each kilogram. NIST Special Publication 330, section 2, for all three. */
    GRAY(Quantity.ABSORBED_DOSE, "Gy", 1),
    /** A dose weighed by the harm it does. Also J/kg, but never the same as a gray. */
    SIEVERT(Quantity.DOSE_EQUIVALENT, "Sv", 1),
    /** One decay a second. */
    BECQUEREL(Quantity.ACTIVITY, "Bq", 1),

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
    BTU_PER_POUND(Quantity.HEAT_PER_MASS, "Btu/lb", 2326);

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
        /** May be below 0: a change of temperature, not a temperature. */
        TEMPERATURE_DIFFERENCE,
        /** Not below 0: joule per kilogram and kelvin. */
        SPECIFIC_HEAT,
        /** Not below 0: heat to warm, melt or boil each kilogram. */
        HEAT_PER_MASS
    }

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
        return quantity == Quantity.ENERGY || quantity == Quantity.POWER || quantity == Quantity.TEMPERATURE_DIFFERENCE
                ? Guard.finite(si, name)
                : Guard.zeroOrMore(si, name);
    }
}
