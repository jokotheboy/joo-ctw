package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.managers.GameManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class FlyCMD implements CommandExecutor {
    private UltraCTW plugin;
    public FlyCMD(UltraCTW plugin){
        this.plugin = plugin;
    }
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        Player p = (Player) sender;
        GameManager gm = plugin.getGm();
        if (p.hasPermission("ctw.vip")) {
        if(gm.getGameByPlayer(p) == null && p.getLocation().getWorld().getName().equalsIgnoreCase("Lobby-CTW")){
            if(!p.getAllowFlight()){
                p.setAllowFlight(true);
                p.sendMessage(ChatColor.translateAlternateColorCodes('&', "&aFly mode enabled!"));
            }else{
                p.setAllowFlight(false);
                p.setFlying(false);
                p.sendMessage(ChatColor.translateAlternateColorCodes('&', "&cFly mode disabled!"));
            }
        }else{
            p.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName+"&cYou can't use this command now!"));
        }
        }else{
            p.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName+"&cYou dont have permissions!"));
        }
        return false;
    }
}
