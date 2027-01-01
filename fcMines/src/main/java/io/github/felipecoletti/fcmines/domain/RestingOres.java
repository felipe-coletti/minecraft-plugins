package io.github.felipecoletti.fcmines.domain;

import io.github.felipecoletti.libraries.mines.Area;

import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The ores that were mined and when each comes back.
 *
 * <p>They come back even if their mine changes or no longer exists: they are part of what someone built.
 */
public final class RestingOres {
    private final RestStore store;
    private final Clock clock;
    private final Map<Place, Rest> rests = new HashMap<>();

    public RestingOres(RestStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
        store.load().forEach(rest -> rests.put(rest.place(), rest));
    }

    public void add(Place place, String ore, String meanwhile, Duration after) {
        put(new Rest(place, ore, meanwhile, clock.instant().plus(after)));
    }

    public List<Rest> due() {
        return rests.values().stream().filter(rest -> !clock.instant().isBefore(rest.until())).toList();
    }

    /** Makes every ore of an area due. */
    public void hurry(Area area) {
        rests.values().stream()
                .filter(rest -> area.contains(rest.place().world(), rest.place().x(), rest.place().y(),
                        rest.place().z()))
                .toList()
                .forEach(rest -> put(new Rest(rest.place(), rest.ore(), rest.meanwhile(), clock.instant())));
    }

    /** Leaves the place as it is now, for good. */
    public void forget(Place place) {
        if (rests.containsKey(place)) {
            store.delete(place);
            rests.remove(place);
        }
    }

    private void put(Rest rest) {
        store.save(rest);
        rests.put(rest.place(), rest);
    }
}
