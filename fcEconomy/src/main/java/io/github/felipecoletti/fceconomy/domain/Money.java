package io.github.felipecoletti.fceconomy.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.regex.Pattern;

/** An amount of money, in cents: never negative and never above {@link #MAX}. */
public record Money(long cents) implements Comparable<Money> {
    public static final Money ZERO = new Money(0);

    // Vault exchanges amounts as double, which tells two neighboring cents apart only below 2^46 (70.3 trillion).
    private static final long MAX_CENTS = 7_000_000_000_000_000L;

    /** The highest balance: 70 trillion. */
    public static final Money MAX = new Money(MAX_CENTS);

    // One or two decimals only, so "1.000" is refused instead of guessed as one or one thousand.
    private static final Pattern WRITTEN = Pattern.compile("[0-9]{1,15}([.,][0-9]{1,2})?");

    public Money {
        if (!isValid(cents)) {
            throw new IllegalArgumentException("Out of range: " + cents + " cents");
        }
    }

    /** Reads an amount a person wrote, such as {@code 1500}, {@code 1500.5} or {@code 1500,50}. */
    public static Optional<Money> parse(String text) {
        if (!WRITTEN.matcher(text).matches()) {
            return Optional.empty();
        }

        return ofDecimal(new BigDecimal(text.replace(',', '.')));
    }

    /** Reads an amount from another plugin, rounded to the cent. Empty when it is not a valid amount. */
    public static Optional<Money> of(double amount) {
        return Double.isFinite(amount) ? ofDecimal(BigDecimal.valueOf(amount)) : Optional.empty();
    }

    private static Optional<Money> ofDecimal(BigDecimal amount) {
        if (amount.signum() < 0 || amount.compareTo(MAX.toDecimal()) > 0) {
            return Optional.empty();
        }

        return Optional.of(new Money(amount.movePointRight(2).setScale(0, RoundingMode.HALF_EVEN).longValueExact()));
    }

    private static boolean isValid(long cents) {
        return cents >= 0 && cents <= MAX_CENTS;
    }

    /** The sum, or empty when it goes over {@link #MAX}. */
    public Optional<Money> plus(Money other) {
        return valid(cents + other.cents);
    }

    /** The difference, or empty when {@code other} is larger. */
    public Optional<Money> minus(Money other) {
        return valid(cents - other.cents);
    }

    // Both operands are at most MAX_CENTS, so their sum always fits in a long.
    private static Optional<Money> valid(long cents) {
        return isValid(cents) ? Optional.of(new Money(cents)) : Optional.empty();
    }

    public boolean isZero() {
        return cents == 0;
    }

    public BigDecimal toDecimal() {
        return BigDecimal.valueOf(cents, 2);
    }

    public double toDouble() {
        return toDecimal().doubleValue();
    }

    @Override
    public int compareTo(Money other) {
        return Long.compare(cents, other.cents);
    }
}
