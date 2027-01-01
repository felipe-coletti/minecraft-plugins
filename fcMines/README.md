# fcMines

Mines whose ores come back, for [Paper](https://papermc.io) servers. The staff builds a place, such as a cave, and says which blocks are its ores. Only they can be broken and each one comes back by itself, where it was. Each mine is only for who has its permission, so a rank can open the next.

For a box of blocks that is filled again all at once, there is [fcMinesClassic](../fcMinesClassic). A server can have both.

Built against the Paper API 1.21.11, with Java 21.

```bash
mvn verify -pl fcMines
```

The command runs in the root of the repository and writes the plugin to `fcMines/target/`; it goes in the server's `plugins/` folder.

| Command | Does |
| ------- | ---- |
| `/mine` | Shows the mines and how long their ores take to come back |
| `/mine <mine>` | Takes the player to a mine |
| `/mine refill <mine>` | Brings back the ores of a mine now |
| `/mine reload` | Reads `mines.yml` again |

The permissions are in [`plugin.yml`](src/main/resources/plugin.yml) and every message in [`config.yml`](src/main/resources/config.yml).

## Making a mine

1. Build the place, with its ores.
2. Write it in `mines.yml`, as the [example there](src/main/resources/mines.yml) shows.
3. Run `/mine reload`.
4. Give the permission `fcmines.mine.<mine>` to a group. With [fcPermissions](../fcPermissions), groups inherit from the ones before, so each rank keeps the mines it already had.

To change a mine later, the staff uses creative mode: what they break there doesn't come back. In survival mode they mine like everyone.

## Decisions

- **Only the ores change:** the rest of the place is never touched, so it can be as natural as whoever builds it wants.
- **Ores are never lost:** each one to bring back is written down before it breaks, so it comes back even if the server crashes or the mine leaves `mines.yml`. If the staff put something else in its place, that stays.
- **Nobody buried:** until an ore comes back, there is a solid block in its place.
- **Monsters that spare the place:** a mine may have monsters, born near whoever is in it. Not even creepers and endermen change its blocks, nor those around it. Without them in `mines.yml`, none is born there, no matter how dark it is.
- **Only what is inside:** explosions and creatures don't break the blocks of a mine either, but what is around it needs a protection plugin. The area may include the whole place.

## Tests

The tests cover the time, the file and who may break what, on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit).
