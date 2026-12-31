# fcShop

A shop that buys and sells items on [Paper](https://papermc.io) servers. The money is that of any economy that speaks [Vault](https://github.com/MilkBowl/Vault), such as [fcEconomy](../fcEconomy).

Built against the Paper API 1.21.11, with Java 21. It needs Vault and an economy.

```bash
mvn verify -pl fcShop
```

The command runs in the root of the repository and writes the plugin to `fcShop/target/`; it goes in the server's `plugins/` folder.

| Command | Does |
| ------- | ---- |
| `/shop` | Opens the shop: left click buys, right click sells and with Shift it is a whole stack |
| `/sell hand` | Sells what is in the player's hand |
| `/sell all` | Sells everything in the inventory that the shop buys |
| `/shop reload` | Reads `prices.yml` again |

The permissions are in [`plugin.yml`](src/main/resources/plugin.yml), the prices in [`prices.yml`](src/main/resources/prices.yml) and every message in [`config.yml`](src/main/resources/config.yml).

## Selling for more

`multipliers`, in `prices.yml`, makes some players receive more. With `miner: 1.1`, whoever has the permission `fcshop.multiplier.miner` receives 10% more. The highest that a player has counts. Operators don't have them unless given.

## Decisions

- **Only plain items are sold:** one with a name, an enchantment, damage or something inside is worth more than its price, so it always stays with the player.
- **Both or nothing:** when the economy refuses a payment, the items come back. Nobody is charged without space for what they buy.
- **No money without end:** a file with an item that sells for more than it costs, counting the highest multiplier, is refused. The server's log also warns of items that can be made from cheaper ones the shop sells, by crafting, cooking or stonecutting. It doesn't know the trades of villagers nor what other plugins sell.
- **Rounded against the player:** a sale rounds down and a purchase rounds up, so splitting a trade never pays more.
- **Nothing from creative mode:** a player in it can buy but not sell.

After a crash of the server, the inventory of a player may be older than their balance, because the server only saves it now and then.

## Tests

The tests run on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit), with a simulated economy. It has none of the game's recipes: after changing how they are read, check the warning on a real server.
