package io.github.felipecoletti.fcmines.domain;

/** Remembers the areas that the staff accepted to lose whatever is in them. */
public interface Approvals {
    boolean isApproved(String mine, Area area);

    /** Replaces the area approved before for the same mine. */
    void approve(String mine, Area area);
}
