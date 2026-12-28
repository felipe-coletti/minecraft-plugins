# Minecraft Plugins

Plugins for Spigot servers, in Java, one Maven project per folder.

| Plugin | Does |
| ------ | ---- |
| [IFly](IFly) | `/fly` turns flight on and off for the player who runs it, in any game mode. |

## IFly

Built against the Spigot API 1.18.2, with Java 17.

```bash
cd IFly
mvn package
```

The plugin is written to `IFly/target/`; it goes in the server's `plugins/` folder.

| Command | Permission | Does |
| ------- | ---------- | ---- |
| `/fly` | `iFly.fly` | Turns flight on, or off and lands the player. Only players can run it. |

Flight is meant for chosen groups, such as VIPs: the server gives the permission to operators only, and a group plugin, such as LuckPerms, gives it to the groups that should fly.

## License

MIT. See [LICENSE](LICENSE).
