# fcFly

Built against the Spigot API 1.18.2, with Java 17.

```bash
mvn verify -pl fcFly -am
```

The command runs in the root of the repository and writes the plugin to `fcFly/target/`; it goes in the server's `plugins/` folder.

| Command | Permission | Does |
| ------- | ---------- | ---- |
| `/fly` | `fcfly.fly` | Turns flight on, or off and lands the player. Only players can run it. |

Flight is meant for chosen groups, such as VIPs: the server gives the permission to operators only, and a group plugin, such as LuckPerms, gives it to the groups that should fly.

## Coming from IFly

fcFly is the new name of IFly. Remove IFly's `.jar` from the `plugins/` folder and give the groups that fly `fcfly.fly` in place of `iFly.fly`.
