package lt.kodari.warehouse;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class WarehouseListener implements Listener {
    private final WarehouseManager manager;

    public WarehouseListener(WarehouseManager manager) {
        this.manager = manager;
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!event.getView().getTitle().equals(manager.getPrizeTitle())) {
            return;
        }
        if (!(event.getPlayer() instanceof Player player) || !player.hasPermission("warehouse.admin")) {
            return;
        }
        List<ItemStack> rewards = new ArrayList<>();
        for (ItemStack item : event.getInventory().getContents()) {
            if (item != null && !item.getType().isAir()) {
                rewards.add(item.clone());
            }
        }
        manager.saveRewards(rewards);
        player.sendMessage(ChatColor.GOLD + "Sandėlio prizai išsaugoti.");
    }
}