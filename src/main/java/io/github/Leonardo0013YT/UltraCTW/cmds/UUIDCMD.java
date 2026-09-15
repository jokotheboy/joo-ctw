package io.github.Leonardo0013YT.UltraCTW.cmds;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class UUIDCMD implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String UUID;
        if(args.length > 0){
            Player p = Bukkit.getPlayer(args[0]);
            if(p != null && p.isOnline()){
                UUID = p.getUniqueId().toString();
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&dThe uuid of &f"+p.getName()+" &dis: &e"+UUID));
            }else{
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&cThat player is not online"));
            }

        }else{
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', "&cCorrect usage: /uuid [playerName]"));
        }
        return false;
    }
}
