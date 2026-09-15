package io.github.Leonardo0013YT.UltraCTW.listeners;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import io.github.Leonardo0013YT.UltraCTW.managers.GameManager;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

public class noVoidSpects implements Listener {

    private UltraCTW plugin;
    public noVoidSpects(UltraCTW plugin){
        this.plugin = plugin;
    }

    @EventHandler
    public void onVoidSpec(PlayerMoveEvent e){
        GameManager gm = plugin.getGm();
        Player p = e.getPlayer();
        if(gm.getGameByPlayer(p) == null && p.getGameMode() == GameMode.ADVENTURE && p.getLocation().getY() <= 0 && !p.getLocation().getWorld().getName().equalsIgnoreCase("Lobby-CTW")){
            // Obtiene la ubicación actual del jugador
            double x = p.getLocation().getX();
            double y = p.getLocation().getY() + 50; // Sumar 50 bloques
            double z = p.getLocation().getZ();

            // Teletransporta al jugador 50 bloques más arriba
            p.teleport(p.getWorld().getBlockAt((int) x, (int) y, (int) z).getLocation());
        } else {
            if (gm.getGameByPlayer(p) != null && p.getLocation().getY() <= 0) {
                if (gm.getGameByPlayer(p).getTeamPlayer(p) == null || p.getGameMode() != GameMode.SURVIVAL) {
                    p.teleport(gm.getGameByPlayer(p).getSpectator());
                }
            }
        }
    }

}
