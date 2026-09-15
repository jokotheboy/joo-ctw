package io.github.Leonardo0013YT.UltraCTW.listeners;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class CycleGUI implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;

        Player player = (Player) e.getWhoClicked();
        Inventory inv = e.getInventory();

        // Asegurate que es el inventario correcto
        if (inv.getTitle().equalsIgnoreCase("Map List")) {
            e.setCancelled(true); // Prevenir que se muevan ítems

            ItemStack clickedItem = e.getCurrentItem();
            if (clickedItem == null || !clickedItem.hasItemMeta()) return;

            String mapName = ChatColor.stripColor(clickedItem.getItemMeta().getDisplayName());

            // Opcional: cerrar el inventario
            player.closeInventory();
            // Ejecutar el comando como si el jugador lo escribiera
            player.performCommand("cycle " + mapName);
        }
    }

}
