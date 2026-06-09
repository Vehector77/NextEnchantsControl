package vehector.nextenchantscontrol.hooks;

import dev.espi.protectionstones.PSRegion;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import vehector.nextenchantscontrol.NextEnchantsControl;

/**
 * Soft hook into ProtectionStones. Only checks if the player is inside *any*
 * ProtectionStones region (configuration is global, not per region).
 */
public class ProtectionStonesHook {

    private final NextEnchantsControl plugin;
    private final boolean available;

    public ProtectionStonesHook(NextEnchantsControl plugin) {
        this.plugin = plugin;
        boolean ok = false;
        try {
            if (Bukkit.getPluginManager().getPlugin("ProtectionStones") != null) {
                Class.forName("dev.espi.protectionstones.PSRegion");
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

    /** True if location lies inside ANY ProtectionStones region. */
    public boolean isInsidePsRegion(Location location) {
        if (!available || location == null) return false;
        try {
            // In PS 2.8.x, fromLocationGroup returns a single PSRegion (or null);
            // in later versions a List. Try the modern signature first via reflection.
            try {
                java.lang.reflect.Method m = PSRegion.class.getMethod("fromLocationGroup", org.bukkit.Location.class);
                Object result = m.invoke(null, location);
                if (result == null) return false;
                if (result instanceof java.util.Collection<?> coll) {
                    return !coll.isEmpty();
                }
                return true; // single PSRegion
            } catch (NoSuchMethodException nsme) {
                // fallback to fromLocation
                java.lang.reflect.Method m = PSRegion.class.getMethod("fromLocation", org.bukkit.Location.class);
                Object result = m.invoke(null, location);
                return result != null;
            }
        } catch (Throwable t) {
            if (plugin.getConfigManager() != null && plugin.getConfigManager().isDebug()) {
                plugin.getLogger().warning("PS region lookup failed: " + t.getMessage());
            }
            return false;
        }
    }
}
