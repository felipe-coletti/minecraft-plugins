package io.github.felipecoletti.libraries.mines;

import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;

/** What is particular to the mines of a plugin. */
public interface Kind<M extends Mine> {
    /** Shows a mine, in the list, to who may use it. */
    void describe(CommandSender sender, M mine);

    /** Brings the blocks of a mine back now. {@code confirmed} is whether the staff asked for it a second time. */
    void refill(CommandSender sender, M mine, boolean confirmed);

    /** The key of the message that says why a player who may use the mine can't break a block of it, or empty. */
    Optional<String> refusal(Player player, Block block, M mine);

    /** A player is breaking a block and nothing can refuse it anymore. */
    void broken(Player player, Block block, M mine);
}
