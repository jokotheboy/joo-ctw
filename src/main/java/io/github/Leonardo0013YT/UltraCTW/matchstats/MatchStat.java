package io.github.Leonardo0013YT.UltraCTW.matchstats;

public class MatchStat {

    private int matchId;
    private String uuid;
    private String name;
    private String team;

    private int kills;
    private int deaths;
    private int captured;
    private int defenses;

    private Double damageDealt;
    private Integer arrowShots;
    private Integer eloDelta;

    private boolean winner;

    public MatchStat(int matchId, String uuid, String name, String team,
                     int kills, int deaths, int captured, int defenses,
                     Double damageDealt, Integer arrowShots, Integer eloDelta, boolean winner) {
        this.matchId = matchId;
        this.uuid = uuid;
        this.name = name;
        this.team = team;
        this.kills = kills;
        this.deaths = deaths;
        this.captured = captured;
        this.defenses = defenses;
        this.damageDealt = damageDealt;
        this.arrowShots = arrowShots;
        this.eloDelta = eloDelta;
        this.winner = winner;
    }

    public int getMatchId() { return matchId; }
    public String getUuid() { return uuid; }
    public String getName() { return name; }
    public String getTeam() { return team; }
    public int getKills() { return kills; }
    public int getDeaths() { return deaths; }
    public int getCaptured() { return captured; }
    public int getDefenses() { return defenses; }
    public Double getDamageDealt() { return damageDealt; }
    public Integer getArrowShots() { return arrowShots; }
    public Integer getEloDelta() { return eloDelta; }
    public boolean isWinner() { return winner; }
}
