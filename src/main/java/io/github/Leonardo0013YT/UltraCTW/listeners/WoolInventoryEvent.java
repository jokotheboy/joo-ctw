package io.github.Leonardo0013YT.UltraCTW.listeners;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;

public class WoolInventoryEvent implements Listener {

    private UltraCTW plugin;
    public WoolInventoryEvent(UltraCTW plugin){
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Player p = (Player) event.getWhoClicked();
        if (plugin.getGm().getGameByPlayer(p) != null) {

            if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
                return; // Si no hay item o es aire, ignoramos
            }

            Material itemType = event.getCurrentItem().getType();

            // Verifica si el jugador está manipulando lana
            if (itemType == Material.WOOL) {
                Inventory clickedInventory = event.getClickedInventory(); // Inventario de origen
                Inventory topInventory = event.getView().getTopInventory(); // Inventario destino

                // Si la lana viene desde un contenedor y va al inventario del jugador, cancelar
                if (topInventory.getType() == InventoryType.CHEST || topInventory.getType() == InventoryType.ENDER_CHEST
                        || topInventory.getType() == InventoryType.DISPENSER || topInventory.getType() == InventoryType.DROPPER
                        || topInventory.getType() == InventoryType.FURNACE || topInventory.getType() == InventoryType.HOPPER
                        || topInventory.getType() == InventoryType.BREWING) {
                    event.setCancelled(true);
                }
            }
        }
    }

}
