package io.github.felipecoletti.libraries.mines;

import java.time.Duration;

/** A time as players read it, such as 9:05. */
public final class TimeText {
    private TimeText() {
    }

    public static String of(Duration time) {
        return "%d:%02d".formatted(time.toMinutes(), time.toSecondsPart());
    }
}
