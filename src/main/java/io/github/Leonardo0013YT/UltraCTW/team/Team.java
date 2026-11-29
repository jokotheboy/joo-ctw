package io.github.Leonardo0013YT.UltraCTW.team;

import com.gmail.filoghost.holographicdisplays.api.Hologram;
import com.gmail.filoghost.holographicdisplays.api.HologramsAPI;
import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.interfaces.Game;
import io.github.Leonardo0013YT.UltraCTW.objects.Squared;
import io.github.Leonardo0013YT.UltraCTW.utils.NBTEditor;
import io.github.Leonardo0013YT.UltraCTW.utils.Utils;
import io.github.Leonardo0013YT.UltraCTW.xseries.XSound;
import lombok.Getter;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.util.Vector;

import java.util.*;

@Getter
public class Team {

    private final Collection<Player> members = new ArrayList<>();
    private final ArrayList<ChatColor> colors = new ArrayList<>();
    private final Map<Location, ChatColor> wools = new HashMap<>();
    private final Map<Location, ChatColor> spawners = new HashMap<>();
    private final Map<ChatColor, Location> woolsLoc = new HashMap<>();
    private final Map<ChatColor, List<Item>> dropped = new HashMap<>();
    private final Map<ChatColor, ArrayList<UUID>> inProgress = new HashMap<>();
    private final ArrayList<ChatColor> captured = new ArrayList<>();
    private final ArrayList<Squared> squareds = new ArrayList<>();

    private final Map<ChatColor, Integer> woolSpawnIndex = new HashMap<>();
    private final Map<Location, Hologram> holograms = new HashMap<>();

    private static final int MAX_WOOL = 20;
    private static final int TOTAL_POSITIONS = 20;

    private final UltraCTW plugin;
    private final Game game;
    private final ChatColor color;
    private final int id;
    private final int kills;
    private final Location spawn;

    private String name;

    private final String prefix;
    private final String particles;

    public Team(UltraCTW plugin, Game game, String path, int id) {
        this.plugin = plugin;
        this.game = game;
        this.id = id;
        this.kills = 0;

        this.spawn = Utils.getStringLocation(
                plugin.getArenas().get(path + ".spawn")
        );

        this.color = ChatColor.valueOf(
                plugin.getArenas().get(path + ".color")
        );

        this.name = plugin.getLang().get(
                "teams." + color.name().toLowerCase()
        );

        this.prefix = plugin.getLang().get(
                "prefix." + color.name().toLowerCase()
        );

        this.particles = plugin.getLang().get(
                "particles." + color.name().toLowerCase()
        );

        for (String c : plugin.getArenas()
                .getConfig()
                .getConfigurationSection(path + ".spawners")
                .getKeys(false)) {

            String nowPath = path + ".spawners." + c;

            Location spawnerLocation = Utils.getStringLocation(
                    plugin.getArenas().get(nowPath + ".loc")
            );

            ChatColor spawnerColor = ChatColor.valueOf(
                    plugin.getArenas().get(nowPath + ".color")
            );

            spawners.put(
                    spawnerLocation,
                    spawnerColor
            );
        }

        for (String c : plugin.getArenas()
                .getConfig()
                .getConfigurationSection(path + ".wools")
                .getKeys(false)) {

            String nowPath = path + ".wools." + c;

            Location woolLocation = Utils.getStringLocation(
                    plugin.getArenas().get(nowPath + ".loc")
            );

            ChatColor woolColor = ChatColor.valueOf(
                    plugin.getArenas().get(nowPath + ".color")
            );

            wools.put(
                    woolLocation,
                    woolColor
            );

            woolsLoc.put(
                    woolColor,
                    woolLocation
            );
        }

        colors.addAll(wools.values());

        colors.forEach(c ->
                inProgress.put(
                        c,
                        new ArrayList<>()
                )
        );

        if (!plugin.getArenas().isSet(path + ".squareds")) {
            return;
        }

        for (String c : plugin.getArenas()
                .getConfig()
                .getConfigurationSection(path + ".squareds")
                .getKeys(false)) {

            String nowPath = path + ".squareds." + c;

            squareds.add(
                    new Squared(
                            Utils.getStringLocation(
                                    plugin.getArenas().get(nowPath + ".min")
                            ),
                            Utils.getStringLocation(
                                    plugin.getArenas().get(nowPath + ".max")
                            ),
                            true,
                            true
                    )
            );
        }
    }

    public boolean isNearby(Location loc) {

        if (!loc.getWorld().equals(spawn.getWorld())) {
            return false;
        }

        for (Location s : spawners.keySet()) {

            if (s.distance(loc) < 3) {
                return true;
            }
        }

        return false;
    }

