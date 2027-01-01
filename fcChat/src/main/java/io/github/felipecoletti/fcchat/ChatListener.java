package io.github.felipecoletti.fcchat;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;

/** Gives the format to each message. Who receives it and whether it is sent are up to other plugins. */
final class ChatListener implements Listener {
    private static final int LONGEST_WAIT_SECONDS = 2;

    private final ChatFormat format;
    private final BiFunction<Player, String, String> valueOf;
    private final Executor mainThread;

    /** {@code valueOf} takes a player and a placeholder and returns its value for that player. */
    ChatListener(ChatFormat format, BiFunction<Player, String, String> valueOf, Executor mainThread) {
        this.format = format;
        this.valueOf = valueOf;
        this.mainThread = mainThread;
    }

    // Early, so a plugin that has its own format for some messages wins.
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        // A message that a plugin makes a player send comes on the main thread, which can't wait for itself.
        Map<String, String> values = event.isAsynchronous() ? valuesFromMainThread(player) : values(player);

        // Without an answer, the message goes as the game would show it: better than holding the chat.
        if (values != null) {
            event.renderer(ChatRenderer.viewerUnaware((source, name, message) ->
                    format.render(values::get, name, message)));
        }
    }

    /** Placeholders of other plugins may read the world, which only the main thread can. Null when it takes long. */
    private Map<String, String> valuesFromMainThread(Player player) {
        if (format.placeholders().isEmpty()) {
            return Map.of();
        }

        return CompletableFuture.supplyAsync(() -> values(player), mainThread)
                .completeOnTimeout(null, LONGEST_WAIT_SECONDS, TimeUnit.SECONDS)
                .join();
    }

    private Map<String, String> values(Player player) {
        Map<String, String> values = new HashMap<>();
        format.placeholders().forEach(placeholder -> values.put(placeholder, valueOf.apply(player, placeholder)));

        return values;
    }
}
