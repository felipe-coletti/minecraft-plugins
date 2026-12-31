package io.github.felipecoletti.libraries.yaml;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads files that the server's owner writes, where a mistake must not pass unnoticed: every method throws an
 * {@link IllegalArgumentException} that says what is wrong and where.
 *
 * <p>The server's own configuration class would keep only the last of two entries with the same name, fill what is
 * missing with the defaults of the plugin and ignore a name written wrong.
 */
public final class StrictYaml {
    private StrictYaml() {
    }

    /** The entries of a file, in order. */
    public static Map<?, ?> read(String text) {
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);

        try {
            return map(new Yaml(new SafeConstructor(options)).load(text), "the file");
        } catch (YAMLException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    /** Entries with any name. None when there is nothing. */
    public static Map<?, ?> map(Object content, String place) {
        return switch (content) {
            case null -> Map.of();
            case Map<?, ?> map -> map;
            default -> throw new IllegalArgumentException(place + " is not written as in the example");
        };
    }

    /** Entries with only these names. None when there is nothing. */
    public static Map<?, ?> map(Object content, String place, Set<String> names) {
        Map<?, ?> map = map(content, place);

        for (Object name : map.keySet()) {
            if (!names.contains(String.valueOf(name))) {
                throw new IllegalArgumentException(place + " has \"" + name + "\", which is none of "
                        + String.join(", ", names.stream().sorted().toList()));
            }
        }

        return map;
    }

    /** Pieces of text. None when there is nothing. */
    public static List<String> texts(Object content, String place) {
        return switch (content) {
            case null -> List.of();
            case List<?> list when list.stream().allMatch(String.class::isInstance) ->
                    list.stream().map(String.class::cast).toList();
            default -> throw new IllegalArgumentException(place + " has something that should be a list of names");
        };
    }
}
