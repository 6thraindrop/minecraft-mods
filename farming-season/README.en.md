# Farming Season

[한국어](README.md) | English

Four seasons, plus rainy and dry seasons in the tropics

**Minecraft:** 26.3 to 26.4.1 (Fabric)<br>
**Environment:** Universal (needed on both the server and the client)<br>
**Download:** [farming-season-1.2.0.jar](fabric/26.3-26.4/farming-season-1.2.0.jar)

Crops get growing seasons, and the land changes color and gets snow through the year.

## Seasons

- Spring, summer, autumn and winter follow each other, 10 days each. A new world starts on day 1 of spring.
- Jungles, savannas and mangrove swamps have a rainy and a dry season instead: rainy while it is summer and autumn elsewhere, dry during winter and spring.
- The Nether, the End and lush caves have no seasons.
- `/season` shows the season and day where you stand.

## Crops

- A crop needs both the right climate and the right season. Out of season it stops growing.
- Crops that are not in season wither in winter, and in the tropical dry season. In dry biomes such as deserts they only stop in winter.
- Trees and mushrooms never wither. A tree's season is when it bears fruit.
- Under a greenhouse roof the season does not matter.

## Landscape

- Grass and leaves change color.
- In winter, temperate and cold biomes and swamps get snow and ice. In spring only what winter brought melts away.

## Game rule

| Rule | Default | What it does |
|---|---|---|
| `farming_season:days_per_season` | 10 | Days in each season |

## Works well with

- **The six crop mods:** every crop has its own season.
- **Bountiful Seas:** seaweed grows faster in season.

## Installation

You need:

- Minecraft Java Edition 26.3 to 26.4.1
- Fabric Loader 0.20.1 or later
- [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version
- [Picky Climate](../picky-climate/README.en.md)

Put the downloaded file in your `mods` folder.

On a server, both the server and every player need it.

## License

This repository has no open source license. All rights to the code and original art are reserved.
