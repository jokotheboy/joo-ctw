package io.github.Leonardo0013YT.UltraCTW.cmds;

import com.connorlinfoot.titleapi.TitleAPI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class BuyStoreCMD implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (cmd.getName().equalsIgnoreCase("bctitle")) {

            if (args.length < 2) {
                sender.sendMessage("§cUso correcto: /bctitle <usuario> <producto>");
                return true;
            }

            String username = args[0];
            String producto = args[1];

            String title = ChatColor.translateAlternateColorCodes(
                    '&',
                    "&f&k: &r&b¡&lCompra &e&l" + producto + " &b&lRealizada! &f&k:"
            );

            String subtitle = ChatColor.translateAlternateColorCodes(
                    '&',
                    "&6¡Gracias, &f" + username + " &6por tu compra!"
            );

            int fadeIn = 10;
            int stay = 60;
            int fadeOut = 10;

            for (Player player : Bukkit.getOnlinePlayers()) {
                TitleAPI.sendTitle(player, title, subtitle, fadeIn, stay, fadeOut);
                player.playSound(player.getLocation(), Sound.LEVEL_UP, 1.0f, 1.0f);
            }

            sender.sendMessage("§aTítulo de compra enviado correctamente.");
            return true;
        }

        return false;
    }
}