package io.github.felipecoletti.fcshop.domain;

import io.github.felipecoletti.libraries.money.Wallet;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Trades items for money. Either both change hands or neither does. */
public final class Shop {
    private Prices prices;

    public Shop(Prices prices) {
        this.prices = prices;
    }

    public Prices prices() {
        return prices;
    }

    public void replacePrices(Prices replacement) {
        prices = replacement;
    }

    public Receipt buy(String item, int amount, Wallet wallet, Bag bag) {
        Optional<BigDecimal> price = Optional.ofNullable(prices.items().get(item)).flatMap(Price::buy);

        if (price.isEmpty()) {
            return new Receipt(Outcome.NOT_TRADED, amount, BigDecimal.ZERO);
        }

        // In favor of the shop, here and in the sale: rounding must never be a way to make money.
        BigDecimal total = price.get().multiply(BigDecimal.valueOf(amount))
                .setScale(wallet.decimals(), RoundingMode.CEILING);
        Outcome outcome;

        if (bag.space(item) < amount) {
            outcome = Outcome.NO_SPACE;
        } else if (!wallet.has(total)) {
            outcome = Outcome.INSUFFICIENT_FUNDS;
        } else if (!wallet.withdraw(total)) {
            outcome = Outcome.FAILED;
        } else {
            bag.add(item, amount);
            outcome = Outcome.DONE;
        }

        return new Receipt(outcome, amount, total);
    }

    /** Sells every one of these items that is in the bag. */
    public Receipt sell(Collection<String> items, BigDecimal multiplier, Wallet wallet, Bag bag) {
        Map<String, Integer> sold = new LinkedHashMap<>();
        BigDecimal exact = BigDecimal.ZERO;
        boolean traded = false;

        for (String item : items) {
            Optional<BigDecimal> price = Optional.ofNullable(prices.items().get(item)).flatMap(Price::sell);
            int count = price.isPresent() ? bag.count(item) : 0;
            traded |= price.isPresent();

            if (count > 0) {
                sold.put(item, count);
                exact = exact.add(price.get().multiply(BigDecimal.valueOf(count)));
            }
        }

        int amount = sold.values().stream().mapToInt(Integer::intValue).sum();
        BigDecimal total = exact.multiply(multiplier).setScale(wallet.decimals(), RoundingMode.FLOOR);
        Outcome outcome;

        if (!traded) {
            outcome = Outcome.NOT_TRADED;
        } else if (amount == 0) {
            outcome = Outcome.NOTHING_TO_SELL;
        } else if (total.signum() == 0) {
            outcome = Outcome.WORTH_NOTHING;
        } else {
            // The items go first: other plugins may act on the payment and must not find them still there.
            sold.forEach(bag::remove);

            if (wallet.deposit(total)) {
                outcome = Outcome.DONE;
            } else {
                sold.forEach(bag::add);
                outcome = Outcome.FAILED;
            }
        }

        return new Receipt(outcome, amount, total);
    }

    /** Sells up to this many of one item. */
    public Receipt sell(String item, int limit, BigDecimal multiplier, Wallet wallet, Bag bag) {
        return sell(List.of(item), multiplier, wallet, new Limited(bag, limit));
    }

    private record Limited(Bag bag, int limit) implements Bag {
        @Override
        public int count(String item) {
            return Math.min(limit, bag.count(item));
        }

        @Override
        public int space(String item) {
            return bag.space(item);
        }

        @Override
        public void add(String item, int amount) {
            bag.add(item, amount);
        }

        @Override
        public void remove(String item, int amount) {
            bag.remove(item, amount);
        }
    }
}
