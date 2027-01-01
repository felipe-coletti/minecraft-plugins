# fcSpawn

The spawn of a [Paper](https://papermc.io) server: where players arrive the first time, go back to with `/spawn` and come back to when they die.

Built against the Paper API 1.21.11, with Java 21.

```bash
mvn verify -pl fcSpawn
```

The command runs in the root of the repository and writes the plugin to `fcSpawn/target/`; it goes in the server's `plugins/` folder.

| Command | Does |
| ------- | ---- |
| `/spawn` | Takes the player to the spawn |
| `/setspawn` | Makes the spawn the place where the player is, looking where they look |

The permissions are in [`plugin.yml`](src/main/resources/plugin.yml). Whether everyone who joins arrives at the spawn, or only who joins for the first time, and every message are in [`config.yml`](src/main/resources/config.yml).

## Decisions

- **Nothing changes until it is set:** without `/setspawn`, players arrive where the game would put them.
- **Arrives directly:** who joins appears at the spawn, without seeing another place first.
- **A bed comes first:** who has a bed or a respawn anchor comes back to it when they die, as in the game.

## Not included

Protection of the place, which is for a protection plugin, and a wait before teleporting, for servers where players fight.

## Tests

The tests cover the file, the commands and where players arrive, on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit). It has no teleport as Paper does: check `/spawn` on a real server after changing it.
