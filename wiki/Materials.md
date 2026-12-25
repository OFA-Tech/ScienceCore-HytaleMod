# Materials

ScienceCore knows 118 elements and 27 more materials. Other mods can add their own. You can look them all up on the
[Materials page](Screens).

## The elements

All 118 elements of the periodic table, from hydrogen to oganesson. The id is the English name in lower case, for
example `sciencecore:iron`.

## The others

| Material | Id | Sort |
|---|---|---|
| Water | `sciencecore:water` | Compound |
| Steam | `sciencecore:steam` | Compound |
| Lava | `sciencecore:lava` | Mixture |
| Bronze | `sciencecore:bronze` | Mixture |
| Adamantite | `sciencecore:adamantite` | Only in the game |
| Mithril | `sciencecore:mithril` | Only in the game |
| Onyxium | `sciencecore:onyxium` | Only in the game |
| Prisma | `sciencecore:prisma` | Only in the game |
| Brass (90% Copper) | `sciencecore:brass-90` | Mixture |
| Brass (70% Copper) | `sciencecore:brass-70` | Mixture |
| Carbon Steel (0.28% Carbon) | `sciencecore:carbon-steel-0-28` | Mixture |
| Carbon Steel (0.60% Carbon) | `sciencecore:carbon-steel-0-60` | Mixture |
| Leaded Bronze (10% Tin, 20% Lead) | `sciencecore:leaded-bronze` | Mixture |
| Titanium Ti-6Al-4V | `sciencecore:ti-6al-4v` | Mixture |
| Gasoline | `sciencecore:gasoline` | Mixture |
| Diesel | `sciencecore:diesel` | Mixture |
| Kerosene | `sciencecore:kerosene` | Mixture |
| Heavy Fuel Oil | `sciencecore:heavy-fuel-oil` | Mixture |
| Crude Oil | `sciencecore:crude-oil` | Mixture |
| Ethanol | `sciencecore:ethanol` | Compound |
| Biodiesel | `sciencecore:biodiesel` | Mixture |
| Natural Gas | `sciencecore:natural-gas` | Mixture |
| Anthracite | `sciencecore:anthracite` | Mixture |
| Bituminous Coal | `sciencecore:bituminous-coal` | Mixture |
| Subbituminous Coal | `sciencecore:subbituminous-coal` | Mixture |
| Lignite | `sciencecore:lignite` | Mixture |
| Coke | `sciencecore:coke` | Mixture |

## The values

| Value | Id | Unit |
|---|---|---|
| Atomic weight | `sciencecore:atomic-weight` | u |
| Density | `sciencecore:density` | g/cm³ |
| Melting point | `sciencecore:melting-point` | K |
| Boiling point | `sciencecore:boiling-point` | K |
| Higher heating value by mass | `sciencecore:higher-heating-value-mass` | MJ/kg |
| Higher heating value by volume | `sciencecore:higher-heating-value-volume` | MJ/L |

Water has a density, a melting point and a boiling point. Lava has only a density, as the range seen in one flow of Mauna
Loa in 1984. Bronze has no values, because they depend on how much tin is in it. The numbers of water and
lava come from the U.S. Geological Survey.

Steam has only a density, for saturated steam at 100 °C and 1 atm. At another temperature or pressure it is different.
The number comes from the National Bureau of Standards (1939), today called NIST.

The six alloys each have one value, measured on a sample of that make-up. The two brasses, the two carbon steels and the
leaded bronze have a density. Ti-6Al-4V has a melting point: the temperature where it starts to melt. The numbers come from
the National Bureau of Standards (1921 to 1977). An alloy with another make-up or treatment differs.

The fuels have only a higher heating value: the heat of burning them, with the heat that the steam in the smoke still
holds. Coals and coke have it by mass, the other fuels by volume, as the source gives it. The lower heating value, without
the heat of that steam, has no source yet and is not listed. The numbers come from the U.S. Energy Information
Administration (Sep 2026). They are averages, so a real fuel can differ.

A value that is not known says "unknown". It is never shown as 0 or guessed. The source of the numbers is in the file
[NOTICE](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/main/NOTICE).

## Items and liquids

Mods link their items to a material and a form, such as `bar` or `ore`. Hytale's own ores and bars are linked already.
A recipe can then ask for "any iron bar" and take the bar of any mod.
