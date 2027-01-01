package io.github.felipecoletti.fcarena;

import io.github.felipecoletti.fcarena.domain.Arena;
import io.github.felipecoletti.fcarena.domain.Arenas;
import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.places.Coordinates;
import io.github.felipecoletti.libraries.places.Place;
import io.github.felipecoletti.libraries.yaml.StrictYaml;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/** Reads {@code arenas.yml}. */
final class ArenaFile {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]+");
    private static final String GUEST_ARRIVAL = "guest-arrival";
    private static final Set<String> OPTIONS = Set.of("world", "from", "to", "arrival", GUEST_ARRIVAL);

    private ArenaFile() {
    }

    /** Throws an {@link IllegalArgumentException} that says what is wrong with the text. */
    static Arenas parse(String text) {
        List<Arena> arenas = new ArrayList<>();
        StrictYaml.read(text).forEach((name, content) -> arenas.add(arena(String.valueOf(name), content)));

        return new Arenas(arenas);
    }

    private static Arena arena(String name, Object content) {
        if (!NAME.matcher(name).matches() || ArenaCommand.ACTIONS.contains(name)) {
            throw new IllegalArgumentException("the arena " + name + " needs a name with only a to z, 0 to 9, _ and "
                    + "-, other than " + String.join(", ", ArenaCommand.ACTIONS));
        }

        Map<?, ?> options = StrictYaml.map(content, name, OPTIONS);
        Area area = Coordinates.area(options, name);
        Place arrival = Coordinates.place(options.get("arrival"), area.world(), name + ", arrival");

        if (!options.containsKey(GUEST_ARRIVAL)) {
            return new Arena(name, area, arrival, Optional.empty());
        }

        Place guest = Coordinates.place(options.get(GUEST_ARRIVAL), area.world(), name + ", " + GUEST_ARRIVAL);

        // Who is out of the area loses the match, which would then end as soon as it starts.
        if (isOut(area, arrival) || isOut(area, guest)) {
            throw new IllegalArgumentException(name + " is by invitation, so arrival and " + GUEST_ARRIVAL
                    + " must be inside it");
        }

        return new Arena(name, area, arrival, Optional.of(guest));
    }

    private static boolean isOut(Area area, Place place) {
        return !area.contains(place.world(), (int) Math.floor(place.x()), (int) Math.floor(place.y()),
                (int) Math.floor(place.z()));
    }
}
