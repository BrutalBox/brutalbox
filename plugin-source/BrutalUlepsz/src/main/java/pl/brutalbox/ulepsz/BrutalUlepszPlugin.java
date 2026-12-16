package pl.brutalbox.ulepsz;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class BrutalUlepszPlugin extends JavaPlugin {

    private Economy economy;
    private UpgradeManager upgradeManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        setupEconomy();

        this.upgradeManager = new UpgradeManager(this);
        this.upgradeManager.loadTiers();

        var command = getCommand("ulepsz");
        if (command != null) {
            var executor = new UlepszCommand(this, upgradeManager);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        Bukkit.getPluginManager().registerEvents(new UpgradeGuiListener(this, upgradeManager), this);
        getLogger().info("Uruchomiono " + getName() + " dla serwera BrutalBox (Paper 26.4)!");
    }

    private void setupEconomy() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            getLogger().warning("Brak pluginu Vault — ulepszenia będą wymagać tylko Odłamków Lodu.");
            return;
        }
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            this.economy = rsp.getProvider();
        }
    }

    public Economy getEconomy() {
        return economy;
    }

    public UpgradeManager getUpgradeManager() {
        return upgradeManager;
    }
}
