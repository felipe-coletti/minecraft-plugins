package io.github.felipecoletti.fcskyblock.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Where islands are kept. A method that returns has already written what it was given. */
public interface IslandStore {
    List<Island> load();

    /** Creates an island under a number never used before and records when. */
    Island create(UUID owner, Instant when);

    /** When the player last created an island, even if it was abandoned since. */
    Optional<Instant> lastCreation(UUID player);

    void addMember(long island, UUID player);

    void removeMember(UUID player);

    void addPlot(long island, Plot plot);

    /** Opens an island to visits or closes it. New ones are open. */
    void setOpen(long island, boolean open);

    void delete(long island);

    /** Deletes an island that could not be built, as if its owner had never created it. */
    void undoCreation(Island island);
}
