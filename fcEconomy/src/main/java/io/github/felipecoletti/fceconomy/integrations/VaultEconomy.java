package io.github.felipecoletti.fceconomy.integrations;

import io.github.felipecoletti.fceconomy.Currency;
import io.github.felipecoletti.fceconomy.domain.Bank;
import io.github.felipecoletti.fceconomy.domain.Money;
import io.github.felipecoletti.fceconomy.domain.Outcome;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import net.milkbowl.vault.economy.EconomyResponse.ResponseType;
import org.bukkit.OfflinePlayer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * The bank as other plugins see it, through Vault.
 *
 * <p>Balances are the same in every world, so the world parameters are ignored. Vault's shared bank accounts are not
 * supported, as {@link #hasBankSupport()} says.
 */
@SuppressWarnings("deprecation") // Vault still requires the methods that take a name.
public final class VaultEconomy implements Economy {
    private final Bank bank;
    private final Currency currency;

    public VaultEconomy(Bank bank, Currency currency) {
        this.bank = bank;
        this.currency = currency;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public String getName() {
        return "fcEconomy";
    }

    @Override
    public boolean hasBankSupport() {
        return false;
    }

    @Override
    public int fractionalDigits() {
        return 2;
    }

    @Override
    public String format(double amount) {
        // A plugin may format any number, a debt included. One that is not money is shown as it is.
        return Money.of(amount).map(currency::format).orElseGet(() -> Double.toString(amount));
    }

    @Override
    public String currencyNamePlural() {
        return currency.plural();
    }

    @Override
    public String currencyNameSingular() {
        return currency.singular();
    }

    @Override
    public boolean hasAccount(OfflinePlayer player) {
        return bank.balance(player.getUniqueId()).isPresent();
    }

    @Override
    public double getBalance(OfflinePlayer player) {
        return balance(Optional.of(player.getUniqueId())).toDouble();
    }

    @Override
    public boolean has(OfflinePlayer player, double amount) {
        return has(Optional.of(player.getUniqueId()), amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(OfflinePlayer player, double amount) {
        return change(Optional.of(player.getUniqueId()), amount, bank::withdraw);
    }

    @Override
    public EconomyResponse depositPlayer(OfflinePlayer player, double amount) {
        return change(Optional.of(player.getUniqueId()), amount, bank::deposit);
    }

    @Override
    public boolean createPlayerAccount(OfflinePlayer player) {
        return bank.open(player.getUniqueId());
    }

    @Override
    public boolean hasAccount(String name) {
        return bank.findByName(name).isPresent();
    }

    @Override
    public double getBalance(String name) {
        return balance(bank.findByName(name)).toDouble();
    }

    @Override
    public boolean has(String name, double amount) {
        return has(bank.findByName(name), amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(String name, double amount) {
        return change(bank.findByName(name), amount, bank::withdraw);
    }

    @Override
    public EconomyResponse depositPlayer(String name, double amount) {
        return change(bank.findByName(name), amount, bank::deposit);
    }

    /** Always false: a name alone doesn't identify a player who never joined. */
    @Override
    public boolean createPlayerAccount(String name) {
        return false;
    }

    private Money balance(Optional<UUID> id) {
        return id.flatMap(bank::balance).orElse(Money.ZERO);
    }

    private boolean has(Optional<UUID> id, double amount) {
        return Money.of(amount).filter(money -> balance(id).compareTo(money) >= 0).isPresent();
    }

    private EconomyResponse change(Optional<UUID> id, double amount, BiFunction<UUID, Money, Outcome> operation) {
        Optional<Money> money = Money.of(amount);

        if (money.isEmpty()) {
            return new EconomyResponse(0, balance(id).toDouble(), ResponseType.FAILURE, "Invalid amount: " + amount);
        }

        Outcome outcome = id.map(account -> operation.apply(account, money.get())).orElse(Outcome.NO_ACCOUNT);
        double balance = balance(id).toDouble();

        return switch (outcome) {
            case DONE -> new EconomyResponse(money.get().toDouble(), balance, ResponseType.SUCCESS, null);
            case NO_ACCOUNT -> failure(balance, "The player has no account");
            case INSUFFICIENT_FUNDS -> failure(balance, "Not enough money");
            case LIMIT_EXCEEDED -> failure(balance, "Over the highest balance allowed");
            case SAME_ACCOUNT -> failure(balance, "Both accounts are the same");
        };
    }

    private static EconomyResponse failure(double balance, String reason) {
        return new EconomyResponse(0, balance, ResponseType.FAILURE, reason);
    }

    @Override
    public boolean hasAccount(String name, String world) {
        return hasAccount(name);
    }

    @Override
    public boolean hasAccount(OfflinePlayer player, String world) {
        return hasAccount(player);
    }

    @Override
    public double getBalance(String name, String world) {
        return getBalance(name);
    }

    @Override
    public double getBalance(OfflinePlayer player, String world) {
        return getBalance(player);
    }

    @Override
    public boolean has(String name, String world, double amount) {
        return has(name, amount);
    }

    @Override
    public boolean has(OfflinePlayer player, String world, double amount) {
        return has(player, amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(String name, String world, double amount) {
        return withdrawPlayer(name, amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(OfflinePlayer player, String world, double amount) {
        return withdrawPlayer(player, amount);
    }

    @Override
    public EconomyResponse depositPlayer(String name, String world, double amount) {
        return depositPlayer(name, amount);
    }

    @Override
    public EconomyResponse depositPlayer(OfflinePlayer player, String world, double amount) {
        return depositPlayer(player, amount);
    }

    @Override
    public boolean createPlayerAccount(String name, String world) {
        return createPlayerAccount(name);
    }

    @Override
    public boolean createPlayerAccount(OfflinePlayer player, String world) {
        return createPlayerAccount(player);
    }

    @Override
    public EconomyResponse createBank(String name, String player) {
        return noBanks();
    }

    @Override
    public EconomyResponse createBank(String name, OfflinePlayer player) {
        return noBanks();
    }

    @Override
    public EconomyResponse deleteBank(String name) {
        return noBanks();
    }

    @Override
    public EconomyResponse bankBalance(String name) {
        return noBanks();
    }

    @Override
    public EconomyResponse bankHas(String name, double amount) {
        return noBanks();
    }

    @Override
    public EconomyResponse bankWithdraw(String name, double amount) {
        return noBanks();
    }

    @Override
    public EconomyResponse bankDeposit(String name, double amount) {
        return noBanks();
    }

    @Override
    public EconomyResponse isBankOwner(String name, String player) {
        return noBanks();
    }

    @Override
    public EconomyResponse isBankOwner(String name, OfflinePlayer player) {
        return noBanks();
    }

    @Override
    public EconomyResponse isBankMember(String name, String player) {
        return noBanks();
    }

    @Override
    public EconomyResponse isBankMember(String name, OfflinePlayer player) {
        return noBanks();
    }

    @Override
    public List<String> getBanks() {
        return List.of();
    }

    private static EconomyResponse noBanks() {
        return new EconomyResponse(0, 0, ResponseType.NOT_IMPLEMENTED, "fcEconomy has no shared bank accounts");
    }
}
