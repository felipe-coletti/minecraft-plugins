package io.github.felipecoletti.fcskyblock.domain;

/** How a request about an island ended. Anything but {@link #DONE} changed nothing. */
public enum Outcome {
    DONE,
    /** The player who would get an island has one. */
    HAS_ISLAND,
    NO_ISLAND,
    TOO_SOON,
    NOT_OWNER,
    FULL,
    NOT_INVITED,
    NOT_MEMBER,
    /** The owner can't leave while others share the island. */
    HAS_MEMBERS
}
