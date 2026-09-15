package io.github.Leonardo0013YT.UltraCTW.cosmetics.kits;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.team.Team;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;

@Getter
public class Kit {

    private final HashMap<Integer, KitLevel> levels = new HashMap<>();
    private final int id, slot, page;
    private final String name, permission;
    private final boolean flag;

    public Kit(UltraCTW plugin, String path) {
        System.out.println("Cargando Kit: " + path);

        this.id = plugin.getKits().getInt(path + ".id");
        this.slot = plugin.getKits().getInt(path + ".slot");
        this.page = plugin.getKits().getInt(path + ".page");
        this.name = plugin.getKits().getConfig().getString(path + ".name", "Nombre por defecto");
        this.flag = plugin.getKits().getBooleanOrDefault(path + ".flag", false);
        this.permission = plugin.getKits().getConfig().getString(path + ".permission", "");

        System.out.println("Nombre: " + name);
        System.out.println("Permission: " + permission);

        if (plugin.getKits().getConfig().getConfigurationSection(path + ".levels") != null) {
            for (String s : plugin.getKits().getConfig().getConfigurationSection(path + ".levels").getKeys(false)) {
                String lpa = path + ".levels." + s;
                levels.put(plugin.getKits().getInt(lpa + ".level"), new KitLevel(plugin, this, lpa, id));
            }
        } else {
            System.out.println("Advertencia: No se encontraron niveles para el kit en " + path);
        }

        plugin.getKm().setLastPage(page);
    }

    public void giveKit(Player p, int level, Team team) {
        if (levels.containsKey(level)) {
            levels.get(level).giveKitLevel(p, team);
        }
    }

    public KitLevel getKitLevelByItem(Player p, ItemStack item) {
        for (KitLevel l : getLevels().values()) {
            if (l.getIcon(p).getItemMeta().getDisplayName().equals(item.getItemMeta().getDisplayName())) {
                return l;
            }
        }
        return null;
    }
}