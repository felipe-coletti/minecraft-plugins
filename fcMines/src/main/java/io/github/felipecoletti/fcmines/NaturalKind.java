package io.github.felipecoletti.fcmines;

import io.github.felipecoletti.fcmines.domain.NaturalMine;
import io.github.felipecoletti.fcmines.domain.RestingOres;
import io.github.felipecoletti.fcmines.server.Restorer;
import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.mines.Access;
import io.github.felipecoletti.libraries.mines.Kind;
import io.github.felipecoletti.libraries.mines.TimeText;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;

/**
 * Lets only the ores of a mine be broken and brings them back.
 *
 * <p>The staff builds a mine in creative mode, where nothing comes back. In the others they mine like everyone.
 */
final class NaturalKind implements Kind<NaturalMine> {
    private final RestingOres resting;
    private final Restorer restorer;
    private final Access access;
    private final Messages messages;

    NaturalKind(RestingOres resting, Restorer restorer, Access access, Messages messages) {
        this.resting = resting;
        this.restorer = restorer;
        this.access = access;
        this.messages = messages;
    }

    @Override
    public void describe(CommandSender sender, NaturalMine mine) {
        messages.send(sender, "list-mine", Messages.value("mine", mine.name()),
                Messages.value("time", TimeText.of(mine.after())));
    }

    @Override
    public void refill(CommandSender sender, NaturalMine mine, boolean confirmed) {
        resting.hurry(mine.area());
        messages.send(sender, "ores-back", Messages.value("mine", mine.name()));
    }

    @Override
    public Optional<String> refusal(Player player, Block block, NaturalMine mine) {
        boolean ore = mine.ores().contains(block.getType().getKey().getKey());

        return ore || isBuilding(player) ? Optional.empty() : Optional.of("scenery");
    }

    @Override
    public void broken(Player player, Block block, NaturalMine mine) {
        if (isBuilding(player)) {
            restorer.changed(block);
        } else {
            restorer.mined(block, mine);
        }
    }

    private boolean isBuilding(Player player) {
        return player.getGameMode() == GameMode.CREATIVE && access.mayBuild(player);
    }
}
