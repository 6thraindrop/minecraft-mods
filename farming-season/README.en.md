# Farming Season

[한국어](README.md) | English

Four seasons, plus rainy and dry seasons in the tropics

**Minecraft:** 26.3 to 26.4.1, 26.1 to 26.2, 1.21.5 to 1.21.11, 1.21.2 to 1.21.4, 1.20.5 to 1.21.1, 1.20 to 1.20.4 (Fabric)<br>
**Environment:** Universal (needed on both the server and the client)

| Minecraft | Download |
|---|---|
| 26.3 to 26.4.1 | [farming-season-0.1.8.jar](fabric/26.3-26.4/farming-season-0.1.8.jar) |
| 26.1 to 26.2 | [farming-season-0.1.8+26.1-26.2.jar](fabric/26.1-26.2/farming-season-0.1.8+26.1-26.2.jar) |
| 1.21.5 to 1.21.11 | [farming-season-0.1.8+1.21.5-1.21.11.jar](fabric/1.21.5-1.21.11/farming-season-0.1.8+1.21.5-1.21.11.jar) |
| 1.21.2 to 1.21.4 | [farming-season-0.1.8+1.21.2-1.21.4.jar](fabric/1.21.2-1.21.4/farming-season-0.1.8+1.21.2-1.21.4.jar) |
| 1.20.5 to 1.21.1 | [farming-season-0.1.8+1.20.5-1.21.1.jar](fabric/1.20.5-1.21.1/farming-season-0.1.8+1.20.5-1.21.1.jar) |
| 1.20 to 1.20.4 | [farming-season-0.1.8+1.20-1.20.4.jar](fabric/1.20-1.20.4/farming-season-0.1.8+1.20-1.20.4.jar) |

Crops get growing seasons, and the land changes color and gets snow through the year.

## Seasons

- Spring, summer, autumn and winter follow each other, 10 days each. A new world starts on day 1 of spring.
- Jungles, savannas and mangrove swamps have a rainy and a dry season instead: rainy while it is summer and autumn elsewhere, dry during winter and spring.
- The Nether, the End and lush caves have no seasons.
- `/season` shows the season and day where you stand.

## Crops

- Crops grow only in season and stop out of season. With [Picky Climate](../picky-climate/README.en.md) they also need the right climate.
- Without Picky Climate, tropical crops planted where there are four seasons grow in summer and autumn instead of the rainy season, and in winter and spring instead of the dry season. Other crops planted in the tropics do the opposite.
- Crops that are not in season wither in winter, and in the tropical dry season. In dry biomes such as deserts they only stop in winter.
- Seeds, saplings and harvested crops show their season.
- Trees and mushrooms never wither. A tree's season is when it bears fruit.
- Under a [greenhouse](../shared/GROWING.en.md#greenhouse) roof the season does not matter.

## Landscape

- Grass and leaves change color.
- In winter, temperate and cold biomes and swamps get snow and ice. In spring only what winter brought melts away.
- If your world is on Minecraft 1.20.4 or older, move it to 1.20.5 or newer outside winter. Winter snow and ice from before the move do not melt in spring.

## Game rule

| Rule | Default | What it does |
|---|---|---|
| `farming_season:days_per_season` | 10 | Days in each season |

## Works well with

- **The six crop mods:** every crop has its own season.
- **Picky Climate:** crops grow only in biomes with the right climate.
- **Bountiful Seas:** seaweed grows faster in season, and its items show the season.

## Installation

You need:

- Minecraft Java Edition 26.3 to 26.4.1, 26.1 to 26.2, 1.21.5 to 1.21.11, 1.21.2 to 1.21.4, 1.20.5 to 1.21.1, 1.20 to 1.20.4. Each has its own file, so pick the one for your version
- Fabric Loader 0.20.1 or later
- [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version

Put the downloaded file in your `mods` folder. New to mods? Follow the [installation steps](../README.en.md#installation).

On a server, both the server and every player need it. When you use it with the crop mods or Picky Climate, all of them must be 0.1.3 or later.

## License

This repository has no open source license. All rights to the code and original art are reserved.
