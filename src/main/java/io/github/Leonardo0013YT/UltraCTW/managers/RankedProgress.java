package io.github.Leonardo0013YT.UltraCTW.managers;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.inventories.RankedPassMenu;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

public final class RankedProgress {

    public enum Action {
        KILL(2, "kill", 10), DEFENSE(2, "defense", 10), CAPTURE(5, "capture", 25),
        PLAYED(0, "played", 40), WIN(10, "win", 60);

        private final int coins;
        private final String key;
        private final int xp;

        Action(int coins, String key, int xp) {
            this.coins = coins;
            this.key = key;
            this.xp = xp;
        }
    }

    private final UltraCTW plugin;
    private final RankedManager ranked;
    private final File settingsFile;
    private final Path directory;
    private YamlConfiguration settings;
    private ConfigurationSection coinRewards;

    RankedProgress(UltraCTW plugin, RankedManager ranked) {
        this.plugin = plugin;
        this.ranked = ranked;
        settingsFile = new File(plugin.getDataFolder(), "ranked_pass.yml");
        directory = plugin.getDataFolder().toPath().resolve("ranked-progress");
        if (!settingsFile.exists()) plugin.saveResource("ranked_pass.yml", false);
        reload();
    }

    public void reload() {
        settings = YamlConfiguration.loadConfiguration(settingsFile);
        coinRewards = ranked.getConfig().getConfigurationSection("economy.coins");
    }

    // All operations run on the Bukkit server thread.
    private YamlConfiguration load(UUID id) throws IOException, InvalidConfigurationException {
        File file = directory.resolve(id + ".yml").toFile();
        YamlConfiguration data = new YamlConfiguration();
        if (file.exists()) data.load(file);
        return data;
    }

