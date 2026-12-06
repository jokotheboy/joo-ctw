package io.github.Leonardo0013YT.UltraCTW.database;

import com.zaxxer.hikari.HikariDataSource;
import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.TopType;
import io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer;
import io.github.Leonardo0013YT.UltraCTW.interfaces.IDatabase;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Request;
import io.github.Leonardo0013YT.UltraCTW.matchstats.MatchStat;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class MySQLDatabase implements IDatabase {

    private UltraCTW plugin;
    private boolean enabled;
    public HikariDataSource hikari;
    public  Connection connection;

    private String CREATE_PD_DB = "CREATE TABLE IF NOT EXISTS UltraCTW_PD(UUID varchar(36) primary key, Name varchar(36), Data TEXT, Kills INT, Wins INT, Captured INT, Bounty DOUBLE, Defenses INT, Deaths INT, Played INT, RankedElo INT DEFAULT 1000, RankedWins INT DEFAULT 0, RankedLosses INT DEFAULT 0, RankedPlayed INT DEFAULT 0, DamageDealt DOUBLE DEFAULT 0, ArrowShots INT DEFAULT 0);";

    private String CREATE_MATCH_DB =
            "CREATE TABLE IF NOT EXISTS UltraCTW_MATCHES (" +
                    "ID INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
                    "Map VARCHAR(64), " +
                    "Team1 VARCHAR(64), " +
                    "Team2 VARCHAR(64), " +
                    "Winner VARCHAR(64), " +
                    "Duration BIGINT, " +
                    "Mode VARCHAR(32), " +
                    "Season VARCHAR(16) DEFAULT 'S1', " +
                    "Reverted BOOLEAN DEFAULT FALSE, " +
                    "TeamSize INT NULL, " +
                    "EndDate TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ");";

    private String CREATE_MATCH_STATS_DB =
            "CREATE TABLE IF NOT EXISTS UltraCTW_MATCH_STATS (" +
                    "ID INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
                    "MATCH_ID INT, " +
                    "UUID VARCHAR(36), " +
                    "Name VARCHAR(20), " +
                    "Team VARCHAR(64), " +
                    "Kills INT, " +
                    "Deaths INT, " +
                    "Captured INT, " +
                    "Defenses INT, " +
                    "DamageDealt DOUBLE NULL, " +
                    "ArrowShots INT NULL, " +
                    "EloDelta INT NULL, " +
                    "Winner BOOLEAN" +
                    ");";

    private String CREATE_MULTIPLIER = "CREATE TABLE IF NOT EXISTS Multipliers(ID INT AUTO_INCREMENT, Type varchar(10), Name varchar(20), Amount DOUBLE, Ending DATETIME, PRIMARY KEY(ID));";
    private String CREATE_DISCORD_LINKS = "CREATE TABLE IF NOT EXISTS UltraCTW_DiscordLinks(UUID varchar(36) primary key, DiscordID varchar(32));";
    private String INSERT_PD = "INSERT INTO UltraCTW_PD VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE Name=?;";//TEST
    private String INSERT_PD2 = "INSERT INTO UltraCTW_PD (UUID, Name, Data, Kills, Wins, Captured, Bounty, Defenses, Deaths, Played, RankedElo, RankedWins, RankedLosses, RankedPlayed, DamageDealt, ArrowShots) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);";
    private String SAVE_PD = "UPDATE UltraCTW_PD SET Data=?, Kills=?, Wins=?, Captured=?, Bounty=?, Defenses=?, Deaths=?, Played=?, RankedElo=?, RankedWins=?, RankedLosses=?, RankedPlayed=?, DamageDealt=?, ArrowShots=? WHERE UUID=?;";
    private String SELECT_PD = "SELECT * FROM UltraCTW_PD WHERE UUID=?;";
    private String RESET = "UPDATE UltraCTW_PD SET Bounty=0;";
    private HashMap<UUID, CTWPlayer> players = new HashMap<>();

    public MySQLDatabase(UltraCTW plugin) {
        this.plugin = plugin;
        enabled = plugin.getSources().getBoolean("mysql.enabled");
        if (enabled) {
            hikari = new HikariDataSource();
            hikari.setDataSourceClassName("com.mysql.jdbc.jdbc2.optional.MysqlDataSource");
            hikari.addDataSourceProperty("serverName", plugin.getSources().get("mysql.host"));
            hikari.addDataSourceProperty("port", plugin.getSources().getInt("mysql.port"));
            hikari.addDataSourceProperty("databaseName", plugin.getSources().get("mysql.database"));
            hikari.addDataSourceProperty("user", plugin.getSources().get("mysql.username"));
            hikari.addDataSourceProperty("password", plugin.getSources().get("mysql.password"));
            hikari.setMaximumPoolSize(10);
            hikari.setMaxLifetime(Long.MAX_VALUE);
            plugin.sendLogMessage("§eMySQL connected correctly.");
        } else {
            File DataFile = new File(plugin.getDataFolder(), "/UltraCTW.db");
            if (!DataFile.exists()) {
                try {
                    DataFile.createNewFile();
                } catch (IOException ex) {
                    ex.printStackTrace();
                    Bukkit.getPluginManager().disablePlugin(plugin);
                }
            }
            try {
                Class.forName("org.sqlite.JDBC");
                try {
                    connection = DriverManager.getConnection("jdbc:sqlite:" + DataFile);
                    plugin.sendLogMessage("§eSQLLite connected correctly.");
                } catch (SQLException e) {
                    e.printStackTrace();
                    Bukkit.getPluginManager().disablePlugin(plugin);
                }
            } catch (ClassNotFoundException e) {
                e.printStackTrace();
                Bukkit.getPluginManager().disablePlugin(plugin);
            }
        }
        createTable();
    }

    @Override
    public void loadMultipliers(Request request) {
        plugin.getMm().clear();
        new BukkitRunnable() {
            @Override
            public void run() {
                try {
                    Connection connection = getConnection();
                    String MULTI = "SELECT * FROM Multipliers;";
                    PreparedStatement select = connection.prepareStatement(MULTI);
                    ResultSet result = select.executeQuery();
                    while (result.next()) {
                        String type = result.getString("Type");
                        String name = result.getString("Name");
                        double amount = result.getDouble("Amount");
                        Date date = result.getDate("Ending");
                        plugin.getMm().addMultiplier(result.getInt("ID"), type, name, amount, date.getTime());
                    }
                    close(connection, select, result);
                    request.request(true);
                } catch (SQLException e) {
                    request.request(false);
                }
            }
        }.runTaskAsynchronously(plugin);
    }

    @Override
    public int createMatch(String map, String team1, String team2, String winner, long duration, String mode, String season, Integer teamSize) {

        try {
            Connection connection = getConnection();

            String sql = "INSERT INTO UltraCTW_MATCHES " +
                    "(Map, Team1, Team2, Winner, Duration, Mode, Season, TeamSize) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

            ps.setString(1, map);
            ps.setString(2, team1);
            ps.setString(3, team2);
            ps.setString(4, winner);
            ps.setLong(5, duration);
            ps.setString(6, mode);
            ps.setString(7, season == null ? "S1" : season);
            if (teamSize == null) {
                ps.setNull(8, java.sql.Types.INTEGER);
            } else {
                ps.setInt(8, teamSize);
            }

            ps.executeUpdate();

            ResultSet rs = ps.getGeneratedKeys();

            int id = -1;
            if (rs.next()) {
                id = rs.getInt(1);
            }

            close(connection, ps, rs);
            return id;

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return -1;
    }

    @Override
    public void insertMatchStatsBatch(List<MatchStat> stats) {

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {

            try {
                Connection connection = getConnection();

                String sql = "INSERT INTO UltraCTW_MATCH_STATS " +
                        "(MATCH_ID, UUID, Name, Team, Kills, Deaths, Captured, Defenses, DamageDealt, ArrowShots, EloDelta, Winner) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

                PreparedStatement ps = connection.prepareStatement(sql);

                for (MatchStat s : stats) {

                    ps.setInt(1, s.getMatchId());
                    ps.setString(2, s.getUuid());
                    ps.setString(3, s.getName());
                    ps.setString(4, s.getTeam());
                    ps.setInt(5, s.getKills());
                    ps.setInt(6, s.getDeaths());
                    ps.setInt(7, s.getCaptured());
                    ps.setInt(8, s.getDefenses());

                    if (s.getDamageDealt() == null) {
                        ps.setNull(9, java.sql.Types.DOUBLE);
                    } else {
                        ps.setDouble(9, s.getDamageDealt());
                    }

                    if (s.getArrowShots() == null) {
                        ps.setNull(10, java.sql.Types.INTEGER);
                    } else {
                        ps.setInt(10, s.getArrowShots());
                    }

                    if (s.getEloDelta() == null) {
                        ps.setNull(11, java.sql.Types.INTEGER);
                    } else {
                        ps.setInt(11, s.getEloDelta());
                    }

                    ps.setBoolean(12, s.isWinner());

                    ps.addBatch();
                }

                ps.executeBatch();

                close(connection, ps, null);

            } catch (SQLException e) {
                e.printStackTrace();
            }

        });
    }

    @Override
    public void createMultiplier(String type, String name, double amount, long ending, Request request) {
        Date date = new Date(ending);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (enabled) {
                    try {
                        Connection connection = hikari.getConnection();
                        String MULTI = "INSERT INTO Multipliers VALUES(?,?,?,?) ON DUPLICATE KEY UPDATE Name=?;";
                        PreparedStatement insert = connection.prepareStatement(MULTI);
                        insert.setString(1, type);
                        insert.setString(2, name);
                        insert.setDouble(3, amount);
                        insert.setDate(4, date);
                        insert.setString(5, name);
                        insert.execute();
                        close(connection, insert, null);
                        plugin.sendDebugMessage("Se ha creado un Multiplicador:", "§aCantidad: §b" + amount, "§aNombre: §b" + name, "§aFin: §b" + new SimpleDateFormat("YYYY/mm/dd HH:mm:ss").format(date));
                        request.request(true);
                    } catch (SQLException e) {
                        request.request(false);
                    }
                } else {
                    try {
                        Connection connection = getConnection();
                        String MULTI = "INSERT INTO `Multipliers` (`Type`, `Name`, `Amount`, `Ending`) VALUES (?, ?, ?, ?);";
                        PreparedStatement insert = connection.prepareStatement(MULTI);
                        insert.setString(1, type);
                        insert.setString(2, name);
                        insert.setDouble(3, amount);
                        insert.setDate(4, date);
                        insert.execute();
                        close(connection, insert, null);
                        plugin.sendDebugMessage("Se ha creado un Multiplicador:", "§aCantidad: §b" + amount, "§aNombre: §b" + name, "§aFin: §b" + new SimpleDateFormat("YYYY/mm/dd HH:mm:ss").format(date));
                        request.request(true);
                    } catch (SQLException e) {
                        request.request(false);
                    }
                }
            }
        }.runTaskAsynchronously(plugin);
    }

    @Override
    public boolean removeMultiplier(int id) {
        try {
            Connection connection = getConnection();
            String MULTI = "DELETE FROM Multipliers WHERE ID=?;";
            PreparedStatement delete = connection.prepareStatement(MULTI);
            delete.setInt(1, id);
            boolean b = delete.execute();
            close(connection, delete, null);
            return b;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public void loadTopCaptured() {
        Connection connection = null;
        PreparedStatement select = null;
        ResultSet result = null;
        try {
            connection = getConnection();
            String TOP = "SELECT UUID, Name, Captured FROM UltraCTW_PD ORDER BY Captured DESC LIMIT 10;";
            select = connection.prepareStatement(TOP);
            result = select.executeQuery();
            int pos = 1;
            List<String> tops = new ArrayList<>();
            while (result.next()) {
                tops.add(result.getString("UUID") + ":" + result.getString("Name") + ":" + pos + ":" + result.getInt("Captured"));
                pos++;
            }
            plugin.getTop().addTop(TopType.CAPTURED, tops);
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            close(connection, select, result);
        }
    }

    @Override
    public void loadTopKills() {
        Connection connection = null;
        PreparedStatement select = null;
        ResultSet result = null;
        try {
            connection = getConnection();
            String TOP = "SELECT UUID, Name, Kills FROM UltraCTW_PD ORDER BY Kills DESC LIMIT 10;";
            select = connection.prepareStatement(TOP);
            result = select.executeQuery();
            int pos = 1;
            List<String> tops = new ArrayList<>();
            while (result.next()) {
                tops.add(result.getString("UUID") + ":" + result.getString("Name") + ":" + pos + ":" + result.getInt("Kills"));
                pos++;
            }
            plugin.getTop().addTop(TopType.KILLS, tops);
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            close(connection, select, result);
        }
    }

    @Override
    public void loadTopWins() {
        Connection connection = null;
        PreparedStatement select = null;
        ResultSet result = null;
        try {
            connection = getConnection();
            String TOP = "SELECT UUID, Name, Wins FROM UltraCTW_PD ORDER BY Wins DESC LIMIT 10;";
            select = connection.prepareStatement(TOP);
            result = select.executeQuery();
            int pos = 1;
            List<String> tops = new ArrayList<>();
            while (result.next()) {
                tops.add(result.getString("UUID") + ":" + result.getString("Name") + ":" + pos + ":" + result.getInt("Wins"));
                pos++;
            }
            plugin.getTop().addTop(TopType.WINS, tops);
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            close(connection, select, result);
        }
    }

    @Override
    public void loadTopBounty() {
        Connection connection = null;
        PreparedStatement select = null;
        ResultSet result = null;
        try {
            connection = getConnection();
            String TOP = "SELECT UUID, Name, Bounty FROM UltraCTW_PD ORDER BY Bounty DESC LIMIT 10;";
            select = connection.prepareStatement(TOP);
            result = select.executeQuery();
            int pos = 1;
            List<String> tops = new ArrayList<>();
            while (result.next()) {
                tops.add(result.getString("UUID") + ":" + result.getString("Name") + ":" + pos + ":" + (int) result.getDouble("Bounty"));
                pos++;
            }
            plugin.getTop().addTop(TopType.BOUNTY, tops);
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            close(connection, select, result);
        }
    }

    @Override
    public void loadTopElo() {
        Connection connection = null;
        PreparedStatement select = null;
        ResultSet result = null;
        try {
            connection = getConnection();
            String TOP = "SELECT UUID, Name, RankedElo FROM UltraCTW_PD ORDER BY RankedElo DESC LIMIT 10;";
            select = connection.prepareStatement(TOP);
            result = select.executeQuery();
            int pos = 1;
            List<String> tops = new ArrayList<>();
            while (result.next()) {
                tops.add(result.getString("UUID") + ":" + result.getString("Name") + ":" + pos + ":" + result.getInt("RankedElo"));
                pos++;
            }
            plugin.getTop().addTop(TopType.ELO, tops);
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            close(connection, select, result);
        }
    }

    @Override
    public java.util.List<String> getTopRankedElo(int limit) {
        java.util.List<String> tops = new java.util.ArrayList<>();
        Connection connection = null;
        PreparedStatement select = null;
        ResultSet result = null;
        try {
            connection = getConnection();
            select = connection.prepareStatement("SELECT Name, RankedElo FROM UltraCTW_PD ORDER BY RankedElo DESC LIMIT ?");
            select.setInt(1, Math.max(1, limit));
            result = select.executeQuery();
            while (result.next()) {
                tops.add(result.getString("Name") + ":" + result.getInt("RankedElo"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            close(connection, select, result);
        }
        return tops;
    }

    @Override
    public java.util.List<String> getRecentMatches(int limit) {
        java.util.List<String> out = new java.util.ArrayList<>();
        Connection connection = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            connection = getConnection();
            ps = connection.prepareStatement("SELECT ID, Map, Team1, Team2, Winner, Season, Reverted, EndDate, Mode FROM UltraCTW_MATCHES ORDER BY ID DESC LIMIT ?");
            ps.setInt(1, Math.max(1, limit));
            rs = ps.executeQuery();
            while (rs.next()) {
                int id = rs.getInt("ID");
                String map = rs.getString("Map");
                String t1 = rs.getString("Team1");
                String t2 = rs.getString("Team2");
                String winner = rs.getString("Winner");
                String season = rs.getString("Season");
                boolean reverted = false;
                try { reverted = rs.getBoolean("Reverted"); } catch (SQLException ignored) {}
                String endDate = String.valueOf(rs.getTimestamp("EndDate"));
                String mode = rs.getString("Mode");
                out.add(id + "|" + map + "|" + t1 + "|" + t2 + "|" + winner + "|" + season + "|" + reverted + "|" + endDate + "|" + mode);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            close(connection, ps, rs);
        }
        return out;
    }

    @Override
    public boolean unrevertRankedMatch(int matchId) {
        Connection connection = null;
        PreparedStatement psCheck = null;
        PreparedStatement psStats = null;
        PreparedStatement psUpdate = null;
        PreparedStatement psMark = null;
        ResultSet rs = null;
        ResultSet rsStats = null;
        try {
            connection = getConnection();
            psCheck = connection.prepareStatement("SELECT Reverted FROM UltraCTW_MATCHES WHERE ID=?");
            psCheck.setInt(1, matchId);
            rs = psCheck.executeQuery();
            if (!rs.next()) return false;
            boolean reverted = false;
            try { reverted = rs.getBoolean("Reverted"); } catch (SQLException ignored) {}
            if (!reverted) return false;

            psStats = connection.prepareStatement("SELECT UUID, EloDelta FROM UltraCTW_MATCH_STATS WHERE MATCH_ID=? AND EloDelta IS NOT NULL");
            psStats.setInt(1, matchId);
            rsStats = psStats.executeQuery();
            boolean any = false;
            while (rsStats.next()) {
                any = true;
                String uuid = rsStats.getString("UUID");
                int delta = rsStats.getInt("EloDelta");
                if (uuid == null || delta == 0) continue;
                if (delta > 0) {
                    psUpdate = connection.prepareStatement("UPDATE UltraCTW_PD SET RankedElo = RankedElo + ?, RankedWins = RankedWins + 1, RankedPlayed = RankedPlayed + 1 WHERE UUID=?");
                } else {
                    psUpdate = connection.prepareStatement("UPDATE UltraCTW_PD SET RankedElo = GREATEST(0, RankedElo + ?), RankedLosses = RankedLosses + 1, RankedPlayed = RankedPlayed + 1 WHERE UUID=?");
                }
                psUpdate.setInt(1, delta);
                psUpdate.setString(2, uuid);
                psUpdate.executeUpdate();
                psUpdate.close();
                psUpdate = null;

                try {
                    java.util.UUID u = java.util.UUID.fromString(uuid);
                    io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer ctw = players.get(u);
                    if (ctw != null) {
                        ctw.setRankedElo(Math.max(0, ctw.getRankedElo() + delta));
                        if (delta > 0) {
                            ctw.setRankedWins(ctw.getRankedWins() + 1);
                        } else {
                            ctw.setRankedLosses(ctw.getRankedLosses() + 1);
                        }
                        ctw.setRankedPlayed(ctw.getRankedPlayed() + 1);
                    }
                } catch (Exception ignored) {}
            }
            if (!any) return false;

            psMark = connection.prepareStatement("UPDATE UltraCTW_MATCHES SET Reverted=FALSE WHERE ID=?");
            psMark.setInt(1, matchId);
            psMark.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            close(null, psMark, null);
            close(null, psUpdate, null);
            close(null, psStats, rsStats);
            close(connection, psCheck, rs);
        }
        return false;
    }

    @Override
    public boolean revertRankedMatch(int matchId) {
        Connection connection = null;
        PreparedStatement psCheck = null;
        PreparedStatement psStats = null;
        PreparedStatement psUpdate = null;
        PreparedStatement psMark = null;
        ResultSet rs = null;
        ResultSet rsStats = null;
        try {
            connection = getConnection();
            psCheck = connection.prepareStatement("SELECT Reverted FROM UltraCTW_MATCHES WHERE ID=?");
            psCheck.setInt(1, matchId);
            rs = psCheck.executeQuery();
            if (!rs.next()) return false;
            boolean reverted = false;
            try { reverted = rs.getBoolean("Reverted"); } catch (SQLException ignored) {}
            if (reverted) return false;

            psStats = connection.prepareStatement("SELECT UUID, EloDelta FROM UltraCTW_MATCH_STATS WHERE MATCH_ID=? AND EloDelta IS NOT NULL");
            psStats.setInt(1, matchId);
            rsStats = psStats.executeQuery();
            boolean any = false;
            while (rsStats.next()) {
                any = true;
                String uuid = rsStats.getString("UUID");
                int delta = rsStats.getInt("EloDelta");
                if (uuid == null || delta == 0) continue;
                if (delta > 0) {
                    psUpdate = connection.prepareStatement("UPDATE UltraCTW_PD SET RankedElo = GREATEST(0, RankedElo - ?), RankedWins = GREATEST(0, RankedWins - 1), RankedPlayed = GREATEST(0, RankedPlayed - 1) WHERE UUID=?");
                } else {
                    psUpdate = connection.prepareStatement("UPDATE UltraCTW_PD SET RankedElo = GREATEST(0, RankedElo - ?), RankedLosses = GREATEST(0, RankedLosses - 1), RankedPlayed = GREATEST(0, RankedPlayed - 1) WHERE UUID=?");
                }
                psUpdate.setInt(1, delta);
                psUpdate.setString(2, uuid);
                psUpdate.executeUpdate();
                psUpdate.close();
                psUpdate = null;

                // update in-memory player if online
                try {
                    java.util.UUID u = java.util.UUID.fromString(uuid);
                    io.github.Leonardo0013YT.UltraCTW.interfaces.CTWPlayer ctw = players.get(u);
                    if (ctw != null) {
                        ctw.setRankedElo(Math.max(0, ctw.getRankedElo() - delta));
                        if (delta > 0) {
                            ctw.setRankedWins(Math.max(0, ctw.getRankedWins() - 1));
                        } else {
                            ctw.setRankedLosses(Math.max(0, ctw.getRankedLosses() - 1));
                        }
                        ctw.setRankedPlayed(Math.max(0, ctw.getRankedPlayed() - 1));
                    }
                } catch (Exception ignored) {}
            }
            if (!any) return false;

            psMark = connection.prepareStatement("UPDATE UltraCTW_MATCHES SET Reverted=TRUE WHERE ID=?");
            psMark.setInt(1, matchId);
            psMark.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            close(null, psMark, null);
            close(null, psUpdate, null);
            close(null, psStats, rsStats);
            close(connection, psCheck, rs);
        }
        return false;
    }

    @Override
    public void createPlayer(UUID uuid, String name, CTWPlayer ctw) {
        try {
            Connection connection = getConnection();
            PreparedStatement insert;
            if (enabled) {
                insert = connection.prepareStatement(INSERT_PD);
            } else {
                insert = connection.prepareStatement(INSERT_PD2);
            }
            insert.setString(1, uuid.toString());
            insert.setString(2, name);
            insert.setString(3, plugin.toStringCTWPlayer(ctw));
            insert.setInt(4, 0);
            insert.setInt(5, 0);
            insert.setInt(6, 0);
            insert.setDouble(7, 0.0);
            insert.setInt(8, 0);
            insert.setInt(9, 0);
            insert.setInt(10, 0);
            insert.setInt(11, 1000);
            insert.setInt(12, 0);
            insert.setInt(13, 0);
            insert.setInt(14, 0);
            if (enabled) {
                insert.setString(15, name);
                insert.execute();
            } else {
                insert.executeUpdate();
            }
            loadPlayerData(uuid, ctw);
        } catch (SQLException ignored) {
        }
    }

    @Override
    public void loadPlayer(Player p) {
        String uuid = p.getUniqueId().toString();
        Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, () -> {
            try {
                Connection connection = getConnection();
                PreparedStatement insert;
                if (enabled) {
                    insert = connection.prepareStatement(INSERT_PD);
                } else {
                    insert = connection.prepareStatement(INSERT_PD2);
                }
                PreparedStatement select = connection.prepareStatement(SELECT_PD);
                select.setString(1, uuid);
                ResultSet result = select.executeQuery();
                if (result.next()) {
                    CTWPlayer pd = plugin.fromStringCTWPlayer(result.getString("Data"));
                    try { pd.setRankedElo(result.getInt("RankedElo")); } catch (SQLException ignored) {}
                    try { pd.setRankedWins(result.getInt("RankedWins")); } catch (SQLException ignored) {}
                    try { pd.setRankedLosses(result.getInt("RankedLosses")); } catch (SQLException ignored) {}
                    try { pd.setRankedPlayed(result.getInt("RankedPlayed")); } catch (SQLException ignored) {}
                    try { pd.setDamageDealt(result.getDouble("DamageDealt")); } catch (SQLException ignored) {}
                    try { pd.setArrowShots(result.getInt("ArrowShots")); } catch (SQLException ignored) {}
                    loadPlayerData(p, pd);
                } else {
                    CTWPlayer ctw = new PlayerCTW();
                    insert.setString(1, uuid);
                    insert.setString(2, p.getName());
                    insert.setString(3, plugin.toStringCTWPlayer(ctw));
                    insert.setInt(4, 0);
                    insert.setInt(5, 0);
                    insert.setInt(6, 0);
                    insert.setDouble(7, 0.0);
                    insert.setInt(8, 0);
                    insert.setInt(9, 0);
                    insert.setInt(10, 0);
                    insert.setInt(11, 1000);
                    insert.setInt(12, 0);
                    insert.setInt(13, 0);
                    insert.setInt(14, 0);
                    insert.setDouble(15, 0.0);
                    insert.setInt(16, 0);
                    if (enabled) {
                        insert.setString(17, p.getName());
                        insert.execute();
                    } else {
                        insert.executeUpdate();
                    }
                    loadPlayerData(p, ctw);
                }
                close(connection, insert, result);
                close(null, select, null);
            } catch (SQLException ignored) {
            }
        }, 10L);
    }

    @Override
    public void savePlayer(UUID uuid, boolean sync) {
        CTWPlayer ipd = players.get(uuid);
        if (ipd == null) return;
        if (sync) {
            try {
                Connection connection = getConnection();
                PreparedStatement save = connection.prepareStatement(SAVE_PD);
                save.setString(1, plugin.toStringCTWPlayer(ipd));
                save.setInt(2, ipd.getKills()+ipd.getBowKills());
                save.setInt(3, ipd.getWins());
                save.setInt(4, ipd.getWoolCaptured());
                save.setDouble(5, ipd.getBounty());
                save.setInt(6, ipd.getDefenses());
                save.setInt(7, ipd.getDeaths());
                save.setInt(8, ipd.getPlayed());
                save.setInt(9, ipd.getRankedElo());
                save.setInt(10, ipd.getRankedWins());
                save.setInt(11, ipd.getRankedLosses());
                save.setInt(12, ipd.getRankedPlayed());
                save.setDouble(13, ipd.getDamageDealt());
                save.setInt(14, ipd.getArrowShots());
                save.setString(15, uuid.toString());
                save.execute();
                close(connection, save, null);
            } catch (SQLException ignored) {
            }
        } else {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                try {
                    Connection connection = getConnection();
                    PreparedStatement save = connection.prepareStatement(SAVE_PD);
                    save.setString(1, plugin.toStringCTWPlayer(ipd));
                    save.setInt(2, ipd.getKills()+ipd.getBowKills());
                    save.setInt(3, ipd.getWins());
                    save.setInt(4, ipd.getWoolCaptured());
                    save.setDouble(5, ipd.getBounty());
                    save.setInt(6, ipd.getDefenses());
                    save.setInt(7, ipd.getDeaths());
                    save.setInt(8, ipd.getPlayed());
                    save.setInt(9, ipd.getRankedElo());
                    save.setInt(10, ipd.getRankedWins());
                    save.setInt(11, ipd.getRankedLosses());
                    save.setInt(12, ipd.getRankedPlayed());
                save.setDouble(13, ipd.getDamageDealt());
                save.setInt(14, ipd.getArrowShots());
                save.setString(15, uuid.toString());
                    save.execute();
                    close(connection, save, null);
                } catch (SQLException ignored) {
                }
            });
        }
    }

    @Override
    public void savePlayerUpdate(UUID uuid, boolean sync) {

        CTWPlayer ipd = players.get(uuid);
        if (ipd == null) return;
        if (sync) {
            try {
                Connection connection = getConnection();
                PreparedStatement save = connection.prepareStatement(SAVE_PD);
                save.setString(1, plugin.toStringCTWPlayer(ipd));
                save.setInt(2, ipd.getKills()+ipd.getBowKills());
                save.setInt(3, ipd.getWins());
                save.setInt(4, ipd.getWoolCaptured());
                save.setDouble(5, ipd.getBounty());
                save.setInt(6, ipd.getDefenses());
                save.setInt(7, ipd.getDeaths());
                save.setInt(8, ipd.getPlayed());
                save.setInt(9, ipd.getRankedElo());
                save.setInt(10, ipd.getRankedWins());
                save.setInt(11, ipd.getRankedLosses());
                save.setInt(12, ipd.getRankedPlayed());
                save.setDouble(13, ipd.getDamageDealt());
                save.setInt(14, ipd.getArrowShots());
                save.setString(15, uuid.toString());
                save.execute();
                close(connection, save, null);
            } catch (SQLException ignored) {
            }
        } else {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                try {
                    Connection connection = getConnection();
                    PreparedStatement save = connection.prepareStatement(SAVE_PD);
                    save.setString(1, plugin.toStringCTWPlayer(ipd));
                    save.setInt(2, ipd.getKills()+ipd.getBowKills());
                    save.setInt(3, ipd.getWins());
                    save.setInt(4, ipd.getWoolCaptured());
                    save.setDouble(5, ipd.getBounty());
                    save.setInt(6, ipd.getDefenses());
                    save.setInt(7, ipd.getDeaths());
                    save.setInt(8, ipd.getPlayed());
                    save.setInt(9, ipd.getRankedElo());
                    save.setInt(10, ipd.getRankedWins());
                    save.setInt(11, ipd.getRankedLosses());
                    save.setInt(12, ipd.getRankedPlayed());
                save.setDouble(13, ipd.getDamageDealt());
                save.setInt(14, ipd.getArrowShots());
                save.setString(15, uuid.toString());
                    save.execute();
                    close(connection, save, null);
                } catch (SQLException ignored) {
                }
            });
        }
    }

    @Override
    public void close() {
        if (enabled) {
            hikari.close();
        } else {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
        }
    }

    @Override
    public HashMap<UUID, CTWPlayer> getPlayers() {
        return players;
    }

    private void loadPlayerData(UUID p, CTWPlayer pd) {
        CTWPlayer now = new PlayerCTW();
        now.setBowKillDistance(pd.getBowKillDistance());
        now.setMaxBowDistance(pd.getMaxBowDistance());
        now.setBowKills(pd.getBowKills());
        now.setBowKillDistance(pd.getBowKillDistance());
        now.setShopkeepers(pd.getShopkeepers());
        now.setBounty(pd.getBounty());
        now.setWoolCaptured(pd.getWoolCaptured());
        now.setXp(pd.getXp());
        now.setLevel(pd.getLevel());
        now.setPlaced(pd.getPlaced());
        now.setBroken(pd.getBroken());
        now.setPlayed(pd.getPlayed());
        now.setWalked(pd.getWalked());
        now.setsShots(pd.getsShots());
        now.setShots(pd.getShots());
        now.setWins(pd.getWins());
        now.setDeaths(pd.getDeaths());
        now.setDefenses(pd.getDefenses());
        now.setShopKeeper(pd.getShopKeeper());
        now.setKillEffect(pd.getKillEffect());
        now.setKillSound(pd.getKillSound());
        now.setTaunt(pd.getTaunt());
        now.setTrail(pd.getTrail());
        now.setWinDance(pd.getWinDance());
        now.setAssists(pd.getAssists());
        now.setWinEffect(pd.getWinEffect());
        now.setCoins(pd.getCoins());
        now.setKill5(pd.getKill5());
        now.setKill25(pd.getKill25());
        now.setKill50(pd.getKill50());
        now.setKilleffects(pd.getKilleffects());
        now.setKills(pd.getKills());
        now.setKillsounds(pd.getKillsounds());
        now.setParting(pd.getParting());
        now.setTaunts(pd.getTaunts());
        now.setTrails(pd.getTrails());
        now.setWindances(pd.getWindances());
        now.setWineffects(pd.getWineffects());
        now.setRankedElo(pd.getRankedElo());
        now.setRankedWins(pd.getRankedWins());
        now.setRankedLosses(pd.getRankedLosses());
        now.setRankedPlayed(pd.getRankedPlayed());
        players.put(p, now);

    }

    private void loadPlayerData(Player p, CTWPlayer pd) {
        loadPlayerData(p.getUniqueId(), pd);
    }

    private void createTable() {
        try {
            Connection connection = getConnection();
            Statement st = connection.createStatement();
            st.executeUpdate(CREATE_PD_DB);
            st.executeUpdate(CREATE_MULTIPLIER);
            st.executeUpdate(CREATE_MATCH_DB);
            st.executeUpdate(CREATE_MATCH_STATS_DB);
            st.executeUpdate(CREATE_DISCORD_LINKS);
            try { st.executeUpdate("ALTER TABLE UltraCTW_MATCHES ADD COLUMN Season VARCHAR(16) DEFAULT 'S1'"); } catch (SQLException ignored) {}
            try { st.executeUpdate("ALTER TABLE UltraCTW_MATCHES ADD COLUMN Reverted BOOLEAN DEFAULT FALSE"); } catch (SQLException ignored) {}
            try { st.executeUpdate("ALTER TABLE UltraCTW_MATCHES ADD COLUMN TeamSize INT NULL"); } catch (SQLException ignored) {}
            try { st.executeUpdate("ALTER TABLE UltraCTW_PD ADD COLUMN RankedElo INT DEFAULT 1000"); } catch (SQLException ignored) {}
            try { st.executeUpdate("ALTER TABLE UltraCTW_PD ADD COLUMN RankedWins INT DEFAULT 0"); } catch (SQLException ignored) {}
            try { st.executeUpdate("ALTER TABLE UltraCTW_PD ADD COLUMN RankedLosses INT DEFAULT 0"); } catch (SQLException ignored) {}
            try { st.executeUpdate("ALTER TABLE UltraCTW_PD ADD COLUMN RankedPlayed INT DEFAULT 0"); } catch (SQLException ignored) {}
            try { st.executeUpdate("ALTER TABLE UltraCTW_PD ADD COLUMN DamageDealt DOUBLE DEFAULT 0"); } catch (SQLException ignored) {}
            try { st.executeUpdate("ALTER TABLE UltraCTW_PD ADD COLUMN ArrowShots INT DEFAULT 0"); } catch (SQLException ignored) {}
            try { st.executeUpdate("ALTER TABLE UltraCTW_MATCH_STATS ADD COLUMN EloDelta INT NULL"); } catch (SQLException ignored) {}
            plugin.sendLogMessage("§eThe §aUltraCTW_PD§e table has been created.");
            plugin.sendLogMessage("§eThe §aMultipliers§e table has been created.");
            plugin.sendLogMessage("§eThe §aUltraCTW_MATCH§e table has been created.");
            plugin.sendLogMessage("§eThe §aMatchStats§e table has been created.");
            close(connection, st, null);
        } catch (SQLException e) {
            plugin.sendLogMessage("§cThe tables could not be created.");
        }
    }

    private void close(Connection connection, Statement statement, ResultSet resultSet) {
        try {
            if (connection != null && enabled) {
                connection.close();
            }
            if (statement != null) {
                statement.close();
            }
            if (resultSet != null) {
                resultSet.close();
            }
        } catch (SQLException throwables) {
            throwables.printStackTrace();
        }
    }

    public Connection getConnection() throws SQLException {
        if (enabled) {
            return hikari.getConnection();
        }
        return connection;
    }

    @Override
    public CTWPlayer getCTWPlayer(Player p) {
        return players.get(p.getUniqueId());
    }

    @Override
    public String getDiscordLink(UUID uuid) {
        try {
            Connection connection = getConnection();
            PreparedStatement ps = connection.prepareStatement("SELECT DiscordID FROM UltraCTW_DiscordLinks WHERE UUID=?");
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            String id = null;
            if (rs.next()) id = rs.getString("DiscordID");
            close(connection, ps, rs);
            return id;
        } catch (SQLException ignored) {
        }
        return null;
    }

    @Override
    public UUID getUUIDByDiscordLink(String discordId) {
        try {
            Connection connection = getConnection();
            PreparedStatement ps = connection.prepareStatement("SELECT UUID FROM UltraCTW_DiscordLinks WHERE DiscordID=?");
            ps.setString(1, discordId);
            ResultSet rs = ps.executeQuery();
            UUID uuid = null;
            if (rs.next()) {
                try { uuid = UUID.fromString(rs.getString("UUID")); } catch (Exception ignored) {}
            }
            close(connection, ps, rs);
            return uuid;
        } catch (SQLException ignored) {
        }
        return null;
    }

    @Override
    public void setDiscordLink(UUID uuid, String discordId) {
        try {
            Connection connection = getConnection();
            PreparedStatement up = connection.prepareStatement("UPDATE UltraCTW_DiscordLinks SET DiscordID=? WHERE UUID=?");
            up.setString(1, discordId);
            up.setString(2, uuid.toString());
            int changed = up.executeUpdate();
            close(null, up, null);
            if (changed == 0) {
                PreparedStatement ins = connection.prepareStatement("INSERT INTO UltraCTW_DiscordLinks (UUID, DiscordID) VALUES (?, ?)");
                ins.setString(1, uuid.toString());
                ins.setString(2, discordId);
                ins.executeUpdate();
                close(null, ins, null);
            }
            close(connection, null, null);
        } catch (SQLException ignored) {
        }
    }

}