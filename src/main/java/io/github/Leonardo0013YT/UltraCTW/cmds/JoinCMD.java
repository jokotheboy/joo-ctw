package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.managers.GameManager;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;

public class JoinCMD implements CommandExecutor {

    private UltraCTW plugin;
    public JoinCMD(UltraCTW plugin){
        this.plugin = plugin;
    }
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (sender instanceof  Player){
            Player p = (Player) sender;
            Game game = plugin.getGm().getGameByPlayer(p);
            File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
            FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
           boolean scrimEnabled = scrimConfig.getBoolean("enabled");
            if(game != null){
                if(game.getTeamPlayer(p) == null){
                    if (plugin.getRankedManager() != null && plugin.getRankedManager().isEnabled()) {
                        p.sendMessage(plugin.getLang().get(p, "ranked.teamJoinBlocked"));
                        return true;
                    }
                    if (!scrimEnabled){ // Verifica correctamente si está activado
                    plugin.getGem().createTeamsMenu(p, game);
                    }else{
                        p.sendMessage(plugin.plName+ChatColor.RED+"You can't join a team, Scrim mode Activated!");
                    }
                }else{
                    p.sendMessage(plugin.plName+ChatColor.RED+"You're already in the match!");
                }

            } else if (plugin.getCm().isLobbyWorld(p.getWorld())) {
                if (plugin.getGm().isPlayerInGame(p)) {
                    p.sendMessage(plugin.getLang().get("messages.alreadyIngame"));
                    return true;
                }
                Game selected2 = plugin.getGm().getSelectedGame();
                if (selected2 == null){
                    p.sendMessage(ChatColor.RED+"The match is restarting.");
                    return true;
                }
                if (selected2.getPlayers().size() >= selected2.getMax()) {
                    p.sendMessage(plugin.getLang().get("messages.maxPlayers"));
                    return true;
                }
                //esto agregue para verificar reinicio
                plugin.getGm().addPlayerGame(p, selected2.getId());
                if (!plugin.getGm().isPlayerInGame(p)) {
                    return true;
                }
                p.setGameMode(GameMode.SPECTATOR);

                //AL ENTRAR A UNA PARTIDA DESDE EL LOBBY PONER EN AVENTURA PARA PODER USAR ITEMS
                if(p.hasPermission("ctw.host")){
                    if(plugin.getGm().getGameByPlayer(p).getState() == State.WAITING || plugin.getGm().getGameByPlayer(p).getState() == State.STARTING){
                        p.setGameMode(GameMode.ADVENTURE);
                        p.setAllowFlight(true);
                        p.setFlying(true);
                        p.sendMessage("JOIN");
                    }

                }
                /*
                new BukkitRunnable() {
                    int attempts = 5; // Intentaremos forzar el modo 5 veces

                    @Override
                    public void run() {
                        if (plugin.getGm().getGameByPlayer(p) != null) {
                            if (plugin.getGm().getGameByPlayer(p).getState() == State.GAME) {
                                p.setGameMode(GameMode.SPECTATOR);
                            } else {
                                p.setGameMode(GameMode.ADVENTURE);
                                p.setAllowFlight(true);
                                p.setFlying(true);
                            }
                        }

                        attempts--;
                        if (attempts <= 0) {
                            this.cancel(); // Detenemos la tarea después de varios intentos
                        }
                    }
                }.runTaskTimer(plugin, 5L, 5L); // Se ejecutará cada 5 ticks hasta completar los intentos

                */
                int jugando = plugin.getGm().getGameByPlayer(p).getPlayers().size();
                int max = plugin.getGm().getGameByPlayer(p).getMax();

            }else{
                p.sendMessage(plugin.plName+ChatColor.RED+"You need to be in CTW to execute that command");
            }

        }else{
            plugin.sendLogMessage(plugin.plName+ ChatColor.RED+"You're not a player");
            return true;
        }
        return false;
    }
}
