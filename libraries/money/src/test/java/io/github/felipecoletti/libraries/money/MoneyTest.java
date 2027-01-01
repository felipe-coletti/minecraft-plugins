package io.github.felipecoletti.libraries.money;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import net.milkbowl.vault.economy.EconomyResponse.ResponseType;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.function.Supplier;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoneyTest {
    private ServerMock server;
    private Player player;
    private Money money;
    private int decimals = 2;
    private Supplier<ResponseType> answer = () -> ResponseType.SUCCESS;

    @BeforeEach
    void start() {
        server = MockBukkit.mock();
        player = server.addPlayer("Alice");
        money = new Money(server.getServicesManager(), Logger.getAnonymousLogger());
    }

    @AfterEach
    void stop() {
        MockBukkit.unmock();
    }

    @Test
    void findsAnEconomyThatStartsLater() {
        assertTrue(money.isMissing());
        startEconomy();
        assertFalse(money.isMissing());
    }

    @Test
    void aRefusalOrAFailureOfTheEconomyIsNotAPayment() {
        startEconomy();
        assertTrue(money.wallet(player).withdraw(BigDecimal.TEN));
        answer = () -> ResponseType.FAILURE;
        assertFalse(money.wallet(player).withdraw(BigDecimal.TEN));
        answer = () -> {
            throw new IllegalStateException("on purpose");
        };
        assertFalse(money.wallet(player).withdraw(BigDecimal.TEN));
        assertFalse(money.wallet(player).deposit(BigDecimal.TEN));
    }

    @Test
    void neverUsesMoreThanTwoDecimals() {
        startEconomy();
        decimals = 0;
        assertEquals(0, money.wallet(player).decimals());
        decimals = 8;
        assertEquals(2, money.wallet(player).decimals());
        decimals = -1;
        assertEquals(2, money.wallet(player).decimals());
    }

    private void startEconomy() {
        Economy economy = (Economy) Proxy.newProxyInstance(Economy.class.getClassLoader(),
                new Class<?>[] {Economy.class}, (proxy, method, arguments) -> switch (method.getName()) {
                    case "fractionalDigits" -> decimals;
                    case "withdrawPlayer", "depositPlayer" -> new EconomyResponse(0, 0, answer.get(), null);
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == arguments[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        server.getServicesManager().register(Economy.class, economy, MockBukkit.createMockPlugin(),
                ServicePriority.Normal);
    }
}
