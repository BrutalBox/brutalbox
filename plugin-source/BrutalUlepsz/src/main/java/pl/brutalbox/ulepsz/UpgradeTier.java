package pl.brutalbox.ulepsz;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;

import java.util.Map;

public record UpgradeTier(
        String id,
        int slot,
        String category,
        int tierLevel,
        Material sourceMaterial,
        Material targetMaterial,
        String displayNameRaw,
        double coinsCost,
        int shardsCost,
        double successChance,
        boolean broadcastOnSuccess,
        Map<Enchantment, Integer> enchants
) {
}
