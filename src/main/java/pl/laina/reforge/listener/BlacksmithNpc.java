package pl.laina.reforge.listener;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import pl.laina.reforge.LainaReforgePlugin;
import pl.laina.reforge.gui.RecyclerMenu;

public final class BlacksmithNpc implements Listener {
    private final RecyclerMenu recycler;
    private final NamespacedKey mark;

    public BlacksmithNpc(LainaReforgePlugin plugin, RecyclerMenu recycler) {
        this.recycler = recycler;
        mark = new NamespacedKey(plugin, "blacksmith");
    }

    public void spawn(Player player) {
        player.getWorld().spawn(player.getLocation(), Villager.class, villager -> {
            villager.getPersistentDataContainer().set(mark, PersistentDataType.BYTE, (byte) 1);
            villager.setProfession(Villager.Profession.TOOLSMITH);
            villager.customName(Component.text("Kowal Recyklingu", NamedTextColor.GOLD));
            villager.setCustomNameVisible(true);
            villager.setAI(false);
            villager.setInvulnerable(true);
            villager.setSilent(true);
            villager.setCollidable(false);
            villager.setPersistent(true);
            villager.setRemoveWhenFarAway(false);
        });
    }

    public boolean removeLookedAt(Player player) {
        Entity target = player.getTargetEntity(6);
        if (!isBlacksmith(target)) {
            return false;
        }
        target.remove();
        return true;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (!isBlacksmith(event.getRightClicked())) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (event.getHand() == EquipmentSlot.HAND && player.hasPermission("lainareforge.use")) {
            recycler.open(player);
        }
    }

    private boolean isBlacksmith(Entity entity) {
        return entity instanceof Villager
                && entity.getPersistentDataContainer().has(mark, PersistentDataType.BYTE);
    }
}
