# fcSkyBlock

An island in the sky for each player and those they invite, for [Paper](https://papermc.io) servers. It does only the island: shops and missions are for other plugins.

Built against the Paper API 1.21.11, with Java 21. For the placeholders, it needs [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI). To sell chunks, it needs [Vault](https://github.com/MilkBowl/Vault) and an economy, such as [fcEconomy](../fcEconomy).

```bash
mvn verify -pl fcSkyBlock
```

The command runs in the root of the repository and writes the plugin to `fcSkyBlock/target/`; it goes in the server's `plugins/` folder. On the first start it creates an empty world for the islands.

| Command | Does |
| ------- | ---- |
| `/island` | Takes the player to their island |
| `/island create` | Creates an island |
| `/island invite <player>` | Invites a player to share it, for 5 minutes |
| `/island accept <player>` | Accepts the invitation of a player |
| `/island kick <player>` | Removes a player from it |
| `/island buy` | Shows the chunk ahead of the player and what it costs. `/island buy confirm` adds it to the island |
| `/island leave` | Leaves it. An owner who is alone abandons it, after confirming |

The permissions are in [`plugin.yml`](src/main/resources/plugin.yml). The size of the islands, what chunks cost, how many players share one, what the chest has and every message are in [`config.yml`](src/main/resources/config.yml). `%fcskyblock_owner%` gives the owner of the player's island and `%fcskyblock_members%` how many share it.

## Decisions

- **A world of its own:** the plugin creates the world and refuses one that already exists, so it never builds over something else. After a `/reload` the world is already there: restart the server instead.
- **Islands never move:** each one gets a number that decides its place, 512 blocks from the next. The number is never used again, so a new island is never built on an abandoned one.
- **Measured in chunks:** a player starts with a single chunk, in the middle of the place reserved for them, and buys one at a time, always next to what they already have. A bought chunk comes empty: it gives room to build, not ground. Players see where each one ends with F3 and G.
- **Room to grow:** even the largest island is over 100 blocks from the next, so growing never moves anyone.
- **Whoever shares it can buy:** the chunk is of the island, not of who paid. It stays when they leave and is lost when the island is abandoned.
- **Only who shares it changes it:** blocks, chests, animals and items on the ground are closed to everyone else. Monsters can always be fought. Players hurting each other is left to the server.
- **Nothing gets out:** water, lava, pistons and explosions stop at the border of the island they come from. What is outside every island can't be changed.
- **A place to come back to:** the middle of the island stands on bedrock, so `/island` always finds ground.
- **A wait between islands:** without it, a player could create one after another only for the chest.

## Not included

Portals follow the server's own rules: one lit on an island leads to the server's Nether, which this plugin doesn't protect.

## Tests

The tests cover the rules of the islands and the database. The simulated server they use, [MockBukkit](https://github.com/MockBukkit/MockBukkit), has no world generation or teleport: check the protection and the world on a real server after changing them.