    public void updateWorld(World w) {

        wools.keySet().forEach(o ->
                o.setWorld(w)
        );

        spawners.keySet().forEach(o ->
                o.setWorld(w)
        );

        spawn.setWorld(w);

        for (Squared s : squareds) {
            s.getMax().setWorld(w);
            s.getMin().setWorld(w);
        }
    }

    public void updateSpawner() {

        for (Map.Entry<Location, ChatColor> entry : spawners.entrySet()) {

            Location spawner = entry.getKey();
            ChatColor color = entry.getValue();

            World world = spawner.getWorld();

            if (world == null) {
                continue;
            }

            // Crear holograma si todavía no existe
            if (!holograms.containsKey(spawner)) {
                createSpawnerHologram(spawner, color);
            }

            /*
             * Entidades de lana generadas por este spawner/color.
             */
            List<Item> items = dropped.computeIfAbsent(
                    color,
                    key -> new ArrayList<>()
            );

            /*
             * Eliminar referencias a entidades que ya no existen.
             *
             * Esto también elimina entidades que desaparecieron
             * porque Minecraft las fusionó con otra lana.
             */
            Iterator<Item> iterator = items.iterator();

            while (iterator.hasNext()) {

                Item item = iterator.next();

                if (item == null || item.isDead()) {
                    iterator.remove();
                }
            }

            /*
             * IMPORTANTE:
             *
             * NO usamos items.size().
             *
             * Minecraft puede fusionar varias entidades Item.
             *
             * Por ejemplo:
             *
             * 1 entidad = 8 lanas
             * 1 entidad = 5 lanas
             * 1 entidad = 7 lanas
             *
             * items.size() sería 3,
             * pero realmente existen 20 lanas.
             */
            int currentWools = 0;

            for (Item item : items) {

                if (item == null || item.isDead()) {
                    continue;
                }

                ItemStack stack = item.getItemStack();

                if (stack == null) {
                    continue;
                }

                currentWools += stack.getAmount();

                // Ya sabemos que llegamos al límite.
                if (currentWools >= MAX_WOOL) {
                    break;
                }
            }

            /*
             * Ya existen 20 lanas físicas.
             */
            if (currentWools >= MAX_WOOL) {
                continue;
            }

            /*
             * Generar únicamente las que faltan.
             *
             * 20 -> 0
             * 19 -> 1
             * 18 -> 2
             * 15 -> 2
             */
            int amountToGenerate = Math.min(
                    2,
                    MAX_WOOL - currentWools
            );

            int index = woolSpawnIndex.getOrDefault(
                    color,
                    0
            );

            final double radius = 0.90;
            final double height = 1.15;

            for (int i = 0; i < amountToGenerate; i++) {

                int position =
                        (index + i) % TOTAL_POSITIONS;

                double angle =
                        (2.0 * Math.PI * position)
                                / TOTAL_POSITIONS;

                double x =
                        Math.cos(angle) * radius;

                double z =
                        Math.sin(angle) * radius;

                Location spawnLocation =
                        spawner.clone().add(
                                x,
                                height,
                                z
                        );

                /*
                 * Crear lana.
                 */
                ItemStack wool = NBTEditor.set(
                        Utils.getXMaterialByColor(color).parseItem(),
                        color.name(),
                        "TEAM",
                        "WOOL",
                        "CAPTURE"
                );

                if (wool == null) {
                    continue;
                }

                /*
                 * MUY IMPORTANTE:
                 * cada nueva entidad empieza con exactamente 1 lana.
                 */
                wool.setAmount(1);

                Item item = world.dropItem(
                        spawnLocation,
                        wool
                );

                item.setVelocity(
                        new Vector(0, 0, 0)
                );

                item.setMetadata(
                        "DROPPED",
                        new FixedMetadataValue(
                                UltraCTW.get(),
                                color.name()
                        )
                );

                /*
                 * Guardar referencia.
                 */
                items.add(item);
            }

            /*
             * Continuar con las siguientes posiciones
             * del círculo.
             */
            woolSpawnIndex.put(
                    color,
                    (index + amountToGenerate)
                            % TOTAL_POSITIONS
            );
        }
    }


    public void createSpawnerHologram(
            Location l,
            ChatColor woolColor
    ) {

        if (l == null || l.getWorld() == null) {
            return;
        }

        Hologram existing = holograms.get(l);

        if (existing != null) {

            if (!existing.isDeleted()) {
                return;
            }

            holograms.remove(l);
        }

        Location hologramLocation =
                l.clone().add(
                        0,
                        0.5,
                        0
                );

        Hologram hologram =
                HologramsAPI.createHologram(
                        plugin,
                        hologramLocation
                );

        hologram.appendTextLine(ChatColor.YELLOW + "Bring the " + woolColor+ getWoolColorName(woolColor) + ChatColor.YELLOW +" Wool");

        hologram.appendTextLine(ChatColor.YELLOW + "to your base!");
        holograms.put(
                l,
                hologram
        );
    }

