package com.tonyk.forcefield.util;

import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * Optional (soft-dependency) link to the RedstoneGenerator plugin. When that
 * plugin is installed and {@code redstone-generator.enabled} is true in
 * config.yml, every field needs a running generator (switched on, with fuel)
 * whose zone covers it - otherwise it can't be raised, and a raised field
 * drops as soon as its generator stops.
 *
 * <p>RedstoneGenerator is looked up by reflection rather than compiled
 * against, so EFF still builds and runs normally without it.</p>
 */
public final class GeneratorPowerHook {

    public static final String PLUGIN_NAME = "RedstoneGenerator";

    private final JavaPlugin plugin;
    private Plugin generatorPlugin;
    private Method powersArea;
    private Method setExternalState;
    private Method describeGenerators;
    private boolean warned;

    // Force field lecterns/beacons offered to RedstoneGenerator as linkable contraptions
    private Predicate<Block> linkTarget;
    private BiPredicate<Player, Block> mayLink;
    private BiConsumer<Block, Boolean> applyLink;
    // raised fields' power draw, reported to RedstoneGenerator once a second
    private Supplier<java.util.List<java.util.Map<String, Object>>> loadSource;

    /** Set before the first {@link #isActive()} call; handed to RedstoneGenerator when the hook connects. */
    public void setLoadSource(Supplier<java.util.List<java.util.Map<String, Object>>> loadSource) {
        this.loadSource = loadSource;
    }

    /** Set before the first {@link #isActive()} call; handed to RedstoneGenerator when the hook connects. */
    public void setLinkTargets(Predicate<Block> linkTarget, BiPredicate<Player, Block> mayLink, BiConsumer<Block, Boolean> applyLink) {
        this.linkTarget = linkTarget;
        this.mayLink = mayLink;
        this.applyLink = applyLink;
    }

    public GeneratorPowerHook(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** True when fields currently need generator power (plugin present, hooked, and enabled in config). */
    public boolean isActive() {
        if (!plugin.getConfig().getBoolean("redstone-generator.enabled", true)) {
            return false;
        }
        Plugin found = plugin.getServer().getPluginManager().getPlugin(PLUGIN_NAME);
        if (found == null || !found.isEnabled()) {
            return false;
        }
        if (found != generatorPlugin) {
            generatorPlugin = found;
            powersArea = null;
            setExternalState = null;
            describeGenerators = null;
            try {
                describeGenerators = found.getClass().getMethod("describeGenerators", World.class,
                        int.class, int.class, int.class, int.class, int.class, int.class, Predicate.class);
            } catch (NoSuchMethodException ignored) {
                // older RedstoneGenerator: no generator info in the menus
            }
            try {
                setExternalState = found.getClass().getMethod("setExternalState", Block.class, boolean.class);
            } catch (NoSuchMethodException ignored) {
                // older RedstoneGenerator: wired fields can only be switched from their switch
            }
            try {
                powersArea = found.getClass().getMethod("powersArea", World.class,
                        int.class, int.class, int.class, int.class, int.class, int.class);
                plugin.getLogger().info("Hooked into " + PLUGIN_NAME + " - force fields now need a running generator for power.");
                registerLinkTargets(found);
                registerLoadSource(found);
            } catch (NoSuchMethodException ex) {
                if (!warned) {
                    warned = true;
                    plugin.getLogger().warning(PLUGIN_NAME + " is installed but too old to power force fields "
                            + "(no powersArea method) - update it. Fields work without power until then.");
                }
            }
        }
        return powersArea != null;
    }

    private void registerLinkTargets(Plugin found) {
        if (linkTarget == null) {
            return;
        }
        try {
            Method register = found.getClass().getMethod("registerExternalTarget", String.class,
                    Predicate.class, BiPredicate.class, BiConsumer.class);
            register.invoke(found, "Energy Force Field", linkTarget, mayLink, applyLink);
        } catch (NoSuchMethodException ex) {
            plugin.getLogger().warning(PLUGIN_NAME + " is too old to link force fields to switches - update it.");
        } catch (ReflectiveOperationException | RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not register force fields as " + PLUGIN_NAME + " contraptions.", ex);
        }
    }

    private void registerLoadSource(Plugin found) {
        if (loadSource == null) {
            return;
        }
        try {
            Method register = found.getClass().getMethod("registerLoadSource", String.class, Supplier.class);
            register.invoke(found, "Energy Force Field", loadSource);
        } catch (NoSuchMethodException ex) {
            // older RedstoneGenerator: fixed fuel burn, fields add no load
        } catch (ReflectiveOperationException | RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not report force field power draw to " + PLUGIN_NAME + ".", ex);
        }
    }

    /** True if a running generator covers the box. Always true while the hook is inactive. */
    public boolean isPowered(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        if (!isActive()) {
            return true;
        }
        try {
            return (Boolean) powersArea.invoke(generatorPlugin, world, minX, minY, minZ, maxX, maxY, maxZ);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not ask " + PLUGIN_NAME + " for power - treating the field as powered.", ex);
            return true;
        }
    }

    /**
     * A wired field was switched by hand: ask RedstoneGenerator to move the
     * switch(es) of its linked lectern/beacon to match. False if it can't
     * (generator off, a pressure plate held down, or an old RedstoneGenerator).
     */
    public boolean requestSwitch(Block linked, boolean on) {
        if (!isActive() || setExternalState == null) {
            return false;
        }
        try {
            return (Boolean) setExternalState.invoke(generatorPlugin, linked, on);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not ask " + PLUGIN_NAME + " to move a switch.", ex);
            return false;
        }
    }

    /**
     * Generators wired to a block matching linkMatch, or whose zone overlaps
     * the box (wired first, then running). Null if the hook is inactive or
     * RedstoneGenerator is too old to tell - the menus then show no info slot.
     */
    @SuppressWarnings("unchecked")
    public java.util.List<java.util.Map<String, Object>> describe(World world, int minX, int minY, int minZ,
                                                                   int maxX, int maxY, int maxZ, Predicate<Block> linkMatch) {
        if (!isActive() || describeGenerators == null) {
            return null;
        }
        try {
            return (java.util.List<java.util.Map<String, Object>>) describeGenerators.invoke(generatorPlugin,
                    world, minX, minY, minZ, maxX, maxY, maxZ, linkMatch);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not read generator info from " + PLUGIN_NAME + ".", ex);
            return null;
        }
    }

    public boolean isPowered(World world, int x, int y, int z) {
        return isPowered(world, x, y, z, x, y, z);
    }
}
