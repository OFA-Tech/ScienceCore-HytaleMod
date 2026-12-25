# In-game checks

**Nothing here has been checked in Hytale yet.** The rules behind it pass their unit tests, but no server or game has run
with this mod. A check keeps its id; a new one gets the next free number.

You need a server with ControlCore 0.27.0 or newer and ScienceCore, one admin and one player without rights. Do the
checks in this order. To open the page: **Ctrl+F**, **Mod Hub**, **Materials**.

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

The calculations have nothing to check in the game: they do not use it.
