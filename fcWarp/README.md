# fcWarp

Places with a name that players go to, such as a market, for [Paper](https://papermc.io) servers.

Built against the Paper API 1.21.11, with Java 21.

```bash
mvn verify -pl fcWarp
```

The command runs in the root of the repository and writes the plugin to `fcWarp/target/`; it goes in the server's `plugins/` folder.

| Command | Does |
| ------- | ---- |
| `/warp` | Shows the warps that the player can go to |
| `/warp <warp>` | Takes the player to a warp |
| `/setwarp <warp>` | Creates a warp where the player is, looking where they look, or moves it there |
| `/delwarp <warp>` | Deletes a warp |

The permissions are in [`plugin.yml`](src/main/resources/plugin.yml) and every message in [`config.yml`](src/main/resources/config.yml).

## A warp for some ranks

Everyone can go to a new warp. To keep it for some, deny `fcwarp.warp.<warp>` to the group that everyone is in and allow it to the group of the rank. With [fcPermissions](../fcPermissions), the stronger group wins, so that rank and those after it go there.

Who can't go to a warp doesn't see it with `/warp`.

## Not included

A wait before teleporting, for servers where players fight anywhere, and warps that players create.

## Tests

The tests cover the file, the commands and who may go where, on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit). It has no teleport as Paper does: check `/warp` on a real server after changing it.
