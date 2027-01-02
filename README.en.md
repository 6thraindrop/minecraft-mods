# Minecraft Mods Manual

[한국어](README.md) | English

The manual and downloads for 19 homemade Minecraft mods. All of them are for Fabric on Minecraft Java Edition. Each mod works on its own, and they work with each other when installed together.

**Contents**

1. [Choose your mods](#choose-your-mods)
2. [Installation](#installation)
3. [What the mods do together](#what-the-mods-do-together)
4. [Troubleshooting](#troubleshooting)
5. [Updating from old files](UPDATING.en.md)
6. [How to grow crops](shared/GROWING.en.md)
7. [Source code and building](#source-code-and-building)

## Choose your mods

Select a mod's name to open its manual, or its number to get the file.

Environment says where a mod must be installed for multiplayer. In single player, you only install mods on your own computer.

- **Universal:** the server and every player need it.
- **Client:** only the players who want it need it. The server does not.

### Farming and cooking

| Mod | What it does | Minecraft | Environment | Download |
|---|---|---|---|---|
| [Picky Climate](picky-climate/README.en.md) | Makes crops grow only in biomes with the right climate | 26.3 to 26.4.1<br>26.1 to 26.2<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.8](picky-climate/fabric/26.3-26.4/picky-climate-0.1.8.jar)<br>[for 26.1 to 26.2](picky-climate/fabric/26.1-26.2/picky-climate-0.1.8+26.1-26.2.jar)<br>[for 1.21.5 to 1.21.11](picky-climate/fabric/1.21.5-1.21.11/picky-climate-0.1.8+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](picky-climate/fabric/1.21.2-1.21.4/picky-climate-0.1.8+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](picky-climate/fabric/1.20.5-1.21.1/picky-climate-0.1.8+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](picky-climate/fabric/1.20-1.20.4/picky-climate-0.1.8+1.20-1.20.4.jar) |
| [Orchardist](orchardist/README.en.md) | 55 berries, fruit trees and nut trees | 26.3 to 26.4.1<br>26.1 to 26.2<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.8](orchardist/fabric/26.3-26.4/orchardist-0.1.8.jar)<br>[for 26.1 to 26.2](orchardist/fabric/26.1-26.2/orchardist-0.1.8+26.1-26.2.jar)<br>[for 1.21.5 to 1.21.11](orchardist/fabric/1.21.5-1.21.11/orchardist-0.1.8+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](orchardist/fabric/1.21.2-1.21.4/orchardist-0.1.8+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](orchardist/fabric/1.20.5-1.21.1/orchardist-0.1.8+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](orchardist/fabric/1.20-1.20.4/orchardist-0.1.8+1.20-1.20.4.jar) |
| [Garden Patch](garden-patch/README.en.md) | 49 leafy greens, roots, fruiting vegetables and wild greens | 26.3 to 26.4.1<br>26.1 to 26.2<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.8](garden-patch/fabric/26.3-26.4/garden-patch-0.1.8.jar)<br>[for 26.1 to 26.2](garden-patch/fabric/26.1-26.2/garden-patch-0.1.8+26.1-26.2.jar)<br>[for 1.21.5 to 1.21.11](garden-patch/fabric/1.21.5-1.21.11/garden-patch-0.1.8+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](garden-patch/fabric/1.21.2-1.21.4/garden-patch-0.1.8+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](garden-patch/fabric/1.20.5-1.21.1/garden-patch-0.1.8+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](garden-patch/fabric/1.20-1.20.4/garden-patch-0.1.8+1.20-1.20.4.jar) |
| [Gain Grains](gain-grains/README.en.md) | 11 grains, beans and sesame | 26.3 to 26.4.1<br>26.1 to 26.2<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.8](gain-grains/fabric/26.3-26.4/gain-grains-0.1.8.jar)<br>[for 26.1 to 26.2](gain-grains/fabric/26.1-26.2/gain-grains-0.1.8+26.1-26.2.jar)<br>[for 1.21.5 to 1.21.11](gain-grains/fabric/1.21.5-1.21.11/gain-grains-0.1.8+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](gain-grains/fabric/1.21.2-1.21.4/gain-grains-0.1.8+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](gain-grains/fabric/1.20.5-1.21.1/gain-grains-0.1.8+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](gain-grains/fabric/1.20-1.20.4/gain-grains-0.1.8+1.20-1.20.4.jar) |
| [Spice Route](spice-route/README.en.md) | 30 herbs, spices, tea and coffee | 26.3 to 26.4.1<br>26.1 to 26.2<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.8](spice-route/fabric/26.3-26.4/spice-route-0.1.8.jar)<br>[for 26.1 to 26.2](spice-route/fabric/26.1-26.2/spice-route-0.1.8+26.1-26.2.jar)<br>[for 1.21.5 to 1.21.11](spice-route/fabric/1.21.5-1.21.11/spice-route-0.1.8+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](spice-route/fabric/1.21.2-1.21.4/spice-route-0.1.8+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](spice-route/fabric/1.20.5-1.21.1/spice-route-0.1.8+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](spice-route/fabric/1.20-1.20.4/spice-route-0.1.8+1.20-1.20.4.jar) |
| [Fungi Folk](fungi-folk/README.en.md) | 11 mushrooms grown on logs and substrate | 26.3 to 26.4.1<br>26.1 to 26.2<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.8](fungi-folk/fabric/26.3-26.4/fungi-folk-0.1.8.jar)<br>[for 26.1 to 26.2](fungi-folk/fabric/26.1-26.2/fungi-folk-0.1.8+26.1-26.2.jar)<br>[for 1.21.5 to 1.21.11](fungi-folk/fabric/1.21.5-1.21.11/fungi-folk-0.1.8+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](fungi-folk/fabric/1.21.2-1.21.4/fungi-folk-0.1.8+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](fungi-folk/fabric/1.20.5-1.21.1/fungi-folk-0.1.8+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](fungi-folk/fabric/1.20-1.20.4/fungi-folk-0.1.8+1.20-1.20.4.jar) |
| [Cash Crops](cash-crops/README.en.md) | 8 crops for string, dye, sugar and oil | 26.3 to 26.4.1<br>26.1 to 26.2<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.8](cash-crops/fabric/26.3-26.4/cash-crops-0.1.8.jar)<br>[for 26.1 to 26.2](cash-crops/fabric/26.1-26.2/cash-crops-0.1.8+26.1-26.2.jar)<br>[for 1.21.5 to 1.21.11](cash-crops/fabric/1.21.5-1.21.11/cash-crops-0.1.8+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](cash-crops/fabric/1.21.2-1.21.4/cash-crops-0.1.8+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](cash-crops/fabric/1.20.5-1.21.1/cash-crops-0.1.8+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](cash-crops/fabric/1.20-1.20.4/cash-crops-0.1.8+1.20-1.20.4.jar) |
| [Farming Season](farming-season/README.en.md) | Four seasons, plus rainy and dry seasons in the tropics | 26.3 to 26.4.1<br>26.1 to 26.2<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.8](farming-season/fabric/26.3-26.4/farming-season-0.1.8.jar)<br>[for 26.1 to 26.2](farming-season/fabric/26.1-26.2/farming-season-0.1.8+26.1-26.2.jar)<br>[for 1.21.5 to 1.21.11](farming-season/fabric/1.21.5-1.21.11/farming-season-0.1.8+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](farming-season/fabric/1.21.2-1.21.4/farming-season-0.1.8+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](farming-season/fabric/1.20.5-1.21.1/farming-season-0.1.8+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](farming-season/fabric/1.20-1.20.4/farming-season-0.1.8+1.20-1.20.4.jar) |
| [Aquaworks](aquaworks/README.en.md) | Water farmland with pumps, pipes and sprinklers | 26.1 to 26.4.1<br>1.21.6 to 1.21.11<br>1.21.2 to 1.21.5<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.4](aquaworks/fabric/26.1-26.4/aquaworks-0.1.4.jar)<br>[for 1.21.6 to 1.21.11](aquaworks/fabric/1.21.6-1.21.11/aquaworks-0.1.4+1.21.6-1.21.11.jar)<br>[for 1.21.2 to 1.21.5](aquaworks/fabric/1.21.2-1.21.5/aquaworks-0.1.4+1.21.2-1.21.5.jar)<br>[for 1.20.5 to 1.21.1](aquaworks/fabric/1.20.5-1.21.1/aquaworks-0.1.4+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](aquaworks/fabric/1.20-1.20.4/aquaworks-0.1.4+1.20-1.20.4.jar) |
| [Tread Lightly](tread-lightly/README.en.md) | Farmland is no longer trampled | 26.1 to 26.4.1<br>1.21.11<br>1.20 to 1.21.10 | Universal | [0.1.0](tread-lightly/fabric/26.1-26.4/tread-lightly-0.1.0.jar)<br>[for 1.21.11](tread-lightly/fabric/1.21.11/tread-lightly-0.1.0+1.21.11.jar)<br>[for 1.20 to 1.21.10](tread-lightly/fabric/1.20-1.21.10/tread-lightly-0.1.0+1.20-1.21.10.jar) |
| [Thousand Dishes](thousand-dishes/README.en.md) | 1183 dishes from around the world, made with 10 kitchen tools | 26.4 to 26.4.1<br>26.3<br>26.1 to 26.2<br>1.21.6 to 1.21.11<br>1.21.2 to 1.21.5<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.6](thousand-dishes/fabric/26.4/thousand-dishes-0.1.6.jar)<br>[for 26.3](thousand-dishes/fabric/26.3/thousand-dishes-0.1.6+26.3.jar)<br>[for 26.1 to 26.2](thousand-dishes/fabric/26.1-26.2/thousand-dishes-0.1.6+26.1-26.2.jar)<br>[for 1.21.6 to 1.21.11](thousand-dishes/fabric/1.21.6-1.21.11/thousand-dishes-0.1.6+1.21.6-1.21.11.jar)<br>[for 1.21.2 to 1.21.5](thousand-dishes/fabric/1.21.2-1.21.5/thousand-dishes-0.1.6+1.21.2-1.21.5.jar)<br>[for 1.20.5 to 1.21.1](thousand-dishes/fabric/1.20.5-1.21.1/thousand-dishes-0.1.6+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](thousand-dishes/fabric/1.20-1.20.4/thousand-dishes-0.1.6+1.20-1.20.4.jar) |
| [Bountiful Seas](bountiful-seas/README.en.md) | 78 fish and seafood that depend on where you fish, plus 6 seaweeds | 26.4 to 26.4.1<br>26.3<br>26.1 to 26.2<br>1.21.6 to 1.21.11<br>1.21.2 to 1.21.5<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.4](bountiful-seas/fabric/26.4/bountiful-seas-0.1.4.jar)<br>[for 26.3](bountiful-seas/fabric/26.3/bountiful-seas-0.1.4+26.3.jar)<br>[for 26.1 to 26.2](bountiful-seas/fabric/26.1-26.2/bountiful-seas-0.1.4+26.1-26.2.jar)<br>[for 1.21.6 to 1.21.11](bountiful-seas/fabric/1.21.6-1.21.11/bountiful-seas-0.1.4+1.21.6-1.21.11.jar)<br>[for 1.21.2 to 1.21.5](bountiful-seas/fabric/1.21.2-1.21.5/bountiful-seas-0.1.4+1.21.2-1.21.5.jar)<br>[for 1.20.5 to 1.21.1](bountiful-seas/fabric/1.20.5-1.21.1/bountiful-seas-0.1.4+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](bountiful-seas/fabric/1.20-1.20.4/bountiful-seas-0.1.4+1.20-1.20.4.jar) |

