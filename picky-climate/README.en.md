# Picky Climate

[한국어](README.md) | English

Growing rules shared by the six crop mods and Farming Season

**Minecraft:** 26.3 to 26.4.1 (Fabric)<br>
**Environment:** Universal (needed on both the server and the client)<br>
**Download:** [picky-climate-1.2.0.jar](fabric/26.3-26.4/picky-climate-1.2.0.jar)

This mod adds no crops on its own. It is required by Orchardist, Garden Patch, Gain Grains, Spice Route, Fungi Folk, Cash Crops and Farming Season.

## Growing rules

- **Climate:** Crops grow only in biomes that match their climate and wither elsewhere. Mushrooms and trees never wither; they just stop. The tooltip of each seed and sapling shows its climate.
- **Harvest:** Right-click a ripe crop. Some crops grow back, others are used up.
- **Water crops:** Rice, lotus root and others are planted on dirt or mud under water exactly 1 block deep.
- **Climbing crops:** Grapes, hops and others need a trellis made of sticks. Stack a second trellis to let them grow all the way.

## Greenhouse

Under a greenhouse roof, crops ignore climate and season.

- Craft a Greenhouse Block from 4 planks, 4 glass and 1 trellis.
- Glass blocks in the 9×9 area around it, up to 1 block higher or lower, become greenhouse roof. Glass panes do not count.
- The roof must be within 24 blocks above the crop. Walls are not needed.

## Getting seeds and saplings

- Find wild crops and trees in biomes with the right climate.
- Breaking grass has a 3% chance to drop a seed that suits the biome.
- Buy them from farmers and wandering traders. Farmers only trade crops from the climate of their home.

## Game rule

| Rule | Default | When on |
|---|---|---|
| `picky_climate:vanilla_crop_rules` | off | Vanilla crops such as wheat, carrots and potatoes also follow climate and season, and are harvested with a right-click |

## Installation

You need:

- Minecraft Java Edition 26.3 to 26.4.1
- Fabric Loader 0.20.1 or later
- [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version

Put the downloaded file in your `mods` folder.

On a server, both the server and every player need it. Update it together with the crop mods and Farming Season.

## License

This repository has no open source license. All rights to the code and original art are reserved.
