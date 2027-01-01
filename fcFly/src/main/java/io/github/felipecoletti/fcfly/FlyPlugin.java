package io.github.felipecoletti.fcfly;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

/** Puts the parts together. */
public class FlyPlugin extends JavaPlugin {
    @Override
    public void onEnable() {
        saveDefaultConfig();
        Objects.requireNonNull(getCommand("fly")).setExecutor(new FlyCommand(getConfig()));
    }
}
