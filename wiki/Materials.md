# Materials

ScienceCore knows 118 elements, 7 isotopes and 56 more materials. Other mods can add their own. You can look them all up on the
[Materials page](Screens).

## The elements

All 118 elements of the periodic table, from hydrogen to oganesson. The id is the English name in lower case, for
example `sciencecore:iron`.

## The isotopes

An isotope is one kind of atom of an element. These seven are radioactive, and each has only a half-life: the time until
half of it is gone. The card of the element itself says "unknown", because its isotopes differ. The numbers come from the
U.S. Geological Survey. They do nothing to players.

| Isotope | Id | Half-life |
|---|---|---|
| Uranium-238 | `sciencecore:uranium-238` | 4.5 billion years |
| Uranium-235 | `sciencecore:uranium-235` | 704 million years |
| Thorium-232 | `sciencecore:thorium-232` | 14.0 billion years |
| Rubidium-87 | `sciencecore:rubidium-87` | 48.8 billion years |
| Potassium-40 | `sciencecore:potassium-40` | 1.25 billion years |
| Samarium-147 | `sciencecore:samarium-147` | 106 billion years |
| Carbon-14 | `sciencecore:carbon-14` | 5,730 years |

## The others

| Material | Id | Sort |
|---|---|---|
| Water | `sciencecore:water` | Compound |
| Steam | `sciencecore:steam` | Compound |
| Sea Water | `sciencecore:sea-water` | Mixture |
| Brine (25% Salt) | `sciencecore:brine-25` | Mixture |
| Lava | `sciencecore:lava` | Mixture |
| Tar | `sciencecore:tar` | Mixture |
| Void Tar | `sciencecore:void-tar` | Only in the game |
| Slime | `sciencecore:slime` | Only in the game |
| Red Slime | `sciencecore:red-slime` | Only in the game |
| Poison | `sciencecore:poison` | Only in the game |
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
| Tin Bronze (90% Copper, 10% Tin) | `sciencecore:tin-bronze` | Mixture |
| Titanium Ti-6Al-4V | `sciencecore:ti-6al-4v` | Mixture |
| Hematite | `sciencecore:hematite` | Compound |
| Magnetite | `sciencecore:magnetite` | Compound |
| Chalcopyrite | `sciencecore:chalcopyrite` | Compound |
| Chalcocite | `sciencecore:chalcocite` | Compound |
| Bornite | `sciencecore:bornite` | Compound |
| Malachite | `sciencecore:malachite` | Compound |
| Acanthite | `sciencecore:acanthite` | Compound |
| Linnaeite | `sciencecore:linnaeite` | Compound |
| Thorite | `sciencecore:thorite` | Compound |
| Corundum | `sciencecore:corundum` | Compound |
| Beryl | `sciencecore:beryl` | Compound |
| Halite | `sciencecore:halite` | Compound |
| Calcite | `sciencecore:calcite` | Compound |
| Diamond | `sciencecore:diamond` | Compound |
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
| Methanol | `sciencecore:methanol` | Compound |
| Acetone | `sciencecore:acetone` | Compound |
| Glycerol | `sciencecore:glycerol` | Compound |
| Sulfuric Acid | `sciencecore:sulfuric-acid` | Compound |
| Nitric Acid | `sciencecore:nitric-acid` | Compound |
| Hydrogen Peroxide | `sciencecore:hydrogen-peroxide` | Compound |
| Ammonia | `sciencecore:ammonia` | Compound |

## The values

| Value | Id | Unit |
|---|---|---|
| Atomic weight | `sciencecore:atomic-weight` | u |
| Density | `sciencecore:density` | g/cm³ |
| Melting point | `sciencecore:melting-point` | K |
| Boiling point | `sciencecore:boiling-point` | K |
| Specific heat | `sciencecore:specific-heat` | J/(kg·K) |
| Heat to reach the melting point | `sciencecore:heat-to-melting-point` | kJ/kg |
| Heat to melt | `sciencecore:heat-of-melting` | kJ/kg |
| Heat to evaporate | `sciencecore:heat-of-evaporation` | kJ/kg |
| Higher heating value by mass | `sciencecore:higher-heating-value-mass` | MJ/kg |
| Higher heating value by volume | `sciencecore:higher-heating-value-volume` | MJ/L |
| Half-life | `sciencecore:half-life` | yr |

Heat to reach the melting point is counted from 25 °C.

Water has a density, a melting point, a boiling point and, as a liquid, a specific heat. Bronze has no values, because they depend on how much tin is in
it, and Hytale does not say. The numbers of water come from the U.S. Geological Survey, and so do the next three.