### Villagers

| Mod | What it does | Minecraft | Environment | Download |
|---|---|---|---|---|
| [Currency Reform](currency-reform/README.en.md) | Trade with coins instead of emeralds, many trades at a click | 26.4 to 26.4.1<br>26.1 to 26.3<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.2.4](currency-reform/fabric/26.4/currency-reform-0.2.4.jar)<br>[for 26.1 to 26.3](currency-reform/fabric/26.1-26.3/currency-reform-0.2.4+26.1-26.3.jar)<br>[for 1.21.5 to 1.21.11](currency-reform/fabric/1.21.5-1.21.11/currency-reform-0.2.4+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](currency-reform/fabric/1.21.2-1.21.4/currency-reform-0.2.4+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](currency-reform/fabric/1.20.5-1.21.1/currency-reform-0.2.4+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](currency-reform/fabric/1.20-1.20.4/currency-reform-0.2.4+1.20-1.20.4.jar) |
| [Grindset Villager](grindset-villager/README.en.md) | Register villagers to trade in one place, put them to work and cut lag | 26.4 to 26.4.1<br>26.1 to 26.3<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.5](grindset-villager/fabric/26.4/grindset-villager-0.1.5.jar)<br>[for 26.1 to 26.3](grindset-villager/fabric/26.1-26.3/grindset-villager-0.1.5+26.1-26.3.jar)<br>[for 1.21.5 to 1.21.11](grindset-villager/fabric/1.21.5-1.21.11/grindset-villager-0.1.5+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](grindset-villager/fabric/1.21.2-1.21.4/grindset-villager-0.1.5+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](grindset-villager/fabric/1.20.5-1.21.1/grindset-villager-0.1.5+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](grindset-villager/fabric/1.20-1.20.4/grindset-villager-0.1.5+1.20-1.20.4.jar) |

