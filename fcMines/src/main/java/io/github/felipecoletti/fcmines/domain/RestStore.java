package io.github.felipecoletti.fcmines.domain;

import java.util.List;

/** Keeps the ores to bring back. A change is kept by the time its method returns. */
public interface RestStore {
    List<Rest> load();

    /** Replaces what was kept for the same place. */
    void save(Rest rest);

    void delete(Place place);
}
