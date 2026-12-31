package io.github.felipecoletti.fcrankup.domain;

/** The permission groups of one player. A change returns whether it was confirmed. */
public interface Groups {
    boolean contains(String group);

    boolean add(String group);

    boolean remove(String group);
}
