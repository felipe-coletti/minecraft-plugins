# fcEconomy

Player balances for [Paper](https://papermc.io) servers. Other plugins reach them through [Vault](https://github.com/MilkBowl/Vault), never through fcEconomy itself, so a server can swap it for another economy without touching the rest.

Built against the Paper API 1.21.11, with Java 21. It needs Vault and, for the placeholders, [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI).

```bash
cd fcEconomy
mvn verify
```

The plugin is written to `fcEconomy/target/`; it goes in the server's `plugins/` folder. Use one economy plugin per server.

The commands and their permissions are in [`plugin.yml`](src/main/resources/plugin.yml). The currency, the starting balance and every message are in [`config.yml`](src/main/resources/config.yml). `%fceconomy_balance%` gives the balance as a plain number and `%fceconomy_balance_formatted%` as players see it.

## Decisions

- **Paper, not Spigot:** Paper runs Bukkit and Spigot plugins, but not the other way around. fcEconomy uses Paper's own text API, so it doesn't run on plain Spigot.
- **Whole cents:** a balance is a whole number of cents, so sums never drift. Vault exchanges amounts as `double`, which can't tell neighboring cents apart past 70 trillion: that is the highest balance.
- **Written before confirmed:** every change goes to a SQLite file before anyone is told it worked. A payment changes both balances in one transaction. A crash of the server loses nothing; a power cut may lose the last changes, but never half of one.
- **Clear amounts only:** `/pay` refuses `1.000`, which is one in some countries and one thousand in others, instead of guessing.
- **Names come from who joined:** a player is found by the name of their last visit, without asking Mojang's servers. Who never joined can't be paid.
- **Nothing in the jar but the plugin:** the server provides everything it uses, SQLite included.

## Dependencies

`.mvn/checksums` holds the hash of everything Maven downloads and the build fails on a file that doesn't match. After changing a version, record the new hashes and review them:

```bash
mvn verify -Daether.artifactResolver.postProcessor.trustedChecksums.record=true
```

The tests run on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit), not on a real one.
