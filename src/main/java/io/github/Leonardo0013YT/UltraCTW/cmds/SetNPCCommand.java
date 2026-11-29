package io.github.Leonardo0013YT.UltraCTW.cmds;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.managers.TiendaManager;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.List;

public class SetNPCCommand implements CommandExecutor {

    private final UltraCTW plugin;

    public SetNPCCommand(UltraCTW plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("uctw.admin")) {
            player.sendMessage(ChatColor.RED + "You don't have permission.");
            return true;
        }

        if (args.length != 2) {
            sendUsage(player);
            return true;
        }

        String npcType = args[0].toLowerCase();
        String team = args[1].toUpperCase();

        /*
         * Validar team.
         */
        if (!team.equals("RED") && !team.equals("BLUE")) {
            player.sendMessage(ChatColor.RED + "Invalid team.");
            player.sendMessage(ChatColor.YELLOW + "Available teams: RED, BLUE");
            return true;
        }

        /*
         * Buscar automáticamente la arena usando
         * el mundo actual del jugador.
         */
        String arenaName = getArenaByWorld(player);

        if (arenaName == null) {
            player.sendMessage(
                    ChatColor.RED +
                            "Could not find an arena associated with this world."
            );
            return true;
        }

        /*
         * Comprobar que el team exista en la arena.
         */
        String teamPath =
                "arenas." + arenaName +
                        ".teams." + team;

        if (!plugin.getArenas().isSet(teamPath)) {
            player.sendMessage(
                    ChatColor.RED +
                            "Team " + team +
                            " doesn't exist in arena " +
                            arenaName + "."
            );
            return true;
        }

        /*
         * ================================
         * SHOPKEEPER
         * ================================
         */
        if (npcType.equals("shopkeeper") ||
                npcType.equals("shop")) {

            String path =
                    "arenas." + arenaName +
                            ".npc." + team +
                            ".shopkeeper";

            plugin.getArenas().set(
                    path,
                    Utils.getLocationString(player.getLocation())
            );

            plugin.getArenas().save();

            player.sendMessage(
                    ChatColor.GREEN +
                            "Shopkeeper location saved!"
            );

            player.sendMessage(
                    ChatColor.GRAY + "Arena: " +
                            ChatColor.WHITE + arenaName
            );

            player.sendMessage(
                    ChatColor.GRAY + "Team: " +
                            getTeamColor(team) + team
            );

            return true;
        }

        /*
         * ================================
         * KIT NPC
         * ================================
         */

        TiendaManager tienda =
                plugin.getTiendaManager();

        if (tienda == null) {
            player.sendMessage(
                    ChatColor.RED +
                            "Shop manager is not loaded."
            );
            return true;
        }

        /*
         * Buscar el kit.
         *
         * Permite:
         *
         * /setnpc archer red
         * /setnpc archer_kit red
         *
         * Ambos encontrarán archer_kit.
         */
        String kitId =
                findKit(tienda, npcType);

        if (kitId == null) {

            player.sendMessage(
                    ChatColor.RED +
                            "Kit '" + npcType +
                            "' doesn't exist."
            );

            List<String> kits =
                    tienda.getKits();

            if (kits != null && !kits.isEmpty()) {

                player.sendMessage(
                        ChatColor.YELLOW +
                                "Available kits: " +
                                ChatColor.WHITE +
                                String.join(", ", kits)
                );
            }

            return true;
        }

        /*
         * Guardar posición exacta del NPC.
         *
         * Utils.getLocationString guarda la ubicación
         * usando el mismo sistema que ArenaSetup.
         */
        String path =
                "arenas." + arenaName +
                        ".npc." + team +
                        ".kits." + kitId;

        plugin.getArenas().set(
                path,
                Utils.getLocationString(
                        player.getLocation()
                )
        );

        plugin.getArenas().save();

        player.sendMessage(
                ChatColor.GREEN +
                        "Kit NPC location saved!"
        );

