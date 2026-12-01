package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LinkCMD implements CommandExecutor {

    private final UltraCTW plugin;

    public LinkCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }
        Player p = (Player) sender;
        if (plugin.getDiscordManager() == null || !plugin.getDiscordManager().isEnabled()) {
            p.sendMessage(plugin.getLang().get(p, "ranked.discordNotEnabled"));
            return true;
        }
        String code = plugin.getDiscordManager().createLinkCode(p.getUniqueId());
        p.sendMessage(plugin.getLang().get(p, "ranked.linkCodeGenerated")
                .replace("<code>", code));
        return true;
    }
}