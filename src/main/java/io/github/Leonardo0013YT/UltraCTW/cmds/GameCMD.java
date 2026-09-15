package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class GameCMD implements CommandExecutor {
    private UltraCTW plugin;

    public GameCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        Player p = (Player) sender;
        if (p.hasPermission("ctw.host") || p.isOp()) {

            if (args.length > 0) {
                if (args[0].equalsIgnoreCase("start")) {
                    if (plugin.getGm().getGameByPlayer(p).getState() == State.WAITING) {
                        plugin.getGm().getGameByPlayer(p).setState(State.STARTING);
                        plugin.getGm().getGameByPlayer(p).sendGameMessage(ChatColor.translateAlternateColorCodes('&',
                                plugin.plName + "&aThe game has been force-started!"));
                        plugin.getGm().getGameByPlayer(p).sendGameSound(Sound.ORB_PICKUP);
                    } else {
                        p.sendMessage(ChatColor.translateAlternateColorCodes('&',
                                plugin.plName + "&cThe game has already started."));
                    }

                } else if (args[0].equalsIgnoreCase("cancel")) {
                    if (plugin.getGm().getGameByPlayer(p).getState() == State.STARTING) {
                        plugin.getGm().getGameByPlayer(p).cancel();
                    } else {
                        p.sendMessage(plugin.plName + ChatColor.RED + "You can't use this command at this stage of the game.");
                    }

                } else {
                    p.sendMessage(ChatColor.translateAlternateColorCodes('&',
                            plugin.plName + "&cUnknown command, use: /game [start] [cancel]"));
                }
            } else {
                p.sendMessage(ChatColor.translateAlternateColorCodes('&',
                        plugin.plName + "&cUnknown command, use: /game [start] [cancel]"));
            }

        } else {
            p.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    plugin.plName + "&cYou don't have permission for this!"));
        }
        return false;
    }
}
