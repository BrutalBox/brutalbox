package pl.brutalbox.ogloszenia;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class BrutalOgloszeniaPlugin extends JavaPlugin {

    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Set<UUID> mutedPlayers = new HashSet<>();
    private final List<String> announcementKeys = new ArrayList<>();
    private int currentIndex = 0;
    private BukkitTask autoTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadAnnouncements();

        var executor = new OgloszeniaCommand(this);
        var cmdMain = getCommand("ogloszenia");
        if (cmdMain != null) {
            cmdMain.setExecutor(executor);
            cmdMain.setTabCompleter(executor);
        }
        var cmdBc = getCommand("ogloszenie");
        if (cmdBc != null) {
            cmdBc.setExecutor(executor);
        }

        getLogger().info("Uruchomiono BrutalOgloszenia (Paper 26.4)!");
    }

    public void reloadAnnouncements() {
        reloadConfig();
        announcementKeys.clear();
        var sec = getConfig().getConfigurationSection("announcements");
        if (sec != null) {
            announcementKeys.addAll(sec.getKeys(false));
        }
        currentIndex = 0;
        startTask();
    }

    private void startTask() {
        if (autoTask != null) autoTask.cancel();
        if (announcementKeys.isEmpty()) return;

        long intervalTicks = Math.max(10, getConfig().getInt("settings.interval-seconds", 90)) * 20L;
        autoTask = Bukkit.getScheduler().runTaskTimer(this, this::broadcastNextAuto, intervalTicks, intervalTicks);
    }

    private void broadcastNextAuto() {
        if (announcementKeys.isEmpty()) return;
        String key = announcementKeys.get(currentIndex % announcementKeys.size());
        currentIndex = (currentIndex + 1) % announcementKeys.size();

        String path = "announcements." + key;
        String border = getConfig().getString("settings.border", "");
        String titleText = getConfig().getString(path + ".title", "");
        boolean showTitle = getConfig().getBoolean(path + ".show-title", false);
        List<String> lines = getConfig().getStringList(path + ".lines");

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (mutedPlayers.contains(player.getUniqueId())) continue;

            if (!border.isBlank()) player.sendMessage(mm.deserialize(border));
            if (!titleText.isBlank()) player.sendMessage(mm.deserialize("  " + titleText));
            for (String line : lines) {
                player.sendMessage(mm.deserialize("  " + line.replace("%player%", player.getName())));
            }
            if (!border.isBlank()) player.sendMessage(mm.deserialize(border));

            if (showTitle) {
                player.showTitle(Title.title(
                        mm.deserialize(titleText),
                        mm.deserialize(lines.isEmpty() ? "" : lines.get(0)),
                        Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(400))
                ));
            }
        }
    }

    public void broadcastManual(String rawMessage) {
        String prefix = getConfig().getString("settings.prefix", "");
        String border = getConfig().getString("settings.border", "");
        String soundName = getConfig().getString("settings.sound", "ENTITY_EXPERIENCE_ORB_PICKUP");

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(mm.deserialize(border));
            player.sendMessage(mm.deserialize(prefix + "<#E0F2FE>" + rawMessage));
            player.sendMessage(mm.deserialize(border));
            try {
                player.playSound(player.getLocation(), Sound.valueOf(soundName.toUpperCase()), 1.0f, 1.0f);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public boolean toggleMute(UUID uuid) {
        if (mutedPlayers.contains(uuid)) {
            mutedPlayers.remove(uuid);
            return true;
        }
        mutedPlayers.add(uuid);
        return false;
    }

    public MiniMessage miniMessage() {
        return mm;
    }
}
