package io.github.Leonardo0013YT.UltraCTW.managers;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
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
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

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
    private final Map<UUID, BukkitTask> pendingRejoins = new HashMap<>();
    private final Map<UUID, Integer> lastMatchEloDelta = new HashMap<>();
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
    private Game rankedGame;

    public RankedManager(UltraCTW plugin) {
        this.plugin = plugin;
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

    public boolean isEnabled() {
        return getConfig().getBoolean("enabled", false);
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
                    startCaptainVote();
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
        if (queue.size() < getRequiredPlayers()) {
            if (matchPlayers.isEmpty()) phase = RankedPhase.QUEUE;
            broadcastWaiting(plugin.getLang().get("ranked.notEnoughPlayers"));
            checkQueueStart();
            return;
        }
        // Select only the required players in queue order for this match
        matchPlayers.clear();
        int needed = getRequiredPlayers();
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
                if (matchPlayers.size() < getRequiredPlayers()) {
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
        if (getTeamSize() <= 1) {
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
        if (phase != RankedPhase.PLAYING) return;
        applyElo(game, winner);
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
            int deltaL = Math.max(1, (int) Math.round(baseDeltaL * getRankLossMultiplier(elo)));
            ctw.setRankedElo(Math.max(0, elo - deltaL));
            ctw.addRankedLosses(1);
            ctw.addRankedPlayed(1);
            lastMatchEloDelta.put(p.getUniqueId(), -deltaL);
            p.sendMessage(plugin.getLang().get(p, "ranked.eloLose")
                    .replace("<elo>", String.valueOf(ctw.getRankedElo()))
                    .replace("<delta>", "-" + deltaL)
                    .replace("<rank>", getRankDisplay(ctw.getRankedElo())));
        }
        saveRankedPlayers(winners, losers);
    }

    private void saveRankedPlayers(List<Player> winners, List<Player> losers) {
        for (Player p : winners) plugin.getDb().savePlayer(p.getUniqueId(), false);
        for (Player p : losers) plugin.getDb().savePlayer(p.getUniqueId(), false);
    }

    public void resetRanked() {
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
        phase = queue.isEmpty() ? RankedPhase.IDLE : RankedPhase.QUEUE;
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
            buildCage(uuid, box);
            p.teleport(box.clone().add(0, 1, 0));
            createPickHologram(uuid, box);
            p.sendMessage(plugin.getLang().get(p, "ranked.boxedWait"));
        }
    }

    private void buildCage(UUID uuid, Location center) {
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
