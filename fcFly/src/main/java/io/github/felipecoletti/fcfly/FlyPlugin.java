package io.github.felipecoletti.fcfly;

import io.github.felipecoletti.fcfly.commands.FlyCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class FlyPlugin extends JavaPlugin {
    @Override
    public void onEnable() {
        Objects.requireNonNull(getCommand("fly")).setExecutor(new FlyCommand());
    }
}
