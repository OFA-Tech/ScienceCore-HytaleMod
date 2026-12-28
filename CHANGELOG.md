# Changelog

## Unreleased

## 0.3.1 - 2026-12-27

**Beta.** For Hytale `>=0.8.0 <0.9.0`. The server also needs
[ControlCore 0.29.0](https://github.com/OFA-Tech/ControlCore-HytaleMod/releases/tag/v0.29.0) or newer.

**Not yet tried in game.** Everything is built and unit tested, but has not been checked on a running game.
[docs/in-game-checks.md](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/v0.3.1/docs/in-game-checks.md) lists what
is open.

**Back up your world and the server's `mods` folder before you install it.**

**Hytale's thorium ores and thorium bar make players sick, and can kill**, as in 0.3.0, when they are carried, on the ground
nearby or in a container nearby. ScienceCore has no medicine of its own; TechnicalCore has one. Without it you can switch off
**Radiation from items and blocks** or **Radiation can kill** in ControlCore's settings.

This version adds a few values that other mods share, and one small fix. For mod authors: the API can still change before
1.0.0. [docs/api.md](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/v0.3.1/docs/api.md) says how to use it. To use
what is new here, require `OFATech:ScienceCore=>=0.3.1`.

### Added

- The constants `MOON_RADIUS`, `MOON_MONTH` and `BODY_WATER_BOILING_PRESSURE`, and `Gas.EARTH_AIR`, the shares of the
  gases in the Earth's dry air. All are from NASA.

### Fixed

- `orbits().placeAt` lost digits when the body was almost exactly at its closest point. The error was at most about 1e-21
  radians in our tests, too small to see in a game.

## 0.3.0 - 2026-12-27

**Beta.** For Hytale `>=0.8.0 <0.9.0`. The server also needs
[ControlCore 0.29.0](https://github.com/OFA-Tech/ControlCore-HytaleMod/releases/tag/v0.29.0) or newer.

**Not yet tried in game.** Everything is built and unit tested, but has not been checked on a running game.
[docs/in-game-checks.md](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/v0.3.0/docs/in-game-checks.md) lists what
is open.

**Back up your world and the server's `mods` folder before you install it.**

**Hytale's thorium ores and thorium bar make players sick, and can kill**, as in 0.2.0, when they are carried, on the ground
nearby or in a container nearby. ScienceCore has no medicine of its own; TechnicalCore has one. Without it you can switch off
**Radiation from items and blocks** or **Radiation can kill** in ControlCore's settings.

This version adds calculations and values that other mods share. For mod authors: the API can still change before 1.0.0.
[docs/api.md](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/v0.3.0/docs/api.md) says how to use it. To use what is
new here, require `OFATech:ScienceCore=>=0.3.0`.
### Added

- Oval orbits for mods: `orbits().nearest`, `farthest`, `placeAt` (angle and distance at a time) and `meanAngle`.
- The constants `SUN_POWER`, `SUN_MASS`, `EARTH_ORBIT_TIME` and `MOON_DISTANCE`, from NASA's fact sheets.
- A new kind of value, heat to evaporate, with water's from the National Bureau of Standards, and water's specific heat from
  the U.S. Geological Survey.
- `heat().energyToWarmAndChange`: the energy to warm something and then to melt or boil it.

## 0.2.0 - 2026-12-27

**Beta, and the first release.** For Hytale `>=0.8.0 <0.9.0`. The server also needs
[ControlCore 0.29.0](https://github.com/OFA-Tech/ControlCore-HytaleMod/releases/tag/v0.29.0) or newer.

**Not yet tried in game.** Everything is built and unit tested, but has not been checked on a running game.
[docs/in-game-checks.md](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/v0.2.0/docs/in-game-checks.md) lists what
is open.

**Back up your world and the server's `mods` folder before you install it.**

**Hytale's thorium ores and thorium bar now make players sick, and can kill**, when they are carried, on the ground nearby or
in a container nearby. ScienceCore has no medicine of its own; TechnicalCore has one. Without it you can switch off
**Radiation from items and blocks** or **Radiation can kill** in ControlCore's settings.

For mod authors: the API can still change before 1.0.0.
[docs/api.md](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/v0.2.0/docs/api.md) says how to use it. Require
`OFATech:ScienceCore=>=0.2.0`.

### Added

- The base of ScienceCore: mod identity, runtime, public API entry point (`ScienceCoreApi`), build and release workflows.
- The materials that all mods share, moved here from ControlCore: 118 elements, 7 isotopes and 56 more materials with their
  values, items and liquids. In the API (`ScienceCoreApi.materials()`), on a page in ControlCore's hub and as `/sc-material`
  commands, in English, Portuguese and Spanish.
- Values for water, and a density range for lava, from the U.S. Geological Survey. Bronze stays unknown, because its
  values depend on the alloy.
- A melting range for lava, seen in one Hawaiian lava and with an estimated upper end, and sea water and brine with 25% salt
  with their density, from the U.S. Geological Survey.
- A density and a boiling range for biodiesel, from the U.S. Department of Energy.
- A density for saturated steam at 100 °C and 1 atm, from the National Bureau of Standards.
- Seven alloys of one exact make-up: two brasses, two carbon steels, a leaded bronze and a tin bronze with their
  density, and Ti-6Al-4V with its melting point, from the National Bureau of Standards. Their other values are unknown.
- The liquids of Hytale: besides water and lava also tar, void tar, slime, red slime and poison, without values.
- 14 minerals, such as hematite, calcite and diamond, with what they are made of and a density from the U.S. Geological
  Survey, calculated from X-ray data for the pure crystal. Their other values are unknown, and no item is linked to them.
- Seven isotopes, such as uranium-235 and carbon-14, each with its half-life from the U.S. Geological Survey.
- 13 fuels, such as diesel, natural gas and coal, with their higher heating value from the U.S. Energy Information
  Administration. Liquids and gas have it by volume (MJ/L), coals and coke by mass (MJ/kg). Most of their other values are
  unknown.
- A density, a melting point and a boiling point for ethanol and kerosene, and a density for gasoline, from the NIOSH Pocket
  Guide to Chemical Hazards.
- Methanol, acetone, glycerol, sulfuric acid, nitric acid, hydrogen peroxide and ammonia, with values from the same guide.
  What it does not give stays unknown.
- Every change an admin makes to a material is in ControlCore's History and can be undone there. An undo is refused if the
  value was changed again since, or if its material, kind of value or item is gone. It needs the right to undo in ControlCore
  as well as admin rights in ScienceCore, so somebody who is admin only in ScienceCore cannot undo from History. Changes to
  a player's dose cannot be undone there.
- Science calculations for other mods (`ScienceCoreApi.calculations()`): constants, units, heat, gases, gravity, orbits
  and light. They work without a server, name the source of each formula (published, or plain geometry
  for how discs in the sky look and cover each other) and refuse impossible input.
- The speed on a circular orbit (`orbits().circularSpeed`) and the height of a synchronous orbit
  (`orbits().synchronousAltitude`), which is empty if there is none above the surface.
- Hytale's scale for real measures (`HytaleScale`): 1 block is 1 metre, 1 played second is 1 second and 1 unit of mass is
  1 kilogram, with own calls for Hytale's calendar and for falling on the ground. It says which scales are Hytale's own,
  which our mods use and which are only proposed. Also the sunlight near Earth, 1,361 W/m2 (`Constants.SUNLIGHT_AT_EARTH`).
- More of Hytale's clocks in `HytaleScale`: seconds to whole server steps and back (`ticks`, `tickSeconds`), waiting times
  when day and night run at different paces (`playedSeconds`, `timeAfter`), and the ways back from the calendar and from
  ground gravity (`realSeconds`, `realGravity`).
- Three more of Hytale's numbers in `HytaleScale`, both ways: the level of a liquid as a volume (`liquidVolume`,
  `liquidLevel`), and the volume and pitch of sound files as changes in sound pressure (`soundPressureRatio`,
  `soundVolume`) and frequency (`frequencyRatio`, `soundPitch`).
- Drag force and terminal speed in `calculations().fluids()`. Pass gravity to get the terminal speed in the real or
  Hytale scale. The formula models a body falling through still air.
- SI calculations for motion, force and energy in `motion()`, `force()` and `energy()`, including throws without air,
  stopping forces, head-on collisions, friction and simple machines.
- SI turning calculations in `turning()`: rim speed, centripetal acceleration and force, Coriolis force, spin for
  gravity, torque and turning energy. Nothing in them changes the game.
- Light speed units in `Unit`: `LIGHT_SPEED`, `LIGHT_SECOND` and `LIGHT_MINUTE`, exactly from
  `Constants.LIGHT_SPEED` (299 792 458 m/s). The symbols `ls` and `lmin` are ours.
- SI relativity calculations in `relativity()`: light's travel time, share of light speed, the time-dilation factor,
  the weak-gravity clock shift, length contraction, kinetic energy near light speed and adding speeds on one line.
  `energy().kinetic` stays the one for ordinary speeds. Nothing in them changes the game.
- Speed of sound in an ideal gas (`sound().speedInGas`) from the heat ratio, the molar gas constant, the temperature
  and the molar mass. Nothing in it changes the game.
- Radiation in the calculations: how it gets weaker with distance, with time and behind a shield, and the units gray,
  sievert and becquerel. Nothing in it touches a player.
- Radiation doses for players: a quick dose in Gy that makes sick in stages, and a slow dose in mSv from places. In the
  illness food and potions heal nothing, and with a full slow dose half. The sickness waits while a player cannot be hurt.
  Doses are saved, and have settings, a page in ControlCore's hub, a line on the screen, the `/sc-dose` commands and an API
  (`ScienceCoreApi.radiation()`). A place gives a dose only if another mod knows its radiation.
- Mods can read what a place's real radiation brings into the game bar per hour played (`barRate`) and how fast the bar falls
  (`barFall`), both at the server's current settings.
- Mods hear when a player takes medicine against radiation sickness (`RadiationTreated`) and can read whether the present
  sickness was treated (`Dose.treated()`), also after a restart. Mods can add a line to a player's dose screen (`RadiationNote`).
- Mods can read whether a player's radiation sickness is on hold because nothing can hurt them (`onHold`).
- Hytale's thorium ores and thorium bar give off radiation. Thorium armor, tools and weapons give off nothing unless an
  admin switches it on.
- Mods can say that a block or a machine gives off radiation (`placeSource`). It gets weaker with distance and behind blocks.
- Admins can switch off the radiation of all items and blocks at once. Mods can say how much a block lets through
  (`registerShield`), and hear when a player's dose starts and ends.
- Admins choose whom radioactive items and blocks hurt: everyone, others only where PvP is on, or only their owner. Mods can
  protect players from the sources of others (`RadiationGuard`). A dose that a mod gives in a player's name, such as a spell,
  follows the same choice.
- The Radiation page and the line on the screen name what adds dose, but never where. The server log says where, and whose
  source it is if that is known, at most once a minute for each player.
- The API guide lists the web address of each formula's source and the day it was read, and shows how to handle a value
  that is not known (`docs/api.md`).
- Every command has a control on a screen (`docs/commands.md`). An admin can also take back the choice of an item whose mod
  is gone, on the material's card.
- Three new kinds of material value: specific heat (J/(kg·K)), heat to reach the melting point from 25 °C (kJ/kg) and heat to
  melt (kJ/kg). Silver, aluminum, gold, cobalt, copper, iron, nickel, lead, tin, titanium and zinc have all three, from the
  U.S. Geological Survey, and water has the heat to melt ice, from the National Bureau of Standards. Every other material,
  thorium for example, stays unknown, never 0.
- Temperature difference, specific heat and heat per kilogram join the units, with factors from NIST Special
  Publication 811, appendix B.8. A temperature difference may be below 0 and never converts to a temperature; heat per
  kilogram stays separate from the gray, although both are J/kg.
- A wiki for server owners, players and mod authors, kept in step with the code by tests.
- Everyday units for area, volume, speed, acceleration, density, volume flow, mass flow, force, torque, angular speed and
  angle, with factors from NIST Special Publication 811, appendix B.8. Standard gravity is `gₙ` so it does not look like
  the gram. Torque (N·m) never converts to energy (J), and angular speed (rad/s) never converts to activity (Bq).
- Units for absorbed dose (milligray `mGy`, rad `rd`), dose equivalent (millisievert `mSv`, rem `rem`) and activity (kilobecquerel
  `kBq`, curie `Ci`), plus absorbed dose rate, dose equivalent rate, irradiance, solid angle, luminous intensity, luminous
  flux, illuminance and luminance, with factors from NIST Special Publication 811, appendix B.8 and B.9 and NIST Special
  Publication 330, section 2. The rad's symbol is `rd`, because `rad` is the radian's. Gray kinds and sievert kinds
  never convert into each other, a dose never converts into its rate, and W/m² never converts into a light unit.
- Units for electric current (ampere `A`, milliampere `mA`), electric charge (coulomb `C`, ampere hour `A·h`), voltage
  (volt `V`, kilovolt `kV`), capacitance (farad `F`, microfarad `µF`), resistance (ohm `Ω`, kilohm `kΩ`), conductance
  (siemens `S`), magnetic flux (weber `Wb`), magnetic field (tesla `T`, gauss `G`) and inductance (henry `H`), with factors
  from NIST Special Publication 330, section 2 and NIST Special Publication 811, appendix B.9. Electric current, electric
  charge, voltage, magnetic flux and magnetic field may be below 0.
- Units for length (millimetre `mm`, yard `yd`, nautical mile `nmi`, parsec `pc`), mass (milligram `mg`, ounce `oz`,
  carat `ct`, short ton), time (millisecond `ms`, year `yr` of 365 days), pressure (inch of mercury `inHg`), energy
  (megajoule `MJ`, electronvolt `eV`), power (megawatt `MW`, metric horsepower `hp (metric)`) and density (gram per
  litre `g/L`), plus new kinds amount of substance (mole `mol`, kilomole `kmol`), frequency (hertz `Hz`, kilohertz
  `kHz`), catalytic activity (katal `kat`), momentum (kilogram metre per second `kg·m/s`), heat capacity (joule per
  kelvin `J/K`), heat conduction (watt per metre kelvin `W/(m·K)`), insulation (square metre kelvin per watt, clo
  `clo`), viscosity (pascal second `Pa·s`, poise `P`), amount concentration (mole per cubic metre `mol/m³`, mole per
  litre `mol/L`), fraction (one `1`, percent `%`, part per million `ppm`) and data size (bit `bit`, byte `B`, kilobyte
  `kB`, kibibyte `KiB`, megabyte `MB`, mebibyte `MiB`), with factors from NIST Special Publication 811, appendix B.9
  and NIST Special Publication 330, section 2. Only momentum may be below 0. Sound pressure level and acidity as pH
  join the calculations, from NIST Special Publication 811, chapter 8 and the U.S. Geological Survey.
- Added 33 kinds of engineering units, covering energy density, materials, heat, fluids, electricity, magnetism,
  chemistry, radiation, optics and fuel economy. Factors come from NIST Special Publication 811, chapter 4 and
  appendix B.9, and NIST Special Publication 330, section 2. Our mods already use MJ/L for fuel energy density.
  The other new scales are our proposals. Hytale does not use them.
- Sound level addition (`sound().sum`) and distance fading (`sound().atDistance`), from the OSHA Technical Manual,
  Section III, Chapter 5, appendix B.3 and B.6. Levels are added as powers, not decibels; fading holds for a small
  source in a free field without walls, and ignores loss in the air.
- Swinging and wave calculations in `calculations().swinging()` and `calculations().waves()`: the period of a small
  and a large swing, the length for a period, the period of a real body and of a mass on a straight or turning
  spring, and wavelength and the light Doppler shift. All in SI units, plain Java, each formula with its source, and
  nothing in the game changes.
- Doppler shift for sound from a moving source to a listener standing still (`waves().soundDoppler`), and the force of a
  stretched spring (`force().spring`).
- Electricity calculations in `calculations().electricity()`: voltage, current and resistance from Ohm's law, power,
  wire heat, wire resistance, resistance after warming, resistances in a row and side by side, charge, and the force
  between two charges. `gravity().attraction` gives the pull between two masses. All in SI units, plain Java, from two DOE
  handbooks, and nothing in the game changes.
- Fluid calculations for liquid pressure at depth, buoyancy, volume and mass flow, speed after a change in area,
  and pressure after a change in speed. `force().pressure` gives pressure from force and area. All use SI units.
- Heat through a flat wall, heat from a surface into air or liquid, and the best share of heat that an engine can turn
  into work (`heat().throughWall`, `intoFluid` and `bestEngine`).
- Magnetism calculations in `calculations().magnetism()`: field from flux, field strength and field in a coil, and
  voltage from a changing flux or from a changing current. The permeability of empty space is
  `Constants.VACUUM_PERMEABILITY`, from NIST CODATA 2022. All in SI units, plain Java, from DOE "Electrical Science",
  and nothing in the game changes.
- Optics calculations in `calculations().light()`: light's speed in a material from the refractive index, the image
  distance and image size behind a thin converging lens, and the focal length of a curved mirror. From Millikan and
  Gale, "A First Course in Physics", pages 365, 373, 374 and 378, and nothing in the game changes.
- Nuclear calculations in `calculations().radiation()`: energy from mass (`mass × c²`), the missing mass of an atom,
  and its binding energy, all from DOE-HDBK-1019/1-93. Protons and neutrons are whole numbers, 0 or more and not both
  0; an atom heavier than its parts is refused. Nothing in the game changes.
- Constants: the proton, neutron and electron masses from NIST CODATA 2022, in kilogram.
- Unit: `ATOMIC_MASS_UNIT` (symbol `u`), the unified atomic mass unit from NIST CODATA 2022.
- `sound().machNumber`: the Mach number, speed divided by the speed of sound.
- `heat().lengthGrowth` and `heat().volumeGrowth`: growth in length and volume of a solid from Millikan,
  "Mechanics, Molecular Physics and Heat" (1903).
- `light().bend`: bending of light at a flat surface from Millikan and Mills, "A Short University Course in
  Electricity, Sound, and Light" (1908).
- `magnetism().wireField` and `magnetism().wireForce`: field around a long straight wire from Rosa, "The Self and
  Mutual Inductances of Linear Conductors" (1908), and force on a wire from Millikan and Mills (1908).
- `electricity().capacitorEnergy`, `electricity().coilEnergy`, `electricity().capacitorTime`,
  `electricity().coilTime`, `electricity().charging` and `electricity().emptying`: energy and time constants of
  capacitors and coils, and charging and emptying, following DOE "Electrical Science" volume 1, with volume 2 as a
  second check for the time constants.
- `force().rollingFriction`: rolling friction as coefficient times normal force from the US Army and Marine Corps
  manual "Earthmoving Operations" (TM 3-34.62/MCRP 3-40D.9).
- `swinging().exactPeriod`: the exact period of a swing below 180 degrees, from Hancock, "Elliptic Integrals" (1917).
- `swinging().angleAt` and `swinging().speedAt`: where a small swing is at a time and how fast it moves, from Millikan
  (1903).
- `swinging().dyingSize` and `swinging().dyingPeriod`: swings that die out, from NBS Research Paper 946.
- Unit conversions from SI refuse overflow with an error that names the kind of measure.
