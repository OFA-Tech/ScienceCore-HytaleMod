# Radiation

> Not yet tested in game. No item, block or container gives a dose yet. Until then a dose comes only from an admin or
> from another mod.

A player has two doses. One is never turned into the other. Both are on the [screen](Screens).

## The quick dose

It comes from strong sources and is counted in gray (Gy). The body doses below are real ones from the Centers for Disease
Control and Prevention (CDC). What happens then is made for the game.

| Quick dose from | What happens |
|---|---|
| 0.3 Gy | The first sickness, then recovery |
| 0.7 Gy | All stages, with the illness at the end |
| 2.5 Gy | The illness also takes health, down to a tenth |
| 10 Gy | The illness kills, unless a medicine helps or the server has switched that off |

| Stage | How long | What it does |
|---|---|---|
| No symptoms yet | 30 seconds | Nothing |
| First sickness | 2 minutes | Walking is slow |
| False recovery | 10 minutes | Nothing, but the illness still comes from 0.7 Gy |
| Illness | 10 minutes | Food and potions heal nothing |

Nobody recovers while more quick dose comes in, nor in the minute after. Eating does not save from a deadly dose. There is
no medicine yet: it comes with another mod, TechnicalCore.

The sickness waits while a player cannot be hurt, for example in creative mode, and goes on afterwards. After a death both
doses are gone, and for a minute no new dose comes in.

The screen names what adds dose, but not where it is. For server owners, the first dose from a source that the player does
not carry or own is written to the server log with the place, and with the owner if the source's mod names one. Each source
is written once for as long as the player stays, and at most one line a minute for each player.

## The slow dose

It comes from places, such as other planets, and is counted in millisievert (mSv). Another mod has to know how strong the
radiation of a place is. If none does, the screen says "unknown".

It fills a bar of 100 mSv. A full bar halves what food and potions heal, until it is below half again. It never kills.
Real radiation is slow, so the bar fills faster than in reality. On Mars, with 0.67 mSv per day (NASA/JPL-Caltech), it is
full after about 20 hours of play without a suit.

## Settings

Admins find them in ControlCore's settings.

| Setting | Normally | What it does |
|---|---|---|
| Radiation | on | Off: doses wait and do nothing |
| Radiation can kill | on | Off: the illness stops at a tenth of the health |
| Pace of slow radiation | 290 | How many real hours one hour played counts as |
| Fall of the radiation bar | 3 | mSv the bar loses per hour played |
| Speed of quick radiation | 1 | 2 is twice as fast |
| Length of the radiation sickness | 1 | 2 is twice as long |
| Radiation from items and blocks | on | Off: no item or block gives a dose, also none of another mod. Has no effect yet |
| Thorium gear gives off radiation | off | On: whoever wears thorium armor will get sick. Has no effect yet |
| Radiation from containers | on | Off: items in chests give no dose. Has no effect yet |
| Sources hurt | Everyone | Who gets a dose from items and blocks, see below. Has no effect yet |

**Sources hurt** has three choices. What players carry always counts for them, also if somebody else gave it to them.

| Choice | Who gets a dose |
|---|---|
| Everyone | Everybody near a source. Claims, groups and PvP change nothing |
| Where PvP is on | Others only if the world has PvP on, the claim they stand in does not protect them, and no other mod does. A claim protects from sources of players who may not build there. If the owner is not known, as on the ground and in containers, it protects those who may build there |
| Only their owner | Only who carries or placed the source. What lies on the ground or in containers gives no dose |

A dose that another mod gives in a player's name, such as a spell, follows the same choice.

Admins can also see and change doses, see [Commands and permissions](Commands-and-Permissions).
