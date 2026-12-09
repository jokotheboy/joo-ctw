package io.github.Leonardo0013YT.UltraCTW.managers;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import io.github.Leonardo0013YT.UltraCTW.game.GamePlayer;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import com.sk89q.worldedit.CuboidClipboard;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.Vector;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.blocks.BaseBlock;
import com.sk89q.worldedit.bukkit.BukkitWorld;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Getter
public class RankedManager {

    public enum RankedPhase { IDLE, QUEUE, CAPTAIN_VOTE, ARENA_VETO, PICKING, PREPARATION, PLAYING }

    private final UltraCTW plugin;
    private final LinkedHashSet<UUID> queue = new LinkedHashSet<>(); // waiting queue
    private final List<UUID> matchPlayers = new ArrayList<>(); // active match participants
    private final Map<UUID, Boolean> captainVotes = new ConcurrentHashMap<>();
    private final Set<UUID> captainCandidates = new LinkedHashSet<>();
    private final List<UUID> captains = new ArrayList<>();
    private final Set<UUID> readyPlayers = new HashSet<>();
    private final Map<UUID, Integer> pickOrder = new HashMap<>();
    private final Set<UUID> boxedPlayers = new HashSet<>();
    private final Map<UUID, Location> boxLocations = new HashMap<>();
    private final Map<UUID, List<BlockState>> boxBlocks = new HashMap<>();
    private final List<String> vetoPool = new ArrayList<>();
    private final Set<String> vetoBanned = new HashSet<>();
    private final Map<UUID, Integer> teamAssignments = new HashMap<>();
    private final Map<UUID, List<org.bukkit.entity.ArmorStand>> pickHolograms = new HashMap<>();
    private final Map<String, UUID> boxSigns = new HashMap<>();
    private final Map<UUID, BukkitTask> pendingRejoins = new HashMap<>();
    private final Map<UUID, Integer> lastMatchEloDelta = new HashMap<>();
    private final Map<UUID, RankedPlayerStats> disconnectedStats = new HashMap<>();
    private final Map<UUID, RankedSkinCard.Avatar> matchAvatars = new HashMap<>();

    private static final class RankedPlayerStats {
        private int kills, deaths, captures, defenses, arrows;
        private double damage;

        private void add(GamePlayer player) {
            kills += player.getKills();
            deaths += player.getDeaths();
            captures += player.getCaptured();
            defenses += player.getDefenses();
            arrows += player.getArrowShots();
            damage += player.getDamageDealt();
        }

        private String summary() {
            return String.format(Locale.ROOT, "%d kills · %d muertes · %d defensas · %d lanas · %.1f daño · %d flechas",
                    kills, deaths, defenses, captures, damage, arrows);
        }
    }
    private Location topEloLocation;
    private int topEloTaskId = -1;
    private final java.util.List<org.bukkit.entity.ArmorStand> topEloStands = new java.util.ArrayList<>();

    private RankedPhase phase = RankedPhase.IDLE;
    private BukkitTask countdownTask;
    private BukkitTask voteTask;
    private BukkitTask pickTask;
    private BukkitTask preparationTask;
    private BukkitTask vetoTask;
    private int countdown;
    private int voteCountdown;
    private int pickCountdown;
    private int preparationCountdown;
    private int vetoCountdown;
    private int pickTurn = 0; // 0 captain1, 1 captain2
    private int pickNumber = 0;
    private int vetoTurn = 0; // 0 captain1, 1 captain2
    private boolean vetoThenPick = false;
    private boolean testMode = false;
    private Game rankedGame;
    private int rankedTeamSize;
    private final RankedProgress progress;
    private String progressSeason;
    private boolean matchEnded;

    public RankedManager(UltraCTW plugin) {
        this.plugin = plugin;
        if (!getRankedBoxesFile().exists()) plugin.saveResource("ranked_boxes.yml", false);
        progress = new RankedProgress(plugin, this);
        loadTopEloLocation();
        startTopEloTask();
    }

    public File getFile() {
        return new File(plugin.getDataFolder(), "ranked.yml");
    }

    public FileConfiguration getConfig() {
        return YamlConfiguration.loadConfiguration(getFile());
    }

    public void saveConfig(FileConfiguration cfg) {
        try {
            cfg.save(getFile());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public File getRankedBoxesFile() {
        return new File(plugin.getDataFolder(), "ranked_boxes.yml");
    }

    public FileConfiguration getRankedBoxesConfig() {
        return YamlConfiguration.loadConfiguration(getRankedBoxesFile());
    }

    private String resolvePlayerBoxSchematic(UUID uuid) {
        FileConfiguration boxes = getRankedBoxesConfig();
        String selected = boxes.getString("players." + uuid.toString());
        Player player = Bukkit.getPlayer(uuid);
        ConfigurationSection box = selected == null ? null : getBoxDefinition(boxes, selected);
        if (player != null && box != null && canUseBox(player, box, progress.ownedBoxes(player))) {
            String schematic = box.getString("schematic");
            if (schematic != null && !schematic.isEmpty()) {
                return schematic;
            }
        }
        String def = getConfig().getString("pickLobby.defaultBoxSchematic", "box_default.schematic");
        return (def == null || def.isEmpty()) ? "box_default.schematic" : def;
    }

    public String getPlayerBoxSelection(UUID uuid) {
        if (uuid == null) return null;
        return getRankedBoxesConfig().getString("players." + uuid.toString());
    }

    public void selectBox(Player player, String boxId) {
        FileConfiguration cfg = getRankedBoxesConfig();
        ConfigurationSection box = getBoxDefinition(cfg, boxId);
        if (box == null || !canUseBox(player, box, progress.ownedBoxes(player))) {
            player.sendMessage(ChatColor.RED + "Primero debes desbloquear esta caja.");
            return;
        }
        saveBoxSelection(player, cfg, boxId,
                ChatColor.translateAlternateColorCodes('&', box.getString("name", boxId)));
    }

    public void selectDefaultBox(Player player) {
        saveBoxSelection(player, getRankedBoxesConfig(), null, "Caja predeterminada");
    }

    private void saveBoxSelection(Player player, FileConfiguration cfg, String boxId, String name) {
        UUID uuid = player.getUniqueId();
        cfg.set("players." + uuid, boxId);
        try {
            cfg.save(getRankedBoxesFile());
        } catch (IOException e) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "No se pudo guardar la caja ranked de " + uuid, e);
            player.sendMessage(ChatColor.RED + "No se pudo guardar tu selección.");
            return;
        }
        player.sendMessage(ChatColor.GREEN + "Caja seleccionada: " + name);
    }

    public ConfigurationSection getBoxDefinition(String id) {
        return getBoxDefinition(getRankedBoxesConfig(), id);
    }

    private ConfigurationSection getBoxDefinition(FileConfiguration config, String id) {
        ConfigurationSection definitions = config.getConfigurationSection("definitions");
        if (definitions == null || !definitions.getKeys(false).contains(id)) return null;
        return definitions.getConfigurationSection(id);
    }

    public boolean canUseBox(Player player, ConfigurationSection box, List<String> owned) {
        String permission = box.getString("permission", "").trim();
        return player.isOp() || owned.contains(box.getName())
                || (!permission.isEmpty() && !permission.equalsIgnoreCase("none") && player.hasPermission(permission));
    }

    public boolean canBuyBox(ConfigurationSection box) {
        return box.getLong("price") > 0 && !box.getBoolean("pass-only");
    }

    public void onGameStarted(Game game) {
        if (isRankedGame(game) && phase == RankedPhase.PLAYING && !testMode) {
            progressSeason = getSeason();
            plugin.getDiscordManager().startTeamVoiceMatch(matchTeams(game));
            announceMatch(game, null);
        }
    }

    public void saveDepartingStats(Game game, Player player, GamePlayer stats) {
        if (progressSeason != null && !matchEnded && isRankedGame(game)
                && phase == RankedPhase.PLAYING && matchPlayers.contains(player.getUniqueId())) {
            disconnectedStats.computeIfAbsent(player.getUniqueId(), id -> new RankedPlayerStats()).add(stats);
        }
    }

    private Map<Team, List<UUID>> matchTeams(Game game) {
        List<Team> teams = new ArrayList<>(game.getTeams().values());
        Map<Team, List<UUID>> roster = new LinkedHashMap<>();
        for (UUID id : matchPlayers) {
            Integer index = teamAssignments.get(id);
            if (index != null && index >= 0 && index < teams.size()) {
                roster.computeIfAbsent(teams.get(index), team -> new ArrayList<>()).add(id);
            }
        }
        return roster;
    }

    private String playerName(UUID id) {
        String name = Bukkit.getOfflinePlayer(id).getName();
        return name == null ? "Jugador desconectado" : name;
    }

