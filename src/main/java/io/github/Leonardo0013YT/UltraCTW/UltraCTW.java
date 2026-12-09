package io.github.Leonardo0013YT.UltraCTW;

import com.comphenix.protocol.ProtocolManager;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.Leonardo0013YT.UltraCTW.adapters.ICTWPlayerAdapter;
import io.github.Leonardo0013YT.UltraCTW.cmds.*;
import io.github.Leonardo0013YT.UltraCTW.config.Settings;
import io.github.Leonardo0013YT.UltraCTW.controllers.ChestController;
import io.github.Leonardo0013YT.UltraCTW.controllers.VersionController;
import io.github.Leonardo0013YT.UltraCTW.controllers.WorldController;
import io.github.Leonardo0013YT.UltraCTW.database.MySQLDatabase;
import io.github.Leonardo0013YT.UltraCTW.game.GameFlag;
import io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.interfaces.IDatabase;
import io.github.Leonardo0013YT.UltraCTW.listeners.*;
import io.github.Leonardo0013YT.UltraCTW.managers.*;
import io.github.Leonardo0013YT.UltraCTW.menus.FlagMenu;
import io.github.Leonardo0013YT.UltraCTW.menus.GameMenu;
import io.github.Leonardo0013YT.UltraCTW.menus.SetupMenu;
import io.github.Leonardo0013YT.UltraCTW.menus.UltraInventoryMenu;
import io.github.Leonardo0013YT.UltraCTW.objects.ProtocolLib;
import io.github.Leonardo0013YT.UltraCTW.placeholders.MVdWPlaceholders;
import io.github.Leonardo0013YT.UltraCTW.placeholders.Placeholders;
import io.github.Leonardo0013YT.UltraCTW.utils.MetricsLite;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;

@Getter
public class UltraCTW extends JavaPlugin {
    private ProtocolManager protocolManager;
    public String plName = ChatColor.translateAlternateColorCodes('&', "&f&l[&e&lCTW&f&l] ");
    private static UltraCTW instance;
    private Gson ctw;
    private Settings upgrades, mines, arenas, lang, menus, kits, sources, windance, wineffect, killsound, taunt, trail, killeffect, shopkeepers, levels, shop, migration;
    private boolean debugMode, stop = false;
    private GameManager gm;
    private ConfigManager cm;
    private LayoutManager lm;
    private AddonManager adm;
    private SetupManager sm;
    private SetupMenu sem;
    private ItemManager im;
    private KitManager km;
    private ScoreboardManager sb;
    private WorldController wc;
    private UltraInventoryMenu uim;
    private GameMenu gem;
    private IDatabase db;
    private VersionController vc;
    private WinDancesManager wdm;
    private WinEffectsManager wem;
    private TrailsManager tlm;
    private TauntsManager tm;
    private KillSoundManager ksm;
    private KillEffectsManager kem;
    private ShopKeepersManager skm;
    private TaggedManager tgm;
    private LevelManager lvl;
    private ShopManager shm;
    private NPCManager npc;
    private InjectionManager ijm;
    private StreakManager stm;
    private TopManager top;
    private MultiplierManager mm;
    private FlagManager fm;
    private UpgradeManager um;
    private FlagMenu fgm;
    private ChestController cc;
    private TiendaManager tiendaManager;
    private RankedManager rankedManager;
    private DiscordManager discordManager;
    public static UltraCTW get() {
        return instance;
    }