        player.sendMessage(
                ChatColor.GRAY + "Kit: " +
                        ChatColor.WHITE + kitId
        );

        player.sendMessage(
                ChatColor.GRAY + "Arena: " +
                        ChatColor.WHITE + arenaName
        );

        player.sendMessage(
                ChatColor.GRAY + "Team: " +
                        getTeamColor(team) + team
        );

        return true;
    }

    /*
     * Busca la arena correspondiente al mundo
     * en el que está actualmente el jugador.
     */
    private String getArenaByWorld(Player player) {

        YamlConfiguration config =
                plugin.getArenas().getConfig();

        ConfigurationSection arenasSection =
                config.getConfigurationSection("arenas");

        if (arenasSection == null) {
            return null;
        }

        String worldName =
                player.getWorld().getName();

        for (String arena :
                arenasSection.getKeys(false)) {

            String base =
                    "arenas." + arena;

            /*
             * Intentar encontrar la arena usando
             * lobby o spectator.
             */
            String lobby =
                    config.getString(
                            base + ".lobby"
                    );

            String spectator =
                    config.getString(
                            base + ".spectator"
                    );

            if (containsWorld(lobby, worldName) ||
                    containsWorld(spectator, worldName)) {

                return arena;
            }

            /*
             * Si no coincide, revisar los spawns
             * de los teams.
             */
            ConfigurationSection teamsSection =
                    config.getConfigurationSection(
                            base + ".teams"
                    );

            if (teamsSection == null) {
                continue;
            }

            for (String team :
                    teamsSection.getKeys(false)) {

                String spawn =
                        config.getString(
                                base +
                                        ".teams." +
                                        team +
                                        ".spawn"
                        );

                if (containsWorld(
                        spawn,
                        worldName
                )) {

                    return arena;
                }
            }
        }

        return null;
    }

    /*
     * Comprobar si un Location String pertenece
     * al mundo especificado.
     */
    private boolean containsWorld(
            String location,
            String worldName
    ) {

        if (location == null ||
                location.isEmpty()) {

            return false;
        }

        return location.contains(
                worldName
        );
    }

    /*
     * Busca un kit automáticamente.
     *
     * Ejemplo:
     *
     * archer
     *     -> archer_kit
     *
     * archer_kit
     *     -> archer_kit
     */
    private String findKit(
            TiendaManager tienda,
            String input
    ) {

        /*
         * Buscar exactamente como fue escrito.
         */
        if (tienda.esKit(input)) {
            return input;
        }

        /*
         * Probar agregando "_kit".
         */
        String withSuffix =
                input + "_kit";

        if (tienda.esKit(withSuffix)) {
            return withSuffix;
        }

        /*
         * Buscar ignorando "_kit".
         */
        for (String kit :
                tienda.getKits()) {

            String simplified =
                    kit.toLowerCase();

            if (simplified.endsWith("_kit")) {
                simplified =
                        simplified.substring(
                                0,
                                simplified.length() - 4
                        );
            }

            if (simplified.equalsIgnoreCase(input)) {
                return kit;
            }
        }

        return null;
    }

    /*
     * Color visual del team para los mensajes.
     */
    private ChatColor getTeamColor(
            String team
    ) {

        if (team.equalsIgnoreCase("RED")) {
            return ChatColor.RED;
        }

        if (team.equalsIgnoreCase("BLUE")) {
            return ChatColor.BLUE;
        }

        return ChatColor.WHITE;
    }

    /*
     * Ayuda del comando.
     */
    private void sendUsage(Player player) {

        player.sendMessage(
                ChatColor.YELLOW +
                        "NPC Setup Commands:"
        );

        player.sendMessage(
                ChatColor.WHITE +
                        "/setnpc shopkeeper <red|blue>"
        );

        player.sendMessage(
                ChatColor.WHITE +
                        "/setnpc <kit> <red|blue>"
        );

        player.sendMessage(
                ChatColor.GRAY +
                        "Example: /setnpc archer red"
        );
    }
}