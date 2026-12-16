package pl.brutalbox.skrzynki;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class SkrzynkiCommand implements CommandExecutor, TabCompleter {

    private final BrutalSkrzynkiPlugin plugin;
    private final CrateManager crateManager;

    public SkrzynkiCommand(BrutalSkrzynkiPlugin plugin, CrateManager crateManager) {
        this.plugin = plugin;
        this.crateManager = crateManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        var mm = crateManager.miniMessage();
        String prefix = plugin.getConfig().getString("messages.prefix", "");

        if (args.length >= 4 && args[0].equalsIgnoreCase("givekey")) {
            if (!sender.hasPermission("brutalskrzynki.admin")) {
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            var crateOpt = crateManager.getCrate(args[2]);
            if (target == null || crateOpt.isEmpty()) {
                sender.sendMessage(mm.deserialize(prefix + "<#EF4444>Nieprawidłowy gracz lub nazwa skrzynki."));
                return true;
            }
            int amount = 1;
            try {
                amount = Math.max(1, Integer.parseInt(args[3]));
            } catch (NumberFormatException ignored) {
            }

            var crate = crateOpt.get();
            target.getInventory().addItem(crateManager.createKeyItem(crate, amount));
            String msg = plugin.getConfig().getString("messages.key-given", "")
                    .replace("%amount%", String.valueOf(amount))
                    .replace("%key%", crate.keyNameRaw());
            target.sendMessage(mm.deserialize(prefix + msg));
            return true;
        }

        if (args.length >= 2 && args[0].equalsIgnoreCase("setblock")) {
            if (!(sender instanceof Player player) || !sender.hasPermission("brutalskrzynki.admin")) {
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            var crateOpt = crateManager.getCrate(args[1]);
            Block targetBlock = player.getTargetBlockExact(5);
            if (crateOpt.isEmpty() || targetBlock == null) {
                sender.sendMessage(mm.deserialize(prefix + "<#EF4444>Spójrz na blok (max 5 kratek) i podaj poprawną nazwę skrzynki."));
                return true;
            }
            crateManager.setCrateBlockLocation(crateOpt.get(), targetBlock);
            String msg = plugin.getConfig().getString("messages.block-set", "")
                    .replace("%crate%", crateOpt.get().displayNameRaw());
            player.sendMessage(mm.deserialize(prefix + msg));
            return true;
        }

        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("brutalskrzynki.admin")) {
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            plugin.reloadConfig();
            crateManager.loadCrates();
            sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.reloaded", "")));
            return true;
        }

        if (sender instanceof Player player) {
            CrateGuiListener.openCratesMenu(plugin, crateManager, player);
        }
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                               @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1 && sender.hasPermission("brutalskrzynki.admin")) {
            return List.of("givekey", "setblock", "reload");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("setblock")) {
            return crateManager.getCrates().stream().map(CrateManager.CrateDef::id).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("givekey")) {
            return crateManager.getCrates().stream().map(CrateManager.CrateDef::id).toList();
        }
        return List.of();
    }
}
