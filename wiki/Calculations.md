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
| `heat().energyToWarmAndChange` | Energy to warm something to where it melts or boils, and then to melt or boil all of it |
| `heat().radiated` | Heat that a warm surface gives off |
| `heat().sunlitTemperature` | Temperature of a surface in sunlight |
| `heat().throughWall` | Steady heat in W through a flat wall, from the temperatures of its two surfaces |
| `heat().intoFluid` | Heat in W from a surface into air or liquid, with a coefficient you give |
| `heat().bestEngine` | Largest share of heat that any engine between two temperatures can turn into work |
| `heat().lengthGrowth` | Growth in length of a solid in m: length times coefficient times warming |
| `heat().volumeGrowth` | Growth in volume of a solid in m3: volume times 3 times coefficient times warming |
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
| `gravity().attraction` | Pull between two masses in newton |
| `orbits().period` | Time of one orbit |
| `orbits().circularSpeed` | Speed on a round orbit |
| `orbits().synchronousAltitude` | Height at which a satellite stays above the same spot; empty if there is none |
| `orbits().nearest` | Smallest distance on an oval orbit |
| `orbits().farthest` | Largest distance on an oval orbit |
| `orbits().placeAt` | Angle and distance of a body on an oval orbit at a time |
| `orbits().meanAngle` | The way back, from the angle to the time |
| `light().sunlight` | Sunlight at a distance from a star |
| `light().apparentRadius` | How big a ball looks in the sky |
| `light().covered` | Share of one disc that another covers, as in an eclipse |
| `light().speedIn` | Light's speed in a material, in m/s |
| `light().imageDistance` | Image distance behind a thin converging lens, in m; empty when there is no image |
| `light().imageSize` | Image size in m, 0 or more; the sign of the image distance gives the orientation |
| `light().mirrorFocalLength` | Focal length of a curved mirror in m |
| `light().bend` | Bending of light at a flat surface: asin(sin(angle) times index divided by new index) |
| `radiation().atDistance` | Radiation at another distance from a small source |
| `radiation().left` | What is left of a radioactive material after some time |
| `radiation().behindShield` | Radiation behind a shield, for a narrow beam |
| `radiation().energyFromMass` | Energy from mass: mass times light speed squared |
| `radiation().missingMass` | Missing mass of an atom: its separate parts minus the whole atom |
| `radiation().bindingEnergy` | Binding energy of an atom: missing mass times light speed squared |
| `sound().pressure` | Sound pressure for a level in decibels |
| `sound().level` | Level in decibels of a sound pressure |
| `sound().sum` | Level in decibels of several sounds together |
| `sound().atDistance` | Sound level at another distance from a small source |
| `sound().speedInGas` | Speed of sound in an ideal gas, in m/s |
| `sound().machNumber` | Mach number: speed divided by the speed of sound |
| `acidity().concentration` | Hydrogen-ion concentration for a pH |
| `acidity().ph` | pH of a hydrogen-ion concentration |
| `fluids().drag` | Drag force in newtons; 0 if any input is 0 |
| `fluids().terminalSpeed` | Speed in m/s at which drag balances weight; 0 with no gravity, otherwise empty if there is no drag |
| `fluids().pressureAtDepth` | Pressure in Pa from the liquid above a point, excluding the air above the surface |
| `fluids().buoyancy` | Upward force in N equal to the weight of the displaced liquid |
| `fluids().volumeFlow` | Volume in m3/s crossing an area |
| `fluids().massFlow` | Mass in kg/s crossing an area |
| `fluids().speedAfterNarrowing` | Average speed in m/s after narrowing or widening a liquid flow without leaks |
| `fluids().pressureAfterSpeedChange` | Absolute pressure in Pa after a change in speed in ideal, level flow |
| `motion().distance` | Signed distance from the start at steady acceleration |
| `motion().stoppingDistance` | Distance at steady slowing; 0 at rest, otherwise empty with no slowing |
| `motion().throwPosition` | Horizontal position at a given time, without air |
| `motion().throwHeight` | Height relative to the launch point at a given time, without air |
| `motion().flightTime` | Time to return to the launch height, empty with no gravity |
| `motion().greatestHeight` | Greatest height above launch, empty with no gravity |
| `motion().range` | Distance on flat ground, empty with no gravity |
| `motion().addSpeeds` | Adds signed speeds on one line, far below light speed |
| `force().fromAcceleration` | Mass times acceleration |
| `force().pressure` | Force in N divided by area in m2, giving Pa |
| `force().momentum` | Mass times signed speed |
| `force().impulse` | Average force times time |
| `force().stoppingForceByDistance` | Average stopping force over a positive distance |
| `force().stoppingForceByTime` | Average stopping force over a positive time |
| `force().stickingCollision` | Common speed after two bodies stick together |
| `force().elasticCollision` | Both speeds after a head-on collision without loss |
| `force().maximumStaticFriction` | Most static friction can hold |
| `force().kineticFriction` | Friction while sliding |
| `force().slopeNormal` | Normal force from weight alone on a slope |
| `force().slopePull` | Downhill pull from weight alone |
| `force().ropeTension` | Tension in an angled rope holding weight, with the sideways pull balanced |
| `force().rocketThrust` | Rocket thrust including the pressure difference |
| `force().lift` | Lift from the supplied coefficient |
| `force().lever` | Load an ideal lever can balance |
| `force().spring` | Force of a stretched straight spring that is not overstretched |
| `force().pulley` | Effort needed to hold a load on an ideal pulley |
| `force().rollingFriction` | Rolling friction in newton: coefficient times normal force |
| `energy().kinetic` | Kinetic energy far below light speed |
| `energy().height` | Energy above a reference level in steady gravity |
| `energy().work` | Work along the force |
| `energy().power` | Average power from work and time |
| `turning().rimSpeed` | Speed at the rim from turning speed in rad/s and radius |
| `turning().centripetalAcceleration` | Acceleration towards the centre from speed along the circle |
| `turning().centripetalAccelerationFromTurning` | The same acceleration from turning speed |
| `turning().centripetalForce` | Force towards the centre from speed along the circle |
| `turning().centripetalForceFromTurning` | The same force from turning speed |
| `turning().coriolisForce` | Size of the apparent Coriolis force seen from inside the turning body |
| `turning().spinForGravity` | Turning speed for the wanted acceleration at the rim, radius measured to the feet |
| `turning().torque` | Moment of a force at right angles to its lever arm |
| `turning().turningEnergy` | Energy of a turning body from its moment of inertia |
| `relativity().lightTime` | Light's travel time across a distance in empty space |
| `relativity().shareOfLight` | Speed as a share of light speed, below 1 |
| `relativity().timeFactor` | Time dilation factor, 1 at rest and growing near light speed |
| `relativity().gravityTimeShift` | Fraction a higher clock runs faster, weak gravity such as planets only |
| `relativity().shorterLength` | Length contraction at speed |
| `relativity().kineticEnergy` | Kinetic energy near light speed, energy at rest left out |
| `relativity().addSpeeds` | Combined speed on one line, up to and including light speed |
| `swinging().angleAt` | Angle of a small swing at a time |
| `swinging().bodyPeriod` | Period of a real body swinging about the axis it hangs from |
| `swinging().dyingPeriod` | Period of a small swing that dies out |
| `swinging().dyingSize` | Size of a swing that dies out, after a time |
| `swinging().exactPeriod` | Exact period of a swing, below 180 degrees |
| `swinging().largeSwingPeriod` | Period of a large swing, up to 60 degrees |
| `swinging().lengthForPeriod` | Length for a wanted period |
| `swinging().period` | Period of a small swing |
| `swinging().speedAt` | Speed of a small swing at a time |
| `swinging().springPeriod` | Period of a mass on a straight spring |
| `swinging().turningSpringPeriod` | Period of a turning spring |
| `waves().lightDoppler` | Received frequency from the light Doppler shift in a straight line |
| `waves().soundDoppler` | Received frequency from a moving sound source, slower than sound, to a listener standing still |
| `waves().wavelength` | Wavelength: speed divided by frequency |
| `electricity().voltage` | Voltage in volt: current times resistance |
| `electricity().current` | Current in ampere: voltage divided by resistance |
| `electricity().resistance` | Resistance in ohm: voltage divided by current |
| `electricity().power` | Power in watt: voltage times current |
| `electricity().wireHeat` | Heat from a wire in watt: current squared times resistance |
| `electricity().wireResistance` | Resistance of a wire in ohm: resistivity times length divided by area |
| `electricity().warmResistance` | Resistance after warming in ohm |
| `electricity().inRow` | Resistances in a row in ohm: the sum |
| `electricity().sideBySide` | Resistances side by side in ohm: one over the total is the sum of one over each |
| `electricity().charge` | Charge in coulomb: capacitance times voltage |
| `electricity().chargeForce` | Force between two small charged bodies in newton |
| `electricity().capacitorEnergy` | Energy held by a capacitor in joule: one half times capacitance times voltage squared |
| `electricity().coilEnergy` | Energy held by a coil in joule: one half times inductance times current squared |
| `electricity().capacitorTime` | Time constant of a resistor and capacitor in seconds: resistance times capacitance |
| `electricity().coilTime` | Time constant of a coil and resistor in seconds: inductance divided by resistance |
| `electricity().charging` | Charging from empty: final value times (1 minus e to the minus time over time constant) |
| `electricity().emptying` | Emptying: start value times e to the minus time over time constant |
| `magnetism().fieldFromFlux` | Magnetic flux density in tesla: flux divided by area |
| `magnetism().coilStrength` | Field strength in ampere per metre in a long coil, away from its ends |
| `magnetism().coilField` | Magnetic field in tesla in a coil: permeability times the field strength of an empty coil |
| `magnetism().voltageFromFlux` | Average voltage in volt while the flux changes |
| `magnetism().voltageFromCurrent` | Average voltage in volt while the current through an inductance changes |
| `magnetism().wireField` | Field around a long straight wire in tesla: permeability times current divided by (2 pi times distance) |
| `magnetism().wireForce` | Force on a wire at right angles to a field in newton: field times current times length |

