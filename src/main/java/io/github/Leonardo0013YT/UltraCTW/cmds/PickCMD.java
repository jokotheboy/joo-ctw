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
                                        if (name == ChatColor.BLUE) {
                                            plugin.getGm().getGameByPlayer(p).sendGameMessage(ChatColor.translateAlternateColorCodes('&',
                                                    "&9&l" + p.getName() + "&r&f picked player: &9&l" + target.getName()));
                                            plugin.getGm().getGameByPlayer(p).sendGameSound(Sound.NOTE_PLING);
                                        } else {
                                            plugin.getGm().getGameByPlayer(p).sendGameMessage(ChatColor.translateAlternateColorCodes('&',
                                                    "&c&l" + p.getName() + "&r&f picked player: &c&l" + target.getName()));
                                            plugin.getGm().getGameByPlayer(p).sendGameSound(Sound.NOTE_PLING);
                                        }

                                        plugin.getGm().getGameByPlayer(p).addPlayerTeam(target, gm.getGameByPlayer(p).getTeamPlayer(p));
                                        NametagEdit.getApi().setNametag(target, name + "", "");

                                        target.getInventory().clear();
                                        target.setGameMode(GameMode.ADVENTURE);
                                        target.setAllowFlight(true);
                                        target.setFlying(true);
                                        target.setFlySpeed(0.1f);
                                    } else {
                                        p.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName + "&cThat player is not online."));
                                    }
                                } else {
                                    p.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName + "&cOnly the leader can pick players."));
                                }
                            } else {
                                // Game already started or in other state
                                name = plugin.getGm().getGameByPlayer(p).getTeamPlayer(p).getColor();
                                plugin.getGm().getGameByPlayer(p).addPlayerTeam(target, gm.getGameByPlayer(p).getTeamPlayer(p));

                                if (name == ChatColor.BLUE) {
                                    plugin.getGm().getGameByPlayer(p).sendGameMessage(ChatColor.translateAlternateColorCodes('&',
                                            "&9&l" + p.getName() + "&r&f picked player: &9&l" + target.getName()));
                                    plugin.getGm().getGameByPlayer(p).sendGameSound(Sound.NOTE_PLING);
                                } else {
                                    plugin.getGm().getGameByPlayer(p).sendGameMessage(ChatColor.translateAlternateColorCodes('&',
                                            "&c&l" + p.getName() + "&r&f picked player: &c&l" + target.getName()));
                                    plugin.getGm().getGameByPlayer(p).sendGameSound(Sound.NOTE_PLING);
                                }
                            }
                        } else {
                            p.sendMessage(plugin.plName + ChatColor.RED + "That player is already in a team.");
                        }
                    } else {
                        p.sendMessage(plugin.plName + ChatColor.RED + "Player is offline.");
                    }
                } else {
                    p.sendMessage(plugin.plName + ChatColor.RED + "Only the leader can pick players.");
                }
            } else {
                p.sendMessage(plugin.plName + ChatColor.RED + "You are not currently in a game.");
            }
        }
        return false;
    }
}
