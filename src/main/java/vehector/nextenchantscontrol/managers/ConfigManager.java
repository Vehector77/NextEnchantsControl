package vehector.nextenchantscontrol.managers;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import vehector.nextenchantscontrol.NextEnchantsControl;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads and exposes the plugin configuration (config.yml).
 * Holds:
 *  - PS global blocked enchants
 *  - WG per-region blocked enchants
 *  - All messages
 *  - General settings
 */
public class ConfigManager {

    private final NextEnchantsControl plugin;

    private boolean psEnabled;
    private final Set<String> psBlocked = new HashSet<>();

    private boolean wgEnabled;
    /** region-id (lowercase) -> set of enchant ids (lowercase) */
    private final Map<String, Set<String>> wgBlocked = new HashMap<>();

    private int scanInterval;
    private int messageCooldown;
    private boolean caseInsensitive;
    private boolean debug;

    private final Map<String, String> messages = new HashMap<>();

    public ConfigManager(NextEnchantsControl plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();

        this.scanInterval     = Math.max(5, cfg.getInt("settings.scan-interval", 20));
        this.messageCooldown  = Math.max(0, cfg.getInt("settings.message-cooldown", 4));
        this.caseInsensitive  = cfg.getBoolean("settings.case-insensitive", true);
        this.debug            = cfg.getBoolean("settings.debug", false);

        // messages
        messages.clear();
        ConfigurationSection msgs = cfg.getConfigurationSection("messages");
        String prefix = msgs != null ? msgs.getString("prefix", "") : "";
        if (msgs != null) {
            for (String key : msgs.getKeys(false)) {
                String value = msgs.getString(key, "");
                if (value == null) value = "";
                value = value.replace("%prefix%", prefix);
                messages.put(key, value);
            }
        }

        // ProtectionStones
        this.psEnabled = cfg.getBoolean("protectionstones.enabled", true);
        psBlocked.clear();
        for (String e : cfg.getStringList("protectionstones.blocked-enchants")) {
            psBlocked.add(normalize(e));
        }

        // WorldGuard
        this.wgEnabled = cfg.getBoolean("worldguard.enabled", true);
        wgBlocked.clear();
        ConfigurationSection wgSec = cfg.getConfigurationSection("worldguard.regions");
        if (wgSec != null) {
            for (String regionId : wgSec.getKeys(false)) {
                List<String> list = wgSec.getStringList(regionId + ".blocked-enchants");
                Set<String> set = new HashSet<>();
                for (String e : list) {
                    set.add(normalize(e));
                }
                wgBlocked.put(regionId.toLowerCase(Locale.ROOT), set);
            }
        }
    }

    public String normalize(String raw) {
        if (raw == null) return "";
        String r = raw.trim();
        // strip the "minecraft:" namespace if present, but keep custom namespaces
        if (r.startsWith("minecraft:")) {
            r = r.substring("minecraft:".length());
        }
        return caseInsensitive ? r.toLowerCase(Locale.ROOT) : r;
    }

    /** Returns the union of enchants blocked at a location (PS global + every WG region the location is in). */
    public Set<String> getBlockedFor(Set<String> wgRegionIds, boolean inPsRegion) {
        Set<String> out = new HashSet<>();
        if (psEnabled && inPsRegion) {
            out.addAll(psBlocked);
        }
        if (wgEnabled && wgRegionIds != null) {
            for (String id : wgRegionIds) {
                Set<String> set = wgBlocked.get(id.toLowerCase(Locale.ROOT));
                if (set != null) out.addAll(set);
            }
        }
        return out;
    }

    public boolean addToProtectionStones(String enchant) {
        String key = normalize(enchant);
        if (psBlocked.contains(key)) return false;
        psBlocked.add(key);
        plugin.getConfig().set("protectionstones.blocked-enchants", new java.util.ArrayList<>(psBlocked));
        plugin.saveConfig();
        return true;
    }

    public boolean removeFromProtectionStones(String enchant) {
        String key = normalize(enchant);
        if (!psBlocked.remove(key)) return false;
        plugin.getConfig().set("protectionstones.blocked-enchants", new java.util.ArrayList<>(psBlocked));
        plugin.saveConfig();
        return true;
    }

    public boolean addToWorldGuardRegion(String region, String enchant) {
        String r = region.toLowerCase(Locale.ROOT);
        String key = normalize(enchant);
        Set<String> set = wgBlocked.computeIfAbsent(r, k -> new HashSet<>());
        if (!set.add(key)) return false;
        plugin.getConfig().set("worldguard.regions." + r + ".blocked-enchants", new java.util.ArrayList<>(set));
        plugin.saveConfig();
        return true;
    }

    public boolean removeFromWorldGuardRegion(String region, String enchant) {
        String r = region.toLowerCase(Locale.ROOT);
        String key = normalize(enchant);
        Set<String> set = wgBlocked.get(r);
        if (set == null || !set.remove(key)) return false;
        plugin.getConfig().set("worldguard.regions." + r + ".blocked-enchants", new java.util.ArrayList<>(set));
        plugin.saveConfig();
        return true;
    }

    public String message(String key) {
        return messages.getOrDefault(key, "");
    }

    public boolean isPsEnabled() { return psEnabled; }
    public boolean isWgEnabled() { return wgEnabled; }
    public Set<String> getPsBlocked() { return Collections.unmodifiableSet(psBlocked); }
    public Map<String, Set<String>> getWgBlocked() {
        // Make returned map immutable but ordered for nicer listing
        Map<String, Set<String>> ordered = new LinkedHashMap<>(wgBlocked);
        return Collections.unmodifiableMap(ordered);
    }
    public int getScanInterval() { return scanInterval; }
    public int getMessageCooldown() { return messageCooldown; }
    public boolean isCaseInsensitive() { return caseInsensitive; }
    public boolean isDebug() { return debug; }
}