Lava has two ranges, and each comes from one Hawaiian lava, so another lava differs. The density is from a flow of Mauna Loa in
1984. The melting range, 1,253 to 1,478 K (980 to 1,205 °C, give or take 10), is from the Makaopuhi lava lake of 1965: at the lower
end it is as good as solid, at the upper end all of it is liquid. The upper end is an estimate from what the lava is made
of. The boiling point is unknown.

Sea water has only a density, about 1.025 g/cm³. The source does not say at which temperature.

Brine has only a density, for water with 25% salt by weight at 25 °C. With less salt it is lighter.

Tar has no values, because they differ from one kind of tar to the next. Void tar, slime, red slime and poison exist only
in the game, so they have none either.

Steam has only a density, for saturated steam at 100 °C and 1 atm. At another temperature or pressure it is different.
The number comes from the National Bureau of Standards (1939), today called NIST.

The seven alloys each have one value, for a sample of that make-up. The two brasses, the two carbon steels, the leaded
bronze and the tin bronze have a density. The tin bronze also has a little lead, antimony and zinc in it, and its source does
not say at which temperature. It is not the bronze of Hytale, and no item is linked to it. Ti-6Al-4V has a
melting point: the temperature where it starts to melt. The numbers come from the National Bureau of Standards (1921 to 1977). An alloy with another make-up or treatment differs.

Silver, aluminum, gold, cobalt, copper, iron, nickel, lead, tin, titanium and zinc have a specific heat, the heat to reach
the melting point and the heat to melt. The numbers come from the U.S. Geological Survey. For iron and titanium the two heats
come from two of its bulletins, and the card says which. Water has the heat to melt ice and the heat to evaporate, at
100 °C and 1 atm, from the National Bureau of Standards. No other material has a heat to evaporate. For every other material, thorium and bronze for example, these are unknown, never 0.

The minerals have only a density. It is calculated from X-ray data for the pure crystal, so a real piece of ore, with rock in
it, differs. The numbers come from the U.S. Geological Survey. The card of a mineral shows the share of each element by
weight, worked out from its formula:

| Mineral | Formula |
|---|---|
| Hematite | Fe₂O₃ |
| Magnetite | Fe₃O₄ |
| Chalcopyrite | CuFeS₂ |
| Chalcocite | Cu₂S |
| Bornite | Cu₅FeS₄ |
| Malachite | Cu₂(OH)₂CO₃ |
| Acanthite | Ag₂S |
| Linnaeite | Co₃S₄ |
| Thorite | ThSiO₄ |
| Corundum | Al₂O₃ |
| Beryl | Be₃Al₂Si₆O₁₈ |
| Halite | NaCl |
| Calcite | CaCO₃ |
| Diamond | C |

The chalcopyrite that was measured had a little less sulfur than its formula: CuFeS1.90. Diamond is only carbon, but denser than the
density on the card of Carbon. No item is linked to a mineral.

The fuels have a higher heating value: the heat of burning them, with the heat that the steam in the smoke still
holds. Coals and coke have it by mass, the other fuels by volume, as the source gives it. The lower heating value, without
the heat of that steam, has no source yet and is not listed. The numbers come from the U.S. Energy Information
Administration (Sep 2026). They are averages, so a real fuel can differ.

Ethanol, kerosene and gasoline also have a density, and ethanol and kerosene a melting and a boiling point. Kerosene is a
mixture and boils over a range. Gasoline does too, but its source gives only one number, so its boiling point is unknown.

Methanol, acetone, glycerol, sulfuric acid, nitric acid and hydrogen peroxide are liquids at room temperature. Ammonia is a
gas at room temperature: it is liquid only when cold or under pressure, and its density is unknown. Glycerol falls apart
before it boils, so it has no boiling point. The density of sulfuric acid is for 96 to 98% acid. The source does not say how
strong the sulfuric and the nitric acid were for the boiling points.

These numbers come from the NIOSH Pocket Guide to Chemical Hazards of the CDC. The densities are at 20 °C, but for nitric
acid (25 °C) and gasoline (60 °F, which is 15.6 °C).

Biodiesel has a density at 15.5 °C and a boiling range, both for pure biodiesel (B100). They come from the U.S. Department of
Energy. The density and boiling point of diesel and crude oil are unknown.

A value that is not known says "unknown". It is never shown as 0 or guessed. The source of the numbers is in the file
[NOTICE](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/main/NOTICE).

## Items and liquids

Mods link their items to a material and a form, such as `bar` or `ore`. Hytale's own ores, bars and liquids are linked already.
A recipe can then ask for "any iron bar" and take the bar of any mod.
