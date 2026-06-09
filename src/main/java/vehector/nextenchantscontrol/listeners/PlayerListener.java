package vehector.nextenchantscontrol.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import vehector.nextenchantscontrol.NextEnchantsControl;

/**
 * Triggers a re-scan whenever the player's location, world or inventory
 * could have changed. The periodic scheduler is the safety net; these events
 * make the experience feel instant.
 */
public class PlayerListener implements Listener {

    private final NextEnchantsControl plugin;

    public PlayerListener(NextEnchantsControl plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        // only when the block changes to keep this cheap
        if (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()
                && from.getWorld() == to.getWorld()) {
            return;
        }
        // allow the service to early-exit if the player's blocked set is unchanged
        plugin.getBlockerService().process(event.getPlayer(), true, true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // a tick later so the player's location is fully set
        Bukkit.getScheduler().runTaskLater(plugin,
                () -> plugin.getBlockerService().process(event.getPlayer(), false), 5L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // restore so the player keeps their enchants offline / on other servers
        plugin.getBlockerService().restoreAll(event.getPlayer());
        plugin.getBlockerService().clearPlayerState(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin,
                () -> plugin.getBlockerService().process(event.getPlayer(), true), 2L);
    }

    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        plugin.getBlockerService().process(event.getPlayer(), false);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin,
                () -> plugin.getBlockerService().process(event.getPlayer(), false), 2L);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        // restore enchants on dropped items so death drops keep the original gear
        Player p = event.getEntity();
        plugin.getBlockerService().restoreAll(p);
    }

    @EventHandler
    public void onInvClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player p) {
            plugin.getBlockerService().process(p, false);
        }
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player p) {
            Bukkit.getScheduler().runTaskLater(plugin,
                    () -> plugin.getBlockerService().process(p, true), 1L);
        }
    }

    @EventHandler
    public void onArrowPickup(PlayerPickupArrowEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin,
                () -> plugin.getBlockerService().process(event.getPlayer(), false), 1L);
    }
}
