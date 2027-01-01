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
    HAS_MEMBERS,
    /** The player to visit has no island. */
    NOTHING_TO_VISIT,
    CLOSED,
    /** The player is somewhere else than on their island. */
    NOT_ON_ISLAND,
    /** The island can't grow further to that side. */
    AT_LIMIT,
    /** No chunk was offered, or the offer no longer holds. */
    NO_OFFER,
    CANNOT_AFFORD,
    /** The economy refused to charge the player. */
    PAYMENT_FAILED
}
