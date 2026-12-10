package com.tonyk.forcefield.util;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * "/eff bypass" (ops only): lets that player place Force Field Generators
 * past beacon-field-max-per-player. Stored on the player, so it stays on
 * through relogs and restarts until they run the command again - and it only
 * counts while they're still an op.
 */
public final class LimitBypass {

    private LimitBypass() {
    }

    private static NamespacedKey key(JavaPlugin plugin) {
        return new NamespacedKey(plugin, "generator_limit_bypass");
    }

    public static boolean isOn(JavaPlugin plugin, Player player) {
        return player.isOp() && player.getPersistentDataContainer().has(key(plugin), PersistentDataType.BYTE);
    }

    /** Flips the bypass and returns the new state. */
    public static boolean toggle(JavaPlugin plugin, Player player) {
        if (player.getPersistentDataContainer().has(key(plugin), PersistentDataType.BYTE)) {
            player.getPersistentDataContainer().remove(key(plugin));
            return false;
        }
        player.getPersistentDataContainer().set(key(plugin), PersistentDataType.BYTE, (byte) 1);
        return true;
    }
}
