# fcScoreBoard

A sidebar for [Paper](https://papermc.io) servers that shows what any plugin gives to [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI): a balance, a rank or anything else with a placeholder. It knows none of those plugins.

Built against the Paper API 1.21.11, with Java 21. It needs PlaceholderAPI.

```bash
cd fcScoreBoard
mvn verify
```

The plugin is written to `fcScoreBoard/target/`; it goes in the server's `plugins/` folder. The title, the lines and how often they are updated are in [`config.yml`](src/main/resources/config.yml).

## Decisions

- **No flicker:** each line is created once and only its text changes, through Paper's own API. Only what changed is sent.
- **Values are only text:** a value may have colors, but a tag inside it, such as one in a player's nickname, is shown as it was written.
- **A scoreboard per player:** the game shows each player a single scoreboard, so this one takes the place of any other. Teams kept on the server's main scoreboard, such as those that color names above heads, are not seen while it is on.
- **No numbers:** the game writes a number next to each line; the sidebar hides them.

## Dependencies

`.mvn/checksums` holds the hash of everything Maven downloads and the build fails on a file that doesn't match. After changing a version, record the new hashes and review them:

```bash
mvn verify -Daether.artifactResolver.postProcessor.trustedChecksums.record=true
```

The tests run on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit), which has no text for the lines of a sidebar. That part runs against an imitation of what Paper does, so check how it looks on a real server.
