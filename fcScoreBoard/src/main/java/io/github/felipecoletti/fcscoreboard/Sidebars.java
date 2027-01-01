package io.github.felipecoletti.fcscoreboard;

import io.github.felipecoletti.libraries.templates.Renderer;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/** The sidebars of everyone online. Each run updates them and gives one to who doesn't have it yet. */
final class Sidebars implements Listener, Runnable {
    private final Server server;
    private final Settings settings;
    private final Function<Player, Panel> newPanel;
    private final BiFunction<Player, String, String> valueOf;
    private final Map<UUID, Sidebar> sidebars = new HashMap<>();

    /** {@code valueOf} takes a player and a placeholder and returns its value for that player. */
    Sidebars(Server server, Settings settings, Function<Player, Panel> newPanel,
             BiFunction<Player, String, String> valueOf) {
        this.server = server;
        this.settings = settings;
        this.newPanel = newPanel;
        this.valueOf = valueOf;
    }

    @Override
    public void run() {
        server.getOnlinePlayers().forEach(this::update);
    }

    private void update(Player player) {
        UnaryOperator<String> values = placeholder -> valueOf.apply(player, placeholder);
        Component title = Renderer.render(settings.title(), values);
        List<Component> lines = settings.lines().stream().map(line -> Renderer.render(line, values)).toList();

        sidebars.computeIfAbsent(player.getUniqueId(), id -> new Sidebar(newPanel.apply(player)))
                .update(title, lines);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sidebars.remove(event.getPlayer().getUniqueId());
    }
}
