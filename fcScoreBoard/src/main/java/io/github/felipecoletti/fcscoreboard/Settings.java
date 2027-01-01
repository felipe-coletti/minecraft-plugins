package io.github.felipecoletti.fcscoreboard;

import io.github.felipecoletti.libraries.templates.Renderer;
import io.github.felipecoletti.libraries.templates.Template;
import net.kyori.adventure.text.minimessage.ParsingException;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

/** What {@code config.yml} says, already validated. */
public record Settings(int updateInterval, Template title, List<Template> lines) {
    /** The game shows no more than this. */
    private static final int MAX_LINES = 15;

    public Settings {
        lines = List.copyOf(lines);

        if (updateInterval < 1) {
            throw new IllegalArgumentException("update-interval must be a whole number above zero");
        }

        if (lines.isEmpty() || lines.size() > MAX_LINES) {
            throw new IllegalArgumentException("lines must have from 1 to " + MAX_LINES + " lines");
        }
    }

    /** Throws {@link IllegalArgumentException}, naming the option, when one is invalid. */
    public static Settings read(ConfigurationSection config) {
        return new Settings(
                config.getInt("update-interval"),
                template("title", config.getString("title", "")),
                config.getStringList("lines").stream().map(line -> template("lines", line)).toList());
    }

    private static Template template(String option, String text) {
        Template template = Template.parse(text);

        try {
            Renderer.render(template, placeholder -> "");
        } catch (ParsingException exception) {
            throw new IllegalArgumentException(option + " has an invalid text: " + text, exception);
        }

        return template;
    }
}
