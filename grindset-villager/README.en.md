# Grindset Villager

[한국어](README.md) | English

Register villagers to trade in one place, put them to work and cut lag

**Minecraft:** 26.4 to 26.4.1, 26.1 to 26.3, 1.21.5 to 1.21.11, 1.21.2 to 1.21.4, 1.20.5 to 1.21.1, 1.20 to 1.20.4 (Fabric)<br>
**Environment:** Universal (needed on both the server and the client)

| Minecraft | Download |
|---|---|
| 26.4 to 26.4.1 | [grindset-villager-0.1.5.jar](fabric/26.4/grindset-villager-0.1.5.jar) |
| 26.1 to 26.3 | [grindset-villager-0.1.5+26.1-26.3.jar](fabric/26.1-26.3/grindset-villager-0.1.5+26.1-26.3.jar) |
| 1.21.5 to 1.21.11 | [grindset-villager-0.1.5+1.21.5-1.21.11.jar](fabric/1.21.5-1.21.11/grindset-villager-0.1.5+1.21.5-1.21.11.jar) |
| 1.21.2 to 1.21.4 | [grindset-villager-0.1.5+1.21.2-1.21.4.jar](fabric/1.21.2-1.21.4/grindset-villager-0.1.5+1.21.2-1.21.4.jar) |
| 1.20.5 to 1.21.1 | [grindset-villager-0.1.5+1.20.5-1.21.1.jar](fabric/1.20.5-1.21.1/grindset-villager-0.1.5+1.20.5-1.21.1.jar) |
| 1.20 to 1.20.4 | [grindset-villager-0.1.5+1.20-1.20.4.jar](fabric/1.20-1.20.4/grindset-villager-0.1.5+1.20-1.20.4.jar) |

Gives villagers a place and a job, and cuts needless behavior so the game runs lighter. Works on its own.

## Registering

1. Craft a **Registration Card** from 1 paper and 1 emerald. It never wears out.
2. Use the card on a registry or station to link it.
3. Use the card on a villager within 16 blocks to register it. Use it again to remove it.

## Villager registry

- Gathers up to 16 villagers of one profession on one trading screen. The cheapest villager trades first.
- Made from 2 job site blocks, 1 emerald block, 1 book and 3 planks. The job site block decides the profession.
- Registered villagers do not walk around, and restock as long as their job site is within 16 blocks. They do not breed or summon golems.

## Auto Trader

- Place it against a registry and choose a trade; it trades every 0.4 seconds. A registry takes up to 6.
- Hoppers bring ingredients and money and take the results. A redstone signal stops it.
- Made from 4 emerald blocks, 1 emerald, 2 hoppers and 1 chest.

## Stations

| Block | Villagers | What it does | Ingredients |
|---|---|---|---|
| Guard Post | 3 adults | Summons an iron golem on top of the block | 3 beds, 3 job site blocks, 1 boat, 1 chest, 1 emerald block |
| Granary | Up to 8 farmers | Collects what the farmers harvest. Each tends 15×15 blocks around a composter | 1 composter, 3 dirt, 1 chest, 1 water bucket, 1 emerald block |
| Family Home | 2 adults | Has babies when there is bread or vegetables and a free bed | 3 beds, 5 bread, 1 emerald block |
| Shelter | Up to 32 of any kind | Just lets them rest in place | 8 beds, 1 emerald |

## Works well with

- **[Currency Reform](../currency-reform/README.en.md):** trades use coins, and recipes take Gold Coins for emerald blocks and Silver Coins for emeralds. The emerald in the middle of the auto-trader stays an emerald. The game does not start with version 1.0.0 (released under the old name Coin & Village Trade).
- **[Thousand Dishes](../thousand-dishes/README.en.md):** adds a registry for cooks.
- **The six crop mods:** farmers harvest field crops, but not trees, mushrooms or water crops.

Removing the mod removes its blocks and cards from the world.

After moving a world from 1.21.11 or older to 26.1 or newer, register your villagers again. After moving one from 1.20.4 or older to 1.20.5 or newer, link your cards to a registry again too.

## Installation

You need:

- Minecraft Java Edition 26.4 to 26.4.1, 26.1 to 26.3, 1.21.5 to 1.21.11, 1.21.2 to 1.21.4, 1.20.5 to 1.21.1, 1.20 to 1.20.4. Each has its own file, so pick the one for your version
- Fabric Loader 0.20.1 or later
- [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version

Put the downloaded file in your `mods` folder. New to mods? Follow the [installation steps](../README.en.md#installation).

On a server, both the server and every player need it.

## License

This repository has no open source license. All rights to the code and original art are reserved.
