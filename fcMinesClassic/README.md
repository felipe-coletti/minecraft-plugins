# fcMinesClassic

Mines that fill up again, for [Paper](https://papermc.io) servers. Each one is a box full of blocks, mixed at random, which is filled all at once. It is only for who has its permission, so a rank can open the next.

For a place that the staff builds, where only the ores come back, there is [fcMines](../fcMines). A server can have both.

Built against the Paper API 1.21.11, with Java 21. For the placeholders, it needs [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI).

```bash
mvn verify -pl fcMinesClassic
```

The command runs in the root of the repository and writes the plugin to `fcMinesClassic/target/`; it goes in the server's `plugins/` folder.

| Command | Does |
| ------- | ---- |
| `/classicmine` | Shows the mines, how much is left of each and when it is full again |
| `/classicmine <mine>` | Takes the player to a mine |
| `/classicmine refill <mine>` | Fills a mine now |
| `/classicmine reload` | Reads `mines.yml` again and fills every mine |

The permissions are in [`plugin.yml`](src/main/resources/plugin.yml) and every message in [`config.yml`](src/main/resources/config.yml). `%fcminesclassic_time_<mine>%` gives how long until a mine is full again and `%fcminesclassic_left_<mine>%` how much is left of it, from 0 to 100.

## Making a mine

1. Write it in `mines.yml`, as the [example there](src/main/resources/mines.yml) shows.
2. Run `/classicmine reload`.
3. Run `/classicmine refill <mine>`, check the corners that it shows and confirm.
4. Give the permission `fcminesclassic.mine.<mine>` to a group. With [fcPermissions](../fcPermissions), groups inherit from the ones before, so each rank keeps the mines it already had.

## Decisions

- **Nothing erased without asking:** filling a mine replaces whatever is in its area. A new or moved one waits for the staff to confirm, so a wrong coordinate doesn't destroy a building. It doesn't know the mines of fcMines either: check that they are apart.
- **Nobody buried:** players are taken out before the blocks come back.
- **A little at a time:** a mine is filled over several ticks, so a big one doesn't stop the server.
- **Full when the server starts:** nobody knows what was left of a mine before, so all are filled again.
- **A full mine is left alone:** the time starts over while nobody breaks anything, or the first block would fill it at once.
- **Monsters that spare the blocks:** a mine may have monsters, born near whoever is in it, where there is already room. Not even creepers and endermen change its blocks, nor those around it. Without them in `mines.yml`, none is born there, no matter how dark it is.
- **Only what is inside:** explosions and creatures don't break the blocks of a mine either, but what is around it needs a protection plugin. That plugin must allow breaking blocks inside the mine.

## Tests

The tests cover the time, the file and who may break what, on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit). It can't load chunks as Paper does: check the filling on a real server after changing it.
