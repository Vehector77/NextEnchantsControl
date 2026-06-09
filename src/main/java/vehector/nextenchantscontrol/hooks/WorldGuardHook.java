package vehector.nextenchantscontrol.hooks;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import vehector.nextenchantscontrol.NextEnchantsControl;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Soft hook into WorldGuard. All API access happens inside try/catch so the
 * plugin keeps working if WorldGuard is absent or replaced by an incompatible
 * version.
 */
public class WorldGuardHook {

    private final NextEnchantsControl plugin;
    private final boolean available;

    public WorldGuardHook(NextEnchantsControl plugin) {
        this.plugin = plugin;
        boolean ok = false;
        try {
            if (Bukkit.getPluginManager().getPlugin("WorldGuard") != null
                    && Bukkit.getPluginManager().getPlugin("WorldEdit") != null) {
                // class load test
                Class.forName("com.sk89q.worldguard.WorldGuard");
                ok = true;
            }
        } catch (Throwable t) {
            ok = false;
        }
        this.available = ok;
    }

    public boolean isAvailable() {
        return available;
    }

    /** Returns lowercase region ids that contain the given location. Empty if WG missing or none. */
    public Set<String> getRegionIdsAt(Location location) {
        if (!available || location == null || location.getWorld() == null) {
            return Collections.emptySet();
        }
        try {
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            RegionManager manager = container.get(BukkitAdapter.adapt(location.getWorld()));
            if (manager == null) return Collections.emptySet();
            ApplicableRegionSet set = manager.getApplicableRegions(BukkitAdapter.asBlockVector(location));
            Set<String> out = new HashSet<>();
            for (ProtectedRegion region : set) {
                out.add(region.getId().toLowerCase());
            }
            return out;
        } catch (Throwable t) {
            if (plugin.getConfigManager() != null && plugin.getConfigManager().isDebug()) {
                plugin.getLogger().warning("WG region lookup failed: " + t.getMessage());
            }
            return Collections.emptySet();
        }
    }

    @SuppressWarnings("unused")
    public WorldGuardPlugin getWGPlugin() {
        try {
            return (WorldGuardPlugin) Bukkit.getPluginManager().getPlugin("WorldGuard");
        } catch (Throwable t) {
            return null;
        }
    }
}
