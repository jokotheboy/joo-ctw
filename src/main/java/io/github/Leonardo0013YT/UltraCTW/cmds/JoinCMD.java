package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.Arrays;

public class JoinCMD implements CommandExecutor {

    public static final String MENU_TITLE = "CTW Menu";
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
                    if (!scrimEnabled){ // Verifica correctamente si estǭ activado
                    plugin.getGem().createTeamsMenu(p, game);
                    }else{
                        p.sendMessage(plugin.plName+ChatColor.RED+"You can't join a team, Scrim mode Activated!");
                    }
                }else{
                    p.sendMessage(plugin.plName+ChatColor.RED+"You're already in the match!");
                }

            } else if (plugin.getCm().isLobbyWorld(p.getWorld())) {
                if (args.length > 0 && (args[0].equalsIgnoreCase("play") || args[0].equalsIgnoreCase("now") || args[0].equalsIgnoreCase("arena"))) {
                    doJoin(p);
                } else {
                    openJoinMenu(p);
                }

            }else{
                p.sendMessage(plugin.plName+ChatColor.RED+"You need to be in CTW to execute that command");
            }

        }else{
            plugin.sendLogMessage(plugin.plName+ ChatColor.RED+"You're not a player");
            return true;
        }
        return false;
    }

    public void openJoinMenu(Player p) {
        Inventory inv = Bukkit.createInventory(null, 45, MENU_TITLE);

        ItemStack green = pane((short) 5);
        // Borders only
        for (int i = 0; i < 45; i++) {
            int row = i / 9;
            int col = i % 9;
            if (row == 0 || row == 4 || col == 0 || col == 8) {
                inv.setItem(i, green.clone());
            }
        }

        // Menu items (play in the center)
        inv.setItem(20, button(Material.COMPASS, ChatColor.AQUA + "" + ChatColor.BOLD + "Ranked Menu",
                ChatColor.GRAY + "Abre el menu de cajas ranked"));
        inv.setItem(22, button(Material.PAPER, ChatColor.GREEN + "" + ChatColor.BOLD + "Entrar a la Arena",
                ChatColor.GRAY + "Entra a la partida como /join"));
        inv.setItem(24, button(Material.CHEST, ChatColor.YELLOW + "" + ChatColor.BOLD + "Kit Edit",
                ChatColor.GRAY + "Edita y guarda tu kit"));

        // Close button in corner
        inv.setItem(44, button(Material.REDSTONE, ChatColor.RED + "" + ChatColor.BOLD + "Cerrar",
                ChatColor.GRAY + "Cierra este menu"));

        p.openInventory(inv);
    }

    public void doJoin(Player p) {
        if (plugin.getGm().isPlayerInGame(p)) {
            p.sendMessage(plugin.getLang().get("messages.alreadyIngame"));
            return;
        }
        Game selected2 = plugin.getGm().getSelectedGame();
        if (selected2 == null){
            p.sendMessage(ChatColor.RED+"The match is restarting.");
            return;
        }
        if (selected2.getPlayers().size() >= selected2.getMax()) {
            p.sendMessage(plugin.getLang().get("messages.maxPlayers"));
            return;
        }
        //esto agregue para verificar reinicio
        plugin.getGm().addPlayerGame(p, selected2.getId());
        if (!plugin.getGm().isPlayerInGame(p)) {
            return;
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
                    this.cancel(); // Detenemos la tarea despuǸs de varios intentos
                }
            }
        }.runTaskTimer(plugin, 5L, 5L); // Se ejecutarǭ cada 5 ticks hasta completar los intentos

        */
        int jugando = plugin.getGm().getGameByPlayer(p).getPlayers().size();
        int max = plugin.getGm().getGameByPlayer(p).getMax();
    }

    private ItemStack button(Material mat, String name, String... lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(name);
        if (lore != null && lore.length > 0) meta.setLore(Arrays.asList(lore));
        it.setItemMeta(meta);
        return it;
    }

    private ItemStack pane(short data) {
        ItemStack it = new ItemStack(Material.STAINED_GLASS_PANE, 1, data);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(" ");
        it.setItemMeta(meta);
        return it;
    }
}