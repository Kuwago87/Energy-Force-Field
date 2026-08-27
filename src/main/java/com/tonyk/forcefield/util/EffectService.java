package com.tonyk.forcefield.util;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

/**
 * Resolves the configurable particle/sound names from config.yml into real
 * enum values, falling back to sane defaults (and logging a warning once)
 * if a server's Paper version doesn't recognize a name. Also centralizes the
 * actual particle/sound playback used across the plugin.
 * <p>
 * Any particle slot below can be set to {@code DUST} for a fully
 * custom-colored look (any hex RGB, any size) instead of one of Minecraft's
 * built-in particle textures - no resource pack needed. This is what makes a
 * "signature" look like a specific shade of blue possible: pick DUST and set
 * the matching {@code -color}/{@code -size} keys. The color/size keys are
 * simply ignored for any other particle type.
 */
public final class EffectService {

    private final JavaPlugin plugin;

    private Sound activateSound;
    private Sound deactivateSound;
    private Sound ambientSound;
    private Sound resistSound;
    private Particle wallParticle;
    private Particle ambientParticle;
    private Particle resistParticle;
    private Particle edgeParticle;
    private Particle beaconBeamParticle;
    private Particle.DustOptions wallDust;
    private Particle.DustOptions ambientDust;
    private Particle.DustOptions resistDust;
    private Particle.DustOptions edgeDust;
    private Particle.DustOptions beaconBeamDust;

    public EffectService(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = plugin.getConfig();
        activateSound = resolveSound(cfg.getString("effects.activate-sound", "BLOCK_BEACON_ACTIVATE"), Sound.BLOCK_BEACON_ACTIVATE);
        deactivateSound = resolveSound(cfg.getString("effects.deactivate-sound", "BLOCK_BEACON_DEACTIVATE"), Sound.BLOCK_BEACON_DEACTIVATE);
        ambientSound = resolveSound(cfg.getString("effects.ambient-sound", "BLOCK_BEACON_AMBIENT"), Sound.BLOCK_BEACON_AMBIENT);
        resistSound = resolveSound(cfg.getString("effects.resist-sound", "ENTITY_ENDERMAN_TELEPORT"), Sound.ENTITY_ENDERMAN_TELEPORT);

        wallParticle = resolveParticle(cfg.getString("effects.wall-particle", "SCULK_CHARGE_POP"), Particle.SCULK_CHARGE_POP);
        ambientParticle = resolveParticle(cfg.getString("effects.ambient-particle", "SCULK_CHARGE_POP"), Particle.SCULK_CHARGE_POP);
        resistParticle = resolveParticle(cfg.getString("effects.resist-particle", "SCULK_CHARGE_POP"), Particle.SCULK_CHARGE_POP);
        edgeParticle = resolveParticle(cfg.getString("effects.edge-particle", "SCULK_CHARGE_POP"), Particle.SCULK_CHARGE_POP);
        beaconBeamParticle = resolveParticle(cfg.getString("beacon-beam-particle", "END_ROD"), Particle.END_ROD);

        wallDust = resolveDust(cfg, "effects.wall-particle-color", "effects.wall-particle-size", "3399FF", 1.0);
        ambientDust = resolveDust(cfg, "effects.ambient-particle-color", "effects.ambient-particle-size", "3399FF", 1.0);
        resistDust = resolveDust(cfg, "effects.resist-particle-color", "effects.resist-particle-size", "FF3333", 1.0);
        edgeDust = resolveDust(cfg, "effects.edge-particle-color", "effects.edge-particle-size", "AEEFFF", 1.2);
        beaconBeamDust = resolveDust(cfg, "beacon-beam-particle-color", "beacon-beam-particle-size", "3399FF", 1.0);
    }

    private Sound resolveSound(String name, Sound fallback) {
        try {
            return Sound.valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().log(Level.WARNING, "Unknown sound '" + name + "' in config.yml, falling back to " + fallback.name());
            return fallback;
        }
    }

    private Particle resolveParticle(String name, Particle fallback) {
        try {
            return Particle.valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().log(Level.WARNING, "Unknown particle '" + name + "' in config.yml, falling back to " + fallback.name());
            return fallback;
        }
    }

