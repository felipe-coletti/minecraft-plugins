# fcChat

The format of the chat, for [Paper](https://papermc.io) servers. Next to the name of who writes, it shows what any plugin gives to [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI), such as a rank: `[King] Steve: hi`. It knows none of those plugins.

Built against the Paper API 1.21.11, with Java 21. It needs PlaceholderAPI.

```bash
mvn verify -pl fcChat
```

The command runs in the root of the repository and writes the plugin to `fcChat/target/`; it goes in the server's `plugins/` folder. The format is in [`config.yml`](src/main/resources/config.yml).

## Decisions

- **What players write is only text:** tags and color codes in a message are shown as they were written.
- **Only the format:** who receives a message and whether it is sent are up to the game and other plugins, which still see every message.
- **The chat never stops:** if the server is too slow to give the values, the message goes without them, as the game would show it.

## Not included

Channels, such as a local chat, and protection against spam. Private messages are already in the game, with `/msg`.

## Tests

The tests run on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit).