The centrifugal force seen from inside has the same size as the centripetal force and points outwards, but it is only
apparent. Turning speed is in rad/s. None of the `turning()` calls changes the game.

`relativity()` is for speeds near light speed, exactly 299 792 458 m/s; `energy().kinetic` and `motion().addSpeeds` stay
the ones for ordinary speeds. Speeds at or above light speed are refused, except that `relativity().addSpeeds` may take
and return light speed itself. Light speed plus its exact opposite is refused, because 0 / 0 has no answer. None of the
`relativity()` calls changes the game.

A level throw (angle 0) gives a flight time and range of 0, because both are for landing at launch height. To throw from a
height, use `throwPosition` and `throwHeight`.

The `fluids()` model is for a body falling straight down in still air of one density. Drag grows with the square of
speed. The drag number depends on shape. You need to know it and use the area it was measured with.
You pass gravity: Earth's standard 9.80665 gives the real terminal speed, and Hytale's 32 gives the speed in the
game's scale, about 1.81 times the real speed. A player's own fall in the game has not been proven to follow this
formula. ScienceCore wrote the implementation.

## Units

Everything goes in and comes out in SI units. `Unit` converts others:

- Temperature: `KELVIN`, `CELSIUS`, `FAHRENHEIT`
- Temperature difference: `KELVIN_DIFFERENCE`, `CELSIUS_DIFFERENCE`, `FAHRENHEIT_DIFFERENCE`. No zero is moved
- Pressure: `PASCAL`, `KILOPASCAL`, `BAR`, `ATMOSPHERE`, `PSI`, `MILLIMETRE_OF_MERCURY`, `INCH_OF_MERCURY`
- Energy: `JOULE`, `KILOJOULE`, `KILOWATT_HOUR`, `CALORIE`, `BTU`, `MEGAJOULE`, `ELECTRONVOLT`
- Power: `WATT`, `KILOWATT`, `HORSEPOWER`, `MEGAWATT`, `METRIC_HORSEPOWER`
- Length: `METRE`, `CENTIMETRE`, `KILOMETRE`, `INCH`, `FOOT`, `MILE`, `ASTRONOMICAL_UNIT`, `LIGHT_YEAR`, `LIGHT_SECOND`, `LIGHT_MINUTE`, `MILLIMETRE`, `YARD`, `NAUTICAL_MILE`, `PARSEC`
- Mass: `KILOGRAM`, `GRAM`, `TONNE`, `POUND`, `MILLIGRAM`, `OUNCE`, `CARAT`, `SHORT_TON`, `ATOMIC_MASS_UNIT`
- Time: `SECOND`, `MINUTE`, `HOUR`, `DAY`, `MILLISECOND`, `YEAR`
- Radiation: `GRAY`, `MILLIGRAY`, `RAD` (absorbed dose), `SIEVERT`, `MILLISIEVERT`, `REM` (dose equivalent), `BECQUEREL`, `KILOBECQUEREL`, `CURIE` (activity). Gray and sievert never convert into each other, and a dose never converts into its rate
- Absorbed dose rate: `GRAY_PER_SECOND`, `GRAY_PER_HOUR`
- Dose equivalent rate: `SIEVERT_PER_SECOND`, `MILLISIEVERT_PER_DAY`
- Irradiance: `WATT_PER_SQUARE_METRE`, `KILOWATT_PER_SQUARE_METRE`, for sunlight and heat on a surface
- Solid angle: `STERADIAN`
- Luminous intensity: `CANDELA`
- Luminous flux: `LUMEN`
- Illuminance: `LUX`, `FOOTCANDLE`
- Luminance: `CANDELA_PER_SQUARE_METRE`
- Specific heat: `JOULE_PER_KILOGRAM_KELVIN`, `KILOJOULE_PER_KILOGRAM_KELVIN`, `CALORIE_PER_GRAM_CELSIUS`, `BTU_PER_POUND_FAHRENHEIT`
- Heat to warm, melt or boil each kilogram: `JOULE_PER_KILOGRAM`, `KILOJOULE_PER_KILOGRAM`, `MEGAJOULE_PER_KILOGRAM`, `BTU_PER_POUND`. J/kg, like the gray, but never the same as one
- Area: `SQUARE_METRE`, `SQUARE_CENTIMETRE`, `SQUARE_KILOMETRE`, `HECTARE`, `ACRE`, `SQUARE_FOOT`
- Volume: `CUBIC_METRE`, `LITRE`, `MILLILITRE`, `US_GALLON`, `UK_GALLON`, `CUBIC_FOOT`, `BARREL`. It never converts to mass
- Speed: `METRE_PER_SECOND`, `KILOMETRE_PER_HOUR`, `MILE_PER_HOUR`, `KNOT`, `LIGHT_SPEED` exactly 299 792 458 m/s
- Acceleration: `METRE_PER_SECOND_SQUARED`, `STANDARD_GRAVITY`. Its symbol is `gₙ`, not the gram's `g`
- Density: `KILOGRAM_PER_CUBIC_METRE`, `GRAM_PER_CUBIC_CENTIMETRE`, `POUND_PER_CUBIC_FOOT`, `GRAM_PER_LITRE`
- Volume flow: `CUBIC_METRE_PER_SECOND`, `LITRE_PER_SECOND`, `LITRE_PER_MINUTE`, `CUBIC_FOOT_PER_MINUTE`
- Mass flow: `KILOGRAM_PER_SECOND`, `TONNE_PER_HOUR`
- Force: `NEWTON`, `KILONEWTON`, `KILOGRAM_FORCE`, `POUND_FORCE`
- Torque: `NEWTON_METRE`, `POUND_FORCE_FOOT`. N·m as torque, never energy (J)
- Angular speed: `RADIAN_PER_SECOND`, `REVOLUTION_PER_MINUTE`. rad/s, never activity (Bq)
- Angle: `RADIAN`, `DEGREE`, `REVOLUTION`
- Electric current: `AMPERE`, `MILLIAMPERE`
- Electric charge: `COULOMB`, `AMPERE_HOUR`
- Voltage: `VOLT`, `KILOVOLT`
- Capacitance: `FARAD`, `MICROFARAD`
- Resistance: `OHM`, `KILOHM`
- Conductance: `SIEMENS`
- Magnetic flux: `WEBER`
- Magnetic flux density: `TESLA`, `GAUSS`. Magnetic field strength in A/m is a separate kind
- Inductance: `HENRY`
- Amount of substance: `MOLE`, `KILOMOLE`
- Frequency: `HERTZ`, `KILOHERTZ`; hertz stays apart from activity and angular speed, although all three are "per second"
- Catalytic activity: `KATAL`
- Momentum: `KILOGRAM_METRE_PER_SECOND`
- Heat capacity: `JOULE_PER_KELVIN`
- Heat conduction: `WATT_PER_METRE_KELVIN`
- Insulation: `SQUARE_METRE_KELVIN_PER_WATT`, `CLO`
- Dynamic viscosity: `PASCAL_SECOND`, `POISE`
- Amount concentration: `MOLE_PER_CUBIC_METRE`, `MOLE_PER_LITRE`
- Fraction: `ONE`, `PERCENT`, `PART_PER_MILLION`
- Data size: `BIT`, `BYTE`, `KILOBYTE`, `KIBIBYTE`, `MEGABYTE`, `MEBIBYTE`; a kilobyte is 1,000 bytes and a kibibyte is 1,024 bytes
- Energy density: `JOULE_PER_CUBIC_METRE`, `MEGAJOULE_PER_LITRE`, `BTU_PER_CUBIC_FOOT`; MJ/L is used for fuels in our mods
- Surface tension: `NEWTON_PER_METRE`, `MILLINEWTON_PER_METRE`
- Force per length: `KILONEWTON_PER_METRE`, `POUND_FORCE_PER_FOOT`
- Energy per area: `JOULE_PER_SQUARE_METRE`, `LANGLEY`
- Kinematic viscosity: `SQUARE_METRE_PER_SECOND`, `STOKES`, `CENTISTOKES`
- Thermal diffusivity: `SQUARE_MILLIMETRE_PER_SECOND`, `SQUARE_FOOT_PER_HOUR`
- Angular acceleration: `RADIAN_PER_SECOND_SQUARED`, `DEGREE_PER_SECOND_SQUARED`
- Moment of inertia: `KILOGRAM_SQUARE_METRE`, `POUND_SQUARE_FOOT`
- Second moment of area: `METRE_TO_THE_FOURTH`, `INCH_TO_THE_FOURTH`
- Thermal expansion: `PER_KELVIN`, `MICROMETRE_PER_METRE_KELVIN`, `PER_DEGREE_FAHRENHEIT`
- Heat transfer coefficient: `WATT_PER_SQUARE_METRE_KELVIN`, `BTU_PER_HOUR_SQUARE_FOOT_FAHRENHEIT`; the Btu is the International Table Btu
- Thermal resistance: `KELVIN_PER_WATT`, `FAHRENHEIT_HOUR_PER_BTU`; the Btu is the International Table Btu
- Electric field: `VOLT_PER_METRE`, `KILOVOLT_PER_METRE`
- Magnetic field strength: `AMPERE_PER_METRE`, `OERSTED`
- Resistivity: `OHM_METRE`, `OHM_CENTIMETRE`
- Conductivity: `SIEMENS_PER_METRE`, `SIEMENS_PER_CENTIMETRE`
- Current density: `AMPERE_PER_SQUARE_METRE`, `AMPERE_PER_SQUARE_MILLIMETRE`
- Charge density: `COULOMB_PER_CUBIC_METRE`
- Charge per area: `COULOMB_PER_SQUARE_METRE`; C/m² also measures electric flux density
- Permittivity: `FARAD_PER_METRE`
- Magnetic permeability: `HENRY_PER_METRE`
- Molar mass: `KILOGRAM_PER_MOLE`, `GRAM_PER_MOLE`
- Molar energy: `JOULE_PER_MOLE`, `KILOJOULE_PER_MOLE`, `KILOCALORIE_PER_MOLE`
- Molar heat capacity: `JOULE_PER_MOLE_KELVIN`
- Exposure: `COULOMB_PER_KILOGRAM`, `ROENTGEN`; it never converts to absorbed dose
- Radiant intensity: `WATT_PER_STERADIAN`
- Radiance: `WATT_PER_SQUARE_METRE_STERADIAN`
- Catalytic concentration: `KATAL_PER_CUBIC_METRE`
- Wavenumber: `PER_METRE`, `PER_CENTIMETRE`
- Specific volume: `CUBIC_METRE_PER_KILOGRAM`, `LITRE_PER_KILOGRAM`
- Mass per area: `KILOGRAM_PER_SQUARE_METRE`, `GRAM_PER_SQUARE_METRE`, `POUND_PER_SQUARE_FOOT`
- Mass per length: `KILOGRAM_PER_METRE`, `TEX`, `POUND_PER_FOOT`
- Distance per volume (fuel economy): `KILOMETRE_PER_LITRE`, `MILE_PER_US_GALLON`

