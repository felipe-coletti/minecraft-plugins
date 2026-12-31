package io.github.felipecoletti.fcrankup;

import net.milkbowl.vault.permission.Permission;

import java.util.HashSet;
import java.util.Set;

/** A permission plugin with groups, as Vault sees it, for one player. */
@SuppressWarnings("deprecation") // Vault still requires the methods that take a name.
final class FakePermission extends Permission {
    final Set<String> held = new HashSet<>();
    boolean hasGroups = true;
    boolean broken;

    @Override
    public String getName() {
        return "FakePermission";
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public boolean hasSuperPermsCompat() {
        return true;
    }

    @Override
    public boolean hasGroupSupport() {
        return hasGroups;
    }

    @Override
    public String[] getGroups() {
        return new String[] {"Miner", "knight"};
    }

    @Override
    public boolean playerInGroup(String world, String player, String group) {
        return held.contains(group);
    }

    @Override
    public boolean playerAddGroup(String world, String player, String group) {
        if (broken) {
            throw new IllegalStateException("broken on purpose");
        }

        // A world here would give the rank in that world only.
        return world == null && held.add(group);
    }

    @Override
    public boolean playerRemoveGroup(String world, String player, String group) {
        return world == null && held.remove(group);
    }

    @Override
    public String[] getPlayerGroups(String world, String player) {
        return held.toArray(String[]::new);
    }

    @Override
    public String getPrimaryGroup(String world, String player) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean playerHas(String world, String player, String permission) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean playerAdd(String world, String player, String permission) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean playerRemove(String world, String player, String permission) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean groupHas(String world, String group, String permission) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean groupAdd(String world, String group, String permission) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean groupRemove(String world, String group, String permission) {
        throw new UnsupportedOperationException();
    }
}
