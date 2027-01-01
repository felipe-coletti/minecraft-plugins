# fcArena

Areas where players fight, for [Paper](https://papermc.io) servers. Everywhere else, in every world, they can't hurt each other. An arena is open to all or by invitation, for two players.

Built against the Paper API 1.21.11, with Java 21.

```bash
mvn verify -pl fcArena
```

The command runs in the root of the repository and writes the plugin to `fcArena/target/`; it goes in the server's `plugins/` folder. The server must allow players to hurt each other, which is the default of the game.

| Command | Does |
| ------- | ---- |
| `/arena` | Shows the arenas |
| `/arena <arena>` | Takes the player to an arena that is open to all |
| `/arena invite <player> <arena>` | Invites a player to fight in an arena by invitation, for a minute |
| `/arena accept <player>` | Accepts the invitation of a player and takes both to the arena |
| `/arena reload` | Reads `arenas.yml` again |

The permissions are in [`plugin.yml`](src/main/resources/plugin.yml). Whether who dies keeps their items, how long a fight holds a player and every message are in [`config.yml`](src/main/resources/config.yml).

## Making an arena

1. Build the place.
2. Write it in `arenas.yml`, as the [examples there](src/main/resources/arenas.yml) show. With `guest-arrival`, it is by invitation.
3. Run `/arena reload`.

## Matches

An arena by invitation takes one match at a time. It starts five seconds after the invitation is accepted. Who dies, leaves the arena or disconnects loses. Ten seconds later, the winner goes back to where they were and the arena is free again. Nobody else can hurt the two, nor be hurt by them.

## Decisions

- **Nowhere else:** arrows, harmful potions, TNT, pets and fishing rods don't work against players outside the arenas either.
- **Nobody runs away:** a player who is fighting can't leave with a command, and who disconnects dies.
- **On the ground:** a hit turns off the flight of both, which [fcFly](../fcFly) and others give, so it doesn't decide the fight.
- **Items are kept:** who dies in an arena loses nothing, so anyone can try. `keep-items` changes it.

## Not included

Protection of the blocks of an arena, which is for a protection plugin, and prizes, teams and rankings.

## Tests

The tests cover who may hurt whom, the matches and the file, on a simulated server, [MockBukkit](https://github.com/MockBukkit/MockBukkit). It has no teleport or fights as Paper does: check a fight in each kind of arena on a real server after changing them.
