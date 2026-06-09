package vehector.nextenchantscontrol.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import vehector.nextenchantscontrol.NextEnchantsControl;
import vehector.nextenchantscontrol.managers.ConfigManager;
import vehector.nextenchantscontrol.util.TextUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * /nextenchants ( /nec ) command:
 *   reload
 *   list
 *   info
 *   block   ps             <enchant>
 *   block   wg <region>    <enchant>
 *   unblock ps             <enchant>
 *   unblock wg <region>    <enchant>
 */
public class NextEnchantsCommand implements CommandExecutor, TabCompleter {

    private final NextEnchantsControl plugin;

    public NextEnchantsCommand(NextEnchantsControl plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("nextenchants.admin")) {
            TextUtil.send(sender, plugin.getConfigManager().message("no-permission"));
            return true;
        }
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> doReload(sender);
            case "list"   -> doList(sender);
            case "info"   -> doInfo(sender);
            case "block"  -> doBlock(sender, args);
            case "unblock"-> doUnblock(sender, args);
            default -> TextUtil.send(sender, plugin.getConfigManager().message("unknown-command"));
        }
        return true;
    }

    // -----------------------------------------------------------------

    private void sendHelp(CommandSender sender) {
        TextUtil.send(sender, "&8&m----&r &bNextEnchantsControl &8&m----");
        TextUtil.send(sender, "&e/nextenchants reload &7- reload config");
        TextUtil.send(sender, "&e/nextenchants list &7- list all blocked enchants");
        TextUtil.send(sender, "&e/nextenchants info &7- show hooked plugins");
        TextUtil.send(sender, "&e/nextenchants block ps <enchant>");
        TextUtil.send(sender, "&e/nextenchants block wg <region> <enchant>");
        TextUtil.send(sender, "&e/nextenchants unblock ps <enchant>");
        TextUtil.send(sender, "&e/nextenchants unblock wg <region> <enchant>");
    }

    private void doReload(CommandSender sender) {
        plugin.getConfigManager().load();
        plugin.getBlockerService().shutdown();
        plugin.getBlockerService().start();
        for (Player p : Bukkit.getOnlinePlayers()) {
            plugin.getBlockerService().process(p, false);
        }
        TextUtil.send(sender, plugin.getConfigManager().message("reloaded"));
    }

    private void doInfo(CommandSender sender) {
        TextUtil.send(sender, "&8&m----&r &bNextEnchantsControl &7v" + plugin.getDescription().getVersion() + " &8&m----");
        TextUtil.send(sender, "&7WorldGuard      : " + (plugin.getWorldGuardHook().isAvailable() ? "&aHOOKED" : "&cNOT PRESENT"));
        TextUtil.send(sender, "&7ProtectionStones: " + (plugin.getProtectionStonesHook().isAvailable() ? "&aHOOKED" : "&cNOT PRESENT"));
        TextUtil.send(sender, "&7EcoEnchants     : " + (Bukkit.getPluginManager().getPlugin("EcoEnchants") != null ? "&aDETECTED" : "&cNOT PRESENT"));
        TextUtil.send(sender, "&7AdvancedEnchants: " + (Bukkit.getPluginManager().getPlugin("AdvancedEnchantments") != null ? "&aDETECTED" : "&cNOT PRESENT"));
        TextUtil.send(sender, "&7Scan interval   : &f" + plugin.getConfigManager().getScanInterval() + " ticks");
    }

    private void doList(CommandSender sender) {
        ConfigManager cm = plugin.getConfigManager();
        TextUtil.send(sender, cm.message("list-header"));

        String psLine = cm.message("list-protectionstones");
        if (psLine != null && !psLine.isEmpty()) {
            String enchants = cm.getPsBlocked().isEmpty()
                    ? "&8(none)"
                    : String.join("&7, &f", cm.getPsBlocked());
            TextUtil.send(sender, psLine.replace("%enchants%", enchants));
        }

        Map<String, Set<String>> wg = cm.getWgBlocked();
        if (wg.isEmpty()) {
            TextUtil.send(sender, "&7WG regions: &8(none configured)");
        } else {
            String tpl = cm.message("list-worldguard-region");
            for (Map.Entry<String, Set<String>> e : wg.entrySet()) {
                String enchants = e.getValue().isEmpty()
                        ? "&8(none)"
                        : String.join("&7, &f", e.getValue());
                TextUtil.send(sender, tpl
                        .replace("%region%", e.getKey())
                        .replace("%enchants%", enchants));
            }
        }
    }

    private void doBlock(CommandSender sender, String[] args) {
        // block ps <enchant>
        // block wg <region> <enchant>
        if (args.length < 3) {
            TextUtil.send(sender, "&cUsage: /nextenchants block <ps|wg> [region] <enchant>");
            return;
        }
        String type = args[1].toLowerCase(Locale.ROOT);
        ConfigManager cm = plugin.getConfigManager();

        if (type.equals("ps")) {
            String enchant = args[2];
            boolean added = cm.addToProtectionStones(enchant);
            send(sender, added ? "added" : "already-present", "ProtectionStones (global)", enchant);
        } else if (type.equals("wg")) {
            if (args.length < 4) {
                TextUtil.send(sender, "&cUsage: /nextenchants block wg <region> <enchant>");
                return;
            }
            String region  = args[2];
            String enchant = args[3];
            boolean added = cm.addToWorldGuardRegion(region, enchant);
            send(sender, added ? "added" : "already-present", "WG:" + region.toLowerCase(Locale.ROOT), enchant);
        } else {
            TextUtil.send(sender, "&cUnknown type. Use &eps&c or &ewg&c.");
            return;
        }
        // re-evaluate online players
        for (Player p : Bukkit.getOnlinePlayers()) {
            plugin.getBlockerService().process(p, false);
        }
    }

    private void doUnblock(CommandSender sender, String[] args) {
        if (args.length < 3) {
            TextUtil.send(sender, "&cUsage: /nextenchants unblock <ps|wg> [region] <enchant>");
            return;
        }
        String type = args[1].toLowerCase(Locale.ROOT);
        ConfigManager cm = plugin.getConfigManager();

        if (type.equals("ps")) {
            String enchant = args[2];
            boolean removed = cm.removeFromProtectionStones(enchant);
            send(sender, removed ? "removed" : "not-present", "ProtectionStones (global)", enchant);
        } else if (type.equals("wg")) {
            if (args.length < 4) {
                TextUtil.send(sender, "&cUsage: /nextenchants unblock wg <region> <enchant>");
                return;
            }
            String region  = args[2];
            String enchant = args[3];
            boolean removed = cm.removeFromWorldGuardRegion(region, enchant);
            send(sender, removed ? "removed" : "not-present", "WG:" + region.toLowerCase(Locale.ROOT), enchant);
        } else {
            TextUtil.send(sender, "&cUnknown type. Use &eps&c or &ewg&c.");
            return;
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            plugin.getBlockerService().process(p, false);
        }
    }

    private void send(CommandSender sender, String key, String target, String enchant) {
        String tpl = plugin.getConfigManager().message(key);
        if (tpl == null) tpl = "";
        TextUtil.send(sender, tpl
                .replace("%target%", target)
                .replace("%enchant%", enchant.toLowerCase(Locale.ROOT)));
    }

    // -----------------------------------------------------------------

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("nextenchants.admin")) return List.of();

        if (args.length == 1) {
            return filter(Arrays.asList("reload", "list", "info", "block", "unblock"), args[0]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("block") || args[0].equalsIgnoreCase("unblock"))) {
            return filter(Arrays.asList("ps", "wg"), args[1]);
        }
        if (args.length == 3 && (args[0].equalsIgnoreCase("block") || args[0].equalsIgnoreCase("unblock"))) {
            if (args[1].equalsIgnoreCase("wg")) {
                List<String> ids = new ArrayList<>(plugin.getConfigManager().getWgBlocked().keySet());
                return filter(ids, args[2]);
            }
            if (args[1].equalsIgnoreCase("ps")) {
                return filter(commonEnchantSuggestions(), args[2]);
            }
        }
        if (args.length == 4 && (args[0].equalsIgnoreCase("block") || args[0].equalsIgnoreCase("unblock"))
                && args[1].equalsIgnoreCase("wg")) {
            return filter(commonEnchantSuggestions(), args[3]);
        }
        return List.of();
    }

    private List<String> commonEnchantSuggestions() {
        List<String> list = new ArrayList<>(Arrays.asList(
                "sharpness", "smite", "bane_of_arthropods", "knockback", "fire_aspect",
                "looting", "sweeping_edge", "protection", "fire_protection",
                "feather_falling", "blast_protection", "projectile_protection", "thorns",
                "efficiency", "silk_touch", "unbreaking", "fortune", "power", "punch",
                "flame", "infinity", "mending",
                // EcoEnchants
                "telekinesis", "drill", "voidhook",
                // AdvancedEnchantments
                "blast", "lifesteal", "freeze"
        ));
        return list;
    }

    private List<String> filter(List<String> in, String prefix) {
        String p = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        return in.stream()
                .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(p))
                .collect(Collectors.toList());
    }
}
