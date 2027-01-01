package io.github.felipecoletti.libraries.templates;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.List;
import java.util.function.UnaryOperator;

/** Turns templates into what players see. */
public final class Renderer {
    // Plugins color the values of their placeholders with the old § codes, hexadecimal ones included.
    private static final LegacyComponentSerializer VALUES = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private Renderer() {
    }

    /** Fills a template. {@code valueOf} takes a placeholder and returns its value; {@code tags} are its other tags. */
    public static Component render(Template template, UnaryOperator<String> valueOf, TagResolver... tags) {
        List<String> placeholders = template.placeholders();
        TagResolver.Builder values = TagResolver.builder().resolvers(tags);

        for (int index = 0; index < placeholders.size(); index++) {
            Component value = VALUES.deserialize(valueOf.apply(placeholders.get(index)));
            values.resolver(Placeholder.component(Template.tag(index), value));
        }

        return MiniMessage.miniMessage().deserialize(template.text(), values.build());
    }
}