Energy, power, temperature difference, speed, acceleration, volume flow, mass flow, force, torque, angular speed, angle,
momentum, electric current, electric charge, voltage, magnetic flux, magnetic flux density, angular acceleration,
thermal expansion, electric field, magnetic field strength, current density, charge density, charge per area and molar
energy may be below 0. Every other kind
stops at 0. Torque and energy stay apart, and so do angular speed and activity. Gray kinds and sievert kinds never convert
into each other, a dose never converts into its rate, watt per square metre never converts to any light unit or to power,
and lux, lumen, candela and candela per square metre never convert into each other: lux counts only what the eye sees, so
it depends on the colour of the light.

Energy density and pressure stay apart, even though J/m³ and Pa have the same dimensions. The same is true of surface
tension, force per length and energy per area, and of kinematic viscosity and thermal diffusivity. Conversions refuse
results too large to store as a finite number.

`sound()` works in decibels with a reference of 20 µPa. That is not the `Volume` of Hytale's sound files: that is a
change in decibels, not a level, so never pass it in (see Hytale's scale below). A pressure of 0 has no level and is
refused; a level below 0 is fine. `acidity()` works in mol/m³, and `MOLE_PER_LITRE` converts it. pH counts the effective
concentration of the acid, which is close to the real one only in thin solutions. Hytale uses neither measure: both
scales are ours.

`sound().sum` gives the level of several sounds together. Levels are never added as plain numbers: two equal levels give about
3.01 dB more. Silence has no level, so an empty list is refused. A source that is silent is left out, never passed as 0,
because 0 dB is a real sound level. ScienceCore's own note, not OSHA's: this holds only for sounds that are not in step
with each other.

`sound().atDistance` gives the sound pressure level at another distance, in metres. Each doubling of distance takes about
6.02 dB. OSHA gives this only for a small source in open space, without walls or other obstructions. ScienceCore's own
note, not OSHA's: loss in the air is not counted.

Impossible input, such as a temperature below absolute zero, is refused with an error that names the value. When you do
not know a value, skip the calculation. Never pass 0 for it. The
[API guide](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/main/docs/api.md) has an example, and the web address
of each source.

## Hytale's scale

`HytaleScale.toGame(unit, value)` turns a real measure into a number for the game, and `toReal(unit, value)` turns it
back. One block is one metre, one played second is one second on the action clock, and one unit of mass is one
kilogram, so the number in the game is the number in the SI unit. That 1 block = 1 metre is our conclusion from
Hytale's own numbers, not something Hytale says. Temperatures come out in kelvin: 20 °C becomes 293.15 K. So 6 ft is
1.8288 blocks, and 100 km/h is 27.7778 blocks per second.

`HytaleScale.basis(quantity)` says where the number for each kind of measure comes from:

| Mark | Meaning | Measures |
|---|---|---|
| `HYTALE` | Hytale's own number | length, mass, time, speed, acceleration, density, angle |
| `MODS` | A number our mods already use | temperature, temperature difference, pressure, energy, power, absorbed dose, dose equivalent, activity, absorbed dose rate, dose equivalent rate, irradiance, heat per mass, heat capacity, volume, volume flow, mass flow, torque, angular speed, energy density |
| `PROPOSED` | Proposed: our own scale, nothing in the game uses it yet, never presented as something Hytale does | specific heat, area, force, solid angle, luminous intensity, luminous flux, illuminance, luminance, electric current, electric charge, voltage, capacitance, resistance, conductance, magnetic flux, magnetic flux density, inductance, amount of substance, frequency, catalytic activity, momentum, heat conduction, insulation, dynamic viscosity, amount concentration, fraction, data size, surface tension, force per length, energy per area, kinematic viscosity, thermal diffusivity, angular acceleration, moment of inertia, second moment of area, thermal expansion, heat transfer coefficient, thermal resistance, electric field, magnetic field strength, resistivity, conductivity, current density, charge density, charge per area, permittivity, magnetic permeability, molar mass, molar energy, molar heat capacity, exposure, radiant intensity, radiance, catalytic concentration, wavenumber, specific volume, mass per area, mass per length, distance per volume (fuel economy) |

Our mods already use MJ/L for fuel energy density. The other new engineering scales are our proposals. Hytale does not use them.

Three things do not follow the plain rule:

- **Calendar time.** One real hour is 2 played minutes at Hytale's normal day, because a day takes 2880 played seconds.
  Call `HytaleScale.calendarSeconds(realSeconds, daySeconds)` with the world's real day length, since admins can change
  it. One real hour with a 2880-second day gives 120 played seconds. `realSeconds(calendarSeconds, daySeconds)` is the
  way back. Both are averages over a whole day.
- **Part of a day.** Day and night can run at different paces. `playedSeconds(timeOfDay, calendarSeconds,
  daytimeSeconds, nighttimeSeconds)` tells how long players wait until the calendar is that much later, and `timeAfter`
  is the way back. With a day of 3456 and a night of 1152 played seconds, two hours from 18:12 take 360 played seconds.
  ScienceCore cannot see a paused calendar, so check that first: while it is paused, the later time never comes.
- **Falling on the ground.** Earth's standard gravity counts as Hytale's 32 blocks per second squared. Call
  `HytaleScale.fallAcceleration(real)` only for things falling on the ground. Machines and formulas use the real
  number, and `toGame(METRE_PER_SECOND_SQUARED, x)` stays 1 to 1. Open space has no gravity, so there is no call for
  it here. The 32 is read from Hytale's server files (0.8.3, `PhysicsConstants.GRAVITY_ACCELERATION`) and is not yet
  proven for a player's own fall in the game. `realGravity(blocks)` is the way back.

Server steps are a different clock from the calendar. `HytaleScale.ticks(seconds, rate)` counts whole steps, rounded up,
so a time above 0 is at least 1 step, and `tickSeconds(ticks, rate)` is the way back. Pass the world's own rate,
`world.getTps()`. On a slow server steps come later than planned, so count seconds unless you must count steps.

Three of Hytale's own numbers have calls too, each with a way back:

| Hytale's number | Call | Way back | Example |
|---|---|---|---|
| Level of a liquid | `liquidVolume(level, maxLevel)`, in m³ | `liquidLevel(volume, maxLevel)`, not rounded | Flowing water at 4 of 8 is 0.5 m³, 500 L. A source is a full block |
| `Volume` of a sound file | `soundPressureRatio(volume)` | `soundVolume(ratio)` | About +6 doubles the sound pressure. -100 or below is silence |
| `Pitch` of a sound file | `frequencyRatio(pitch)` | `soundPitch(ratio)` | +12 doubles the frequency |

`maxLevel` is that liquid's own highest level. That a full block of liquid is 1 m³ is our scale. The volume of a sound file
is a change in decibels, so it does not say how loud the sound is.

`Constants.SUNLIGHT_AT_EARTH` is 1361.0 W/m2, the sunlight near Earth outside the air. `Constants.SUN_POWER` (W),
`Constants.SUN_MASS` (kg), `Constants.EARTH_ORBIT_TIME` (s, 365.256 days) and
`Constants.MOON_DISTANCE` (m) are from NASA's fact sheets. So are `Constants.MOON_RADIUS` (m), `Constants.MOON_MONTH`
(s, 29.53 days from one full moon to the next) and `Gas.EARTH_AIR`, the shares of the gases in the Earth's dry air.
`Constants.BODY_WATER_BOILING_PRESSURE` (Pa, 47 mmHg) is from a NASA form on ebullism: below it, water boils at the
temperature of the human body. NASA does not endorse ScienceCore.
