# Aquaworks

[한국어](README.md) | English

Water farmland with pumps, pipes and sprinklers

**Minecraft:** 26.1 to 26.4.1, 1.21.6 to 1.21.11, 1.21.2 to 1.21.5, 1.20.5 to 1.21.1, 1.20 to 1.20.4 (Fabric)<br>
**Environment:** Universal (needed on both the server and the client)

| Minecraft | Download |
|---|---|
| 26.1 to 26.4.1 | [aquaworks-0.1.4.jar](fabric/26.1-26.4/aquaworks-0.1.4.jar) |
| 1.21.6 to 1.21.11 | [aquaworks-0.1.4+1.21.6-1.21.11.jar](fabric/1.21.6-1.21.11/aquaworks-0.1.4+1.21.6-1.21.11.jar) |
| 1.21.2 to 1.21.5 | [aquaworks-0.1.4+1.21.2-1.21.5.jar](fabric/1.21.2-1.21.5/aquaworks-0.1.4+1.21.2-1.21.5.jar) |
| 1.20.5 to 1.21.1 | [aquaworks-0.1.4+1.20.5-1.21.1.jar](fabric/1.20.5-1.21.1/aquaworks-0.1.4+1.20.5-1.21.1.jar) |
| 1.20 to 1.20.4 | [aquaworks-0.1.4+1.20-1.20.4.jar](fabric/1.20-1.20.4/aquaworks-0.1.4+1.20-1.20.4.jar) |

Keep farmland wet without digging channels, and grow crops a little faster. Vanilla crops benefit too.

## Getting started

1. Place a **Pump** touching still water. Next to a 2×2 pool, a river or the sea the water refills and the pump never stops.
2. Lead **Water Pipes** to the field. One pump reaches 32 pipes. Another pump along the way starts a new 32.
3. Attach **Sprinklers** to the pipes.

## Sprinklers

| Material | Area | Faster growth |
|---|---|---|
| Copper | 3×3 | 10% |
| Iron | 5×5 | 20% |
| Gold | 7×7 | 30% |
| Diamond | 9×9 | 40% |
| Netherite | 15×15 | 50% |

- On the floor they water all around, on a ceiling up to 8 blocks down, on a wall only to the front.
- Where areas overlap, only the fastest sprinkler counts.
- Trees and mushrooms do not grow faster.

## Other devices

- **Valve:** use it or send a redstone signal to stop or start the water.
- **Water Tank:** holds 120 blocks of water from rain, pumps or buckets and never freezes. A pump next to it uses the stored water.
- **Paddy Inlet:** floods and drains a closed paddy of up to 256 blocks, for water crops such as rice.

On 1.21.1 and older, the light of a running pump does not glow in the dark. The texture still changes.

## Recipes

| Result | Ingredients |
|---|---|
| 6 Water Pipes | 6 copper ingots |
| Pump | 7 copper ingots, 1 piston, 1 bucket |
| Valve | 2 pipes, 1 iron ingot, 1 lever |
| Water Tank | 7 copper ingots, 1 glass, 1 pipe |
| Paddy Inlet | 3 copper ingots, 1 valve, 1 pipe |
| Copper Sprinkler | 3 copper ingots, 1 pipe |
| Iron, Golden, Diamond Sprinkler | 3 of the material, 1 sprinkler of the tier below |
| Netherite Sprinkler | 1 netherite ingot, 1 Diamond Sprinkler |

## Installation

You need:

- Minecraft Java Edition 26.1 to 26.4.1, 1.21.6 to 1.21.11, 1.21.2 to 1.21.5, 1.20.5 to 1.21.1, 1.20 to 1.20.4. Each has its own file, so pick the one for your version
- Fabric Loader 0.20.1 or later
- [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version

Put the downloaded file in your `mods` folder. New to mods? Follow the [installation steps](../README.en.md#installation).

On a server, both the server and every player need it.

## License

This repository has no open source license. All rights to the code and original art are reserved.
