package pl.brutalbox.ogloszenia;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class OgloszeniaCommand implements CommandExecutor, TabCompleter {

    private final BrutalOgloszeniaPlugin plugin;

    public OgloszeniaCommand(BrutalOgloszeniaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        var mm = plugin.miniMessage();
        String prefix = plugin.getConfig().getString("settings.prefix", "");

        if (command.getName().equalsIgnoreCase("ogloszenie")) {
            if (!sender.hasPermission("brutalogloszenia.admin")) {
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            if (args.length == 0) {
                sender.sendMessage(mm.deserialize(prefix + "<#38BDF8>Użycie: /ogloszenie <treść wiadomości>"));
                return true;
            }
            plugin.broadcastManual(String.join(" ", args));
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("brutalogloszenia.admin")) {
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.no-permission", "")));
                return true;
            }
            plugin.reloadAnnouncements();
            sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.reloaded", "")));
            return true;
        }

        if (sender instanceof Player player) {
            boolean enabled = plugin.toggleMute(player.getUniqueId());
            String msg = plugin.getConfig().getString(enabled ? "messages.toggled-on" : "messages.toggled-off", "");
            player.sendMessage(mm.deserialize(prefix + msg));
        }
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                               @NotNull String alias, @NotNull String[] args) {
        if (command.getName().equalsIgnoreCase("ogloszenia") && args.length == 1) {
            return sender.hasPermission("brutalogloszenia.admin")
                    ? List.of("toggle", "reload")
                    : List.of("toggle");
        }
        return List.of();
    }
}
