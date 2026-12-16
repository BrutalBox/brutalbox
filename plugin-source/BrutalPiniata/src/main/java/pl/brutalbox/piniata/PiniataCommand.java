package pl.brutalbox.piniata;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class PiniataCommand implements CommandExecutor, TabCompleter {

    private final BrutalPiniataPlugin plugin;
    private final PiniataManager manager;

    public PiniataCommand(BrutalPiniataPlugin plugin, PiniataManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        var mm = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage();
        String prefix = plugin.getConfig().getString("messages.prefix", "");

        if (!sender.hasPermission("brutalpiniata.admin")) {
            sender.sendMessage(mm.deserialize(prefix + "<#EF4444>Brak uprawnień!"));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(mm.deserialize(prefix + "<#38BDF8>Użycie: /piniata <start|stop|setspawn|reload>"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "start" -> {
                if (!manager.startEvent()) {
                    sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.already-running", "")));
                }
            }
            case "stop" -> {
                if (!manager.isRunning()) {
                    sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.not-running", "")));
                } else {
                    manager.stopEvent(true);
                }
            }
            case "setspawn" -> {
                if (sender instanceof Player player) {
                    var loc = player.getLocation();
                    plugin.getConfig().set("spawn.world", loc.getWorld().getName());
                    plugin.getConfig().set("spawn.x", loc.getX());
                    plugin.getConfig().set("spawn.y", loc.getY());
                    plugin.getConfig().set("spawn.z", loc.getZ());
                    plugin.saveConfig();
                    sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.spawn-set", "")));
                }
            }
            case "reload" -> {
                plugin.reloadConfig();
                manager.startAutoScheduler();
                sender.sendMessage(mm.deserialize(prefix + plugin.getConfig().getString("messages.reloaded", "")));
            }
            default -> sender.sendMessage(mm.deserialize(prefix + "<#38BDF8>Użycie: /piniata <start|stop|setspawn|reload>"));
        }
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                               @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1 && sender.hasPermission("brutalpiniata.admin")) {
            return List.of("start", "stop", "setspawn", "reload");
        }
        return List.of();
    }
}