### Building blocks

| Mod | What it does | Minecraft | Environment | Download |
|---|---|---|---|---|
| [Slabs!](slabs/README.en.md) | Slabs that sit in the middle or stand upright, and smaller minis for detail | 26.4 to 26.4.1 | Universal | [0.1.0](slabs/fabric/26.4/slabs-0.1.0.jar) |

### Redstone and utilities

| Mod | What it does | Minecraft | Environment | Download |
|---|---|---|---|---|
| [Patina Circuits](patina-circuits/README.en.md) | Copper wires for walls and ceilings, and one-block logic gates | 26.4 to 26.4.1 | Universal | [0.1.5](patina-circuits/fabric/26.4/patina-circuits-0.1.5.jar) |
| [Lightpath](lightpath/README.en.md) | Teleport between beacons from the beacon screen | 26.4 to 26.4.1<br>26.1 to 26.3<br>1.21.5 to 1.21.11<br>1.21.2 to 1.21.4<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.3](lightpath/fabric/26.4/lightpath-0.1.3.jar)<br>[for 26.1 to 26.3](lightpath/fabric/26.1-26.3/lightpath-0.1.3+26.1-26.3.jar)<br>[for 1.21.5 to 1.21.11](lightpath/fabric/1.21.5-1.21.11/lightpath-0.1.3+1.21.5-1.21.11.jar)<br>[for 1.21.2 to 1.21.4](lightpath/fabric/1.21.2-1.21.4/lightpath-0.1.3+1.21.2-1.21.4.jar)<br>[for 1.20.5 to 1.21.1](lightpath/fabric/1.20.5-1.21.1/lightpath-0.1.3+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](lightpath/fabric/1.20-1.20.4/lightpath-0.1.3+1.20-1.20.4.jar) |
| [Metabolism Boost](metabolism-boost/README.en.md) | More maximum health means a bigger appetite | 26.1 to 26.4.1<br>1.21.2 to 1.21.11<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Universal | [0.1.5](metabolism-boost/fabric/26.1-26.4/metabolism-boost-0.1.5.jar)<br>[for 1.21.2 to 1.21.11](metabolism-boost/fabric/1.21.2-1.21.11/metabolism-boost-0.1.5+1.21.2-1.21.11.jar)<br>[for 1.20.5 to 1.21.1](metabolism-boost/fabric/1.20.5-1.21.1/metabolism-boost-0.1.5+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](metabolism-boost/fabric/1.20-1.20.4/metabolism-boost-0.1.5+1.20-1.20.4.jar) |
| [Too Many Hearts](too-many-hearts/README.en.md) | Health and hunger as bars with numbers | 26.1 to 26.4.1<br>1.21.8 to 1.21.11<br>1.21.2 to 1.21.7<br>1.20.5 to 1.21.1<br>1.20 to 1.20.4 | Client | [0.1.2](too-many-hearts/fabric/26.1-26.4/too-many-hearts-0.1.2.jar)<br>[for 1.21.8 to 1.21.11](too-many-hearts/fabric/1.21.8-1.21.11/too-many-hearts-0.1.2+1.21.8-1.21.11.jar)<br>[for 1.21.2 to 1.21.7](too-many-hearts/fabric/1.21.2-1.21.7/too-many-hearts-0.1.2+1.21.2-1.21.7.jar)<br>[for 1.20.5 to 1.21.1](too-many-hearts/fabric/1.20.5-1.21.1/too-many-hearts-0.1.2+1.20.5-1.21.1.jar)<br>[for 1.20 to 1.20.4](too-many-hearts/fabric/1.20-1.20.4/too-many-hearts-0.1.2+1.20-1.20.4.jar) |

