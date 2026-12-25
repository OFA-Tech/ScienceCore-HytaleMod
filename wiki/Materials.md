# Materials

ScienceCore knows 118 elements and 7 more materials. Other mods can add their own. You can look them all up on the
[Materials page](Screens).

## The elements

All 118 elements of the periodic table, from hydrogen to oganesson. The id is the English name in lower case, for
example `sciencecore:iron`.

## The others

| Material | Id | Sort |
|---|---|---|
| Water | `sciencecore:water` | Compound |
| Lava | `sciencecore:lava` | Mixture |
| Bronze | `sciencecore:bronze` | Mixture |
| Adamantite | `sciencecore:adamantite` | Only in the game |
| Mithril | `sciencecore:mithril` | Only in the game |
| Onyxium | `sciencecore:onyxium` | Only in the game |
| Prisma | `sciencecore:prisma` | Only in the game |

## The values

| Value | Id | Unit |
|---|---|---|
| Atomic weight | `sciencecore:atomic-weight` | u |
| Density | `sciencecore:density` | g/cm³ |
| Melting point | `sciencecore:melting-point` | K |
| Boiling point | `sciencecore:boiling-point` | K |

Water has a density, a melting point and a boiling point. Lava has only a density, as the range seen in one flow of Mauna
Loa in 1984. Bronze has no values, because they depend on how much tin is in it. The numbers of water and
lava come from the U.S. Geological Survey.

A value that is not known says "unknown". It is never shown as 0 or guessed. The source of the numbers is in the file
[NOTICE](https://github.com/OFA-Tech/ScienceCore-HytaleMod/blob/main/NOTICE).

## Items and liquids

Mods link their items to a material and a form, such as `bar` or `ore`. Hytale's own ores and bars are linked already.
A recipe can then ask for "any iron bar" and take the bar of any mod.
