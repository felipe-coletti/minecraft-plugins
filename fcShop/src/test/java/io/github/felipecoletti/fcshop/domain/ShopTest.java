package io.github.felipecoletti.fcshop.domain;

import io.github.felipecoletti.libraries.money.Wallet;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShopTest {
    private final Map<String, Integer> items = new HashMap<>();
    private BigDecimal balance = new BigDecimal("10.00");
    private int decimals = 2;
    private boolean broken;

    private final Bag bag = new Bag() {
        @Override
        public int count(String item) {
            return items.getOrDefault(item, 0);
        }

        @Override
        public int space(String item) {
            return 64 - count(item);
        }

        @Override
        public void add(String item, int amount) {
            items.merge(item, amount, Integer::sum);
        }

        @Override
        public void remove(String item, int amount) {
            items.merge(item, -amount, Integer::sum);
        }
    };
    private final Wallet wallet = new Wallet() {
        @Override
        public int decimals() {
            return decimals;
        }

        @Override
        public boolean has(BigDecimal amount) {
            return balance.compareTo(amount) >= 0;
        }

        @Override
        public boolean withdraw(BigDecimal amount) {
            balance = broken ? balance : balance.subtract(amount);
            return !broken;
        }

        @Override
        public boolean deposit(BigDecimal amount) {
            balance = broken ? balance : balance.add(amount);
            return !broken;
        }
    };
    private final Shop shop = new Shop(new Prices(
            Map.of("stone", price("0.75", "0.25"), "gem", price(null, "3"), "seed", price("1", null)), Map.of()));

    @Test
    void buysAndSells() {
        assertEquals(Outcome.DONE, shop.buy("stone", 3, wallet, bag).outcome());
        assertEquals(new BigDecimal("7.75"), balance);
        assertEquals(3, bag.count("stone"));
        assertEquals(new Receipt(Outcome.DONE, 2, new BigDecimal("0.50")),
                shop.sell("stone", 2, BigDecimal.ONE, wallet, bag));
        assertEquals(new BigDecimal("8.25"), balance);
        assertEquals(1, bag.count("stone"));
    }

    @Test
    void sellsSeveralWithAMultiplierAndRoundsOnce() {
        items.putAll(Map.of("stone", 5, "gem", 2, "seed", 7));
        assertEquals(new Receipt(Outcome.DONE, 7, new BigDecimal("7.97")),
                shop.sell(List.of("stone", "gem", "seed"), new BigDecimal("1.1"), wallet, bag));
        assertEquals(Map.of("stone", 0, "gem", 0, "seed", 7), items);
    }

    @Test
    void roundsAgainstThePlayer() {
        decimals = 0;
        assertEquals(new BigDecimal("1"), shop.buy("stone", 1, wallet, bag).total());
        assertEquals(Outcome.WORTH_NOTHING, shop.sell("stone", 1, BigDecimal.ONE, wallet, bag).outcome());
        assertEquals(1, bag.count("stone"));
    }

    @Test
    void changesNothingWhenItCannotTrade() {
        items.put("stone", 60);
        assertEquals(Outcome.NO_SPACE, shop.buy("stone", 5, wallet, bag).outcome());
        assertEquals(Outcome.INSUFFICIENT_FUNDS, shop.buy("seed", 11, wallet, bag).outcome());
        assertEquals(Outcome.NOT_TRADED, shop.buy("gem", 1, wallet, bag).outcome());
        assertEquals(Outcome.NOT_TRADED, shop.sell("seed", 1, BigDecimal.ONE, wallet, bag).outcome());
        assertEquals(Outcome.NOTHING_TO_SELL, shop.sell("gem", 1, BigDecimal.ONE, wallet, bag).outcome());
        broken = true;
        assertEquals(Outcome.FAILED, shop.buy("seed", 1, wallet, bag).outcome());
        assertEquals(Outcome.FAILED, shop.sell("stone", 60, BigDecimal.ONE, wallet, bag).outcome());
        assertEquals(new BigDecimal("10.00"), balance);
        assertEquals(Map.of("stone", 60), items);
    }

    @Test
    void refusesToSellForMoreThanItCosts() {
        Map<String, Price> items = Map.of("stone", price("1", "0.9"));
        assertThrows(IllegalArgumentException.class, () -> new Prices(Map.of("stone", price("1", "2")), Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new Prices(items, Map.of("king", new BigDecimal("1.2"))));
        assertEquals(1, new Prices(items, Map.of("king", new BigDecimal("1.1"))).items().size());
    }

    @Test
    void findsWhatSellsForMoreThanItsIngredients() {
        List<Recipe> recipes = List.of(
                new Recipe(List.of(Set.of("ingot")), "nugget", 9),
                new Recipe(Collections.nCopies(9, Set.of("nugget")), "ingot", 1),
                new Recipe(List.of(Set.of("unknown", "ingot"), Set.of("stick")), "sword", 1),
                new Recipe(List.of(Set.of("unknown")), "gem", 1));
        Map<String, Price> items = Map.of("ingot", price("9", "1"), "stick", price("1", null),
                "sword", price(null, "10.5"), "nugget", price(null, "1"), "gem", price(null, "100"));
        assertEquals(List.of("sword"), Loopholes.find(new Prices(items, Map.of()), recipes));
        assertEquals(List.of("nugget", "sword"),
                Loopholes.find(new Prices(items, Map.of("king", new BigDecimal("1.1"))), recipes));
    }

    private static Price price(String buy, String sell) {
        return new Price(Optional.ofNullable(buy).map(BigDecimal::new), Optional.ofNullable(sell).map(BigDecimal::new));
    }
}
