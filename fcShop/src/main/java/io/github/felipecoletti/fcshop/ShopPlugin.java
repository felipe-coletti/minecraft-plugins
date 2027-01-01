package io.github.felipecoletti.fcshop;

import io.github.felipecoletti.fcshop.domain.Loopholes;
import io.github.felipecoletti.fcshop.domain.Prices;
import io.github.felipecoletti.fcshop.domain.Shop;
import io.github.felipecoletti.fcshop.server.Multipliers;
import io.github.felipecoletti.fcshop.server.ServerRecipes;
import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.money.Money;
import org.bukkit.command.CommandExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Puts the parts together. */
public class ShopPlugin extends JavaPlugin implements Listener {
    private static final String PRICES = "prices.yml";

    private Shop shop;
    private Money money;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!Files.exists(pricesFile())) {
            saveResource(PRICES, false);
        }

        try {
            shop = new Shop(readPrices());
        } catch (IOException | IllegalArgumentException exception) {
            disable(PRICES + ": " + exception.getMessage());
            return;
        }

        money = new Money(getServer().getServicesManager(), getLogger());
        ConfigurationSection texts = Objects.requireNonNull(getConfig().getConfigurationSection("messages"));
        Messages messages = new Messages(texts);
        Trades trades = new Trades(shop, money, messages);

        register("shop", new ShopCommand(getServer(), trades, this::reloadPrices, messages));
        register("sell", new SellCommand(trades, messages));
        getServer().getPluginManager().registerEvents(new MenuListener(), this);
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        MenuListener.closeAll(getServer().getOnlinePlayers());
    }

    /** Only now, because an economy may start after this plugin and other plugins may add recipes. */
    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        if (money.isMissing()) {
            disable("no economy plugin is registered in Vault");
        } else {
            warnOfLoopholes();
        }
    }

    private Path pricesFile() {
        return getDataFolder().toPath().resolve(PRICES);
    }

    private Prices readPrices() throws IOException {
        Prices prices = PricesFile.parse(Files.readString(pricesFile()));
        Multipliers.declare(getServer().getPluginManager(), prices.multipliers().keySet());

        return prices;
    }

    /** Keeps the prices as they were when something is wrong with the file, and says what. */
    private Optional<String> reloadPrices() {
        try {
            shop.replacePrices(readPrices());
        } catch (IOException | IllegalArgumentException exception) {
            return Optional.of(String.valueOf(exception.getMessage()));
        }

        MenuListener.closeAll(getServer().getOnlinePlayers());
        warnOfLoopholes();

        return Optional.empty();
    }

    private void warnOfLoopholes() {
        List<String> items = Loopholes.find(shop.prices(), ServerRecipes.read(getServer()));

        if (!items.isEmpty()) {
            getLogger().warning("Players can make money without end: buy the ingredients of these items, make them and "
                    + "sell them for more. Raise the price of the ingredients or lower theirs: "
                    + String.join(", ", items));
        }
    }

    private void disable(String reason) {
        getLogger().severe(reason);
        getServer().getPluginManager().disablePlugin(this);
    }

    private void register(String command, CommandExecutor executor) {
        Objects.requireNonNull(getCommand(command)).setExecutor(executor);
    }
}
