package io.github.Leonardo0013YT.UltraCTW.cmds;

import com.nametagedit.plugin.NametagEdit;
import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import io.github.Leonardo0013YT.UltraCTW.game.GameNoState;
import io.github.Leonardo0013YT.UltraCTW.managers.GameManager;
import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;

public class PickCMD implements CommandExecutor {

    private GameNoState gmne;
    private UltraCTW plugin;

    public PickCMD(UltraCTW plugin) {
        this.plugin = plugin;
    }

    ChatColor color;

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player) {
            Player p = (Player) sender;
            Player target = Bukkit.getPlayer(args[0]);
            GameManager gm = plugin.getGm();
            File playersFile = new File(plugin.getDataFolder(), "players.yml");
            FileConfiguration playersConfig = YamlConfiguration.loadConfiguration(playersFile);
            ChatColor name;

            if (gm.getGameByPlayer(p) != null) {
                if (playersConfig.contains("jugadores." + p.getUniqueId().toString()) || p.isOp() || p.hasPermission("ctw.host")) {
                    if (target != null && target.isOnline()) {
                        if (gm.getGameByPlayer(p).getTeamPlayer(target) == null) {
                            if (gm.getGameByPlayer(p).getState() == State.STARTING || gm.getGameByPlayer(p).getState() == State.WAITING) {
                                if (plugin.getGm().getGameByPlayer(p).getTeamPlayer(p).getColor() == ChatColor.RED ||
                                        plugin.getGm().getGameByPlayer(p).getTeamPlayer(p).getColor() == ChatColor.BLUE) {

                                    name = plugin.getGm().getGameByPlayer(p).getTeamPlayer(p).getColor();

                                    if (target.isOnline()) {
                                        String teamColor = (name == ChatColor.BLUE) ? "§9" : "§c";
                                        String pickMsg = plugin.getLang().get("messages.playerPicked")
                                                .replace("<color>", teamColor)
                                                .replace("<captain>", p.getName())
                                                .replace("<player>", target.getName());
                                        plugin.getGm().getGameByPlayer(p).sendGameMessage(pickMsg);
                                        plugin.getGm().getGameByPlayer(p).sendGameSound(Sound.NOTE_PLING);

                                        plugin.getGm().getGameByPlayer(p).addPlayerTeam(target, gm.getGameByPlayer(p).getTeamPlayer(p));
                                        NametagEdit.getApi().setNametag(target, name + "", "");

                                        target.getInventory().clear();
                                        target.setGameMode(GameMode.ADVENTURE);
                                        target.setAllowFlight(true);
                                        target.setFlying(true);
                                        target.setFlySpeed(0.1f);
                                    } else {
                                        p.sendMessage(plugin.plName + plugin.getLang().get(p, "messages.playerOfflinePick"));
                                    }
                                } else {
                                    p.sendMessage(plugin.plName + plugin.getLang().get(p, "messages.onlyLeaderPick"));
                                }
                            } else {
                                // Game already started or in other state
                                name = plugin.getGm().getGameByPlayer(p).getTeamPlayer(p).getColor();
                                plugin.getGm().getGameByPlayer(p).addPlayerTeam(target, gm.getGameByPlayer(p).getTeamPlayer(p));
                                String teamColor = (name == ChatColor.BLUE) ? "§9" : "§c";
                                String pickMsg = plugin.getLang().get("messages.playerPicked")
                                        .replace("<color>", teamColor)
                                        .replace("<captain>", p.getName())
                                        .replace("<player>", target.getName());
                                plugin.getGm().getGameByPlayer(p).sendGameMessage(pickMsg);
                                plugin.getGm().getGameByPlayer(p).sendGameSound(Sound.NOTE_PLING);
                            }
                        } else {
                            p.sendMessage(plugin.plName + plugin.getLang().get(p, "messages.playerAlreadyInTeamPick"));
                        }
                    } else {
                        p.sendMessage(plugin.plName + plugin.getLang().get(p, "messages.playerOfflinePick"));
                    }
                } else {
                    p.sendMessage(plugin.plName + plugin.getLang().get(p, "messages.onlyLeaderPick"));
                }
            } else {
                p.sendMessage(plugin.plName + plugin.getLang().get(p, "messages.notInMatch"));
            }
        }
        return false;
    }
}
