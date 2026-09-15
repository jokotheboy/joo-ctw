package io.github.Leonardo0013YT.UltraCTW.helpers;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public class PlayerHelper {


    public static String getRank(Player p) {
        if (p.hasPermission("ctw.owner") || p.isOp() ) {
            return ChatColor.translateAlternateColorCodes('&', "&c&lOWNER &r");
        } else if (p.hasPermission("ctw.admin")) {
            return ChatColor.translateAlternateColorCodes('&', "&a&lADMIN &r");
        } else if (p.hasPermission("ctw.mod")) {
            return ChatColor.translateAlternateColorCodes('&', "&9&lMOD &r");
        } else if (p.hasPermission("ctw.host")) {
            return ChatColor.translateAlternateColorCodes('&', "&2&lHOST &r");
        } else if (p.hasPermission("ctw.builder")) {
            return ChatColor.translateAlternateColorCodes('&', "&6&lBUILDER &r");
        }
       /* else if(p.hasPermission("ctw.sd")){
            return ChatColor.translateAlternateColorCodes('&', "&a&lS&2&lD &r");
        }
        else if(p.hasPermission("ctw.uni")){
            return ChatColor.translateAlternateColorCodes('&', "&6&lU&b&lC &r");
        }

        */
        else if(p.hasPermission("ctw.kick")){
            return ChatColor.translateAlternateColorCodes('&', "&a&lKICK &r");
        }else if (p.hasPermission("ctw.mvp")) {
            return ChatColor.translateAlternateColorCodes('&', "&d&lMISBO &r");
        }   else if (p.hasPermission("ctw.vip")) {
            //id de sebas
            if(p.getName().equals("Dalyne") || p.getName().equals("CerranoGuapo69")){
                return ChatColor.translateAlternateColorCodes('&', "&d&l67 &r");
            }
            return ChatColor.translateAlternateColorCodes('&', "&e&lMIPIN &r");
        }/*BORRAR LUEGO DEL VS O COMENTAR*//*BORRAR LUEGO DEL VS O COMENTAR*/

        return "";
    }

}
