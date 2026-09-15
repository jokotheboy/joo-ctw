package io.github.Leonardo0013YT.UltraCTW.game;

import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

public class GameWin {

    private String winner = "";
    private Team teamWin;
    private TreeMap<String, Integer> sorted_map;
    //adddddddddddddddddddddd
    private TreeMap<String, Integer> sorted_map_def;
    //adddddddddddddddddddddd
    private Game game;

    public GameWin(Game game) {
        this.game = game;
        HashMap<String, Integer> map = new HashMap<>();
        ValueComparator bvc = new ValueComparator(map);

        HashMap<String, Integer> map2 = new HashMap<>();
        ValueComparator bvc2 = new ValueComparator(map2);

        sorted_map = new TreeMap<>(bvc);
        for (GamePlayer gp : game.getGamePlayer().values()) {
            map.put(gp.getP().getName(), gp.getKills());
        }
        sorted_map.putAll(map);

//adddddddddddddddddddddd
        sorted_map_def = new TreeMap<>(bvc2);
        for (GamePlayer gp : game.getGamePlayer().values()) {
            map2.put(gp.getP().getName(), gp.getDefenses());
        }
        sorted_map_def.putAll(map2);
        //adddddddddddddddddddddd
    }

    public String getWinner() {
        if (!winner.equals("")) {
            return winner;
        }
        if (teamWin == null) {
            return winner = "No present";
        }
        return winner = teamWin.getName();
    }

    public Team getTeamWin() {
        return teamWin;
    }

    public void setTeamWin(Team teamWin) {
        this.teamWin = teamWin;
    }

    public List<String> getTop() {
        List<String> tops = new ArrayList<>(Arrays.asList("none:0:RESET", "none:0:RESET", "none:0:RESET"));
        int top = 0;
        for (String key : sorted_map.keySet()) {
            String color = "RESET";
            Player on = Bukkit.getPlayer(key);
            if (on != null && game.getPlayers().contains(on)) {
                Team team = game.getTeamPlayer(on);
                if (team == null) continue;
                color = team.getColor().name();
            }
            tops.set(top, key + ":" + sorted_map.ceilingEntry(key).getValue() + ":" + color);
            top++;
            if (top >= 3) {
                break;
            }
        }
        return tops;
    }
//adddddddddddddddddddddd
    public List<String> getTopDef() {
        List<String> tops = new ArrayList<>(Arrays.asList("none:0:RESET", "none:0:RESET", "none:0:RESET"));
        int top = 0;
        for (String key : sorted_map_def.keySet()) {
            String color = "RESET";
            Player on = Bukkit.getPlayer(key);
            if (on != null && game.getPlayers().contains(on)) {
                Team team = game.getTeamPlayer(on);
                if (team == null) continue;
                color = team.getColor().name();
            }
            tops.set(top, key + ":" + sorted_map_def.ceilingEntry(key).getValue() + ":" + color);
            top++;
            if (top >= 3) {
                break;
            }
        }
        return tops;
    }
    //adddddddddddddddddddddd
    static class ValueComparator implements Comparator<String> {

        Map<String, Integer> base;

        public ValueComparator(Map<String, Integer> base) {
            this.base = base;
        }

        public int compare(String a, String b) {
            if (base.get(a) >= base.get(b)) {
                return -1;
            } else {
                return 1;
            }
        }
    }

}