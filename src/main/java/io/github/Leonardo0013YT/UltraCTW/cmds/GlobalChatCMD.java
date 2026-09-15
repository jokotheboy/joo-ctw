package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class GlobalChatCMD implements CommandExecutor {
    private UltraCTW plugin;

    public GlobalChatCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        // Check if the command was executed by a player
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used by players.");
            return false;
        }

        Player p = (Player) sender;
        Game g = plugin.getGm().getGameByPlayer(p);

        // If the player is not in a game, they cannot use the command
        if (g == null) {
            p.sendMessage(ChatColor.RED + "You are not in a game.");
            return false;
        }

        // Make sure the player wrote a message after /g
        if (args.length == 0) {
            p.sendMessage(ChatColor.RED + "Usage: /g <message>");
            return false;
        }

        // Join the message
        String message = String.join(" ", args);

        // Get the player's team (may be null)
        Team team = g.getTeamPlayer(p);

        // Format the global message
        String formattedMessage = formatGame(p, team, message);

        // Replace % to avoid format errors
        formattedMessage = formattedMessage.replaceAll("%", "%%");

        // Send the message to all players in the match
        for (Player player : g.getCached()) {
            player.sendMessage(formattedMessage);
        }

        return true;
    }

    private String formatGame(Player p, Team team, String msg) {
        ChatColor c = ChatColor.GRAY;
        String teamName = "No Team";

        if (team != null) {
            c = team.getColor();
            teamName = team.getName();
        }

        return plugin.getLang().get(p, "chat.global")
                .replaceAll("<rank>", getRank(p))
                .replaceAll("<team>", teamName)
                .replaceAll("<player>", c + p.getName())
                .replaceAll("<msg>", msg.replaceFirst("!", ""));
    }

    private String getRank(Player p) {
        String rank = "";
        if (p.hasPermission("ctw.owner") || p.isOp()) {
            rank = ChatColor.translateAlternateColorCodes('&', "&c&lOWNER &r");
        } else if (p.hasPermission("ctw.admin")) {
            rank = ChatColor.translateAlternateColorCodes('&', "&a&lADMIN &r");
        } else if (p.hasPermission("ctw.mod")) {
            rank = ChatColor.translateAlternateColorCodes('&', "&9&lMOD &r");
        } else if (p.hasPermission("ctw.host")) {
            rank = ChatColor.translateAlternateColorCodes('&', "&d&lHOST &r");
        } else if (p.hasPermission("ctw.builder")) {
            rank = ChatColor.translateAlternateColorCodes('&', "&6&lBUILDER &r");
        } else if (p.hasPermission("ctw.vip")) {
            rank = ChatColor.translateAlternateColorCodes('&', "&e&lVIP &r");
        }
        return rank;
    }
}
