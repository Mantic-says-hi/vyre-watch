# Vyre Watch
<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/icon.png" align="right" width="64" alt="">

A RuneLite plugin for farming blood shards from Vyrewatch Sentinels in Darkmeyer.

## Side panel
<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/session.png" width="242" alt="Session card">

**Session.** Kills, kills per hour, dry streak, GP, lifetime shards.

<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/drops.png" width="242" alt="Drop picker">

**Drops.** Pick which drops show on the ground.

<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/alerts.png" width="242" alt="Alert rows">

**Alerts.** Sound, flash and popup per alert.

The Ground Items plugin keeps its labels on drops you hide.

## One panel
![The panel](https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/panel.png)

| | Shows | Lights up when |
|---|---|---|
| Weapon | Kills per hour | |
| Blood shard | Kills since your last shard | |
| Ring | Efaritay's aid charges | it is low, off or needs a Check |
| Boosts | Hits until your next sip | it is time to sip |
| Regen | Time until all regen sips are done | it is time to sip |
| Inventory | Free slots | it is time to bank |
| Coins | GP picked up | |

Warnings for auto retaliate off, vyre noble clothing on and no garlic cocktail. Strip, column or RuneLite
infoboxes.

## What to click

<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/sip.png" width="204" alt="Highlighted potions">

**Sip.** Potions highlight when needed. Click on 0 to get the most out of a boosting potion.

<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/ring.png" width="204" alt="Highlighted spare ring">

**New ring.** Highlights when the worn one crumbles, or warns on low charges so you can break one early.

<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/altar.png" width="165" alt="Prayer timer on the altar">

**Pray.** Prayer time left, on the altar.

<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/melee.png" width="204" alt="Protect from Melee highlighted">

**Protect from Melee.** While it is off.

<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/bank.png" width="179" alt="Outlined bank booths">

**Bank.**

<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/spec.png" width="108" alt="Lit special attack orb">

**Spec.** Glowing animation for Sun spear or Dragon battleaxe.

## Blood shards and loot
![A blood shard on the ground](https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/shard.gif)

A shard's tile is outlined and the panel pulses until you pick it up. Valuable drops get their own outline,
and the drops on the ground are listed beside the panel.

## Standing spots
![The standing spots](https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/spots.gif)

The two tiles to fight from, green when you are on one, with arrows on the ground when you are far away.

## Alerts
Each has its own sound and colour. You can use your own `.wav` files.

| Alert | When |
|---|---|
| Your blood shard | a shard drops from your kill |
| Someone else's shard | another player's shard is on the ground |
| Yoinked a shard | you pick up someone else's |
| Valuable drop | a drop worth 30K or more |
| Put on a new ring | your ring crumbles, or you have a spare and wear none |
| Sip | your next dose is due |
| Pray | your prayer is running low |
| Melee prayer off | Protect from Melee is off |
| Low hitpoints | 34 HP or less |
| AFK idle | no hits either way for 8 seconds |
| Time to bank | you are nearly out of free slots |

<img src="https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/edges.png" width="520" alt="Edge flashes stacking">

Alerts set to 'Edges' flash in at once stack at the edges, each in its associated colour.

## A clean screen
Only the sentinels you can fight, the bank, the altar and the drops you picked are left. Other players
become outlines. Sentinel sounds can be muted.

**Without**

![Darkmeyer as normal](https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/before.png)

**With Vyre Watch**

![Darkmeyer with Vyre Watch](https://raw.githubusercontent.com/Mantic-says-hi/vyre-watch/master/readme/after.png)


Hiding the ground and buildings needs the **GPU** plugin or **117 HD**.

## Contact
- Submit an issue on this GitHub project
- Message Discord user: mantic.
