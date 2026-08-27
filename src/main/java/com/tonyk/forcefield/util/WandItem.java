package com.tonyk.forcefield.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/**
 * Creates and identifies the "Create / Delete" rod - a copper Lightning Rod
 * by default. Right-click marks corner 1, then corner 2, each as a real
 * placed rod of the same material the tool itself is made of; once both are
 * down, right-click either rod directly to create the field and remove them
 * both. Left-click a placed rod to remove just that one instead (to
 * reposition it), or left-click anywhere else to delete the nearest field.
 * Every left/right-click while holding this tool is cancelled outright (see
 * WandListener's onBlockDamage) so it can never accidentally break a block
 * itself, but that's not needed to fix a misplaced rod anymore -
 * left-clicking it directly handles that.
 * Tagged with persistent data so it can be told apart from a plain
 * material item of the same type.
 */
public final class WandItem {

    private static final String KEY = "createdelete_rod";

    private WandItem() {
    }

    /**
     * The material both the tool itself and its two placed corner markers
     * are made of - shared so the markers always visually match whatever
     * rod the player is holding, configurable via
     * {@code create-delete-rod-material}.
     */
    public static Material markerMaterial(JavaPlugin plugin) {
        String materialName = plugin.getConfig().getString("create-delete-rod-material", "LIGHTNING_ROD");
        try {
            return Material.valueOf(materialName.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Unknown create-delete-rod-material '" + materialName + "' in config.yml, falling back to LIGHTNING_ROD");
            return Material.LIGHTNING_ROD;
        }
    }

    public static ItemStack create(JavaPlugin plugin) {
        Material material = markerMaterial(plugin);

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Create / Delete", NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Component.text("Right-click: mark corner 1, then corner 2 -", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("  each stays as a real rod you can see", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("Right-click either rod to create the field", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("Left-click a rod to remove just that one", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("Left-click elsewhere: delete nearest field", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)
        ));
        meta.getPersistentDataContainer().set(
                new NamespacedKey(plugin, KEY), PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isWand(JavaPlugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.getPersistentDataContainer().has(new NamespacedKey(plugin, KEY), PersistentDataType.BYTE);
    }

    /**
     * Clears both corner-marker rods back to air once a field's actually
     * been created from them (or once a pending selection's markers need to
     * go away for any other reason) - either location may be null, which is
     * simply skipped.
     */
    public static void clearMarkers(Location pos1, Location pos2) {
        if (pos1 != null) {
            pos1.getBlock().setType(Material.AIR, false);
        }
        if (pos2 != null) {
            pos2.getBlock().setType(Material.AIR, false);
        }
    }
}
