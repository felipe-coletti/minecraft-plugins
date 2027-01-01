package io.github.felipecoletti.fcarena.domain;

/** How a request about a match ended. Anything but {@link #DONE} changed nothing. */
public enum Outcome {
    DONE,
    /** Nobody fights themselves. */
    SELF,
    /** One of the two is already in a match. */
    BUSY,
    NOT_INVITED,
    /** Another match is in the arena. */
    TAKEN
}
