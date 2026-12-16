package pl.brutalbox.piniata;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Llama;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class PiniataManager implements Listener {

    private final BrutalPiniataPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, Integer> hitsByPlayer = new HashMap<>();

    private Llama activeEntity;
    private BossBar bossBar;
    private BukkitTask countdownTask;
    private BukkitTask autoTask;
    private int hitsLeft;
    private int maxHits;

    public PiniataManager(BrutalPiniataPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isRunning() {
        return activeEntity != null && !activeEntity.isDead();
    }

    public void startAutoScheduler() {
        if (autoTask != null) autoTask.cancel();
        if (!plugin.getConfig().getBoolean("auto-event.enabled", true)) return;

        long ticks = Math.max(1, plugin.getConfig().getInt("auto-event.interval-minutes", 45)) * 60L * 20L;
        autoTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            int minPlayers = plugin.getConfig().getInt("auto-event.min-players", 5);
            if (!isRunning() && Bukkit.getOnlinePlayers().size() >= minPlayers) {
                startEvent();
            }
        }, ticks, ticks);
    }

    public boolean startEvent() {
        if (isRunning()) return false;

        World world = Bukkit.getWorld(plugin.getConfig().getString("spawn.world", "world"));
        if (world == null && !Bukkit.getWorlds().isEmpty()) {
            world = Bukkit.getWorlds().get(0);
        }
        if (world == null) return false;

        Location loc = new Location(
                world,
                plugin.getConfig().getDouble("spawn.x", 0.5),
                plugin.getConfig().getDouble("spawn.y", 100.0),
                plugin.getConfig().getDouble("spawn.z", 0.5)
        );

        this.maxHits = Math.max(10, plugin.getConfig().getInt("piniata.max-hits", 150));
        this.hitsLeft = maxHits;
        this.hitsByPlayer.clear();

        this.activeEntity = (Llama) world.spawnEntity(loc, EntityType.LLAMA);
        activeEntity.setAdult();
        activeEntity.setAI(false);
        activeEntity.setSilent(true);
        activeEntity.setColor(Llama.Color.WHITE);
        activeEntity.setGlowing(plugin.getConfig().getBoolean("piniata.glowing", true));
        activeEntity.customName(mm.deserialize(plugin.getConfig().getString("piniata.entity-name", "PINIATA")));
        activeEntity.setCustomNameVisible(true);

        this.bossBar = BossBar.bossBar(
                formatBarTitle(),
                1.0f,
                BossBar.Color.BLUE,
                BossBar.Overlay.PROGRESS
        );
        Bukkit.getOnlinePlayers().forEach(p -> p.showBossBar(bossBar));

        String prefix = plugin.getConfig().getString("messages.prefix", "");
        Bukkit.broadcast(mm.deserialize(prefix + plugin.getConfig().getString("messages.started", "")));

        int duration = Math.max(30, plugin.getConfig().getInt("piniata.duration-seconds", 180));
        this.countdownTask = Bukkit.getScheduler().runTaskLater(plugin, () -> stopEvent(true), duration * 20L);
        return true;
    }

    public void stopEvent(boolean timeoutMessage) {
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
        if (bossBar != null) {
            Bukkit.getOnlinePlayers().forEach(p -> p.hideBossBar(bossBar));
            bossBar = null;
        }
        if (activeEntity != null) {
            activeEntity.remove();
            activeEntity = null;
        }
        if (timeoutMessage) {
            String prefix = plugin.getConfig().getString("messages.prefix", "");
            Bukkit.broadcast(mm.deserialize(prefix + plugin.getConfig().getString("messages.ended-timeout", "")));
        }
    }

    private net.kyori.adventure.text.Component formatBarTitle() {
        String raw = plugin.getConfig().getString("piniata.bossbar-title", "Piniata %hp%/%max_hp%")
                .replace("%hp%", String.valueOf(hitsLeft))
                .replace("%max_hp%", String.valueOf(maxHits));
        return mm.deserialize(raw);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (activeEntity == null || !event.getEntity().getUniqueId().equals(activeEntity.getUniqueId())) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler
    public void onPlayerHit(EntityDamageByEntityEvent event) {
        if (activeEntity == null || !event.getEntity().getUniqueId().equals(activeEntity.getUniqueId())) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getDamager() instanceof Player player)) return;

        hitsLeft = Math.max(0, hitsLeft - 1);
        hitsByPlayer.merge(player.getUniqueId(), 1, Integer::sum);

        Location loc = activeEntity.getLocation().add(0, 1.2, 0);
        loc.getWorld().spawnParticle(Particle.SNOWFLAKE, loc, 18, 0.5, 0.5, 0.5, 0.05);
        player.playSound(loc, Sound.BLOCK_AMETHYST_BLOCK_HIT, 1.0f, 1.2f);

        if (bossBar != null) {
            bossBar.name(formatBarTitle());
            bossBar.progress(Math.max(0.0f, Math.min(1.0f, (float) hitsLeft / maxHits)));
        }

        if (hitsLeft <= 0) {
            finishWithRewards(loc);
        }
    }

    private void finishWithRewards(Location loc) {
        Firework fw = (Firework) loc.getWorld().spawnEntity(loc, EntityType.FIREWORK_ROCKET);
        FireworkMeta fwMeta = fw.getFireworkMeta();
        fwMeta.addEffect(FireworkEffect.builder()
                .withColor(Color.AQUA, Color.BLUE)
                .withFade(Color.WHITE)
                .with(FireworkEffect.Type.BALL_LARGE)
                .build());
        fw.setFireworkMeta(fwMeta);
        fw.detonate();

        String topPlayerName = hitsByPlayer.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(entry -> {
                    Player p = Bukkit.getPlayer(entry.getKey());
                    return p != null ? p.getName() : "Gracz";
                })
                .orElse("Brak");
        int topHits = hitsByPlayer.values().stream().max(Comparator.naturalOrder()).orElse(0);

        var rewardsSec = plugin.getConfig().getConfigurationSection("rewards");
        if (rewardsSec != null) {
            for (UUID uuid : hitsByPlayer.keySet()) {
                Player participant = Bukkit.getPlayer(uuid);
                if (participant == null) continue;
                for (String key : rewardsSec.getKeys(false)) {
                    double chance = rewardsSec.getDouble(key + ".chance", 50.0);
                    if (ThreadLocalRandom.current().nextDouble() * 100.0 <= chance) {
                        String cmd = rewardsSec.getString(key + ".command", "")
                                .replace("%player%", participant.getName());
                        if (!cmd.isBlank()) {
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                        }
                    }
                }
            }
        }

        String prefix = plugin.getConfig().getString("messages.prefix", "");
        String msg = plugin.getConfig().getString("messages.ended-win", "")
                .replace("%top_player%", topPlayerName)
                .replace("%top_hits%", String.valueOf(topHits));
        Bukkit.broadcast(mm.deserialize(prefix + msg));

        stopEvent(false);
    }
}
