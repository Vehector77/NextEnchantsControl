package vehector.nextenchantscontrol.managers;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
<<<<<<< HEAD
import org.bukkit.Registry;
=======
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
<<<<<<< HEAD
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
=======
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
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
<<<<<<< HEAD
 *   - Restores enchantments/lore that were previously stripped (PDC tags).
 *   - Strips blocked enchantments from items if the player is currently
 *     standing in a configured region.
 *
 * IMPORTANT - storage format (v1.1):
 *   We do NOT store the full original ItemStack anymore. Instead we save
 *   ONLY what we removed (enchant key|level, and exact lore lines). On
 *   restore we apply those changes on top of the *current* item. This way
 *   any modifications the player made while inside the region (e.g. adding
 *   an unrelated custom enchant via AdvancedEnchantments / anvil) survive.
=======
 *   - Restores items that were previously stripped (PDC tag {@link #PDC_KEY_ORIGINAL}).
 *   - Strips blocked enchantments from items if the player is currently
 *     standing in a configured region.
 *
 * Stripping is done by serialising the *original* ItemStack into the new
 * ItemStack's PersistentDataContainer, then removing the blocked
 * enchantments (and matching lore lines, used as a best-effort fallback for
 * lore-based custom enchant plugins such as AdvancedEnchantments).
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
 */
public class EnchantBlockerService {

    private final NextEnchantsControl plugin;
<<<<<<< HEAD

    /** Legacy v1.0 key - still read for backwards compatibility, never written anymore. */
    private final NamespacedKey legacyKeyOriginal;
    /** v1.1 - removed enchants, format: "namespace:key|level,namespace:key|level,..." */
    private final NamespacedKey keyEnchants;
    /** v1.1 - removed lore lines, joined with NUL byte. */
    private final NamespacedKey keyLore;

=======
    private final NamespacedKey pdcKeyOriginal;
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
    private BukkitTask scanTask;

    /** Last message time per player (ms) - defensive cooldown backstop */
    private final Map<UUID, Long> lastMsg = new ConcurrentHashMap<>();

    /** Last computed blocked-enchant set per player.
     *  Drives both the performance early-exit and the "notify once per entry" logic. */
    private final Map<UUID, Set<String>> lastBlocked = new ConcurrentHashMap<>();

    /** Players that currently have at least one stripped item in their inventory. */
    private final Set<UUID> hasStripped = ConcurrentHashMap.newKeySet();

<<<<<<< HEAD
    public static final String PDC_KEY_ORIGINAL = "nec_original"; // legacy
    public static final String PDC_KEY_ENCH = "nec_stripped_ench";
    public static final String PDC_KEY_LORE = "nec_stripped_lore";

    private static final String LORE_SEP = "\u0001"; // unlikely to occur in lore

    public EnchantBlockerService(NextEnchantsControl plugin) {
        this.plugin = plugin;
        this.legacyKeyOriginal = new NamespacedKey(plugin, PDC_KEY_ORIGINAL);
        this.keyEnchants = new NamespacedKey(plugin, PDC_KEY_ENCH);
        this.keyLore = new NamespacedKey(plugin, PDC_KEY_LORE);
=======
    public static final String PDC_KEY_ORIGINAL = "nec_original";

    public EnchantBlockerService(NextEnchantsControl plugin) {
        this.plugin = plugin;
        this.pdcKeyOriginal = new NamespacedKey(plugin, PDC_KEY_ORIGINAL);
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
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
<<<<<<< HEAD
        for (Player p : Bukkit.getOnlinePlayers()) {
            try { restoreAll(p); } catch (Throwable ignored) {}
=======
        // restore every online player's items so we don't leave items stripped on disable
        for (Player p : Bukkit.getOnlinePlayers()) {
            try {
                restoreAll(p);
            } catch (Throwable ignored) {}
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
        }
        lastBlocked.clear();
        hasStripped.clear();
        lastMsg.clear();
    }

<<<<<<< HEAD
=======
    /** Clear all cached state for a player (call on quit). */
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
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
<<<<<<< HEAD
    }

=======
        // armour + offhand are part of contents in 1.21
    }

    /** Default entry point (does NOT allow early-exit). */
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
    public void process(Player player, boolean notifyOnNewBlock) {
        process(player, notifyOnNewBlock, false);
    }

<<<<<<< HEAD
=======
    /**
     * Main per-player tick.
     *
     * @param player              the player
     * @param notifyOnNewBlock    whether to send the chat notification when entering a blocking region
     * @param allowEarlyExit      when true, skip all work if the player's blocked set hasn't changed
     *                            since last process(). Used by hot-path callers like {@code onMove}.
     */
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
    public void process(Player player, boolean notifyOnNewBlock, boolean allowEarlyExit) {
        if (player == null || !player.isOnline()) return;
        UUID uuid = player.getUniqueId();

        if (player.hasPermission("nextenchants.bypass")) {
<<<<<<< HEAD
            if (hasStripped.contains(uuid)) restoreAll(player);
=======
            if (hasStripped.contains(uuid)) {
                restoreAll(player);
            }
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
            lastBlocked.remove(uuid);
            return;
        }

        Set<String> blocked = computeBlockedAt(player.getLocation());
        Set<String> prev = lastBlocked.getOrDefault(uuid, Collections.emptySet());

<<<<<<< HEAD
        if (allowEarlyExit && blocked.equals(prev)) return;
        if (blocked.isEmpty() && prev.isEmpty() && !hasStripped.contains(uuid)) return;
=======
        // Fast path 1: caller allows early-exit and the blocked set hasn't changed.
        // This is the main optimisation: walking inside the same region == zero work.
        if (allowEarlyExit && blocked.equals(prev)) {
            return;
        }

        // Fast path 2: nothing to do at all (no blocks here, no blocks before, no stripped items).
        if (blocked.isEmpty() && prev.isEmpty() && !hasStripped.contains(uuid)) {
            return;
        }
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de

        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();
        boolean changed = false;
        boolean stillStripped = false;
        String firstJustBlockedName = null;

        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType().isAir()) continue;

<<<<<<< HEAD
            // Step 1: always restore first (no-op if not stripped). This adds back any
            // previously-stripped enchants/lore to the CURRENT item, preserving anything
            // the player added in the meantime.
=======
            // Step 1: always restore first (no-op if not stripped)
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
            ItemStack working = restoreIfStripped(item);

            // Step 2: if there are blocked enchants here, strip them
            if (!blocked.isEmpty()) {
                StripResult result = stripBlocked(working, blocked);
                if (result.changed) {
                    contents[i] = result.item;
                    changed = true;
                    stillStripped = true;
<<<<<<< HEAD
                    if (firstJustBlockedName == null) firstJustBlockedName = result.firstBlockedName;
=======
                    if (firstJustBlockedName == null) {
                        firstJustBlockedName = result.firstBlockedName;
                    }
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
                    continue;
                }
            }
            if (working != item) {
                contents[i] = working;
                changed = true;
            }
        }

<<<<<<< HEAD
        if (changed) inv.setContents(contents);
=======
        if (changed) {
            inv.setContents(contents);
        }
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de

        if (stillStripped) hasStripped.add(uuid);
        else hasStripped.remove(uuid);

<<<<<<< HEAD
        if (notifyOnNewBlock && firstJustBlockedName != null) {
            boolean hasNewBlock = false;
            for (String b : blocked) {
                if (!prev.contains(b)) { hasNewBlock = true; break; }
            }
            if (hasNewBlock) notify(player, firstJustBlockedName);
        }

        if (blocked.isEmpty()) lastBlocked.remove(uuid);
        else if (!blocked.equals(prev)) lastBlocked.put(uuid, new HashSet<>(blocked));
=======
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
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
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

<<<<<<< HEAD
    /**
     * If the item was previously stripped by this plugin, re-adds the stripped
     * enchantments / lore lines onto the CURRENT item (preserving any new
     * modifications the player made while stripped). Returns the (possibly new)
     * ItemStack. If nothing was stripped, returns the input item unchanged.
     */
=======
    /** If the item was previously stripped by this plugin, returns the original. */
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
    private ItemStack restoreIfStripped(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return item;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
<<<<<<< HEAD

        boolean hasNew = pdc.has(keyEnchants, PersistentDataType.STRING)
                       || pdc.has(keyLore, PersistentDataType.STRING);
        boolean hasLegacy = pdc.has(legacyKeyOriginal, PersistentDataType.BYTE_ARRAY);

        if (!hasNew && !hasLegacy) return item;

        ItemStack working = item.clone();
        ItemMeta wmeta = working.getItemMeta();
        if (wmeta == null) return item;
        PersistentDataContainer wpdc = wmeta.getPersistentDataContainer();

        // --- v1.1 format: add back removed enchants / lore on top of current item ---
        if (hasNew) {
            String enchData = wpdc.get(keyEnchants, PersistentDataType.STRING);
            if (enchData != null && !enchData.isEmpty()) {
                for (String entry : enchData.split(",")) {
                    if (entry.isEmpty()) continue;
                    int sep = entry.lastIndexOf('|');
                    if (sep < 0) continue;
                    String keyStr = entry.substring(0, sep);
                    String lvlStr = entry.substring(sep + 1);
                    try {
                        NamespacedKey k = NamespacedKey.fromString(keyStr);
                        if (k == null) continue;
                        Enchantment ench = Registry.ENCHANTMENT.get(k);
                        if (ench == null) continue;
                        int level = Integer.parseInt(lvlStr);
                        if (wmeta instanceof EnchantmentStorageMeta esm) {
                            esm.addStoredEnchant(ench, level, true);
                        } else {
                            wmeta.addEnchant(ench, level, true);
                        }
                    } catch (Throwable t) {
                        if (plugin.getConfigManager().isDebug()) {
                            plugin.getLogger().warning("Failed to restore enchant entry '" + entry + "': " + t.getMessage());
                        }
                    }
                }
            }

            String loreData = wpdc.get(keyLore, PersistentDataType.STRING);
            if (loreData != null && !loreData.isEmpty()) {
                List<String> lore = wmeta.hasLore() ? new ArrayList<>(wmeta.getLore()) : new ArrayList<>();
                for (String line : loreData.split(LORE_SEP, -1)) {
                    if (!lore.contains(line)) lore.add(line);
                }
                wmeta.setLore(lore);
            }

            wpdc.remove(keyEnchants);
            wpdc.remove(keyLore);
            working.setItemMeta(wmeta);
            return working;
        }

        // --- v1.0 legacy fallback: deserialize the whole original ItemStack ---
        // We try to preserve modifications by overlaying the legacy original WITH
        // any enchants/lore the current item has that aren't in the legacy original.
        try {
            byte[] bytes = wpdc.get(legacyKeyOriginal, PersistentDataType.BYTE_ARRAY);
            ItemStack legacyOriginal = ItemStack.deserializeBytes(bytes);
            legacyOriginal.setAmount(working.getAmount());

            // Overlay: copy non-conflicting enchants from the current (possibly modified) item
            ItemMeta origMeta = legacyOriginal.getItemMeta();
            if (origMeta != null) {
                for (Map.Entry<Enchantment, Integer> e : working.getEnchantments().entrySet()) {
                    if (!origMeta.hasEnchant(e.getKey())) {
                        origMeta.addEnchant(e.getKey(), e.getValue(), true);
                    }
                }
                if (working.getItemMeta() instanceof EnchantmentStorageMeta wesm
                        && origMeta instanceof EnchantmentStorageMeta oesm) {
                    for (Map.Entry<Enchantment, Integer> e : wesm.getStoredEnchants().entrySet()) {
                        if (!oesm.hasStoredEnchant(e.getKey())) {
                            oesm.addStoredEnchant(e.getKey(), e.getValue(), true);
                        }
                    }
                }
                // Overlay any extra lore lines the player may have added
                if (working.getItemMeta() != null && working.getItemMeta().hasLore()) {
                    List<String> currentLore = working.getItemMeta().getLore();
                    List<String> origLore = origMeta.hasLore()
                            ? new ArrayList<>(origMeta.getLore()) : new ArrayList<>();
                    for (String line : currentLore) {
                        if (!origLore.contains(line)) origLore.add(line);
                    }
                    origMeta.setLore(origLore);
                }
                origMeta.getPersistentDataContainer().remove(legacyKeyOriginal);
                legacyOriginal.setItemMeta(origMeta);
            }
            return legacyOriginal;
        } catch (Throwable t) {
            if (plugin.getConfigManager().isDebug()) {
                plugin.getLogger().warning("Failed to restore legacy stripped item: " + t.getMessage());
            }
            // best effort: remove the broken tag so we don't keep failing
            wpdc.remove(legacyKeyOriginal);
            working.setItemMeta(wmeta);
            return working;
=======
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
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
        }
    }

    private static class StripResult {
        ItemStack item;
        boolean changed;
        String firstBlockedName;
    }

    /**
     * Returns a (possibly new) ItemStack with all blocked enchantments removed.
<<<<<<< HEAD
     * Stores the removed enchants + lore in the item's PDC so they can be
     * re-applied on restore, WITHOUT losing any modifications the player made
     * to the item in the meantime.
=======
     * If anything was removed, the original is serialised into the new item's PDC
     * under {@link #PDC_KEY_ORIGINAL}.
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
     */
    private StripResult stripBlocked(ItemStack item, Set<String> blocked) {
        StripResult r = new StripResult();
        r.item = item;
        r.changed = false;
        if (item == null || item.getType().isAir() || blocked.isEmpty()) return r;

<<<<<<< HEAD
=======
        ItemStack original = item.clone();
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
        ItemStack working = item.clone();
        ItemMeta meta = working.getItemMeta();
        if (meta == null) return r;

        List<String> blockedNamesFound = new ArrayList<>();
<<<<<<< HEAD
        // Accumulate what we strip so we can store it for later restoration
        List<String> removedEnchEntries = new ArrayList<>();
        List<String> removedLoreLines = new ArrayList<>();

        // 1) Remove matching Bukkit enchantments (vanilla + EcoEnchants etc.)
        Map<Enchantment, Integer> enchants = new HashMap<>(working.getEnchantments());
        if (meta instanceof EnchantmentStorageMeta esm) {
            enchants.putAll(esm.getStoredEnchants());
        }
        for (Map.Entry<Enchantment, Integer> e : enchants.entrySet()) {
            Enchantment ench = e.getKey();
            String key = ench.getKey().getKey().toLowerCase(Locale.ROOT);
            String fullKey = ench.getKey().toString().toLowerCase(Locale.ROOT);
            String normalKey = plugin.getConfigManager().normalize(key);
            String normalFull = plugin.getConfigManager().normalize(fullKey);
            if (blocked.contains(normalKey) || blocked.contains(normalFull)) {
                int level = e.getValue();
                if (meta instanceof EnchantmentStorageMeta esm
=======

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
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
                        && esm.hasStoredEnchant(ench)) {
                    esm.removeStoredEnchant(ench);
                }
                working.removeEnchantment(ench);
                blockedNamesFound.add(prettifyEnchantName(key));
<<<<<<< HEAD
                removedEnchEntries.add(ench.getKey().toString() + "|" + level);
            }
        }
=======
            }
        }
        // Re-fetch meta (removeEnchantment can mutate the underlying meta)
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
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
<<<<<<< HEAD
                    if (matchesLoreToken(stripped, blockedId)) {
                        removedLoreLines.add(raw);
=======
                    // require a word-boundary match so "blast" won't match "blast_protection" by accident
                    if (matchesLoreToken(stripped, blockedId)) {
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
                        lore.remove(i);
                        loreChanged = true;
                        blockedNamesFound.add(prettifyEnchantName(blockedId));
                        break;
                    }
                }
            }
