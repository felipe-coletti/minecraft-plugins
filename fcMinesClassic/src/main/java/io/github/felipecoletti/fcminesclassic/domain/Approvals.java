package io.github.felipecoletti.fcminesclassic.domain;

import io.github.felipecoletti.libraries.places.Area;


/** Remembers the areas that the staff accepted to lose whatever is in them. */
public interface Approvals {
    boolean isApproved(String mine, Area area);

    /** Replaces the area approved before for the same mine. */
    void approve(String mine, Area area);
}
