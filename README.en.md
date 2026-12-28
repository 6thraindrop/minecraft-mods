# Minecraft mods

[한국어](README.md) | English

A home for 17 Minecraft mods I made. All of them are for Minecraft Java Edition 26.4.1 with Fabric and can be installed together.

## Mods

Click a mod for its guide. Environment says where to install a mod for multiplayer. For singleplayer, just install everything on your own computer.

- **Universal:** the server and every player need it.
- **Client:** only players who want it need it. The server can go without.

### Farming and cooking

| Mod | What it does | Environment | Download |
|---|---|---|---|
| [Bountiful Core](bountiful-core/README.en.md) | Shared growing rules for the six Bountiful crop mods and Bountiful Seasons | Universal | [1.0.0](bountiful-core/fabric/26.4.1/bountiful-core-1.0.0.jar) |
| [Bountiful Fruits](bountiful-fruits/README.en.md) | 55 berries, fruit trees and nut trees<br>Needs Bountiful Core | Universal | [1.0.0](bountiful-fruits/fabric/26.4.1/bountiful-fruits-1.0.0.jar) |
| [Bountiful Vegetables](bountiful-vegetables/README.en.md) | 49 leafy greens, roots, fruiting vegetables and wild greens<br>Needs Bountiful Core | Universal | [1.0.0](bountiful-vegetables/fabric/26.4.1/bountiful-vegetables-1.0.0.jar) |
| [Bountiful Grains](bountiful-grains/README.en.md) | 11 grains, beans and sesame<br>Needs Bountiful Core | Universal | [1.0.0](bountiful-grains/fabric/26.4.1/bountiful-grains-1.0.0.jar) |
| [Bountiful Herbs](bountiful-herbs/README.en.md) | 30 herbs, spices, tea and coffee<br>Needs Bountiful Core | Universal | [1.0.0](bountiful-herbs/fabric/26.4.1/bountiful-herbs-1.0.0.jar) |
| [Bountiful Mushrooms](bountiful-mushrooms/README.en.md) | 11 mushrooms grown on logs and substrate<br>Needs Bountiful Core | Universal | [1.0.0](bountiful-mushrooms/fabric/26.4.1/bountiful-mushrooms-1.0.0.jar) |
| [Bountiful Other Crops](bountiful-others/README.en.md) | 8 crops for string, dye, sugar and oil<br>Needs Bountiful Core | Universal | [1.0.0](bountiful-others/fabric/26.4.1/bountiful-others-1.0.0.jar) |
| [Bountiful Seasons](bountiful-seasons/README.en.md) | Four seasons, plus rainy and dry seasons in the tropics<br>Needs Bountiful Core | Universal | [1.0.0](bountiful-seasons/fabric/26.4.1/bountiful-seasons-1.0.0.jar) |
| [Bountiful Irrigation](bountiful-irrigation/README.en.md) | Water farmland with pumps, pipes and sprinklers | Universal | [1.0.0](bountiful-irrigation/fabric/26.4.1/bountiful-irrigation-1.0.0.jar) |
| [Bountiful Cooking](bountiful-cooking/README.en.md) | 1142 dishes from around the world, made with 10 kitchen tools | Universal | [1.0.0](bountiful-cooking/fabric/26.4.1/bountiful-cooking-1.0.0.jar) |
| [Bountiful Fishing](bountiful-fishing/README.en.md) | 78 fish and seafood that depend on where you fish, plus 6 seaweeds | Universal | [1.0.0](bountiful-fishing/fabric/26.4.1/bountiful-fishing-1.0.0.jar) |

### Villagers

| Mod | What it does | Environment | Download |
|---|---|---|---|
| [Coin & Village Trade](coin-village-trade/README.en.md) | Trade with coins instead of emeralds, many trades at a click | Universal | [2.0.0](coin-village-trade/fabric/26.4.1/coin-village-trade-2.0.0.jar) |
| [Grindset Villager](grindset-villager/README.en.md) | Register villagers to trade in one place, put them to work and cut lag | Universal | [1.0.0](grindset-villager/fabric/26.4.1/grindset-villager-1.0.0.jar) |

### Redstone and utilities

| Mod | What it does | Environment | Download |
|---|---|---|---|
| [Useful Copper & Easy Redstone](useful-copper-easy-redstone/README.en.md) | Copper wires for walls and ceilings, and one-block logic gates | Universal | [1.0.0](useful-copper-easy-redstone/fabric/26.4.1/useful-copper-easy-redstone-1.0.0.jar) |
| [Beacon Teleport](beacon-teleport/README.en.md) | Teleport between beacons from the beacon screen | Universal | [1.0.0](beacon-teleport/fabric/26.4.1/beaconteleport-1.0.0.jar) |
| [Hearty Appetite](hearty-appetite/README.en.md) | More maximum health means a bigger appetite | Universal | [1.0.0](hearty-appetite/fabric/26.4.1/hearty-appetite-1.0.0.jar) |
| [Number Status Bars](number-status-bars/README.en.md) | Health and hunger as bars with numbers | Client | [1.0.0](number-status-bars/fabric/26.4.1/number-status-bars-1.0.0.jar) |

## Installation

1. Install [Fabric](https://fabricmc.net/use/installer/). Fabric Loader 0.20.1 or later is required.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder.
3. Put the mods you want in your `mods` folder.

The six crop mods and Seasons need Bountiful Core. All others work on their own.

```mermaid
flowchart LR
  crops["Six crop mods"] --> core["Bountiful Core"]
  seasons["Bountiful Seasons"] --> core
```

Grindset Villager does not start together with Coin & Village Trade 1.0.0. Use 2.0.0 or later.

## Folders

Everything is sorted by `mod/mod loader/Minecraft version/files`.

```
bountiful-fishing/
  README.md          Korean guide
  README.en.md       English guide
  fabric/
    26.4.1/
      bountiful-fishing-1.0.0.jar   the mod
      src/                          source code
```

`bountiful-shared` is not a mod. It holds lists, art tools and automated tests shared by the Bountiful mods.

## Building

You need Java 25. On Windows use `gradlew.bat` instead of `./gradlew`.

- For Core, the crop mods, Seasons, Irrigation and Cooking, run `./gradlew build` in the top folder.
- For the others, run `./gradlew build` in `<mod>/fabric/26.4.1`.

## License

This repository has no open source license. All rights to the code and original art are reserved. Some textures come from other mods under the MIT License; credits and licenses are in each mod's `*-third-party-art.txt` and in the `third_party` folders.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
