# In-game checks

**Nothing here has been checked in Hytale yet.** The rules behind it pass their unit tests, but no server or game has run
with this mod. A check keeps its id; a new one gets the next free number.

You need a server with ControlCore 0.27.0 or newer and ScienceCore, one admin and one player without rights. Do the
checks in this order. To open a page: **Ctrl+F**, **Mod Hub**, then **Materials** or
**Radiation**.

| Id | Do this | Right if | If not, look at |
|---|---|---|---|
| SC-01 | Start the server | It starts, and the log has no error that names `ScienceCore` | The error in the log |
| SC-02 | As the player, open Mod Hub | **Materials** is there with its icon, and opens | `MaterialsHubPage`, `Icons/Materials.png` |
| SC-03 | Search for `iron`, then `Fe`, then clear the search. Choose each entry of **Sort** | The cards follow each time. With no search and **Sort** on All it says that 30 of 171 are shown | `MaterialsPage` |
| SC-04 | Open the cards of Oxygen, Uranium-235, Water, Lava, Tar, Chalcopyrite and Mithril | Oxygen has numbers with units and a source, Uranium-235 has a half-life of 704000000 yr, Water has numbers and lists its liquids, Lava has a density range, Tar lists its liquids and has no numbers, Chalcopyrite lists its three elements with their shares and says that its density is calculated, Mithril says "unknown" and never 0. Nothing is cut off | `MaterialWords`, the length of the texts |
| SC-16 | Search for and open the cards of Brass (90% Copper), Titanium Ti-6Al-4V, Diesel, Subbituminous Coal, Steam and Diamond | Each value has its unit, conditions and source. Brass: density 8.804 g/cm³, made of Copper 90.26% and Zinc 9.7%. Titanium Ti-6Al-4V: melting point 1943 K. Diesel: 38.29 MJ/L. Subbituminous Coal: 19.771 - 20.934 MJ/kg. Steam: density 0.00059773 g/cm³. Diamond: density 3.5155 g/cm³, calculated, made of Carbon 100%. Every other value says "unknown" | `BuiltInMaterials`, `MaterialWords` |
| SC-05 | As the player, open the card of Iron | There is no field, list or button to change it | `MaterialsPage.details` |
| SC-06 | As the admin, open Iron and write 9.5 in **Set for this server** under Density | The card says 9.5 g/cm³, set on this server. The player sees it too after opening the card again | `MaterialService.setValue` |
| SC-07 | Write `heavy`, then `0`, in the same field | Both are refused with "Write a number above 0.", and 9.5 stays | `MaterialsPage.reply` |
| SC-08 | Stop and start the server, and open Iron again | It still says 9.5 | `materials.json` in the mod's data folder |
| SC-09 | Press **Back to default** | The old number and its source are back, and the button is gone | `MaterialService.resetValue` |
| SC-10 | On Iron, choose the bar in **Item machines make**, then "Default" | Each choice stays after the card is opened again | `MaterialsPage.choice` |
| SC-11 | As the admin, open ControlCore's History | SC-06, SC-09 and SC-10 are there with the admin's name, the old and the new value. They cannot be undone from there yet | `ControlCoreHistory` |
| SC-12 | Set the game to Portuguese, then to Spanish, and open the page | The names, labels and the refusal of SC-07 are in that language, with their accents | The `.lang` files, `Texts` |
| SC-13 | Let the admin and the player search for different things at the same time | Each keeps their own search. It is empty after leaving and joining again | `MaterialsHubPage` |
| SC-14 | As the admin, open ControlCore's Health tab | No clash that names ScienceCore | `HytaleMaterialIds` |
| SC-15 | With a mod whose recipe asks for the tag `Material=sciencecore:iron/bar`, open that recipe's bench | The Iron Bar is accepted | `HytaleGameItems` |
| SC-17 | As the player, open **Radiation** | It has its icon. The doses are 0, the place is "unknown" without a mod that knows it, and there is no list, field or button | `RadiationHubPage`, `Icons/Radiation.png` |
| SC-18 | As the admin, open **Radiation**, choose the player and set the quick dose to 1. Watch the player for 3 minutes | After 30 seconds they walk slowly, and 2 minutes later at normal speed again. The page then says "False recovery" and that this is not the end | `HytaleBodies.slow` |
| SC-19 | In ControlCore's settings, set **Length of the radiation sickness** to 0.1. Clear the player's doses, set 3 Gy and wait 3 minutes | In the illness health falls to a tenth and no further, and after it the page says "None" | `HytaleBodies.takeHealth` |
| SC-20 | The same with 10 Gy | The player dies with the message about radiation sickness. After they come back both doses are 0 | `HytaleBodies.takeHealth`, `HytaleBodies.Revivals` |
| SC-21 | Switch **Radiation can kill** off and do SC-20 again. Then set both settings back | Health stops at a tenth and the player lives | `ControlCoreRadiationSettings` |
| SC-22 | Hurt the player to about half health. Let them eat one food that heals and drink one health potion, and note how much each heals. Do it again with the slow dose at 100, and again in the illness of 3 Gy. Then clear the doses and do it once more | Half as much with the slow dose at 100, nothing in the illness, all of it after clearing. Health may jump up and back for a moment. The page says "Half" and "None" under **Healing from food and potions** | `HytaleHealing` |
| SC-23 | Give the player 0.2 Gy and 40 mSv. Let them leave and join, then restart the server | Both times the doses are still there, a little lower for the time played | `ControlCoreDoses` |
| SC-24 | Switch **Radiation** off while a player is in the first sickness, then on again | They walk at normal speed within a second, and the page says that radiation is off | `RadiationService.turn` |
| SC-25 | As the admin, open History | The changes of SC-18 to SC-23 are there with the admin's name, the player and both doses before and after | `Doses.change` |
| SC-26 | Set the player's quick dose to 1 and look at their screen. In ControlCore's preferences, under HUD, switch **Radiation line** off and on. Then clear the doses | A line above the hotbar says the stage and the time left, counting down. It covers nothing else, goes and comes with the preference, and is gone after the doses are cleared | `HytaleDoseLine`, `DoseLine.ui` |
| SC-27 | Set the player's quick dose to 1. In the first sickness let them leave and join, then do it again with a restart of the server | Both times the page says the same stage and nearly the same time left, and they walk slowly again | `ControlCoreDoses`, `RadiationService.leave` |
| SC-28 | Set the player's quick dose to 1. While the line is on the screen send them to another world, and clear the doses as they arrive. Set 1 Gy again, let the player die and come back | The line is gone within a few seconds both times, and does not stay or show twice | `HytaleDoseLine.show` |
| SC-29 | Put armour on the player and note how worn each piece is. Do SC-20 again and look at the armour just before they die | The armour is exactly as worn as before, and the message is still the one about radiation sickness | `HytaleBodies.takeHealth`, `SC_Radiation.json` |
| SC-30 | Set **Length of the radiation sickness** back to 1, clear the player's doses, set 3 Gy and wait 13 minutes | In the illness health falls evenly, one point about every 6 seconds with 100 health, and never stands still for a minute above a tenth | `HytaleBodies.takeHealth`, `WholeHits` |
| SC-31 | **Not yet:** carried items give no dose until TechnicalCore has its medicine. Then: put one stack of thorium ore in the hotbar, move it to the storage and the backpack, throw it away, pick it up, change the world, leave and join | The line on the screen comes within 2 seconds of getting the stack, stays while it is moved, goes when it is thrown away, and is there again after the change of world and the join | `HytaleBodies.InventoryChanges`, `HytaleBodies.carried` |
| SC-32 | **Not yet:** placed sources give no dose until TechnicalCore has its medicine and a block that radiates. Then: stand 4 blocks from one, put a stone block, an iron block and an open door in between, one after another; break the source; leave until its land is unloaded and come back; restart the world | Stone halves what comes in, iron stops it, the door changes nothing, each within 5 seconds. Nothing comes in after the source is broken, and exactly one source is there after coming back and after the restart | `HytaleBodies.eyes`, `HytaleBodies.block`, `HytaleWorlds`, `HytaleGameEvents` |
| SC-33 | In the illness of 3 Gy let an admin set the player's health to full with Hytale's own command. Then let the player die and come back | The command heals all of it, and the player comes back with full health | `HytaleHealing` |
| SC-34 | Give the player 10 Gy. In the illness note the time left, switch them to creative for 2 minutes and back. Do the same with Hytale's command that makes a player invulnerable, and once let them leave and join while in creative | The time left and their health stand still while they cannot be hurt, go on from the same place after it, and the player still dies | `HytaleBodies`, `RadiationService.turn` |

The calculations have nothing to check in the game: they do not use it.
