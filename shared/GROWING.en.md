# How to grow crops

[한국어](GROWING.md) | English

These rules are the same in all six crop mods (Orchardist, Garden Patch, Gain Grains, Spice Route, Fungi Folk and Cash Crops). You can install just one of them.

## Getting started

1. Look for wild crops and trees, or break grass to get seeds.
2. Plant the seeds in farmland. Water crops, climbing crops and mushrooms go [somewhere else](#planting-and-harvesting).
3. Right-click a grown crop to harvest it.

## Where and when crops grow

| Installed | Where and when crops grow |
|---|---|
| Only crop mods | Anywhere, all year |
| With [Picky Climate](../picky-climate/README.en.md) | Only in biomes with the right climate |
| With [Farming Season](../farming-season/README.en.md) | Only in season |
| With both | Only when climate and season are both right |

## Planting and harvesting

- **Harvest:** Right-click a ripe crop. Some crops grow back, others are used up.
- **Water crops:** Rice, lotus root and others are planted on dirt or mud under water exactly 1 block deep.
- **Climbing crops:** Grapes, hops and others need a trellis. Put 4 sticks in the four corners of a crafting table to make 2. Stack a second trellis to let them grow all the way.
- **Mushrooms:** Plant them on logs or mushroom substrate and keep them in the dark. They grow twice as fast on substrate.
- **Water:** Flowing water washes crops away and drops them, as it does with vanilla crops. Water crops stay.

## Fruit trees

- Fruit hangs in the empty space right below leaves with blossoms and grows in stages: flower, unripe, ripe. About 1 in 3 leaves of a new tree has blossoms.
- Those leaves must be connected to a log of that tree within 5 blocks, counted along the leaves. They also bear fruit when you get them with shears and place them yourself.
- Right-click ripe fruit to pick it. It grows again in the same place.
- Fruit also falls when water flows into its space. Only ripe fruit drops anything.

## Farmers

Farmers harvest field crops and plant them again. They do not plant where the crop would soon wither because of climate or season.

- Crops that grow back and climbing crops are harvested without breaking them. Farmers do not plant empty trellises.
- They do not replant water crops, and they leave mushrooms and fruit trees alone.
- The harvest drops on the ground.

## Getting seeds and saplings

Every crop has a home climate. It is listed in the guide of each mod.

- Find wild crops and trees in biomes with that climate.
- Breaking grass has a 3% chance to drop a seed that suits the climate of the biome. Mushroom spawn and saplings do not drop from grass.
- Buy them from farmers and wandering traders. Farmers only trade crops from the climate of their home.

## Greenhouse

With Picky Climate or Farming Season you can craft a Greenhouse Block. Under a greenhouse roof, crops ignore climate and season.

- 1 magma cream, 1 packed ice and 1 glass make 2 Greenhouse Blocks.
- Glass blocks in the 9×9 area around it, up to 2 blocks higher or lower, become greenhouse roof. Glass panes do not count.
- The roof must be within 24 blocks above the crop. Walls are not needed.
- Blocks that cover their whole space, such as full blocks, slabs, stairs and farmland, must not be between the roof and the crop. Torches, lanterns, fences, pipes, carpets, leaves and logs are fine.

## Game rule

| Rule | Default | When on |
|---|---|---|
| `shared_soil:vanilla_crop_rules` | off | Vanilla crops such as wheat, carrots and potatoes are also harvested with a right-click. They follow climate with Picky Climate, and season with Farming Season |

`shared_soil` is the common code inside the crop mods, Picky Climate and Farming Season. You do not need to install it.
