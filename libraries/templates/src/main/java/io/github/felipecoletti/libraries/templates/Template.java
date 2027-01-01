package io.github.felipecoletti.libraries.templates;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A text with placeholders.
 *
 * @param text the MiniMessage text, with the tag {@code <placeholder_0>} where the first placeholder was, and so on
 * @param placeholders the placeholders, such as {@code %fcrankup_rank%}, in the order of their tags
 */
public record Template(String text, List<String> placeholders) {
    private static final Pattern PLACEHOLDER = Pattern.compile("%[^%\\s]+%");

    public Template {
        placeholders = List.copyOf(placeholders);
    }

    /** Separates the placeholders of a text, so their values can never act as tags of it. */
    public static Template parse(String text) {
        List<String> placeholders = new ArrayList<>();
        Matcher matcher = PLACEHOLDER.matcher(text);
        String tagged = matcher.replaceAll(match -> {
            placeholders.add(match.group());
            return "<" + tag(placeholders.size() - 1) + ">";
        });

        return new Template(tagged, placeholders);
    }

    static String tag(int index) {
        return "placeholder_" + index;
    }
}
