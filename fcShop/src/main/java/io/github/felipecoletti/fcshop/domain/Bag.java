package io.github.felipecoletti.fcshop.domain;

/** Where the items of a player are. Only plain items count: one with a name or an enchantment is worth more. */
public interface Bag {
    int count(String item);

    /** How many more of the item fit. */
    int space(String item);

    void add(String item, int amount);

    void remove(String item, int amount);
}
