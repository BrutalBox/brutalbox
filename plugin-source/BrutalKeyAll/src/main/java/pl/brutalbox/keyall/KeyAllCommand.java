package pl.brutalbox.keyall;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class KeyAllCommand implements CommandExecutor, TabCompleter {

    private final BrutalKeyAllPlugin plugin;

    public KeyAllCommand(BrutalKeyAllPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        var mm = plugin.miniMessage();
        String prefix = plugin.getConfig().getString("messages.prefix", "");

        if (!sender.hasPermission("brutalkeyall.admin")) {
            sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            plugin.startAutoKeyAllTimer();
            sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.reloaded", "")));
            return true;
        }

        String keyName = args.length >= 1
                ? args[0]
                : plugin.getConfig().getString("keyall.default-key", "Lodowa");

        int amount = plugin.getConfig().getInt("keyall.default-amount", 1);
        if (args.length >= 2) {
            try {
                amount = Math.max(1, Integer.parseInt(args[1]));
            } catch (NumberFormatException ignored) {
            }
        }

        int received = plugin.executeKeyAll(keyName, amount);
        sender.sendMessage(mm.deserialize(prefix + "<#38BDF8>Wysłano klucze do <#E0F2FE>" + received + " <#38BDF8>graczy online."));
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                               @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("brutalkeyall.admin")) return List.of();
        if (args.length == 1) {
            return List.of(plugin.getConfig().getString("keyall.default-key", "Lodowa"), "reload");
        }
        if (args.length == 2) {
            return List.of("1", "2", "5");
        }
        return List.of();
    }
}