    @Override
    public void onEnable() {

        saveDefaultConfig(); // Copia config.yml si no existe
        File tiendaFile = new File(getDataFolder(), "tienda.yml");
        if (!tiendaFile.exists()) saveResource("tienda.yml", false);
        File rankedFile = new File(getDataFolder(), "ranked.yml");
        if (!rankedFile.exists()) saveResource("ranked.yml", false);

        FileConfiguration tiendaConfig = YamlConfiguration.loadConfiguration(tiendaFile);
        this.tiendaManager = new TiendaManager(tiendaConfig, this);


        getCommand("shop").setExecutor(new ShopCMD(tiendaManager, tiendaFile, this));
        getCommand("buykit").setExecutor(new BuyKitCommand(this));
        getCommand("setnpc").setExecutor(new SetNPCCommand(this));

        getServer().getPluginManager().registerEvents(new ShopListener(this), this);

        instance = this;
        getConfig().options().copyDefaults(true);
        vc = new VersionController(this);
        setupSounds();
        saveConfig();
        createPlayersFile();
        createModeScrimFile();
        ctw = new GsonBuilder().registerTypeAdapter(CTWPlayer.class, new ICTWPlayerAdapter()).create();
        mines = new Settings(this, "mines", false, false);
        arenas = new Settings(this, "arenas", false, false);
        lang = new Settings(this, "lang", true, false);
        sources = new Settings(this, "sources", true, false);
        menus = new Settings(this, "menus", false, false);
        kits = new Settings(this, "kits", false, false);
        windance = new Settings(this, "windance", false, false);
        wineffect = new Settings(this, "wineffect", false, false);
        killsound = new Settings(this, "killsounds", false, false);
        taunt = new Settings(this, "taunts", false, false);
        trail = new Settings(this, "trails", false, false);
        killeffect = new Settings(this, "killeffect", false, false);
        shopkeepers = new Settings(this, "shopkeepers", false, false);
        levels = new Settings(this, "levels", false, false);
        shop = new Settings(this, "shop", false, false);
        upgrades = new Settings(this, "upgrades", false, false);
        debugMode = getConfig().getBoolean("debugMode");
        cc = new ChestController(this);
        new BukkitRunnable() {
            @Override
            public void run() {
                try {
                    cc.chests((n) -> {
                    });
                } catch (Exception ignored) {
                }
            }
        }.runTaskAsynchronously(this);
        ijm = new InjectionManager(this);
        ijm.loadWEInjection();
        wc = new WorldController(this);
        db = new MySQLDatabase(this);
        cm = new ConfigManager(this);
        if (getCm().isBungeeModeEnabled()) {
            getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
        }
        adm = new AddonManager(this);
        lm = new LayoutManager();
        im = new ItemManager(this);
        sm = new SetupManager(this);
        sem = new SetupMenu(this);
        km = new KitManager(this);
        km.loadKits();
        gm = new GameManager(this);
        uim = new UltraInventoryMenu(this);
        sb = new ScoreboardManager(this);
        gem = new GameMenu(this);
        wdm = new WinDancesManager(this);
        wdm.loadWinDances();
        wem = new WinEffectsManager(this);
        wem.loadWinEffects();
        tlm = new TrailsManager(this);
        tlm.loadTrails();
        tm = new TauntsManager(this);
        tm.loadTaunts();
        ksm = new KillSoundManager(this);
        ksm.loadKillSounds();
        kem = new KillEffectsManager(this);
        kem.loadKillEffects();
        tgm = new TaggedManager(this);
        shm = new ShopManager(this);
        skm = new ShopKeepersManager(this);
        skm.loadShopKeepers();
        lvl = new LevelManager(this);
        npc = new NPCManager(this);
        ijm.loadInjections();
        stm = new StreakManager(this);
        top = new TopManager(this);
        mm = new MultiplierManager(this);
        fm = new FlagManager(this);
        um = new UpgradeManager(this);
        fgm = new FlagMenu(this);
        discordManager = new DiscordManager(this);
        rankedManager = new RankedManager(this);
        discordManager.start();
        new ProtocolLib(this);
        getCommand("ctws").setExecutor(new SetupCMD(this));
        getCommand("coins").setExecutor(new CoinsCMD(this));
        getCommand("scrim").setExecutor(new ScrimModeCMD(this));
        getCommand("tourney").setExecutor(new TourneyModeCMD(this));
        getCommand("draft").setExecutor(new DraftModeCMD(this));
        getCommand("kit").setExecutor(new KitCMD(this));
        getCommand("ctw").setExecutor(new CTWCMD(this));
        getCommand("pick").setExecutor(new PickCMD(this));
        getCommand("game").setExecutor(new GameCMD(this));
        getCommand("leader").setExecutor(new LeaderCMD(this));
        getCommand("leader").setExecutor(new LeaderCMD(this));
        getCommand("join").setExecutor(new JoinCMD(this));
        getCommand("leave").setExecutor(new LeaveCMD(this));
        getCommand("cycle").setExecutor(new CycleCMD(this));
        getCommand("fly").setExecutor(new FlyCMD(this));
        getCommand("g").setExecutor(new GlobalChatCMD(this));
        getCommand("bctitle").setExecutor(new BuyStoreCMD());
        getCommand("refresh").setExecutor(new RefreshCMD(this));
        getCommand("pgui").setExecutor(new PickListener(this));
        getCommand("ping").setExecutor(new PingCMD());
        getCommand("lobby").setExecutor(new LobbyCMD(this));
        getCommand("uuid").setExecutor(new UUIDCMD());
        getCommand("team").setExecutor(new TeamCMD(this));
        getCommand("settings").setExecutor(new SettingsMenuCMD(this));
        getCommand("votemap").setExecutor(new VoteMapCMD(this));
        getCommand("votegui").setExecutor(new VoteguiCMD(this));
        getCommand("settime").setExecutor(new setTimeCMD(this));
        getCommand("ranked").setExecutor(new RankedCMD(this));
        getCommand("ready").setExecutor(new ReadyCMD(this));
        getCommand("unready").setExecutor(new UnreadyCMD(this));
        getCommand("link").setExecutor(new LinkCMD(this));
        if (cm.isStatsCMD()) {
            getCommand("stats").setExecutor(new StatsCMD(this));
        }
        getServer().getPluginManager().registerEvents(new SetupListener(this), this);
        getServer().getPluginManager().registerEvents(new WaterNotFlow(this), this);
        getServer().getPluginManager().registerEvents(new PickListener(this), this);
        getServer().getPluginManager().registerEvents(new WoolDropListener(this), this);
        getServer().getPluginManager().registerEvents(new AutoWoolListener(this), this);
        getServer().getPluginManager().registerEvents(new noVoidSpects(this), this);
        getServer().getPluginManager().registerEvents(new WoolInventoryEvent(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new WorldListener(this), this);
        getServer().getPluginManager().registerEvents(new FlagListener(this), this);
        getServer().getPluginManager().registerEvents(new WaitingCancelListener(this), this);
        getServer().getPluginManager().registerEvents(new CycleGUI(), this);
        getServer().getPluginManager().registerEvents(new VoteListener(), this);
        getServer().getPluginManager().registerEvents(new MenuItemsListener()   , this);
        getServer().getPluginManager().registerEvents(new WoolMergeListener()   , this);
        getServer().getPluginManager().registerEvents(new RankedListener(this), this);
        getServer().getPluginManager().registerEvents(new io.github.Leonardo0013YT.UltraCTW.listeners.KitMenuListener(this), this);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new Placeholders(this).register();
        }
        if (getServer().getPluginManager().isPluginEnabled("MVdWPlaceholderAPI")) {
            new MVdWPlaceholders(this).register();
        }
        new BukkitRunnable() {
            @Override
            public void run() {
                getGm().getGames().values().forEach(Game::update);
                getGm().getFlagGames().values().forEach(GameFlag::update);
            }
        }.runTaskTimer(this, 20, 20);
        new BukkitRunnable() {
            @Override
            public void run() {
                Utils.updateSB();
            }
        }.runTaskTimer(this, 100, 100);
        new BukkitRunnable() {
            @Override
            public void run() {
                db.loadTopBounty();
                db.loadTopCaptured();
                db.loadTopKills();
                db.loadTopWins();
                Bukkit.getScheduler().scheduleSyncDelayedTask(UltraCTW.get(), () -> top.createTops());
            }
        }.runTaskTimer(this, 6000, 6000);
        new MetricsLite(this, 9621);

    }
    @Override
    public void onDisable() {
        stop = true;
        if (discordManager != null) {
            discordManager.shutdown();
        }
        if (db != null) {
            for (Player on : Bukkit.getOnlinePlayers()) {
                if (gm.isPlayerInGame(on)) {
                    gm.removePlayerGame(on, false);
                }
                File scrimFile = new File(this.getDataFolder(), "scrim.yml");
                FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
                boolean scrimEnabled = scrimConfig.getBoolean("enabled");
                if(scrimEnabled){
                db.savePlayer(on.getUniqueId(), true);
                }
            }
            db.close();
        }
        clearVotes();
        clearVoters();
    }

