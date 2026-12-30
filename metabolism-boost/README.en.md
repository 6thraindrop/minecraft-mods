# Metabolism Boost

[한국어](README.md) | English

More maximum health means a bigger appetite

**Minecraft:** 26.1 to 26.4.1, 1.21.2 to 1.21.11, 1.20.5 to 1.21.1, 1.20 to 1.20.4 (Fabric)<br>
**Environment:** Universal (needed on both the server and the client)

| Minecraft | Download |
|---|---|
| 26.1 to 26.4.1 | [metabolism-boost-0.1.3.jar](fabric/26.1-26.4/metabolism-boost-0.1.3.jar) |
| 1.21.2 to 1.21.11 | [metabolism-boost-0.1.3+1.21.2-1.21.11.jar](fabric/1.21.2-1.21.11/metabolism-boost-0.1.3+1.21.2-1.21.11.jar) |
| 1.20.5 to 1.21.1 | [metabolism-boost-0.1.3+1.20.5-1.21.1.jar](fabric/1.20.5-1.21.1/metabolism-boost-0.1.3+1.20.5-1.21.1.jar) |
| 1.20 to 1.20.4 | [metabolism-boost-0.1.3+1.20-1.20.4.jar](fabric/1.20-1.20.4/metabolism-boost-0.1.3+1.20-1.20.4.jar) |

The more maximum health you have, the more food you can hold and the faster you get hungry. This mod does not raise your health; it matches hunger to health raised by other mods or commands.

| Maximum health | Maximum food | Hunger speed | Most health per heal |
|---|---|---|---|
| 20 or less | 20 | 1× | 1 |
| 40 | 40 | 2× | 2 |
| 60 | 60 | 3× | 3 |
| 100 | 100 | 5× | 5 |

- You regenerate health at 20 food or more, whatever your maximum. Vanilla starts at 18, so this is slightly harder.
- Each point of health costs 1.5 food to heal, as in vanilla. A small wound costs only the food for the health you get back.
- You respawn with 20 food.
- Sprinting needs the same amount of food as in vanilla.
- On 1.20 to 1.20.6, the game resets your base maximum health to 20 when you respawn or return from the End. Your maximum food drops with it until a mod or command raises your health again.

## Works well with

- **[Too Many Hearts](../too-many-hearts/README.en.md):** shows food as numbers such as `28/40`. Without it, the 10 vanilla icons show how full you are.

## Installation

You need:

- Minecraft Java Edition 26.1 to 26.4.1, 1.21.2 to 1.21.11, 1.20.5 to 1.21.1, 1.20 to 1.20.4. Each has its own file, so pick the one for your version
- Fabric Loader 0.20.1 or later

Put the downloaded file in your `mods` folder. New to mods? Follow the [installation steps](../README.en.md#installation).

On a server, both the server and every player need it.

## License

This repository has no open source license. All rights to the code and original art are reserved.
