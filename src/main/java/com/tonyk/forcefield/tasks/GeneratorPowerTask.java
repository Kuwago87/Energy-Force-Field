package com.tonyk.forcefield.tasks;

import com.tonyk.forcefield.manager.FieldManager;
import com.tonyk.forcefield.model.ForceFieldZone;
import com.tonyk.forcefield.util.Cuboid;
import com.tonyk.forcefield.util.Messages;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.UUID;

/**
 * Runs once a second while the RedstoneGenerator link is active: any raised
 * field (or, for bubble fields, any raised beacon) that no longer has a
 * running generator covering it - out of fuel, switched off, or broken - is
 * lowered, and its owner is told if they're online. Fields in unloaded chunks
 * are left alone until they load again.
 */
public final class GeneratorPowerTask extends BukkitRunnable {

    private final FieldManager fields;
    private final Messages messages;

    public GeneratorPowerTask(FieldManager fields, Messages messages) {
        this.fields = fields;
        this.messages = messages;
    }

    @Override
    public void run() {
        if (!fields.getPowerHook().isActive()) {
            return;
        }
        for (ForceFieldZone zone : new ArrayList<>(fields.getZones().values())) {
            if (!zone.isEnabled()) {
                continue;
            }
            World world = Bukkit.getWorld(zone.getCuboid().getWorldName());
            if (world == null) {
                continue;
            }
            if (zone.isSpherical()) {
                for (ForceFieldZone.SphereComponent c : new ArrayList<>(zone.getSphereComponents())) {
                    if (!c.isEnabled() || !world.isChunkLoaded(c.getX() >> 4, c.getZ() >> 4)
                            || fields.isGeneratorControlled(zone, c) || fields.hasPower(zone, c)) {
                        continue;
                    }
                    // A no-op while this zone is busy with another transition - retried next second.
                    fields.setComponentEnabled(zone, c, false);
                    if (!c.isEnabled()) {
                        notifyOwner(zone);
                    }
                }
            } else {
                Cuboid c = zone.getCuboid();
                int cx = (c.getMinX() + c.getMaxX()) / 2;
                int cz = (c.getMinZ() + c.getMaxZ()) / 2;
                if (!world.isChunkLoaded(cx >> 4, cz >> 4) || fields.isGeneratorControlled(zone) || fields.hasPower(zone)) {
                    continue;
                }
                fields.setEnabled(zone, false);
                notifyOwner(zone);
            }
        }
    }

    private void notifyOwner(ForceFieldZone zone) {
        UUID owner = zone.getOwnerUuid();
        Player player = owner == null ? null : Bukkit.getPlayer(owner);
        if (player != null) {
            messages.send(player, "power-lost", "name", zone.getName());
        }
    }
}
