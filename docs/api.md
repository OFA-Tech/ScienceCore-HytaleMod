# Public API

Other mods use this mod through the interfaces in `net.ofatech.sciencecore.api`. The services
implement them directly; there are no copies or adapters. Signatures use plain Java and `domain`
types (`Result`, `Error`, `PlayerId`, `PlayerInfo`, events), never Hytale types, so the
API survives Hytale updates.

| Type | Purpose |
|---|---|
| `ScienceCoreApi` | entry point: `get()`, `find()`, `apiVersion()`, `events()`, `materials()`, `radiation()`, `calculations()` |
| `MaterialsApi` | the materials all mods share, see [Materials](#materials) |
| `RadiationApi` | the radiation doses of the players online, see [Radiation](#radiation) |
| `Calculations` | science calculations, see [Calculations](#calculations) |
| `ScienceCoreEvents` | `subscribe(eventType, listener)` returning a closable `Subscription` |

Translated game events (`PlayerJoined`, `PlayerLeft`) are delivered on the events bus.

## Using it from another mod

1. **Repository and dependency** (GitHub Packages needs a token with `read:packages`):

   ```kotlin
   repositories {
       maven {
           url = uri("https://maven.pkg.github.com/OFA-Tech/ScienceCore-HytaleMod")
           credentials {
               username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
               password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
           }
       }
   }
   dependencies {
       compileOnly("net.ofatech:sciencecore:0.3.0")
       vineImplementation("net.ofatech:sciencecore:0.3.0") // run it in your dev server (not vineMod: see docs/platforms.md)
   }
   ```

   You can also download the jar from the GitHub release and use `compileOnly(files("libs/ScienceCore-0.3.0.jar"))`.
2. **Manifest.** Use `manifest_dependencies = OFATech:ScienceCore=>=0.3.0`, or
   `manifest_opt_dependencies` if your mod should work without it.
3. **Code.**

   ```java
   @Override
   protected void start() {
       ScienceCoreApi.find().ifPresent(api -> {
           api.events().subscribe(PlayerJoined.class, event -> onJoin(event.player()));
       });
   }
   ```

   `get()` throws if the mod is not loaded or not set up yet; `find()` returns empty instead. With an
   optional dependency, keep calls to our classes in a separate class that you only touch after
   `PluginManager.get().getPlugin(PluginIdentifier.fromString("OFATech:ScienceCore"))` is non-null.

## Rules for maintainers

- Only interfaces and the provider live in `api`. Add a method to the interface and implement it in
  the service; never copy models.
- Everything public in `api` (and the `domain` types it exposes) has Javadoc.
- Semantic versioning on `ScienceCoreApi.VERSION` and the mod version. Removing or changing a method is
  a major version bump; adding one is minor.
- The API is published at the end of `setup()` and withdrawn at the start of `shutdown()`.

## Publishing

`maven-publish` publishes `net.ofatech:sciencecore` (the plugin jar plus sources and javadoc). The
artifact id is `mod_id` in lower case, the repository is `github_repository` in `gradle.properties`.

Pushing a `vX.Y.Z` tag runs `.github/workflows/release.yml`, which publishes to GitHub Packages and
attaches the mod jar to a GitHub Release (see "Releasing" in the README).

## Materials

Link your items in your mod's `setup()`, so that recipes can ask for them:

```java
MaterialsApi materials = ScienceCoreApi.get().materials();
materials.addItem("mymod", 0, "MyMod_Iron_Dust", "sciencecore:iron", "dust");
Optional<MaterialValue> density = materials.value("sciencecore:iron", "sciencecore:density"); // in g/cm3
```

An unknown value is an empty `Optional`, never 0: decide what your mod does then.

`Material.madeOf()` lists the parts of a material. In ScienceCore's own materials a share is by weight, and it is empty if
it is not known: `sciencecore:hematite` is 0.699 iron and 0.301 oxygen, worked out from Fe₂O₃. The minerals have a density
calculated for the pure crystal, so its `basis()` is `PREDICTED`. A block of ore holds rock too and weighs something else.
No item is linked to a mineral; link your own with `addItem(...)`.

| To | Use |
|---|---|
| Look | `all()`, `find(id)`, `kinds()`, `value(material, kind)` |
| Add your own | `add(...)`, `addKind(...)`, `changeValue(...)`; close what they return to take it out again |
| Link items and liquids | `addItem(...)`, `addLiquid(...)` |
| Ask what something is | `ofItem(item)`, `ofLiquid(liquid)`, `items(material, form)` |
| Know which item to make | `preferredItem(material, form)`: the admin's choice, or else the first one linked |
| Change this server's values | `setValue(...)`, `resetValue(...)`, `setPreferredItem(...)`, `resetPreferredItem(...)` |

| Kind | Id | Unit |
|---|---|---|
| Atomic weight | `sciencecore:atomic-weight` | u |
| Density | `sciencecore:density` | g/cm³ |
| Melting point | `sciencecore:melting-point` | K |
| Boiling point | `sciencecore:boiling-point` | K |
| Specific heat | `sciencecore:specific-heat` | J/(kg·K) |
| Heat to reach the melting point, from 25 °C | `sciencecore:heat-to-melting-point` | kJ/kg |
| Heat to melt | `sciencecore:heat-of-melting` | kJ/kg |
| Heat to evaporate | `sciencecore:heat-of-evaporation` | kJ/kg |
| Higher heating value by mass | `sciencecore:higher-heating-value-mass` | MJ/kg |
| Higher heating value by volume | `sciencecore:higher-heating-value-volume` | MJ/L |
| Half-life | `sciencecore:half-life` | yr |

A material without a value for a kind reads as empty (`Optional.empty()`), never 0. Specific heat, heat to reach the
melting point and heat to melt are known for silver, aluminum, gold, cobalt, copper, iron, nickel, lead, tin, titanium and
zinc. Water has a specific heat (as a liquid), a heat to melt (ice) and a heat to evaporate, at 100 °C and 1 atm; no other
material has a heat to evaporate. Every other material, bronze and thorium for example, has none of these yet. For
iron and titanium the two heats come from two bulletins, so a sum of them is your own calculation, not a number of a source.

When you act because a player asked, use `actingFor(player)` first: then only players with the permission
`ofatech.sciencecore.admin` may change this server's values, and History names the player. It does not limit what you
add or link yourself. An admin can undo a change to a value or to the item machines make in ControlCore's History, unless it
was changed again since. ControlCore asks for its own right to undo first, so somebody who is admin only in ScienceCore
cannot undo from History. A recipe asks for a linked item with the tag `Material=sciencecore:iron/dust`.
`MaterialChanged` on the events bus says when a material, an item or a liquid changed.

## Radiation

A player has two doses, and one is never turned into the other: the quick dose of strong sources in Gy, which makes sick,
and the slow dose of places in mSv, which fills the game bar. `Dose.real()` is what a body would really have received.

```java
RadiationApi radiation = ScienceCoreApi.get().radiation();
radiation.registerItem("mymod", 0, "MyMod_Rod", Emission.game(Emission.GAMMA, 0.3)); // Gy per hour at 1 block
Result<Void> given = radiation.add("mymod", player, 0.5); // Gy, all at once
Optional<Double> place = radiation.placeRate(player); // real mSv per day; empty is unknown, not 0
```

| To | Use |
|---|---|
| Read | `dose(player)`, `placeRate(player)`: real mSv per day, empty if it is unknown |
| Show what a place does in the game | `barRate(millisievertPerDay)`: what a real rate brings into the game bar per hour played at the server's current pace, before suit, race and roofs. `barFall()`: what the bar loses per hour played all the time. On Mars 0.67 mSv per day gives 8.10 per hour, and the bar falls by 3, if the admins changed nothing. Show the real and the game rate apart, and ask again each time, as admins can change both. A negative rate or one that is not a number throws a `DomainException`; for an unknown place show "unknown", not 0 |
| Read how much healing works | `healing(player)`: the share of what food, potions and effects heal that still works, and its `cause()`. ScienceCore already takes the rest away for items and effects, also those your mod uses. Health that your mod changes directly is not weakened reliably, so heal with an effect or an item |
| Know whether the sickness is on hold | `onHold(player)`: whether radiation sickness stands still now because nothing can hurt the player, such as in creative mode, under spawn protection or in a zone without damage. Also told for a player who is not sick, so you can hold your own time with it. It is looked at once a second, is false in the first second after a join, and is not saved |
| Give and heal | `add(modId, player, gray)`, `treat(modId, player, medicines)`; both are in the log. `add` does nothing in the 60 seconds after a respawn and for whoever cannot be hurt. The server's setting **Sources hurt** does not limit it |
| Know whether a sickness was treated | `dose(player).value().treated()`: whether medicine was taken against the present sickness. It is saved with the dose, and is false again when the sickness ends, is cleared or the player comes back from death. An admin's clear or a lower dose set by an admin is no medicine. `RadiationTreated` on the events bus says that one was taken. To know it before the illness, read it when `RadiationStageChanged` says that `ILLNESS` begins |
| Give a dose that somebody causes, such as a spell | `add(modId, player, gray, owner)`. **Sources hurt** decides whether it counts, as for a block that the owner placed. If it does not, you get the error `Radiation.Protected` and nothing was given. Call it on the thread of the player's world |
| Change as an admin does | `setQuick(...)`, `setSlow(...)`, `clear(player)`; all three are in History |
| Say what gives off radiation | `registerMaterial(modId, priority, materialId, emission)`, and `registerItem(...)` for one item that differs. `Emission.game(kind, rate)` is a value made for the game, `Emission.real(kind, rate, source)` a real one, both in Gy per hour at 1 block. `Emission.NONE` says that an item, such as a sealed container, gives off nothing; a rate of 0 is refused |
| Say that a block or a machine gives off radiation | `placeSource(modId, new BlockSpot(world, x, y, z), emission, owner)` when it is placed and each time its land is loaded; close what you get back when it is broken or unloaded. `modId` is here `Group:Name` of your manifest. The same spot counts once. `owner` is who placed it, for the server log and the setting **Sources hurt**; empty if you do not know |
| Say how much a block lets through | `registerShield(modId, priority, blockId, share)`, from 0 for nothing to 1 for everything. It wins over what ScienceCore works out from the block's material. Anything else is refused |
| Read what gives off radiation | `ofMaterial(id)`, `ofItem(id)`: for one stack, whatever its size; empty if it is unknown, `Emission.NONE` if an item gives off nothing |
| Act because a player asked | `actingFor(player)`: they read their own dose, and only admins read others or change any |

Your mod can also answer questions, through a ControlCore link: `PlaceRadiation` says how strong the radiation of a place is,
`RadiationSuit` what a worn suit stops, and `RadiationRating` how a body stands up to it. `RadiationNote` adds a line to a
player's dose on the Radiation page and in the dose commands, such as a warning; admins who look at the player see it too. If your
mod fails, only its line is missing. `RadiationGuard` can refuse that a
source hurts somebody who does not own it, for example a member of the same group. It is asked only while the server's setting
**Sources hurt** is "Where PvP is on", also for a dose that a mod gives in an owner's name; one refusal is enough, and a guard that fails counts as one. An impossible answer counts as a
failure of your mod. `RadiationStageChanged` on the events bus says that a sickness began, went on or ended, and
`RadiationCleared` that an admin or a mod took a dose away: empty your own meter then, if you have one.
`RadiationDoseStarted` says that a player began to take in dose, and `RadiationDoseEnded` that none came for 10 seconds or that
they left, so walking in and out of reach of a source does not flicker. A dose from `add` counts for neither.

What gives off radiation reaches players by itself: stacks they carry, on the ground and in containers, and placed sources.
ScienceCore has no medicine. TechnicalCore has one, and your mod can make its own with `treat`.

## Calculations

```java
Calculations science = ScienceCoreApi.get().calculations(); // or Calculations.get(), without a server
double kelvin = science.heat().sunlitTemperature(1361); // sunlight at the Earth, in W/m2
double celsius = Unit.CELSIUS.fromSi(kelvin); // about 120
GasShare oxygen = science.gas().share(Map.of("N2", 0.7), "O2"); // not listed: from 0 to 0.3, not 0
```

`heat()`, `gas()`, `gravity()`, `orbits()`, `light()`, `radiation()`, `sound()`,
`acidity()`, `fluids()`, `motion()`, `force()`, `energy()`, `turning()`, `relativity()`,
`swinging()`, `waves()`, `electricity()` and `magnetism()` hold the formulas. Each
names its source in its javadoc: a published one, or plain geometry for `apparentRadius` and `covered`.

Everything is in SI units: kelvin, pascal, joule, watt, metre, kilogram, second, radians. `Unit` converts others and
`Constants` has the constants of nature.

| Quantity | Units |
|---|---|
| Temperature | `KELVIN`, `CELSIUS`, `FAHRENHEIT` |
| Temperature difference | `KELVIN_DIFFERENCE`, `CELSIUS_DIFFERENCE`, `FAHRENHEIT_DIFFERENCE` — no zero is moved, and it never converts to a temperature |
| Pressure | `PASCAL`, `KILOPASCAL`, `BAR`, `ATMOSPHERE`, `PSI`, `MILLIMETRE_OF_MERCURY`, `INCH_OF_MERCURY` |
| Energy | `JOULE`, `KILOJOULE`, `KILOWATT_HOUR`, `CALORIE`, `BTU`, `MEGAJOULE`, `ELECTRONVOLT` |
| Power | `WATT`, `KILOWATT`, `HORSEPOWER`, `MEGAWATT`, `METRIC_HORSEPOWER` |
| Length | `METRE`, `CENTIMETRE`, `KILOMETRE`, `INCH`, `FOOT`, `MILE`, `ASTRONOMICAL_UNIT`, `LIGHT_YEAR`, `LIGHT_SECOND`, `LIGHT_MINUTE`, `MILLIMETRE`, `YARD`, `NAUTICAL_MILE`, `PARSEC` |
| Mass | `KILOGRAM`, `GRAM`, `TONNE`, `POUND`, `MILLIGRAM`, `OUNCE`, `CARAT`, `SHORT_TON`, `ATOMIC_MASS_UNIT` |
| Time | `SECOND`, `MINUTE`, `HOUR`, `DAY`, `MILLISECOND`, `YEAR` (365 days) |
| Radiation | `GRAY`, `MILLIGRAY`, `RAD` (absorbed dose), `SIEVERT`, `MILLISIEVERT`, `REM` (dose equivalent), `BECQUEREL`, `KILOBECQUEREL`, `CURIE` (activity). Gray and sievert never convert into each other, and a dose never converts into its rate |
| Absorbed dose rate | `GRAY_PER_SECOND`, `GRAY_PER_HOUR` |
| Dose equivalent rate | `SIEVERT_PER_SECOND`, `MILLISIEVERT_PER_DAY` |
| Irradiance | `WATT_PER_SQUARE_METRE`, `KILOWATT_PER_SQUARE_METRE`, for sunlight and heat on a surface |
| Solid angle | `STERADIAN` |
| Luminous intensity | `CANDELA` |
| Luminous flux | `LUMEN` |
| Illuminance | `LUX`, `FOOTCANDLE` |
| Luminance | `CANDELA_PER_SQUARE_METRE` |
| Specific heat | `JOULE_PER_KILOGRAM_KELVIN`, `KILOJOULE_PER_KILOGRAM_KELVIN`, `CALORIE_PER_GRAM_CELSIUS`, `BTU_PER_POUND_FAHRENHEIT` |
| Heat per kilogram | `JOULE_PER_KILOGRAM`, `KILOJOULE_PER_KILOGRAM`, `MEGAJOULE_PER_KILOGRAM`, `BTU_PER_POUND` — J/kg, like the gray, but never the same as one |
| Area | `SQUARE_METRE`, `SQUARE_CENTIMETRE`, `SQUARE_KILOMETRE`, `HECTARE`, `ACRE`, `SQUARE_FOOT` |
| Volume | `CUBIC_METRE`, `LITRE`, `MILLILITRE`, `US_GALLON`, `UK_GALLON`, `CUBIC_FOOT`, `BARREL` |
| Speed | `METRE_PER_SECOND`, `KILOMETRE_PER_HOUR`, `MILE_PER_HOUR`, `KNOT`, `LIGHT_SPEED` |
| Acceleration | `METRE_PER_SECOND_SQUARED`, `STANDARD_GRAVITY`; its symbol is `gₙ`, not the gram's `g` |
| Density | `KILOGRAM_PER_CUBIC_METRE`, `GRAM_PER_CUBIC_CENTIMETRE`, `POUND_PER_CUBIC_FOOT`, `GRAM_PER_LITRE` |
| Volume flow | `CUBIC_METRE_PER_SECOND`, `LITRE_PER_SECOND`, `LITRE_PER_MINUTE`, `CUBIC_FOOT_PER_MINUTE` |
| Mass flow | `KILOGRAM_PER_SECOND`, `TONNE_PER_HOUR` |
| Force | `NEWTON`, `KILONEWTON`, `KILOGRAM_FORCE`, `POUND_FORCE` |
| Torque | `NEWTON_METRE`, `POUND_FORCE_FOOT`; N·m as torque, never energy (J) |
| Angular speed | `RADIAN_PER_SECOND`, `REVOLUTION_PER_MINUTE`; rad/s, never activity (Bq) |
| Angle | `RADIAN`, `DEGREE`, `REVOLUTION` |
| Electric current | `AMPERE`, `MILLIAMPERE` |
| Electric charge | `COULOMB`, `AMPERE_HOUR` |
| Voltage | `VOLT`, `KILOVOLT` |
| Capacitance | `FARAD`, `MICROFARAD` |
| Resistance | `OHM`, `KILOHM` |
| Conductance | `SIEMENS` |
| Magnetic flux | `WEBER` |
| Magnetic flux density | `TESLA`, `GAUSS`; magnetic field strength in A/m is a separate kind |
| Inductance | `HENRY` |
| Amount of substance | `MOLE`, `KILOMOLE` |
| Frequency | `HERTZ`, `KILOHERTZ`; hertz stays apart from activity and angular speed, although all three are "per second" |
| Catalytic activity | `KATAL` |
| Momentum | `KILOGRAM_METRE_PER_SECOND` |
| Heat capacity | `JOULE_PER_KELVIN` |
| Heat conduction | `WATT_PER_METRE_KELVIN` |
| Insulation | `SQUARE_METRE_KELVIN_PER_WATT`, `CLO` |
| Dynamic viscosity | `PASCAL_SECOND`, `POISE` |
| Amount concentration | `MOLE_PER_CUBIC_METRE`, `MOLE_PER_LITRE` |
| Fraction | `ONE`, `PERCENT`, `PART_PER_MILLION` |
| Data size | `BIT`, `BYTE`, `KILOBYTE`, `KIBIBYTE`, `MEGABYTE`, `MEBIBYTE`; a kilobyte is 1,000 bytes and a kibibyte is 1,024 bytes |
| Energy density | `JOULE_PER_CUBIC_METRE`, `MEGAJOULE_PER_LITRE`, `BTU_PER_CUBIC_FOOT`; MJ/L is used for fuels in our mods |
| Surface tension | `NEWTON_PER_METRE`, `MILLINEWTON_PER_METRE` |
| Force per length | `KILONEWTON_PER_METRE`, `POUND_FORCE_PER_FOOT` |
| Energy per area | `JOULE_PER_SQUARE_METRE`, `LANGLEY` |
| Kinematic viscosity | `SQUARE_METRE_PER_SECOND`, `STOKES`, `CENTISTOKES` |
| Thermal diffusivity | `SQUARE_MILLIMETRE_PER_SECOND`, `SQUARE_FOOT_PER_HOUR` |
| Angular acceleration | `RADIAN_PER_SECOND_SQUARED`, `DEGREE_PER_SECOND_SQUARED` |
| Moment of inertia | `KILOGRAM_SQUARE_METRE`, `POUND_SQUARE_FOOT` |
| Second moment of area | `METRE_TO_THE_FOURTH`, `INCH_TO_THE_FOURTH` |
| Thermal expansion | `PER_KELVIN`, `MICROMETRE_PER_METRE_KELVIN`, `PER_DEGREE_FAHRENHEIT` |
| Heat transfer coefficient | `WATT_PER_SQUARE_METRE_KELVIN`, `BTU_PER_HOUR_SQUARE_FOOT_FAHRENHEIT`; the Btu is the International Table Btu |
| Thermal resistance | `KELVIN_PER_WATT`, `FAHRENHEIT_HOUR_PER_BTU`; the Btu is the International Table Btu |
| Electric field | `VOLT_PER_METRE`, `KILOVOLT_PER_METRE` |
| Magnetic field strength | `AMPERE_PER_METRE`, `OERSTED` |
| Resistivity | `OHM_METRE`, `OHM_CENTIMETRE` |
| Conductivity | `SIEMENS_PER_METRE`, `SIEMENS_PER_CENTIMETRE` |
| Current density | `AMPERE_PER_SQUARE_METRE`, `AMPERE_PER_SQUARE_MILLIMETRE` |
| Charge density | `COULOMB_PER_CUBIC_METRE` |
| Charge per area | `COULOMB_PER_SQUARE_METRE`; C/m² also measures electric flux density |
| Permittivity | `FARAD_PER_METRE` |
| Magnetic permeability | `HENRY_PER_METRE` |
| Molar mass | `KILOGRAM_PER_MOLE`, `GRAM_PER_MOLE` |
| Molar energy | `JOULE_PER_MOLE`, `KILOJOULE_PER_MOLE`, `KILOCALORIE_PER_MOLE` |
| Molar heat capacity | `JOULE_PER_MOLE_KELVIN` |
| Exposure | `COULOMB_PER_KILOGRAM`, `ROENTGEN`; it never converts to absorbed dose |
| Radiant intensity | `WATT_PER_STERADIAN` |
| Radiance | `WATT_PER_SQUARE_METRE_STERADIAN` |
| Catalytic concentration | `KATAL_PER_CUBIC_METRE` |
| Wavenumber | `PER_METRE`, `PER_CENTIMETRE` |
| Specific volume | `CUBIC_METRE_PER_KILOGRAM`, `LITRE_PER_KILOGRAM` |
| Mass per area | `KILOGRAM_PER_SQUARE_METRE`, `GRAM_PER_SQUARE_METRE`, `POUND_PER_SQUARE_FOOT` |
| Mass per length | `KILOGRAM_PER_METRE`, `TEX`, `POUND_PER_FOOT` |
| Distance per volume (fuel economy) | `KILOMETRE_PER_LITRE`, `MILE_PER_US_GALLON` |

Energy, power, temperature difference, speed, acceleration, volume flow, mass flow, force, torque, angular speed, angle,
momentum, electric current, electric charge, voltage, magnetic flux, magnetic flux density, angular acceleration,
thermal expansion, electric field, magnetic field strength, current density, charge density, charge per area and molar
energy may be below 0. Every other kind
stops at 0, and volume never converts to mass. Torque and energy stay apart, and so do angular speed and activity. Gray
kinds and sievert kinds never convert into each other, a dose never converts into its rate, watt per square metre never
converts to any light unit or to power, and lux, lumen, candela and candela per square metre never convert into each
other: lux counts only what the eye sees, so it depends on the colour of the light.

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

`sound().machNumber(speed, speedOfSound)` gives the Mach number: speed divided by the speed of sound, from
`sound().speedInGas`. Speed is 0 or more and the speed of sound is above 0.

`orbits().circularSpeed(mass, distance)` is the speed on a circle, with the distance from the centre of the body, not from its
surface. `orbits().synchronousAltitude(mass, rotationPeriod, radius)` is the height above the surface at which a satellite stays
over the same spot of the equator. It is an `Optional<Double>`: empty means that there is no such orbit, because it would be at or
below the surface; it is never 0 or less. A rotation period below 0, for a body that turns backward, gives the same height, and 0
is refused. Other bodies are left out, so for a slow one such as Venus or the Moon the height can be too far out to stay in orbit.

An oval orbit has a half-length, half of its long axis, and an ovalness (eccentricity): 0 for a circle, and below 1. Below 0,
or 1 and more, is refused.

| Call | Answer |
|---|---|
| `orbits().nearest(halfLength, ovalness)` | Smallest distance, in the unit of the half-length |
| `orbits().farthest(halfLength, ovalness)` | Largest distance, in the unit of the half-length |
| `orbits().placeAt(halfLength, ovalness, meanAngle)` | A `Place`: `angle()` in radians from the closest point, from -pi to pi, and `distance()` in the unit of the half-length |
| `orbits().meanAngle(ovalness, angle)` | The way back: the mean angle of a place, in radians from -pi to pi |

The mean angle is 2 pi times the time since the closest point, divided by the period. `orbits().period(halfLength, mass)` gives
that period, with the half-length in metres. Distances are from the centre of the body in the middle. The angle is as seen from
there, and is below 0 on the way back to the closest point. Whole turns are taken off, so pass the time since the current turn
began when a game runs for very long. From a circle up to the most oval orbit a double can say, our tests find the place
right to at least 10 digits. Only the way back, near the far end of a very oval orbit, is less exact, because there the last digit of the angle already
moves the answer.

`fluids().drag(density, speed, dragNumber, area)` gives drag in newtons. It gives 0 if any input is 0.
`fluids().terminalSpeed(mass, gravity, density, area, dragNumber)` gives the speed at which drag balances weight, in
m/s, as an `Optional<Double>`. It gives 0 if gravity is 0. Otherwise it is empty if density, area or drag number is 0,
because there is no speed limit from drag. Use kg for mass, m/s2 for gravity, kg/m3 for density and m2 for area.
The drag number has no unit. It depends on shape, and you need to know it and use the area it was measured with.

The model is for a body falling straight down in still air of one density, with drag that grows with the square of
speed. You pass gravity: Earth's standard 9.80665 gives the real terminal speed, and Hytale's 32 gives the speed in
the game's scale, about 1.81 times the real speed. A player's own fall in the game has not been proven to follow this
formula. ScienceCore wrote the implementation.

The liquid and flow formulas use density in kg/m3, gravity in m/s2, depth in m, volume in m3, area in m2 and speed
in m/s. Inputs must be finite and 0 or more, except `newArea`, which must be above 0. Overflow is refused.

| Fluids call | Result |
|---|---|
| `fluids().pressureAtDepth(density, gravity, depth)` | Pressure in Pa from the liquid alone. It leaves out the air above the liquid. |
| `fluids().buoyancy(density, volume, gravity)` | Upward force in N. Use the liquid density and the part of the volume below the surface. |
| `fluids().volumeFlow(area, speed)` | Volume in m3/s crossing the area. Use the average speed across that area. |
| `fluids().massFlow(density, area, speed)` | Mass in kg/s crossing the area. Use the average speed across that area. |
| `fluids().speedAfterNarrowing(speed, area, newArea)` | Average speed in m/s after narrowing or widening. For steady liquid flow with no leak, `volumeFlow` is the same at both points: `area * speed = newArea * newSpeed`. Divide by `newArea`. |
| `fluids().pressureAfterSpeedChange(pressure, density, speed, newSpeed)` | Absolute pressure in Pa after a change in speed. The input pressure is also absolute. Use along one streamline in level, steady flow with no friction or added heat, far below the speed of sound. Zero is allowed; an answer below 0 is refused. |

For a change in speed, add `density * (speed² - newSpeed²) / 2` to the starting absolute pressure.
A real liquid boils before the pressure reaches 0 Pa. A small positive answer does not show that it stays liquid.
A full source block of water in Hytale is 1 m3 (1,000 L). Buoyancy with Earth's gravity gives the real force.

Source: Millikan and Gale, "A First Course in Physics", page 13, equation 2 (pressure at depth), and page 22 (buoyancy).
The book uses grams of weight for pressure at depth. Multiply by gravity to get pressure in SI.

Source: DOE, "Thermodynamics, Heat Transfer, and Fluid Flow", volume 3, PDF pages 31 and 32, equations 3-1 to 3-3
(flow and speed after narrowing).

Source: NASA Glenn Research Center, "Bernoulli's Equation" (pressure after a change in speed).

#### Heat flow and engines

Temperatures are in K and 0 or more, except that both engine temperatures must be above 0. Areas are in m2, 0 or more.
Overflow is refused.

| Heat call | Result |
|---|---|
| `heat().energyToWarmAndChange(mass, specificHeat, from, changesAt, heatOfChange)` | Energy in J to warm something to where it melts or boils, and then to melt or boil all of it. Temperatures are in K, and `from` may not be above `changesAt`. The heat of the change is in J/kg: the materials have it in kJ/kg, so times 1,000. For all the heat from cold water to steam, use water's specific heat and heat to evaporate. |
| `heat().throughWall(conductivity, area, thickness, from, to)` | Heat in W through a flat wall of one material, once the flow is steady. Conductivity is in W/(m K), 0 or more; thickness is in m, above 0. |
| `heat().intoFluid(coefficient, area, surface, fluid)` | Heat in W from a surface into air or liquid. The coefficient is in W/(m2 K), 0 or more. |
| `heat().bestEngine(hot, cold)` | Largest share of the heat, from 0 to 1, that an engine between two temperatures can turn into work. No real engine reaches it. `cold` may not be above `hot`. |
| `heat().lengthGrowth(length, coefficient, warming)` | Growth in length of a solid in m: length times coefficient times warming, for a small change. Below 0 when it shrinks. The coefficient (per K) comes from you and may be below 0, and so may the warming. Shrinking by the whole length or more is refused. |
| `heat().volumeGrowth(volume, coefficient, warming)` | Growth in volume in m3 of a solid that grows alike in all directions: volume times 3 times coefficient times warming. The coefficient is the one for length. Not for liquids. Shrinking by the whole volume or more is refused. |

Both heat flows are below 0 when heat goes the other way. `throughWall` takes the temperatures of the wall's two
surfaces, not of the air beside them. `intoFluid` needs a coefficient from you: it depends on the fluid and on how it moves.

Source: DOE, "Thermodynamics, Heat Transfer, and Fluid Flow", volume 2, PDF page 28, equation 2-4 (`throughWall`) and
PDF page 41, equation 2-9 (`intoFluid`); volume 1, PDF page 99, equation 1-23 (`bestEngine`).
Source: Millikan, "Mechanics, Molecular Physics and Heat", page 218, equation 186 (`lengthGrowth`) and page 219,
equation 190 (`volumeGrowth`). The book starts from the size at 0 C and ScienceCore from the size you give, which for a
solid differs far less than the coefficient itself is known to.

#### Motion, force and energy

Mass is in kg, speeds in m/s, acceleration and gravity in m/s2, distance in m, and time in s. Angles are in radians.
These calculations use `double`; extreme inputs can overflow intermediate arithmetic or lose precision.

| Motion call | Result |
|---|---|
| `motion().distance(startSpeed, time, acceleration)` | Signed distance from the start in m with steady acceleration. The start speed may be negative. |
| `motion().stoppingDistance(speed, slowing)` | Distance in m; 0 at rest, otherwise empty with no slowing. |
| `motion().throwPosition(speed, angle, time)` | Sideways position in m from launch, without air. |
| `motion().throwHeight(speed, angle, time, gravity)` | Height in m relative to launch; may be negative. |
| `motion().flightTime(speed, angle, gravity)` | Time in s to return to launch height, or empty with no gravity. |
| `motion().greatestHeight(speed, angle, gravity)` | Greatest height in m above launch, or empty with no gravity. |
| `motion().range(speed, angle, gravity)` | Horizontal range in m on flat ground, or empty with no gravity. |
| `motion().addSpeeds(firstSpeed, secondSpeed)` | Signed sum on one line, for speeds far below light speed. |

Throw angles include both 0 and pi/2. Throw position and height at a time also work with no gravity. The four calls
with an empty case return `Optional<Double>`.

A level throw (angle 0) gives a flight time and range of 0, because both are for landing at launch height. To throw from a
height, use `throwPosition` and `throwHeight`.

| Force call | Result |
|---|---|
| `force().fromAcceleration(mass, acceleration)` | Force in N. |
| `force().pressure(force, area)` | Pressure in Pa. Divide a finite force in N (0 or more) by a finite area in m2 (above 0). Overflow is refused. |
| `force().momentum(mass, speed)` | Momentum in kg m/s, with the sign of speed. |
| `force().impulse(force, time)` | Impulse in N s from average force in N. |
| `force().stoppingForceByDistance(mass, speed, distance)` | Average stopping force in N over a positive distance. |
| `force().stoppingForceByTime(mass, speed, time)` | Average stopping force in N over a positive time. |
| `force().stickingCollision(firstMass, firstSpeed, secondMass, secondSpeed)` | Common signed speed after the two bodies stick. |
| `force().elasticCollision(firstMass, firstSpeed, secondMass, secondSpeed)` | `Force.CollisionSpeeds`: signed `first()` and `second()` speeds after a head-on collision without loss. |
| `force().maximumStaticFriction(coefficient, normalForce)` | Most static friction can hold in N on a dry surface. |
| `force().kineticFriction(coefficient, normalForce)` | Sliding friction in N on a dry surface. |
| `force().slopeNormal(mass, gravity, angle)` | Normal force in N from weight on a slope. |
| `force().slopePull(mass, gravity, angle)` | Downhill pull in N from weight. |
| `force().ropeTension(weight, angle)` | Rope tension in N when a level rope balances the sideways pull. Weight is in N. |
| `force().rocketThrust(flow, exhaustSpeed, exitArea, exitPressure, outsidePressure)` | Thrust in N. Use kg/s for mass flow, m2 for area and Pa for pressure. Higher outside pressure reduces thrust and can make it negative. |
| `force().lift(liftNumber, density, speed, area)` | Lift in N. Supply the lift coefficient, density in kg/m3 and the area in m2 used to define the coefficient. |
| `force().lever(effort, effortArm, loadArm)` | Load in N balanced by an ideal lever. Use N for effort and positive perpendicular arms in m. |
| `force().spring(stiffness, stretch)` | Force in N of a stretched straight spring, stiffness in N/m and stretch in m. The spring must not be overstretched. |
| `force().pulley(load, supportingRopes)` | Effort in N to hold a load in N on an ideal pulley. Count only the rope strands supporting the load. |
| `force().rollingFriction(coefficient, normalForce)` | Rolling friction in N of a wheel that rolls steadily: coefficient times normal force, both 0 or more. The coefficient comes from you, for one wheel on one ground; it is not the one for static or kinetic friction. Using the normal force on a slope is ScienceCore's own note. |

Stopping forces are averages, and the two agree for steady slowing. Collision speeds can be negative along the shared
line, and both collision models assume no outside force. Slope angles include 0 and exclude pi/2. Rope angles exclude
0 and include pi/2.

Source for `pressure`: Millikan and Gale, "A First Course in Physics", page 13, equation 2.

| Energy call | Result |
|---|---|
| `energy().kinetic(mass, speed)` | Kinetic energy in J for speeds far below light speed. |
| `energy().height(mass, gravity, height)` | Energy in J above a chosen height in steady gravity. |
| `energy().work(force, distance)` | Work in J along a steady force in N. |
| `energy().power(work, time)` | Average power in W from work in J over a positive time. |

Masses must be positive. The classical kinetic energy and speed addition calls refuse speeds at or above light speed,
including the magnitude of a sum. ScienceCore wrote the implementation. These calls do not change how the game plays.

#### Turning

Turning speed is always in rad/s; `Unit.REVOLUTION` and `Unit.REVOLUTION_PER_MINUTE` convert turns. All inputs are
sizes, so negative values are refused. These calculations use `double`: extreme finite inputs can overflow or lose
precision on the way.

| Turning call | Result |
|---|---|
| `turning().rimSpeed(turningSpeed, radius)` | Speed at the rim in m/s; turning speed in rad/s, radius in m. |
| `turning().centripetalAcceleration(speed, radius)` | Acceleration towards the centre in m/s2 from speed along the circle. |
| `turning().centripetalAccelerationFromTurning(turningSpeed, radius)` | The same acceleration in m/s2 from turning speed. |
| `turning().centripetalForce(mass, speed, radius)` | Force towards the centre in N from speed along the circle. |
| `turning().centripetalForceFromTurning(mass, turningSpeed, radius)` | The same force in N from turning speed. |
| `turning().coriolisForce(mass, turningSpeed, speed)` | Size of the apparent Coriolis force in N seen from inside, for movement at right angles to the axis. The speed is the one measured inside. |
| `turning().spinForGravity(gravity, radius)` | Turning speed in rad/s for the wanted acceleration at the rim. Radius is measured to the feet; gravity is weaker nearer the axis, so head and feet feel different amounts. |
| `turning().torque(force, arm)` | Moment of a force at right angles to its lever arm, in N m; arm is perpendicular distance in m. |
| `turning().turningEnergy(inertia, turningSpeed)` | Energy in J of a turning body from its moment of inertia in kg m2. |

The centrifugal force seen from inside the turning body has the same size as the centripetal force and points outwards.
It is only apparent: seen from outside, the body goes off along a tangent if the inward force stops. There is no
separate centrifugal call because it would be the same number twice. The two centripetal forms agree when
`speed = rimSpeed(turningSpeed, radius)`.

Nothing in these calls changes the game.

#### Relativity

Relativistic effects in SI units. Light speed is always `Constants.LIGHT_SPEED`, exactly
299 792 458 m/s. `Unit` has it as `LIGHT_SPEED`, with `LIGHT_SECOND` and `LIGHT_MINUTE`; the symbols `ls` and `lmin` are ours.
Inputs are sizes unless a speed is on one line, where it may be negative. Speeds at or above light speed are refused
except `relativity().addSpeeds`, which may take and return light speed exactly. These calls do not change the game.

| Relativity call | Result |
|---|---|
| `relativity().lightTime(distance)` | Light's travel time in s across the distance in empty space. |
| `relativity().shareOfLight(speed)` | Share of light speed, from 0 up to but not including 1. |
| `relativity().timeFactor(speed)` | Time factor 1 / sqrt(1 - share squared), 1 at rest, growing towards infinity near light speed. |
| `relativity().gravityTimeShift(gravity, height)` | Share by which a clock higher up runs faster, for weak and steady gravity such as near a planet's ground, never black holes. |
| `relativity().shorterLength(length, speed)` | Length in m along the movement, at most the length at rest. |
| `relativity().kineticEnergy(mass, speed)` | Kinetic energy in J near light speed, with the energy at rest left out. `energy().kinetic` stays the one for ordinary speeds. |
| `relativity().addSpeeds(firstSpeed, secondSpeed)` | Combined speed in m/s on one line, never beyond light speed. Light speed plus its exact opposite is refused: 0 / 0 has no answer. |

`relativity().kineticEnergy` agrees with `energy().kinetic` at tiny speeds such as 7 m/s, because the formula is
worked out as mass times speed squared times factor squared divided by (factor plus 1). Subtracting 1 from the factor
instead gives a badly rounded answer at such speeds. ScienceCore wrote the implementation.

#### Swinging

Angles are in radians, measured from hanging straight down to the furthest point. These are calculations only:
nothing in the game changes.

| Swinging call | Result |
|---|---|
| `swinging().period(length, gravity)` | Period of a small swing in s, 1% short at 23 degrees and 7% at 60; empty with no gravity (open space). |
| `swinging().lengthForPeriod(period, gravity)` | Length in m for a wanted period; empty with no gravity. |
| `swinging().largeSwingPeriod(length, gravity, angle)` | Period of a large swing in s, for angles from 0 to 60 degrees inclusive, 0.14% short at 45 degrees and 0.43% at 60; empty with no gravity. |
| `swinging().bodyPeriod(inertia, mass, gravity, distance)` | Period of a real body in s; inertia about the axis it hangs from, distance from that axis to the centre of gravity; empty with no gravity. |
| `swinging().springPeriod(mass, stiffness)` | Period of a mass on a straight spring in s, stiffness in N/m. The spring must not be overstretched. |
| `swinging().turningSpringPeriod(inertia, turningStiffness)` | Period of a turning spring in s, turning stiffness in N m/rad. The spring must not be overtwisted. |
| `swinging().exactPeriod(length, gravity, angle)` | Exact period in s for any angle below 180 degrees, without friction; a negative angle counts as its size; empty with no gravity. |
| `swinging().angleAt(startAngle, length, gravity, time)` | Angle in radians at a time after it is let go from rest; below 0 is the other side. Small swings only. Empty with no gravity. |
| `swinging().speedAt(startAngle, length, gravity, time)` | Speed along the arc in m/s at that time; below 0 moves towards smaller angles. Small swings only. Empty with no gravity. |
| `swinging().dyingSize(startAngle, damping, time)` | Furthest angle in radians of a swing that dies out, damping in 1/s, time in s. |
| `swinging().dyingPeriod(length, gravity, damping)` | Period in s of a small swing that dies out; empty with no gravity, or when the damping is so strong that it creeps back without swinging. |

`angleAt` and `speedAt` do not refuse a large start angle, but hold only for small swings, as `period` does. Use
`exactPeriod` for the period of a larger one. After very many swings the rounding of the time adds up, so pass the time
since the start of the current swing. Damping stands for friction that grows with speed, and its value comes from you.

The period follows from force equals mass times acceleration along the arc: the pull back is mass times gravity
times sin(angle), so length times angular acceleration equals minus gravity times sin(angle). For a small angle in
radians, sin(angle) is almost the angle, which gives angular acceleration equals minus (gravity divided by length)
times angle, repeating with period 2 pi times the square root of length divided by gravity.

Source: Millikan, "Mechanics, Molecular Physics and Heat", page 96, equation 108 (simple pendulum) and page 96,
equation 106 (real body), page 89, equation 98 (straight spring) and page 90, equation 100 (turning spring). That
book's t is half a swing, so it prints pi where we use 2 pi. Source: NBS Research Paper 946 (1936), page 828,
equation 8 (large swing), a series cut after the angle squared term, and page 825, equation 7 (`dyingPeriod`) and the
heading of its table (`dyingSize`). Source: Hancock, "Elliptic Integrals", page 91 (`exactPeriod`) and page 78 (the
repeated average it uses). Both count half a swing, so we double it. `angleAt` is Millikan's pages 88 and 89, equations
92 to 94: the shadow of a point that goes around a circle at a steady speed, which for a small swing is the square root
of gravity divided by length. `speedAt` is how fast that angle changes, times the length.

#### Waves

Wavelength and the Doppler shift for light and sound in a straight line. These are calculations only: nothing in
the game changes.

| Waves call | Result |
|---|---|
| `waves().wavelength(speed, frequency)` | Wavelength in m: speed divided by frequency. |
| `waves().lightDoppler(frequency, closingSpeed)` | Received frequency in Hz; a closing speed above 0 means coming closer, below 0 means moving apart, and its magnitude must stay below light speed. |
| `waves().soundDoppler(frequency, soundSpeed, sourceSpeed)` | Received frequency in Hz from a moving source to a listener standing still; a source speed above 0 means coming closer, below 0 means moving away. A source as fast as sound or faster is refused. It does not cover a moving listener. |

Source: Millikan and Gale, "A First Course in Physics", page 318, equation 1 (wavelength). Source: NIST Technical
Note 1385, PDF page 14, equations 1 and 2 (light Doppler). With the receiver at rest and the transmitter moving
straight at it at v, f / F = 1 / (gamma (1 - v/c)) = sqrt((1 + v/c) / (1 - v/c)). Source: NASA Glenn Research
Center, "Doppler Effect" (sound). `sound().speedInGas` gives the speed of sound.

#### Electricity

Electric current, voltage, charge and resistance in SI units. These are calculations only: nothing in the game
changes. Voltage, current, power, charge and force may be below 0. Resistance, capacitance, resistivity and length are 0 or more;
area and distance are above 0.

| Electricity call | Result |
|---|---|
| `electricity().voltage(current, resistance)` | Voltage in volt: current times resistance. Current may be negative for direction. |
| `electricity().current(voltage, resistance)` | Current in ampere: voltage divided by resistance. Resistance 0 is refused, because nothing limits the current. |
| `electricity().resistance(voltage, current)` | Resistance in ohm: voltage divided by current. Both may be negative. Opposite signs are refused, because the resistance would be below 0; current 0 is refused too. |
| `electricity().power(voltage, current)` | Power in watt: voltage times current. Below 0 when the part gives power back. |
| `electricity().wireHeat(current, resistance)` | Heat from a wire in watt: current squared times resistance. Never below 0. |
| `electricity().wireResistance(resistivity, length, area)` | Resistance of a wire in ohm: resistivity times length divided by area. |
| `electricity().warmResistance(resistance, coefficient, warming)` | Resistance after warming in ohm. Resistance is at 20 C, coefficient per kelvin, warming in degrees above 20 C; coefficient and warming may be negative. An approximation: an answer below 0 is refused. |
| `electricity().inRow(resistances)` | Resistances in a row in ohm: the sum. |
| `electricity().sideBySide(resistances)` | Resistances side by side in ohm: one over the total is the sum of one over each. A 0 in the list makes the total 0. |
| `electricity().charge(capacitance, voltage)` | Charge in coulomb: capacitance times voltage. Voltage may be negative for direction. |
| `electricity().chargeForce(firstCharge, secondCharge, distance)` | Force between two small charged bodies in empty space in newton: k times the product of the charges divided by distance squared. Above 0 pushes apart, below 0 pulls together. The charges are multiplied; the sign of the product gives the direction. |
| `electricity().capacitorEnergy(capacitance, voltage)` | Energy held by a capacitor in joule: half of capacitance times voltage squared. Never below 0. |
| `electricity().coilEnergy(inductance, current)` | Energy held by a coil whose core is not full, in joule: half of inductance times current squared. Never below 0. |
| `electricity().capacitorTime(resistance, capacitance)` | Time constant of one resistance and one capacitor in s: resistance times capacitance. Resistance is 0 or more, capacitance above 0. |
| `electricity().coilTime(inductance, resistance)` | Time constant of one coil and one resistance in s: inductance divided by resistance, both above 0. |
| `electricity().charging(finalValue, time, timeConstant)` | Voltage of a capacitor, or current of a coil, that starts empty on a steady supply: final value times (1 - e^(-time / time constant)). Time is 0 or more, the time constant above 0. |
| `electricity().emptying(startValue, time, timeConstant)` | The same without a supply: start value times e^(-time / time constant). |

The charge constant is 1 / (4 pi times the vacuum permittivity), from NIST CODATA 2022. Source: DOE, "Electrical
Science", PDF pages 26, 35-38, 107, 109, 114 and 124.

The last six calls follow from that handbook's equations 1-2, 1-6, 1-9 and 1-10. Energy: power is voltage times current,
and a capacitor's current is capacitance times the change of voltage per second; added up from 0, that gives the half. A
coil is the same with voltage and current swapped. Charging: the resistance takes the part of the supply that is still
missing, so that part shrinks at a rate of 1 / time constant. Volume 2, PDF pages 25 and 36, equations 3-5 and 3-13,
prints both time constants.

`gravity().attraction(firstMass, secondMass, distance)` gives the pull between two masses in newton, from kg and the
distance between their centres in m, all above 0. Hytale has no such pull. Source: DOE, "Classical Physics", PDF page
84, equation 3-2.

#### Magnetism

Magnetic fields and induction in SI units. These are calculations only: nothing in the game changes. Magnetic flux,
field strength and field may be below 0 for direction; area, length, time, turns and permeability are above 0, and
inductance is 0 or more. Overflow is refused.

| Magnetism call | Result |
|---|---|
| `magnetism().fieldFromFlux(flux, area)` | Magnetic flux density in tesla: flux divided by area, for a section at right angles to the field. Flux may be negative for direction. |
| `magnetism().coilStrength(turns, current, length)` | Field strength in ampere per metre in a long coil, away from its ends: turns times current divided by length. Current may be negative for direction. This is the long-coil limit, ScienceCore's own note. |
| `magnetism().coilField(permeability, turns, current, length)` | Magnetic field in tesla in a coil: permeability of the core times the field strength of an empty coil. Pass `Constants.VACUUM_PERMEABILITY` for an empty coil. An iron core fills up at some point (saturation) and this does not show it. |
| `magnetism().voltageFromFlux(turns, fluxChange, time)` | Average voltage in volt while the flux changes: minus turns times the change divided by the time. A positive change gives a negative voltage. |
| `magnetism().voltageFromCurrent(inductance, currentChange, time)` | Average voltage in volt while the current through an inductance changes: minus inductance times the change divided by the time. A positive change gives a negative voltage. Inductance 0 gives 0. |
| `magnetism().wireField(permeability, current, distance)` | Field in tesla at a point outside a long straight wire: permeability times current divided by (2 pi times distance). The distance is above 0 and small beside the wire's length. Pass `Constants.VACUUM_PERMEABILITY` for air or empty space. |
| `magnetism().wireForce(field, current, length)` | Force in newton on a wire at right angles to an even field: field times current times length. For another angle, pass only the part of the field at right angles to the wire. |

The vacuum permeability `Constants.VACUUM_PERMEABILITY` is 1.25663706127e-6 H/m, from NIST CODATA 2022,
"vacuum magnetic permeability". With the vacuum permittivity and the speed of light it gives mu0 * epsilon0 * c^2 = 1,
within the published relative standard uncertainty of 1.6e-10. NIST does not endorse ScienceCore.

Source: DOE, "Electrical Science", PDF page 38, equation 1-9 (`voltageFromCurrent`), page 50, equation 1-11
(`fieldFromFlux`), page 55, equation 1-14 (`coilStrength`), page 61, equation 1-18 with 1-14 (`coilField`) and
page 63, equation 1-20 (`voltageFromFlux`).
Source: Edward B. Rosa, "The Self and Mutual Inductances of Linear Conductors", page 303, equation 1 (`wireField`). That
one is for a wire with ends; with both ends far away it becomes the one here.
Source: Millikan and Mills, "A Short University Course in Electricity, Sound, and Light", page 78, equation 2
(`wireForce`).

#### Lenses and mirrors

Distances and sizes are in m. A bad input or a result that is too large is refused.

| Light call | Result |
|---|---|
| `light().speedIn(index)` | Light's speed in a material in m/s, from its refractive index, 1 or more. |
| `light().imageDistance(focalLength, objectDistance)` | Where a thin converging lens forms the image, both inputs above 0. Below 0 when the object is closer than the focal length: the image is seen through the lens, not on a screen. Empty when the object is exactly at the focal length: there is no image. |
| `light().imageSize(objectSize, objectDistance, imageDistance)` | Size of that image, 0 or more. An image distance above 0 means upside down on a screen, below 0 upright through the lens. |
| `light().mirrorFocalLength(radius)` | Focal length of a shallow curved mirror: half its radius, which is above 0. |
| `light().bend(angle, index, newIndex)` | New angle in radians of light that goes through a flat, clear surface: sin(new angle) = sin(angle) times index divided by new index. Angles are from the line at right angles to the surface, from 0 to below pi/2. Both indexes are 1 or more. Empty when the light cannot leave, because all of it is reflected. |

These hold for thin lenses and light near the middle. Lenses that spread light are not covered.

Source: Millikan and Gale, "A First Course in Physics", page 365 (`speedIn`), page 373, equation 1 (`imageDistance`),
page 374, equation 2 (`imageSize`) and page 378 (`mirrorFocalLength`). The book compares the speed with air, ScienceCore
with empty space: about 0.03% apart. Source: Millikan and Mills, "A Short University Course in Electricity, Sound, and
Light", page 275, equations 5 and 6 (`bend`).

`radiation()` gives how radiation gets weaker with distance, with time and behind a shield. It has no doses for players.
Gray, sievert and becquerel are in `Unit`; gray and sievert do not convert into each other. `behindShield` is for a narrow
beam of one energy, so a real wall lets more through. A half-life in `materials()` is in years:
`sciencecore:uranium-235` and `sciencecore:uranium-238` are materials of their own, and plain `sciencecore:uranium` has none.

`radiation()` also has three nuclear calls. `energyFromMass(mass)` is the energy in J if all of a mass in kg turns into
energy. `missingMass(protons, neutrons, atomMass)` is how much lighter an atom is than its separate parts, in kg, and
`bindingEnergy` with the same input is the energy in J that holds it together. `atomMass` is the mass of the whole atom in
kg, electrons included; `Unit.ATOMIC_MASS_UNIT` converts it. The counts are 0 or more and not both 0, and an atom heavier
than its parts is refused. The formula leaves out the energy that holds the electrons, so a measured hydrogen mass gives
a tiny value above 0. From DOE-HDBK-1019/1-93, PDF pages 41 to 43.

Impossible input, such as a temperature below 0 K or no mass, throws a `DomainException` that names the value.

The formulas take plain numbers, so your mod handles a value that is not known. Skip the calculation then; never pass 0
for it. Bronze, for example, has no melting point:

```java
MaterialsApi materials = ScienceCoreApi.get().materials();
Heat heat = ScienceCoreApi.get().calculations().heat();
Optional<MaterialValue> melting = materials.value("sciencecore:bronze", "sciencecore:melting-point"); // empty
Optional<Double> glow = melting.map(kelvin -> heat.radiated(1, 1, kelvin.low())); // W from 1 m2, still empty
String shown = glow.map(watts -> Math.round(watts) + " W").orElse("unknown"); // "unknown", not "0 W"
```

A value can also be a range: `low()` and `high()` differ then.

### Hytale's scale

`HytaleScale.toGame(unit, value)` converts a real value to Hytale's scale, and `toReal(unit, value)` converts it back.
One block is one metre, one played second is one second on the action clock, and one unit of mass is one kilogram, so
the number in the game is the number in the SI unit. That 1 block = 1 metre is our conclusion from Hytale's numbers,
not something Hytale says. Temperatures come out in kelvin. A dose rate comes out per played second on the action clock:
it does not include the pace of ScienceCore's radiation bar. To turn a real rate into what the game bar shows per hour
played, see `RadiationApi.barRate`.

```java
double blocks = HytaleScale.toGame(Unit.FOOT, 6); // 1.8288
double feet = HytaleScale.toReal(Unit.FOOT, 1.8288); // 6
double kelvin = HytaleScale.toGame(Unit.CELSIUS, 20); // 293.15
double falling = HytaleScale.fallAcceleration(1.62); // the Moon: about 5.29 blocks/s2
```

`HytaleScale.basis(quantity)` says where the scale of a quantity comes from:

| Mark | Meaning |
|---|---|
| `HYTALE` | Hytale's own number, read from the game's files |
| `MODS` | A number our mods already use |
| `PROPOSED` | Proposed: nothing in the game uses it yet, never presented as something Hytale does |

Our mods already use MJ/L for fuel energy density, so that kind is marked `MODS`. The other new engineering scales
are our proposals. Hytale does not use them.

These calls cover the places where Hytale's scale differs:

- `calendarSeconds(realSeconds, daySeconds)` gives played seconds on the calendar clock, as
  `realSeconds * daySeconds / 86400`. Pass the world's real day length in played seconds, because admins can change it;
  at Hytale's normal day length of 2880, one real hour is 120 played seconds.
- `fallAcceleration(real)` gives ground gravity in blocks/s2, scaled so Earth's standard gravity counts as Hytale's 32.
  Use it only for falling on the ground. Machines and formulas use the real number, and
  `toGame(METRE_PER_SECOND_SQUARED, x)` stays 1 to 1. Open space has no gravity, so there is no call for it here. The 32
  is read from Hytale's server files (0.8.3, `PhysicsConstants.GRAVITY_ACCELERATION`) and is not yet proven for a
  player's own fall in the game.
- `realSeconds(calendarSeconds, daySeconds)` and `realGravity(blocks)` are the ways back from those two.
- `playedSeconds(timeOfDay, calendarSeconds, daytimeSeconds, nighttimeSeconds)` gives how long players wait until the
  calendar is that much later, and `timeAfter(timeOfDay, playedSeconds, daytimeSeconds, nighttimeSeconds)` how much
  later the calendar is after they have waited. Use these for part of a day, because day and night can run at different
  paces; `calendarSeconds` and `realSeconds` are averages over a whole day. The time of day is in calendar seconds since
  midnight, and daytime is 04:48 to 19:12. With a day of 3456 and a night of 1152 played seconds, two hours from 18:12
  (65520) take 360 played seconds.
- `ticks(seconds, rate)` gives whole server steps, rounded up, so a time above 0 is at least 1 step.
  `tickSeconds(ticks, rate)` is the way back. Pass the world's own rate, `world.getTps()`. On a slow server steps come
  later than planned, so count seconds unless you must count steps.
- `liquidVolume(level, maxLevel)` gives the liquid in one block in m³, as its level divided by that liquid's own highest
  level (`Fluid.getMaxFluidLevel()`). Flowing water at level 4 of 8 is 0.5 m³, 500 L; a source is a full block, 1,000 L.
  `liquidLevel(volume, maxLevel)` is the way back. It does not round, and Hytale has only whole levels, so you decide
  what happens to the rest. That a full block of liquid is 1 m³ is our scale.
- `soundPressureRatio(volume)` turns the `Volume` of a Hytale sound file, a change in decibels, into how many times the
  recording's sound pressure it gives: about +6 doubles it, and -100 or below is silence, as in Hytale.
  `soundVolume(ratio)` is the way back. It does not say how loud a sound is.
- `frequencyRatio(pitch)` turns the `Pitch` of a sound file, a change in semitones, into how many times the frequency:
  +12 doubles it. `soundPitch(ratio)` is the way back.

Steps and the calendar are different clocks. ScienceCore cannot see a paused calendar: check
`world.getWorldConfig().isGameTimePaused()` first, because while it is paused the later time never comes. These calls
only calculate and change nothing in the game.

`Constants.SUNLIGHT_AT_EARTH` is 1361.0 W/m2, sunlight near Earth outside the air. NASA does not endorse ScienceCore.

| Constant | Value |
|---|---|
| `Constants.SUN_POWER` | 3.828e26 W, all the light and heat the Sun gives off |
| `Constants.SUN_MASS` | 1.9884e30 kg |
| `Constants.EARTH_ORBIT_TIME` | 365.256 days in s, one turn around the Sun against the stars. `Unit.YEAR` is another year, of 365 days |
| `Constants.MOON_DISTANCE` | 3.844e8 m, half the long axis of the Moon's orbit, between the centres. The Moon comes nearer and goes farther |
| `Constants.MOON_RADIUS` | 1.7374e6 m, the Moon's mean radius |
| `Constants.MOON_MONTH` | 29.53 days in s, from one full moon to the next |
| `Constants.BODY_WATER_BOILING_PRESSURE` | 6,266 Pa (47 mmHg). Below it, water boils at the temperature of the human body |
| `Gas.EARTH_AIR` | The shares of N2, O2, Ar and CO2 in the Earth's dry air, for `gas().share`. They are rounded and add up to slightly more than 1 |

The boiling pressure is from a NASA form on ebullism, the others are from NASA's fact sheets.

`Constants.PROTON_MASS`, `Constants.NEUTRON_MASS` and `Constants.ELECTRON_MASS` are the NIST CODATA 2022 particle masses
in kilogram. NIST does not endorse ScienceCore.

### Sources of the formulas

The OSHA ionizing radiation, CDC and NASA/JPL-Caltech rows are for the radiation doses of players. The other numbers there
are game rules, and the code says so.

| Source | Address | Read on |
|---|---|---|
| NIST Special Publication 811, appendix B.8 | https://www.nist.gov/pml/special-publication-811/nist-guide-si-appendix-b-conversion-factors/nist-guide-si-appendix-b8 | 2026-12-25 |
| NIST Special Publication 811, appendix B.9 | https://www.nist.gov/pml/special-publication-811/nist-guide-si-appendix-b-conversion-factors/nist-guide-si-appendix-b9 | 2026-12-26 |
| NIST Special Publication 811, chapter 5 (units outside the SI) | https://www.nist.gov/pml/special-publication-811/nist-guide-si-chapter-5-units-outside-si | 2026-12-26 |
| NIST Special Publication 330, section 2 | https://www.nist.gov/pml/special-publication-330/sp-330-section-2 | 2026-12-25 |
| NIST Special Publication 330, section 4 | https://www.nist.gov/pml/special-publication-330/sp-330-section-4 | 2026-12-25 |
| NIST, CODATA 2022 | https://physics.nist.gov/cuu/Constants/Table/allascii.txt | 2026-12-25 |
| Notes on the Fact Sheets (the planetary fact sheet notes), NASA Goddard Space Flight Center | https://nssdc.gsfc.nasa.gov/planetary/factsheet/fact_notes.html | 2026-12-25 |
| Earth Fact Sheet, row "Solar irradiance (W/m2)", NASA Goddard Space Flight Center | https://nssdc.gsfc.nasa.gov/planetary/factsheet/earthfact.html | 2026-12-26 |
| Sun Fact Sheet, rows "Mass" and "Luminosity", NASA Goddard Space Flight Center | https://nssdc.gsfc.nasa.gov/planetary/factsheet/sunfact.html | 2026-12-27 |
| Mars Fact Sheet, row "Sidereal orbit period (days)", column Earth, NASA Goddard Space Flight Center | https://nssdc.gsfc.nasa.gov/planetary/factsheet/marsfact.html | 2026-12-27 |
| Moon Fact Sheet, rows "Semimajor axis", "Volumetric mean radius" and "Synodic period", NASA Goddard Space Flight Center | https://nssdc.gsfc.nasa.gov/planetary/factsheet/moonfact.html | 2026-12-27 |
| Earth Fact Sheet, "Atmospheric composition (by volume, dry air)", NASA Goddard Space Flight Center | https://nssdc.gsfc.nasa.gov/planetary/factsheet/earthfact.html | 2026-12-27 |
| Clinical Finding Form (CliFF), Ebullism, pages 1 and 7, NASA | https://www.nasa.gov/wp-content/uploads/2026/08/ebullism-cliff-2023.pdf | 2026-12-27 |
| Equation of State (Ideal Gas), NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/equation-of-state-ideal-gas-2/ | 2026-12-25 |
| Weight Equation, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/weight-equation/ | 2026-12-25 |
| Free Falling Objects, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/free-falling-objects/ | 2026-12-25 |
| Motion of Free Falling Object, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/motion-of-free-falling-object/ | 2026-12-25 |
| Flight To Orbit, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/flight-to-orbit/ | 2026-12-25 |
| Drag Equation, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/drag-equation/ | 2026-12-27 |
| Bernoulli's Equation, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/bernoullis-equation/ | 2026-12-27 |
| Terminal Velocity Interactive, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/termvel/ | 2026-12-27 |
| The Way Things Fall, NASA Goddard Space Flight Center | https://pwg.gsfc.nasa.gov/stargaze/Sfall.htm | 2026-12-27 |
| Frames of Reference: The Basics, NASA Goddard Space Flight Center | https://pwg.gsfc.nasa.gov/stargaze/Sframes1.htm | 2026-12-27 |
| Energy, NASA Goddard Space Flight Center | https://pwg.gsfc.nasa.gov/stargaze/Senergy.htm | 2026-12-27 |
| Ballistic Flight Equations, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/ballistic-flight-equations/ | 2026-12-27 |
| Lift Equation, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/lift-equation/ | 2026-12-27 |
| Thrust Equation, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/thrust-force/ | 2026-12-27 |
| DOE Fundamentals Handbook: Classical Physics (DOE-HDBK-1010-92), U.S. Department of Energy | https://www.energy.gov/sites/default/files/2026-04/DOE-HDBK-1010-92.pdf | 2026-12-27 |
| DOE Fundamentals Handbook: Electrical Science, Volume 1 (DOE-HDBK-1011/1-92), U.S. Department of Energy | https://www.energy.gov/sites/default/files/2026-04/DOE-HDBK-1011-92_VOL1.pdf | 2026-12-27 |
| DOE Fundamentals Handbook: Electrical Science, Volume 2 (DOE-HDBK-1011/2-92), U.S. Department of Energy | https://www.energy.gov/sites/default/files/2026-04/DOE-HDBK-1011-92_VOL2.pdf | 2026-12-27 |
| DOE Fundamentals Handbook: Thermodynamics, Heat Transfer, and Fluid Flow, Volume 1 (DOE-HDBK-1012/1-92), U.S. Department of Energy | https://www.energy.gov/sites/default/files/2026-04/DOE-HDBK-1012-92_VOL1.pdf | 2026-12-27 |
| DOE Fundamentals Handbook: Thermodynamics, Heat Transfer, and Fluid Flow, Volume 2 (DOE-HDBK-1012/2-92), U.S. Department of Energy | https://www.energy.gov/sites/default/files/2026-04/DOE-HDBK-1012-92_VOL2.pdf | 2026-12-27 |
| DOE Fundamentals Handbook: Thermodynamics, Heat Transfer, and Fluid Flow, Volume 3 (DOE-HDBK-1012/3-92), U.S. Department of Energy | https://www.energy.gov/sites/default/files/2026-04/DOE-HDBK-1012-92_VOL3.pdf | 2026-12-27 |
| DOE Fundamentals Handbook: Nuclear Physics and Reactor Theory, Volume 1 (DOE-HDBK-1019/1-93), U.S. Department of Energy | https://www.energy.gov/sites/default/files/2026-04/DOE-HDBK-1019-93_VOL1.pdf | 2026-12-27 |
| A First Course in Physics, Millikan and Gale, revised edition (Ginn and Company, 1913) | https://archive.org/details/firstcourseinphy00millrich | 2026-12-27 |
| NBS Research Paper 946, The Value of Gravity at Washington, Heyl and Cook, National Bureau of Standards (1936) | https://nvlpubs.nist.gov/nistpubs/jres/17/jresv17n6p805_A1b.pdf | 2026-12-27 |
| NIST Technical Note 1385, Global Position System Receivers and Relativity, Ashby and Weiss (1999) | https://nvlpubs.nist.gov/nistpubs/Legacy/TN/nbstechnicalnote1385.pdf | 2026-12-27 |
| Relativity: The Special and General Theory, Albert Einstein, translated by Robert W. Lawson (Henry Holt and Company, copyright 1920, printed 1921) | https://archive.org/details/cu31924011804774 | 2026-12-27 |
| Doppler Effect, NASA Glenn Research Center | https://www.grc.nasa.gov/www/k-12/airplane/doppler.html | 2026-12-27 |
| Speed of Sound Interactive, NASA Glenn Research Center | https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/speed-of-sound-interactive/ | 2026-12-27 |
| Motion in a Circle, NASA Goddard Space Flight Center | https://pwg.gsfc.nasa.gov/stargaze/Scircul.htm | 2026-12-27 |
| The Rotating Earth, NASA Goddard Space Flight Center | https://pwg.gsfc.nasa.gov/stargaze/Srotfram1.htm | 2026-12-27 |
| Accelerated Frames of Reference: Inertial Forces, NASA Goddard Space Flight Center | https://pwg.gsfc.nasa.gov/stargaze/Sframes2.htm | 2026-12-27 |
| Artificial Gravity in Mars Orbit for Crew Acclimation, NASA Marshall Space Flight Center | https://ntrs.nasa.gov/api/citations/20200002331/downloads/20200002331.pdf | 2026-12-27 |
| Elliptic Integrals, Harris Hancock, Mathematical Monographs 18 (Wiley, 1917) | https://archive.org/details/ellipticintegral00hancuoft | 2026-12-27 |
| Mechanics, Molecular Physics and Heat, Robert A. Millikan (Ginn and Company, 1903) | https://archive.org/details/mechanicsmolecul00millrich | 2026-12-27 |
| Kepler's First Law of Planetary Motion, NASA Goddard Space Flight Center | https://pwg.gsfc.nasa.gov/stargaze/Skepl1st.htm | 2026-12-27 |
| How Orbital Motion is Calculated, NASA Goddard Space Flight Center | https://pwg.gsfc.nasa.gov/stargaze/Smotion.htm | 2026-12-27 |
| From Stargazers to Starships, section 21, NASA Goddard Space Flight Center | https://pwg.gsfc.nasa.gov/stargaze/Skepl3rd.htm | 2026-12-25 |
| Introduction to On-Orbit Thermal Environments, 2014, NASA Engineering and Safety Center | https://tfaws.nasa.gov/wp-content/uploads/On-Orbit_Thermal_Environments_TFAWS_2014.pdf | 2026-12-25 |
| The Inverse Square Law of Light, NASA WISE mission education, University of California, Berkeley | https://www.nasa.gov/wp-content/uploads/2021/07/583137main_inverse_square_law_of_light.pdf | 2026-12-25 |
| USGS, Specific Heat Capacity and Water | https://www.usgs.gov/special-topics/water-science-school/science/specific-heat-capacity-and-water | 2026-12-25 |
| OSHA, Ionizing Radiation Equations | https://www.osha.gov/ionizing-radiation/introduction/ionizing-radiation-equations | 2026-12-25 |
| CDC, Acute Radiation Syndrome: Information for Clinicians | https://www.cdc.gov/radiation-emergencies/hcp/clinical-guidance/ars.html | 2026-12-25 |
| National Bureau of Standards, Circular 583 | https://doi.org/10.6028/NBS.CIRC.583 | 2026-12-25 |
| NASA/JPL-Caltech, NASA Curiosity: First Mars Age Measurement and Human Exploration Help | https://www.jpl.nasa.gov/news/nasa-curiosity-first-mars-age-measurement-and-human-exploration-help/ | 2026-12-26 |
| NIST Special Publication 330, section 5 | https://www.nist.gov/pml/special-publication-330/sp-330-section-5 | 2026-12-26 |
| NIST Special Publication 811, chapter 4 | https://www.nist.gov/pml/special-publication-811/nist-guide-si-chapter-4-two-classes-si-units-and-si-prefixes | 2026-12-26 |
| NIST Special Publication 811, chapter 7 | https://www.nist.gov/pml/special-publication-811/nist-guide-si-chapter-7-rules-and-style-conventions-expressing-values | 2026-12-26 |
| NIST, physics.nist.gov/cuu/Units/binary.html | https://physics.nist.gov/cuu/Units/binary.html | 2026-12-26 |
| NIST Special Publication 811, chapter 8 | https://www.nist.gov/pml/special-publication-811/nist-guide-si-chapter-8 | 2026-12-26 |
| OSHA, Technical Manual Section III Chapter 5: Noise | https://www.osha.gov/otm/section-3-health-hazards/chapter-5 | 2026-12-26 |
| USGS, National Field Manual, TWRI Book 9 chapter A6 section 6.4 "pH" | https://pubs.usgs.gov/twri/twri9a6/twri9a64/twri9a_6.4_ver1.3.pdf | 2026-12-26 |
| Millikan and Mills, "A Short University Course in Electricity, Sound, and Light" | https://archive.org/details/shortuniversityc00millrich | 2026-12-27 |
| Edward B. Rosa, "The Self and Mutual Inductances of Linear Conductors", Bulletin of the Bureau of Standards, volume 4, number 2 (1908) | https://nvlpubs.nist.gov/nistpubs/bulletin/04/nbsbulletinv4n2p301_A2b.pdf | 2026-12-27 |
| US Army and Marine Corps, "Earthmoving Operations", TM 3-34.62/MCRP 3-40D.9 | https://armypubs.army.mil/epubs/DR_pubs/DR_a/ARN47203-TM_3-34.62-001-WEB-2.pdf | 2026-12-27 |