    public void removeSpawnerHolograms() {

        for (Hologram hologram :
                holograms.values()) {

            if (hologram != null &&
                    !hologram.isDeleted()) {

                hologram.delete();
            }
        }

        holograms.clear();
    }

    private String getWoolColorName(
            ChatColor color
    ) {

        switch (color) {

            case RED:
            case DARK_RED:
                return "Red";

            case BLUE:
            case DARK_BLUE:
                return "Blue";

            case GREEN:
            case DARK_GREEN:
                return "Green";

            case YELLOW:
            case GOLD:
                return "Yellow";

            case AQUA:
                return "Aqua";

            case DARK_AQUA:
                return "Cyan";

            case LIGHT_PURPLE:
                return "Pink";

            case DARK_PURPLE:
                return "Purple";

            case WHITE:
                return "White";

            case BLACK:
                return "Black";

            case GRAY:
                return "Gray";

            case DARK_GRAY:
                return "Dark Gray";

            default:
                return color
                        .name()
                        .replace("_", " ");
        }
    }

    public boolean checkWools() {

        boolean all = true;

        for (ChatColor c : colors) {

            all = captured.contains(c);

            if (!all) {
                break;
            }
        }

        return all;
    }

    public boolean isInProgress(
            ChatColor c
    ) {

        return !inProgress
                .get(c)
                .isEmpty();
    }

    public boolean isCaptured(
            ChatColor c
    ) {

        return captured.contains(c);
    }

    public void playSound(
            XSound sound,
            float v1,
            float v2
    ) {

        members.forEach(m ->
                m.playSound(
                        m.getLocation(),
                        sound.parseSound(),
                        v1,
                        v2
                )
        );
    }

    public void sendTitle(
            String title,
            String subtitle,
            int in,
            int stay,
            int out
    ) {

        plugin.getVc()
                .getReflection()
                .sendTitle(
                        title,
                        subtitle,
                        in,
                        stay,
                        out,
                        members
                );
    }

    public void sendMessage(
            String msg
    ) {

        members.forEach(m ->
                m.sendMessage(msg)
        );
    }

    public void reset() {

        members.clear();
        inProgress.clear();
        captured.clear();

        for (List<Item> items :
                dropped.values()) {

            for (Item item : items) {

                if (item != null &&
                        item.isValid()) {

                    item.remove();
                }
            }
        }

        dropped.clear();
        woolSpawnIndex.clear();

        removeSpawnerHolograms();

        colors.forEach(c ->
                inProgress.put(
                        c,
                        new ArrayList<>()
                )
        );
    }

    public void addMember(
            Player p
    ) {

        if (!members.contains(p)) {
            members.add(p);
        }
    }

    public void removeMember(
            Player p
    ) {

        members.remove(p);
    }

    public int getTeamSize() {
        return members.size();
    }

    public int getId() {
        return this.id;
    }

    public Collection<Player> getMembers() {
        return this.members;
    }

    public Squared getPlayerSquared(
            Location loc
    ) {

        for (Squared s : squareds) {

            if (s.isInCuboid(loc)) {
                return s;
            }
        }

        return null;
    }

    @Override
    public boolean equals(
            Object o
    ) {

        if (this == o) {
            return true;
        }

        if (o == null ||
                getClass() != o.getClass()) {

            return false;
        }

        Team team = (Team) o;

        return id == team.id &&
                kills == team.kills &&
                color == team.color;
    }

    public ChatColor getColor() {
        return this.color;
    }

    public String getPrefix() {
        return this.prefix;
    }

    public Location getSpawn() {
        return this.spawn;
    }

    public Map<Location, ChatColor> getWools() {
        return this.wools;
    }

    public Map<ChatColor, Location> getWoolsLoc() {
        return this.woolsLoc;
    }

    public String getName() {
        return this.name;
    }

    public void setName(
            String name,
            ChatColor color
    ) {

        this.name =
                color + name;
    }

    public Collection<ChatColor> getCaptured() {
        return this.captured;
    }

    public Map<ChatColor, ArrayList<UUID>> getInProgress() {
        return this.inProgress;
    }

    public ArrayList<ChatColor> getColors() {
        return this.colors;
    }

    public Map<ChatColor, List<Item>> getDropped() {
        return this.dropped;
    }

    public String getParticles() {
        return this.particles;
    }
}