package io.github.felipecoletti.fcskyblock;

import io.github.felipecoletti.fcskyblock.domain.Cell;
import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.Islands;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** Builds new islands and takes back the ones that could not be built, so nobody is left with an empty place. */
final class Creation {
    private final Islands islands;
    private final Function<Cell, CompletableFuture<Void>> builder;
    private final List<Island> unfinished = new ArrayList<>();

    /** {@code builder} builds an island in its cell and completes in the server's main thread. */
    Creation(Islands islands, Function<Cell, CompletableFuture<Void>> builder) {
        this.islands = islands;
        this.builder = builder;
    }

    CompletableFuture<Void> build(Island island) {
        unfinished.add(island);

        return builder.apply(island.cell()).whenComplete((built, failure) -> {
            unfinished.remove(island);

            if (failure != null) {
                undo(island);
            }
        });
    }

    /** For when the server stops: what is unfinished would never be built. */
    void undoUnfinished() {
        unfinished.forEach(this::undo);
        unfinished.clear();
    }

    // Its owner may have abandoned it meanwhile.
    private void undo(Island island) {
        islands.of(island.owner())
                .filter(current -> current.number() == island.number())
                .ifPresent(islands::undoCreation);
    }
}
