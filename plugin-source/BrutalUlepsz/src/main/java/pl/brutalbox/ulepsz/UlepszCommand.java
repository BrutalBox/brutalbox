package pl.brutalbox.ulepsz;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class UlepszCommand implements CommandExecutor, TabCompleter {

    private final BrutalUlepszPlugin plugin;
    private final UpgradeManager upgradeManager;

    public UlepszCommand(BrutalUlepszPlugin plugin, UpgradeManager upgradeManager) {
        this.plugin = plugin;
        this.upgradeManager = upgradeManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        var mm = upgradeManager.miniMessage();
        String prefix = plugin.getConfig().getString("messages.prefix", "");

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("brutalulepsz.admin")) {
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            plugin.reloadConfig();
            upgradeManager.loadTiers();
            sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.reloaded", "")));
            return true;
        }

        if (args.length >= 3 && args[0].equalsIgnoreCase("giveodlamek")) {
            if (!sender.hasPermission("brutalulepsz.admin")) {
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(mm.deserialize(prefix + "<#EF4444>Nie znaleziono gracza online."));
                return true;
            }
            int amount;
            try {
                amount = Math.max(1, Integer.parseInt(args[2]));
            } catch (NumberFormatException e) {
                sender.sendMessage(mm.deserialize(prefix + "<#EF4444>Podaj poprawną liczbę całkowitą."));
                return true;
            }
            target.getInventory().addItem(upgradeManager.createShardItem(amount));
            sender.sendMessage(mm.deserialize(prefix + "<#38BDF8>Nadano x" + amount + " odłamków graczowi <#E0F2FE>" + target.getName()));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.only-players", "")));
            return true;
        }

        if (!player.hasPermission("brutalulepsz.use")) {
            player.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
            return true;
        }

        UpgradeGuiListener.openMenu(plugin, upgradeManager, player);
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                               @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1 && sender.hasPermission("brutalulepsz.admin")) {
            return List.of("reload", "giveodlamek");
        }
        return List.of();
    }
}
