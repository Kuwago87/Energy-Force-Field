package com.tonyk.forcefield.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The amethyst cluster in the first slot of EFF's menus while the
 * RedstoneGenerator link is active: shows the generator powering (or wired
 * to) this field - number, running state, fuel left, location, and whether
 * a switch controls it. Display only; clicking it does nothing.
 */
public final class GeneratorInfoIcon {

    public static final int SLOT = 0;

    private GeneratorInfoIcon() {
    }

    /** generators = FieldManager#generatorInfo (wired first); empty = no power source. */
    public static ItemStack create(List<Map<String, Object>> generators) {
        ItemStack item = new ItemStack(Material.AMETHYST_CLUSTER);
        ItemMeta meta = item.getItemMeta();
        List<Component> lore = new ArrayList<>();

        if (generators.isEmpty()) {
            meta.displayName(text("No Power Source", NamedTextColor.RED));
            lore.add(text("No Redstone Generator powers this field.", NamedTextColor.GRAY));
            lore.add(text("Place one so its zone reaches the field", NamedTextColor.GRAY));
            lore.add(text("and fuel it with amethyst to raise it.", NamedTextColor.GRAY));
            meta.lore(lore);
            item.setItemMeta(meta);
            return item;
        }

        Map<String, Object> g = generators.get(0);
        boolean active = bool(g, "active");
        int fuel = num(g, "fuelSeconds");
        meta.displayName(text("Redstone Generator #" + num(g, "id"), NamedTextColor.LIGHT_PURPLE));

        Component status;
        if (active && fuel > 0) {
            status = Component.text("RUNNING", NamedTextColor.GREEN);
        } else if (fuel <= 0) {
            status = Component.text("OUT OF FUEL", NamedTextColor.RED);
        } else {
            status = Component.text("OFF", NamedTextColor.GRAY);
        }
        lore.add(text("Status: ", NamedTextColor.GRAY).append(status));
        if (g.get("load") instanceof Number load) {
            // RedstoneGenerator with the energy system: energy left, load and time at that load
            lore.add(text("Energy: ", NamedTextColor.GRAY).append(Component.text(String.valueOf(fuel),
                    fuel > 0 ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.RED)));
            if (active && load.doubleValue() > 0) {
                lore.add(text(String.format("Load: %.2f energy/s", load.doubleValue()), NamedTextColor.GRAY));
            }
            int left = g.get("secondsLeft") instanceof Number n ? n.intValue() : -1;
            if (left >= 0) {
                lore.add(text("Time left: ", NamedTextColor.GRAY).append(Component.text(duration(left),
                        NamedTextColor.LIGHT_PURPLE)));
            }
        } else {
            lore.add(text("Fuel left: ", NamedTextColor.GRAY).append(Component.text(duration(fuel),
                    fuel > 0 ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.RED)));
        }
        lore.add(text("Location: " + num(g, "x") + ", " + num(g, "y") + ", " + num(g, "z"), NamedTextColor.GRAY));
        lore.add(text("Zone radius: " + num(g, "radius") + " blocks", NamedTextColor.GRAY));
        lore.add(Component.empty().decoration(TextDecoration.ITALIC, false));

        if (bool(g, "linked")) {
            int controls = num(g, "controls");
            lore.add(text("Wired to this field", NamedTextColor.AQUA));
            if (controls > 0) {
                boolean on = bool(g, "switchOn");
                lore.add(text("Switch: ", NamedTextColor.GRAY).append(Component.text(on ? "ON" : "OFF",
                        on ? NamedTextColor.GREEN : NamedTextColor.GRAY))
                        .append(Component.text(" (" + controls + " control" + (controls == 1 ? "" : "s") + ")", NamedTextColor.DARK_GRAY)));
            } else {
                lore.add(text("No switch - runs with the generator", NamedTextColor.GRAY));
            }
        } else {
            lore.add(text("Powers this field (its zone covers it)", NamedTextColor.AQUA));
        }

        if (generators.size() > 1) {
            int more = generators.size() - 1;
            lore.add(text("+" + more + " more generator" + (more == 1 ? "" : "s") + " in range", NamedTextColor.DARK_GRAY));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static Component text(String s, TextColor color) {
        return Component.text(s, color).decoration(TextDecoration.ITALIC, false);
    }

    private static int num(Map<String, Object> m, String key) {
        return m.get(key) instanceof Number n ? n.intValue() : 0;
    }

    private static boolean bool(Map<String, Object> m, String key) {
        return m.get(key) instanceof Boolean b && b;
    }

    private static String duration(int seconds) {
        if (seconds <= 0) {
            return "empty";
        }
        int h = seconds / 3600;
        int m = (seconds % 3600) / 60;
        int s = seconds % 60;
        if (h > 0) {
            return h + "h " + m + "m";
        }
        return m > 0 ? m + "m " + s + "s" : s + "s";
    }
}
