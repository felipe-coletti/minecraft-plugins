package io.github.felipecoletti.libraries.templates;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RendererTest {
    @Test
    void findsPlaceholdersAndLeavesOtherPercentSigns() {
        assertEquals(
                new Template("<placeholder_0> (<placeholder_1>%) 5% off, 10% more", List.of("%a_b%", "%c%")),
                Template.parse("%a_b% (%c%%) 5% off, 10% more"));
    }

    @Test
    void fillsValuesInOrder() {
        assertEquals("Rank: Miner (40%)", plain("Rank: %rank% (%progress%%)",
                Map.of("%rank%", "Miner", "%progress%", "40")));
    }

    @Test
    void valuesCannotActAsTags() {
        assertEquals("<red>x</red> $1 \\", plain("%name%", Map.of("%name%", "<red>x</red> $1 \\")));
    }

    @Test
    void oldColorCodesInValuesWork() {
        assertEquals(
                Component.text("Miner", NamedTextColor.GREEN).compact(),
                render("%rank%", Map.of("%rank%", "§aMiner")).compact());
        assertEquals(
                MiniMessage.miniMessage().deserialize("<#12ab34>Miner").compact(),
                render("%rank%", Map.of("%rank%", "§x§1§2§a§b§3§4Miner")).compact());
    }

    private static String plain(String text, Map<String, String> values) {
        return PlainTextComponentSerializer.plainText().serialize(render(text, values));
    }

    private static Component render(String text, Map<String, String> values) {
        return Renderer.render(Template.parse(text), values::get);
    }
}
