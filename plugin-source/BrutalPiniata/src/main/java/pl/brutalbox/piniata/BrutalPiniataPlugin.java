package pl.brutalbox.piniata;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class BrutalPiniataPlugin extends JavaPlugin {

    private PiniataManager piniataManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.piniataManager = new PiniataManager(this);

        var cmd = getCommand("piniata");
        if (cmd != null) {
            var executor = new PiniataCommand(this, piniataManager);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        Bukkit.getPluginManager().registerEvents(piniataManager, this);
        piniataManager.startAutoScheduler();
        getLogger().info("Uruchomiono BrutalPiniata (Paper 26.4)!");
    }

    @Override
    public void onDisable() {
        if (piniataManager != null) {
            piniataManager.stopEvent(false);
        }
    }
}
