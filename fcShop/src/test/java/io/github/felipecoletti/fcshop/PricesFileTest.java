package io.github.felipecoletti.fcshop;

import io.github.felipecoletti.fcshop.domain.Price;
import io.github.felipecoletti.fcshop.domain.Prices;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PricesFileTest {
    @BeforeEach
    void startServer() {
        MockBukkit.mock();
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void readsPricesInOrder() {
        Prices prices = PricesFile.parse("""
                items:
                  STONE: { buy: 2, sell: 0.25 }
                  dirt: { sell: 1 }
                multipliers: { miner: 1.1 }
                """);
        assertEquals(List.of("stone", "dirt"), List.copyOf(prices.items().keySet()));
        assertEquals(new Price(Optional.of(new BigDecimal("2")), Optional.of(new BigDecimal("0.25"))),
                prices.items().get("stone"));
        assertEquals(Map.of("miner", new BigDecimal("1.1")), prices.multipliers());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "''|at least one item",
        "{item: {}}|\"item\", which is none of items and multipliers",
        "{items: {stoen: {buy: 1}}}|there is no item stoen",
        "{items: {air: {buy: 1}}}|there is no item air",
        "{items: {stone: {}}}|stone needs a price",
        "{items: {stone: {by: 1}}}|stone has \"by\"",
        "{items: {stone: {buy: 0}}}|stone, buy: \"0\" is not a number",
        "{items: {stone: {buy: -1}}}|is not a number",
        "{items: {stone: {buy: 1.005}}}|is not a number",
        "{items: {stone: {buy: .inf}}}|is not a number",
        "{items: {stone: {buy: '1'}}}|is not a number",
        "{items: {stone: {buy: 1000000001}}}|is not a number",
        "{items: {stone: {buy: 1, sell: 2}}}|stone sells for more than it costs",
        "{items: {stone: {buy: 1}, stone: {buy: 2}}}|duplicate key stone",
        "{items: {stone: {buy: 1}, STONE: {buy: 2}}}|stone is there twice",
        "{items: {stone: {buy: 1}}, multipliers: {A: 2}}|the multiplier A needs a name"
    })
    void refusesWhatItDoesNotUnderstandAndSaysWhy(String text, String reason) {
        String message = assertThrows(IllegalArgumentException.class, () -> PricesFile.parse(text)).getMessage();
        assertTrue(message.contains(reason), message);
    }
}
