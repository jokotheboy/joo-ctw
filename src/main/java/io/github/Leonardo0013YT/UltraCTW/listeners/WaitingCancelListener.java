package io.github.Leonardo0013YT.UltraCTW.listeners;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class WaitingCancelListener implements Listener {

    private UltraCTW plugin;
    public WaitingCancelListener(UltraCTW plugin){
        this.plugin = plugin;
    }


    // Evita que los jugadores rompan bloques
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player p = event.getPlayer();
        if(plugin.getGm().getGameByPlayer(p) != null){
            if(plugin.getGm().getGameByPlayer(p).getState() == State.WAITING || plugin.getGm().getGameByPlayer(p).getState() == State.STARTING){
                event.setCancelled(true);
            }
        }
    }

    // Evita que los jugadores coloquen bloques
    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player p = event.getPlayer();
        if(plugin.getGm().getGameByPlayer(p) != null){
            if(plugin.getGm().getGameByPlayer(p).getState() == State.WAITING || plugin.getGm().getGameByPlayer(p).getState() == State.STARTING){
                event.setCancelled(true);
            }
        }
    }

    // Evita que los jugadores interactúen con cofres, mesas de crafteo, placas de presión, etc.
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player p = event.getPlayer();
        if(plugin.getGm().getGameByPlayer(p) != null){
            if(plugin.getGm().getGameByPlayer(p).getState() == State.WAITING || plugin.getGm().getGameByPlayer(p).getState() == State.STARTING){
                event.setCancelled(true);
            }
        }
    }

    // Evita que los jugadores abran cofres o cualquier inventario
    /*
    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        Player p = (Player) event.getPlayer();
        if(plugin.getGm().getGameByPlayer(p) != null){
            if(plugin.getGm().getGameByPlayer(p).getState() == State.WAITING || plugin.getGm().getGameByPlayer(p).getState() == State.STARTING){
                event.setCancelled(true);
            }
        }
    }
*/
    // Evita que los jugadores muevan ítems en su inventario
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Player p = (Player) event.getWhoClicked();
        if(event.getView().getTitle().equals("Selecciona un jugador")) return;
        if(plugin.getGm().getGameByPlayer(p) != null){
            if(plugin.getGm().getGameByPlayer(p).getState() == State.WAITING || plugin.getGm().getGameByPlayer(p).getState() == State.STARTING){
                event.setCancelled(true);
            }
        }
    }

    // Evita que entidades (como jugadores o mobs) activen placas de presión
    @EventHandler
    public void onEntityInteract(EntityInteractEvent event) {
        if (!(event.getEntity() instanceof Player)) return; // Si NO es un jugador, salimos
        Player p = (Player) event.getEntity();
        if (plugin.getGm().getGameByPlayer(p) != null) {
            if (plugin.getGm().getGameByPlayer(p).getState() == State.WAITING || plugin.getGm().getGameByPlayer(p).getState() == State.STARTING) {
                event.setCancelled(true);
            }
        }
    }


}
