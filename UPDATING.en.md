# Updating from old files

[한국어](UPDATING.md) | English | [Back to start](README.en.md)

Skip this page if you are installing the mods for the first time.

## Steps

1. Back up your world.
2. Delete the old files from your `mods` folder.
3. Add the new files. Update the six crop mods, Picky Climate and Farming Season together.

## Crop mods, Picky Climate and Farming Season 0.1.8, Bountiful Seas 0.1.4

- With Farming Season, harvested crops that have separate seeds, tree fruit and seaweed now show their season too.
- The names of game rules are now translated on 1.20 to 1.21.10 (0.1.7).

## Fixes released since 2026-12-30

- **Metabolism Boost 0.1.5:** Healing costs food only for the health that comes back. Losing a lot of maximum health no longer empties the hunger bar, and changing armor no longer takes exhaustion away.
- **Currency Reform 0.2.4:** In Creative mode, money taken out of a wallet no longer disappears when your inventory is full.
- **Grindset Villager 0.1.5:** Registries, the auto-trader, the guard post, the granary and the family home have new crafting layouts. The ingredients are the same. Farmers pick up everything they harvest with a right-click, and an auto-trader's money no longer disappears when a Creative player's inventory is full.
- **Patina Circuits 0.1.5:** The circuit meter also reports devices in unloaded chunks.
- **Aquaworks 0.1.4:** Blocks cleared when a paddy floods no longer risk losing the data stored in them.

## Crop mods, Picky Climate and Farming Season 0.1.6

- Farmer villagers no longer break ripe water crops such as rice and wasabi. They now leave water crops alone.

## Patina Circuits 0.1.4

- Circuits placed rotated or mirrored with a structure block now keep the color, oxidation and links of their wires. Circuits you already placed that way with an older file are not repaired, so place them again.
- Corrected the messages shown by the circuit meter and when linking wires.

## Grindset Villager 0.1.4

- Unregistering a villager from a block far away no longer shows the wrong limit. A Granary with a newly registered farmer no longer says that the composter is missing.

## Crop mods, Picky Climate and Farming Season 0.1.5

- **Fruit trees you planted before no longer bear fruit.** Fruit now grows only below leaves with blossoms, and old trees have none. Plant new saplings.
- Fruit hangs below the leaves as its own block. It falls when water flows into it.
- Flowing water washes crops away, as it does with vanilla crops. If you used crops to hold back water, it will flow through. Water crops stay.
- Farmers harvest field crops and plant them again. They do not break crops that grow back or climbing crops.
- A shovel digs mushroom substrate faster.

## Thousand Dishes 0.1.6

- Salt Pans also work outside ocean and beach biomes, up to 16 blocks away.

## Fixes released on 2026-12-29

These files only fix problems. The rules are the same and your worlds carry over.

- **Currency Reform 0.2.3:** Selling emeralds with no room for the coins no longer deletes the emeralds in your off hand. Tidying coins with no room no longer drops them on the ground.
- **Grindset Villager 0.1.3:** Spectators can no longer choose a trade in the auto-trader or unregister villagers. The auto-trader screen now shows the new price when a game rule changes it.
- **Patina Circuits 0.1.3:** A wire you picked far away no longer makes the game pause. Wires at the edge of the loaded area now turn off when they should.
- **Bountiful Seas 0.1.3:** You can no longer throw another casting net right away after the first one wears out.
- **Thousand Dishes 0.1.5:** The sprout pot and radish sprouts now appear in the creative inventory when Garden Patch is the only crop mod.

## Crop mods, Picky Climate and Farming Season 0.1.4

- 1 magma cream, 1 packed ice and 1 glass now make 2 Greenhouse Blocks. 4 sticks make 2 trellises.
- A Greenhouse Block now reaches 2 blocks up and down instead of 1. Blocks that do not cover their whole space, such as torches and lanterns, are fine inside a greenhouse.
- Mushrooms grow twice as fast on substrate.
- Trellises can only be crafted with Orchardist or Spice Route, because Greenhouse Blocks no longer need them.
- Greenhouse Blocks and trellises you already placed stay as they are.

## Thousand Dishes 0.1.4

- Prepared ingredients you cannot make with your installed mods no longer appear, and neither do the dishes that need them. Cooks do not sell those ingredients either. Nothing changes if you have all six crop mods and Bountiful Seas.
- 18 ingredients, such as ketchup, oyster sauce and gochujang, can be made from something else when the mod for the usual ingredients is missing.
- Dishes and ingredients you already have stay as they are.

## The new 0.x.y numbers

On 2026-12-29 the version numbers moved to the `0.x.y` form. 1.3.0 became 0.1.3, 1.2.0 became 0.1.2, and Currency Reform 2.2.0 became 0.2.2. Only the numbers changed; the mods work the same. 1.0.0 is kept for the official release.

- **Remove the old files from your `mods` folder.** If both are there, the game picks the old file because its number is higher.
- Update the six crop mods, Picky Climate and Farming Season to the new numbers together. The game does not start if you mix them with files that have the old numbers.

## Updating from the old 1.2.0

- The crop mods and Farming Season no longer need Picky Climate. Without it, crops grow anywhere.
- **Trellises, Greenhouse Blocks and withered crops placed in an old 1.2.0 world disappear**, because their IDs changed. The ones you carry or store disappear too.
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
