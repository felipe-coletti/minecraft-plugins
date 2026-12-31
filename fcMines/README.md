# fcMines

Mines whose blocks come back, for [Paper](https://papermc.io) servers. Each one is only for who has its permission, so a rank can open the next.

There are two modes, and each mine has its own:

- **Natural:** the staff builds a place, such as a cave, and says which blocks are its ores. Only they can be broken and each one comes back by itself, where it was. Until then, another block is in its place.
- **Classic:** a box full of blocks, mixed at random, which is filled again all at once.

Built against the Paper API 1.21.11, with Java 21. For the placeholders, it needs [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI).

```bash
mvn verify -pl fcMines
```

The command runs in the root of the repository and writes the plugin to `fcMines/target/`; it goes in the server's `plugins/` folder.

| Command | Does |
| ------- | ---- |
| `/mine` | Shows the mines and when their blocks come back |
| `/mine <mine>` | Takes the player to a mine |
| `/mine refill <mine>` | Fills a classic mine or brings back the ores of a natural one now |
| `/mine reload` | Reads `mines.yml` again and fills every classic mine |

The permissions are in [`plugin.yml`](src/main/resources/plugin.yml) and every message in [`config.yml`](src/main/resources/config.yml). `%fcmines_time_<mine>%` gives how long until a classic mine is full again and `%fcmines_left_<mine>%` how much is left of it, from 0 to 100.

## Making a mine

1. Write it in `mines.yml`, as the [examples there](src/main/resources/mines.yml) show.
2. Run `/mine reload`.
3. For a classic one, run `/mine refill <mine>`, check the corners that it shows and confirm.
4. Give the permission `fcmines.mine.<mine>` to a group. With [fcPermissions](../fcPermissions), groups inherit from the ones before, so each rank keeps the mines it already had.

To change a natural mine, the staff uses creative mode: what they break there doesn't come back. In survival mode they mine like everyone.

## Decisions

- **Nothing erased without asking:** filling a classic mine replaces whatever is in its area. A new or moved one waits for the staff to confirm, so a wrong coordinate doesn't destroy a building. A natural one never touches anything but its ores.
- **Ores are never lost:** each one to bring back is written down before it breaks, so it comes back even if the server crashes or the mine leaves `mines.yml`. If the staff put something else in its place, that stays.
- **Nobody buried:** players are taken out of a classic mine before the blocks come back. In a natural one there is always a solid block in the place of an ore.
- **A little at a time:** a classic mine is filled over several ticks, so a big one doesn't stop the server.
- **Full when the server starts:** nobody knows what was left of a classic mine before, so all are filled again.
- **A full mine is left alone:** the time of a classic one starts over while nobody breaks anything, or the first block would fill it at once.
- **Only what is inside:** explosions and creatures don't break the blocks of a mine either, but what is around it needs a protection plugin. That plugin must allow breaking blocks inside the mine. In a natural one, the area may include the whole place.

## Tests

The tests cover the time, the file and who may break what, on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit). It can't load chunks as Paper does: check the filling on a real server after changing it.
