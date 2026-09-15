package io.github.Leonardo0013YT.UltraCTW.cmds;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;

public class PingCMD implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "You're not a player.");
            return true;
        }

        Player player = (Player) sender;
        int ping = getPing(player);
        if(ping >=  300){
            player.sendMessage(ChatColor.AQUA + "Your ping is: " + ChatColor.DARK_RED + ping + "ms");
        } else if(ping >=  250){
            player.sendMessage(ChatColor.AQUA + "Your ping is: " + ChatColor.RED + ping + "ms");
        } else if (ping >= 200) {
            player.sendMessage(ChatColor.AQUA +"Your ping is: " + ChatColor.YELLOW + ping + "ms");
        }else if (ping >= 150) {
            player.sendMessage(ChatColor.AQUA + "Your ping is: " + ChatColor.DARK_GREEN + ping + "ms");
        }
        else if (ping >= 0) {
            player.sendMessage(ChatColor.AQUA + "Your ping is: " + ChatColor.GREEN + ping + "ms");
        }else{
            player.sendMessage(ChatColor.AQUA + "Your ping is: " + ChatColor.DARK_GRAY + ping + "ms");
        }
        return true;
    }

    private int getPing(Player player) {
        try {
            Object entityPlayer = player.getClass().getMethod("getHandle").invoke(player);
            Field pingField = entityPlayer.getClass().getDeclaredField("ping");
            return pingField.getInt(entityPlayer);
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }
}
