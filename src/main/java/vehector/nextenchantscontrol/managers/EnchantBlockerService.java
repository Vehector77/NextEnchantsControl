package vehector.nextenchantscontrol.managers;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import vehector.nextenchantscontrol.NextEnchantsControl;
import vehector.nextenchantscontrol.util.TextUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Heart of the plugin.
 *
 * Periodically (and on event) iterates every online player's inventory and:
 *   - Restores items that were previously stripped (PDC tag {@link #PDC_KEY_ORIGINAL}).
 *   - Strips blocked enchantments from items if the player is currently
 *     standing in a configured region.
 *
 * Stripping is done by serialising the *original* ItemStack into the new
 * ItemStack's PersistentDataContainer, then removing the blocked
 * enchantments (and matching lore lines, used as a best-effort fallback for
 * lore-based custom enchant plugins such as AdvancedEnchantments).
 */
public class EnchantBlockerService {

    private final NextEnchantsControl plugin;
    private final NamespacedKey pdcKeyOriginal;
    private BukkitTask scanTask;

    /** Last message time per player (ms) - defensive cooldown backstop */
    private final Map<UUID, Long> lastMsg = new ConcurrentHashMap<>();

    /** Last computed blocked-enchant set per player.
     *  Drives both the performance early-exit and the "notify once per entry" logic. */
    private final Map<UUID, Set<String>> lastBlocked = new ConcurrentHashMap<>();

    /** Players that currently have at least one stripped item in their inventory. */
    private final Set<UUID> hasStripped = ConcurrentHashMap.newKeySet();

    public static final String PDC_KEY_ORIGINAL = "nec_original";

    public EnchantBlockerService(NextEnchantsControl plugin) {
        this.plugin = plugin;
        this.pdcKeyOriginal = new NamespacedKey(plugin, PDC_KEY_ORIGINAL);
    }

    public void start() {
        int interval = plugin.getConfigManager().getScanInterval();
        this.scanTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                process(p, false);
            }
        }, interval, interval);
    }

    public void shutdown() {
        if (scanTask != null) {
            scanTask.cancel();
            scanTask = null;
        }
        // restore every online player's items so we don't leave items stripped on disable
        for (Player p : Bukkit.getOnlinePlayers()) {
            try {
                restoreAll(p);
            } catch (Throwable ignored) {}
        }
        lastBlocked.clear();
        hasStripped.clear();
        lastMsg.clear();
    }

    /** Clear all cached state for a player (call on quit). */
    public void clearPlayerState(UUID uuid) {
        lastBlocked.remove(uuid);
        hasStripped.remove(uuid);
        lastMsg.remove(uuid);
    }

    /** Restores any stripped items in this player's inventory, ignoring region state. */
    public void restoreAll(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();
        boolean changed = false;
        for (int i = 0; i < contents.length; i++) {
            ItemStack restored = restoreIfStripped(contents[i]);
            if (restored != contents[i]) {
                contents[i] = restored;
                changed = true;
            }
        }
        if (changed) inv.setContents(contents);
        hasStripped.remove(player.getUniqueId());
        // armour + offhand are part of contents in 1.21
    }

    /** Default entry point (does NOT allow early-exit). */
    public void process(Player player, boolean notifyOnNewBlock) {
        process(player, notifyOnNewBlock, false);
    }

    /**
     * Main per-player tick.
     *
     * @param player              the player
     * @param notifyOnNewBlock    whether to send the chat notification when entering a blocking region
     * @param allowEarlyExit      when true, skip all work if the player's blocked set hasn't changed
     *                            since last process(). Used by hot-path callers like {@code onMove}.
     */
    public void process(Player player, boolean notifyOnNewBlock, boolean allowEarlyExit) {
        if (player == null || !player.isOnline()) return;
        UUID uuid = player.getUniqueId();

        if (player.hasPermission("nextenchants.bypass")) {
            if (hasStripped.contains(uuid)) {
                restoreAll(player);
            }
            lastBlocked.remove(uuid);
            return;
        }

        Set<String> blocked = computeBlockedAt(player.getLocation());
        Set<String> prev = lastBlocked.getOrDefault(uuid, Collections.emptySet());

        // Fast path 1: caller allows early-exit and the blocked set hasn't changed.
        // This is the main optimisation: walking inside the same region == zero work.
        if (allowEarlyExit && blocked.equals(prev)) {
            return;
        }

        // Fast path 2: nothing to do at all (no blocks here, no blocks before, no stripped items).
        if (blocked.isEmpty() && prev.isEmpty() && !hasStripped.contains(uuid)) {
            return;
        }

        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();
        boolean changed = false;
        boolean stillStripped = false;
        String firstJustBlockedName = null;

        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType().isAir()) continue;

            // Step 1: always restore first (no-op if not stripped)
            ItemStack working = restoreIfStripped(item);

            // Step 2: if there are blocked enchants here, strip them
            if (!blocked.isEmpty()) {
                StripResult result = stripBlocked(working, blocked);
                if (result.changed) {
                    contents[i] = result.item;
                    changed = true;
                    stillStripped = true;
                    if (firstJustBlockedName == null) {
                        firstJustBlockedName = result.firstBlockedName;
                    }
                    continue;
                }
            }
            if (working != item) {
                contents[i] = working;
                changed = true;
            }
        }

        if (changed) {
            inv.setContents(contents);
        }

        if (stillStripped) hasStripped.add(uuid);
        else hasStripped.remove(uuid);

        // Notify ONLY when the blocked set has new entries vs the previous one
        // (i.e., the player just entered a region that blocks something new).
        // This delivers "one message per entry" without per-tick spam.
        if (notifyOnNewBlock && firstJustBlockedName != null) {
            boolean hasNewBlock = false;
            for (String b : blocked) {
                if (!prev.contains(b)) {
                    hasNewBlock = true;
                    break;
                }
            }
            if (hasNewBlock) {
                notify(player, firstJustBlockedName);
            }
        }

        // Update cached blocked set
        if (blocked.isEmpty()) {
            lastBlocked.remove(uuid);
        } else if (!blocked.equals(prev)) {
            lastBlocked.put(uuid, new HashSet<>(blocked));
        }
    }

    public Set<String> computeBlockedAt(Location loc) {
        Set<String> wgIds = Collections.emptySet();
        boolean inPs = false;
        if (plugin.getWorldGuardHook().isAvailable()) {
            wgIds = plugin.getWorldGuardHook().getRegionIdsAt(loc);
        }
        if (plugin.getProtectionStonesHook().isAvailable()) {
            inPs = plugin.getProtectionStonesHook().isInsidePsRegion(loc);
        }
        return plugin.getConfigManager().getBlockedFor(wgIds, inPs);
    }

    private void notify(Player player, String enchantName) {
        int cooldown = plugin.getConfigManager().getMessageCooldown();
        long now = System.currentTimeMillis();
        long last = lastMsg.getOrDefault(player.getUniqueId(), 0L);
        if (now - last < cooldown * 1000L) return;
        lastMsg.put(player.getUniqueId(), now);

        String msg = plugin.getConfigManager().message("enchant-blocked");
        if (msg == null || msg.isEmpty()) return;
        msg = msg.replace("%enchant%", enchantName);
        TextUtil.send(player, msg);
    }

    // ---------------------------------------------------------------------
    // Strip / restore primitives
    // ---------------------------------------------------------------------

    /** If the item was previously stripped by this plugin, returns the original. */
    private ItemStack restoreIfStripped(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return item;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (!pdc.has(pdcKeyOriginal, PersistentDataType.BYTE_ARRAY)) {
            return item;
        }
        byte[] bytes = pdc.get(pdcKeyOriginal, PersistentDataType.BYTE_ARRAY);
        if (bytes == null) return item;
        try {
            ItemStack original = ItemStack.deserializeBytes(bytes);
            // Preserve current amount in case it changed in inventory
            original.setAmount(item.getAmount());
            return original;
        } catch (Throwable t) {
            if (plugin.getConfigManager().isDebug()) {
                plugin.getLogger().warning("Failed to deserialize stripped item: " + t.getMessage());
            }
            // best-effort: remove the broken tag so we don't keep failing
            ItemMeta clean = item.getItemMeta();
            if (clean != null) {
                clean.getPersistentDataContainer().remove(pdcKeyOriginal);
                item.setItemMeta(clean);
            }
            return item;
        }
    }

    private static class StripResult {
        ItemStack item;
        boolean changed;
        String firstBlockedName;
    }

    /**
     * Returns a (possibly new) ItemStack with all blocked enchantments removed.
     * If anything was removed, the original is serialised into the new item's PDC
     * under {@link #PDC_KEY_ORIGINAL}.
     */
    private StripResult stripBlocked(ItemStack item, Set<String> blocked) {
        StripResult r = new StripResult();
        r.item = item;
        r.changed = false;
        if (item == null || item.getType().isAir() || blocked.isEmpty()) return r;

        ItemStack original = item.clone();
        ItemStack working = item.clone();
        ItemMeta meta = working.getItemMeta();
        if (meta == null) return r;

        List<String> blockedNamesFound = new ArrayList<>();

        // 1) Remove matching Bukkit enchantments (vanilla + EcoEnchants etc.)
        Map<Enchantment, Integer> enchants = new HashMap<>(working.getEnchantments());
        // include stored enchants on enchanted books
        if (meta instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta) {
            enchants.putAll(((org.bukkit.inventory.meta.EnchantmentStorageMeta) meta).getStoredEnchants());
        }
        for (Map.Entry<Enchantment, Integer> e : enchants.entrySet()) {
            Enchantment ench = e.getKey();
            String key = ench.getKey().getKey().toLowerCase(Locale.ROOT);   // e.g. "sharpness", "telekinesis"
            String fullKey = ench.getKey().toString().toLowerCase(Locale.ROOT); // e.g. "minecraft:sharpness"
            String normalKey = plugin.getConfigManager().normalize(key);
            String normalFull = plugin.getConfigManager().normalize(fullKey);
            if (blocked.contains(normalKey) || blocked.contains(normalFull)) {
                if (meta instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta esm
                        && esm.hasStoredEnchant(ench)) {
                    esm.removeStoredEnchant(ench);
                }
                working.removeEnchantment(ench);
                blockedNamesFound.add(prettifyEnchantName(key));
            }
        }
        // Re-fetch meta (removeEnchantment can mutate the underlying meta)
        meta = working.getItemMeta();
        if (meta == null) return r;

        // 2) Best-effort lore-based stripping for AdvancedEnchantments-style plugins
        if (meta.hasLore()) {
            List<String> lore = new ArrayList<>(meta.getLore());
            boolean loreChanged = false;
            for (int i = lore.size() - 1; i >= 0; i--) {
                String raw = lore.get(i);
                if (raw == null) continue;
                String stripped = ChatColor.stripColor(raw).toLowerCase(Locale.ROOT);
                for (String blockedId : blocked) {
                    // require a word-boundary match so "blast" won't match "blast_protection" by accident
                    if (matchesLoreToken(stripped, blockedId)) {
                        lore.remove(i);
                        loreChanged = true;
                        blockedNamesFound.add(prettifyEnchantName(blockedId));
                        break;
                    }
                }
            }
            if (loreChanged) {
                meta.setLore(lore);
            }
        }

        if (blockedNamesFound.isEmpty()) {
            return r; // nothing changed
        }

        // 3) Store original snapshot in PDC
        try {
            byte[] bytes = original.serializeAsBytes();
            meta.getPersistentDataContainer().set(pdcKeyOriginal, PersistentDataType.BYTE_ARRAY, bytes);
        } catch (Throwable t) {
            if (plugin.getConfigManager().isDebug()) {
                plugin.getLogger().warning("Failed to serialize original item: " + t.getMessage());
            }
        }
        working.setItemMeta(meta);

        r.item = working;
        r.changed = true;
        r.firstBlockedName = blockedNamesFound.get(0);
        return r;
    }

    private boolean matchesLoreToken(String loweredStrippedLine, String blockedId) {
        if (loweredStrippedLine.isEmpty()) return false;
        // Normalise the id: replace "_" with " " so "fire_aspect" matches "Fire Aspect"
        String needle = blockedId.replace('_', ' ').toLowerCase(Locale.ROOT);
        int idx = loweredStrippedLine.indexOf(needle);
        if (idx < 0) return false;
        // word-boundary check
        boolean leftOk  = (idx == 0) || !Character.isLetterOrDigit(loweredStrippedLine.charAt(idx - 1));
        int end = idx + needle.length();
        boolean rightOk = (end >= loweredStrippedLine.length())
                || !Character.isLetterOrDigit(loweredStrippedLine.charAt(end));
        return leftOk && rightOk;
    }

    private static String prettifyEnchantName(String key) {
        if (key == null || key.isEmpty()) return key;
        StringBuilder sb = new StringBuilder();
        for (String part : key.split("_")) {
            if (part.isEmpty()) continue;
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) sb.append(part.substring(1));
            sb.append(' ');
        }
        return sb.toString().trim();
    }
}
