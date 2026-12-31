package io.github.felipecoletti.fcscoreboard;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

/**
 * The game's own sidebar, on a scoreboard only this player has.
 *
 * <p>Each line is a score that is created once and only has its text changed, so the sidebar never flickers.
 */
final class PaperPanel implements Panel {
    private final Objective objective;

    PaperPanel(Player player) {
        this(player, player.getServer().getScoreboardManager().getNewScoreboard());
    }

    PaperPanel(Player player, Scoreboard scoreboard) {
        objective = scoreboard.registerNewObjective("fcscoreboard", Criteria.DUMMY, Component.empty());
        objective.numberFormat(NumberFormat.blank());
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        player.setScoreboard(scoreboard);
    }

    @Override
    public void title(Component text) {
        objective.displayName(text);
    }

    @Override
    public void line(int index, Component text) {
        Score score = objective.getScore("line-" + index);

        // The game sorts by score, highest first. Before the text, because setting the text creates the score too.
        if (!score.isScoreSet()) {
            score.setScore(-index);
        }

        score.customName(text);
    }
}
