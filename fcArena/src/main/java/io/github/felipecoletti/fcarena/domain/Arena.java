package io.github.felipecoletti.fcarena.domain;

import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.places.Place;

import java.util.Optional;

/**
 * An area where players can hurt each other.
 *
 * @param guestArrival where who was invited arrives. Only an arena by invitation has it
 */
public record Arena(String name, Area area, Place arrival, Optional<Place> guestArrival) {
    public boolean byInvitation() {
        return guestArrival.isPresent();
    }
}