    private void save(UUID id, YamlConfiguration data) throws IOException {
        Files.createDirectories(directory);
        Path temp = Files.createTempFile(directory, id + "-", ".tmp");
        try {
            data.save(temp.toFile());
            Files.move(temp, directory.resolve(id + ".yml"), StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private String seasonPath(String season) {
        return "seasons." + season + ".";
    }

    private long coins(YamlConfiguration data) {
        return Math.max(0, data.getLong("coins"));
    }

    private int multiplier(YamlConfiguration data, long now) {
        long expiresAt = data.getLong("multiplier-expires-at");
        return expiresAt > 0 && now >= expiresAt ? 1 : Math.max(1, data.getInt("multiplier", 1));
    }

    private long xpPerLevel() {
        return Math.max(1, settings.getLong("xp-per-level", 100));
    }

    private int maxLevel() {
        return Math.max(1, settings.getInt("max-level", 50));
    }

    private long level(YamlConfiguration data, String season) {
        return Math.min(maxLevel(), Math.max(0, data.getLong(seasonPath(season) + "xp")) / xpPerLevel());
    }

    void award(Player player, String season, Action... actions) {
        UUID id = player.getUniqueId();
        try {
            YamlConfiguration data = load(id);
            long earnedCoins = 0;
            long earnedXp = 0;
            for (Action action : actions) {
                long reward = coinRewards == null ? action.coins : coinRewards.getLong(action.key, action.coins);
                earnedCoins = Math.addExact(earnedCoins, Math.max(0, reward));
                earnedXp += Math.max(0, settings.getInt("xp." + action.key, action.xp));
            }
            earnedCoins = Math.multiplyExact(earnedCoins, multiplier(data, System.currentTimeMillis()));
            String xpPath = seasonPath(season) + "xp";
            data.set("coins", Math.addExact(coins(data), earnedCoins));
            data.set(xpPath, Math.addExact(data.getLong(xpPath), earnedXp));
            save(id, data);
            player.sendMessage(ChatColor.GOLD + "[Ranked] +" + earnedCoins + " coins"
                    + ChatColor.AQUA + " · +" + earnedXp + " XP del pase");
        } catch (IOException | InvalidConfigurationException | ArithmeticException error) {
            report(player, error);
        }
    }

    public void showBalance(Player player) {
        try {
            YamlConfiguration data = load(player.getUniqueId());
            int multiplier = multiplier(data, System.currentTimeMillis());
            long expiry = data.getLong("multiplier-expires-at");
            String expiryText = multiplier > 1 && expiry > 0 ? " · vence " + Instant.ofEpochMilli(expiry) : "";
            player.sendMessage(ChatColor.GOLD + "Coins ranked " + coins(data)
                    + ChatColor.GRAY + " (multiplicador x" + multiplier + expiryText + ")");
        } catch (IOException | InvalidConfigurationException error) {
            report(player, error);
        }
    }

    public boolean setMultiplier(Player player, int value, long expiresAt) {
        try {
            YamlConfiguration data = load(player.getUniqueId());
            data.set("multiplier", value);
            data.set("multiplier-expires-at", value > 1 && expiresAt > 0 ? expiresAt : null);
            save(player.getUniqueId(), data);
            return true;
        } catch (IOException | InvalidConfigurationException error) {
            report(player, error);
            return false;
        }
    }

    public List<String> ownedBoxes(Player player) {
        try {
            return load(player.getUniqueId()).getStringList("boxes");
        } catch (IOException | InvalidConfigurationException error) {
            report(player, error);
            return Collections.emptyList();
        }
    }

    public boolean buy(Player player, String box) {
        ConfigurationSection definition = ranked.getBoxDefinition(box);
        long price = definition == null ? 0 : definition.getLong("price");
        if (definition == null || !ranked.canBuyBox(definition)) {
            player.sendMessage(ChatColor.RED + "Esta caja no está a la venta.");
            return false;
        }
        UUID id = player.getUniqueId();
        try {
            YamlConfiguration data = load(id);
            List<String> boxes = data.getStringList("boxes");
            if (ranked.canUseBox(player, definition, boxes)) {
                player.sendMessage(ChatColor.YELLOW + "Ya tienes acceso a esta caja.");
                return false;
            }
            if (coins(data) < price) {
                player.sendMessage(ChatColor.RED + "Necesitas " + price + " coins ranked para comprar esta caja.");
                return false;
            }
            boxes.add(box);
            data.set("boxes", boxes);
            data.set("coins", coins(data) - price);
            save(id, data);
            player.sendMessage(ChatColor.GREEN + "Caja comprada por " + price + " coins ranked.");
            return true;
        } catch (IOException | InvalidConfigurationException error) {
            report(player, error);
            return false;
        }
    }

    public void openPass(Player player) {
        openPass(player, -1);
    }

    public void openPass(Player player, int requestedPage) {
        String season = ranked.getSeason();
        try {
            YamlConfiguration data = load(player.getUniqueId());
            long xp = Math.max(0, data.getLong(seasonPath(season) + "xp"));
            long currentLevel = level(data, season);
            int maximum = maxLevel();
            int page = requestedPage < 0
                    ? (int) (Math.min(currentLevel, maximum - 1L) / RankedPassMenu.LEVELS_PER_PAGE)
                    : Math.min(requestedPage, RankedPassMenu.lastPage(maximum));
            RankedPassMenu menu = new RankedPassMenu(season, page, maximum, currentLevel,
                    xp % xpPerLevel(), xpPerLevel());
            List<Integer> claimed = data.getIntegerList(seasonPath(season) + "claimed");
            ConfigurationSection definitions = ranked.getRankedBoxesConfig().getConfigurationSection("definitions");
            int first = page * RankedPassMenu.LEVELS_PER_PAGE + 1;
            int count = Math.min(RankedPassMenu.LEVELS_PER_PAGE, maximum - first + 1);
            for (int offset = 0; offset < count; offset++) {
                int required = first + offset;
                ConfigurationSection reward = settings.getConfigurationSection("rewards." + required);
                menu.addLevel(required, rewardDescription(reward, definitions),
                        currentLevel >= required, claimed.contains(required));
            }
            player.openInventory(menu.getInventory());
        } catch (IOException | InvalidConfigurationException error) {
            report(player, error);
        }
    }

    private List<String> rewardDescription(ConfigurationSection reward, ConfigurationSection definitions) {
        if (reward == null) return Collections.emptyList();
        List<String> parts = new ArrayList<>();
        long coins = reward.getLong("coins");
        if (coins > 0) parts.add(coins + " coins");
        for (String box : reward.getStringList("boxes")) {
            ConfigurationSection definition = definitions == null ? null : definitions.getConfigurationSection(box);
            parts.add(definition == null ? box : definition.getString("name", box));
        }
        return parts;
    }

    public void claimFromMenu(Player player, String displayedSeason, int page, int required) {
        String season = ranked.getSeason();
        if (season.equals(displayedSeason)) {
            if (claim(player, required, season)) openPass(player, page);
        } else {
            openPass(player);
        }
    }

    public void claim(Player player, int required) {
        claim(player, required, ranked.getSeason());
    }

    private boolean claim(Player player, int required, String season) {
        ConfigurationSection reward = settings.getConfigurationSection("rewards." + required);
        ConfigurationSection definitions = ranked.getRankedBoxesConfig().getConfigurationSection("definitions");
        List<String> description = rewardDescription(reward, definitions);
        if (required < 1 || required > maxLevel() || description.isEmpty()) {
            player.sendMessage(ChatColor.RED + "Ese nivel no tiene recompensa.");
            return false;
        }
        UUID id = player.getUniqueId();
        try {
            YamlConfiguration data = load(id);
            List<Integer> claimed = data.getIntegerList(seasonPath(season) + "claimed");
            if (level(data, season) < required || claimed.contains(required)) {
                player.sendMessage(ChatColor.RED + (claimed.contains(required)
                        ? "Ya reclamaste esta recompensa." : "Todavía no llegaste a ese nivel."));
                return false;
            }
            List<String> boxes = data.getStringList("boxes");
            for (String box : reward.getStringList("boxes")) {
                if (definitions == null || !definitions.getKeys(false).contains(box)
                        || !definitions.isConfigurationSection(box)) {
                    player.sendMessage(ChatColor.RED + "Falta configurar la caja " + box + " en ranked_boxes.yml.");
                    return false;
                }
                if (!boxes.contains(box)) boxes.add(box);
            }
            claimed.add(required);
            data.set(seasonPath(season) + "claimed", claimed);
            data.set("boxes", boxes);
            data.set("coins", Math.addExact(coins(data), Math.max(0, reward.getLong("coins"))));
            save(id, data);
            player.sendMessage(ChatColor.GREEN + "Recompensa reclamada · " + String.join(" + ", description));
            return true;
        } catch (IOException | InvalidConfigurationException | ArithmeticException error) {
            report(player, error);
            return false;
        }
    }

    private void report(Player player, Exception error) {
        plugin.getLogger().log(Level.SEVERE, "Error de progreso ranked para " + player.getUniqueId(), error);
        player.sendMessage(ChatColor.RED + "No se pudo procesar tu progreso ranked.");
    }
}
