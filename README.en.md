# Minecraft mods

[한국어](README.md) | English

A home for 17 Minecraft mods I made. All of them are for Minecraft Java Edition with Fabric. On 26.4 and 26.4.1 all of them can be installed together; the tables below show which mods also run on older versions.

## Mods

Click a mod for its guide. Environment says where to install a mod for multiplayer. For singleplayer, just install everything on your own computer.

- **Universal:** the server and every player need it.
- **Client:** only players who want it need it. The server can go without.

### Farming and cooking

| Mod | What it does | Minecraft | Environment | Download |
|---|---|---|---|---|
| [Picky Climate](picky-climate/README.en.md) | Makes crops grow only in biomes with the right climate | 26.3 to 26.4.1 | Universal | [1.3.0](picky-climate/fabric/26.3-26.4/picky-climate-1.3.0.jar) |
| [Orchardist](orchardist/README.en.md) | 55 berries, fruit trees and nut trees | 26.3 to 26.4.1 | Universal | [1.3.0](orchardist/fabric/26.3-26.4/orchardist-1.3.0.jar) |
| [Garden Patch](garden-patch/README.en.md) | 49 leafy greens, roots, fruiting vegetables and wild greens | 26.3 to 26.4.1 | Universal | [1.3.0](garden-patch/fabric/26.3-26.4/garden-patch-1.3.0.jar) |
| [Gain Grains](gain-grains/README.en.md) | 11 grains, beans and sesame | 26.3 to 26.4.1 | Universal | [1.3.0](gain-grains/fabric/26.3-26.4/gain-grains-1.3.0.jar) |
| [Spice Route](spice-route/README.en.md) | 30 herbs, spices, tea and coffee | 26.3 to 26.4.1 | Universal | [1.3.0](spice-route/fabric/26.3-26.4/spice-route-1.3.0.jar) |
| [Fungi Folk](fungi-folk/README.en.md) | 11 mushrooms grown on logs and substrate | 26.3 to 26.4.1 | Universal | [1.3.0](fungi-folk/fabric/26.3-26.4/fungi-folk-1.3.0.jar) |
| [Cash Crops](cash-crops/README.en.md) | 8 crops for string, dye, sugar and oil | 26.3 to 26.4.1 | Universal | [1.3.0](cash-crops/fabric/26.3-26.4/cash-crops-1.3.0.jar) |
| [Farming Season](farming-season/README.en.md) | Four seasons, plus rainy and dry seasons in the tropics | 26.3 to 26.4.1 | Universal | [1.3.0](farming-season/fabric/26.3-26.4/farming-season-1.3.0.jar) |
| [Aquaworks](aquaworks/README.en.md) | Water farmland with pumps, pipes and sprinklers | 26.1 to 26.4.1<br>1.21.11 | Universal | [1.3.0](aquaworks/fabric/26.1-26.4/aquaworks-1.3.0.jar)<br>[for 1.21.11](aquaworks/fabric/1.21.11/aquaworks-1.2.0+1.21.11.jar) |
| [Thousand Dishes](thousand-dishes/README.en.md) | 1183 dishes from around the world, made with 10 kitchen tools | 26.4 to 26.4.1 | Universal | [1.3.0](thousand-dishes/fabric/26.4/thousand-dishes-1.3.0.jar) |
| [Bountiful Seas](bountiful-seas/README.en.md) | 78 fish and seafood that depend on where you fish, plus 6 seaweeds | 26.4 to 26.4.1 | Universal | [1.2.0](bountiful-seas/fabric/26.4/bountiful-seas-1.2.0.jar) |

### Villagers

| Mod | What it does | Minecraft | Environment | Download |
|---|---|---|---|---|
| [Currency Reform](currency-reform/README.en.md) | Trade with coins instead of emeralds, many trades at a click | 26.4 to 26.4.1 | Universal | [2.2.0](currency-reform/fabric/26.4/currency-reform-2.2.0.jar) |
| [Grindset Villager](grindset-villager/README.en.md) | Register villagers to trade in one place, put them to work and cut lag | 26.4 to 26.4.1 | Universal | [1.2.0](grindset-villager/fabric/26.4/grindset-villager-1.2.0.jar) |

### Redstone and utilities

