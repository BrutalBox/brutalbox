package pl.brutalbox.keyall;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;

public final class BrutalKeyAllPlugin extends JavaPlugin {

    private final MiniMessage mm = MiniMessage.miniMessage();
    private BossBar countdownBar;
    private BukkitTask autoTask;
    private int secondsRemaining;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        var cmd = getCommand("keyall");
        if (cmd != null) {
            var executor = new KeyAllCommand(this);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        startAutoKeyAllTimer();
        getLogger().info("Uruchomiono BrutalKeyAll (Paper 26.4)!");
    }

    @Override
    public void onDisable() {
        if (autoTask != null) autoTask.cancel();
        if (countdownBar != null) {
            Bukkit.getOnlinePlayers().forEach(p -> p.hideBossBar(countdownBar));
        }
    }

    public void startAutoKeyAllTimer() {
        if (autoTask != null) autoTask.cancel();
        if (countdownBar != null) {
            Bukkit.getOnlinePlayers().forEach(p -> p.hideBossBar(countdownBar));
            countdownBar = null;
        }

        if (!getConfig().getBoolean("auto-keyall.enabled", true)) return;

        int intervalSec = Math.max(60, getConfig().getInt("auto-keyall.interval-minutes", 30) * 60);
        this.secondsRemaining = intervalSec;

        if (getConfig().getBoolean("auto-keyall.bossbar-enabled", true)) {
            countdownBar = BossBar.bossBar(formatBarText(), 1.0f, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        }

        autoTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            secondsRemaining--;
            if (secondsRemaining <= 0) {
                String defKey = getConfig().getString("keyall.default-key", "Lodowa");
                int defAmt = getConfig().getInt("keyall.default-amount", 1);
                executeKeyAll(defKey, defAmt);
                secondsRemaining = intervalSec;
            }
            if (countdownBar != null) {
                countdownBar.name(formatBarText());
                countdownBar.progress(Math.max(0.0f, Math.min(1.0f, (float) secondsRemaining / intervalSec)));
                for (Player p : Bukkit.getOnlinePlayers()) {
                    p.showBossBar(countdownBar);
                }
            }
        }, 20L, 20L);
    }

    private net.kyori.adventure.text.Component formatBarText() {
        int mins = secondsRemaining / 60;
        int secs = secondsRemaining % 60;
        String formattedTime = String.format("%02d:%02d", mins, secs);
        String raw = getConfig().getString("auto-keyall.bossbar-title", "KEYALL za %time%")
                .replace("%time%", formattedTime);
        return mm.deserialize(raw);
    }

    public int executeKeyAll(String keyName, int amount) {
        String template = getConfig().getString("keyall.crate-command", "skrzynki givekey %player% %key% %amount%");
        int count = 0;

        for (Player player : Bukkit.getOnlinePlayers()) {
            String cmd = template
                    .replace("%player%", player.getName())
                    .replace("%key%", keyName)
                    .replace("%amount%", String.valueOf(amount));
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            count++;
        }

        String prefix = getConfig().getString("messages.prefix", "");
        String msg = getConfig().getString("messages.broadcast", "")
                .replace("%online%", String.valueOf(count))
                .replace("%key%", keyName)
                .replace("%amount%", String.valueOf(amount));

        String header = getConfig().getString("messages.title-header", "KEYALL")
                .replace("%key%", keyName)
                .replace("%amount%", String.valueOf(amount));
        String subtitle = getConfig().getString("messages.title-subtitle", "")
                .replace("%key%", keyName)
                .replace("%amount%", String.valueOf(amount));

        Title title = Title.title(
                mm.deserialize(header),
                mm.deserialize(subtitle),
                Title.Times.times(Duration.ofMillis(250), Duration.ofSeconds(3), Duration.ofMillis(400))
        );

        String soundName = getConfig().getString("keyall.sound", "UI_TOAST_CHALLENGE_COMPLETE");
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(mm.deserialize(prefix + msg));
            player.showTitle(title);
            try {
                player.playSound(player.getLocation(), Sound.valueOf(soundName.toUpperCase()), 0.8f, 1.0f);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return count;
    }

    public MiniMessage miniMessage() {
        return mm;
    }
}
