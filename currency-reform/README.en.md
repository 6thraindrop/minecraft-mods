# Currency Reform

[한국어](README.md) | English

Trade with coins instead of emeralds, many trades at a click

**Minecraft:** 26.4 to 26.4.1, 26.1 to 26.3, 1.21.5 to 1.21.11, 1.21.2 to 1.21.4, 1.20.5 to 1.21.1, 1.20 to 1.20.4 (Fabric)<br>
**Environment:** Universal (needed on both the server and the client)

| Minecraft | Download |
|---|---|
| 26.4 to 26.4.1 | [currency-reform-0.2.4.jar](fabric/26.4/currency-reform-0.2.4.jar) |
| 26.1 to 26.3 | [currency-reform-0.2.4+26.1-26.3.jar](fabric/26.1-26.3/currency-reform-0.2.4+26.1-26.3.jar) |
| 1.21.5 to 1.21.11 | [currency-reform-0.2.4+1.21.5-1.21.11.jar](fabric/1.21.5-1.21.11/currency-reform-0.2.4+1.21.5-1.21.11.jar) |
| 1.21.2 to 1.21.4 | [currency-reform-0.2.4+1.21.2-1.21.4.jar](fabric/1.21.2-1.21.4/currency-reform-0.2.4+1.21.2-1.21.4.jar) |
| 1.20.5 to 1.21.1 | [currency-reform-0.2.4+1.20.5-1.21.1.jar](fabric/1.20.5-1.21.1/currency-reform-0.2.4+1.20.5-1.21.1.jar) |
| 1.20 to 1.20.4 | [currency-reform-0.2.4+1.20-1.20.4.jar](fabric/1.20-1.20.4/currency-reform-0.2.4+1.20-1.20.4.jar) |

Villagers take and give coins instead of emeralds. Villager trades added by other mods are converted as well.

**Back up your world first.** Trades of existing villagers change too, and removing the mod removes all coins and wallets. Before moving a world from 1.20.4 or older to 1.20.5 or newer, take your money out of your wallets. The balance does not carry over, but coins do.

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
| `currency_reform:balanced_trades` | on | Rebalanced prices; off means vanilla prices |
| `currency_reform:restocks_per_day` | 2 | Restocks per day, up to 20 |
| `currency_reform:demand_pricing` | on | Prices rise when you buy a lot |

## Setting values from other mods or data packs

Write them in `data/<namespace>/currency_reform/item_values/<name>.json`. Prices are in copper.

```json
{
	"values": {
		"mymod:tomato": {"sell": {"count": 12, "price": 5}, "buy": {"count": 6, "price": 10}}
	}
}
```

## Works well with

- **[Grindset Villager](../grindset-villager/README.en.md):** its registries and Auto Trader use coins. It does not start together with version 1.0.0 (released under the old name Coin & Village Trade).

## Installation

You need:

- Minecraft Java Edition 26.4 to 26.4.1, 26.1 to 26.3, 1.21.5 to 1.21.11, 1.21.2 to 1.21.4, 1.20.5 to 1.21.1, 1.20 to 1.20.4. Each has its own file, so pick the one for your version
- Fabric Loader 0.20.1 or later
- [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version

Put the downloaded file in your `mods` folder. New to mods? Follow the [installation steps](../README.en.md#installation).

On a server, both the server and every player need it.

## License

This repository has no open source license. All rights to the code and original art are reserved.