| Mod | What it does | Minecraft | Environment | Download |
|---|---|---|---|---|
| [Patina Circuits](patina-circuits/README.en.md) | Copper wires for walls and ceilings, and one-block logic gates | 26.4 to 26.4.1 | Universal | [1.2.0](patina-circuits/fabric/26.4/patina-circuits-1.2.0.jar) |
| [Lightpath](lightpath/README.en.md) | Teleport between beacons from the beacon screen | 26.4 to 26.4.1 | Universal | [1.2.0](lightpath/fabric/26.4/lightpath-1.2.0.jar) |
| [Metabolism Boost](metabolism-boost/README.en.md) | More maximum health means a bigger appetite | 26.1 to 26.4.1<br>1.21.11 | Universal | [1.2.0](metabolism-boost/fabric/26.1-26.4/metabolism-boost-1.2.0.jar)<br>[for 1.21.11](metabolism-boost/fabric/1.21.11/metabolism-boost-1.2.0+1.21.11.jar) |
| [Too Many Hearts](too-many-hearts/README.en.md) | Health and hunger as bars with numbers | 26.1 to 26.4.1<br>1.21.11 | Client | [1.2.0](too-many-hearts/fabric/26.1-26.4/too-many-hearts-1.2.0.jar)<br>[for 1.21.11](too-many-hearts/fabric/1.21.11/too-many-hearts-1.2.0+1.21.11.jar) |

## Installation

1. Install [Fabric](https://fabricmc.net/use/installer/). Fabric Loader 0.20.1 or later is required.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version in your `mods` folder.
3. Put the mods you want in your `mods` folder.

All 17 mods work on their own. Installed together, they work with each other. The crop mods are Orchardist, Garden Patch, Gain Grains, Spice Route, Fungi Folk and Cash Crops. See [How to grow crops](shared/GROWING.en.md).

### Updating from 1.2.0 to 1.3.0

- Update the six crop mods, Picky Climate and Farming Season to 1.3.0 together. The game does not start if you mix them with 1.2.0.
- The crop mods and Farming Season no longer need Picky Climate. Without it, crops grow anywhere.
- **Trellises, Greenhouse Blocks and withered crops placed in a 1.2.0 world disappear**, because their IDs changed. The ones you carry or store disappear too.
- If you turned on the vanilla crop rule, turn it on again as `shared_soil:vanilla_crop_rules`.

## New names

On 2026-12-28 every mod except Grindset Villager got a new name and ID. Remove the old files and add the new ones.

**Worlds made with the old names do not carry over.** Blocks and items from the old mods disappear, so start a new world.

| Old name | New name |
|---|---|
| Bountiful Core | Picky Climate |
| Bountiful Fruits | Orchardist |
| Bountiful Vegetables | Garden Patch |
| Bountiful Grains | Gain Grains |
| Bountiful Herbs | Spice Route |
| Bountiful Mushrooms | Fungi Folk |
| Bountiful Other Crops | Cash Crops |
| Bountiful Seasons | Farming Season |
| Bountiful Irrigation | Aquaworks |
| Bountiful Cooking | Thousand Dishes |
| Bountiful Fishing | Bountiful Seas |
| Coin & Village Trade | Currency Reform |
| Useful Copper & Easy Redstone | Patina Circuits |
| Beacon Teleport | Lightpath |
| Hearty Appetite | Metabolism Boost |
| Number Status Bars | Too Many Hearts |

## Folders

Everything is sorted by `mod/mod loader/Minecraft version/files`. A version folder is named after the versions its file runs on: `26.1-26.4` means 26.1 to 26.4.1, and `1.21.11` means only 1.21.11.

```
bountiful-seas/
  README.md          Korean guide
  README.en.md       English guide
  fabric/
    26.4/
      bountiful-seas-1.2.0.jar   the mod
      src/                          source code
```

`shared` is not a mod. It holds lists, art tools and automated tests shared by the farming and cooking mods. [How to grow crops](shared/GROWING.en.md) is there too.

## Building

You need Java 25. On Windows use `gradlew.bat` instead of `./gradlew`.

- For Picky Climate, the six crop mods, Farming Season, Aquaworks and Thousand Dishes, run `./gradlew build` in the top folder.
- For the others and the 1.21.11 versions, run `./gradlew build` in `<mod>/fabric/<version>`.

## License

This repository has no open source license. All rights to the code and original art are reserved. Some textures come from other mods under the MIT License; credits and licenses are in each mod's `*-third-party-art.txt` and in the `third_party` folders.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
