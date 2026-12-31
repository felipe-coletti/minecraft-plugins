package io.github.felipecoletti.fceconomy;

import io.github.felipecoletti.fceconomy.commands.AdminCommand;
import io.github.felipecoletti.fceconomy.commands.BalanceCommand;
import io.github.felipecoletti.fceconomy.commands.PayCommand;
import io.github.felipecoletti.fceconomy.commands.TopCommand;
import io.github.felipecoletti.fceconomy.domain.Bank;
import io.github.felipecoletti.fceconomy.integrations.BalancePlaceholders;
import io.github.felipecoletti.fceconomy.integrations.VaultEconomy;
import io.github.felipecoletti.fceconomy.storage.SqliteAccountStore;
import io.github.felipecoletti.libraries.messages.Messages;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.CommandExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

/** Puts the parts together. */
public class EconomyPlugin extends JavaPlugin {
    private SqliteAccountStore store;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Settings settings;

        try {
            settings = Settings.read(getConfig());
        } catch (IllegalArgumentException exception) {
            getLogger().severe("config.yml: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        store = new SqliteAccountStore(getDataFolder().toPath().resolve("accounts.db"));
        Bank bank = new Bank(store, settings.startingBalance());
        Currency currency = settings.currency();
        ConfigurationSection texts = Objects.requireNonNull(getConfig().getConfigurationSection("messages"));
        Messages messages = new Messages(texts);

        AccountListener listener = new AccountListener(bank);
        getServer().getPluginManager().registerEvents(listener, this);
        getServer().getOnlinePlayers().forEach(listener::register);

        register("money", new BalanceCommand(bank, messages, currency));
        register("pay", new PayCommand(bank, messages, currency));
        register("baltop", new TopCommand(bank, messages, currency, settings.topSize()));
        register("eco", new AdminCommand(bank, messages, currency));

        getServer().getServicesManager().register(
                Economy.class, new VaultEconomy(bank, currency), this, ServicePriority.Normal);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new BalancePlaceholders(bank, currency, getPluginMeta().getVersion()).register();
        }
    }

    @Override
    public void onDisable() {
        if (store != null) {
            store.close();
        }
    }

    private void register(String command, CommandExecutor executor) {
        Objects.requireNonNull(getCommand(command)).setExecutor(executor);
    }
}
