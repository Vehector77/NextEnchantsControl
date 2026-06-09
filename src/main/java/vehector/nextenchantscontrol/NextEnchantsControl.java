package vehector.nextenchantscontrol;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import vehector.nextenchantscontrol.commands.NextEnchantsCommand;
import vehector.nextenchantscontrol.hooks.ProtectionStonesHook;
import vehector.nextenchantscontrol.hooks.WorldGuardHook;
import vehector.nextenchantscontrol.listeners.PlayerListener;
import vehector.nextenchantscontrol.managers.ConfigManager;
import vehector.nextenchantscontrol.managers.EnchantBlockerService;

public final class NextEnchantsControl extends JavaPlugin {

    private static NextEnchantsControl instance;

    private ConfigManager configManager;
    private WorldGuardHook worldGuardHook;
    private ProtectionStonesHook protectionStonesHook;
    private EnchantBlockerService blockerService;

    public static NextEnchantsControl getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;

        // Save default config (config.yml) if not already present
        saveDefaultConfig();

        this.configManager = new ConfigManager(this);
        this.configManager.load();

        // Initialise soft-depend hooks (each one checks for plugin presence internally)
        this.worldGuardHook = new WorldGuardHook(this);
        this.protectionStonesHook = new ProtectionStonesHook(this);

        // Core service that does the stripping / restoring of enchantments
        this.blockerService = new EnchantBlockerService(this);
        this.blockerService.start();

        // Register listener
        Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);

        // Register command
        NextEnchantsCommand command = new NextEnchantsCommand(this);
        if (getCommand("nextenchants") != null) {
            getCommand("nextenchants").setExecutor(command);
            getCommand("nextenchants").setTabCompleter(command);
        }

        getLogger().info("NextEnchantsControl enabled.");
        getLogger().info("WorldGuard      : " + (worldGuardHook.isAvailable() ? "hooked" : "not present"));
        getLogger().info("ProtectionStones: " + (protectionStonesHook.isAvailable() ? "hooked" : "not present"));
        getLogger().info("EcoEnchants     : " + (Bukkit.getPluginManager().getPlugin("EcoEnchants") != null ? "detected" : "not present"));
        getLogger().info("AdvancedEnchants: " + (Bukkit.getPluginManager().getPlugin("AdvancedEnchantments") != null ? "detected" : "not present"));
    }

    @Override
    public void onDisable() {
        if (this.blockerService != null) {
            this.blockerService.shutdown();
        }
        instance = null;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public WorldGuardHook getWorldGuardHook() {
        return worldGuardHook;
    }

    public ProtectionStonesHook getProtectionStonesHook() {
        return protectionStonesHook;
    }

    public EnchantBlockerService getBlockerService() {
        return blockerService;
    }
}
