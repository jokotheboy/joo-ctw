package io.github.Leonardo0013YT.UltraCTW.game;

import com.connorlinfoot.titleapi.TitleAPI;
import com.nametagedit.plugin.NametagEdit;
import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.NPCType;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import io.github.Leonardo0013YT.UltraCTW.helpers.PlayerHelper;
import io.github.Leonardo0013YT.UltraCTW.interfaces.*;
import io.github.Leonardo0013YT.UltraCTW.managers.TiendaManager;
import io.github.Leonardo0013YT.UltraCTW.matchstats.MatchStat;
import io.github.Leonardo0013YT.UltraCTW.objects.Squared;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import io.github.Leonardo0013YT.UltraCTW.xseries.XSound;
import io.github.gonalez.znpcs.npc.NPC;
import io.github.gonalez.znpcs.npc.NPCAction;
import io.github.gonalez.znpcs.npc.NPCModel;
import io.github.gonalez.znpcs.utility.location.ZLocation;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.apache.commons.codec.binary.Base64;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.bukkit.util.io.BukkitObjectInputStream;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public class GameNoState implements Game {
    private final UltraCTW plugin;
    private final int id;
    private final String name, schematic;
    private final HashSet<Player> cached = new HashSet<>(), players = new HashSet<>(), spectators = new HashSet<>(), inLobby = new HashSet<>(), inGame = new HashSet<>();
    private final HashMap<ChatColor, Team> teams = new HashMap<>();
    private final HashMap<Integer, ChatColor> teamsID = new HashMap<>();
    private final HashMap<Player, GamePlayer> gamePlayer = new HashMap<>();
    private final ArrayList<Squared> protection = new ArrayList<>();
    private final ArrayList<WinEffect> winEffects = new ArrayList<>();
    private final ArrayList<WinDance> winDances = new ArrayList<>();
    private final ArrayList<KillEffect> killEffects = new ArrayList<>();
    private final HashMap<Location, ItemStack> wools = new HashMap<>();
    private final ArrayList<Location> npcShop = new ArrayList<>(), npcKits = new ArrayList<>();
    private final ArrayList<Location> placed = new ArrayList<>();
    private final Location lobby, spectator;
    private HashMap<UUID, ChatColor> playerTeam = new HashMap<>();
    private Squared lobbyProtection;
    private int teamSize, woolSize, min, starting, defKit, time = 0, max, worldTime;
    private State state;
    private boolean countdownRunning = false;
    private BukkitRunnable countdownTask; // Referencia al conteo para cancelarlo
    String worldName;
    int scrimTime = 0;
    private int seconds = 0; // 5 minutos en segundos
    // NPCS SHOP / KITS

    public static final Map<String, List<Integer>> spawnedNPCs = new HashMap<>();
    private static int nextNpcId = 500;


    public GameNoState(UltraCTW plugin, String path, int id) {
        this.name = plugin.getArenas().get(path + ".name");
        plugin.getWc().deleteWorld(name);
        this.plugin = plugin;
        this.id = id;
        plugin.getWc().createEmptyWorld(name);
        this.schematic = plugin.getArenas().get(path + ".schematic");
        this.lobby = Utils.getStringLocation(plugin.getArenas().get(path + ".lobby"));
        if (plugin.getArenas().isSet(path + ".lobbyProtection.min")) {
            this.lobbyProtection = new Squared(Utils.getStringLocation(plugin.getArenas().get(path + ".lobbyProtection.max")), Utils.getStringLocation(plugin.getArenas().get(path + ".lobbyProtection.min")), false, true);
        }
        plugin.getWc().resetMap(new Location(lobby.getWorld(), 0, 75, 0), schematic);
        this.spectator = Utils.getStringLocation(plugin.getArenas().get(path + ".spectator"));
        for (String s : plugin.getArenas().getListOrDefault(path + ".npcShop", new ArrayList<>())) {
            npcShop.add(Utils.getStringLocation(s));
        }
        for (String s : plugin.getArenas().getListOrDefault(path + ".npcKits", new ArrayList<>())) {
            npcKits.add(Utils.getStringLocation(s));
        }
        this.teamSize = plugin.getArenas().getInt(path + ".teamSize");
        this.woolSize = plugin.getArenas().getInt(path + ".woolSize");
        this.defKit = plugin.getArenas().getIntOrDefault(path + ".defKit", 0);
        this.worldTime = plugin.getArenas().getIntOrDefault(path + ".worldTime", 500);
        lobby.getWorld().setTime(worldTime);
        plugin.getKm().getDefaultKits().add(defKit);
        this.starting = plugin.getCm().getStarting();
        this.min = plugin.getArenas().getInt(path + ".min");
        for (String c : plugin.getArenas().getConfig().getConfigurationSection(path + ".teams").getKeys(false)) {
            int tid = teams.size();
            ChatColor color = ChatColor.valueOf(c);
            teams.put(color, new Team(plugin, this, path + ".teams." + c, tid));
            teamsID.put(tid, color);
        }
        this.max = teamSize * teams.size();
        setState(State.WAITING);
        lobby.getWorld().getEntities().stream().filter(e -> !e.getType().equals(EntityType.PLAYER)).filter(e -> !e.getType().equals(EntityType.ARMOR_STAND)).forEach(Entity::remove);
        if (!plugin.getArenas().isSet(path + ".squareds")) return;
        for (String c : plugin.getArenas().getConfig().getConfigurationSection(path + ".squareds").getKeys(false)) {
            String nowPath = path + ".squareds." + c;
            protection.add(new Squared(Utils.getStringLocation(plugin.getArenas().get(nowPath + ".min")), Utils.getStringLocation(plugin.getArenas().get(nowPath + ".max")), true, false));
        }
    }

    @Override
    public void addPlayer(Player p) {
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        boolean scrimEnabled = scrimConfig.getBoolean("enabled");
        cached.forEach(o -> o.hidePlayer(p));
        gamePlayer.put(p, new GamePlayer(p));
        p.teleport(lobby);

        Utils.setCleanPlayer(p);
        //AGREGUE EL INLOBBY DENTRO DEL IF
        if(plugin.getGm().getGameByPlayer(p).getState() != State.GAME){
            inLobby.add(p);
        }
        cached.add(p);
        players.add(p);
        givePlayerItems(p);
        Utils.updateSB(p);
        checkStart();
        //THISSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSSS

        //AL SER AÑADIDO A UNA PARTIDA PONER EN AVENTURA PARA PODER USAR ITEMS
        if(p.hasPermission("ctw.host") || p.isOp()){
            p.setGameMode(GameMode.ADVENTURE);
            p.setAllowFlight(true);
            p.setFlying(true);
            giveSettingsItem(p);
            giveCycleItem(p);

            p.sendMessage("ADD PLAYER");
        }
    }


    public void giveSettingsItem(Player p) {

        ItemStack item = new ItemStack(Material.DIAMOND);

        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§dMenú de Opciones");
        item.setItemMeta(meta);

        p.getInventory().setItem(0, item);
    }

    public void giveCycleItem(Player p) {

        ItemStack item = new ItemStack(Material.ENDER_PEARL);

        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§eMenú de Cycle");
        item.setItemMeta(meta);

        p.getInventory().setItem(2, item);
    }

    @Override
    public void removePlayer(Player p) {
        plugin.getNpc().removePlayer(p);
        Utils.setCleanPlayer(p);
        removePlayerAllTeam(p);
        cached.remove(p);
        players.remove(p);
        spectators.remove(p);
        inLobby.remove(p);
        inGame.remove(p);
        if (gamePlayer.containsKey(p)) {
            GamePlayer gp = gamePlayer.get(p);
            plugin.getRankedManager().saveDepartingStats(this, p, gp);
            gp.reset();
            gamePlayer.remove(p);
        }
        plugin.getTgm().removeTag(p);


        NametagEdit.getApi().setNametag(p, PlayerHelper.getRank(p), "");
            checkCancel();
        checkWin();
        p.removeMetadata("ultractw_team", plugin);
        Bukkit.getConsoleSender().sendMessage(p.getName()+" Eliminado metadata");
    }


    @Override
    public void checkStart() {
        if (isState(State.WAITING)) {
            if (plugin.getRankedManager() != null && plugin.getRankedManager().isEnabled()) {
                return;
            }
            if (cached.size() >= min) {
                setState(State.STARTING);
            }
        }
    }
/*
    @Override
    public void reset() {
        plugin.getWc().deleteWorld(name);
        winDances.forEach(WinDance::stop);
        winEffects.forEach(WinEffect::stop);
        killEffects.forEach(KillEffect::stop);
        wools.clear();
        placed.clear();
        inGame.clear();
        inLobby.clear();
        gamePlayer.clear();
        spectators.clear();
        cached.clear();
        players.clear();
        World w = plugin.getWc().createEmptyWorld(name);
        updateWorld(w);
        teams.values().forEach(Team::reset);
        plugin.getWc().resetMap(new Location(lobby.getWorld(), 0, 75, 0), schematic);
        lobby.getWorld().setTime(worldTime);
        lobby.getWorld().getEntities().stream().filter(e -> !e.getType().equals(EntityType.PLAYER)).forEach(Entity::remove);
        starting = plugin.getCm().getStarting();
        time = 0;
        setState(State.WAITING);
    }

    public void updateWorld(World w) {
        lobbyProtection.getMax().setWorld(w);
        lobbyProtection.getMin().setWorld(w);
        teams.values().forEach(t -> t.updateWorld(w));
        lobby.setWorld(w);
        spectator.setWorld(w);
        for (Location l : npcShop) {
            l.setWorld(w);
        }
        for (Location l : npcKits) {
            l.setWorld(w);
        }
        wools.keySet().forEach(l -> l.setWorld(w));
        for (Squared s : protection) {
            s.getMin().setWorld(w);
            s.getMax().setWorld(w);
        }
    }
*/
@Override
public void reset() {
    //---------------------SHOPKEEPER BY JOKO-------------------
    removeShopkeepers(worldName);
    plugin.getWc().deleteWorld(name);
    winDances.forEach(WinDance::stop);
    winEffects.forEach(WinEffect::stop);
    killEffects.forEach(KillEffect::stop);
    wools.clear();
    placed.clear();
    inGame.clear();
    inLobby.clear();
    gamePlayer.clear();
    spectators.clear();
    cached.clear();
    players.clear();

    World w = plugin.getWc().createEmptyWorld(name);
    if (w == null) {
        plugin.getLogger().severe("Error: No se pudo crear el mundo " + name);
        return;
    }
    updateWorld(w);
    stopCountdown();
    teams.values().forEach(Team::reset);
    plugin.getWc().resetMap(new Location(lobby.getWorld(), 0, 75, 0), schematic);

    if (lobby != null && lobby.getWorld() != null) {
        lobby.getWorld().setTime(worldTime);
        lobby.getWorld().getEntities().stream()
                .filter(e -> !e.getType().equals(EntityType.PLAYER))
                .forEach(Entity::remove);
    } else {
        plugin.getLogger().severe("Error: lobby o su mundo es null en reset()");
    }

    starting = plugin.getCm().getStarting();
    time = 0;
    setState(State.WAITING);
    if (plugin.getRankedManager() != null && plugin.getRankedManager().isEnabled()) {
        plugin.getRankedManager().checkQueueStartPublic();
    }
}

    public void updateWorld(World w) {
        if (lobbyProtection == null || lobbyProtection.getMax() == null || lobbyProtection.getMin() == null) {
            plugin.getLogger().severe("Error: lobbyProtection es null en updateWorld");
        } else {
            lobbyProtection.getMax().setWorld(w);
            lobbyProtection.getMin().setWorld(w);
        }

        teams.values().forEach(t -> t.updateWorld(w));

        if (lobby == null) {
            plugin.getLogger().severe("Error: lobby es null en updateWorld");
        } else {
            lobby.setWorld(w);
        }

        if (spectator == null) {
            plugin.getLogger().severe("Error: spectator es null en updateWorld");
        } else {
            spectator.setWorld(w);
        }

        for (Location l : npcShop) {
            if (l != null) {
                l.setWorld(w);
            } else {
                plugin.getLogger().severe("Error: Una ubicación en npcShop es null en updateWorld");
            }
        }

        for (Location l : npcKits) {
            if (l != null) {
                l.setWorld(w);
            } else {
                plugin.getLogger().severe("Error: Una ubicación en npcKits es null en updateWorld");
            }
        }

        wools.keySet().forEach(l -> {
            if (l != null) {
                l.setWorld(w);
            } else {
                plugin.getLogger().severe("Error: Una ubicación en wools es null en updateWorld");
            }
        });

        for (Squared s : protection) {
            if (s != null && s.getMin() != null && s.getMax() != null) {
                s.getMin().setWorld(w);
                s.getMax().setWorld(w);
            } else {
                plugin.getLogger().severe("Error: Un Squared en protection es null en updateWorld");
            }
        }
    }

    @Override
    public void setSpect(Player p) {
        //p.setGameMode(GameMode.SPECTATOR);
        p.getInventory().setArmorContents(null);
        p.getInventory().clear();
        p.setAllowFlight(true);
        p.setFlying(true);
        p.setHealth(p.getMaxHealth());
        p.setNoDamageTicks(Integer.MAX_VALUE);
        players.remove(p);
        spectators.add(p);
    }

    @Override
    public void update() {
        Utils.updateSB(this);
        if (isState(State.STARTING)) {
            if (starting == 30 || starting == 15 || starting == 10 || starting == 5 || starting == 4 || starting == 3 || starting == 2 || starting == 1) {
                sendGameTitle(plugin.getLang().get(null, "titles.starting.title").replaceAll("<time>", String.valueOf(starting)), plugin.getLang().get(null, "titles.starting.subtitle").replaceAll("<time>", String.valueOf(starting)), 0, 40, 0);
                sendGameMessage(plugin.getLang().get(null, "messages.starting").replaceAll("<starting>", String.valueOf(starting)).replaceAll("<s>", (starting > 1) ? "s" : ""));
                sendGameSound(XSound.BLOCK_NOTE_BLOCK_PLING.parseSound());
            }
            if (starting == 29 || starting == 14 || starting == 9 || starting == 0) {
                sendGameTitle("", "", 0, 1, 0);
            }
            if (starting == 0) {
                setState(State.GAME);
                plugin.getRankedManager().onGameStarted(this);
                File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
                FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
                boolean scrimEnabled = scrimConfig.getBoolean("enabled");
                int scrimTimeP = scrimConfig.getInt("scrimTime");
                //AGREGUE COUNTDOWN SOLAMENTE SI EL MODO SCRIM ESTA HABILITADO
                if(scrimEnabled && scrimTimeP!=0){
                    startCountdown();
                }

                for (String s : plugin.getLang().getList("messages.start")) {
                    sendGameMessage(s);
                }

                worldName = this.getName(); // o como tengas el mundo de la partida



                /* EVITAR SPAWN DE SHOPKEEPERS */
                spawnShopkeepersForWorld(worldName, this);


                for (Player on : cached) {

                    // on.sendMessage(this.getName());
                    on.setFlying(false);
                    on.setAllowFlight(false);
                    CTWPlayer ctw = plugin.getDb().getCTWPlayer(on);
                    //ctw.setPlayed(ctw.getPlayed() + 1);
                    Team t = getTeamPlayer(on);
                    if (t == null) {
                        Utils.updateSB(this);
                        //EVITAR AUTOJOIN
                        //addPlayerRandomTeam(on);
                        //on.teleport(getTeamPlayer(on).getSpawn());
                        inGame.add(on);
                        inLobby.remove(on);
                        on.setGameMode(GameMode.SPECTATOR);
                        on.setAllowFlight(true);
                        /*
                        on.setFlying(true);
                        on.setAllowFlight(true);

                         */
                    } else {
                        on.teleport(t.getSpawn());
                        plugin.getKm().giveDefaultKit(on, this, t);
                        Utils.updateSB(on);
                        inGame.add(on);
                        if(Utils.isScrimEnabled() && Utils.isSaveStats()){
                                ctw.setPlayed(ctw.getPlayed() + 1);
                            }
                        inLobby.remove(on);
                        on.setGameMode(GameMode.SURVIVAL);

                        //DAR INV SI TIENE
                        plugin.getLayoutManager().giveSavedKit(on);
                        //DAR INV SI TIENE

                        if(on.hasPermission("ctw.vip")){
                            changeArmorColor(on, plugin.getGm().getGameByPlayer(on).getTeamPlayer(on).getColor());
                        }
                        Game g = plugin.getGm().getGameByPlayer(on);
                        //DAR EFECTO HASTE AL INICIAR
                        if(scrimTimeP != 0){
                            if(g.getTime() <= scrimTimeP){
                                int duration = scrimTimeP * 20; // tiempo minutos en ticks (1 segundo = 20 ticks)
                                int durationInSecs = duration / 20;
                                int time = g.getTime();
                                int lastDuration = (durationInSecs - time)*20;
                                int level = 1; // Nivel I (para nivel II usa 1, para III usa 2, etc.)
                                on.addPotionEffect(new PotionEffect(PotionEffectType.FAST_DIGGING, lastDuration, level, true));
                                on.sendMessage(ChatColor.GREEN + "You got haste for the preparation period!");
                            }
                        }

                        //DAR EFECTO HASTE AL INICIAR
                        for (Location k : npcKits) {
                            plugin.getSkm().spawnShopKeeper(on, k, ctw.getShopKeeper(), NPCType.KITS);
                        }
                        for (Location s : npcShop) {
                            plugin.getSkm().spawnShopKeeper(on, s, ctw.getShopKeeper(), NPCType.SHOP);
                        }
                        NametagEdit.getApi().setNametag(on, t.getColor() + "", "");
                        for (Player c : cached) {
                            c.showPlayer(on);
                            on.showPlayer(c);
                        }

                    }
                }
            }
            starting--;
        }
        if (isState(State.GAME)) {
            time++;
            teams.values().forEach(Team::updateSpawner);
            //checkTeamBalance();
        }
    }

    @Override
    public void checkWin() {
        if (isState(State.GAME)) {
            File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
            FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
            int al = getTeamAlive();
            if (al == 1) {
                boolean scrimEnabled = scrimConfig.getBoolean("enabled");
                if(scrimEnabled){
                    Team t = getLastTeam();
                    win(t);
                }
            } else if (al == 0) {
                reset();
                clearVoters();
                clearVotes();
              /*  File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
                FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
                boolean scrimEnabled = scrimConfig.getBoolean("enabled");
                Team t = getTeamByColor(ChatColor.BLUE);
                if(scrimEnabled){
                    reset();
                }else{
                    win(t);
                    reset();
                    Game selectedGame = new ArrayList<>(plugin.getGm().getGames().values()).get(ThreadLocalRandom.current().nextInt(0, plugin.getGm().getGames().values().size()));
                    plugin.getGm().setSelectedGame(selectedGame);
                }*/

                //AGREGUE ESTO DE ABAJO ADENTRO DE LA ÚLTIMA LLAVE
                scrimConfig.set("scrimTime", Utils.getScrimTime()); // Se guarda como int
                saveFile(scrimConfig, scrimFile, "§aSe reinicio la cuenta");
            }
        }
    }

    @Override
    public void checkCancel() {

        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        boolean scrimEnabled = scrimConfig.getBoolean("enabled");

        if (isState(State.STARTING)) {
            /*if(scrimEnabled){
                if (min > players.size()) {
                    cancel();
                }
            }
            */
            if(!scrimEnabled){
                if (players.isEmpty()) {
                    cancel();
                }
            }

        }
    }

    @Override
    public void cancel() {
        this.starting = plugin.getCm().getStarting();
        setState(State.WAITING);
        sendGameMessage(plugin.getLang().get(null, "messages.cancelStart"));
        sendGameTitle(plugin.getLang().get(null, "titles.cancel.title"), plugin.getLang().get(null, "titles.cancel.subtitle"), 0, 40, 0);
        sendGameSound(plugin.getCm().getCancelStartSound());
    }



    @Override
    public void win(Team team) {
        File playersFile = new File(plugin.getDataFolder(), "players.yml");
        FileConfiguration playersConfig = YamlConfiguration.loadConfiguration(playersFile);

        if (plugin.isStop()) return;
        plugin.getGm().reset(this);
        plugin.getGm().setSelectedGame(null);
        setState(State.FINISH);
        plugin.getRankedManager().onRankedMatchEnd(this, team);
        GameWin gw = new GameWin(this);
        gw.setTeamWin(team);
        List<String> top = gw.getTop();
        String[] s1 = top.get(0).split(":");
        String[] s2 = top.get(1).split(":");
        String[] s3 = top.get(2).split(":");

        List<String> topdef = gw.getTopDef();
        String[] d1 = topdef.get(0).split(":");
        String[] d2 = topdef.get(1).split(":");
        String[] d3 = topdef.get(2).split(":");


        List<Team> teamsList = new ArrayList<>(this.getTeams().values());

        if (teamsList.size() < 2) return; // seguridad

        Team team1 = teamsList.get(0);
        Team team2 = teamsList.get(1);

        String season = (plugin.getRankedManager() != null) ? plugin.getRankedManager().getSeason() : "S1";
        boolean rankedMatch = plugin.getRankedManager() != null && plugin.getRankedManager().isRankedGame(this);
        Integer teamSize = rankedMatch ? plugin.getRankedManager().getRankedTeamSize() : null;
        int matchId = plugin.getDb().createMatch(
                this.getName(),
                ChatColor.stripColor(team1.getName()),
                ChatColor.stripColor(team2.getName()),
                ChatColor.stripColor(team.getName()),
                this.getTime(),
                Utils.getMode(),
                season,
                teamSize
        );
        List<MatchStat> stats = new ArrayList<>();

        for (Player p : cached) {

            GamePlayer ctw = gamePlayer.get(p);
            if (ctw == null) continue;
            String uuid = p.getUniqueId().toString();
            String player = p.getName();

            String teamname = "Spec";
            int kills = 0;
            int deaths = 0;
            int captured = 0;
            int defenses = 0;
            boolean isWinner = false;

            if(this.getTeamPlayer(p) != null){
                Team playerTeam = this.getTeamPlayer(p);
                teamname = ChatColor.stripColor(playerTeam.getName());// tu metodo

                kills = ctw.getKills();
                deaths = ctw.getDeaths();
                captured = ctw.getCaptured();
                defenses = ctw.getDefenses();
                isWinner = team.getMembers().contains(p);
            }




            Integer eloDelta = null;
            if (plugin.getRankedManager() != null && plugin.getRankedManager().isRankedGame(this)) {
                eloDelta = plugin.getRankedManager().getLastMatchEloDelta(p.getUniqueId());
            }
            Double dmg = ctw != null ? ctw.getDamageDealt() : null;
            Integer arrows = ctw != null ? ctw.getArrowShots() : null;
            stats.add(new MatchStat(
                    matchId,
                    uuid,
                    player,
                    teamname,
                    kills,
                    deaths,
                    captured,
                    defenses,
                    dmg,
                    arrows,
                    eloDelta,
                    isWinner
            ));
        }

        for (Player on : cached) {
            setSpect(on);

            // TOP KILLS
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                for (String s : plugin.getLang().getList("messages.win")) {
                    on.sendMessage(s.replaceAll("&", "§")
                            .replaceAll("<winner>", gw.getWinner())
                            .replaceAll("<number1>", s1[1])
                            .replaceAll("<top1>", s1[0])
                            .replaceAll("<color1>", "" + ChatColor.valueOf(s1[2]))
                            .replaceAll("<number2>", s2[1])
                            .replaceAll("<top2>", s2[0])
                            .replaceAll("<color2>", "" + ChatColor.valueOf(s2[2]))
                            .replaceAll("<number3>", s3[1])
                            .replaceAll("<top3>", s3[0])
                            .replaceAll("<color3>", "" + ChatColor.valueOf(s3[2])));
                }
            }, 20L); // 1 segundo

            // TOP DEFENSES
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                for (String d : plugin.getLang().getList("messages.defenses")) {
                    on.sendMessage(d.replaceAll("&", "§")
                            .replaceAll("<winner>", gw.getWinner())
                            .replaceAll("<number1>", d1[1])
                            .replaceAll("<top1>", d1[0])
                            .replaceAll("<color1>", "" + ChatColor.valueOf(d1[2]))
                            .replaceAll("<number2>", d2[1])
                            .replaceAll("<top2>", d2[0])
                            .replaceAll("<color2>", "" + ChatColor.valueOf(d2[2]))
                            .replaceAll("<number3>", d3[1])
                            .replaceAll("<top3>", d3[0])
                            .replaceAll("<color3>", "" + ChatColor.valueOf(d3[2])));
                }
            }, 60L); // 3 segundos

            // LINK DE LA MATCH
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                TextComponent msg = new TextComponent("§a§l[CLICK ACA] §7Para ver STATS");
                msg.setClickEvent(new ClickEvent(
                        ClickEvent.Action.OPEN_URL,
                        "https://misbo.online/index.php?page=match&id=" + matchId
                ));
                on.sendMessage("§e§l§m--------------------------");
                on.spigot().sendMessage(msg);
                on.sendMessage("§e§l§m--------------------------");
            }, 100L); // 5 segundos
        }

        plugin.getVc().getReflection().sendTitle(
                plugin.getLang().get("titles.lose.title"),
                plugin.getLang().get("titles.lose.subtitle"),
                0, 40, 0,
                cached.stream().filter(on -> !team.getMembers().contains(on)).collect(Collectors.toList())
        );

        for (Player w : team.getMembers()) {
            CTWPlayer ctw = plugin.getDb().getCTWPlayer(w);
            if (ctw == null) continue;

            if (plugin.getCm().isWCMDEnabled()) {
                plugin.getCm().getWinCommands().forEach(c ->
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replaceAll("<player>", w.getName()))
                );
            }


            String wcoins = String.valueOf(plugin.getCm().getGCoinsWins());
            ctw.setXp(ctw.getXp() + plugin.getCm().getXpWin());
            if(Utils.isScrimEnabled() && Utils.isSaveStats()){
                ctw.addCoins(plugin.getCm().getGCoinsWins());
                w.sendMessage(ChatColor.translateAlternateColorCodes('&', "&a&lWIN! &8+&6"+wcoins+" gold "));
                ctw.setWins(ctw.getWins() + 1);
            }


            plugin.getLvl().checkUpgrade(w);

            //Fireworks Off
            //plugin.getWem().execute(this, w, ctw.getWinEffect());
            //plugin.getWdm().execute(this, w, ctw.getWinDance());
        }

        plugin.getVc().getReflection().sendTitle(
                plugin.getLang().get("titles.win.title").replaceAll("<color>", team.getColor() + ""),
                plugin.getLang().get("titles.win.subtitle"),
                0, 40, 0,
                team.getMembers()
        );

        ArrayList<Player> back = new ArrayList<>(cached);

        new BukkitRunnable() {
            @Override
            public void run() {
                if (plugin.getCm().isBungeeModeEnabled() && plugin.getCm().isBungeeModeKickOnFinish()) {
                    for (Player on : new ArrayList<>(back)) {
                        if (on == null || !on.isOnline() || !plugin.getGm().isPlayerInGame(on)) continue;
                        if (on == null || !on.isOnline()) continue;
                        plugin.sendToServer(on, plugin.getCm().getBungeeModeLobbyServer());
                    }
                } else {
                    for (Player on : new ArrayList<>(back)) {
                        if (on == null || !on.isOnline() || !plugin.getGm().isPlayerInGame(on)) continue;
                        if (on == null || !on.isOnline()) continue;
                        plugin.getGm().removePlayerGame(on, false);
                        on.setGameMode(GameMode.SPECTATOR);
                        on.setAllowFlight(true);
                        on.setFlying(true);
                        NametagEdit.getApi().setNametag(on, PlayerHelper.getRank(on), "");
                    }
                }
            }
        }.runTaskLater(plugin, 20 * 30); // después de 30 segundos

        Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, this::reset, 20 * 30); // reset después de 11 segundos

        if (!rankedMatch) {
            ItemStack pick = createMapVote();
            for (Player on : back) {
                on.setGameMode(GameMode.ADVENTURE);
                on.setAllowFlight(true);
                on.setFlying(true);
                on.getInventory().clear();
                on.getInventory().setItem(4, pick);  // El slot 5 es el índice 4 (0 basado)
            }

            // ⏳ Votación de mapas (30 segundos)
            new BukkitRunnable() {
                int seconds = 30;

                @Override
                public void run() {

                    if (seconds == 30 || seconds == 15 || seconds <= 5) {
                        for (Player on : new ArrayList<>(back)) {
                            if (on == null || !on.isOnline() || !plugin.getGm().isPlayerInGame(on)) continue;
                            on.sendMessage("§eYou have §a" + seconds + "s §eto vote the next map.");
                            TitleAPI.sendTitle(on,10,40,10,"§a"+seconds,"§eMap Vote Time");
                            on.playSound(on.getLocation(), Sound.NOTE_PLING, 1.0f, 1.5f);
                        }
                    }

                    if (seconds <= 0) {
                        this.cancel();

    // Mostrar top 3 de mapas votados
                        LinkedHashMap<String, Integer> topVoted = getTopVotedMaps(3);
                        if (!topVoted.isEmpty()) {
                            for (Player on : new ArrayList<>(back)) {
                                if (on == null || !on.isOnline() || !plugin.getGm().isPlayerInGame(on)) continue;
                                on.sendMessage("§6§lTop 3 voted maps:");
                                int position = 1;
                                for (Map.Entry<String, Integer> entry : topVoted.entrySet()) {
                                    on.sendMessage(" §e" + position + ". §a" + entry.getKey() + " §7- §b" + entry.getValue() + " votes");
                                    position++;
                                }
                            }
                        }

    // Seleccionar el mapa más votado
                        String mostVoted = topVoted.entrySet().stream().findFirst().map(Map.Entry::getKey).orElse(null);

                        if (mostVoted != null) {
                            for (Player on : new ArrayList<>(back)) {
                            if (on == null || !on.isOnline() || !plugin.getGm().isPlayerInGame(on)) continue;
                                on.sendMessage("§a¡Next map: §e" + mostVoted + "§a!");
                            }
                            plugin.getGm().setSelectedGame(plugin.getGm().getGameByName(mostVoted));
                        } else {
                            Game selectedGame = new ArrayList<>(plugin.getGm().getGames().values()).get(ThreadLocalRandom.current().nextInt(0, plugin.getGm().getGames().values().size()));
                            plugin.getGm().setSelectedGame(selectedGame);
                            for (Player on : new ArrayList<>(back)) {
                            if (on == null || !on.isOnline() || !plugin.getGm().isPlayerInGame(on)) continue;
                                on.sendMessage("§cThere are no votes, next map will be random.");
                                on.sendMessage("§a¡Next map: §e" + selectedGame.getName()+ "§a!");
                            }
                        }
                        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
                        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
                        scrimConfig.set("scrimTime", Utils.getScrimTime()); // Se guarda como int
                        saveFile(scrimConfig, scrimFile, "§aSe reinicio la cuenta");
                        clearVotes();
                        clearVoters();
                        // 🕒 Esperar 5 segundos antes de mover a los jugadores
                        Bukkit.getScheduler().runTaskLater(plugin, () -> {
                            if (plugin.getCm().isAutoJoinFinish() && !(plugin.getRankedManager() != null && plugin.getRankedManager().isEnabled())) {
                                for (Player on : new ArrayList<>(back)) {
                                    if (on == null || !on.isOnline() || !plugin.getGm().isPlayerInGame(on)) continue;
                                    Game g = plugin.getGm().getSelectedGame();
                                    plugin.getGm().addPlayerGame(on, g.getId());
                                    on.setGameMode(GameMode.SPECTATOR);
                                    //DAR ADVENTURE
                                    if(on.hasPermission("ctw.host") || on.isOp()){
                                        on.setGameMode(GameMode.ADVENTURE);
                                        on.sendMessage("MOVE WIN");
                                    }
                                    //DAR ADVENTURE
                                    on.setAllowFlight(true);
                                    on.setFlying(true);
                                }
                            }
                        }, 20L * 5); // 5 segundos de espera
                    }

                    seconds--;
                }
            }.runTaskTimer(plugin, 0L, 20L); // cada segundo

        }

        stopCountdown();
        plugin.getDb().insertMatchStatsBatch(stats);
        for (Player p : cached) {
            if (p != null) {
                plugin.getDb().savePlayer(p.getUniqueId(), false);
            }
        }
        playersConfig.set("jugadores", null);
        saveFile(playersConfig, playersFile, "§aTodos los jugadores han sido eliminados de players.yml.");
    }


    public ItemStack createMapVote() {
        ItemStack item = new ItemStack(Material.PAPER); // Papel
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(ChatColor.GREEN + "§lVote Map");

            // Agregar lore personalizado
            List<String> lore = new ArrayList<>();
            lore.add("§eClick to vote the next Map!");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }
    public void clearVoters(){
        // Limpiar el archivo de los jugadores que votaron
        File file = new File(plugin.getDataFolder(), "voters.yml");
        if (file.exists()) {
            FileConfiguration config = YamlConfiguration.loadConfiguration(file);

            // Limpiar todas las entradas de jugadores que ya han votado
            config.set("voters", null);

            try {
                config.save(file);
                Bukkit.getConsoleSender().sendMessage("§aSe han limpiado los registros de jugadores que votaron.");
            } catch (IOException e) {
                e.printStackTrace();
                Bukkit.getConsoleSender().sendMessage("§cError al limpiar los registros.");
            }
        } else {
            Bukkit.getConsoleSender().sendMessage("§cNo hay registros de votos que limpiar.");
        }
    }

    public LinkedHashMap<String, Integer> getTopVotedMaps(int limit) {
        File file = new File(plugin.getDataFolder(), "votes.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        if (!config.contains("votos")) return new LinkedHashMap<>();

        Map<String, Integer> voteMap = new HashMap<>();
        for (String map : config.getConfigurationSection("votos").getKeys(false)) {
            int votes = config.getInt("votos." + map);
            voteMap.put(map, votes);
        }

        return voteMap.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue(), e1.getValue()))
                .limit(limit)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new
                ));
    }

    public void openMapListInventory(Player player) {
        HashMap<String, Integer> gameNames = plugin.getGm().getGameNames();
        String gName;
        gName = plugin.getGm().getGameByPlayer(player).getName();
        int size = ((gameNames.size() / 9) + 1) * 9; // Redondea al múltiplo de 9 necesario
        Inventory inv = Bukkit.createInventory(null, size, "Votar Mapa");

        for (String mapName : gameNames.keySet()) {
            if(!gName.equals(mapName)){
                ItemStack item = new ItemStack(Material.WOOL); // O BOOK, o cualquier ítem
                ItemMeta meta = item.getItemMeta();
                meta.setDisplayName(ChatColor.GREEN + mapName); // Nombre del mapa en dorado
                item.setItemMeta(meta);
                inv.addItem(item);
            }
        }

        player.openInventory(inv);
        player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName+"&a Inventario para cyclear mapas abierto"));
    }

    public String getMostVotedMap() {
        File file = new File(plugin.getDataFolder(), "votes.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        if (!config.contains("votos")) return null;

        String topMap = null;
        int maxVotes = -1;

        for (String map : config.getConfigurationSection("votos").getKeys(false)) {
            int votes = config.getInt("votos." + map);
            if (votes > maxVotes) {
                maxVotes = votes;
                topMap = map;
            }
        }

        return topMap;
    }

    public void clearVotes() {
        File file = new File(plugin.getDataFolder(), "votes.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        config.set("votos", null);

        try {
            config.save(file);
            Bukkit.getConsoleSender().sendMessage(ChatColor.GREEN + "VOTO DE MAPAS LIMPIADOS");
        } catch (IOException e) {
            e.printStackTrace();
            Bukkit.getConsoleSender().sendMessage(ChatColor.RED + "ERROR AL LIMPIAR VOTOS");
        }
    }

    //WIN CYCLE AGREGADO POR MI
    @Override
    public void winCycle(Team team, int game) {
        File playersFile = new File(plugin.getDataFolder(), "players.yml");
        FileConfiguration playersConfig = YamlConfiguration.loadConfiguration(playersFile);

        if (plugin.isStop()) return;
        plugin.getGm().reset(this);
        setState(State.FINISH);
        plugin.getRankedManager().onRankedMatchEnd(this, team);
        GameWin gw = new GameWin(this);
        gw.setTeamWin(team);
        /*
        List<String> top = gw.getTop();
        String[] s1 = top.get(0).split(":");
        String[] s2 = top.get(1).split(":");
        String[] s3 = top.get(2).split(":");

        List<String> topdef = gw.getTopDef();
        String[] d1 = topdef.get(0).split(":");
        String[] d2 = topdef.get(1).split(":");
        String[] d3 = topdef.get(2).split(":");

        for (Player on : cached) {
            setSpect(on);
            for (String s : plugin.getLang().getList("messages.win")) {
                on.sendMessage(s.replaceAll("&", "§").replaceAll("<winner>", gw.getWinner()).replaceAll("<number1>", s1[1]).replaceAll("<top1>", s1[0]).replaceAll("<color1>", "" + ChatColor.valueOf(s1[2])).replaceAll("<number2>", s2[1]).replaceAll("<top2>", s2[0]).replaceAll("<color2>", "" + ChatColor.valueOf(s2[2])).replaceAll("<number3>", s3[1]).replaceAll("<top3>", s3[0]).replaceAll("<color3>", "" + ChatColor.valueOf(s3[2])));
            }
            for (String d: plugin.getLang().getList("messages.defenses")) {
                on.sendMessage(d.replaceAll("&", "§").replaceAll("<winner>", gw.getWinner()).replaceAll("<number1>", d1[1]).replaceAll("<top1>", d1[0]).replaceAll("<color1>", "" + ChatColor.valueOf(d1[2])).replaceAll("<number2>", d2[1]).replaceAll("<top2>", d2[0]).replaceAll("<color2>", "" + ChatColor.valueOf(d2[2])).replaceAll("<number3>", d3[1]).replaceAll("<top3>", d3[0]).replaceAll("<color3>", "" + ChatColor.valueOf(d3[2])));
            }
        }

         */
        plugin.getVc().getReflection().sendTitle(plugin.getLang().get("titles.lose.title"), plugin.getLang().get("titles.lose.subtitle"), 0, 40, 0, cached.stream().filter(on -> !team.getMembers().contains(on)).collect(Collectors.toList()));
        for (Player w : team.getMembers()) {
            CTWPlayer ctw = plugin.getDb().getCTWPlayer(w);
            if (ctw == null) continue;
            if (plugin.getCm().isWCMDEnabled()) {
                plugin.getCm().getWinCommands().forEach(c -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replaceAll("<player>", w.getName())));
            }
            plugin.getLvl().checkUpgrade(w);
            plugin.getWem().execute(this, w, ctw.getWinEffect());
            plugin.getWdm().execute(this, w, ctw.getWinDance());
        }
        plugin.getVc().getReflection().sendTitle(plugin.getLang().get("titles.win.title").replaceAll("<color>", team.getColor() + ""), plugin.getLang().get("titles.win.subtitle"), 0, 40, 0, team.getMembers());
        ArrayList<Player> back = new ArrayList<>(cached);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (plugin.getCm().isBungeeModeEnabled() && plugin.getCm().isBungeeModeKickOnFinish()) {
                    for (Player on : new ArrayList<>(back)) {
                        if (on == null || !on.isOnline() || !plugin.getGm().isPlayerInGame(on)) continue;
                        if (on == null || !on.isOnline()) continue;
                        plugin.sendToServer(on, plugin.getCm().getBungeeModeLobbyServer());
                    }
                } else {
                    for (Player on : new ArrayList<>(back)) {
                        if (on == null || !on.isOnline() || !plugin.getGm().isPlayerInGame(on)) continue;
                        if (on == null || !on.isOnline()) continue;
                        //XDXDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD NO MANDAR A LOBBY
                        plugin.getGm().removePlayerGame(on, false);
                        on.setGameMode(GameMode.SPECTATOR);
                        on.setAllowFlight(true);
                        on.setFlying(true);
                        //AÑADIDO DE RANGOS
                        NametagEdit.getApi().setNametag(on, PlayerHelper.getRank(on), "");
                    }
                }
            }
        }.runTaskLater(plugin, 20 * 8);
        Bukkit.getScheduler().scheduleSyncDelayedTask(plugin, this::reset, 20 * 11);
        if (plugin.getCm().isAutoJoinFinish() && !(plugin.getRankedManager() != null && plugin.getRankedManager().isEnabled())) {
            new BukkitRunnable() {
                @Override
                public void run() {
                    for (Player on : new ArrayList<>(back)) {
                        if (on == null || !on.isOnline() || !plugin.getGm().isPlayerInGame(on)) continue;
                        if (on == null || !on.isOnline()) continue;
                        Game g = plugin.getGm().getSelectedGame();
                        plugin.getGm().addPlayerGame(on, game);
                        on.setGameMode(GameMode.SPECTATOR);
                        //DAR ADVENTURE
                        if(on.hasPermission("ctw.host") || on.isOp()){
                            on.setGameMode(GameMode.ADVENTURE);
                            on.sendMessage("MOVE WIN CYCLE");
                        }
                        //DAR ADVENTURE
                        on.setAllowFlight(true);
                        on.setFlying(true);
                    }
                }
            }.runTaskLater(plugin, 20 * 15);
        }

        stopCountdown();
        playersConfig.set("jugadores", null); // Elimina todos los jugadores
        saveFile(playersConfig, playersFile, "§aTodos los jugadores han sido eliminados de players.yml.");
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);

        scrimConfig.set("scrimTime", Utils.getScrimTime()); // Se guarda como int
        saveFile(scrimConfig, scrimFile, "§aSe reinicio la cuenta");
    }

