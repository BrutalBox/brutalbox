package pl.brutalbox.skrzynki;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public final class CrateManager {

    public record CrateDrop(String id, String displayNameRaw, Material material, int weight, boolean broadcastRare, String command) {}

    public record CrateDef(String id, int guiSlot, String displayNameRaw, String keyNameRaw, Material keyMaterial, List<CrateDrop> drops) {
        public CrateDrop pickRandomDrop() {
            int total = drops.stream().mapToInt(d -> Math.max(1, d.weight())).sum();
            int roll = ThreadLocalRandom.current().nextInt(Math.max(1, total));
            int cursor = 0;
            for (CrateDrop drop : drops) {
                cursor += Math.max(1, drop.weight());
                if (roll < cursor) return drop;
            }
            return drops.get(0);
        }
    }

    private final BrutalSkrzynkiPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final NamespacedKey crateKeyId;
    private final Map<String, CrateDef> crates = new LinkedHashMap<>();

    public CrateManager(BrutalSkrzynkiPlugin plugin) {
        this.plugin = plugin;
        this.crateKeyId = new NamespacedKey(plugin, "brutal_crate_key");
    }

    public void loadCrates() {
        crates.clear();
        var cratesSec = plugin.getConfig().getConfigurationSection("crates");
        if (cratesSec == null) return;

        for (String id : cratesSec.getKeys(false)) {
            var sec = cratesSec.getConfigurationSection(id);
            if (sec == null) continue;

            Material keyMat = Material.matchMaterial(sec.getString("key-material", "TRIPWIRE_HOOK"));
            if (keyMat == null) keyMat = Material.TRIPWIRE_HOOK;

            List<CrateDrop> drops = new ArrayList<>();
            var dropsSec = sec.getConfigurationSection("drops");
            if (dropsSec != null) {
                for (String dropId : dropsSec.getKeys(false)) {
                    var dSec = dropsSec.getConfigurationSection(dropId);
                    if (dSec == null) continue;
                    Material mat = Material.matchMaterial(dSec.getString("material", "DIAMOND"));
                    if (mat == null) mat = Material.DIAMOND;
                    drops.add(new CrateDrop(
                            dropId,
                            dSec.getString("display-name", dropId),
                            mat,
                            Math.max(1, dSec.getInt("weight", 10)),
                            dSec.getBoolean("broadcast-rare", false),
                            dSec.getString("command", "")
                    ));
                }
            }

            if (!drops.isEmpty()) {
                crates.put(id.toLowerCase(), new CrateDef(
                        id,
                        sec.getInt("gui-slot", 11),
                        sec.getString("display-name", id),
                        sec.getString("key-name", "Klucz " + id),
                        keyMat,
                        drops
                ));
            }
        }
    }

    public List<CrateDef> getCrates() {
        return List.copyOf(crates.values());
    }

    public Optional<CrateDef> getCrate(String id) {
        return Optional.ofNullable(crates.get(id.toLowerCase()));
    }

    public Optional<CrateDef> getCrateBySlot(int slot) {
        return crates.values().stream().filter(c -> c.guiSlot() == slot).findFirst();
    }

    public ItemStack createKeyItem(CrateDef crate, int amount) {
        ItemStack stack = new ItemStack(crate.keyMaterial(), Math.max(1, amount));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(mm.deserialize(crate.keyNameRaw()).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    mm.deserialize("<#94A3B8>Klucz do skrzynki: " + crate.displayNameRaw()).decoration(TextDecoration.ITALIC, false),
                    mm.deserialize("<#38BDF8>Użyj na spawnie lub pod /skrzynki").decoration(TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(crateKeyId, PersistentDataType.STRING, crate.id().toLowerCase());
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public boolean consumeKey(Player player, CrateDef crate) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (item == null || item.getType().isAir() || !item.hasItemMeta()) continue;
            String stored = item.getItemMeta().getPersistentDataContainer().get(crateKeyId, PersistentDataType.STRING);
            if (crate.id().equalsIgnoreCase(stored)) {
                item.setAmount(item.getAmount() - 1);
                if (item.getAmount() <= 0) {
                    inv.setItem(i, null);
                }
                return true;
            }
        }
        return false;
    }

    public void setCrateBlockLocation(CrateDef crate, Block block) {
        Location loc = block.getLocation();
        String key = blockKey(loc);
        plugin.getConfig().set("locations." + key, crate.id());
        plugin.saveConfig();
    }

    public Optional<CrateDef> getCrateAtBlock(Block block) {
        if (block == null) return Optional.empty();
        String id = plugin.getConfig().getString("locations." + blockKey(block.getLocation()));
        if (id == null) return Optional.empty();
        return getCrate(id);
    }

    private String blockKey(Location loc) {
        return loc.getWorld().getName() + "_" + loc.getBlockX() + "_" + loc.getBlockY() + "_" + loc.getBlockZ();
    }

    public void grantDrop(Player player, CrateDef crate, CrateDrop drop) {
        if (!drop.command().isBlank()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), drop.command().replace("%player%", player.getName()));
        }
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        String msg = plugin.getConfig().getString("messages.won-drop", "")
                .replace("%drop%", drop.displayNameRaw())
                .replace("%crate%", crate.displayNameRaw());
        player.sendMessage(mm.deserialize(prefix + msg));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.15f);

        if (drop.broadcastRare()) {
            String bc = plugin.getConfig().getString("messages.rare-broadcast", "")
                    .replace("%player%", player.getName())
                    .replace("%drop%", drop.displayNameRaw());
            Bukkit.broadcast(mm.deserialize(bc));
        }
    }

    public MiniMessage miniMessage() {
        return mm;
    }
}
