package pl.brutalbox.ulepsz;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class UpgradeGuiListener implements Listener {

    private final BrutalUlepszPlugin plugin;
    private final UpgradeManager upgradeManager;

    public UpgradeGuiListener(BrutalUlepszPlugin plugin, UpgradeManager upgradeManager) {
        this.plugin = plugin;
        this.upgradeManager = upgradeManager;
    }

    public static void openMenu(BrutalUlepszPlugin plugin, UpgradeManager manager, Player player) {
        int rows = Math.max(3, Math.min(6, plugin.getConfig().getInt("gui.rows", 5)));
        int size = rows * 9;
        var mm = manager.miniMessage();
        Component title = mm.deserialize(plugin.getConfig().getString("gui.title", "BrutalBox » Ulepszanie"));

        Inventory inv = Bukkit.createInventory(new UlepszGuiHolder(), size, title);

        Material fillerMat = Material.matchMaterial(plugin.getConfig().getString("gui.filler-material", "BLUE_STAINED_GLASS_PANE"));
        if (fillerMat == null) fillerMat = Material.BLUE_STAINED_GLASS_PANE;
        ItemStack filler = createPane(fillerMat, mm.deserialize(" "));

        for (int i = 0; i < size; i++) {
            inv.setItem(i, filler);
        }

        for (UpgradeTier tier : manager.getTiers()) {
            if (tier.slot() < 0 || tier.slot() >= size) continue;
            ItemStack icon = new ItemStack(tier.targetMaterial());
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                meta.displayName(mm.deserialize(tier.displayNameRaw()).decoration(TextDecoration.ITALIC, false));
                List<Component> lore = new ArrayList<>();
                lore.add(mm.deserialize("<#94A3B8>Wymagany przedmiot: <#E0F2FE>" + tier.sourceMaterial().name()).decoration(TextDecoration.ITALIC, false));
                lore.add(mm.deserialize("<#94A3B8>Koszt monet: <#38BDF8>" + String.format("%.0f", tier.coinsCost()) + " Monety").decoration(TextDecoration.ITALIC, false));
                lore.add(mm.deserialize("<#94A3B8>Koszt odłamków: <#38BDF8>" + tier.shardsCost() + "x Odłamek Lodu").decoration(TextDecoration.ITALIC, false));
                lore.add(mm.deserialize("<#94A3B8>Szansa na sukces: <#7DD3FC>" + String.format("%.0f", tier.successChance()) + "%").decoration(TextDecoration.ITALIC, false));
                lore.add(Component.empty());
                lore.add(mm.deserialize("<gradient:#38BDF8:#1D4ED8><bold>Kliknij, aby ulepszyć!</bold></gradient>").decoration(TextDecoration.ITALIC, false));
                meta.lore(lore);
                tier.enchants().forEach((ench, lvl) -> meta.addEnchant(ench, lvl, true));
                meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
                icon.setItemMeta(meta);
            }
            inv.setItem(tier.slot(), icon);
        }

        player.openInventory(inv);
    }

    private static ItemStack createPane(Material material, Component name) {
        ItemStack pane = new ItemStack(material);
        ItemMeta meta = pane.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            pane.setItemMeta(meta);
        }
        return pane;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof UlepszGuiHolder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || !(event.getClickedInventory().getHolder() instanceof UlepszGuiHolder)) {
            return;
        }

        upgradeManager.getTierBySlot(event.getSlot()).ifPresent(tier -> {
            upgradeManager.attemptUpgrade(player, tier);
            openMenu(plugin, upgradeManager, player);
        });
    }

    private static final class UlepszGuiHolder implements InventoryHolder {
        @Override
        public @NotNull Inventory getInventory() {
            throw new UnsupportedOperationException("Holder znacznikowy GUI");
        }
    }
}
