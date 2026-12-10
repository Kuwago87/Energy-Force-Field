package com.tonyk.forcefield;

import com.tonyk.forcefield.commands.ForceFieldCommand;
import com.tonyk.forcefield.commands.ToolsCommand;
import com.tonyk.forcefield.gui.BeaconGuiListener;
import com.tonyk.forcefield.gui.FieldsGuiListener;
import com.tonyk.forcefield.gui.ToolsGuiListener;
import com.tonyk.forcefield.listeners.BeaconListener;
import com.tonyk.forcefield.listeners.CrystalListener;
import com.tonyk.forcefield.listeners.LecternListener;
import com.tonyk.forcefield.listeners.ProtectionListener;
import com.tonyk.forcefield.listeners.RedstoneListener;
import com.tonyk.forcefield.listeners.WandListener;
import com.tonyk.forcefield.manager.FieldManager;
import com.tonyk.forcefield.manager.SelectionManager;
import com.tonyk.forcefield.tasks.AmbientEffectTask;
import com.tonyk.forcefield.tasks.EdgeOutlineTask;
import com.tonyk.forcefield.tasks.GeneratorPowerTask;
import com.tonyk.forcefield.util.EffectService;
import com.tonyk.forcefield.util.Messages;
import com.tonyk.forcefield.util.UpdateChecker;
import org.bstats.bukkit.Metrics;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.logging.Level;

public final class ForceFieldPlugin extends JavaPlugin {

    /**
     * API for the CustomBlocks menu (looked up by name, no compile dependency): this plugin's items
     * that this player may use - the same ones the /eff tools menu shows them.
     */
    public java.util.List<org.bukkit.inventory.ItemStack> customItems(org.bukkit.entity.Player viewer) {
        java.util.List<org.bukkit.inventory.ItemStack> out = new java.util.ArrayList<>();
        if (viewer == null || viewer.hasPermission("forcefield.tool.beacon")) {
            out.add(com.tonyk.forcefield.util.BeaconItem.create(this));
        }
        if (viewer == null || viewer.hasPermission("forcefield.tool.rod")) {
            out.add(com.tonyk.forcefield.util.WandItem.create(this));
        }
        if (viewer == null || viewer.hasPermission("forcefield.tool.crystal")) {
            out.add(com.tonyk.forcefield.util.OnOffCrystal.create(this));
        }
        if (viewer == null || viewer.hasPermission("forcefield.tool.book")) {
            out.add(com.tonyk.forcefield.util.BookItem.create(this));
        }
        if (viewer == null || viewer.hasPermission("forcefield.admin")) {
            out.add(com.tonyk.forcefield.util.AdminBookItem.create(this));
        }
        return out;
    }

    /**
     * API for Aethieus Core (looked up by name, no compile dependency): the skin for this block - EFF's
     * force field lecterns get the "eff_lectern" model from the Aethieus resource pack.
     */
    public String blockSkin(org.bukkit.block.Block block) {
        if (block.getType() != org.bukkit.Material.LECTERN
                || !(block.getState(false) instanceof org.bukkit.block.Lectern lectern)) {
            return null;
        }
        return lectern.getPersistentDataContainer().has(com.tonyk.forcefield.util.LecternItem.idKey(this),
                org.bukkit.persistence.PersistentDataType.STRING) ? "eff_lectern" : null;
    }

    /** bStats plugin id: https://bstats.org/plugin/bukkit/EFF/33044 */
    private static final int BSTATS_PLUGIN_ID = 33044;

    private EffectService effects;
    private Messages messages;
    private FieldManager fieldManager;
    private SelectionManager selectionManager;
    private BukkitTask ambientTask;
    private BukkitTask edgeOutlineTask;
    private BukkitTask powerTask;
    private Metrics metrics;
    private UpdateChecker updateChecker;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        migrateUpdateCheckConfig();
        migrateRedstoneGeneratorConfig();
        migrateGuiSkinConfig();
        migrateNamingConfig();
        migratePowerDrawConfig();

        this.metrics = new Metrics(this, BSTATS_PLUGIN_ID);

        this.effects = new EffectService(this);
        this.messages = new Messages(this);
        this.selectionManager = new SelectionManager();
        this.fieldManager = new FieldManager(this, effects);

        getServer().getPluginManager().registerEvents(
                new WandListener(this, selectionManager, fieldManager, messages), this);
        getServer().getPluginManager().registerEvents(
                new ProtectionListener(this, fieldManager, effects, messages), this);
        getServer().getPluginManager().registerEvents(
                new RedstoneListener(this, fieldManager), this);
        getServer().getPluginManager().registerEvents(
                new LecternListener(this, fieldManager, messages), this);
        getServer().getPluginManager().registerEvents(
                new CrystalListener(this, fieldManager, messages), this);
        getServer().getPluginManager().registerEvents(
                new BeaconListener(this, fieldManager, messages), this);
        getServer().getPluginManager().registerEvents(
                new ToolsGuiListener(this), this);
        getServer().getPluginManager().registerEvents(
                new FieldsGuiListener(this, fieldManager, selectionManager, messages), this);
        getServer().getPluginManager().registerEvents(
                new BeaconGuiListener(this, fieldManager, messages), this);

