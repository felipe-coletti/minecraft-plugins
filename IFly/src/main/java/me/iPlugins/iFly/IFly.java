package me.iPlugins.iFly;

import me.iPlugins.iFly.commands.FlyCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class IFly extends JavaPlugin {
    @Override
    public void onEnable() {
        Objects.requireNonNull(getCommand("fly")).setExecutor(new FlyCommand());
    }
}
