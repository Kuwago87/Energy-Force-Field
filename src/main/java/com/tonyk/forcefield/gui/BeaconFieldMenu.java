package com.tonyk.forcefield.gui;

import com.tonyk.forcefield.manager.FieldManager;
import com.tonyk.forcefield.model.ForceFieldZone;
import com.tonyk.forcefield.util.GuiSkin;
import com.tonyk.forcefield.util.LimitBypass;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Builds one beacon's own control GUI: a lever to raise/lower just its own
 * bubble (independent of every other beacon it might be merged with), three
 * amethyst-growth-tier buttons to set its radius (small, medium, large -
 * each configurable in config.yml), and a barrier to delete just this
 * beacon's own bubble. Changing size applies live if this beacon is already
 * raised - the shell transitions straight to the new size without ever
 * needing to be manually turned back on. None of this ever touches a merged
 * neighbor's own state. A beacon placed underwater has its own radius
 * capped (every size button clamps down to it) and drains the water out of
 * its interior while raised, refilling it once lowered.
 */
public final class BeaconFieldMenu {

    public static final int SIZE = 9;
    public static final int ON_OFF_SLOT = 1;
    public static final int SMALL_SLOT = 3;
    public static final int MEDIUM_SLOT = 4;
    public static final int LARGE_SLOT = 5;
    public static final int DELETE_SLOT = 7;

    private BeaconFieldMenu() {
    }

    public static Inventory create(JavaPlugin plugin, FieldManager fields, UUID zoneId, Location beaconLocation) {
        return create(plugin, fields, zoneId, beaconLocation, null);
    }

    /** Same, for this viewer: an op using /eff bypass sees the full sizes on an underwater beacon. */
    public static Inventory create(JavaPlugin plugin, FieldManager fields, UUID zoneId, Location beaconLocation, Player viewer) {
        boolean uncapped = viewer != null && LimitBypass.isOn(plugin, viewer);
        ForceFieldZone zone = fields.getZoneById(zoneId);
        ForceFieldZone.SphereComponent component = zone != null
                ? zone.findComponentAt(beaconLocation.getBlockX(), beaconLocation.getBlockY(), beaconLocation.getBlockZ())
                : null;
        BeaconFieldHolder holder = new BeaconFieldHolder(zoneId, beaconLocation);
        String title = zone != null ? zone.getName() : "Force Field Generator";

        Inventory inventory = Bukkit.createInventory(holder, SIZE, GuiSkin.title(plugin, title, NamedTextColor.AQUA));
        holder.setInventory(inventory);

        if (GuiSkin.fillerEnabled(plugin)) {
            ItemStack filler = fillerPane();
            for (int slot = 0; slot < SIZE; slot++) {
                inventory.setItem(slot, filler);
            }
        }
        // slot 0: the generator powering / wired to this beacon (only while the RedstoneGenerator link is on)
        List<Map<String, Object>> generators = zone != null && component != null ? fields.generatorInfo(zone, component) : null;
        if (generators != null) {
            inventory.setItem(GeneratorInfoIcon.SLOT, GeneratorInfoIcon.create(generators));
        }

        boolean underwater = component != null && component.isUnderwater() && !uncapped;
        int cap = fields.underwaterMaxRadius();
        int small = radiusConfig(plugin, "beacon-field-radius-small", 50);
        int medium = radiusConfig(plugin, "beacon-field-radius-medium", 150);
        int large = radiusConfig(plugin, "beacon-field-radius-large", 250);
        if (underwater) {
            small = Math.min(small, cap);
            medium = Math.min(medium, cap);
            large = Math.min(large, cap);
        }
        int otherBeacons = zone != null ? zone.getSphereComponents().size() - 1 : 0;

        inventory.setItem(ON_OFF_SLOT, onOffIcon(component, otherBeacons));
        inventory.setItem(SMALL_SLOT, radiusIcon("Small", Material.SMALL_AMETHYST_BUD, component, small, underwater));
        inventory.setItem(MEDIUM_SLOT, radiusIcon("Medium", Material.MEDIUM_AMETHYST_BUD, component, medium, underwater));
        inventory.setItem(LARGE_SLOT, radiusIcon("Large", Material.LARGE_AMETHYST_BUD, component, large, underwater));
        inventory.setItem(DELETE_SLOT, deleteIcon(otherBeacons > 0));

        return inventory;
    }

    private static int radiusConfig(JavaPlugin plugin, String key, int def) {
        return Math.max(1, plugin.getConfig().getInt(key, def));
    }

    private static ItemStack onOffIcon(ForceFieldZone.SphereComponent component, int otherBeacons) {
        ItemStack item = new ItemStack(Material.LEVER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("On / Off", NamedTextColor.LIGHT_PURPLE).decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        if (component != null) {
            lore.add(Component.text("Currently: ", NamedTextColor.GRAY)
                    .append(Component.text(component.isEnabled() ? "RAISED" : "lowered",
                            component.isEnabled() ? NamedTextColor.DARK_GREEN : NamedTextColor.GRAY))
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Radius: " + component.getRadius() + " blocks", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            if (component.isUnderwater()) {
                lore.add(Component.text("Underwater - drains its interior while", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
                lore.add(Component.text("raised, refills it when lowered", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
            }
            if (otherBeacons > 0) {
                lore.add(Component.text("Merged with " + otherBeacons + " other beacon(s)", NamedTextColor.LIGHT_PURPLE)
                        .decoration(TextDecoration.ITALIC, false));
                lore.add(Component.text("This lever controls only this beacon -", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false));
                lore.add(Component.text("the other one keeps its own state", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false));
            }
            lore.add(Component.empty());
        }
        lore.add(Component.text("Click to toggle", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);

        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack radiusIcon(String label, Material material, ForceFieldZone.SphereComponent component, int radius, boolean underwater) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        boolean current = component != null && component.getRadius() == radius;
        meta.displayName(Component.text(label + " (" + radius + " blocks)",
                        current ? NamedTextColor.GREEN : NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        if (current) {
            lore.add(Component.text("Current size", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
        }
        lore.add(Component.text("Click to set this beacon's own bubble to this size", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("(applies live if it's already raised - no need to", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("turn it back on - a merged neighbor is left alone)", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false));
        if (underwater) {
            lore.add(Component.text("Capped underwater - drains its own", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("interior, so it stays cheap to process", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lore);

        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack deleteIcon(boolean partOfMerge) {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Delete", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        if (partOfMerge) {
            meta.lore(List.of(
                    Component.text("Click to remove just this beacon's own", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.text("bubble and break this beacon - the rest", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.text("of the merged field stays up", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)
            ));
        } else {
            meta.lore(List.of(
                    Component.text("Click to permanently delete this field", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.text("and break this beacon", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)
            ));
        }
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack fillerPane() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.empty().decoration(TextDecoration.ITALIC, false));
        item.setItemMeta(meta);
        return item;
    }
}
