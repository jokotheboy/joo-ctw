package io.github.Leonardo0013YT.UltraCTW.listeners;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class MatchSettingsListener implements Listener {


    @EventHandler
    public void onInteract(PlayerInteractEvent e) {

        Player p = e.getPlayer();

        if (e.getAction() != Action.RIGHT_CLICK_AIR &&
                e.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = e.getItem();

        if (item == null) return;
        if (item.getType() != Material.DIAMOND) return;
        if (!item.hasItemMeta()) return;
        if (!item.getItemMeta().hasDisplayName()) return;

        if (!item.getItemMeta().getDisplayName().equals("§dMenú de Opciones")) return;

        e.setCancelled(true);
        p.performCommand("mode");
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {

        ItemStack item = e.getItemDrop().getItemStack();

        if (item.hasItemMeta()
                && item.getItemMeta().hasDisplayName()
                && item.getItemMeta().getDisplayName().equals("§dMenú de Opciones")) {

            e.setCancelled(true);
        }
    }

}
