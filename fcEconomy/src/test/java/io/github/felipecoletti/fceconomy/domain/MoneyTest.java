package io.github.felipecoletti.fceconomy.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"0|0", "1500|150000", "1500.5|150050", "1500,50|150050", "0.01|1"})
    void parsesWhatAPersonWrites(String text, long cents) {
        assertEquals(Optional.of(new Money(cents)), Money.parse(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "-1", "+1", "1.000", "1,000", "1e9", "NaN", "0x10", " 1", "1.", "٣", "999999999999999"})
    void refusesWhatIsNotAClearAmount(String text) {
        assertEquals(Optional.empty(), Money.parse(text));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 1e300})
    void refusesInvalidDoubles(double amount) {
        assertEquals(Optional.empty(), Money.of(amount));
    }

    @Test
    void roundsDoublesToTheCent() {
        assertEquals(Optional.of(new Money(30)), Money.of(0.1 + 0.2));
    }

    @Test
    void keepsEveryCentThroughADoubleUpToTheLimit() {
        for (long cents = Money.MAX.cents() - 1000; cents <= Money.MAX.cents(); cents++) {
            Money money = new Money(cents);
            assertEquals(Optional.of(money), Money.of(money.toDouble()));
        }
    }

    @Test
    void staysWithinItsRange() {
        assertThrows(IllegalArgumentException.class, () -> new Money(-1));
        assertThrows(IllegalArgumentException.class, () -> new Money(Money.MAX.cents() + 1));
        assertEquals(Optional.empty(), Money.MAX.plus(new Money(1)));
        assertEquals(Optional.empty(), Money.ZERO.minus(new Money(1)));
    }
}