    public void sendToServer(Player p, String server) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("Connect");
        out.writeUTF(server);
        p.sendPluginMessage(this, "BungeeCord", out.toByteArray());
    }

    public void reload() {
        reloadConfig();
        if (rankedManager != null) rankedManager.getProgress().reload();
        lang.reload();
        arenas.reload();
        shop.reload();
        mines.reload();
        killeffect.reload();
        killsound.reload();
        upgrades.reload();
        kits.reload();
        levels.reload();
        menus.reload();
        shopkeepers.reload();
        sources.reload();
        taunt.reload();
        trail.reload();
        windance.reload();
        wineffect.reload();
        cm.reload();
        adm.reload();
        gm.reload();
        kem.loadKillEffects();
        km.loadKits();
        ksm.loadKillSounds();
        lvl.reload();
        skm.loadShopKeepers();
        tm.loadTaunts();
        tlm.loadTrails();
        wdm.loadWinDances();
        wem.loadWinEffects();
        shm.reload();
        ijm.reload();
        um.reload();
        Utils.updateSB();
    }
    private void setupSounds() {
        if (vc.is1_9to15()) {
            getConfig().addDefault("sounds.streak2", "UI_BUTTON_CLICK");
            getConfig().addDefault("sounds.streak3", "UI_BUTTON_CLICK");
            getConfig().addDefault("sounds.streak4", "UI_BUTTON_CLICK");
            getConfig().addDefault("sounds.streak5", "UI_BUTTON_CLICK");
            getConfig().addDefault("sounds.wineffects.vulcanwool", "ENTITY_CHICKEN_EGG");
            getConfig().addDefault("sounds.wineffects.vulcanfire", "ENTITY_CREEPER_HURT");
            if (vc.is1_13to16()) {
                getConfig().addDefault("sounds.cancelStart", "BLOCK_NOTE_BLOCK_BASS");
                getConfig().addDefault("sounds.wineffects.notes", "ENTITY_FIREWORK_ROCKET_LAUNCH");
                getConfig().addDefault("sounds.wineffects.chicken", "ENTITY_FIREWORK_ROCKET_LAUNCH");
                getConfig().addDefault("sounds.pickUpTeam", "ENTITY_FIREWORK_ROCKET_BLAST");
            } else {
                getConfig().addDefault("sounds.cancelStart", "BLOCK_NOTE_BASS");
                getConfig().addDefault("sounds.wineffects.notes", "ENTITY_FIREWORK_LAUNCH");
                getConfig().addDefault("sounds.wineffects.chicken", "ENTITY_FIREWORK_LAUNCH");
                getConfig().addDefault("sounds.pickUpTeam", "ENTITY_FIREWORK_ROCKET_BLAST");
            }
            getConfig().addDefault("sounds.upgrade", "ENTITY_FIREWORK_BLAST");
            getConfig().addDefault("sounds.pickUpOthers", "ENTITY_WITHER_HURT");
            getConfig().addDefault("sounds.captured", "ENTITY_PLAYER_LEVELUP");
            getConfig().addDefault("sounds.killeffects.tnt", "ENTITY_GENERIC_EXPLODE");
            getConfig().addDefault("sounds.killeffects.squid", "ENTITY_ITEM_PICKUP");
        } else {
            getConfig().addDefault("sounds.streak2", "CLICK");
            getConfig().addDefault("sounds.streak3", "CLICK");
            getConfig().addDefault("sounds.streak4", "CLICK");
            getConfig().addDefault("sounds.streak5", "CLICK");
            getConfig().addDefault("sounds.cancelStart", "NOTE_BASS");
            getConfig().addDefault("sounds.upgrade", "LEVEL_UP");
            getConfig().addDefault("sounds.wineffects.vulcanwool", "CHICKEN_EGG_POP");
            getConfig().addDefault("sounds.wineffects.vulcanfire", "FUSE");
            getConfig().addDefault("sounds.wineffects.notes", "FIREWORK_LAUNCH");
            getConfig().addDefault("sounds.wineffects.chicken", "FIREWORK_LAUNCH");
            getConfig().addDefault("sounds.pickUpTeam", "FIREWORK_LAUNCH");
            getConfig().addDefault("sounds.pickUpOthers", "WITHER_HURT");
            getConfig().addDefault("sounds.captured", "LEVEL_UP");
            getConfig().addDefault("sounds.killeffects.tnt", "EXPLODE");
            getConfig().addDefault("sounds.killeffects.squid", "ITEM_PICKUP");
        }
    }

    public void sendDebugMessage(String... s) {
        if (debugMode) {
            for (String st : s) {
                Bukkit.getConsoleSender().sendMessage("§b[CTW Debug] §e" + st);
            }
        }
    }

    public void sendLogMessage(String msg) {
        Bukkit.getConsoleSender().sendMessage("§c§lUltraCTW §8| " + msg);
    }

    public void sendLogMessage(String... msg) {
        for (String m : msg) {
            Bukkit.getConsoleSender().sendMessage("§c§lUltraCTW §8| §e" + m);
        }
    }

    public String toStringCTWPlayer(CTWPlayer pd) {
        return ctw.toJson(pd, CTWPlayer.class);
    }

    public CTWPlayer fromStringCTWPlayer(String data) {
        return ctw.fromJson(data, CTWPlayer.class);
    }
    private void createPlayersFile() {
        File playersFile = new File(this.getDataFolder(), "players.yml");

        if (!playersFile.exists()) {
            try {
                playersFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void createModeScrimFile() {
        File playersFile = new File(this.getDataFolder(), "scrim.yml");

        if (!playersFile.exists()) {
            try {
                playersFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public void clearVotes() {
        File file = new File(getDataFolder(), "votes.yml");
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

    public void clearVoters(){
        // Limpiar el archivo de los jugadores que votaron
        File file = new File(getDataFolder(), "voters.yml");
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

    public LayoutManager getLayoutManager() {
        return lm;
    }

    public TiendaManager getTiendaManager() {
        return tiendaManager;
    }
}
