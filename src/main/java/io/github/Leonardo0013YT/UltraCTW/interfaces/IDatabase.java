package io.github.Leonardo0013YT.UltraCTW.interfaces;

import io.github.Leonardo0013YT.UltraCTW.matchstats.MatchStat;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public interface IDatabase {

    void loadMultipliers(Request request);

    void createMultiplier(String type, String name, double amount, long ending, Request request);

    boolean removeMultiplier(int id);

    void loadTopCaptured();

    void loadTopKills();

    void loadTopWins();

    void loadTopBounty();

    void loadTopElo();

    boolean revertRankedMatch(int matchId);

    boolean unrevertRankedMatch(int matchId);

    java.util.List<String> getRecentMatches(int limit);

    java.util.List<String> getTopRankedElo(int limit);

    void createPlayer(UUID uuid, String name, CTWPlayer ctw);
    void insertMatchStatsBatch(List<MatchStat> stats);
    int createMatch(String map, String team1, String team2, String winner, long duration, String mode, String season, Integer teamSize);
    void loadPlayer(Player p);

    void savePlayer(UUID uuid, boolean sync);

    void savePlayerUpdate(UUID uuid, boolean sync);

    void close();

    HashMap<UUID, CTWPlayer> getPlayers();

    CTWPlayer getCTWPlayer(Player p);

    String getDiscordLink(UUID uuid);
    UUID getUUIDByDiscordLink(String discordId);
    void setDiscordLink(UUID uuid, String discordId);
}