package io.github.Leonardo0013YT.UltraCTW.listeners;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.inventory.ItemStack;

import java.io.File;

public class WaterNotFlow implements Listener {

    private final UltraCTW plugin;
    public WaterNotFlow(UltraCTW plugin){
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockFromTo(BlockFromToEvent event) {
        int id = event.getBlock().getTypeId();
        if(id == 8 || id == 9) {
            event.setCancelled(true);
        }
    }

    /*
    @EventHandler
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        Player p = event.getPlayer();
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        int scrimTimeP = scrimConfig.getInt("scrimTime");
        if (plugin.getGm().getGameByPlayer(p) == null) {
            return;
        }
        if (scrimTimeP != 0){
            if (plugin.getGm().getGameByPlayer(p).getTime() >= scrimTimeP*60) {
                return;
            }
        }else{
            if (plugin.getGm().getGameByPlayer(p).getTime() >= 300) {
                return;
            }
        }


        if (event.getBucket() == Material.WATER_BUCKET) {
            boolean scrimEnabled = scrimConfig.getBoolean("enabled");
            event.setCancelled(false);

            // Devuelve el cubo de agua en el siguiente tick.
            if(scrimEnabled){
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    p.getInventory().setItem(p.getInventory().getHeldItemSlot(), new ItemStack(Material.WATER_BUCKET));
                    p.updateInventory(); // Asegura que se refleje el cambio visualmente.
                }, 1L);
            }
        }
    }
    ´
     */
}
