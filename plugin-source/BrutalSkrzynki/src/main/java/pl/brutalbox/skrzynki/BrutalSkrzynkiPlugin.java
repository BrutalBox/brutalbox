package pl.brutalbox.skrzynki;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class BrutalSkrzynkiPlugin extends JavaPlugin {

    private CrateManager crateManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.crateManager = new CrateManager(this);
        this.crateManager.loadCrates();

        var cmd = getCommand("skrzynki");
        if (cmd != null) {
            var executor = new SkrzynkiCommand(this, crateManager);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        Bukkit.getPluginManager().registerEvents(new CrateGuiListener(this, crateManager), this);
        getLogger().info("Uruchomiono BrutalSkrzynki (Paper 26.4)!");
    }
}
