package io.github.felipecoletti.fcminesclassic;

import io.github.felipecoletti.fcminesclassic.domain.ClassicMine;
import io.github.felipecoletti.fcminesclassic.domain.Refills;
import io.github.felipecoletti.fcminesclassic.server.Filler;
import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.mines.Kind;
import io.github.felipecoletti.libraries.mines.TimeText;
import io.github.felipecoletti.libraries.places.Area;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;

/** Lets any block of a mine be broken, counts them and fills it when the staff asks and confirms. */
final class ClassicKind implements Kind<ClassicMine> {
    private final Refills refills;
    private final Filler filler;
    private final Messages messages;

    ClassicKind(Refills refills, Filler filler, Messages messages) {
        this.refills = refills;
        this.filler = filler;
        this.messages = messages;
    }

    @Override
    public void describe(CommandSender sender, ClassicMine mine) {
        messages.send(sender, "list-mine", Messages.value("mine", mine.name()),
                Messages.value("left", String.valueOf(refills.percentLeft(mine))),
                Messages.value("time", TimeText.of(refills.timeLeft(mine))));
    }

    @Override
    public void refill(CommandSender sender, ClassicMine mine, boolean confirmed) {
        Area area = mine.area();

        if (refills.isFilling(mine)) {
            messages.send(sender, "already-filling");
        } else if (!confirmed && !refills.isApproved(mine)) {
            messages.send(sender, "confirm", Messages.value("mine", mine.name()),
                    Messages.value("world", area.world()),
                    Messages.value("from", area.minX() + " " + area.minY() + " " + area.minZ()),
                    Messages.value("to", area.maxX() + " " + area.maxY() + " " + area.maxZ()));
        } else {
            refills.approve(mine);
            messages.send(sender, filler.fill(mine) ? "filling" : "not-filled", Messages.value("mine", mine.name()));
        }
    }

    @Override
    public Optional<String> refusal(Player player, Block block, ClassicMine mine) {
        return Optional.empty();
    }

    @Override
    public void broken(Player player, Block block, ClassicMine mine) {
        refills.blockBroken(mine);
    }
}