<<<<<<< HEAD
            if (loreChanged) meta.setLore(lore);
        }

        if (blockedNamesFound.isEmpty()) return r;

        // 3) Persist what we removed (NOT the full item) so future restores
        //    don't clobber anything the player adds in the meantime.
        try {
            PersistentDataContainer pdc = meta.getPersistentDataContainer();

            // Merge with any pre-existing stripped data (could happen if a player
            // walked from one blocking region into a stricter blocking region).
            if (pdc.has(keyEnchants, PersistentDataType.STRING)) {
                String prev = pdc.get(keyEnchants, PersistentDataType.STRING);
                if (prev != null && !prev.isEmpty()) {
                    // Prepend previously-stripped entries
                    List<String> merged = new ArrayList<>();
                    for (String s : prev.split(",")) if (!s.isEmpty()) merged.add(s);
                    for (String s : removedEnchEntries) if (!merged.contains(s)) merged.add(s);
                    removedEnchEntries = merged;
                }
            }
            if (pdc.has(keyLore, PersistentDataType.STRING)) {
                String prev = pdc.get(keyLore, PersistentDataType.STRING);
                if (prev != null && !prev.isEmpty()) {
                    List<String> merged = new ArrayList<>();
                    for (String s : prev.split(LORE_SEP, -1)) merged.add(s);
                    for (String s : removedLoreLines) if (!merged.contains(s)) merged.add(s);
                    removedLoreLines = merged;
                }
            }

            if (!removedEnchEntries.isEmpty()) {
                pdc.set(keyEnchants, PersistentDataType.STRING, String.join(",", removedEnchEntries));
            }
            if (!removedLoreLines.isEmpty()) {
                pdc.set(keyLore, PersistentDataType.STRING, String.join(LORE_SEP, removedLoreLines));
            }
            // Clean up any legacy tag (we use v1.1 format now)
            pdc.remove(legacyKeyOriginal);
        } catch (Throwable t) {
            if (plugin.getConfigManager().isDebug()) {
                plugin.getLogger().warning("Failed to persist stripped data: " + t.getMessage());
=======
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
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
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
<<<<<<< HEAD
        String needle = blockedId.replace('_', ' ').toLowerCase(Locale.ROOT);
        int idx = loweredStrippedLine.indexOf(needle);
        if (idx < 0) return false;
=======
        // Normalise the id: replace "_" with " " so "fire_aspect" matches "Fire Aspect"
        String needle = blockedId.replace('_', ' ').toLowerCase(Locale.ROOT);
        int idx = loweredStrippedLine.indexOf(needle);
        if (idx < 0) return false;
        // word-boundary check
>>>>>>> 3021776453eb177feb4ce7c21fd590ba270632de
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
