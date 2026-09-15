package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LeaveCMD implements CommandExecutor {

    private UltraCTW plugin;
    public LeaveCMD(UltraCTW plugin){
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player){
            Player p = (Player) sender;
            if(plugin.getGm().getGameByPlayer(p) != null){


        plugin.getGm().removePlayerGame(p, true);
        p.sendMessage(plugin.getLang().get("messages.leaveGame"));
        if (plugin.getCm().isBungeeModeEnabled() && plugin.getCm().isSendLobbyOnQuit()) {
            plugin.sendToServer(p, plugin.getCm().getBungeeModeLobbyServer());
        }
        }else{
                p.sendMessage(plugin.plName+ ChatColor.RED+"You had to be in the game!");
            }
        }else{
            plugin.sendLogMessage(plugin.plName+ ChatColor.RED+"You're not a player");
        }
        return false;
    }
}