    public void showPlayerList(org.bukkit.command.CommandSender sender) {
        Collection<UUID> players = matchPlayers.isEmpty() ? queue : matchPlayers;
        if (players.isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "[Ranked] No hay jugadores en la cola ni en una partida.");
            return;
        }
        sender.sendMessage(ChatColor.GOLD + "[Ranked] " + (matchPlayers.isEmpty() ? "Cola" : "Participantes")
                + " (" + players.size() + ")");
        Set<UUID> listed = new HashSet<>();
        if (rankedGame != null && (phase == RankedPhase.PREPARATION || phase == RankedPhase.PLAYING)) {
            for (Map.Entry<Team, List<UUID>> entry : matchTeams(rankedGame).entrySet()) {
                sender.sendMessage(ChatColor.YELLOW + entry.getKey().getName() + ChatColor.GRAY + " · "
                        + entry.getValue().stream().map(this::playerName).collect(Collectors.joining(", ")));
                listed.addAll(entry.getValue());
            }
        }
        String remaining = players.stream().filter(id -> !listed.contains(id))
                .map(this::playerName).collect(Collectors.joining(", "));
        if (!remaining.isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + (listed.isEmpty() ? "" : "Sin equipo · ") + remaining);
        }
    }

    private void announceMatch(Game game, Team winner) {
        DiscordManager discord = plugin.getDiscordManager();
        if (!discord.isEnabled()) return;
        boolean finished = winner != null;
        String description = "**Modo** " + rankedTeamSize + "vs" + rankedTeamSize
                + " | **Mapa** " + discordLabel(game.getName())
                + " | **Temporada** " + discordLabel(progressSeason);
        Map<UUID, GamePlayer> activeStats = new HashMap<>();
        if (finished) {
            int time = game.getTime();
            description += " | **Duración** " + String.format(Locale.ROOT, "%d:%02d", time / 60, time % 60);
            game.getGamePlayer().forEach((player, stats) -> activeStats.put(player.getUniqueId(), stats));
        }
        Map<String, List<String>> sections = new LinkedHashMap<>();
        Map<String, List<RankedSkinCard.Avatar>> avatars = new LinkedHashMap<>();
        Map<UUID, Team> playersByTeam = new HashMap<>();
        Set<UUID> listed = new HashSet<>();
        List<Map.Entry<Team, List<UUID>>> teams = new ArrayList<>(matchTeams(game).entrySet());
        if (finished) teams.sort(Comparator.comparing(entry -> !entry.getKey().equals(winner)));
        for (Map.Entry<Team, List<UUID>> entry : teams) {
            Team team = entry.getKey();
            String heading = teamEmoji(team) + " " + discordLabel(team.getName());
            if (finished) heading += " · " + (team.equals(winner) ? "Ganador · " : "") + team.getCaptured().size() + " lanas";
            List<String> rows = sections.computeIfAbsent(heading, key -> new ArrayList<>());
            List<RankedSkinCard.Avatar> faces = avatars.computeIfAbsent(ChatColor.stripColor(team.getName()), key -> new ArrayList<>());
            for (UUID id : entry.getValue()) {
                rows.add(playerMatchLine(id, finished, activeStats.get(id)));
                faces.add(matchAvatars.computeIfAbsent(id, key -> new RankedSkinCard.Avatar(playerName(key), Bukkit.getPlayer(key))));
                playersByTeam.put(id, team);
                listed.add(id);
            }
        }
        for (UUID id : matchPlayers) {
            if (!listed.contains(id)) {
                sections.computeIfAbsent("Sin equipo", key -> new ArrayList<>())
                        .add(playerMatchLine(id, finished, activeStats.get(id)));
                avatars.computeIfAbsent("Sin equipo", key -> new ArrayList<>())
                        .add(matchAvatars.computeIfAbsent(id, key -> new RankedSkinCard.Avatar(playerName(key), Bukkit.getPlayer(key))));
            }
        }
        if (!captains.isEmpty()) {
            sections.put("Capitanes", Collections.singletonList(captains.stream()
                    .map(id -> teamEmoji(playersByTeam.get(id)) + " " + discordLabel(playerName(id)))
                    .collect(Collectors.joining(" / "))));
        }
        discord.sendMatchAnnouncement(finished ? "Ranked finalizada" : "Ranked iniciada",
                finished, game.getName(), description, sections, avatars);
    }

    private String playerMatchLine(UUID id, boolean finished, GamePlayer active) {
        String name = "**" + discordLabel(playerName(id)) + "**";
        if (!finished) return name;
        RankedPlayerStats stats = disconnectedStats.getOrDefault(id, new RankedPlayerStats());
        if (active != null) stats.add(active);
        Integer elo = lastMatchEloDelta.get(id);
        if (elo != null) {
            Player player = Bukkit.getPlayer(id);
            io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer profile =
                    player == null ? null : plugin.getDb().getCTWPlayer(player);
            name += profile == null ? String.format(Locale.ROOT, " · Elo %+d", elo)
                    : String.format(Locale.ROOT, " · %d → %d (%+d)", profile.getRankedElo() - elo, profile.getRankedElo(), elo);
        }
        return name + "\n" + stats.summary();
    }

    private String teamEmoji(Team team) {
        if (team == null || team.getColor() == null) return "⚪";
        switch (team.getColor()) {
            case RED:
            case DARK_RED: return "🔴";
            case BLUE:
            case DARK_BLUE:
            case AQUA:
            case DARK_AQUA: return "🔵";
            case GREEN:
            case DARK_GREEN: return "🟢";
            case YELLOW: return "🟡";
            case GOLD: return "🟠";
            case LIGHT_PURPLE:
            case DARK_PURPLE: return "🟣";
            case BLACK:
            case DARK_GRAY: return "⚫";
            default: return "⚪";
        }
    }

    private String discordLabel(String value) {
        return ChatColor.stripColor(value).replaceAll("[\\r\\n]+", " ")
                .replaceAll("([\\\\`*_~|<>])", "\\\\$1").replace("@", "@\u200B");
    }

    public void rewardAction(Game game, Player player, RankedProgress.Action action) {
        if (!isRankedGame(game) || phase != RankedPhase.PLAYING || progressSeason == null
                || matchEnded || game.getState() != State.GAME || !isParticipant(game, player)) return;
        progress.award(player, progressSeason, action);
    }

    private boolean isParticipant(Game game, Player player) {
        UUID id = player.getUniqueId();
        return matchPlayers.contains(id) && teamAssignments.containsKey(id) && game.getTeamPlayer(player) != null;
    }

    private void rewardMatchEnd(Game game, Team winner) {
        if (progressSeason == null || winner == null) return;
        for (UUID id : matchPlayers) {
            Player player = Bukkit.getPlayer(id);
            if (player == null || !isParticipant(game, player)) continue;
            if (winner.equals(game.getTeamPlayer(player))) {
                progress.award(player, progressSeason, RankedProgress.Action.PLAYED, RankedProgress.Action.WIN);
            } else {
                progress.award(player, progressSeason, RankedProgress.Action.PLAYED);
            }
        }
    }

    public boolean isEnabled() {
        return getConfig().getBoolean("enabled", false);
    }

    public boolean isTestMode() {
        return testMode;
    }

    public void setTestMode(boolean testMode) {
        this.testMode = testMode;
    }

    public RankedPhase getPhase() {
        return phase;
    }

    public Game getRankedGame() {
        return rankedGame;
    }

    public boolean isRankedGame(Game game) {
        return game != null && rankedGame != null && rankedGame.equals(game);
    }

    public boolean isRankedRace(Game game) {
        return rankedTeamSize == 1 && phase == RankedPhase.PLAYING && isRankedGame(game) && game.isState(State.GAME);
    }

    public boolean canEnterArena(Player p, Game game) {
        if (!isEnabled()) return true;
        if (p == null || game == null) return false;
        if (phase == RankedPhase.PREPARATION || phase == RankedPhase.PLAYING) {
            return true;
        }
        String phaseName = phase != null ? phase.name() : "IDLE";
        p.sendMessage(plugin.getLang().get(p, "ranked.cannotJoinArena")
                .replace("<state>", phaseName));
        return false;
    }

    public void setEnabled(boolean enabled) {
        FileConfiguration cfg = getConfig();
        cfg.set("enabled", enabled);
        saveConfig(cfg);
    }

    public int getTeamSize() {
        return Math.max(1, getConfig().getInt("teamSize", 5));
    }

    public String getSeason() {
        return getConfig().getString("season", "S1");
    }

    public void setSeason(String season) {
        FileConfiguration cfg = getConfig();
        cfg.set("season", season);
        saveConfig(cfg);
    }

    public int getRequiredPlayers() {
        if (testMode) return 1;
        return getTeamSize() * 2;
    }

    public boolean isInQueue(UUID uuid) {
        return queue.contains(uuid) || matchPlayers.contains(uuid);
    }

    public void joinQueue(Player p) {
        if (!isEnabled()) {
            p.sendMessage(plugin.getLang().get(p, "ranked.disabled"));
            return;
        }
        if (plugin.getGm().isPlayerInGame(p)) {
            p.sendMessage(plugin.getLang().get(p, "ranked.alreadyInGame"));
            return;
        }
        if (queue.contains(p.getUniqueId()) || matchPlayers.contains(p.getUniqueId())) {
            p.sendMessage(plugin.getLang().get(p, "ranked.alreadyInQueue"));
            return;
        }
        queue.add(p.getUniqueId());
        if (phase == RankedPhase.IDLE) {
            phase = RankedPhase.QUEUE;
        }
        broadcastWaiting(plugin.getLang().get("ranked.joinQueue")
                .replace("<player>", p.getName())
                .replace("<current>", String.valueOf(queue.size()))
                .replace("<max>", String.valueOf(getRequiredPlayers())));
        plugin.getDiscordManager().sendQueueJoin(p.getName(), queue.size(), getRequiredPlayers());
        plugin.getDiscordManager().moveToQueueChannel(p.getUniqueId());
        checkQueueStart();
    }

    public void leaveQueue(Player p) {
        if (matchPlayers.contains(p.getUniqueId()) && teamAssignments.containsKey(p.getUniqueId())) {
            p.sendMessage(plugin.getLang().get(p, "ranked.matchInProgress"));
            return;
        }
        if (matchPlayers.contains(p.getUniqueId())) {
            p.sendMessage(plugin.getLang().get(p, "ranked.matchInProgress"));
            return;
        }
        if (!queue.remove(p.getUniqueId())) {
            p.sendMessage(plugin.getLang().get(p, "ranked.notInQueue"));
            return;
        }
        captainVotes.remove(p.getUniqueId());
        readyPlayers.remove(p.getUniqueId());
        broadcastWaiting(plugin.getLang().get("ranked.leaveQueue")
                .replace("<player>", p.getName())
                .replace("<current>", String.valueOf(queue.size()))
                .replace("<max>", String.valueOf(getRequiredPlayers())));
        if (queue.size() < getRequiredPlayers() && countdownTask != null) {
            cancelCountdown();
            broadcastWaiting(plugin.getLang().get("ranked.countdownCancelled"));
        }
        if (phase == RankedPhase.QUEUE && queue.isEmpty() && matchPlayers.isEmpty()) {
            phase = RankedPhase.IDLE;
        }
    }

    public void checkQueueStartPublic() {
        checkQueueStart();
    }

    private void checkQueueStart() {
        if ((phase == RankedPhase.IDLE || phase == RankedPhase.QUEUE)
                && matchPlayers.isEmpty()
                && queue.size() >= getRequiredPlayers()
                && countdownTask == null) {
            if (phase == RankedPhase.IDLE) phase = RankedPhase.QUEUE;
            startQueueCountdown();
        }
    }

    private void ensurePlayersInGame() {
        // Legacy: keep for compatibility; ranked flow now moves to pick lobby first.
        movePlayersToPickLobby();
    }

    private void movePlayersToPickLobby() {
        Location dest = null;
        if (isPickLobbyEnabled()) {
            Location spawn = getPickLobbySpawn();
            if (spawn != null && spawn.getWorld() != null) dest = spawn;
        }
        if (dest == null) dest = plugin.getCm().getMainLobby();
        for (UUID uuid : new ArrayList<>(matchPlayers)) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) continue;
            if (dest != null && dest.getWorld() != null) p.teleport(dest);
            giveRankedItems(p);
        }
    }

    private List<Game> getRankedArenaCandidates() {
        io.github.Leonardo0013YT.UltraCTW.config.Settings arenas = new io.github.Leonardo0013YT.UltraCTW.config.Settings(plugin, "arenas", true, true);
        List<Game> rankedMaps = new ArrayList<>();
        for (Game g : plugin.getGm().getGames().values()) {
            if (arenas.getConfig().getBoolean("arenas." + g.getName() + ".ranked-mode") && isRankedArenaAvailable(g)) {
                rankedMaps.add(g);
            }
        }
        return rankedMaps;
    }

    private boolean isRankedArenaAvailable(Game g) {
        return g != null && g.isState(State.WAITING);
    }

    private Game selectRankedArena() {
        io.github.Leonardo0013YT.UltraCTW.config.Settings arenas = new io.github.Leonardo0013YT.UltraCTW.config.Settings(plugin, "arenas", true, true);
        File voteFile = new File(plugin.getDataFolder(), "votes.yml");
        FileConfiguration votes = YamlConfiguration.loadConfiguration(voteFile);
        String topMap = null;
        int maxVotes = -1;
        if (votes.contains("votos")) {
            for (String map : votes.getConfigurationSection("votos").getKeys(false)) {
                if (!arenas.getConfig().getBoolean("arenas." + map + ".ranked-mode")) continue;
                Game g = plugin.getGm().getGameByName(map);
                if (!isRankedArenaAvailable(g)) continue;
                int v = votes.getInt("votos." + map, 0);
                if (v > maxVotes) {
                    maxVotes = v;
                    topMap = map;
                }
            }
        }
        Game selected = null;
        if (topMap != null) {
            selected = plugin.getGm().getGameByName(topMap);
            if (!isRankedArenaAvailable(selected)) selected = null;
        }
        if (selected == null) {
            List<Game> rankedMaps = new ArrayList<>();
            for (Game g : plugin.getGm().getGames().values()) {
                if (arenas.getConfig().getBoolean("arenas." + g.getName() + ".ranked-mode") && isRankedArenaAvailable(g)) {
                    rankedMaps.add(g);
                }
            }
            if (!rankedMaps.isEmpty()) {
                selected = rankedMaps.get(new Random().nextInt(rankedMaps.size()));
            }
        }
        if (selected != null) {
            broadcast(plugin.getLang().get("ranked.arenaSelected").replace("<arena>", selected.getName()));
        }
        return selected;
    }

    private void startQueueCountdown() {
        countdown = getConfig().getInt("queue.countdownSeconds", 10);
        countdownTask = new BukkitRunnable() {
            @Override
            public void run() {
                removeOfflineFromQueue();
                if (queue.size() < getRequiredPlayers()) {
                    broadcast(plugin.getLang().get("ranked.countdownCancelled"));
                    cancelCountdown();
                    return;
                }
                if (countdown <= 0) {
                    cancelCountdown();
                    if (testMode) {
                        startTestModeSession();
                    } else {
                        startCaptainVote();
                    }
                    return;
                }
                broadcast(plugin.getLang().get("ranked.countdown").replace("<seconds>", String.valueOf(countdown)));
                countdown--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void cancelCountdown() {
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
    }

    private void startCaptainVote() {
        removeOfflineFromQueue();
        int configuredTeamSize = getTeamSize();
        int needed = configuredTeamSize * 2;
        if (queue.size() < needed) {
            if (matchPlayers.isEmpty()) phase = RankedPhase.QUEUE;
            broadcastWaiting(plugin.getLang().get("ranked.notEnoughPlayers"));
            checkQueueStart();
            return;
        }
        // Select only the required players in queue order for this match
        matchPlayers.clear();
        rankedTeamSize = configuredTeamSize;
        java.util.Iterator<UUID> itq = queue.iterator();
        while (itq.hasNext() && matchPlayers.size() < needed) {
            matchPlayers.add(itq.next());
            itq.remove();
        }
        ensurePlayersInGame();
        if (matchPlayers.size() <= 2) {
            captains.clear();
            captains.addAll(matchPlayers);
            broadcast(plugin.getLang().get("ranked.captainsSelected")
                    .replace("<captain1>", captains.size() > 0 ? Bukkit.getOfflinePlayer(captains.get(0)).getName() : "?")
                    .replace("<captain2>", captains.size() > 1 ? Bukkit.getOfflinePlayer(captains.get(1)).getName() : "?"));
            giveRankedItemsToAll();
            startArenaVeto(false);
            return;
        }
        phase = RankedPhase.CAPTAIN_VOTE;
        captainVotes.clear();
        captainCandidates.clear();
        captains.clear();
        captainCandidates.addAll(matchPlayers);
        voteCountdown = getConfig().getInt("queue.captainVoteSeconds", 20);
        broadcast(plugin.getLang().get("ranked.captainVoteStart").replace("<seconds>", String.valueOf(voteCountdown)));
        sendCaptainVoteButtons();

        voteTask = new BukkitRunnable() {
            @Override
            public void run() {
                removeOfflineFromMatch();
                if (matchPlayers.size() < needed) {
                    cancelVote();
                    broadcast(plugin.getLang().get("ranked.notEnoughPlayers"));
                    returnMatchPlayersToQueueFront();
                    resetRanked();
                    checkQueueStart();
                    return;
                }
                if (voteCountdown <= 0) {
                    cancelVote();
                    selectCaptainsFromVotes();
                    return;
                }
                if (voteCountdown == 20 || voteCountdown == 10 || voteCountdown <= 5) {
                    broadcast(plugin.getLang().get("ranked.captainVoteCountdown").replace("<seconds>", String.valueOf(voteCountdown)));
                }
                voteCountdown--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void sendCaptainVoteButtons() {
        List<UUID> list = new ArrayList<>(matchPlayers);
        for (UUID uuid : list) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null) continue;
            p.sendMessage(plugin.getLang().get(p, "ranked.captainVoteInstructions"));
            for (UUID candidate : list) {
                Player c = Bukkit.getPlayer(candidate);
                if (c == null) continue;
                p.sendMessage(ChatColor.YELLOW + "- " + ChatColor.WHITE + c.getName() + ChatColor.GRAY + " (/ranked vote " + c.getName() + ")");
            }
        }
    }

    public void voteCaptain(Player voter, String targetName) {
        if (phase != RankedPhase.CAPTAIN_VOTE) {
            voter.sendMessage(plugin.getLang().get(voter, "ranked.noVoteNow"));
            return;
        }
        if (!matchPlayers.contains(voter.getUniqueId())) {
            voter.sendMessage(plugin.getLang().get(voter, "ranked.notInQueue"));
            return;
        }
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null || !matchPlayers.contains(target.getUniqueId())) {
            voter.sendMessage(plugin.getLang().get(voter, "ranked.voteTargetInvalid"));
            return;
        }
        captainVotes.put(voter.getUniqueId(), true); // marks voted
        pickOrder.put(target.getUniqueId(), pickOrder.getOrDefault(target.getUniqueId(), 0) + 1);
        voter.sendMessage(plugin.getLang().get(voter, "ranked.voteAccepted").replace("<player>", target.getName()));
    }

    private void cancelVote() {
        if (voteTask != null) {
            voteTask.cancel();
            voteTask = null;
        }
    }

    private void selectCaptainsFromVotes() {
        ensurePlayersInGame();
        List<UUID> sorted = new ArrayList<>(matchPlayers);
        sorted.sort((a, b) -> Integer.compare(pickOrder.getOrDefault(b, 0), pickOrder.getOrDefault(a, 0)));
        captains.clear();
        for (UUID uuid : sorted) {
            if (captains.size() >= 2) break;
            if (Bukkit.getPlayer(uuid) != null) captains.add(uuid);
        }
        while (captains.size() < 2) {
            for (UUID uuid : matchPlayers) {
                if (!captains.contains(uuid) && Bukkit.getPlayer(uuid) != null) {
                    captains.add(uuid);
                    if (captains.size() == 2) break;
                }
            }
            if (captains.size() < 2) break;
        }
        if (captains.size() < 2) {
            broadcast(plugin.getLang().get("ranked.notEnoughPlayers"));
            returnMatchPlayersToQueueFront();
            resetRanked();
            checkQueueStart();
            return;
        }
        Player c1 = Bukkit.getPlayer(captains.get(0));
        Player c2 = Bukkit.getPlayer(captains.get(1));
        broadcast(plugin.getLang().get("ranked.captainsSelected")
                .replace("<captain1>", c1 != null ? c1.getName() : "Unknown")
                .replace("<captain2>", c2 != null ? c2.getName() : "Unknown"));

        giveRankedItemsToAll();
        if (rankedTeamSize == 1) {
            startArenaVeto(false);
        } else {
            startPickingPhaseAfterVeto();
        }
    }

    private void startDirectRankedStart() {
        ensurePlayersInGame();
        phase = RankedPhase.PREPARATION;
        assignCaptainsToTeams();
        setupPickLobbyForPlayers();
        readyPlayers.clear();
        preparationCountdown = 120;
        broadcast(plugin.getLang().get("ranked.preparationStart").replace("<seconds>", String.valueOf(preparationCountdown)));
        broadcast(plugin.getLang().get("ranked.readyInstructions"));
        startPreparationTimer();
    }

    private void startPickingPhase() {
        ensurePlayersInGame();
        phase = RankedPhase.PICKING;
        pickTurn = 0;
        pickCountdown = getConfig().getInt("queue.pickSeconds", 20);
        assignCaptainsToTeams();
        setupPickLobbyForPlayers();
        broadcast(plugin.getLang().get("ranked.pickingStart"));
        schedulePickTimer();
        promptPick();
    }

    private void assignCaptainsToTeams() {
        Game game = this.rankedGame != null ? this.rankedGame : plugin.getGm().getSelectedGame();
        if (game == null) return;
        this.rankedGame = game;
        List<Team> teamList = new ArrayList<>(game.getTeams().values());
        if (teamList.size() < 2) return;
        if (captains.size() > 0) teamAssignments.put(captains.get(0), 0);
        if (captains.size() > 1) teamAssignments.put(captains.get(1), 1);
        Player c1 = captains.size() > 0 ? Bukkit.getPlayer(captains.get(0)) : null;
        Player c2 = captains.size() > 1 ? Bukkit.getPlayer(captains.get(1)) : null;
        if (c1 != null) {
            readyPlayers.remove(c1.getUniqueId());
            if (plugin.getGm().isPlayerInGame(c1)) game.addPlayerTeam(c1, teamList.get(0));
        }
        if (c2 != null) {
            readyPlayers.remove(c2.getUniqueId());
            if (plugin.getGm().isPlayerInGame(c2)) game.addPlayerTeam(c2, teamList.get(1));
        }
        String n1 = c1 != null ? c1.getName() : "Captain1";
        String n2 = c2 != null ? c2.getName() : "Captain2";
        String t1 = teamList.get(0).getName();
        String t2 = teamList.get(1).getName();
        broadcast(plugin.getLang().get("ranked.captainTeamAssigned")
                .replace("<captain1>", n1).replace("<team1>", t1)
                .replace("<captain2>", n2).replace("<team2>", t2));
    }

    public boolean hasTeamAssignment(UUID uuid) {
        return teamAssignments.containsKey(uuid);
    }

    public boolean isInMatch(UUID uuid) {
        return matchPlayers.contains(uuid);
    }

    public void handleRejoinCommand(Player p) {
        if (p == null) return;
        if (!matchPlayers.contains(p.getUniqueId())) {
            p.sendMessage(plugin.getLang().get(p, "ranked.notInMatch"));
            return;
        }
        RankedPhase ph = phase;
        if (ph == RankedPhase.PICKING || ph == RankedPhase.CAPTAIN_VOTE || ph == RankedPhase.ARENA_VETO) {
            handleReconnectToPickLobby(p);
            return;
        }
        if (ph == RankedPhase.PREPARATION || ph == RankedPhase.PLAYING) {
            Game game = this.rankedGame;
            if (game == null) {
                p.sendMessage(plugin.getLang().get(p, "ranked.noGameAvailable"));
                return;
            }
            boolean wasInGame = plugin.getGm().isPlayerInGame(p) && game.equals(plugin.getGm().getGameByPlayer(p));
            if (!wasInGame) {
                plugin.getGm().addPlayerGame(p, game.getId());
            }
            boolean inGame = plugin.getGm().isPlayerInGame(p) && game.equals(plugin.getGm().getGameByPlayer(p));
            if (ph == RankedPhase.PREPARATION) {
                if (inGame && teamAssignments.containsKey(p.getUniqueId()) && game.getTeamPlayer(p) == null) {
                    Integer idx = teamAssignments.get(p.getUniqueId());
                    List<Team> teamList = new ArrayList<>(game.getTeams().values());
                    if (idx != null && idx >= 0 && idx < teamList.size()) {
                        game.addPlayerTeam(p, teamList.get(idx));
                    }
                }
                p.sendMessage(plugin.getLang().get(p, "ranked.rejoined"));
            } else {
                // PLAYING: addPlayerGame already triggers handlePlayerEnterArena; only call if already in game
                if (wasInGame && inGame) {
                    handlePlayerEnterArena(p, game);
                }
            }
            return;
        }
        p.sendMessage(plugin.getLang().get(p, "ranked.noRejoinNow"));
    }

    public void handleReconnectToPickLobby(Player p) {
        if (p == null || !p.isOnline()) return;
        if (!matchPlayers.contains(p.getUniqueId())) return;
        RankedPhase ph = phase;
        if (ph != RankedPhase.PICKING && ph != RankedPhase.CAPTAIN_VOTE && ph != RankedPhase.ARENA_VETO && ph != RankedPhase.PREPARATION) return;

        Location spawn = getPickLobbySpawn();
        if (spawn == null || spawn.getWorld() == null) spawn = plugin.getCm().getMainLobby();
        boolean captain = captains.contains(p.getUniqueId());

        if (captain) {
            if (spawn != null && spawn.getWorld() != null) p.teleport(spawn);
        } else if (teamAssignments.containsKey(p.getUniqueId())) {
            // already picked
            if (spawn != null && spawn.getWorld() != null) p.teleport(spawn);
        } else {
            // unpicked - put back in box
            Location box = boxLocations.get(p.getUniqueId());
            if (box != null && box.getWorld() != null) {
                boxedPlayers.add(p.getUniqueId());
                p.teleport(box.clone().add(0, 1, 0));
                if (!pickHolograms.containsKey(p.getUniqueId())) {
                    createPickHologram(p.getUniqueId(), box);
                }
                p.sendMessage(plugin.getLang().get(p, "ranked.boxedWait"));
            } else if (spawn != null && spawn.getWorld() != null) {
                p.teleport(spawn);
            }
        }

        giveRankedItems(p);
        p.sendMessage(plugin.getLang().get(p, "ranked.reconnectedPick"));

        if (ph == RankedPhase.PICKING && captain) {
            int idx = captains.indexOf(p.getUniqueId());
            if (idx != -1 && idx == pickTurn) {
                promptPick();
            } else {
                p.sendMessage(plugin.getLang().get(p, "ranked.waitPickTurn"));
            }
        } else if (ph == RankedPhase.ARENA_VETO && captain) {
            int idx = captains.indexOf(p.getUniqueId());
            if (idx != -1 && idx == (vetoTurn % Math.max(1, captains.size()))) {
                openVetoGui(p);
                p.sendMessage(plugin.getLang().get(p, "ranked.yourTurnVeto"));
            }
        }
    }

    public boolean isEligibleForRejoin(Player p, Game game) {
        if (p == null || game == null) return false;
        if (phase != RankedPhase.PLAYING) return false;
        if (rankedGame == null || !rankedGame.equals(game)) return false;
        if (game.getState() == State.FINISH || game.getState() == State.RESTARTING) return false;
        if (!matchPlayers.contains(p.getUniqueId())) return false;
        if (!teamAssignments.containsKey(p.getUniqueId())) return false;
        return game.getTeamPlayer(p) == null;
    }

    public void handlePlayerEnterArena(Player p, Game game) {
        if (!isEligibleForRejoin(p, game)) return;
        UUID uuid = p.getUniqueId();
        BukkitTask oldTask = pendingRejoins.remove(uuid);
        if (oldTask != null) oldTask.cancel();
        p.sendMessage(plugin.getLang().get(p, "ranked.rejoinCountdown").replace("<seconds>", "5"));
        BukkitTask task = new BukkitRunnable() {
            int seconds = 5;
            @Override
            public void run() {
                if (!p.isOnline()) { pendingRejoins.remove(uuid); cancel(); return; }
                if (phase != RankedPhase.PLAYING || rankedGame == null || !rankedGame.equals(game)) {
                    pendingRejoins.remove(uuid); cancel(); return;
                }
                if (!teamAssignments.containsKey(uuid) || !matchPlayers.contains(uuid)) {
                    pendingRejoins.remove(uuid); cancel(); return;
                }
                if (!plugin.getGm().isPlayerInGame(p) || !game.equals(plugin.getGm().getGameByPlayer(p))) {
                    pendingRejoins.remove(uuid); cancel(); return;
                }
                seconds--;
                if (seconds <= 0) {
                    pendingRejoins.remove(uuid);
                    cancel();
                    executeRejoin(p, game);
                    return;
                }
                p.sendMessage(plugin.getLang().get(p, "ranked.rejoinCountdown").replace("<seconds>", String.valueOf(seconds)));
            }
        }.runTaskTimer(plugin, 20L, 20L);
        pendingRejoins.put(uuid, task);
    }

    private void executeRejoin(Player p, Game game) {
        if (!isEligibleForRejoin(p, game)) return;
        Integer idx = teamAssignments.get(p.getUniqueId());
        if (idx == null) return;
        List<Team> teamList = new ArrayList<>(game.getTeams().values());
        if (idx < 0 || idx >= teamList.size()) return;
        Team team = teamList.get(idx);
        if (game.getTeamPlayer(p) == null) {
            game.addPlayerTeam(p, team);
        }
        p.sendMessage(plugin.getLang().get(p, "ranked.rejoined"));
    }

    private void applyTeamAssignments(Game game) {
        if (game == null) return;
        List<Team> teamList = new ArrayList<>(game.getTeams().values());
        for (Map.Entry<UUID, Integer> e : teamAssignments.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null || !p.isOnline()) continue;
            int idx = e.getValue();
            if (idx < 0 || idx >= teamList.size()) continue;
            if (game.getTeamPlayer(p) == null) {
                game.addPlayerTeam(p, teamList.get(idx));
            }
        }
    }

    private void schedulePickTimer() {
        if (pickTask != null) pickTask.cancel();
        pickTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (phase != RankedPhase.PICKING) {
                    cancel();
                    return;
                }
                if (pickCountdown <= 0) {
                    autoPick();
                    return;
                }
                if (pickCountdown == 20 || pickCountdown == 10 || pickCountdown <= 5) {
                    broadcast(plugin.getLang().get("ranked.pickCountdown").replace("<seconds>", String.valueOf(pickCountdown)));
                    Player cap = captains.size() > pickTurn ? Bukkit.getPlayer(captains.get(pickTurn)) : null;
                    if (cap != null) sendTitle(cap, ChatColor.GOLD + String.valueOf(pickCountdown), ChatColor.YELLOW + "segundos para pickear");
                }
                pickCountdown--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void promptPick() {
        if (phase != RankedPhase.PICKING) return;
        if (allPicked() || getAvailablePickUUIDs().isEmpty()) {
            finishPicking();
            return;
        }
        UUID captainUuid = captains.get(pickTurn);
        Player captain = Bukkit.getPlayer(captainUuid);
        if (captain == null || !captain.isOnline()) {
            String name = Bukkit.getOfflinePlayer(captainUuid).getName();
            broadcast(plugin.getLang().get("ranked.captainOfflinePick")
                    .replace("<captain>", name != null ? name : "Capitán")
                    .replace("<seconds>", String.valueOf(pickCountdown)));
            return;
        }
        captain.sendMessage(plugin.getLang().get(captain, "ranked.yourTurnPick"));
        sendTitle(captain, ChatColor.GOLD + "Tu turno", ChatColor.YELLOW + "Pickea un jugador");
        playSound(captain, "NOTE_PLING");
        List<String> available = getAvailablePickNames();
        captain.sendMessage(plugin.getLang().get(captain, "ranked.availablePlayers").replace("<players>", String.join(", ", available)));
    }

    public void handlePick(Player captain, String targetName) {
        if (phase != RankedPhase.PICKING) {
            captain.sendMessage(plugin.getLang().get(captain, "ranked.noPickNow"));
            return;
        }
        int idx = captains.indexOf(captain.getUniqueId());
        if (idx == -1 || idx != pickTurn) {
            captain.sendMessage(plugin.getLang().get(captain, "ranked.notYourPickTurn"));
            return;
        }
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null || !matchPlayers.contains(target.getUniqueId()) || captains.contains(target.getUniqueId()) || isPicked(target.getUniqueId())) {
            captain.sendMessage(plugin.getLang().get(captain, "ranked.pickInvalid"));
            return;
        }
        assignPickedPlayer(captain.getUniqueId(), target.getUniqueId());
    }

    private void assignPickedPlayer(UUID captainUuid, UUID targetUuid) {
        Game game = this.rankedGame != null ? this.rankedGame : plugin.getGm().getSelectedGame();
        int teamIdx = captains.indexOf(captainUuid);
        if (teamIdx < 0) teamIdx = pickTurn;
        teamAssignments.put(targetUuid, teamIdx);
        String captainName = Bukkit.getOfflinePlayer(captainUuid).getName();
        if (captainName == null) captainName = "Captain";
        String targetName = Bukkit.getOfflinePlayer(targetUuid).getName();
        if (targetName == null) targetName = "Player";
        String teamName = "Team " + (teamIdx + 1);
        Player target = Bukkit.getPlayer(targetUuid);
        if (game != null) {
            List<Team> teamList = new ArrayList<>(game.getTeams().values());
            if (teamIdx >= 0 && teamIdx < teamList.size()) {
                Team team = teamList.get(teamIdx);
                teamName = team.getName();
                if (target != null && plugin.getGm().isPlayerInGame(target) && game.getTeamPlayer(target) == null) {
                    game.addPlayerTeam(target, team);
                }
            }
        }
        unboxPlayer(targetUuid);
        String pickMsg = plugin.getLang().get("ranked.playerPicked")
                .replace("<captain>", captainName)
                .replace("<player>", targetName)
                .replace("<team>", teamName);
        broadcast(pickMsg);
        broadcastTitle(ChatColor.GREEN + captainName, ChatColor.YELLOW + "pickeó a " + ChatColor.WHITE + targetName);
        broadcastSound("ORB_PICKUP");
        pickNumber++;
        pickTurn = getPickTurnForNumber(pickNumber);
        pickCountdown = getConfig().getInt("queue.pickSeconds", 20);
        if (allPicked()) {
            finishPicking();
        } else {
            promptPick();
        }
    }

    private void autoPick() {
        UUID captainUuid = (pickTurn >= 0 && pickTurn < captains.size()) ? captains.get(pickTurn) : null;
        List<UUID> available = getAvailablePickUUIDs();
        if (available.isEmpty()) {
            available = getAvailablePickUUIDsIncludingOffline();
        }
        if (captainUuid == null || available.isEmpty()) {
            if (available.isEmpty()) { finishPicking(); return; }
            pickNumber++;
            pickTurn = getPickTurnForNumber(pickNumber);
            pickCountdown = getConfig().getInt("queue.pickSeconds", 20);
            if (allPicked()) finishPicking(); else promptPick();
            return;
        }
        UUID targetUuid = available.get(0);
        String targetName = Bukkit.getOfflinePlayer(targetUuid).getName();
        broadcast(plugin.getLang().get("ranked.autoPick").replace("<player>", targetName != null ? targetName : "Player"));
        assignPickedPlayer(captainUuid, targetUuid);
    }

    private List<UUID> getAvailablePickUUIDsIncludingOffline() {
        List<UUID> available = new ArrayList<>();
        for (UUID uuid : matchPlayers) {
            if (captains.contains(uuid)) continue;
            if (!isPicked(uuid)) available.add(uuid);
        }
        return available;
    }

    private boolean isPicked(UUID uuid) {
        if (teamAssignments.containsKey(uuid)) return true;
        Game game = this.rankedGame != null ? this.rankedGame : plugin.getGm().getSelectedGame();
        if (game == null) return false;
        Player p = Bukkit.getPlayer(uuid);
        return p != null && game.getTeamPlayer(p) != null;
    }

    private boolean allPicked() {
        for (UUID uuid : matchPlayers) {
            if (!isPicked(uuid)) return false;
        }
        return true;
    }

    private List<UUID> getAvailablePickUUIDs() {
        List<UUID> available = new ArrayList<>();
        for (UUID uuid : matchPlayers) {
            if (captains.contains(uuid)) continue;
            if (!isPicked(uuid) && Bukkit.getPlayer(uuid) != null) available.add(uuid);
        }
        return available;
    }

    private List<String> getAvailablePickNames() {
        List<String> names = new ArrayList<>();
        for (UUID uuid : getAvailablePickUUIDs()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) names.add(p.getName());
        }
        return names;
    }

    private void finishPicking() {
        if (pickTask != null) {
            pickTask.cancel();
            pickTask = null;
        }
        clearBoxes();
        giveRankedItemsToAll();
        startArenaVeto(false);
    }

    private void startPreparationTimer() {
        if (preparationTask != null) preparationTask.cancel();
        preparationTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (phase != RankedPhase.PREPARATION) {
                    cancel();
                    return;
                }
                if (allCaptainsReady() && preparationCountdown > 20) {
                    preparationCountdown = 20;
                    broadcast(plugin.getLang().get("ranked.allReady"));
                }
                if (preparationCountdown <= 0) {
                    startRankedMatch();
                    cancel();
                    return;
                }
                if (preparationCountdown == 60 || preparationCountdown == 30 || preparationCountdown == 20 || preparationCountdown == 10 || preparationCountdown <= 5) {
                    broadcast(plugin.getLang().get("ranked.preparationCountdown").replace("<seconds>", String.valueOf(preparationCountdown)));
                    broadcastTitle(ChatColor.GOLD + String.valueOf(preparationCountdown), ChatColor.YELLOW + "segundos para iniciar");
                    broadcastSound("NOTE_STICKS");
                }
                preparationCountdown--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    public void setReady(Player p, boolean ready) {
        if (phase != RankedPhase.PREPARATION) {
            p.sendMessage(plugin.getLang().get(p, "ranked.notPreparation"));
            return;
        }
        if (!captains.contains(p.getUniqueId())) {
            p.sendMessage(plugin.getLang().get(p, "ranked.onlyCaptainsReady"));
            return;
        }
        if (ready) {
            readyPlayers.add(p.getUniqueId());
            broadcast(plugin.getLang().get("ranked.captainReady").replace("<player>", p.getName()));
        } else {
            readyPlayers.remove(p.getUniqueId());
            broadcast(plugin.getLang().get("ranked.captainUnready").replace("<player>", p.getName()));
        }
        if (allCaptainsReady() && preparationCountdown > 20) {
            preparationCountdown = 20;
            broadcast(plugin.getLang().get("ranked.allReady"));
            broadcast(plugin.getLang().get("ranked.preparationCountdown").replace("<seconds>", String.valueOf(preparationCountdown)));
        }
    }

    private boolean allCaptainsReady() {
        for (UUID c : captains) {
            if (!readyPlayers.contains(c)) return false;
        }
        return captains.size() == 2;
    }

    private void startRankedMatch() {
        if (preparationTask != null) {
            preparationTask.cancel();
            preparationTask = null;
        }
        progressSeason = null;
        disconnectedStats.clear();
        matchAvatars.clear();
        matchEnded = false;
        phase = RankedPhase.PLAYING;
        Game game = this.rankedGame != null ? this.rankedGame : selectRankedArena();
        if (game == null) game = plugin.getGm().getSelectedGame();
        if (game == null) {
            broadcast(plugin.getLang().get("ranked.noGameAvailable"));
            returnMatchPlayersToQueueFront();
            resetRanked();
            // wait for an arena to become available; GameNoState.reset() will trigger checkQueueStartPublic()
            return;
        }
        this.rankedGame = game;
        plugin.getGm().setSelectedGame(game);
        for (UUID uuid : new ArrayList<>(matchPlayers)) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) {
                matchPlayers.remove(uuid);
                teamAssignments.remove(uuid);
                plugin.getDiscordManager().moveToWaitingRoom(uuid);
            } else if (!plugin.getGm().isPlayerInGame(p)) {
                plugin.getGm().addPlayerGame(p, game.getId());
            }
        }
        applyTeamAssignments(game);
        for (UUID uuid : new ArrayList<>(matchPlayers)) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) continue;
            p.setFlying(false);
            p.setAllowFlight(false);
        }
        broadcast(plugin.getLang().get("ranked.matchStarting"));
        try {
            java.lang.reflect.Field f = game.getClass().getDeclaredField("starting");
            f.setAccessible(true);
            f.setInt(game, 1);
        } catch (Exception ignored) {}
        game.setState(State.STARTING);
    }

    public void onRankedMatchEnd(Game game, Team winner) {
        if (!isRankedGame(game) || phase != RankedPhase.PLAYING || matchEnded) return;
        matchEnded = true;
        plugin.getDiscordManager().endTeamVoiceMatch();
        rewardMatchEnd(game, winner);
        applyElo(game, winner);
        if (progressSeason != null && winner != null) announceMatch(game, winner);
        java.util.LinkedHashSet<UUID> toSendSet = new java.util.LinkedHashSet<>(matchPlayers);
        if (game != null) {
            for (Player sp : new ArrayList<>(game.getSpectators())) {
                if (sp != null) toSendSet.add(sp.getUniqueId());
            }
        }
        List<UUID> toSend = new ArrayList<>(toSendSet);
        new BukkitRunnable() {
            int seconds = 5;
            @Override
            public void run() {
                if (seconds <= 0) {
                    java.util.LinkedHashSet<UUID> allToSend = new java.util.LinkedHashSet<>(toSend);
                    if (game != null) {
                        for (Player sp : new ArrayList<>(game.getSpectators())) {
                            if (sp != null) allToSend.add(sp.getUniqueId());
                        }
                        for (Player cp : new ArrayList<>(game.getCached())) {
                            if (cp != null) allToSend.add(cp.getUniqueId());
                        }
                    }
                    for (UUID uuid : allToSend) {
                        Player p = Bukkit.getPlayer(uuid);
                        if (p != null && p.isOnline()) {
                            plugin.getDiscordManager().moveToWaitingRoom(uuid);
                            if (plugin.getGm().isPlayerInGame(p)) {
                                plugin.getGm().removePlayerGame(p, true);
                            } else if (plugin.getCm().getMainLobby() != null && plugin.getCm().getMainLobby().getWorld() != null) {
                                p.teleport(plugin.getCm().getMainLobby());
                            }
                            p.setGameMode(org.bukkit.GameMode.SURVIVAL);
                            p.setAllowFlight(false);
                            p.setFlying(false);
                        }
                    }
                    resetRanked();
                    checkQueueStart();
                    cancel();
                    return;
                }
                broadcast(plugin.getLang().get("ranked.lobbyCountdown").replace("<seconds>", String.valueOf(seconds)));
                broadcastTitle(ChatColor.GOLD + String.valueOf(seconds), ChatColor.YELLOW + "Volviendo al lobby");
                broadcastSound("NOTE_STICKS");
                // also show countdown to spectators/cached who might not be in matchPlayers broadcast targets
                java.util.LinkedHashSet<UUID> countdownTargets = new java.util.LinkedHashSet<>(toSend);
                if (game != null) {
                    for (Player sp : new ArrayList<>(game.getSpectators())) {
                        if (sp != null) countdownTargets.add(sp.getUniqueId());
                    }
                    for (Player cp : new ArrayList<>(game.getCached())) {
                        if (cp != null) countdownTargets.add(cp.getUniqueId());
                    }
                }
                for (UUID uuid : countdownTargets) {
                    Player p = Bukkit.getPlayer(uuid);
                    if (p != null && p.isOnline() && !matchPlayers.contains(uuid)) {
                        sendTitle(p, ChatColor.GOLD + String.valueOf(seconds), ChatColor.YELLOW + "Volviendo al lobby");
                        p.sendMessage(plugin.getLang().get(p, "ranked.lobbyCountdown").replace("<seconds>", String.valueOf(seconds)));
                        playSound(p, "NOTE_STICKS");
                    }
                }
                seconds--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    public String getRankName(int elo) {
        if (elo >= 1800) return "OBSIDIAN";
        if (elo >= 1600) return "EMERALD";
        if (elo >= 1400) return "DIAMOND";
        if (elo >= 1200) return "GOLD";
        if (elo >= 1000) return "SILVER";
        return "BRONZE";
    }

    public String getRankDisplay(int elo) {
        String name = getRankName(elo);
        switch (name) {
            case "OBSIDIAN": return ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "OBSIDIAN";
            case "EMERALD": return ChatColor.GREEN + "" + ChatColor.BOLD + "EMERALD";
            case "DIAMOND": return ChatColor.AQUA + "" + ChatColor.BOLD + "DIAMOND";
            case "GOLD": return ChatColor.GOLD + "" + ChatColor.BOLD + "GOLD";
            case "SILVER": return ChatColor.GRAY + "" + ChatColor.BOLD + "SILVER";
            default: return ChatColor.DARK_GRAY + "" + ChatColor.BOLD + "BRONZE";
        }
    }

    private double getRankWinMultiplier(int elo) {
        String rank = getRankName(elo);
        switch (rank) {
            case "BRONZE": return 1.25;
            case "SILVER": return 1.15;
            case "GOLD": return 1.0;
            case "DIAMOND": return 0.90;
            case "EMERALD": return 0.85;
            case "OBSIDIAN": return 0.80;
            default: return 1.0;
        }
    }

    private double getRankLossMultiplier(int elo) {
        String rank = getRankName(elo);
        switch (rank) {
            case "BRONZE": return 0.75;
            case "SILVER": return 0.85;
            case "GOLD": return 1.0;
            case "DIAMOND": return 1.10;
            case "EMERALD": return 1.15;
            case "OBSIDIAN": return 1.20;
            default: return 1.0;
        }
    }

    public Integer getLastMatchEloDelta(UUID uuid) {
        return lastMatchEloDelta.get(uuid);
    }

    private void applyElo(Game game, Team winner) {
        if (game == null || winner == null) return;
        lastMatchEloDelta.clear();
        List<Player> winners = new ArrayList<>(winner.getMembers());
        List<Player> losers = new ArrayList<>();
        for (Team t : game.getTeams().values()) {
            if (t.equals(winner)) continue;
            losers.addAll(t.getMembers());
        }
        if (winners.isEmpty() || losers.isEmpty()) return;
        double avgW = winners.stream().mapToInt(p -> plugin.getDb().getCTWPlayer(p) != null ? plugin.getDb().getCTWPlayer(p).getRankedElo() : 1000).average().orElse(1000);
        double avgL = losers.stream().mapToInt(p -> plugin.getDb().getCTWPlayer(p) != null ? plugin.getDb().getCTWPlayer(p).getRankedElo() : 1000).average().orElse(1000);
        double expectedW = 1.0 / (1.0 + Math.pow(10.0, (avgL - avgW) / 400.0));
        int k = 32;
        int baseDeltaW = Math.max(1, (int) Math.round(k * (1.0 - expectedW)));
        int baseDeltaL = Math.max(1, (int) Math.round(k * (expectedW)));
        for (Player p : winners) {
            io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
            if (ctw == null) continue;
            int elo = ctw.getRankedElo();
            int deltaW = Math.max(1, (int) Math.round(baseDeltaW * getRankWinMultiplier(elo)));
            ctw.setRankedElo(elo + deltaW);
            ctw.addRankedWins(1);
            ctw.addRankedPlayed(1);
            lastMatchEloDelta.put(p.getUniqueId(), deltaW);
            p.sendMessage(plugin.getLang().get(p, "ranked.eloWin")
                    .replace("<elo>", String.valueOf(ctw.getRankedElo()))
                    .replace("<delta>", "+" + deltaW)
                    .replace("<rank>", getRankDisplay(ctw.getRankedElo())));
        }
        for (Player p : losers) {
            io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
            if (ctw == null) continue;
            int elo = ctw.getRankedElo();
            int deltaL = Math.min(elo, Math.max(1, (int) Math.round(baseDeltaL * getRankLossMultiplier(elo))));
            ctw.setRankedElo(elo - deltaL);
            ctw.addRankedLosses(1);
            ctw.addRankedPlayed(1);
            lastMatchEloDelta.put(p.getUniqueId(), -deltaL);
            p.sendMessage(plugin.getLang().get(p, "ranked.eloLose")
                    .replace("<elo>", String.valueOf(ctw.getRankedElo()))
                    .replace("<delta>", deltaL == 0 ? "0" : "-" + deltaL)
                    .replace("<rank>", getRankDisplay(ctw.getRankedElo())));
        }
        saveRankedPlayers(winners, losers);
    }

    private void saveRankedPlayers(List<Player> winners, List<Player> losers) {
        for (Player p : winners) plugin.getDb().savePlayer(p.getUniqueId(), false);
        for (Player p : losers) plugin.getDb().savePlayer(p.getUniqueId(), false);
    }

    public void resetRanked() {
        plugin.getDiscordManager().endTeamVoiceMatch();
        cancelCountdown();
        cancelVote();
        if (pickTask != null) { pickTask.cancel(); pickTask = null; }
        if (preparationTask != null) { preparationTask.cancel(); preparationTask = null; }
        if (vetoTask != null) { vetoTask.cancel(); vetoTask = null; }
        for (BukkitTask t2 : pendingRejoins.values()) { if (t2 != null) t2.cancel(); }
        pendingRejoins.clear();
        clearBoxes();
        matchPlayers.clear();
        captainVotes.clear();
        captainCandidates.clear();
        captains.clear();
        readyPlayers.clear();
        pickOrder.clear();
        pickTurn = 0;
        pickNumber = 0;
        vetoTurn = 0;
        vetoThenPick = false;
        vetoPool.clear();
        vetoBanned.clear();
        teamAssignments.clear();
        rankedGame = null;
        rankedTeamSize = 0;
        disconnectedStats.clear();
        matchAvatars.clear();
        phase = queue.isEmpty() ? RankedPhase.IDLE : RankedPhase.QUEUE;
    }

    public void forceStop() {
        plugin.getDiscordManager().endTeamVoiceMatch();
        // Collect all involved players before clearing state.
        LinkedHashSet<UUID> targets = new LinkedHashSet<>();
        targets.addAll(queue);
        targets.addAll(matchPlayers);
        targets.addAll(captainCandidates);
        targets.addAll(captains);
        targets.addAll(teamAssignments.keySet());
        targets.addAll(pendingRejoins.keySet());

        Game game = this.rankedGame;
        if (game != null) {
            try {
                for (Player p : new ArrayList<>(game.getPlayers())) {
                    if (p != null) targets.add(p.getUniqueId());
                }
            } catch (Throwable ignored) {}
            try {
                for (Player sp : new ArrayList<>(game.getSpectators())) {
                    if (sp != null) targets.add(sp.getUniqueId());
                }
            } catch (Throwable ignored) {}
        }

        // Clear boxes before teleport/removal.
        clearBoxes();

        // Remove players from game / send to lobby.
        for (UUID uuid : targets) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) continue;
            try {
                if (plugin.getGm().isPlayerInGame(p)) {
                    plugin.getGm().removePlayerGame(p, true);
                } else {
                    if (plugin.getCm().getMainLobby() != null && plugin.getCm().getMainLobby().getWorld() != null) {
                        p.teleport(plugin.getCm().getMainLobby());
                    }
                }
                p.setAllowFlight(false);
                p.setFlying(false);
            } catch (Throwable t) {
                try {
                    if (plugin.getCm().getMainLobby() != null && plugin.getCm().getMainLobby().getWorld() != null) {
                        p.teleport(plugin.getCm().getMainLobby());
                    }
                } catch (Throwable ignored) {}
            }
            p.sendMessage(ChatColor.RED + "[Ranked] La ranked fue detenida por un administrador.");
        }

        // Full reset (like reload of ranked state).
        cancelCountdown();
        cancelVote();
        if (pickTask != null) { pickTask.cancel(); pickTask = null; }
        if (preparationTask != null) { preparationTask.cancel(); preparationTask = null; }
        if (vetoTask != null) { vetoTask.cancel(); vetoTask = null; }
        for (BukkitTask t2 : pendingRejoins.values()) { if (t2 != null) t2.cancel(); }
        pendingRejoins.clear();
        clearBoxes();
        queue.clear();
        matchPlayers.clear();
        captainVotes.clear();
        captainCandidates.clear();
        captains.clear();
        readyPlayers.clear();
        pickOrder.clear();
        pickTurn = 0;
        pickNumber = 0;
        vetoTurn = 0;
        vetoThenPick = false;
        vetoPool.clear();
        vetoBanned.clear();
        teamAssignments.clear();
        rankedGame = null;
        rankedTeamSize = 0;
        disconnectedStats.clear();
        matchAvatars.clear();
        phase = RankedPhase.IDLE;
    }

    private void removeOfflineFromMatch() {
        Iterator<UUID> it = matchPlayers.iterator();
        while (it.hasNext()) {
            UUID uuid = it.next();
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) {
                it.remove();
                captainVotes.remove(uuid);
                readyPlayers.remove(uuid);
                teamAssignments.remove(uuid);
                plugin.getDiscordManager().moveToWaitingRoom(uuid);
            }
        }
    }


    private void returnMatchPlayersToQueueFront() {
        java.util.List<UUID> toReturn = new java.util.ArrayList<>(matchPlayers);
        matchPlayers.clear();
        java.util.LinkedHashSet<UUID> newQueue = new java.util.LinkedHashSet<>(toReturn);
        newQueue.addAll(queue);
        queue.clear();
        queue.addAll(newQueue);
    }
    private void removeOfflineFromQueue() {
        Iterator<UUID> it = queue.iterator();
        while (it.hasNext()) {
            UUID uuid = it.next();
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) {
                it.remove();
                plugin.getDiscordManager().moveToWaitingRoom(uuid);
            }
        }
    }

    private void broadcast(String msg) {
        java.util.Collection<UUID> targets = !matchPlayers.isEmpty() ? matchPlayers : queue;
        for (UUID uuid : targets) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) p.sendMessage(msg);
        }
        Bukkit.getConsoleSender().sendMessage("[Ranked] " + ChatColor.stripColor(msg));
    }

    private void broadcastWaiting(String msg) {
        for (UUID uuid : queue) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) p.sendMessage(msg);
        }
        Bukkit.getConsoleSender().sendMessage("[Ranked] " + ChatColor.stripColor(msg));
    }

    private void sendTitle(Player p, String title, String subtitle) {
        if (p == null) return;
        plugin.getVc().getReflection().sendTitle(title, subtitle, 5, 40, 10, p);
    }

    private void broadcastTitle(String title, String subtitle) {
        java.util.Collection<UUID> targets = !matchPlayers.isEmpty() ? matchPlayers : queue;
        for (UUID uuid : targets) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) sendTitle(p, title, subtitle);
        }
    }

    private void playSound(Player p, String sound) {
        if (p == null) return;
        try {
            p.playSound(p.getLocation(), org.bukkit.Sound.valueOf(sound), 1f, 1f);
        } catch (Exception ignored) {}
    }

    private void broadcastSound(String sound) {
        java.util.Collection<UUID> targets = !matchPlayers.isEmpty() ? matchPlayers : queue;
        for (UUID uuid : targets) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) playSound(p, sound);
        }
    }

    public boolean isCaptain(Player p) {
        return captains.contains(p.getUniqueId());
    }

    public boolean isBoxed(UUID uuid) {
        return boxedPlayers.contains(uuid);
    }

    public Location getBoxLocation(UUID uuid) {
        return boxLocations.get(uuid);
    }

    private boolean isPickLobbyEnabled() {
        return getConfig().getBoolean("pickLobby.enabled", false) && getConfig().getString("pickLobby.spawn") != null;
    }

    private Location getPickLobbySpawn() {
        return Utils.getStringLocation(getConfig().getString("pickLobby.spawn"));
    }

    private List<Location> getConfiguredBoxes() {
        List<Location> locs = new ArrayList<>();
        for (String s : getConfig().getStringList("pickLobby.boxes")) {
            Location l = Utils.getStringLocation(s);
            if (l != null) locs.add(l);
        }
        return locs;
    }

    private void startTestModeSession() {
        removeOfflineFromQueue();
        if (queue.isEmpty()) {
            broadcastWaiting(plugin.getLang().get("ranked.notEnoughPlayers"));
            resetRanked();
            return;
        }
        matchPlayers.clear();
        // In testmode take the first queued player (enough for testing)
        UUID first = queue.iterator().next();
        queue.remove(first);
        matchPlayers.add(first);
        rankedTeamSize = getTeamSize();

        phase = RankedPhase.PREPARATION;
        ensurePlayersInGame();
        clearBoxes();

        Location spawn = getPickLobbySpawn();
        if (spawn == null) spawn = plugin.getCm().getMainLobby();
        List<Location> boxes = getConfiguredBoxes();
        List<String> schematics = getAvailableTestBoxSchematics();
        java.util.Random rnd = new java.util.Random();

        if (boxes.isEmpty()) {
            // No configured boxes: still place one at spawn so the user can see something.
            Location fallback = (spawn != null ? spawn.clone() : null);
            if (fallback != null) {
                UUID fake = java.util.UUID.randomUUID();
                boxedPlayers.add(fake);
                boxLocations.put(fake, fallback.clone());
                String sch = schematics.isEmpty() ? getConfig().getString("pickLobby.defaultBoxSchematic", "box_default.schematic") : schematics.get(rnd.nextInt(schematics.size()));
                placeBoxSchematic(fake, fallback.clone(), sch);
            }
        } else {
            for (int i = 0; i < boxes.size(); i++) {
                Location box = boxes.get(i).clone();
                UUID fake = java.util.UUID.randomUUID();
                boxedPlayers.add(fake);
                boxLocations.put(fake, box.clone());
                String sch = schematics.isEmpty() ? getConfig().getString("pickLobby.defaultBoxSchematic", "box_default.schematic") : schematics.get(rnd.nextInt(schematics.size()));
                placeBoxSchematic(fake, box, sch);
            }
        }

        for (UUID uuid : new ArrayList<>(matchPlayers)) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) continue;
            if (spawn != null && spawn.getWorld() != null) {
                p.teleport(spawn.clone().add(0, 1, 0));
            }
            giveRankedItems(p);
            p.sendMessage(ChatColor.GREEN + "[Ranked] TestMode activo: cajas generadas en pick locations al azar. Usa /ranked stop para terminar.");
        }

        broadcast(ChatColor.YELLOW + "[Ranked] TestMode: sesión de prueba iniciada (cajas aleatorias).");
    }

    private List<String> getAvailableTestBoxSchematics() {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        FileConfiguration boxes = getRankedBoxesConfig();
        if (boxes.isConfigurationSection("definitions")) {
            for (String key : boxes.getConfigurationSection("definitions").getKeys(false)) {
                String sch = boxes.getString("definitions." + key + ".schematic");
                if (sch != null && !sch.trim().isEmpty()) out.add(sch.trim());
            }
        }
        String def = getConfig().getString("pickLobby.defaultBoxSchematic", "box_default.schematic");
        if (def != null && !def.trim().isEmpty()) out.add(def.trim());
        return new ArrayList<>(out);
    }

    private void setupPickLobbyForPlayers() {
        clearBoxes();
        if (!isPickLobbyEnabled()) return;
        Location spawn = getPickLobbySpawn();
        if (spawn == null || spawn.getWorld() == null) return;
        List<Location> boxes = getConfiguredBoxes();
        int boxIndex = 0;
        for (UUID uuid : matchPlayers) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null) continue;
            if (captains.contains(uuid)) {
                p.teleport(spawn);
                continue;
            }
            Location box = boxIndex < boxes.size() ? boxes.get(boxIndex++) : spawn;
            box = box.clone();
            boxLocations.put(uuid, box.clone());
            boxedPlayers.add(uuid);
            placeBoxSchematic(uuid, box);
            p.teleport(box.clone().add(0, 1, 0));
            p.sendMessage(plugin.getLang().get(p, "ranked.boxedWait"));
        }
    }

    private void placeBoxSchematic(UUID uuid, Location box) {
        placeBoxSchematic(uuid, box, resolvePlayerBoxSchematic(uuid));
    }

    private void placeBoxSchematic(UUID uuid, Location box, String schematic) {
        removeCage(uuid);
        boolean placed = pasteOrientedBox(uuid, box, schematic);
        if (!placed) {
            // restore any partial capture from failed attempt
            removeCage(uuid);
            String def = getConfig().getString("pickLobby.defaultBoxSchematic", "box_default.schematic");
            if (schematic != null && !schematic.equalsIgnoreCase(def)) {
                placed = pasteOrientedBox(uuid, box, def);
            }
        }
        if (!placed) {
            removeCage(uuid);
            plugin.getLogger().warning("[Ranked] No se pudo colocar la caja para " + uuid + " (schematic=" + schematic + "). No se bloquea el movimiento.");
        }
    }

    private boolean pasteOrientedBox(UUID uuid, Location box, String schematicName) {
        if (schematicName == null || schematicName.isEmpty() || box == null || box.getWorld() == null) return false;
        List<BlockState> saved = new ArrayList<>();
        try {
            File file = new File(Bukkit.getWorldContainer() + "/plugins/WorldEdit/schematics", schematicName);
            if (!file.exists()) {
                plugin.getLogger().warning("[Ranked] Box schematic not found: " + file.getPath());
                return false;
            }
            CuboidClipboard cc = CuboidClipboard.loadSchematic(file);

            // Find [RANKED] marker sign to know which way the box front faces in the schematic.
            Integer schematicFront = findRankedSignDirection(cc);
            Integer targetFront = yawToCardinal(box.getYaw());
            if (schematicFront != null && targetFront != null) {
                int rotations = rotationSteps(schematicFront, targetFront);
                for (int i = 0; i < rotations; i++) {
                    cc.rotate2D(90);
                }
            }

            // Save current blocks for cleanup, then paste.
            saved = captureClipboardRegion(box, cc);
            boxBlocks.put(uuid, saved);

            EditSession es = WorldEdit.getInstance().getEditSessionFactory()
                    .getEditSession(new BukkitWorld(box.getWorld()), Integer.MAX_VALUE);
            Vector pasteOrigin = new Vector(box.getBlockX(), box.getBlockY(), box.getBlockZ());
            cc.paste(es, pasteOrigin, false);
            es.flushQueue();
            updateBoxSignForPlayer(uuid, box, cc);
            return true;
        } catch (Throwable t) {
            plugin.getLogger().warning("[Ranked] Could not paste box schematic '" + schematicName + "': " + t.getMessage());
            // Restore captured states if we failed after capture.
            if (!saved.isEmpty()) {
                try {
                    for (BlockState st : saved) {
                        st.update(true, false);
                    }
                } catch (Throwable ignored) {
                }
                boxBlocks.remove(uuid);
            }
            return false;
        }
    }

    private List<BlockState> captureClipboardRegion(Location origin, CuboidClipboard cc) {
        List<BlockState> saved = new ArrayList<>();
        try {
            Vector off = cc.getOffset();
            Vector size = cc.getSize();
            int minX = origin.getBlockX() + off.getBlockX();
            int minY = origin.getBlockY() + off.getBlockY();
            int minZ = origin.getBlockZ() + off.getBlockZ();
            for (int x = 0; x < size.getBlockX(); x++) {
                for (int y = 0; y < size.getBlockY(); y++) {
                    for (int z = 0; z < size.getBlockZ(); z++) {
                        Block b = origin.getWorld().getBlockAt(minX + x, minY + y, minZ + z);
                        saved.add(b.getState());
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return saved;
    }

    /**
     * Returns facing direction of [RANKED] sign: 2=NORTH, 3=SOUTH, 4=WEST, 5=EAST. Null if not found.
     */
    private Integer findRankedSignDirection(CuboidClipboard cc) {
        try {
            Vector size = cc.getSize();
            for (int x = 0; x < size.getBlockX(); x++) {
                for (int y = 0; y < size.getBlockY(); y++) {
                    for (int z = 0; z < size.getBlockZ(); z++) {
                        BaseBlock block = cc.getPoint(new Vector(x, y, z));
                        if (block == null) continue;
                        int id = block.getId();
                        // 68 = wall sign, 63 = standing sign (legacy 1.8 ids)
                        if (id != 68 && id != 63) continue;
                        if (!isRankedSign(block)) continue;
                        int data = block.getData() & 0xF;
                        if (id == 68) {
                            // wall sign data is already cardinal facing
                            if (data >= 2 && data <= 5) return data;
                        } else {
                            // standing sign: convert rotation to nearest cardinal
                            return standingSignToCardinal(data);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private boolean isRankedSign(BaseBlock block) {
        try {
            if (!block.hasNbtData()) return false;
            com.sk89q.jnbt.CompoundTag nbt = block.getNbtData();
            if (nbt == null) return false;
            java.util.Map<String, com.sk89q.jnbt.Tag> values = nbt.getValue();
            if (values == null) return false;
            com.sk89q.jnbt.Tag t1 = values.get("Text1");
            if (t1 == null) return false;
            String line1 = String.valueOf(t1.getValue());
            if (line1 == null) return false;
            // Normalize JSON/text formats: "\"[RANKED]\"", "{\"text\":\"[RANKED]\"}", "[RANKED]"
            String clean = ChatColor.stripColor(line1).replace("\"", "").trim();
            if (clean.equalsIgnoreCase("[RANKED]")) return true;
            // handle JSON {"text":"[RANKED]"} style stripped loosely
            clean = line1.replaceAll("(?i)\\{.*?text\\s*:\\s*\"?\\[RANKED\\]\"?.*?\\}", "[RANKED]");
            clean = ChatColor.stripColor(clean).replace("\"", "").trim();
            return clean.equalsIgnoreCase("[RANKED]") || clean.toUpperCase().contains("[RANKED]");
        } catch (Throwable ignored) {
            return false;
        }
    }

    private int standingSignToCardinal(int data) {
        // 0=south,4=west,8=north,12=east (approx in 1.8 standing sign)
        if (data >= 12 || data <= 3) return 3; // south
        if (data <= 7) return 4; // west
        if (data <= 11) return 2; // north
        return 5; // east
    }

    private Integer yawToCardinal(float yaw) {
        float rot = yaw % 360f;
        if (rot < 0) rot += 360f;
        // Bukkit: 0=south, 90=west, 180=north, 270=east
        if (rot >= 315 || rot < 45) return 3; // south
        if (rot >= 45 && rot < 135) return 4; // west
        if (rot >= 135 && rot < 225) return 2; // north
        if (rot >= 225 && rot < 315) return 5; // east
        return 3;
    }

    private int rotationSteps(int fromCardinal, int toCardinal) {
        // clockwise order: SOUTH(3) -> WEST(4) -> NORTH(2) -> EAST(5)
        java.util.List<Integer> order = java.util.Arrays.asList(3, 4, 2, 5);
        int fromIdx = order.indexOf(fromCardinal);
        int toIdx = order.indexOf(toCardinal);
        if (fromIdx < 0 || toIdx < 0) return 0;
        int steps = (toIdx - fromIdx) % 4;
        if (steps < 0) steps += 4;
        return steps;
    }

    private void buildLegacyCage(UUID uuid, Location center) {
        removeCage(uuid);
        List<BlockState> saved = new ArrayList<>();
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();
        // 1x2 interior for player: floor at cy, air at cy+1,cy+2, ceiling at cy+3, walls around
        int[][] walls = {{1,0},{-1,0},{0,1},{0,-1}};
        for (int y = 1; y <= 2; y++) {
            for (int[] w : walls) {
                Block b = center.getWorld().getBlockAt(cx + w[0], cy + y, cz + w[1]);
                saved.add(b.getState());
                b.setType(Material.GLASS);
            }
        }
        Block floor = center.getWorld().getBlockAt(cx, cy, cz);
        saved.add(floor.getState());
        floor.setType(Material.GLASS);
        Block ceil = center.getWorld().getBlockAt(cx, cy + 3, cz);
        saved.add(ceil.getState());
        ceil.setType(Material.GLASS);
        boxBlocks.put(uuid, saved);
    }

    private void removeCage(UUID uuid) {
        List<BlockState> saved = boxBlocks.remove(uuid);
        if (saved == null) return;
        for (BlockState st : saved) {
            st.update(true, false);
        }
    }

    private void unboxPlayer(UUID uuid) {
        boxedPlayers.remove(uuid);
        boxLocations.remove(uuid);
        removePickHologram(uuid);
        removeBoxSign(uuid);
        removeCage(uuid);
        Player p = Bukkit.getPlayer(uuid);
        if (p != null) {
            p.sendMessage(plugin.getLang().get(p, "ranked.unboxed"));
        }
    }


    private void clearPickHolograms() {
        for (List<org.bukkit.entity.ArmorStand> list : pickHolograms.values()) {
            for (org.bukkit.entity.ArmorStand as : list) {
                if (as != null && !as.isDead()) as.remove();
            }
        }
        pickHolograms.clear();
    }

    private void removePickHologram(UUID uuid) {
        List<org.bukkit.entity.ArmorStand> list = pickHolograms.remove(uuid);
        if (list == null) return;
        for (org.bukkit.entity.ArmorStand as : list) {
            if (as != null && !as.isDead()) as.remove();
        }
    }

    private String boxSignKey(Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }

    private void removeBoxSign(UUID uuid) {
        if (uuid == null) return;
        boxSigns.entrySet().removeIf(e -> uuid.equals(e.getValue()));
    }

    public UUID getBoxedPlayerBySign(Location loc) {
        String key = boxSignKey(loc);
        return key == null ? null : boxSigns.get(key);
    }

    public void handleBoxSignPick(Player captain, Location signLoc) {
        if (captain == null || signLoc == null) return;
        if (phase != RankedPhase.PICKING) {
            captain.sendMessage(plugin.getLang().get(captain, "ranked.noPickNow"));
            return;
        }
        int idx = captains.indexOf(captain.getUniqueId());
        if (idx == -1 || idx != pickTurn) {
            captain.sendMessage(plugin.getLang().get(captain, "ranked.notYourPickTurn"));
            return;
        }
        UUID target = getBoxedPlayerBySign(signLoc);
        if (target == null || !matchPlayers.contains(target) || captains.contains(target) || isPicked(target)) {
            captain.sendMessage(plugin.getLang().get(captain, "ranked.pickInvalid"));
            return;
        }
        assignPickedPlayer(captain.getUniqueId(), target);
    }

    private void updateBoxSignForPlayer(UUID uuid, Location origin, CuboidClipboard cc) {
        try {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || origin == null || origin.getWorld() == null || cc == null) return;
            Vector off = cc.getOffset();
            Vector size = cc.getSize();
            int minX = origin.getBlockX() + off.getBlockX();
            int minY = origin.getBlockY() + off.getBlockY();
            int minZ = origin.getBlockZ() + off.getBlockZ();

            org.bukkit.block.Block found = null;
            for (int x = 0; x < size.getBlockX(); x++) {
                for (int y = 0; y < size.getBlockY(); y++) {
                    for (int z = 0; z < size.getBlockZ(); z++) {
                        org.bukkit.block.Block b = origin.getWorld().getBlockAt(minX + x, minY + y, minZ + z);
                        if (!(b.getState() instanceof org.bukkit.block.Sign)) continue;
                        org.bukkit.block.Sign s = (org.bukkit.block.Sign) b.getState();
                        String l1 = s.getLine(0);
                        if (l1 != null && ChatColor.stripColor(l1).toUpperCase().contains("[RANKED]")) {
                            found = b;
                            break;
                        }
                        if (found == null) found = b; // fallback to first sign
                    }
                    if (found != null && ((org.bukkit.block.Sign) found.getState()).getLine(0) != null
                            && ChatColor.stripColor(((org.bukkit.block.Sign) found.getState()).getLine(0)).toUpperCase().contains("[RANKED]")) {
                        break;
                    }
                }
                if (found != null && ((org.bukkit.block.Sign) found.getState()).getLine(0) != null
                        && ChatColor.stripColor(((org.bukkit.block.Sign) found.getState()).getLine(0)).toUpperCase().contains("[RANKED]")) {
                    break;
                }
            }

            if (found == null) return;
            org.bukkit.block.Sign sign = (org.bukkit.block.Sign) found.getState();
            io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
            int elo = ctw != null ? ctw.getRankedElo() : 1000;
            int wins = ctw != null ? ctw.getRankedWins() : 0;
            int losses = ctw != null ? ctw.getRankedLosses() : 0;

            String rank = getRankName(elo);
            sign.setLine(0, ChatColor.DARK_AQUA + trimSign(p.getName()));
            sign.setLine(1, ChatColor.YELLOW + trimSign(rank));
            sign.setLine(2, ChatColor.GRAY + "ELO: " + ChatColor.WHITE + elo);
            sign.setLine(3, ChatColor.GREEN + "W:" + wins + ChatColor.RED + " L:" + losses);
            sign.update(true, false);

            removeBoxSign(uuid);
            boxSigns.put(boxSignKey(found.getLocation()), uuid);
        } catch (Throwable ignored) {
        }
    }

    private String trimSign(String s) {
        if (s == null) return "";
        return s.length() > 16 ? s.substring(0, 16) : s;
    }

    private void createPickHologram(UUID uuid, Location box) {
        Player p = Bukkit.getPlayer(uuid);
        if (p == null || box == null || box.getWorld() == null) return;
        int cx = box.getBlockX(); int cy = box.getBlockY(); int cz = box.getBlockZ();
        removePickHologram(uuid);
        List<org.bukkit.entity.ArmorStand> stands = new ArrayList<>();
        io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
        int elo = ctw != null ? ctw.getRankedElo() : 1000;
        int wins = ctw != null ? ctw.getRankedWins() : 0;
        int losses = ctw != null ? ctw.getRankedLosses() : 0;
        String[] linesH = new String[]{
                ChatColor.AQUA + p.getName(),
                ChatColor.YELLOW + "ELO: " + ChatColor.WHITE + elo + " " + getRankDisplay(elo),
                ChatColor.GREEN + "W:" + wins + ChatColor.GRAY + " / " + ChatColor.RED + "L:" + losses
        };
        double baseY = cy + 3.2;
        for (int i = linesH.length - 1; i >= 0; i--) {
            Location hl = new Location(box.getWorld(), cx + 0.5, baseY, cz + 0.5);
            org.bukkit.entity.ArmorStand as = box.getWorld().spawn(hl, org.bukkit.entity.ArmorStand.class);
            as.setVisible(false);
            as.setGravity(false);
            as.setSmall(true);
            as.setCustomName(linesH[i]);
            as.setCustomNameVisible(true);
            as.setCanPickupItems(false);
            as.setBasePlate(false);
            as.setArms(false);
            stands.add(as);
            baseY += 0.25;
        }
        pickHolograms.put(uuid, stands);
    }
    public void clearBoxes() {
        clearPickHolograms();
        boxSigns.clear();
        for (UUID uuid : new ArrayList<>(boxBlocks.keySet())) {
            removeCage(uuid);
        }
        boxedPlayers.clear();
        boxLocations.clear();
        boxBlocks.clear();
    }

    public boolean isArenaVetoPhase() {
        return phase == RankedPhase.ARENA_VETO;
    }

    public String getVetoTitle() {
        return ChatColor.DARK_RED + "Ranked Veto";
    }

    private void cancelVetoTask() {
        if (vetoTask != null) {
            vetoTask.cancel();
            vetoTask = null;
        }
    }

    private void startArenaVeto(boolean thenPick) {
        this.vetoThenPick = thenPick;
        vetoPool.clear();
        vetoBanned.clear();
        vetoTurn = 0;
        cancelVetoTask();
        for (Game g : getRankedArenaCandidates()) {
            vetoPool.add(g.getName());
        }
        if (vetoPool.isEmpty()) {
            broadcast(plugin.getLang().get("ranked.noRankedArenas"));
            returnMatchPlayersToQueueFront();
            resetRanked();
            return;
        }
        if (vetoPool.size() == 1) {
            finishArenaVeto(vetoPool.get(0));
            return;
        }
        phase = RankedPhase.ARENA_VETO;
        broadcast(plugin.getLang().get("ranked.vetoStart"));
        openVetoGuiForCurrentCaptain();
    }

    public void openVetoGui(Player p) {
        if (phase != RankedPhase.ARENA_VETO) return;
        if (p == null) return;
        int size = ((vetoPool.size() / 9) + 1) * 9;
        if (size < 9) size = 9;
        org.bukkit.inventory.Inventory inv = Bukkit.createInventory(null, size, getVetoTitle());
        for (String map : vetoPool) {
            boolean banned = vetoBanned.contains(map);
            org.bukkit.inventory.ItemStack item = new org.bukkit.inventory.ItemStack(banned ? Material.STAINED_GLASS_PANE : Material.WOOL, 1, (short) (banned ? 14 : 5));
            org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
            meta.setDisplayName((banned ? ChatColor.RED : ChatColor.GREEN) + map);
            java.util.List<String> lore = new java.util.ArrayList<>();
            if (banned) {
                lore.add(ChatColor.RED + "Vetada");
            } else {
                lore.add(ChatColor.YELLOW + "Click para vetar");
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
            inv.addItem(item);
        }
        p.openInventory(inv);
    }

    private void openVetoGuiForCurrentCaptain() {
        if (phase != RankedPhase.ARENA_VETO) return;
        if (captains.isEmpty()) return;
        cancelVetoTask();
        UUID captainUuid = captains.get(vetoTurn % captains.size());
        Player captain = Bukkit.getPlayer(captainUuid);
        if (captain == null || !captain.isOnline()) {
            String name = Bukkit.getOfflinePlayer(captainUuid).getName();
            broadcast(plugin.getLang().get("ranked.captainOfflineVeto")
                    .replace("<captain>", name != null ? name : "Capitán")
                    .replace("<seconds>", String.valueOf(getConfig().getInt("queue.vetoSeconds", 20))));
            startVetoCountdown(captainUuid);
            return;
        }
        captain.sendMessage(plugin.getLang().get(captain, "ranked.yourTurnVeto"));
        sendTitle(captain, ChatColor.RED + "Tu turno", ChatColor.YELLOW + "Veta una arena");
        playSound(captain, "NOTE_PLING");
        openVetoGui(captain);
        startVetoCountdown(captainUuid);
    }

    private void startVetoCountdown(UUID captainUuid) {
        cancelVetoTask();
        vetoCountdown = getConfig().getInt("queue.vetoSeconds", 20);
        vetoTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (phase != RankedPhase.ARENA_VETO) { cancel(); return; }
                if (captains.isEmpty()) { cancel(); return; }
                UUID current = captains.get(vetoTurn % captains.size());
                if (!current.equals(captainUuid)) { cancel(); return; }
                if (vetoCountdown <= 0) {
                    List<String> remaining = new ArrayList<>();
                    for (String m : vetoPool) if (!vetoBanned.contains(m)) remaining.add(m);
                    if (!remaining.isEmpty()) {
                        String auto = remaining.get(new Random().nextInt(remaining.size()));
                        vetoBanned.add(auto);
                        broadcast(plugin.getLang().get("ranked.mapVetoedAuto").replace("<map>", auto));
                        broadcastTitle(ChatColor.RED + "Veto automático", ChatColor.YELLOW + auto);
                        broadcastSound("ANVIL_LAND");
                        Player cap = Bukkit.getPlayer(current);
                        if (cap != null && cap.isOnline()) cap.closeInventory();
                        List<String> rem2 = new ArrayList<>();
                        for (String m : vetoPool) if (!vetoBanned.contains(m)) rem2.add(m);
                        if (rem2.size() <= 1) {
                            finishArenaVeto(rem2.isEmpty() ? pickRandomRemainingVeto() : rem2.get(0));
                            cancel();
                            return;
                        }
                        vetoTurn++;
                        openVetoGuiForCurrentCaptain();
                    } else {
                        finishArenaVeto(pickRandomRemainingVeto());
                    }
                    cancel();
                    return;
                }
                if (vetoCountdown == 10 || vetoCountdown <= 5) {
                    Player cap = Bukkit.getPlayer(current);
                    if (cap != null && cap.isOnline()) {
                        cap.sendMessage(plugin.getLang().get(cap, "ranked.vetoCountdown").replace("<seconds>", String.valueOf(vetoCountdown)));
                        sendTitle(cap, ChatColor.RED + String.valueOf(vetoCountdown), ChatColor.YELLOW + "segundos para vetar");
                        playSound(cap, "NOTE_STICKS");
                    }
                }
                vetoCountdown--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    public UUID getCurrentVetoCaptain() {
        if (phase != RankedPhase.ARENA_VETO || captains.isEmpty()) return null;
        return captains.get(vetoTurn % captains.size());
    }

    public boolean isPickingPhase() {
        return phase == RankedPhase.PICKING;
    }

    public String getPickTitle() {
        return ChatColor.DARK_GREEN + "Ranked Pick";
    }

    public void openPickGui(Player captain) {
        if (phase != RankedPhase.PICKING || captain == null) return;
        if (!isCaptain(captain)) return;
        java.util.List<UUID> available = getAvailablePickUUIDs();
        int size = ((available.size() / 9) + 1) * 9;
        if (size < 9) size = 9;
        org.bukkit.inventory.Inventory inv = Bukkit.createInventory(null, size, getPickTitle());
        for (UUID uuid : available) {
            Player target = Bukkit.getPlayer(uuid);
            if (target == null) continue;
            org.bukkit.inventory.ItemStack item = new org.bukkit.inventory.ItemStack(Material.SKULL_ITEM, 1, (short) 3);
            org.bukkit.inventory.meta.SkullMeta meta = (org.bukkit.inventory.meta.SkullMeta) item.getItemMeta();
            meta.setOwner(target.getName());
            meta.setDisplayName(ChatColor.GREEN + target.getName());
            java.util.List<String> lore = new java.util.ArrayList<>();
            lore.add(ChatColor.YELLOW + "Click para pickear");
            meta.setLore(lore);
            item.setItemMeta(meta);
            inv.addItem(item);
        }
        captain.openInventory(inv);
    }

    public void handlePickGuiClick(Player captain, String targetName) {
        if (phase != RankedPhase.PICKING) return;
        handlePick(captain, targetName);
        if (captain.isOnline() && phase == RankedPhase.PICKING) {
            int idx = captains.indexOf(captain.getUniqueId());
            if (idx == pickTurn) openPickGui(captain);
            else captain.closeInventory();
        } else if (captain.isOnline()) {
            captain.closeInventory();
        }
    }

    public void giveRankedItems(Player p) {
        if (p == null) return;
        p.getInventory().clear();
        p.getInventory().setArmorContents(null);
        boolean captain = isCaptain(p);
        if (captain) {
            org.bukkit.inventory.ItemStack veto = new org.bukkit.inventory.ItemStack(Material.PAPER);
            org.bukkit.inventory.meta.ItemMeta vm = veto.getItemMeta();
            vm.setDisplayName(ChatColor.GOLD + "Veto de Arenas");
            veto.setItemMeta(vm);
            p.getInventory().setItem(2, veto);

            org.bukkit.inventory.ItemStack pick = new org.bukkit.inventory.ItemStack(Material.NETHER_STAR);
            org.bukkit.inventory.meta.ItemMeta pm = pick.getItemMeta();
            pm.setDisplayName(ChatColor.AQUA + "Pickear Jugadores");
            pick.setItemMeta(pm);
            p.getInventory().setItem(6, pick);
        }
        p.updateInventory();
    }

    public void giveRankedItemsToAll() {
        for (UUID uuid : matchPlayers) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()) giveRankedItems(p);
        }
    }

    public void handleVetoClick(Player p, String mapName) {
        if (phase != RankedPhase.ARENA_VETO || p == null) return;
        if (captains.isEmpty() || !p.getUniqueId().equals(captains.get(vetoTurn % captains.size()))) {
            p.sendMessage(plugin.getLang().get(p, "ranked.notYourVetoTurn"));
            return;
        }
        if (!vetoPool.contains(mapName) || vetoBanned.contains(mapName)) return;
        vetoBanned.add(mapName);
        broadcast(plugin.getLang().get("ranked.mapVetoed").replace("<player>", p.getName()).replace("<map>", mapName));
        broadcastTitle(ChatColor.RED + p.getName(), ChatColor.YELLOW + "vetó " + ChatColor.WHITE + mapName);
        broadcastSound("ANVIL_LAND");
        cancelVetoTask();
        p.closeInventory();
        List<String> remaining = new ArrayList<>();
        for (String m : vetoPool) if (!vetoBanned.contains(m)) remaining.add(m);
        if (remaining.size() <= 1) {
            finishArenaVeto(remaining.isEmpty() ? pickRandomRemainingVeto() : remaining.get(0));
            return;
        }
        vetoTurn++;
        openVetoGuiForCurrentCaptain();
    }

    private String pickRandomRemainingVeto() {
        List<String> remaining = new ArrayList<>();
        for (String m : vetoPool) if (!vetoBanned.contains(m)) remaining.add(m);
        if (remaining.isEmpty()) remaining.addAll(vetoPool);
        return remaining.get(new Random().nextInt(remaining.size()));
    }

    private void finishArenaVeto(String selectedMap) {
        cancelVetoTask();
        Game selected = plugin.getGm().getGameByName(selectedMap);
        if (selected == null) {
            List<Game> cands = getRankedArenaCandidates();
            if (!cands.isEmpty()) selected = cands.get(0);
        }
        if (selected == null) {
            broadcast(plugin.getLang().get("ranked.noGameAvailable"));
            resetRanked();
            return;
        }
        this.rankedGame = selected;
        plugin.getGm().setSelectedGame(selected);
        broadcast(plugin.getLang().get("ranked.arenaSelected").replace("<arena>", selected.getName()));
        startArenaPrepAfterVeto();
    }

    private int getPickTurnForNumber(int n) {
        int[] order = new int[]{0, 1, 0, 1, 1, 0, 1, 0}; // ABABBABA
        if (n < order.length) return order[n];
        return n % 2;
    }

    private void startPickingPhaseAfterVeto() {
        phase = RankedPhase.PICKING;
        pickNumber = 0;
        pickTurn = getPickTurnForNumber(0);
        pickCountdown = getConfig().getInt("queue.pickSeconds", 20);
        assignCaptainsToTeams();
        setupPickLobbyForPlayers();
        broadcast(plugin.getLang().get("ranked.pickingStart"));
        schedulePickTimer();
        promptPick();
    }

    private void startArenaPrepAfterVeto() {
        assignCaptainsToTeams();
        clearBoxes();
        phase = RankedPhase.PREPARATION;
        readyPlayers.clear();
        preparationCountdown = 120;
        new BukkitRunnable() {
            int seconds = 5;
            @Override
            public void run() {
                if (phase != RankedPhase.PREPARATION || rankedGame == null) {
                    cancel();
                    return;
                }
                if (seconds <= 0) {
                    ensurePlayersInGameArena();
                    applyTeamAssignments(rankedGame);
                    for (UUID uuid : new ArrayList<>(matchPlayers)) {
                        Player p = Bukkit.getPlayer(uuid);
                        if (p == null || !p.isOnline()) continue;
                        p.setAllowFlight(true);
                        p.setFlying(true);
                    }
                    broadcast(plugin.getLang().get("ranked.preparationStart").replace("<seconds>", String.valueOf(preparationCountdown)));
                    broadcast(plugin.getLang().get("ranked.readyInstructions"));
                    startPreparationTimer();
                    cancel();
                    return;
                }
                broadcast(plugin.getLang().get("ranked.arenaTeleportCountdown").replace("<seconds>", String.valueOf(seconds)));
                broadcastTitle(ChatColor.GOLD + String.valueOf(seconds), ChatColor.YELLOW + "Moviendo a la arena");
                broadcastSound("NOTE_STICKS");
                seconds--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void ensurePlayersInGameArena() {
        if (rankedGame == null) rankedGame = plugin.getGm().getSelectedGame();
        if (rankedGame == null) return;
        plugin.getGm().setSelectedGame(rankedGame);
        for (UUID uuid : new ArrayList<>(matchPlayers)) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null || !p.isOnline()) continue;
            if (!plugin.getGm().isPlayerInGame(p)) {
                plugin.getGm().addPlayerGame(p, rankedGame.getId());
            }
        }
    }

    public void loadTopEloLocation() {
        FileConfiguration cfg = getConfig();
        String s = cfg.getString("topElo.location");
        if (s != null && !s.isEmpty()) {
            topEloLocation = io.github.Leonardo0013YT.UltraCTW.utils.Utils.getStringLocation(s);
        } else {
            topEloLocation = null;
        }
    }

    public void setTopEloLocation(Location loc) {
        this.topEloLocation = loc == null ? null : loc.clone();
        FileConfiguration cfg = getConfig();
        if (this.topEloLocation == null) {
            cfg.set("topElo.location", null);
        } else {
            cfg.set("topElo.location", io.github.Leonardo0013YT.UltraCTW.utils.Utils.getLocationString(this.topEloLocation));
        }
        saveConfig(cfg);
        refreshTopEloHologram();
    }

    public void startTopEloTask() {
        if (topEloTaskId != -1) return;
        topEloTaskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::refreshTopEloHologram, 20L * 10, 20L * 60);
    }

    public void stopTopEloTask() {
        if (topEloTaskId != -1) {
            Bukkit.getScheduler().cancelTask(topEloTaskId);
            topEloTaskId = -1;
        }
        removeTopEloHologram();
    }

    private void removeTopEloHologram() {
        for (org.bukkit.entity.ArmorStand as : topEloStands) {
            if (as != null && !as.isDead()) as.remove();
        }
        topEloStands.clear();
    }

    public void refreshTopEloHologram() {
        if (topEloLocation == null || topEloLocation.getWorld() == null) return;
        removeTopEloHologram();
        java.util.List<String> top = plugin.getDb().getTopRankedElo(10);
        java.util.List<String> lines = new java.util.ArrayList<>();
        lines.add(ChatColor.GOLD + "" + ChatColor.BOLD + "TOP RANKED ELO");
        lines.add(ChatColor.GRAY + "(Top 10)");
        int i = 1;
        for (String entry : top) {
            String[] parts = entry.split(":");
            if (parts.length < 2) continue;
            String name = parts[0];
            int elo = 1000;
            try { elo = Integer.parseInt(parts[1]); } catch (NumberFormatException ignored) {}
            lines.add(ChatColor.YELLOW + "#" + i + " " + ChatColor.WHITE + name + " " + ChatColor.GRAY + "- " + ChatColor.AQUA + elo + " " + getRankDisplay(elo));
            i++;
        }
        if (i == 1) lines.add(ChatColor.GRAY + "Sin datos");
        Location base = topEloLocation.clone().add(0, (lines.size() - 1) * 0.30, 0);
        for (int j = 0; j < lines.size(); j++) {
            Location loc = base.clone().add(0, -(j * 0.30), 0);
            org.bukkit.entity.ArmorStand as = loc.getWorld().spawn(loc, org.bukkit.entity.ArmorStand.class);
            as.setVisible(false);
            as.setGravity(false);
            as.setCustomName(lines.get(j));
            as.setCustomNameVisible(true);
            as.setSmall(true);
            try { as.setMarker(true); } catch (Throwable ignored) {}
            topEloStands.add(as);
        }
    }

}