//HASTA ACA ES WIN CYCLE AGREGADO POR MI
    @Override
    public void addKill(Player p, boolean bowKill) {
        if (gamePlayer.containsKey(p)) {
            GamePlayer gp = gamePlayer.get(p);
            gp.setKills(gp.getKills() + 1);
            plugin.getRankedManager().rewardAction(this, p,
                    io.github.Leonardo0013YT.UltraCTW.managers.RankedProgress.Action.KILL);
            gp.addCoins(plugin.getCm().getCoinsKill());
            CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
            ctw.setXp(ctw.getXp() + plugin.getCm().getXpKill());
            if(Utils.isScrimEnabled() && Utils.isSaveStats()){
            ctw.addCoins(plugin.getCm().getGCoinsKills());
            //ADDED

                if (bowKill) {
                    ctw.setBowKills(ctw.getBowKills() + 1);
                } else {
                    ctw.setKills(ctw.getKills() + 1);
                }
            }

            plugin.getLvl().checkUpgrade(p);
            }
    }

    @Override
    public void addDeath(Player p) {
        if (gamePlayer.containsKey(p)) {
            GamePlayer gp = gamePlayer.get(p);
            gp.setDeaths(gp.getDeaths() + 1);
            if(Utils.isScrimEnabled() && Utils.isSaveStats()){
                CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
                ctw.setDeaths(ctw.getDeaths() + 1);
            }

            }
    }

    @Override
    public void addDefense(Player p) {
        if (gamePlayer.containsKey(p)) {
            GamePlayer gp = gamePlayer.get(p);
            gp.setDefenses(gp.getDefenses() + 1);
            plugin.getRankedManager().rewardAction(this, p,
                    io.github.Leonardo0013YT.UltraCTW.managers.RankedProgress.Action.DEFENSE);
            if(Utils.isScrimEnabled() && Utils.isSaveStats()){
            CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
            ctw.setDefenses(ctw.getDefenses() + 1);
            }
        }
    }

    @Override
    public void addCaptured(Player p) {
        if (gamePlayer.containsKey(p)) {
            GamePlayer gp = gamePlayer.get(p);
            gp.setCaptured(gp.getCaptured() + 1);
            /*if(Utils.isScrimEnabled()){
                CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
                ctw.setWoolCaptured(ctw.getDefenses() + 1);
            } Lo hago aparte*/
        }
    }

    @Override
    public void sendGameMessage(String msg) {
        for (Player p : cached) {
            p.sendMessage(msg);
        }
    }

    @Override
    public void sendGameTitle(String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        plugin.getVc().getReflection().sendTitle(title, subtitle, fadeIn, stay, fadeOut, cached);
    }

    @Override
    public void sendGameSound(Sound sound) {
        for (Player p : cached) {
            p.playSound(p.getLocation(), sound, 1.0f, 1.0f);
        }
    }

    @Override
    public int getTime() {
        return time;
    }

    @Override
    public boolean isState(State state) {
        return this.state.equals(state);
    }

    @Override
    public boolean isNearby(Location loc) {
        for (Team team : teams.values()) {
            if (team.isNearby(loc)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void addPlayerRandomTeam(Player p) {
        Team t = Utils.getMinorPlayersTeam(this);
        addPlayerTeam(p, t);
        p.sendMessage(plugin.getLang().get("messages.randomTeam").replaceAll("<team>", t.getName()));
    }

    @Override
    public void addPlayerTeam(Player p, Team team) {
        removePlayerAllTeam(p);
        p.getInventory().clear();
        team.addMember(p);
        p.setMetadata("ultractw_team", new FixedMetadataValue(plugin, team.getColor().toString()));
        Bukkit.getConsoleSender().sendMessage(p.getName()+" Agregado metadata "+team.getColor().toString());
        if (isState(State.GAME)) {
            File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
            FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
            int scrimTimeP = scrimConfig.getInt("scrimTime");
            CTWPlayer ctw = plugin.getDb().getCTWPlayer(p);
            if(Utils.isScrimEnabled() && Utils.isSaveStats()){
                ctw.setPlayed(ctw.getPlayed() + 1);
            }
            p.teleport(team.getSpawn());
            plugin.getKm().giveDefaultKit(p, this, team);

            //DAR INV SI TIENE
            plugin.getLayoutManager().giveSavedKit(p);
            //DAR INV SI TIENE

            if(p.hasPermission("ctw.vip")){
                changeArmorColor(p, plugin.getGm().getGameByPlayer(p).getTeamPlayer(p).getColor());
            }

            Utils.updateSB(p);
            inGame.add(p);
            inLobby.remove(p);
            for (Location k : npcKits) {
                plugin.getSkm().spawnShopKeeper(p, k, ctw.getShopKeeper(), NPCType.KITS);
            }
            for (Location s : npcShop) {
                plugin.getSkm().spawnShopKeeper(p, s, ctw.getShopKeeper(), NPCType.SHOP);
            }
            NametagEdit.getApi().setNametag(p, team.getColor() + "", "");
            cached.forEach(o -> o.showPlayer(p));
            p.setGameMode(GameMode.SURVIVAL);
            /*
            Game g = plugin.getGm().getGameByPlayer(p);
            if(g.getTime() <= 300){
                int duration = 5 * 60 * 20; // 5 minutos en ticks (1 segundo = 20 ticks)
                int durationInSecs = duration / 20;
                int time = g.getTime();
                int lastDuration = (durationInSecs - time)*20;
                int level = 1; // Nivel I (para nivel II usa 1, para III usa 2, etc.)
                p.addPotionEffect(new PotionEffect(PotionEffectType.FAST_DIGGING, lastDuration, level, true));
                p.sendMessage(ChatColor.GREEN + "Has recibido Prisa Minera por la preparacion!");
            }
            DAR EFECTO HASTE AL INICIAR*/

            //DAR EFECTO HASTE AL INICIAR
            Game g = plugin.getGm().getGameByPlayer(p);
            if(scrimTimeP != 0){
                if(g.getTime() <= scrimTimeP ){
                    int duration = scrimTimeP * 20; // tiempo minutos en ticks (1 segundo = 20 ticks)
                    int durationInSecs = duration / 20;
                    int time = g.getTime();
                    int lastDuration = (durationInSecs - time)*20;
                    int level = 1; // Nivel I (para nivel II usa 1, para III usa 2, etc.)
                    p.addPotionEffect(new PotionEffect(PotionEffectType.FAST_DIGGING, lastDuration, level, true));
                    p.sendMessage(ChatColor.GREEN + "You got haste for the preparation period!");
                }
            }

            //DAR EFECTO HASTE AL INICIAR

        }


        /*Agregar para jugar no scrim*/
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        boolean scrimEnabled = scrimConfig.getBoolean("enabled");
        if(!scrimEnabled && !(plugin.getRankedManager() != null && plugin.getRankedManager().isEnabled())){
            if(plugin.getGm().getGameByPlayer(p).getState() == State.WAITING){
                plugin.getGm().getGameByPlayer(p).setState(State.STARTING);
            }
        }
    }

    @Override
    public ArrayList<Location> getPlaced() {
        return placed;
    }

    @Override
    public void addWinEffects(WinEffect e) {
        winEffects.add(e);
    }

    @Override
    public void addWinDance(WinDance e) {
        winDances.add(e);
    }

    @Override
    public void addKillEffects(KillEffect e) {
        killEffects.add(e);
    }

    @Override
    public void removePlayerTeam(Player p, Team team) {
        team.removeMember(p);
        for (ChatColor c : team.getColors()) {
            if (team.getInProgress().get(c).isEmpty()) continue;
            team.getInProgress().get(c).remove(p.getUniqueId());
        }
    }

    @Override
    public GamePlayer getGamePlayer(Player p) {
        return gamePlayer.getOrDefault(p, new GamePlayer(p));
    }

    @Override
    public Team getTeamByID(int id) {
        return teams.get(teamsID.get(id));
    }

    @Override
    public Team getTeamByColor(ChatColor color) {
        return teams.get(color);
    }

    @Override
    public Team getTeamByWool(ChatColor color) {
        for (Team tt : teams.values()) {
            if (tt.getColors().contains(color)) {
                return tt;
            }
        }
        return null;
    }

    @Override
    public void checkTeamBalance() {
        Team minor = Utils.getMinorPlayersTeam(this);
        Team major = Utils.getMajorPlayersTeam(this);
        if (minor.getId() == major.getId()) return;
        if (minor.getTeamSize() < major.getTeamSize()) {
            Player on = major.getMembers().stream().findAny().orElse(null);
            if (on == null) return;
            removePlayerTeam(on, minor);
            addPlayerTeam(on, minor);
            on.sendMessage(plugin.getLang().get("messages.balancedTeam").replaceAll("<team>", minor.getName()));
            on.playSound(on.getLocation(), XSound.ENTITY_PLAYER_LEVELUP.parseSound(), 1.0f, 1.0f);
        }
    }

    @Override
    public void joinRandomTeam(Player p) {
        for (Team team : teams.values()) {
            if (team.getTeamSize() < teamSize) {
                addPlayerTeam(p, team);
                break;
            }
        }
    }

    @Override
    public void removePlayerAllTeam(Player p) {
        for (Team team : teams.values()) {
            if (team.getMembers().contains(p)) {
                removePlayerTeam(p, team);
            }
        }
    }

    @Override
    public Team getLastTeam() {
        for (Team team : teams.values()) {
            if (team.getTeamSize() > 0) {
                return team;
            }
        }
        return null;
    }

    @Override
    public int getTeamAlive() {
        int c = 0;
        for (Team team : teams.values()) {
            if (team.getTeamSize() > 0) {
                c++;
            }
        }
        return c;
    }

    @Override
    public Team getTeamPlayer(Player p) {
        for (Team team : teams.values()) {
            if (team.getMembers().contains(p)) {
                return team;
            }
        }
        return null;
    }

    @Override
    public void givePlayerItems(Player p) {
        p.getInventory().setItem(4, plugin.getIm().getTeams());
        p.getInventory().setItem(8, plugin.getIm().getLeave());
    }

    @Override
    public Squared getPlayerSquared(Player p) {
        for (Squared s : protection) {
            if (s.isInCuboid(p)) {
                return s;
            }
        }
        return null;
    }

    @Override
    public Squared getPlayerSquared(Location loc) {
        for (Squared s : protection) {
            if (s.isInCuboid(loc)) {
                return s;
            }
        }
        return null;
    }

    @Override
    public int getMax() {
        return max;
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getSchematic() {
        return schematic;
    }

    @Override
    public HashSet<Player> getCached() {
        return cached;
    }

    @Override
    public HashSet<Player> getPlayers() {
        return players;
    }

    @Override
    public HashSet<Player> getSpectators() {
        return spectators;
    }

    @Override
    public HashMap<ChatColor, Team> getTeams() {
        return teams;
    }

    @Override
    public HashMap<Integer, ChatColor> getTeamsID() {
        return teamsID;
    }

    @Override
    public HashMap<Player, GamePlayer> getGamePlayer() {
        return gamePlayer;
    }

    @Override
    public ArrayList<Squared> getProtection() {
        return protection;
    }

    @Override
    public ArrayList<WinEffect> getWinEffects() {
        return winEffects;
    }

    @Override
    public ArrayList<WinDance> getWinDances() {
        return winDances;
    }

    @Override
    public ArrayList<KillEffect> getKillEffects() {
        return killEffects;
    }

    @Override
    public Location getLobby() {
        return lobby;
    }

    @Override
    public Location getSpectator() {
        return spectator;
    }

    @Override
    public int getTeamSize() {
        return teamSize;
    }

    @Override
    public int getWoolSize() {
        return woolSize;
    }

    @Override
    public int getMin() {
        return min;
    }

    @Override
    public int getStarting() {
        return starting;
    }

    @Override
    public State getState() {
        return state;
    }

    @Override
    public void setState(State state) {
        this.state = state;
    }

    @Override
    public int getDefKit() {
        return defKit;
    }

    @Override
    public HashMap<Location, ItemStack> getWools() {
        return wools;
    }

    @Override
    public HashSet<Player> getInLobby() {
        return inLobby;
    }

    @Override
    public HashSet<Player> getInGame() {
        return inGame;
    }

    @Override
    public Squared getLobbyProtection() {
        return lobbyProtection;
    }


    private void startCountdown() {
        countdownRunning = true;
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        scrimTime = scrimConfig.getInt("scrimTime");

            seconds = scrimTime ; //setear segundos al tiempo que se de

        countdownTask = (BukkitRunnable) new BukkitRunnable() {


            @Override
            public void run() {
                if (seconds <= 0) {
                    sendGameTitle(ChatColor.RED+"The match Started!!!",ChatColor.WHITE+"Do your best",20, 50,20);
                    sendGameSound(Sound.ENDERDRAGON_GROWL);
                    countdownRunning = false;
                    cancel();
                    return;
                }

                // Enviar título cada minuto
                if (seconds % 60 == 0 || seconds <= 3) {
                    String timeLeft = seconds / 60 > 0 ? (seconds / 60) + " minute(s)" : seconds + " second(s)";
                    sendGameTitle(ChatColor.AQUA+"Time: "+ChatColor.WHITE+timeLeft,ChatColor.YELLOW+"Get Ready!",10, 40,10);
                    sendGameSound(Sound.NOTE_PLING);
                }

                seconds--;
            }
        };countdownTask.runTaskTimer(plugin, 0, 20); // Ejecutar cada segundo (20 ticks)
    }

    private void stopCountdown() {
        if (countdownTask != null) {
            countdownTask.cancel(); // Detiene la tarea
        }
        countdownRunning = false;
        seconds = 0; // Reiniciar tiempo a 5 minutos
    }


    private void saveFile(FileConfiguration config, File file, String successMessage) {
        try {
            Bukkit.getConsoleSender().sendMessage(successMessage);
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    private static synchronized int getNextNpcId() {
        while (NPC.find(nextNpcId) != null) {
            nextNpcId++;
        }

        return nextNpcId++;
    }

    private int createNPC(
            Location location,
            io.github.gonalez.znpcs.npc.NPCType type,
            String glowName,
            List<String> hologram,
            String command
    ) {

        int npcId = getNextNpcId();

        NPCModel model = new NPCModel(npcId)
                .withNpcType(type)
                .withLocation(new ZLocation(location))
                .withSkin("Steve")
                .withSignature("")
                .withHologramLines(hologram);

        List<NPCAction> actions = new ArrayList<>();
        actions.add(new NPCAction("CMD", command));

        model.setClickActions(actions);
        model.setGlowName(glowName);

        NPC npc = new NPC(model);
        npc.onLoad(true);

        return npcId;
    }

    public void spawnShopkeepersForWorld(String worldName, Game game) {

        if (game == null) {
            return;
        }

        TiendaManager tienda = plugin.getTiendaManager();

        if (tienda == null) {
            Bukkit.getLogger().warning("[UltraCTW] TiendaManager is not loaded.");
            return;
        }

        /*
         * Limpiar NPCs anteriores de esta partida/mundo.
         */
        removeShopkeepers(worldName);

        /*
         * IMPORTANTE:
         * Debe ser el nombre con el que la arena está guardada
         * dentro de arenas.yml.
         */
        String arenaName = game.getName();

        if (arenaName == null || arenaName.isEmpty()) {
            Bukkit.getLogger().warning("[UltraCTW] Could not get arena name.");
            return;
        }

        for (Team team : game.getTeams().values()) {

            if (team == null || team.getColor() == null) {
                continue;
            }

            /*
             * RED / BLUE
             */
            String teamName = team.getColor().name();

            String npcBasePath =
                    "arenas." + arenaName +
                            ".npc." + teamName;

            /*
             * Si este team no tiene absolutamente ninguna
             * configuración de NPCs, simplemente ignorarlo.
             */
            if (!plugin.getArenas().isSet(npcBasePath)) {
                continue;
            }

            /*
             * ========================================
             * SHOPKEEPER
             * ========================================
             */
            String shopPath =
                    npcBasePath + ".shopkeeper";

            if (plugin.getArenas().isSet(shopPath)) {

                String locationString =
                        plugin.getArenas().getConfig().getString(shopPath);

                if (locationString != null &&
                        !locationString.isEmpty()) {

                    try {

                        Location shopLocation =
                                Utils.getStringLocation(locationString);

                        if (shopLocation != null) {

                            /*
                             * La arena puede estar corriendo en otro
                             * mundo/clon, así que usamos worldName.
                             */
                            World world =
                                    Bukkit.getWorld(worldName);

                            if (world != null) {
                                shopLocation.setWorld(world);
                            }

                            int shopNpcId = createNPC(
                                    shopLocation,
                                    io.github.gonalez.znpcs.npc.NPCType.BLAZE,
                                    "§bShop",
                                    Arrays.asList(
                                            "§eClick to Open!",
                                            "§b§lSHOP"
                                    ),
                                    "shop"
                            );

                            spawnedNPCs
                                    .computeIfAbsent(
                                            worldName,
                                            k -> new ArrayList<>()
                                    )
                                    .add(shopNpcId);
                        }

                    } catch (Exception e) {

                        Bukkit.getLogger().warning(
                                "[UltraCTW] Error creating Shopkeeper for team "
                                        + teamName
                                        + " in arena "
                                        + arenaName
                        );

                        e.printStackTrace();
                    }
                }
            }

            /*
             * ========================================
             * KIT NPCs
             * ========================================
             */

            List<String> kits = tienda.getKits();

            if (kits == null || kits.isEmpty()) {
                continue;
            }

            for (String kitId : kits) {

                if (kitId == null || kitId.isEmpty()) {
                    continue;
                }

                String kitPath =
                        npcBasePath +
                                ".kits." +
                                kitId;

                /*
                 * Este kit no tiene NPC configurado para
                 * este team -> simplemente ignorarlo.
                 */
                if (!plugin.getArenas().isSet(kitPath)) {
                    continue;
                }

                String locationString =
                        plugin.getArenas()
                                .getConfig()
                                .getString(kitPath);

                if (locationString == null ||
                        locationString.isEmpty()) {
                    continue;
                }

                try {

                    Location kitLocation =
                            Utils.getStringLocation(locationString);

                    if (kitLocation == null) {

                        Bukkit.getLogger().warning(
                                "[UltraCTW] Invalid NPC location for kit "
                                        + kitId
                                        + " / team "
                                        + teamName
                        );

                        continue;
                    }

                    /*
                     * Cambiar el mundo guardado por el mundo
                     * actual de la partida.
                     */
                    World world =
                            Bukkit.getWorld(worldName);

                    if (world == null) {

                        Bukkit.getLogger().warning(
                                "[UltraCTW] World not found: "
                                        + worldName
                        );

                        continue;
                    }

                    kitLocation.setWorld(world);

                    String kitName =
                            tienda.getDisplayName(kitId);

                    int precio =
                            tienda.getPrecio(kitId);

                    int kitNpcId = createNPC(
                            kitLocation,
                            io.github.gonalez.znpcs.npc.NPCType.VILLAGER,
                            kitName,
                            Arrays.asList(
                                    "§eClick to Buy!",
                                    kitName,
                                    "§6Price: $" + precio
                            ),
                            "buykit " + kitId
                    );

                    spawnedNPCs
                            .computeIfAbsent(
                                    worldName,
                                    k -> new ArrayList<>()
                            )
                            .add(kitNpcId);

                } catch (Exception e) {

                    Bukkit.getLogger().warning(
                            "[UltraCTW] Error creating NPC for kit "
                                    + kitId
                                    + " / team "
                                    + teamName
                                    + " / arena "
                                    + arenaName
                    );

                    e.printStackTrace();
                }
            }
        }
    }

    public void removeShopkeepers(String worldName) {

        if (worldName == null) {
            return;
        }

        /*
         * remove() hace dos cosas:
         *
         * 1. Obtiene todos los IDs asociados al mundo.
         * 2. Elimina inmediatamente la entrada del Map.
         */
        List<Integer> npcIds =
                spawnedNPCs.remove(worldName);

        /*
         * Si nunca se generaron NPCs en este mundo,
         * no hay nada que limpiar.
         */
        if (npcIds == null ||
                npcIds.isEmpty()) {
            return;
        }

        /*
         * Copia para evitar ConcurrentModificationException.
         */
        for (Integer npcId :
                new ArrayList<>(npcIds)) {

            if (npcId == null) {
                continue;
            }

            try {

                NPC npc =
                        NPC.find(npcId);

                /*
                 * Puede que el NPC ya haya sido eliminado
                 * por otra razón.
                 */
                if (npc == null) {
                    continue;
                }

                /*
                 * Eliminarlo de los jugadores.
                 */
                npc.deleteViewers();

                /*
                 * Desregistrarlo completamente de ZNPCs.
                 */
                NPC.unregister(npcId);

            } catch (Exception e) {

                Bukkit.getLogger().warning(
                        "[UltraCTW] Error removing NPC ID: "
                                + npcId
                                + " from world "
                                + worldName
                );

                e.printStackTrace();
            }
        }
    }


    //COLOR ARMOR
    public void changeArmorColor(Player player, ChatColor tc) {
        Color colorArmadura;
        switch (tc) {
            case RED:
                colorArmadura = Color.fromRGB(224,123,0) ;
                break;
            case BLUE:
                colorArmadura = Color.fromRGB(144,0,224) ;
                break;
            default:
                colorArmadura = Color.GRAY;
                break;
        }

        player.getInventory().setHelmet(createArmor(colorArmadura, Material.LEATHER_HELMET));
        player.getInventory().setChestplate(createArmor(colorArmadura, Material.LEATHER_CHESTPLATE));
        player.getInventory().setLeggings(createArmor(colorArmadura, Material.LEATHER_LEGGINGS));
        player.getInventory().setBoots(createArmor(colorArmadura, Material.LEATHER_BOOTS));
    }

    private ItemStack createArmor(Color color, Material tipo) {
        ItemStack item = new ItemStack(tipo);
        LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
        meta.setColor(color);
        item.setItemMeta(meta);
        return item;
    }
    //END COLOR ARMOR







}
