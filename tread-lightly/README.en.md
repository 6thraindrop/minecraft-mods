# Tread Lightly

[한국어](README.md) | English

Farmland is no longer trampled

**Minecraft:** 26.1 to 26.4.1, 1.21 to 1.21.1, 1.20 to 1.20.1 (Fabric)<br>
**Environment:** Universal (needed on both the server and the client)

| Minecraft | Download |
|---|---|
| 26.1 to 26.4.1 | [tread-lightly-0.1.0.jar](fabric/26.1-26.4/tread-lightly-0.1.0.jar) |
| 1.21 to 1.21.1 | [tread-lightly-0.1.0+1.21.1.jar](fabric/1.21-1.21.1/tread-lightly-0.1.0+1.21.1.jar) |
| 1.20 to 1.20.1 | [tread-lightly-0.1.0+1.20.1.jar](fabric/1.20-1.20.1/tread-lightly-0.1.0+1.20.1.jar) |

Farmland does not turn into dirt when players or animals jump or fall on it. Fields with crops from other mods are protected too.

Empty farmland still dries out and turns back into dirt, as in vanilla.

## Game rule

| Rule | Default | What it does |
|---|---|---|
| `tread_lightly:protect_farmland` | on | When off, farmland is trampled as in vanilla |

To turn it off, enter `/gamerule tread_lightly:protect_farmland false`.

## Installation

You need:

- Minecraft Java Edition 26.1 to 26.4.1, 1.21 to 1.21.1, 1.20 to 1.20.1. Each has its own file, so pick the one for your version
- Fabric Loader 0.20.1 or later
- [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version

Put the downloaded file in your `mods` folder. New to mods? Follow the [installation steps](../README.en.md#installation).

On a server, both the server and every player need it.

## License

This repository has no open source license. All rights to the code are reserved.
