package com.tonyk.forcefield.util;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Resource pack skin for EFF's one-row menus (field detail + beacon menu):
 * the window title becomes a glyph from a custom font that the pack draws as
 * the whole window background, followed by the field's name. Same trick as
 * the Redstone Generator skin - see gui.skin in config.yml.
 */
public final class GuiSkin {

    private GuiSkin() {
    }

    /** On when gui.skin.enabled is true and Aethieus Core sends players the resource pack. */
    public static boolean enabled(JavaPlugin plugin) {
        return plugin.getConfig().getBoolean("gui.skin.enabled", true) && AethieusCore.packActive();
    }

    /** Grey glass panes in unused slots - always without the skin, gui.filler while the skin draws its own slots. */
    public static boolean fillerEnabled(JavaPlugin plugin) {
        return !enabled(plugin) || plugin.getConfig().getBoolean("gui.filler", false);
    }

    /** The menu title: just the name without a skin, otherwise skin glyph + name on top. */
    public static Component title(JavaPlugin plugin, String name, TextColor plainColor) {
        if (!enabled(plugin)) {
            return Component.text(name, plainColor);
        }
        Key font = Key.key(plugin.getConfig().getString("gui.skin.font", "eff:gui"));
        String shift = plugin.getConfig().getString("gui.skin.shift", "");
        String glyph = plugin.getConfig().getString("gui.skin.glyph", "");
        // white so the texture isn't tinted; the shift moves the glyph to the window's left edge
        Component skin = Component.text(shift + glyph, NamedTextColor.WHITE).font(font);
        if (!plugin.getConfig().getBoolean("gui.skin.show-name", true)) {
            return Component.empty().decoration(TextDecoration.ITALIC, false).append(skin);
        }
        // after the glyph the cursor sits at the art's right edge: step back to where a normal title starts
        int back = Math.max(0, plugin.getConfig().getInt("gui.skin.name-shift", 169));
        Component step = Component.text(shiftBack(back), NamedTextColor.WHITE).font(font);
        TextColor color = TextColor.fromHexString(plugin.getConfig().getString("gui.skin.name-color", "#ffffff"));
        Component title = Component.text(name, color != null ? color : NamedTextColor.WHITE)
                .font(Key.key("minecraft:default"));
        return Component.empty().decoration(TextDecoration.ITALIC, false).append(skin).append(step).append(title);
    }

    /** Characters from the pack's space font that move the cursor back by this many pixels (\uF801 = -1 ... \uF880 = -128). */
    private static String shiftBack(int pixels) {
        StringBuilder sb = new StringBuilder();
        int[] steps = {128, 64, 32, 16, 8, 4, 2, 1};
        int left = pixels;
        for (int step : steps) {
            while (left >= step) {
                sb.append((char) ('\uF800' + step));
                left -= step;
            }
        }
        return sb.toString();
    }
}
