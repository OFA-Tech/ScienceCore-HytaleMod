# Commands and permissions

Every command has a [screen](Screens), so nobody has to type one. The commands are for the server console.

| Command | What it does | On the screen |
|---|---|---|
| `/sc-materials [--search]` | Lists the materials | **Search by name, symbol or id** and **Sort** |
| `/sc-material <id>` | Shows a material, its values and its items | Click its card |
| `/sc-material-set <id> <value> <number>` | Sets a value for this server | **Set for this server** |
| `/sc-material-reset <id> <value>` | Takes this server's value back | **Back to default** |
| `/sc-material-item <id> <form> <item>` | Chooses the item that machines make | **Item machines make** |
| `/sc-material-item-reset <id> <form>` | Takes that choice back | **Default** in the same list |
| `/sc-dose` | Shows your own radiation doses | **Radiation** |
| `/sc-dose-of <player>` | Shows the doses of a player who is online | **Player** |
| `/sc-dose-set <player> <kind> <amount>` | Sets a dose: `quick` in Gy or `slow` in mSv | **Set the quick dose**, **Set the slow dose** |
| `/sc-dose-clear <player>` | Takes both doses and the sickness away | **Clear both doses** |

An example: `/sc-material-set sciencecore:iron sciencecore:density 7.9`

## Permissions

| Permission | Who needs it | What it allows |
|---|---|---|
| `ofatech.sciencecore.admin` | Admins | Changing values and the items that machines make, seeing other players' radiation doses and changing doses, on the pages and by command |

Looking needs no permission. The server console may do everything.
