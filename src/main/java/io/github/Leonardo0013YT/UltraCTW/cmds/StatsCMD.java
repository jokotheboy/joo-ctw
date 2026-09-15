package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class StatsCMD implements CommandExecutor {

    private UltraCTW plugin;

    public StatsCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player) {
            Player p = (Player) sender;
            int played = plugin.getDb().getCTWPlayer(p).getPlayed();
            int wins = plugin.getDb().getCTWPlayer(p).getWins();
            int kills = plugin.getDb().getCTWPlayer(p).getKills();
            int deaths = plugin.getDb().getCTWPlayer(p).getDeaths();
            int defenses = plugin.getDb().getCTWPlayer(p).getDefenses();
            int wools = plugin.getDb().getCTWPlayer(p).getWoolCaptured();
            int bowKills = plugin.getDb().getCTWPlayer(p).getBowKills();
            int totalKills = kills+bowKills;

            int loses = played - wins;
            double kdr = (deaths == 0) ? kills : (double) kills / deaths;
            double wlr = (loses == 0) ? wins : (double) wins / loses;

            p.sendMessage(plugin.getLang().get(p, "stats")
                    .replaceAll("<player>", p.getName())
                    .replaceAll("<defenses>", String.valueOf(defenses))
                    .replaceAll("<wools>", String.valueOf(wools))
                    .replaceAll("<totalKills>", String.valueOf(totalKills))
                    .replaceAll("<bowKills>", String.valueOf(bowKills))
                    .replaceAll("<kdr>", String.format("%.2f", kdr)) // Formateado a 2 decimales
                    .replaceAll("<wlr>", String.format("%.2f", wlr))); // Formateado a 2 decimales
        }
        return false;
    }
}