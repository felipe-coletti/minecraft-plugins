package io.github.felipecoletti.fcchat;

import io.github.felipecoletti.libraries.templates.Renderer;
import io.github.felipecoletti.libraries.templates.Template;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.ParsingException;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.List;
import java.util.function.UnaryOperator;

/** How a message looks in the chat. */
final class ChatFormat {
    private final Template template;

    private ChatFormat(Template template) {
        this.template = template;
    }

    /** Throws an {@link IllegalArgumentException}, saying what is wrong, when a text can't be a format. */
    static ChatFormat parse(String text) {
        ChatFormat format = new ChatFormat(Template.parse(text));
        String example = "example";
        Component shown;

        try {
            shown = format.render(placeholder -> "", Component.empty(), Component.text(example));
        } catch (ParsingException exception) {
            throw new IllegalArgumentException("has an invalid text: " + text, exception);
        }

        // Without it, nobody would see what the others write.
        if (!PlainTextComponentSerializer.plainText().serialize(shown).contains(example)) {
            throw new IllegalArgumentException("must have <message>");
        }

        return format;
    }

    List<String> placeholders() {
        return template.placeholders();
    }

    /** What players write is only text: tags in a name, a message or a value don't work. */
    Component render(UnaryOperator<String> valueOf, Component name, Component message) {
        return Renderer.render(template, valueOf, Placeholder.component("name", name),
                Placeholder.component("message", message));
    }
}