## Installation

1. In the tables above, pick mods that support your Minecraft version. To use all 19 together, you need 26.4 or 26.4.1. Without Patina Circuits and Slabs!, the other 17 work together on every version from 26.1 to 26.4.1.
2. Install [Fabric](https://fabricmc.net/use/installer/) for that version. Fabric Loader 0.20.1 or later is required.
3. Open your `mods` folder. Create it if it is not there.
   - Windows: `%APPDATA%\.minecraft\mods`
   - macOS: `~/Library/Application Support/minecraft/mods`
   - Linux: `~/.minecraft/mods`
4. Add [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version. Metabolism Boost alone does not need it.
5. Add the mod files you downloaded. Delete any older file of the same mod.
6. Choose the Fabric profile in the launcher and start the game.

For multiplayer, put Fabric API and the same universal mods in the server's `mods` folder too.

> Back up your world before adding mods to it. If you remove a mod, its blocks and items disappear.

## What the mods do together

No mod needs another one of these mods. The features below appear by themselves when you install both. The six crop mods are Orchardist, Garden Patch, Gain Grains, Spice Route, Fungi Folk and Cash Crops.

```mermaid
flowchart LR
  PC[Picky Climate] -.-> CROPS[Six crop mods]
  FS[Farming Season] -.-> CROPS
  AQ[Aquaworks] -.-> CROPS
  FS -.-> BS[Bountiful Seas]
  CROPS -.-> TD[Thousand Dishes]
  BS -.-> TD
  TD -.-> GV[Grindset Villager]
  CROPS -.-> GV
  CR[Currency Reform] -.-> CROPS
  CR -.-> BS
  CR -.-> TD
  CR -.-> GV
  MB[Metabolism Boost] -.-> TMH[Too Many Hearts]
```

| Install | And this mod | Changes like this |
|---|---|---|
| Picky Climate | Six crop mods | Crops grow only in biomes with the right climate |
| Farming Season | Six crop mods | Crops grow only in season |
| Farming Season | Bountiful Seas | Seaweed grows 1.5 times as fast in season and half as fast out of season |
| Aquaworks | Six crop mods | Sprinklers make crops grow faster, except trees and mushrooms |
| Six crop mods, Bountiful Seas | Thousand Dishes | The number of dishes you can make goes from 119 to 1183 |
| Six crop mods | Grindset Villager | Farmers at the Granary harvest field crops, but not trees, mushrooms or water crops |
| Thousand Dishes | Grindset Villager | Adds a registry for cooks |
| Currency Reform | Six crop mods, Bountiful Seas, Thousand Dishes, Grindset Villager | Villagers trade with coins instead of emeralds |
| Metabolism Boost | Too Many Hearts | The raised food maximum is shown as a number |

Patina Circuits, Lightpath, Tread Lightly and Slabs! have no features that depend on other mods.

## Troubleshooting

| Problem | What to do |
|---|---|
| The game stops with `Incompatible mods found!` | Check that the mods support your Minecraft version and that Fabric API is installed. The crop mods, Picky Climate and Farming Season cannot be mixed with [files that have the old numbers](UPDATING.en.md) |
| You added a new file, but the game still uses the old version | Delete the older file of that mod from your `mods` folder. Old numbers are higher, so the game picks the old file |
| Crops do not grow, or they wither | With Picky Climate, check the climate. With Farming Season, check the season. If they do not match, use a [greenhouse](shared/GROWING.en.md#greenhouse) |
| Mushrooms do not grow | Move them somewhere dark, with a light level of 12 or lower |
| Fruit trees bear no fruit | Only leaves with blossoms bear fruit. Trees grown before 0.1.5 have none, so plant a new sapling |
| You cannot craft Greenhouse Blocks | They can be crafted only with Picky Climate or Farming Season |
| Bread or cake cannot be made in a crafting table | With Thousand Dishes, you make them with [kitchen tools](thousand-dishes/README.en.md) |
| Villagers do not take emeralds | With Currency Reform, they trade with [coins](currency-reform/README.en.md) |

If that does not help, open an [issue](../../issues) with your Minecraft version, your list of mods and the `logs/latest.log` file.

## Source code and building

### Folders

Everything is sorted by `mod/mod loader/Minecraft version/files`. A version folder is named after the versions its file runs on: `26.1-26.4` means 26.1 to 26.4.1, `1.21.2-1.21.5` means 1.21.2 to 1.21.5, and `1.21.11` means only 1.21.11.

```
bountiful-seas/
  README.md                      Korean guide
  README.en.md                   English guide
  fabric/
    26.4/
      bountiful-seas-0.1.4.jar   the mod
      src/                       source code
```

The versions older than 26.1 of every mod except Aquaworks, Tread Lightly, Metabolism Boost and Too Many Hearts hold only code and data. So do the `26.1-26.2` and `26.3` folders of Picky Climate, the six crop mods, Farming Season and Thousand Dishes. Their textures and models come from the 26.x folder next to them when you build.

`shared` is not a mod. It holds lists, art tools and automated tests shared by the farming and cooking mods. [How to grow crops](shared/GROWING.en.md) is there too.

### Building

You need Java 25. On Windows use `gradlew.bat` instead of `./gradlew`.

- For Picky Climate, the six crop mods, Farming Season, Aquaworks, Tread Lightly and Thousand Dishes, run `./gradlew build` in the top folder.
- For Picky Climate, the six crop mods and Farming Season on 26.1 to 26.2 and older versions, run `./gradlew build` in `shared/fabric/<version>`. It builds all eight together.
- For everything else, run `./gradlew build` in `<mod>/fabric/<version>`.

## License

This repository has no open source license. All rights to the code and original art are reserved. Some textures come from other mods under the MIT License; credits and licenses are in each mod's `*-third-party-art.txt` and in the `third_party` folders.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
