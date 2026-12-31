package io.github.felipecoletti.fceconomy.commands;

import io.github.felipecoletti.fceconomy.domain.Outcome;
import io.github.felipecoletti.libraries.messages.Messages;
import net.kyori.adventure.audience.Audience;

/** Tells why a change was refused. */
final class Failures {
    private Failures() {
    }

    static void send(Messages messages, Audience audience, Outcome outcome, String playerName) {
        String key = switch (outcome) {
            case NO_ACCOUNT -> "unknown-player";
            case SAME_ACCOUNT -> "same-account";
            case INSUFFICIENT_FUNDS -> "insufficient-funds";
            case LIMIT_EXCEEDED -> "limit-exceeded";
            case DONE -> throw new IllegalArgumentException("Not a failure");
        };

        messages.send(audience, key, Messages.value("player", playerName));
    }
}