        this.updateChecker = new UpdateChecker(this);

        PluginCommand forcefieldCommand = getCommand("forcefield");
        if (forcefieldCommand != null) {
            ForceFieldCommand executor = new ForceFieldCommand(this, fieldManager, selectionManager, effects, messages, updateChecker);
            forcefieldCommand.setExecutor(executor);
            forcefieldCommand.setTabCompleter(executor);
        } else {
            getLogger().severe("Could not register the /forcefield command - is plugin.yml intact?");
        }

        PluginCommand toolsCommand = getCommand("eff_tools");
        if (toolsCommand != null) {
            ToolsCommand tools = new ToolsCommand(this, messages);
            toolsCommand.setExecutor(tools);
            toolsCommand.setTabCompleter(tools);
        } else {
            getLogger().severe("Could not register the /eff_tools command - is plugin.yml intact?");
        }

        long interval = Math.max(1, getConfig().getLong("ambient-interval-ticks", 40));
        ambientTask = new AmbientEffectTask(this, fieldManager, effects).runTaskTimer(this, interval, interval);

        long edgeInterval = Math.max(1, getConfig().getLong("edge-outline-interval-ticks", 4));
        edgeOutlineTask = new EdgeOutlineTask(this, fieldManager, effects).runTaskTimer(this, edgeInterval, edgeInterval);

        // Optional RedstoneGenerator link: checks once a second (does nothing
        // when RedstoneGenerator isn't installed or the link is turned off).
        powerTask = new GeneratorPowerTask(fieldManager, messages).runTaskTimer(this, 20L, 20L);
        if (fieldManager.getPowerHook().isActive()) {
            getLogger().info("RedstoneGenerator found - force fields need a running generator for power "
                    + "(set redstone-generator.enabled: false in config.yml to turn this off).");
        }

        getLogger().info("EFF enabled - " + fieldManager.getZones().size() + " zone(s) loaded.");

