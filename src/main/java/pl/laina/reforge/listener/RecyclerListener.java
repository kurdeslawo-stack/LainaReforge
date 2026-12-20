package pl.laina.reforge.listener;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.plugin.Plugin;
import pl.laina.reforge.gui.BlacksmithShop;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import pl.laina.reforge.gui.RecyclerHolder;
import pl.laina.reforge.gui.RecyclerMenu;

public final class RecyclerListener implements Listener {

    private final Plugin plugin;
    private final RecyclerMenu recyclerMenu;
    private final BlacksmithShop shop;

    public RecyclerListener(Plugin plugin, RecyclerMenu recyclerMenu, BlacksmithShop shop) {
        this.plugin = plugin;
        this.recyclerMenu = recyclerMenu;
        this.shop = shop;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof RecyclerHolder)) {
            return;
        }

        // Collect-to-cursor może pobierać podobne elementy z obu ekwipunków,
        // dlatego blokujemy tę akcję w całym widoku recyclera.
        if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }

        // Shift-click pozostaje celowo zablokowany: vanilla sam dobiera slot
        // docelowy i mógłby włożyć item w chroniony element interfejsu.
        if (event.isShiftClick()) {
            event.setCancelled(true);
            return;
        }

        int rawSlot = event.getRawSlot();
        if (rawSlot < 0 || rawSlot >= top.getSize()) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            event.setCancelled(true);
            return;
        }

        if (RecyclerMenu.isInputSlot(rawSlot)) {
            recyclerMenu.queuePreviewRefresh(top);
            return;
        }

        // Każdy slot GUI poza jawną strefą wejściową jest elementem interfejsu.
        event.setCancelled(true);

        if (event.getClick() != ClickType.LEFT || !event.getCursor().getType().isAir()) {
            return;
        }
        if (rawSlot == RecyclerMenu.CONFIRM_SLOT || rawSlot == RecyclerMenu.CANCEL_SLOT
                || rawSlot == RecyclerMenu.SHOP_SLOT) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline() || player.getOpenInventory().getTopInventory() != top) {
                    return;
                }
                switch (rawSlot) {
                    case RecyclerMenu.CONFIRM_SLOT -> recyclerMenu.confirm(player, top);
                    case RecyclerMenu.CANCEL_SLOT -> player.closeInventory();
                    case RecyclerMenu.SHOP_SLOT -> shop.open(player);
                }
            });
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof RecyclerHolder)) {
            return;
        }

        boolean touchesInput = false;
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot >= top.getSize()) {
                continue;
            }
            if (!RecyclerMenu.isInputSlot(rawSlot)) {
                event.setCancelled(true);
                return;
            }
            touchesInput = true;
        }

        if (touchesInput) {
            recyclerMenu.queuePreviewRefresh(top);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        Inventory top = event.getInventory();
        if (!(top.getHolder() instanceof RecyclerHolder)) {
            return;
        }

        if (event.getPlayer() instanceof Player player) {
            recyclerMenu.returnItems(player, top);
        }
    }
}
