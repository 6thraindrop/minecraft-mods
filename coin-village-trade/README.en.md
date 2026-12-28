# Coin & Village Trade

[한국어](README.md) | English

Trade with coins instead of emeralds, many trades at a click

**Environment:** Universal (needed on both the server and the client)<br>
**Download:** [coin-village-trade-2.0.0.jar](fabric/26.4.1/coin-village-trade-2.0.0.jar)

Villagers take and give coins instead of emeralds. Villager trades added by other mods are converted as well.

**Back up your world first.** Trades of existing villagers change too, and removing the mod removes all coins and wallets.

## Coins

| Coin | Value |
|---|---|
| Copper Coin | 1 |
| Silver Coin | 10 copper; stands for 1 emerald in vanilla prices |
| Gold Coin | 10 silver |

- Earn them by selling goods or exchanging emeralds. One emerald is worth 30 copper both ways.
- 2 copper ingots make 1 Copper Coin and 3 gold blocks make 1 Gold Coin. Structure chests sometimes hold coins.
- A **Wallet** (4 leather, 1 string) keeps coins in one slot and pays automatically when you trade.

## Bulk trading

| Input | What it does |
|---|---|
| Ctrl-click a trade | Trade once |
| Shift-click a trade | Trade until ingredients, stock or space run out |
| Space on the trading screen | Same as Shift-clicking the selected trade |

## Game rules

| Rule | Default | What it does |
|---|---|---|
| `coin_village_trade:balanced_trades` | on | Rebalanced prices; off means vanilla prices |
| `coin_village_trade:restocks_per_day` | 2 | Restocks per day, up to 20 |
| `coin_village_trade:demand_pricing` | on | Prices rise when you buy a lot |

## Setting values from other mods or data packs

Write them in `data/<namespace>/coin_village_trade/item_values/<name>.json`. Prices are in copper.

```json
{
	"values": {
		"mymod:tomato": {"sell": {"count": 12, "price": 5}, "buy": {"count": 6, "price": 10}}
	}
}
```

## Works well with

- **[Grindset Villager](../grindset-villager/README.en.md):** its registries and Auto Trader use coins. It does not start together with version 1.0.0 of this mod, so use 2.0.0 or later.
- When updating from 1.0.0 without adding Grindset Villager, registries, stations and auto traders disappear from the world.

## Installation

You need:

- Minecraft Java Edition 26.4.1
- Fabric Loader 0.20.1 or later
- [Fabric API](https://modrinth.com/mod/fabric-api)

Put the downloaded file in your `mods` folder.

On a server, both the server and every player need it.

## License

This repository has no open source license. All rights to the code and original art are reserved.
