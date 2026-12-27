# Screens

Open ControlCore with **Ctrl+F** (its default key), go to **Mod Hub** and pick **Materials** or **Radiation**.

## Finding a material

- **Search by name, symbol or id** finds, for example, `iron`, `Fe` or `sciencecore:iron`.
- **Sort** shows only one sort, such as **Element** or **Only in the game**.

At most 30 cards are shown at once. Search to find the others.

## A material's card

Click a card to open it. It shows:

- **Id**, which mods and commands use
- **Made of**, for a mixture whose parts are known
- each value with its unit, or "unknown"
- **Items** and **Liquids** that mods have linked to it

## For admins

Only admins see these on a card:

- **Set for this server** changes a value for everyone on this server. Write a number above 0.
- **Back to default** takes that back. It is there only when the server has its own value.
- **Item machines make** chooses which mod's item machines make, when several mods have the same one. **Default** takes
  the choice back.

Each change is written in ControlCore's History with who did it, and can be undone there. ControlCore refuses if the value
was changed again since, or if the material or the item is gone. Somebody who is admin only in ScienceCore cannot undo from
History, because ControlCore asks for its own right to undo first. They can use the controls above.

## Radiation

Everyone sees their own two doses. What they do is on [Radiation](Radiation). One is never turned into the other:

- **Quick dose** comes from strong sources, in Gy, and makes sick. **Sickness**, **Time left** and **What comes next** say
  how far it is.
- **Adds dose now** names what gives a dose at this moment, the strongest first, such as an item in a container. It never
  says where, so it cannot be used to find hidden chests. Nothing is listed while no dose comes in.
- **Slow dose in the game** comes from places such as other planets, in mSv. A full bar halves
  **Healing from food and potions** until it is below half. In the illness they heal nothing.
- **Real slow dose for the time played** is what a body would really have received, without the faster pace of the game.
- **This place, real** and **This place, in the game** say how strong the radiation is where you are, or "unknown".

A line on the screen says so while you take in radiation or are sick from it, and names the strongest source. Hide it with **Radiation line** in
ControlCore's preferences, under HUD.

Admins also choose a **Player** who is online, and can use **Set the quick dose**, **Set the slow dose** and
**Clear both doses**. These changes are in ControlCore's History too, but cannot be undone from there.
