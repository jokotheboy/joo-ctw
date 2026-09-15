package io.github.Leonardo0013YT.UltraCTW.listeners;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.io.File;

public class VoteListener implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;

        Player player = (Player) e.getWhoClicked();
        Inventory inv = e.getInventory();

        // Asegurate que es el inventario correcto
        if (inv.getTitle().equalsIgnoreCase("Vote Map")) {
            e.setCancelled(true); // Prevenir que se muevan ítems

            ItemStack clickedItem = e.getCurrentItem();
            if (clickedItem == null || !clickedItem.hasItemMeta()) return;

            String mapName = ChatColor.stripColor(clickedItem.getItemMeta().getDisplayName());

            // Opcional: cerrar el inventario
            player.closeInventory();
            // Ejecutar el comando como si el jugador lo escribiera
            player.performCommand("votemap " + mapName);
        }
    }

    // Evento que detecta el clic en el ítem
    @EventHandler
    public void onPlayerUseItem(PlayerInteractEvent event) {
        Player player = event.getPlayer();


        // Verifica si el ítem es una cabeza de jugador (SKULL_ITEM con short 3)
        if (event.getItem() != null && event.getItem().getType() == Material.PAPER) {

            ItemStack item = event.getItem();
            ItemMeta meta =  item.getItemMeta();

            // Verifica que el nombre del ítem sea el correcto
            if (meta != null && meta.hasDisplayName() && meta.getDisplayName().equals(ChatColor.GREEN + "§lVote Map")) {
                    event.setCancelled(true); // Cancela la acción de usar el ítem (si no quieres que se use el ítem normalmente)
                    // Ejecuta el comando deseado
                    player.performCommand("votegui");
            }
        }
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        ItemStack item = event.getItemDrop().getItemStack();

        // Verifica si el ítem es la cabeza de jugador
        if (item.getType() == Material.PAPER ) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null && meta.hasDisplayName() && meta.getDisplayName().equals(ChatColor.GREEN + "§lVote Map")) {
                event.setCancelled(true); // Cancela el evento para evitar que el ítem sea tirado
            }
        }
    }

}
