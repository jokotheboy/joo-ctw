package io.github.Leonardo0013YT.UltraCTW.listeners;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public class MenuItemsListener implements Listener {

    private final Map<String, String> commands = new HashMap<>();

    public MenuItemsListener() {
        commands.put("§eMenú de Cycle", "cycle");
        commands.put("§dMenú de Opciones", "settings");
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {

        if (e.getAction() != Action.RIGHT_CLICK_AIR &&
                e.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = e.getItem();

        if (item == null ||
                !item.hasItemMeta() ||
                !item.getItemMeta().hasDisplayName()) {
            return;
        }

        String name = item.getItemMeta().getDisplayName();
        String command = commands.get(name);

        if (command == null) {
            return;
        }

        if (name.equals("§eMenú de Cycle") &&
                item.getType() != Material.ENDER_PEARL) {
            return;
        }

        if (name.equals("§dMenú de Opciones") &&
                item.getType() != Material.DIAMOND) {
            return;
        }

        e.setCancelled(true);
        Player p = e.getPlayer();
        p.performCommand(command);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {

        ItemStack item = e.getItemDrop().getItemStack();

        if (item == null ||
                !item.hasItemMeta() ||
                !item.getItemMeta().hasDisplayName()) {
            return;
        }

        String name = item.getItemMeta().getDisplayName();

        if (commands.containsKey(name)) {
            e.setCancelled(true);
        }
    }
}