# Calculations

For mod authors: science formulas in plain Java. They also work without a server, for example in your unit tests. Each
formula names its source in its javadoc and is tested against a published example or a known value.

```java
Calculations science = ScienceCoreApi.get().calculations(); // or Calculations.get(), without a server
double kelvin = science.heat().sunlitTemperature(1361); // sunlight at the Earth, in W/m2
double celsius = Unit.CELSIUS.fromSi(kelvin); // about 120
GasShare oxygen = science.gas().share(Map.of("N2", 0.7), "O2"); // not listed: from 0 to 0.3, not 0
```

| Formula | Gives |
|---|---|
| `heat().energyToWarm` | Energy to bring a mass from one temperature to another |
| `heat().radiated` | Heat that a warm surface gives off |
| `heat().sunlitTemperature` | Temperature of a surface in sunlight |
| `gas().pressure` | Pressure of an ideal gas |
| `gas().volume` | Volume of an ideal gas |
| `gas().temperature` | Temperature of an ideal gas |
| `gas().moles` | Amount of an ideal gas |
| `gas().share` | The least and the most of one gas in a mix |
| `gas().partialPressure` | The part of the pressure that one gas makes |
| `gravity().atSurface` | Gravity on the surface of a planet |
| `gravity().atDistance` | Gravity farther out |
| `gravity().weight` | Weight of a mass |
| `gravity().fallTime` | Time to fall from a height, without air |
| `gravity().fallSpeed` | Speed at the end of that fall |
| `gravity().escapeSpeed` | Speed needed to leave a planet |
| `orbits().period` | Time of one orbit |
| `orbits().circularSpeed` | Speed on a round orbit |
| `orbits().synchronousAltitude` | Height at which a satellite stays above the same spot; empty if there is none |
| `light().sunlight` | Sunlight at a distance from a star |
| `light().apparentRadius` | How big a ball looks in the sky |
| `light().covered` | Share of one disc that another covers, as in an eclipse |
| `radiation().atDistance` | Radiation at another distance from a small source |
| `radiation().left` | What is left of a radioactive material after some time |
| `radiation().behindShield` | Radiation behind a shield, for a narrow beam |

## Units

Everything goes in and comes out in SI units. `Unit` converts others:

- Temperature: `KELVIN`, `CELSIUS`, `FAHRENHEIT`
- Temperature difference: `KELVIN_DIFFERENCE`, `CELSIUS_DIFFERENCE`, `FAHRENHEIT_DIFFERENCE`. No zero is moved
- Pressure: `PASCAL`, `KILOPASCAL`, `BAR`, `ATMOSPHERE`, `PSI`, `MILLIMETRE_OF_MERCURY`
- Energy: `JOULE`, `KILOJOULE`, `KILOWATT_HOUR`, `CALORIE`, `BTU`
- Power: `WATT`, `KILOWATT`, `HORSEPOWER`
- Length: `METRE`, `CENTIMETRE`, `KILOMETRE`, `INCH`, `FOOT`, `MILE`, `ASTRONOMICAL_UNIT`, `LIGHT_YEAR`
- Mass: `KILOGRAM`, `GRAM`, `TONNE`, `POUND`
- Time: `SECOND`, `MINUTE`, `HOUR`, `DAY`
- Radiation: `GRAY`, `SIEVERT`, `BECQUEREL`. They do not convert into each other
- Specific heat: `JOULE_PER_KILOGRAM_KELVIN`, `KILOJOULE_PER_KILOGRAM_KELVIN`, `CALORIE_PER_GRAM_CELSIUS`, `BTU_PER_POUND_FAHRENHEIT`
- Heat to warm, melt or boil each kilogram: `JOULE_PER_KILOGRAM`, `KILOJOULE_PER_KILOGRAM`, `MEGAJOULE_PER_KILOGRAM`, `BTU_PER_POUND`. J/kg, like the gray, but never the same as one
- Area: `SQUARE_METRE`, `SQUARE_CENTIMETRE`, `SQUARE_KILOMETRE`, `HECTARE`, `ACRE`, `SQUARE_FOOT`
- Volume: `CUBIC_METRE`, `LITRE`, `MILLILITRE`, `US_GALLON`, `UK_GALLON`, `CUBIC_FOOT`, `BARREL`. It never converts to mass
- Speed: `METRE_PER_SECOND`, `KILOMETRE_PER_HOUR`, `MILE_PER_HOUR`, `KNOT`
- Acceleration: `METRE_PER_SECOND_SQUARED`, `STANDARD_GRAVITY`. Its symbol is `gₙ`, not the gram's `g`
- Density: `KILOGRAM_PER_CUBIC_METRE`, `GRAM_PER_CUBIC_CENTIMETRE`, `POUND_PER_CUBIC_FOOT`
- Volume flow: `CUBIC_METRE_PER_SECOND`, `LITRE_PER_SECOND`, `LITRE_PER_MINUTE`, `CUBIC_FOOT_PER_MINUTE`
- Mass flow: `KILOGRAM_PER_SECOND`, `TONNE_PER_HOUR`
- Force: `NEWTON`, `KILONEWTON`, `KILOGRAM_FORCE`, `POUND_FORCE`
- Torque: `NEWTON_METRE`, `POUND_FORCE_FOOT`. N·m as torque, never energy (J)
- Angular speed: `RADIAN_PER_SECOND`, `REVOLUTION_PER_MINUTE`. rad/s, never activity (Bq)
- Angle: `RADIAN`, `DEGREE`, `REVOLUTION`

Energy, power, temperature difference, speed, acceleration, volume flow, mass flow, force, torque, angular speed and angle
may be below 0. Every other kind stops at 0. Torque and energy stay apart, and so do angular speed and activity.

Impossible input, such as a temperature below absolute zero, is refused with an error that names the value. When you do
not know a value, skip the calculation. Never pass 0 for it. The
[API guide](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/main/docs/api.md) has an example, and the web address
of each source.
