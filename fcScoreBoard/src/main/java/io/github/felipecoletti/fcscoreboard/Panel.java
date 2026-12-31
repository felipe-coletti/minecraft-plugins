package io.github.felipecoletti.fcscoreboard;

import net.kyori.adventure.text.Component;

/** The place on a player's screen where the sidebar is drawn. */
interface Panel {
    void title(Component text);

    /** Sets the text of a line, counted from zero at the top, without touching the others. */
    void line(int index, Component text);
}
