package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LobbyCMD implements CommandExecutor {
    private UltraCTW plugin;
    public LobbyCMD(UltraCTW plugin){
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command comand, String label, String[] args) {
        if(sender instanceof Player){
            Player p = (Player) sender;
            if(plugin.getGm().getGameByPlayer(p) != null){
                plugin.getGm().removePlayerGame(p, true);
                p.sendMessage(ChatColor.translateAlternateColorCodes('&', "&aTeleporting to Lobby..."));
            }else{
                p.sendMessage(ChatColor.translateAlternateColorCodes('&', "&cYou're not in a game or you're already in the lobby!"));
            }
        }
        return false;
    }
}
