package io.github.felipecoletti.fcshop.domain;

import java.math.BigDecimal;

/** What was traded, or would have been, and for how much. */
public record Receipt(Outcome outcome, int amount, BigDecimal total) {
}
