package io.github.felipecoletti.fcskyblock;

import io.github.felipecoletti.fcskyblock.domain.Growth;
import io.github.felipecoletti.fcskyblock.domain.Rules;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

/** What {@code config.yml} says, already validated. */
public record Settings(String world, Rules rules, List<ItemStack> chest) {
    private static final int CHEST_SLOTS = 27;

    public Settings {
        chest = List.copyOf(chest);

        if (!world.matches("[a-z0-9_-]+")) {
            throw new IllegalArgumentException("world can have only lowercase letters, digits, _ and -: " + world);
        }

        if (chest.size() > CHEST_SLOTS) {
            throw new IllegalArgumentException("chest can't have more than " + CHEST_SLOTS + " items");
        }
    }

    /** Throws {@link IllegalArgumentException}, naming the option, when one is invalid. */
    public static Settings read(ConfigurationSection config) {
        if (config.isSet("radius")) {
            throw new IllegalArgumentException("radius is no longer an option, islands are measured in chunks. "
                    + "Replace it with chunks.start, where 13 covers a radius of 100");
        }

        Growth growth = new Growth(
                whole(config, "chunks.start"),
                whole(config, "chunks.max"),
                money(config, "chunks.price"),
                money(config, "chunks.price-increase"));
        Rules rules = new Rules(
                growth,
                config.getInt("max-members"),
                Duration.ofHours(config.getInt("hours-between-islands", -1)));
        ConfigurationSection chest = config.getConfigurationSection("chest");

        return new Settings(config.getString("world", ""), rules, chest == null
                ? List.of()
                : chest.getKeys(false).stream().map(name -> item(name, chest.getInt(name))).toList());
    }

    private static int whole(ConfigurationSection config, String option) {
        if (!config.isInt(option)) {
            throw new IllegalArgumentException(option + " must be a whole number");
        }

        return config.getInt(option);
    }

    private static BigDecimal money(ConfigurationSection config, String option) {
        if (!(config.get(option) instanceof Number amount) || !Double.isFinite(amount.doubleValue())) {
            throw new IllegalArgumentException(option + " must be a number");
        }

        return BigDecimal.valueOf(amount.doubleValue());
    }

    private static ItemStack item(String name, int amount) {
        Material material = Material.matchMaterial(name);

        if (material == null || !material.isItem() || material.isAir()) {
            throw new IllegalArgumentException("chest has an unknown item: " + name);
        }

        if (amount < 1 || amount > 64) {
            throw new IllegalArgumentException("chest must have from 1 to 64 of " + name);
        }

        return new ItemStack(material, amount);
    }
}