        updateChecker.checkOnStartup();
    }

    /**
     * {@code saveDefaultConfig()} only ever writes a brand new config.yml if
     * one doesn't exist yet - a server upgrading from a pre-update-checker
     * build already has a config.yml on disk, so it would silently keep
     * running with the checker "on" in memory (the config getters here all
     * have a {@code true} fallback) but never actually see the
     * {@code update-check-enabled}/{@code update-check-repo} keys in their
     * own file to review or turn off. This appends just those two keys - and
     * only the ones actually missing - directly to the existing file the
     * first time it's needed, without touching anything else already in it
     * (unlike {@code FileConfiguration#save}, which would silently strip
     * every comment in the file by re-serializing the whole thing). A fresh
     * install's config.yml already has both keys from the packaged default,
     * so this is a no-op for anyone starting clean.
     */
    private void migrateUpdateCheckConfig() {
        boolean hasEnabled = getConfig().isSet("update-check-enabled");
        boolean hasRepo = getConfig().isSet("update-check-repo");
        if (hasEnabled && hasRepo) {
            return;
        }
        File configFile = new File(getDataFolder(), "config.yml");
        if (!configFile.isFile()) {
            return;
        }
        try (FileWriter writer = new FileWriter(configFile, true)) {
            writer.write(System.lineSeparator());
            writer.write("# --- Added automatically by an EFF update (this existing config.yml predates" + System.lineSeparator());
            writer.write("# the update checker) - see README for details, or set update-check-enabled" + System.lineSeparator());
            writer.write("# to false to turn it off." + System.lineSeparator());
            if (!hasEnabled) {
                writer.write("update-check-enabled: true" + System.lineSeparator());
            }
            if (!hasRepo) {
                writer.write("update-check-repo: \"Kuwago87/Energy-Force-Field\"" + System.lineSeparator());
            }
        } catch (IOException ex) {
            getLogger().log(Level.WARNING, "Could not add update-check settings to config.yml - it will still "
                    + "work with in-memory defaults, but won't show up in the file until this is fixed.", ex);
            return;
        }
        reloadConfig();
    }

    /**
     * Same idea as {@link #migrateUpdateCheckConfig()}: an existing
     * config.yml from before the RedstoneGenerator link won't have its
     * on/off switch, so append just that section (leaving every comment and
     * setting already in the file untouched) so admins can find it.
     */
    private void migrateRedstoneGeneratorConfig() {
        if (getConfig().isSet("redstone-generator.enabled")) {
            return;
        }
        File configFile = new File(getDataFolder(), "config.yml");
        if (!configFile.isFile()) {
            return;
        }
        String nl = System.lineSeparator();
        try (FileWriter writer = new FileWriter(configFile, true)) {
            writer.write(nl);
            writer.write("# --- Added automatically by an EFF update ---" + nl);
            writer.write("# RedstoneGenerator link: when the RedstoneGenerator plugin is installed, every" + nl);
            writer.write("# force field needs a running generator (switched on, with fuel) whose zone" + nl);
            writer.write("# covers it. No fuel = the field won't raise; running out = it lowers." + nl);
            writer.write("# Set to false to ignore RedstoneGenerator (fields need no power)." + nl);
            writer.write("redstone-generator:" + nl);
            writer.write("  enabled: true" + nl);
        } catch (IOException ex) {
            getLogger().log(Level.WARNING, "Could not add the redstone-generator setting to config.yml - it "
                    + "still works with the in-memory default (enabled), but won't show up in the file.", ex);
            return;
        }
        reloadConfig();
    }

    /** Same idea again for the menu skin settings (gui.*) added with the resource pack skin. */
    private void migrateGuiSkinConfig() {
        if (getConfig().isSet("gui")) {
            return;
        }
        File configFile = new File(getDataFolder(), "config.yml");
        if (!configFile.isFile()) {
            return;
        }
        String nl = System.lineSeparator();
        try (FileWriter writer = new FileWriter(configFile, true)) {
            writer.write(nl);
            writer.write("# --- Added automatically by an EFF update ---" + nl);
            writer.write("# Menu skin from the resource pack (assets/eff/font/gui.json). Players without" + nl);
            writer.write("# the pack see a missing-character box in the menu title - set enabled: false" + nl);
            writer.write("# if you don't push the pack to everyone." + nl);
            writer.write("gui:" + nl);
            writer.write("  filler: false" + nl);
            writer.write("  skin:" + nl);
            writer.write("    enabled: true" + nl);
            writer.write("    font: \"eff:gui\"" + nl);
            writer.write("    glyph: \"\\uE000\"" + nl);
            writer.write("    shift: \"\\uF808\"" + nl);
            writer.write("    show-name: true" + nl);
            writer.write("    name-shift: 169" + nl);
            writer.write("    name-color: \"#ffffff\"" + nl);
        } catch (IOException ex) {
            getLogger().log(Level.WARNING, "Could not add the gui skin settings to config.yml - they still "
                    + "work with the in-memory defaults, but won't show up in the file.", ex);
            return;
        }
        reloadConfig();
    }

    /** Same idea for the automatic field names (naming.*). */
    /** Same again for the power-draw settings (energy load on RedstoneGenerator). */
    private void migratePowerDrawConfig() {
        if (getConfig().isSet("power-draw")) {
            return;
        }
        File configFile = new File(getDataFolder(), "config.yml");
        if (!configFile.isFile()) {
            return;
        }
        String nl = System.lineSeparator();
        try (FileWriter writer = new FileWriter(configFile, true)) {
            writer.write(nl);
            writer.write("# --- Added automatically by an EFF update ---" + nl);
            writer.write("# Energy per second each RAISED field takes from its Redstone Generator" + nl);
            writer.write("# (a shard is worth 30 energy, a cluster 480)." + nl);
            writer.write("power-draw:" + nl);
            writer.write("  # a rod field: base + extra per 1000 blocks of its box" + nl);
            writer.write("  field: 0.5" + nl);
            writer.write("  field-per-1000-blocks: 0.05" + nl);
            writer.write("  # each raised Force Field Generator (beacon), by its size" + nl);
            writer.write("  generator-small: 0.75" + nl);
            writer.write("  generator-medium: 1.0" + nl);
            writer.write("  generator-large: 1.5" + nl);
        } catch (IOException ex) {
            getLogger().log(Level.WARNING, "Could not add the power-draw settings to config.yml - the defaults "
                    + "still apply.", ex);
            return;
        }
        reloadConfig();
    }

    private void migrateNamingConfig() {
        if (getConfig().isSet("naming")) {
            return;
        }
        File configFile = new File(getDataFolder(), "config.yml");
        if (!configFile.isFile()) {
            return;
        }
        String nl = System.lineSeparator();
        try (FileWriter writer = new FileWriter(configFile, true)) {
            writer.write(nl);
            writer.write("# --- Added automatically by an EFF update ---" + nl);
            writer.write("# Names given to new fields. %player% = first 3 letters of the owner's name," + nl);
            writer.write("# %number% = the lowest free number. Existing fields keep their names." + nl);
            writer.write("naming:" + nl);
            writer.write("  field: \"Energy F.F. - %player%-%number%\"" + nl);
            writer.write("  generator: \"Energy F.F. Generator - %player%-%number%\"" + nl);
        } catch (IOException ex) {
            getLogger().log(Level.WARNING, "Could not add the naming settings to config.yml - they still "
                    + "work with the in-memory defaults, but won't show up in the file.", ex);
            return;
        }
        reloadConfig();
    }

    @Override
    public void onDisable() {
        if (ambientTask != null) {
            ambientTask.cancel();
        }
        if (edgeOutlineTask != null) {
            edgeOutlineTask.cancel();
        }
        if (powerTask != null) {
            powerTask.cancel();
        }
        if (fieldManager != null) {
            fieldManager.saveNow();
        }
        if (metrics != null) {
            metrics.shutdown();
        }
    }
}
