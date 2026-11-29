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
        if (!(sender instanceof Player)) {
            return false;
        }
        Player p = (Player) sender;
        GameManager gm = plugin.getGm();
        if (!p.hasPermission("ctw.vip")) {
            p.sendMessage(plugin.getLang().get(p, "messages.flyNoPermission"));
            return false;
        }
        if (gm.getGameByPlayer(p) == null && plugin.getCm().isLobbyWorld(p.getLocation())) {
            if (!p.getAllowFlight()) {
                p.setAllowFlight(true);
                p.setFlying(true);
                p.sendMessage(plugin.getLang().get(p, "messages.flyEnabled"));
            } else {
                p.setAllowFlight(false);
                p.setFlying(false);
                p.sendMessage(plugin.getLang().get(p, "messages.flyDisabled"));
            }
        } else {
            p.sendMessage(plugin.getLang().get(p, "messages.flyNotNow"));
        }
        return false;
    }
}
