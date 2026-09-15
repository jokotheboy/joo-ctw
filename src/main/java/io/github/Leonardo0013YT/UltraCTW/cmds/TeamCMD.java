package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.managers.GameManager;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamCMD implements CommandExecutor {

    private final UltraCTW plugin;

    public TeamCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (!(sender instanceof Player)) {
            return true;
        }

        Player p = (Player) sender;

        if (args.length == 0) {
            p.sendMessage(ChatColor.RED + "Usa /team <subcomando>");
            return true;
        }

        Game game = plugin.getGm().getGameByPlayer(p);

        if (game == null) {
            p.sendMessage(ChatColor.RED + "No estás en una partida.");
            return true;
        }


        switch (args[0].toLowerCase()) {

            case "setname":

                if (args.length < 3) {
                    p.sendMessage(ChatColor.RED + "Usa: /team setname <Nombre> <nombreNuevo>");
                    return true;
                }

                String oldName = args[1];
                ChatColor color;

                if (oldName.equalsIgnoreCase("blue")) {

                    color = ChatColor.BLUE;

                } else if (oldName.equalsIgnoreCase("red")) {

                    color = ChatColor.RED;

                } else {

                    color = ChatColor.WHITE;
                }

                Team team = game.getTeamByColor(color);

                // Verifica que el nombre coincida
                if (team == null) {
                    p.sendMessage(ChatColor.RED + "No existe un team con ese color.");
                    return true;
                }

                // Une todas las palabras del nuevo nombre
                StringBuilder builder = new StringBuilder();

                for (int i = 2; i < args.length; i++) {
                    builder.append(args[i]).append(" ");
                }

                String nombreNuevo = builder.toString().trim();

                team.setName(nombreNuevo, color);

                GameManager gm = plugin.getGm();

                gm.getGameByPlayer(p).sendGameMessage(
                        "§aNombre de Equipo " + color + oldName.toUpperCase() +
                                " §acambiado a: §r§l" + team.getName()
                );

                gm.getGameByPlayer(p).sendGameSound(Sound.ITEM_PICKUP);
                break;
        }

        return true;
    }
}