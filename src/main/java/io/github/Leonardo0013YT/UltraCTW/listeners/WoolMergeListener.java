package io.github.Leonardo0013YT.UltraCTW.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemMergeEvent;

public class WoolMergeListener implements Listener {

    @EventHandler
    public void onItemMerge(ItemMergeEvent event) {

        if (event.getEntity().hasMetadata("DROPPED")
                && event.getTarget().hasMetadata("DROPPED")) {

            event.setCancelled(true);
        }
    }
}
