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
        if (gm.getGameByPlayer(p) == null && p.getGameMode() == GameMode.ADVENTURE && p.getLocation().getY() <= 0
                && !plugin.getCm().isLobbyWorld(p.getLocation())) {
            p.teleport(p.getLocation().add(0, 50, 0));
        } else {
            if (gm.getGameByPlayer(p) != null && p.getLocation().getY() <= 0) {
                if (gm.getGameByPlayer(p).getTeamPlayer(p) == null || p.getGameMode() != GameMode.SURVIVAL) {
                    p.teleport(gm.getGameByPlayer(p).getSpectator());
                }
            }
        }
    }

}
