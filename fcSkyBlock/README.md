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
| `/island visit <player>` | Visits the island that a player has or shares, even if they are not online |
| `/island close` | Closes the island to visits and sends away who is visiting. `/island open` opens it again |
| `/island leave` | Leaves it. An owner who is alone abandons it, after confirming |

The permissions are in [`plugin.yml`](src/main/resources/plugin.yml). The size of the islands, what chunks cost, how many players share one, what the chest has and every message are in [`config.yml`](src/main/resources/config.yml). `%fcskyblock_owner%` gives the owner of the player's island and `%fcskyblock_members%` how many share it.

## Changing the island

New islands are copies of `plugins/fcSkyBlock/island.nbt`, in the format of the structure blocks of the game. To use one of your own:

1. Build it in any world, with one block of bedrock, under where players arrive, and one chest. It can have up to 8 blocks to the west and north of the bedrock and 7 to the east and south, so that it fits in the first chunk.
2. Save it with a structure block, from `/give @s structure_block`.
3. Copy the file that the game writes, in `generated/minecraft/structures/` of the folder of the world, to `plugins/fcSkyBlock/island.nbt` and restart the server.

The islands that already exist stay as they are. What goes in the chest is in `config.yml`, whatever it had when the map was saved.

## Decisions

- **A world of its own:** the plugin creates the world and refuses one that already exists, so it never builds over something else. After a `/reload` the world is already there: restart the server instead.
- **Islands never move:** each one gets a number that decides its place, 512 blocks from the next. The number is never used again, so a new island is never built on an abandoned one.
- **Nobody waits for a new island:** its place is loaded in the background and only then is it built, so many players can create theirs at once without freezing the server.
- **Measured in chunks:** a player starts with a single chunk, in the middle of the place reserved for them, and buys one at a time, always next to what they already have. A bought chunk comes empty: it gives room to build, not ground. Players see where each one ends with F3 and G.
- **Room to grow:** even the largest island is over 100 blocks from the next, so growing never moves anyone.
- **Whoever shares it can buy:** the chunk is of the island, not of who paid. It stays when they leave and is lost when the island is abandoned.
- **Only who shares it changes it:** blocks, chests, animals and items on the ground are closed to everyone else. Monsters can always be fought. Players hurting each other is left to the server.
- **Open to visits:** seeing what others built is part of the game and visitors can't change anything, so an island is open until its owner closes it.
- **A visit costs nothing:** a visitor who dies keeps everything. Otherwise, lava where they arrive would give their things to the owner.
- **Sent to the spawn of the main world:** it is where visitors go when an island closes. Set it with the game's `/setworldspawn`.
- **Nothing gets out:** water, lava, pistons and explosions stop at the border of the island they come from. What is outside every island can't be changed.
- **A place to come back to:** the map has one block of bedrock, which goes in the middle of the chunk, so `/island` always finds ground.
- **A wait between islands:** without it, a player could create one after another only for the chest.

## Not included

Portals follow the server's own rules: one lit on an island leads to the server's Nether, which this plugin doesn't protect.

## Tests

The tests cover the rules of the islands, the map and the database. The simulated server they use, [MockBukkit](https://github.com/MockBukkit/MockBukkit), has no world generation, structures or teleport: check the protection, a new island and the world on a real server after changing them.
