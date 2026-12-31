package io.github.felipecoletti.fcscoreboard;

import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.List;

/** What one player sees. Only what changed is drawn again, so a sidebar that stays the same sends nothing. */
final class Sidebar {
    private final Panel panel;
    private Component title;
    private final List<Component> lines = new ArrayList<>();

    Sidebar(Panel panel) {
        this.panel = panel;
    }

    void update(Component newTitle, List<Component> newLines) {
        if (!newTitle.equals(title)) {
            panel.title(newTitle);
            title = newTitle;
        }

        for (int index = 0; index < newLines.size(); index++) {
            Component line = newLines.get(index);

            if (index == lines.size()) {
                panel.line(index, line);
                lines.add(line);
            } else if (!line.equals(lines.get(index))) {
                panel.line(index, line);
                lines.set(index, line);
            }
        }
    }
}
