package io.github.felipecoletti.fceconomy.domain;

/** How a change to one or two balances ended. Anything but {@link #DONE} changed nothing. */
public enum Outcome {
    DONE,
    NO_ACCOUNT,
    SAME_ACCOUNT,
    INSUFFICIENT_FUNDS,
    LIMIT_EXCEEDED
}
