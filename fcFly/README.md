# fcFly

Lets players fly in any game mode, for Spigot and [Paper](https://papermc.io) servers.

Built against the Spigot API 1.18.2, with Java 17, for servers from 1.18.2 on. Its tests need Java 21.

```bash
mvn verify -pl fcFly
```

The command runs in the root of the repository and writes the plugin to `fcFly/target/`; it goes in the server's `plugins/` folder.

| Command | Permission | Does |
| ------- | ---------- | ---- |
| `/fly` | `fcfly.fly` | Turns flight on, or off and lands the player. Only players can run it. |

Flight is meant for chosen groups, such as VIPs: the server gives the permission to operators only, and a group plugin, such as LuckPerms, gives it to the groups that should fly.

Every message is in [`config.yml`](src/main/resources/config.yml). Who leaves the server comes back with flight off.

## Coming from IFly

fcFly is the new name of IFly. Remove IFly's `.jar` from the `plugins/` folder and give the groups that fly `fcfly.fly` in place of `iFly.fly`.

## Tests

The tests cover the command, on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit).
