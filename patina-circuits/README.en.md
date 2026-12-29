# Patina Circuits

[한국어](README.md) | English

Copper wires for walls and ceilings, and one-block logic gates

**Minecraft:** 26.4 to 26.4.1 (Fabric)<br>
**Environment:** Universal (needed on both the server and the client)<br>
**Download:** [patina-circuits-0.1.2.jar](fabric/26.4/patina-circuits-0.1.2.jar)

Uses copper to make redstone circuits smaller and simpler.

## Copper wire

- 3 copper ingots in a row make 12. Wires stick to floors, walls and ceilings.
- A new wire carries a signal 60 blocks. As it rusts this drops to 45, 30 and 15.
- 8 wires and 1 carpet make 8 **insulated wires**. They never rust, and different colors do not mix.
- Waxing with honeycomb also stops rust. Scrape rust off with an axe.
- Levers, buttons, lamps and pistons connect directly. Redstone dust connects through a **Terminal**.
- A **Copper Repeater** brings the strength back to 15.

## Gates

AND, OR, NOT, XOR, latch, timer and counter. Each comes as a flat plate and as a block that do the same thing.

1. Place the gate. The arrow shows the output side.
2. **Right-click a touching wire with an empty hand, then right-click the gate** to link them. Wires that merely touch are ignored. Do it again to unlink.
3. Sneak and right-click to open the settings.

| Plate | Top row |
|---|---|
| NOT | 1 redstone torch |
| Latch | 2 redstone torches |
| AND | 3 redstone torches |
| OR | 2 repeaters |
| XOR | 2 comparators |
| Timer | 1 clock |
| Counter | 2 copper bulbs |

The bottom row is always redstone dust, copper ingot, redstone dust. 8 plates make 1 block.

## Wireless signals

- A **transmitter** and **receiver** on the same channel (0–255) work up to 32 blocks apart.
- Stack up to 4 **antennas** on the transmitter to reach 160 blocks. Antennas rust too, which shortens the range.

## Circuit meter

Right-click a wire or device to list everything connected within 8 blocks and its signal strength. Click an entry to make it glow through walls for 10 seconds.

## Installation

You need:

- Minecraft Java Edition 26.4 to 26.4.1
- Fabric Loader 0.20.1 or later
- [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version

Put the downloaded file in your `mods` folder. New to mods? Follow the [installation steps](../README.en.md#installation).

On a server, both the server and every player need it.

## License

This repository has no open source license. All rights to the code and original art are reserved.
