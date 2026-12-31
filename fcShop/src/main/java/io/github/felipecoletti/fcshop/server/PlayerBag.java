package io.github.felipecoletti.fcshop.server;

import io.github.felipecoletti.fcshop.domain.Bag;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Objects;
import java.util.stream.IntStream;

/** Some slots of the inventory of a player. */
public final class PlayerBag implements Bag {
    // The hotbar and the rest, without what the player wears nor the other hand.
    private static final int SLOTS = 36;

    private final PlayerInventory inventory;
    private final int[] slots;

    private PlayerBag(PlayerInventory inventory, int... slots) {
        this.inventory = inventory;
        this.slots = slots;
    }

    public static PlayerBag all(PlayerInventory inventory) {
        return new PlayerBag(inventory, IntStream.range(0, SLOTS).toArray());
    }

    public static PlayerBag hand(PlayerInventory inventory) {
        return new PlayerBag(inventory, inventory.getHeldItemSlot());
    }

    public static Material material(String item) {
        return Objects.requireNonNull(Material.matchMaterial(item));
    }

    @Override
    public int count(String item) {
        ItemStack plain = plain(item);
        int count = 0;

        for (int slot : slots) {
            ItemStack stack = inventory.getItem(slot);

            if (plain.isSimilar(stack)) {
                count += stack.getAmount();
            }
        }

        return count;
    }

    @Override
    public int space(String item) {
        ItemStack plain = plain(item);
        int space = 0;

        for (int slot : slots) {
            space += space(slot, plain);
        }

        return space;
    }

    @Override
    public void add(String item, int amount) {
        ItemStack plain = plain(item);
        int left = amount;

        // First where there already are some, as when a player picks them up.
        for (boolean empty : new boolean[] {false, true}) {
            for (int slot : slots) {
                ItemStack stack = inventory.getItem(slot);

                if ((stack == null || stack.isEmpty()) == empty) {
                    int added = Math.min(left, space(slot, plain));

                    if (added > 0) {
                        inventory.setItem(slot, plain.asQuantity(empty ? added : stack.getAmount() + added));
                        left -= added;
                    }
                }
            }
        }

        if (left > 0) {
            throw new IllegalStateException("No space for " + left + " of " + amount + " " + item);
        }
    }

    @Override
    public void remove(String item, int amount) {
        ItemStack plain = plain(item);
        int left = amount;

        for (int slot : slots) {
            ItemStack stack = inventory.getItem(slot);

            if (left > 0 && plain.isSimilar(stack)) {
                int removed = Math.min(left, stack.getAmount());
                int kept = stack.getAmount() - removed;
                inventory.setItem(slot, kept == 0 ? null : plain.asQuantity(kept));
                left -= removed;
            }
        }

        if (left > 0) {
            throw new IllegalStateException(left + " of " + amount + " " + item + " are missing");
        }
    }

    private int space(int slot, ItemStack plain) {
        ItemStack stack = inventory.getItem(slot);

        if (stack == null || stack.isEmpty()) {
            return plain.getMaxStackSize();
        }

        return plain.isSimilar(stack) ? Math.max(0, plain.getMaxStackSize() - stack.getAmount()) : 0;
    }

    private static ItemStack plain(String item) {
        return new ItemStack(material(item));
    }
}
