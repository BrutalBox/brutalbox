package pl.brutalbox.ulepsz;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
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

public final class UpgradeManager {

    private final BrutalUlepszPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final NamespacedKey shardKey;
    private final Map<String, UpgradeTier> tiers = new LinkedHashMap<>();

    public UpgradeManager(BrutalUlepszPlugin plugin) {
        this.plugin = plugin;
        this.shardKey = new NamespacedKey(plugin, "brutal_shard");
    }

    public void loadTiers() {
        tiers.clear();
        var section = plugin.getConfig().getConfigurationSection("tiers");
        if (section == null) {
            return;
        }

        var enchantRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);

        for (String id : section.getKeys(false)) {
            var tierSec = section.getConfigurationSection(id);
            if (tierSec == null) continue;

            Material sourceMat = Material.matchMaterial(tierSec.getString("source-material", "DIAMOND_SWORD"));
            Material targetMat = Material.matchMaterial(tierSec.getString("target-material", "NETHERITE_SWORD"));
            if (sourceMat == null || targetMat == null) continue;

            Map<Enchantment, Integer> enchantMap = new LinkedHashMap<>();
            var enchSec = tierSec.getConfigurationSection("enchants");
            if (enchSec != null) {
                for (String enchKey : enchSec.getKeys(false)) {
                    Enchantment ench = enchantRegistry.get(NamespacedKey.minecraft(enchKey.toLowerCase()));
                    if (ench != null) {
                        enchantMap.put(ench, enchSec.getInt(enchKey, 1));
                    }
                }
            }

            tiers.put(id, new UpgradeTier(
                    id,
                    tierSec.getInt("slot", 10),
                    tierSec.getString("category", "sword"),
                    tierSec.getInt("tier-level", 1),
                    sourceMat,
                    targetMat,
                    tierSec.getString("display-name", id),
                    tierSec.getDouble("coins-cost", 0),
                    tierSec.getInt("shards-cost", 1),
                    tierSec.getDouble("success-chance", 100.0),
                    tierSec.getBoolean("broadcast-on-success", false),
                    enchantMap
            ));
        }
    }

    public List<UpgradeTier> getTiers() {
        return List.copyOf(tiers.values());
    }

    public Optional<UpgradeTier> getTierBySlot(int slot) {
        return tiers.values().stream().filter(t -> t.slot() == slot).findFirst();
    }

    public ItemStack createShardItem(int amount) {
        Material mat = Material.matchMaterial(plugin.getConfig().getString("shard-item.material", "PRISMARINE_SHARD"));
        if (mat == null) mat = Material.PRISMARINE_SHARD;

        ItemStack stack = new ItemStack(mat, Math.max(1, amount));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            String rawName = plugin.getConfig().getString("shard-item.name", "Odłamek Lodu");
            meta.displayName(mm.deserialize(rawName).decoration(TextDecoration.ITALIC, false));
            List<Component> lore = new ArrayList<>();
            for (String line : plugin.getConfig().getStringList("shard-item.lore")) {
                lore.add(mm.deserialize(line).decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lore);
            meta.getPersistentDataContainer().set(shardKey, PersistentDataType.BYTE, (byte) 1);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public boolean isShardItem(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(shardKey, PersistentDataType.BYTE);
    }

    public int countShards(Player player) {
        int total = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (isShardItem(item)) {
                total += item.getAmount();
            }
        }
        return total;
    }

    private void removeShards(Player player, int amountToRemove) {
        int remaining = amountToRemove;
        var contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (!isShardItem(item)) continue;
            int take = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - take);
            remaining -= take;
            if (item.getAmount() <= 0) {
                player.getInventory().setItem(i, null);
            }
        }
    }

    private int findMatchingSourceSlot(Player player, Material sourceMaterial) {
        var inv = player.getInventory();
        ItemStack hand = inv.getItemInMainHand();
        if (hand.getType() == sourceMaterial) {
            return inv.getHeldItemSlot();
        }
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && item.getType() == sourceMaterial) {
                return i;
            }
        }
        return -1;
    }

    public void attemptUpgrade(Player player, UpgradeTier tier) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        int sourceSlot = findMatchingSourceSlot(player, tier.sourceMaterial());
        if (sourceSlot < 0) {
            String msg = plugin.getConfig().getString("messages.missing-source-item", "")
                    .replace("%item%", tier.sourceMaterial().name());
            player.sendMessage(mm.deserialize(prefix + msg));
            playConfigSound(player, "sounds.fail", Sound.ENTITY_ITEM_BREAK);
            return;
        }

        if (countShards(player) < tier.shardsCost()) {
            String msg = plugin.getConfig().getString("messages.not-enough-shards", "")
                    .replace("%cost%", String.valueOf(tier.shardsCost()));
            player.sendMessage(mm.deserialize(prefix + msg));
            playConfigSound(player, "sounds.fail", Sound.ENTITY_ITEM_BREAK);
            return;
        }

        var econ = plugin.getEconomy();
        if (econ != null && tier.coinsCost() > 0 && !econ.has(player, tier.coinsCost())) {
            String msg = plugin.getConfig().getString("messages.not-enough-coins", "")
                    .replace("%cost%", String.format("%.0f", tier.coinsCost()));
            player.sendMessage(mm.deserialize(prefix + msg));
            playConfigSound(player, "sounds.fail", Sound.ENTITY_ITEM_BREAK);
            return;
        }

        if (econ != null && tier.coinsCost() > 0) {
            econ.withdrawPlayer(player, tier.coinsCost());
        }
        removeShards(player, tier.shardsCost());

        double roll = ThreadLocalRandom.current().nextDouble() * 100.0;
        if (roll <= tier.successChance()) {
            ItemStack upgraded = new ItemStack(tier.targetMaterial(), 1);
            ItemMeta meta = upgraded.getItemMeta();
            if (meta != null) {
                meta.displayName(mm.deserialize(tier.displayNameRaw()).decoration(TextDecoration.ITALIC, false));
                tier.enchants().forEach((ench, lvl) -> meta.addEnchant(ench, lvl, true));
                meta.lore(List.of(
                        mm.deserialize("<#94A3B8>Ulepszono na serwerze <#38BDF8>BrutalBox").decoration(TextDecoration.ITALIC, false),
                        mm.deserialize("<#38BDF8>Poziom ulepszenia: <#E0F2FE>" + tier.tierLevel()).decoration(TextDecoration.ITALIC, false)
                ));
                upgraded.setItemMeta(meta);
            }
            player.getInventory().setItem(sourceSlot, upgraded);

            String okMsg = plugin.getConfig().getString("messages.upgrade-success", "")
                    .replace("%name%", tier.displayNameRaw());
            player.sendMessage(mm.deserialize(prefix + okMsg));
            playConfigSound(player, "sounds.success", Sound.ENTITY_PLAYER_LEVELUP);

            if (tier.broadcastOnSuccess()) {
                String bc = plugin.getConfig().getString("messages.broadcast-max", "")
                        .replace("%player%", player.getName())
                        .replace("%name%", tier.displayNameRaw());
                Bukkit.broadcast(mm.deserialize(bc));
            }
        } else {
            String failMsg = plugin.getConfig().getString("messages.upgrade-fail", "")
                    .replace("%chance%", String.format("%.0f", tier.successChance()));
            player.sendMessage(mm.deserialize(prefix + failMsg));
            playConfigSound(player, "sounds.fail", Sound.ENTITY_ITEM_BREAK);
        }
    }

    private void playConfigSound(Player player, String path, Sound fallback) {
        String soundName = plugin.getConfig().getString(path, fallback.name());
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        } catch (IllegalArgumentException ignored) {
            player.playSound(player.getLocation(), fallback, 1.0f, 1.0f);
        }
    }

    public MiniMessage miniMessage() {
        return mm;
    }
}
