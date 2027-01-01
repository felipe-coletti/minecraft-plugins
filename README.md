# Minecraft Plugins

Plugins for Minecraft: Java Edition servers, in Java, one folder each. Each one works on its own.

| Plugin | Does |
| ------ | ---- |
| [fcArena](fcArena) | The only places where players can hurt each other: arenas open to all and arenas by invitation, for two. |
| [fcChat](fcChat) | Messages in the chat with the rank of who writes, or whatever else any plugin gives to PlaceholderAPI. |
| [fcEconomy](fcEconomy) | Player balances, payments and a ranking, for any plugin that speaks Vault. |
| [fcFly](fcFly) | `/fly` turns flight on and off for the player who runs it, in any game mode. |
| [fcMines](fcMines) | Mines that the staff builds, where each ore comes back by itself, each for who has its permission. |
| [fcMinesClassic](fcMinesClassic) | Mines that are a box of blocks, filled again all at once, each for who has its permission. |
| [fcPermissions](fcPermissions) | Groups and permissions, for any plugin. |
| [fcRankUp](fcRankUp) | `/rankup` buys the next rank, with any economy and permission plugin that speaks Vault. |
| [fcScoreBoard](fcScoreBoard) | A sidebar with what any plugin gives to PlaceholderAPI. |
| [fcShop](fcShop) | A shop that buys and sells items, with any economy that speaks Vault. |
| [fcSkyBlock](fcSkyBlock) | An island in the sky for each player and those they invite, protected from everyone else. |
| [fcSpawn](fcSpawn) | Where players arrive, go back to with `/spawn` and come back to when they die. |
| [fcWarp](fcWarp) | Places with a name that players go to with `/warp`, each open to all or only to some. |

## Installing

Download the `.jar` of each plugin you want from the [releases](https://github.com/felipe-coletti/minecraft-plugins/releases), put it in the server's `plugins/` folder and restart the server. The README of each plugin says what else it needs.

They need [Paper](https://papermc.io) 1.21.11 or newer and don't work on Spigot, except fcFly, made for both from 1.18.2 on.

| Paper | Checked |
| ----- | ------- |
| 1.21.11 | Every plugin, with simulated players |
| 26.1.2 | Every plugin, with simulated players |
| 26.4.1, a beta | Every plugin starts and its commands work from the console |

## Building

It needs Java 21 and Maven.

```bash
mvn verify
```

It builds and tests every plugin and writes each to the `target/` of its folder. To build a single one, `mvn verify -pl fcRankUp`.

The versions of the dependencies and of what builds the plugins are in [`pom.xml`](pom.xml), once for all of them. `.mvn/checksums` holds the hash of everything Maven downloads and the build fails on a file that doesn't match. After changing a version, record the new hashes and review them:

```bash
mvn clean verify -Daether.artifactResolver.postProcessor.trustedChecksums.record=true
```

## Releasing

1. Raise the version in the `pom.xml` of each plugin that changed.
2. Create a tag that starts with `v` and push it. GitHub builds and tests everything and drafts a release with every plugin.
3. Read the draft and publish it.

The same code always gives the same `.jar` with the same version of Java, so anyone can check a published one.

## Shared code

What more than one plugin does the same way is in [`libraries`](libraries), one folder for each purpose: [`messages`](libraries/messages) sends the messages of a configuration, [`mines`](libraries/mines) has what every mine needs, such as its command and who may use it, [`money`](libraries/money) charges and pays players with the economy of the server, [`places`](libraries/places) keeps where players arrive and areas of the world, [`storage`](libraries/storage) keeps data in a SQLite file, [`templates`](libraries/templates) fills texts with the placeholders of other plugins and [`yaml`](libraries/yaml) reads files where a mistake must not pass unnoticed. Each plugin that uses them carries its own copy inside its jar, so a server needs nothing else installed and two plugins never have to agree on a version.

## License

MIT. See [LICENSE](LICENSE).

The repository and the plugins hold only their own code. The server and the plugins they work with, such as Paper and PlaceholderAPI, are not included and have licenses of their own.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
