# Commands and their screens

Every command has a screen, so nobody has to type one. The commands stay for the server console.

Open ControlCore with **Ctrl+F** (its default key), go to **Mod Hub** and pick **Materials**. Everyone may look; the
controls that change something are shown to admins only.

| Command | Screen | Control |
| --- | --- | --- |
| `/sc-materials [--search]` | Materials | **Search by name, symbol or id** and **Sort**; the cards are the list |
| `/sc-material <id>` | A material's card | Click the card: it shows the **Id**, every value, the **Items** and the liquids |
| `/sc-material-set <id> <value> <number>` | A material's card | **Set for this server** under the value |
| `/sc-material-reset <id> <value>` | A material's card | **Back to default** under a value set on this server |
| `/sc-material-item <id> <form> <item>` | A material's card | **Item machines make** |
| `/sc-material-item-reset <id> <form>` | A material's card | "Default" in **Item machines make** |

One thing has no control: taking back a value whose material, or kind of value, came from a mod that is no longer
installed. The value does nothing until that mod is back, and then the screen shows it again.

A test fails when a command or a control named here does not exist.
