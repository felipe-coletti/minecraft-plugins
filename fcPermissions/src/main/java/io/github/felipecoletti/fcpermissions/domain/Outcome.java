package io.github.felipecoletti.fcpermissions.domain;

/** What came of a change. */
public enum Outcome {
    DONE,
    /** It already was as asked. */
    UNCHANGED,
    UNKNOWN_GROUP,
    /** Nobody leaves the group that every player is in. */
    EVERYONES_GROUP
}
