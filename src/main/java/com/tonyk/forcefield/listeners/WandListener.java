package com.tonyk.forcefield.listeners;

import com.tonyk.forcefield.manager.FieldManager;
import com.tonyk.forcefield.manager.SelectionManager;
import com.tonyk.forcefield.model.ForceFieldZone;
import com.tonyk.forcefield.util.Cuboid;
import com.tonyk.forcefield.util.LecternItem;
import com.tonyk.forcefield.util.Messages;
import com.tonyk.forcefield.util.WandItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Handles the Create/Delete rod. Aimed at empty space (fewer than two rods
 * down), right-click marks the next corner by placing a physical rod (the
 * same block the tool itself is made of); left-click there just falls
 * through to the "delete nearest field" shortcut below. Aimed directly at an
 * already-placed rod instead, the two buttons split: right-click builds the
 * field from both corners (handing the player two linked lecterns as its
 * physical on/off switches) and removes both rods, while left-click removes
 * just that one rod so it can be re-marked elsewhere without disturbing the
 * other corner (no need to switch tools - punching a rod still works too,
 * see {@link #onMarkerBreak}, but isn't necessary anymore). Left-click
 * anywhere else deletes the nearest field (with a confirmation click). It's
 * also used for pointing an admin at a block to link a redstone trigger.
 */
public final class WandListener implements Listener {

    private final JavaPlugin plugin;
    private final SelectionManager selection;
    private final FieldManager fields;
    private final Messages messages;

    public WandListener(JavaPlugin plugin, SelectionManager selection, FieldManager fields, Messages messages) {
        this.plugin = plugin;
        this.selection = selection;
        this.fields = fields;
        this.messages = messages;
    }

    private double toggleRange() {
        return plugin.getConfig().getDouble("toggle-tool-range", 8.0);
    }

    private long deleteConfirmWindowMs() {
        return plugin.getConfig().getLong("delete-confirm-window-ms", 5000L);
    }

    private long maxVolumeWithoutConfirm() {
        return plugin.getConfig().getLong("max-volume-without-confirm", 5000);
    }

    private int lecternsPerField() {
        return Math.max(0, plugin.getConfig().getInt("lecterns-per-field", 2));
    }

    /** True if the player may manage (toggle/delete) this zone. */
    private boolean canManage(Player player, ForceFieldZone zone) {
        return zone.isOwnedBy(player.getUniqueId()) || player.hasPermission("forcefield.admin");
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockDamage(BlockDamageEvent event) {
        ItemStack item = event.getItemInHand();
        if (WandItem.isWand(plugin, item)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != null && event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        Action action = event.getAction();

        if (WandItem.isWand(plugin, item)) {
            handleRod(event, player, action);
        }
    }

    private void handleRod(PlayerInteractEvent event, Player player, Action action) {
        if (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK
                && action != Action.LEFT_CLICK_AIR && action != Action.RIGHT_CLICK_AIR) {
            return;
        }
        if (!player.hasPermission("forcefield.tool.rod")) {
            messages.send(player, "no-permission");
            return;
        }
        event.setCancelled(true);

        // Redstone link mode (started via /forcefield link <name>) takes priority
        // and needs an actual clicked block.
        if (selection.hasPendingLink(player)) {
            Block clicked = event.getClickedBlock();
            if (clicked == null) {
                return;
            }
            String zoneName = selection.consumePendingLink(player);
            ForceFieldZone zone = fields.getZone(zoneName);
            if (zone == null) {
                messages.send(player, "zone-not-found", "name", zoneName);
                return;
            }
            zone.setRedstoneLink(clicked.getWorld().getName(), clicked.getX(), clicked.getY(), clicked.getZ());
            fields.save();
            String loc = clicked.getX() + "," + clicked.getY() + "," + clicked.getZ();
            messages.send(player, "link-set", "name", zoneName, "location", loc);
            return;
        }

        boolean rightClick = (action == Action.RIGHT_CLICK_BLOCK || action == Action.RIGHT_CLICK_AIR);
        Block clicked = event.getClickedBlock();
        SelectionManager.MarkerHit hit = clicked != null ? selection.findMarkerAt(clicked.getLocation()) : null;

        if (hit != null) {
            // Aimed directly at an already-placed rod: right-click creates
            // the field (once both corners are down), left-click removes
            // just that one rod - regardless of whose pending selection it
            // belongs to, see removeMarker.
            if (rightClick) {
                if (selection.hasFullSelection(player)) {
                    createFromSelection(player);
                } else {
                    player.sendActionBar(Component.text(
                            "Only one corner is marked so far - right-click empty space to place the other one first.",
                            NamedTextColor.YELLOW));
                }
            } else {
                removeMarker(player, hit, clicked);
            }
            return;
        }

        if (!rightClick) {
            // Left-click that isn't aimed at one of your own pending rods -
            // the general "delete nearest field" shortcut (with a
            // confirmation click).
            deleteNearest(player);
            return;
        }

        // Right-click on something that isn't an existing rod: mark the
        // next corner, if there's one left to mark.
        if (clicked == null) {
            return;
        }
        if (selection.hasFullSelection(player)) {
            player.sendActionBar(Component.text(
                    "Both corners are already marked - right-click either rod to create the field, or left-click one to remove it.",
                    NamedTextColor.YELLOW));
            return;
        }
        BlockFace face = event.getBlockFace();
        if (selection.getPos1(player) == null) {
            placeCornerMarker(player, clicked, face, 1);
            return;
        }

        // Corner 1's rod is already down - this places corner 2's.
        placeCornerMarker(player, clicked, face, 2);
    }

    /**
     * Places a corner-marker rod (same material as the tool - see {@link
     * WandItem#markerMaterial}) in the empty space next to whatever block
     * the player is aiming at, same as placing any normal block. Refuses if
     * that space isn't actually empty, rather than overwriting terrain or
     * silently picking a different spot.
     */
    private void placeCornerMarker(Player player, Block clicked, BlockFace face, int cornerNumber) {
        Block target = clicked.getRelative(face);
        if (!target.getType().isAir()) {
            player.sendActionBar(Component.text(
                    "Can't place a corner marker there - aim at a spot with empty air next to it.",
                    NamedTextColor.RED));
            return;
        }

        target.setType(WandItem.markerMaterial(plugin), false);
        Location loc = target.getLocation();
        if (cornerNumber == 1) {
            selection.setPos1(player, loc);
            player.sendActionBar(Component.text("Corner 1 marked at "
                    + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()
                    + " - right-click again to mark corner 2", NamedTextColor.GOLD));
        } else {
            selection.setPos2(player, loc);
            player.sendActionBar(Component.text(
                    "Corner 2 marked - right-click either rod to create the field",
                    NamedTextColor.GOLD));
        }
    }

    /**
     * Left-clicking a corner-marker rod directly (see {@link #handleRod})
     * removes it on the spot - no tool-swapping needed. Shares its
     * bookkeeping and messaging with {@link #onMarkerBreak}, the older
     * punch-it-out fallback that still works when the rod isn't in hand.
     */
    private void removeMarker(Player actor, SelectionManager.MarkerHit hit, Block markerBlock) {
        unmarkCorner(hit);
        markerBlock.setType(Material.AIR, false);
        notifyMarkerRemoved(actor, hit, "right-click a new spot");
    }

    /**
     * Punching a corner-marker rod (while not holding the rod itself - see
     * WandItem's class doc for why holding it blocks all block damage)
     * unmarks that corner the same way {@link #removeMarker} does, letting
     * it be re-marked elsewhere. The rod breaks and drops normally
     * otherwise; it's just a plain block, no reason to make that awkward.
     */
    @EventHandler(ignoreCancelled = true)
    public void onMarkerBreak(BlockBreakEvent event) {
        SelectionManager.MarkerHit hit = selection.findMarkerAt(event.getBlock().getLocation());
        if (hit == null) {
            return;
        }
        unmarkCorner(hit);
        notifyMarkerRemoved(event.getPlayer(), hit, "right-click a new spot (or punch it again while not holding the rod)");
    }

    private void unmarkCorner(SelectionManager.MarkerHit hit) {
        if (hit.corner() == 1) {
            selection.clearPos1(hit.playerId());
        } else {
            selection.clearPos2(hit.playerId());
        }
    }

    /**
     * Tells whoever's pending selection a corner belonged to that it's now
     * unset - the actor themselves if they're the one who removed it, or a
     * separate heads-up if someone else's rod got removed out from under
     * them (it belongs to whoever's pending selection it's tracked under,
     * not necessarily whoever removed it, since the rod's gone from the
     * world either way and a stale selection pointing at now-empty air would
     * just cause confusing errors later).
     */
    private void notifyMarkerRemoved(Player actor, SelectionManager.MarkerHit hit, String howToRemark) {
        if (actor.getUniqueId().equals(hit.playerId())) {
            actor.sendActionBar(Component.text(
                    "Corner " + hit.corner() + " marker removed - " + howToRemark + " to re-mark it.",
                    NamedTextColor.YELLOW));
            return;
        }
        Player owner = Bukkit.getPlayer(hit.playerId());
        if (owner != null) {
            owner.sendMessage(Component.text(
                    "Your corner " + hit.corner() + " marker was removed by someone else - it's been unset.",
                    NamedTextColor.YELLOW));
        }
    }

    private void createFromSelection(Player player) {
        if (!selection.hasFullSelection(player)) {
            messages.send(player, "need-selection");
            return;
        }
        Location pos1 = selection.getPos1(player);
        Location pos2 = selection.getPos2(player);

        if (!player.hasPermission("forcefield.create")) {
            messages.send(player, "no-permission");
            WandItem.clearMarkers(pos1, pos2);
            selection.clear(player);
            return;
        }
        Cuboid cuboid = Cuboid.fromLocations(pos1, pos2);

        String name = fields.generateZoneName(player);
        long maxVolume = maxVolumeWithoutConfirm();
        if (cuboid.volume() > maxVolume) {
            messages.send(player, "too-large",
                    "blocks", String.valueOf(cuboid.volume()),
                    "max", String.valueOf(maxVolume),
                    "name", name);
            player.sendMessage(Component.text("That's too big to quick-create - use /forcefield create "
                    + name + " confirm instead. The two rods stay put until then.", NamedTextColor.RED));
            return;
        }

        // The rods have to come down *before* createZone runs its baseline
        // snapshot of the cuboid - otherwise the snapshot captures "Lightning
        // Rod" instead of air at both corners, and the field would put the
        // rods back every time it lowers.
        WandItem.clearMarkers(pos1, pos2);
        ForceFieldZone zone = fields.createZone(name, cuboid, player.getUniqueId(), player.getName());
        selection.clear(player);
        messages.send(player, "zone-created", "name", zone.getName(), "blocks", String.valueOf(cuboid.volume()));

        int lecternCount = lecternsPerField();
        if (lecternCount > 0) {
            LecternItem.giveSet(plugin, player, zone, lecternCount);
            player.sendMessage(Component.text("You've been given " + lecternCount
                    + " lectern(s) linked to '" + zone.getName()
                    + "' - place them and right-click to toggle it.", NamedTextColor.AQUA));
        }
    }

    private void deleteNearest(Player player) {
        if (!player.hasPermission("forcefield.delete")) {
            messages.send(player, "no-permission");
            return;
        }
        ForceFieldZone zone = fields.findNearestZone(player.getLocation(), toggleRange());
        if (zone == null) {
            player.sendMessage(Component.text("No Energy Force Field within range.", NamedTextColor.GRAY));
            return;
        }
        if (!canManage(player, zone)) {
            player.sendMessage(Component.text("That Energy Force Field belongs to someone else.", NamedTextColor.RED));
            return;
        }
        if (selection.confirmPendingDelete(player, zone.getName(), deleteConfirmWindowMs())) {
            fields.removeZone(zone.getName());
            messages.send(player, "zone-removed", "name", zone.getName());
        } else {
            player.sendMessage(Component.text("Left-click again within "
                    + (deleteConfirmWindowMs() / 1000) + "s to confirm deleting '" + zone.getName() + "'.", NamedTextColor.YELLOW));
        }
    }

}
