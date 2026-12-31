package io.github.felipecoletti.fcmines.domain;

/** A place where players break blocks that come back. */
public sealed interface Mine permits ClassicMine, NaturalMine {
    String name();

    Area area();

    Arrival arrival();
}
