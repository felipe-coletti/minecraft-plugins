# fcPermissions

Groups and permissions for [Paper](https://papermc.io) servers. Any plugin sees them without knowing fcPermissions, by asking the server or through [Vault](https://github.com/MilkBowl/Vault).

Built against the Paper API 1.21.11, with Java 21. Vault, for plugins that change groups such as [fcRankup](../fcRankup), and [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI) are optional.

```bash
mvn verify -pl fcPermissions -am
```

The command runs in the root of the repository and writes the plugin to `fcPermissions/target/`; it goes in the server's `plugins/` folder. Use one permission plugin per server.

The groups are in [`groups.yml`](src/main/resources/groups.yml) and every message is in [`config.yml`](src/main/resources/config.yml). `%fcpermissions_group%` gives the strongest group of the player.

| Command | Does |
| ------- | ---- |
| `/permissions player <player>` | Shows the groups and the own permissions of a player |
| `/permissions add <player> <group>` | Puts a player in a group |
| `/permissions remove <player> <group>` | Takes a player out of a group |
| `/permissions allow <player> <permission>` | Allows a permission, whatever the groups say |
| `/permissions deny <player> <permission>` | Denies a permission, whatever the groups say |
| `/permissions unset <player> <permission>` | Leaves a permission to the groups again |
| `/permissions check <player> <permission>` | Says whether a player has a permission and who decided it |
| `/permissions reload` | Reads `groups.yml` again |

`/perm` does the same. **Whoever has `fcpermissions.admin` can give themselves anything:** give it only to those you would make operators.

## Who wins

1. What was given to the player directly.
2. The groups, from the last in `groups.yml` to the first.
3. The default of the plugin that asks.

Within one group, a permission by its name wins over `fcfly.*`. At the same strength, a denial wins. A denial also holds for operators.

## Decisions

- **Groups in a file:** all that a group gives can be read, reviewed and copied to another server in one place. No command and no other plugin changes it.
- **The order is the strength:** a group inherits only from those above it, so there are no weights to compare and no groups that inherit each other.
- **No `*` alone:** it would also give what the next plugin brings, without anyone deciding it. For someone who may do everything, there are operators.
- **Nothing skipped:** a mistake in `groups.yml` could hide a denial. `/permissions reload` then keeps the groups as they were, and the server's log says what is wrong when the plugin can't start.
- **The same in every world:** when a plugin asks Vault about one world, the answer is for all of them.
- **Players by their identity:** a player who changes their name keeps their groups, and whoever takes the old name doesn't get them.

If the plugin can't start, the server runs with the defaults of each plugin and what the groups deny is no longer denied. Check the log after changing `groups.yml` while the server is stopped.

## Not included

Prefixes for the chat, permissions that expire and permissions for one world only.

## Tests

The tests run on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit), which calculates permissions with Paper's own code.
