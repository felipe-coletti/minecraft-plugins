package io.github.felipecoletti.fcshop.domain;

/** What came of a trade. In all but the first, nothing changed. */
public enum Outcome {
    DONE,
    NOT_TRADED,
    NOTHING_TO_SELL,
    /** So few that the money can't show what they are worth. */
    WORTH_NOTHING,
    NO_SPACE,
    INSUFFICIENT_FUNDS,
    /** The economy refused. */
    FAILED
}
