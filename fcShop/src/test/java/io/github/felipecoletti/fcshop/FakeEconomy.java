package io.github.felipecoletti.fcshop;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import net.milkbowl.vault.economy.EconomyResponse.ResponseType;

import java.lang.reflect.Proxy;

/** An economy plugin, as Vault sees it, for one player. It answers only what fcShop asks. */
final class FakeEconomy {
    double balance;
    boolean refuses;

    Economy asVault() {
        return (Economy) Proxy.newProxyInstance(Economy.class.getClassLoader(), new Class<?>[] {Economy.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "format" -> "$" + arguments[0];
                    case "fractionalDigits" -> 2;
                    case "has" -> balance >= (double) arguments[1];
                    case "withdrawPlayer" -> change(-(double) arguments[1]);
                    case "depositPlayer" -> change((double) arguments[1]);
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == arguments[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private EconomyResponse change(double amount) {
        if (refuses) {
            return new EconomyResponse(0, balance, ResponseType.FAILURE, "closed");
        }

        balance += amount;

        return new EconomyResponse(Math.abs(amount), balance, ResponseType.SUCCESS, null);
    }
}
