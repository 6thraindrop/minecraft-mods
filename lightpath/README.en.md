# Lightpath

[한국어](README.md) | English

Teleport between beacons from the beacon screen

**Minecraft:** 26.4 to 26.4.1, 26.1 to 26.3, 1.21.5 to 1.21.11, 1.21.2 to 1.21.4, 1.20.5 to 1.21.1, 1.20 to 1.20.4 (Fabric)<br>
**Environment:** Universal (needed on both the server and the client)

| Minecraft | Download |
|---|---|
| 26.4 to 26.4.1 | [lightpath-0.1.3.jar](fabric/26.4/lightpath-0.1.3.jar) |
| 26.1 to 26.3 | [lightpath-0.1.3+26.1-26.3.jar](fabric/26.1-26.3/lightpath-0.1.3+26.1-26.3.jar) |
| 1.21.5 to 1.21.11 | [lightpath-0.1.3+1.21.5-1.21.11.jar](fabric/1.21.5-1.21.11/lightpath-0.1.3+1.21.5-1.21.11.jar) |
| 1.21.2 to 1.21.4 | [lightpath-0.1.3+1.21.2-1.21.4.jar](fabric/1.21.2-1.21.4/lightpath-0.1.3+1.21.2-1.21.4.jar) |
| 1.20.5 to 1.21.1 | [lightpath-0.1.3+1.20.5-1.21.1.jar](fabric/1.20.5-1.21.1/lightpath-0.1.3+1.20.5-1.21.1.jar) |
| 1.20 to 1.20.4 | [lightpath-0.1.3+1.20-1.20.4.jar](fabric/1.20-1.20.4/lightpath-0.1.3+1.20-1.20.4.jar) |

Adds a Teleport tab to the beacon screen.

## How to use

1. Build two or more active beacons.
2. Open each of them once. By default only beacons you have opened are listed.
3. Click a destination on the Teleport tab.

- You can name a beacon on the Teleport tab. Only the player who placed it and operators can.
- After a teleport you wait 10 seconds. Taking damage also starts the 10 seconds. There is no wait in Creative mode.

## Settings

The owner of a singleplayer world or a server operator changes them on the Teleport Settings tab. Each world keeps its own.

| Setting | Default | Choices |
|---|---|---|
| Destinations | Opened by you | Opened by you, all on the server, placed by you |
| Cost | Free | Free, XP levels, 1 beacon item |
| Base price | 1 level | 0–100 levels, only when the cost is XP |
| Distance | +1 level per 1000 blocks | Only when the cost is XP |
| Other dimensions | off | Also lists beacons in the Nether and the End |

Defaults for new worlds are in `config/lightpath.json`.

Moving a world from 1.21.11 or older to 26.1 or newer empties the beacon list. Open a beacon to list it again, but its name and who placed it are lost. The settings above are kept.

## Installation

You need:

- Minecraft Java Edition 26.4 to 26.4.1, 26.1 to 26.3, 1.21.5 to 1.21.11, 1.21.2 to 1.21.4, 1.20.5 to 1.21.1, 1.20 to 1.20.4. Each has its own file, so pick the one for your version
- Fabric Loader 0.20.1 or later
- [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version

Put the downloaded file in your `mods` folder. New to mods? Follow the [installation steps](../README.en.md#installation).

On a server, both the server and every player need it.

## License

This repository has no open source license. All rights to the code and original art are reserved.
