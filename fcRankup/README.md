# fcRankup

Ranks that players buy one after the other, for [Paper](https://papermc.io) servers. It works with any economy and any permission plugin that has groups, through [Vault](https://github.com/MilkBowl/Vault).

Built against the Paper API 1.21.11, with Java 21. It needs Vault, an economy, such as [fcEconomy](../fcEconomy), a permission plugin with groups, such as [LuckPerms](https://luckperms.net), and, for the placeholders, [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI).

```bash
cd fcRankup
mvn verify
```

The plugin is written to `fcRankup/target/`; it goes in the server's `plugins/` folder. Before the first rank is sold, create a group in the permission plugin for each rank and give it the permissions of that rank.

The commands and their permissions are in [`plugin.yml`](src/main/resources/plugin.yml). The ranks, their costs and every message are in [`config.yml`](src/main/resources/config.yml).

| Placeholder | Gives |
| ----------- | ----- |
| `%fcrankup_rank%` | The rank of the player |
| `%fcrankup_next%` | The next rank |
| `%fcrankup_cost%` | The cost of the next rank |
| `%fcrankup_progress%` | How much of that cost the player has, from 0 to 100 |

## Decisions

- **The group is the rank:** fcRankup stores nothing of its own. Who is in the group of a rank has that rank, so the staff changes a rank with the permission plugin and the two can't disagree. The highest group counts when a player is in several.
- **Only the current group is kept:** a promotion adds the new group and removes the one before. A group that should keep the permissions of the earlier ones must inherit them in the permission plugin.
- **Never paid for nothing:** the player is charged first and paid back if the permission plugin refuses the group. If even that fails, the player is told and the server's log has the amount.
- **Off when it can't work:** without an economy or a permission plugin with groups, it turns itself off as soon as the server has started and the log says why.

## Dependencies

`.mvn/checksums` holds the hash of everything Maven downloads and the build fails on a file that doesn't match. After changing a version, record the new hashes and review them:

```bash
mvn verify -Daether.artifactResolver.postProcessor.trustedChecksums.record=true
```

The tests run on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit), with a simulated economy and permission plugin.