    /**
     * Builds the {@link Particle.DustOptions} (color + size) for a DUST
     * particle slot - only ever actually used if the matching particle key
     * resolved to {@code Particle.DUST}, but built unconditionally since it's
     * cheap and keeps reload() simple.
     */
    private Particle.DustOptions resolveDust(FileConfiguration cfg, String colorKey, String sizeKey, String defaultHex, double defaultSize) {
        Color color = resolveColor(cfg.getString(colorKey, defaultHex), defaultHex);
        float size = (float) cfg.getDouble(sizeKey, defaultSize);
        return new Particle.DustOptions(color, size);
    }

    private Color resolveColor(String hex, String defaultHex) {
        Color parsed = parseHexColor(hex);
        if (parsed != null) {
            return parsed;
        }
        plugin.getLogger().log(Level.WARNING, "Unknown particle color '" + hex + "' in config.yml (expected hex like '3399FF'), falling back to " + defaultHex);
        Color fallback = parseHexColor(defaultHex);
        return fallback != null ? fallback : Color.WHITE;
    }

    private Color parseHexColor(String hex) {
        if (hex == null) {
            return null;
        }
        String cleaned = hex.trim();
        if (cleaned.startsWith("#")) {
            cleaned = cleaned.substring(1);
        }
        try {
            int rgb = Integer.parseInt(cleaned, 16);
            return Color.fromRGB(rgb & 0xFFFFFF);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * Every particle spawn in this class routes through here - DUST needs
     * its {@link Particle.DustOptions} passed as extra data, anything else
     * (including every particle this plugin used before this feature
     * existed) needs the plain overload instead. Branching on identity here
     * once means every public method below stays a simple one-liner.
     */
    private void spawn(World world, Particle particle, Particle.DustOptions dust, Location loc, int count,
                        double dx, double dy, double dz, double extra) {
        if (particle == Particle.DUST) {
            world.spawnParticle(particle, loc, count, dx, dy, dz, extra, dust);
        } else {
            world.spawnParticle(particle, loc, count, dx, dy, dz, extra);
        }
    }

    public void playActivate(World world, Location center, double radius) {
        world.playSound(center, activateSound, 1.0f, 1.4f);
        spawn(world, wallParticle, wallDust, center, (int) Math.max(60, radius * 20), radius / 2, radius / 2, radius / 2, 0.01);
    }

    public void playDeactivate(World world, Location center, double radius) {
        world.playSound(center, deactivateSound, 1.0f, 0.8f);
        world.spawnParticle(Particle.SMOKE, center, (int) Math.max(10, radius * 4), radius / 2, radius / 2, radius / 2, 0.005);
    }

    public void ambientPulse(World world, Location point) {
        spawn(world, ambientParticle, ambientDust, point, 1, 0.15, 0.15, 0.15, 0.0);
    }

    /**
     * A tight, un-jittered particle used to trace the field's fixed edges
     * (top/bottom perimeter and vertical corners) so they read as a crisp
     * line rather than a diffuse cloud - deliberately its own particle
     * (separate from the face shimmer's {@link #ambientPulse}) so a bright
     * white/cyan wireframe can stand out against a hazier, differently
     * colored face, for a sci-fi holographic-containment look.
     */
    public void edgePulse(World world, Location point) {
        spawn(world, edgeParticle, edgeDust, point, 1, 0.0, 0.0, 0.0, 0.0);
    }

    public void ambientHum(World world, Location point, float volume) {
        world.playSound(point, ambientSound, volume, 1.6f);
    }

    /**
     * Plays the ambient hum only to a specific player (used to respect the
     * configurable ambient-sound-radius instead of Minecraft's default
     * sound falloff).
     */
    public void ambientHumTo(Player player, Location point, float volume) {
        player.playSound(point, ambientSound, volume, 1.6f);
    }

    /**
     * A tight, un-jittered particle used to draw a beacon field's vertical
     * "power on" beam - same style as {@link #edgePulse}, just spawned in a
     * straight line going up instead of tracing a box's edges.
     */
    public void beaconBeamPulse(World world, Location point) {
        spawn(world, beaconBeamParticle, beaconBeamDust, point, 1, 0.0, 0.0, 0.0, 0.0);
    }

    public void playResist(Location point) {
        World world = point.getWorld();
        if (world == null) {
            return;
        }
        world.playSound(point, resistSound, 0.6f, 1.8f);
        spawn(world, resistParticle, resistDust, point, 8, 0.2, 0.2, 0.2, 0.02);
    }
}
