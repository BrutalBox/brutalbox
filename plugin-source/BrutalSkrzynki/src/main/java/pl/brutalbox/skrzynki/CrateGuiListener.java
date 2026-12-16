package pl.brutalbox.skrzynki;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class CrateGuiListener implements Listener {

    private final BrutalSkrzynkiPlugin plugin;
    private final CrateManager crateManager;

    public CrateGuiListener(BrutalSkrzynkiPlugin plugin, CrateManager crateManager) {
        this.plugin = plugin;
        this.crateManager = crateManager;
    }

    public static void openCratesMenu(BrutalSkrzynkiPlugin plugin, CrateManager manager, Player player) {
        var mm = manager.miniMessage();
        Component title = mm.deserialize(plugin.getConfig().getString("gui.title", "BrutalBox » Skrzynki"));
        Inventory inv = Bukkit.createInventory(new CratesMenuHolder(), 27, title);

        ItemStack glass = createPane(Material.BLUE_STAINED_GLASS_PANE, mm.deserialize(" "));
        for (int i = 0; i < 27; i++) inv.setItem(i, glass);

        for (CrateManager.CrateDef crate : manager.getCrates()) {
            ItemStack icon = new ItemStack(Material.ENDER_CHEST);
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                meta.displayName(mm.deserialize(crate.displayNameRaw()).decoration(TextDecoration.ITALIC, false));
                List<Component> lore = new ArrayList<>();
                lore.add(mm.deserialize("<#94A3B8>Wymagany klucz: " + crate.keyNameRaw()).decoration(TextDecoration.ITALIC, false));
                lore.add(mm.deserialize("<#94A3B8>Możliwe dropy:").decoration(TextDecoration.ITALIC, false));
                for (CrateManager.CrateDrop drop : crate.drops()) {
                    lore.add(mm.deserialize(" <#38BDF8>• " + drop.displayNameRaw()).decoration(TextDecoration.ITALIC, false));
                }
                lore.add(Component.empty());
                lore.add(mm.deserialize("<gradient:#38BDF8:#1D4ED8><bold>Kliknij, aby otworzyć skrzynkę!</bold></gradient>").decoration(TextDecoration.ITALIC, false));
                meta.lore(lore);
                icon.setItemMeta(meta);
            }
            if (crate.guiSlot() >= 0 && crate.guiSlot() < 27) {
                inv.setItem(crate.guiSlot(), icon);
            }
        }
        player.openInventory(inv);
    }

    private void startRoulette(Player player, CrateManager.CrateDef crate) {
        if (!crateManager.consumeKey(player, crate)) {
            String prefix = plugin.getConfig().getString("messages.prefix", "");
            String msg = plugin.getConfig().getString("messages.no-key", "")
                    .replace("%key%", crate.keyNameRaw());
            player.sendMessage(crateManager.miniMessage().deserialize(prefix + msg));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        var mm = crateManager.miniMessage();
        Component title = mm.deserialize(plugin.getConfig().getString("gui.roulette-title", "Losowanie..."));
        Inventory inv = Bukkit.createInventory(new RouletteHolder(), 27, title);

        ItemStack border = createPane(Material.BLUE_STAINED_GLASS_PANE, mm.deserialize(" "));
        ItemStack pointer = createPane(Material.LIGHT_BLUE_STAINED_GLASS_PANE, mm.deserialize("<#38BDF8>▼ WYGRANA ▼"));
        for (int i = 0; i < 27; i++) inv.setItem(i, border);
        inv.setItem(4, pointer);
        inv.setItem(22, pointer);

        CrateManager.CrateDrop winner = crate.pickRandomDrop();
        player.openInventory(inv);

        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    crateManager.grantDrop(player, crate, winner);
                    cancel();
                    return;
                }
                for (int slot = 9; slot <= 17; slot++) {
                    CrateManager.CrateDrop shown = (step >= 18 && slot == 13) ? winner : crate.pickRandomDrop();
                    ItemStack item = new ItemStack(shown.material());
                    ItemMeta meta = item.getItemMeta();
                    if (meta != null) {
                        meta.displayName(mm.deserialize(shown.displayNameRaw()).decoration(TextDecoration.ITALIC, false));
                        item.setItemMeta(meta);
                    }
                    inv.setItem(slot, item);
                }
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.8f, 1.2f);
                step++;
                if (step > 18) {
                    cancel();
                    crateManager.grantDrop(player, crate, winner);
                }
            }
        }.runTaskTimer(plugin, 0L, 3L);
    }

    private static ItemStack createPane(Material mat, Component name) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    @EventHandler
    public void onBlockInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getClickedBlock() == null) return;
        crateManager.getCrateAtBlock(event.getClickedBlock()).ifPresent(crate -> {
            event.setCancelled(true);
            Player player = event.getPlayer();
            if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                startRoulette(player, crate);
            } else if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
                openCratesMenu(plugin, crateManager, player);
            }
        });
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        var holder = event.getInventory().getHolder();
        if (!(holder instanceof CratesMenuHolder) && !(holder instanceof RouletteHolder)) return;
        event.setCancelled(true);

        if (!(holder instanceof CratesMenuHolder)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        crateManager.getCrateBySlot(event.getSlot()).ifPresent(crate -> startRoulette(player, crate));
    }

    private static final class CratesMenuHolder implements InventoryHolder {
        @Override
        public @NotNull Inventory getInventory() {
            throw new UnsupportedOperationException("Holder menu skrzynek");
        }
    }

    private static final class RouletteHolder implements InventoryHolder {
        @Override
        public @NotNull Inventory getInventory() {
            throw new UnsupportedOperationException("Holder ruletki skrzynek");
        }
    }
}
