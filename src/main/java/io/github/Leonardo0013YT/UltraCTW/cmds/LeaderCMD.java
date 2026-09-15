package io.github.Leonardo0013YT.UltraCTW.cmds;

import com.nametagedit.plugin.NametagEdit;
import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import io.github.Leonardo0013YT.UltraCTW.enums.State;
import io.github.Leonardo0013YT.UltraCTW.managers.GameManager;
import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class LeaderCMD implements CommandExecutor {
    private UltraCTW plugin;

    public LeaderCMD(UltraCTW plugin){
        this.plugin = plugin;
    }

    ChatColor name;

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        Player p = (Player) sender;
        Player target = Bukkit.getPlayer(args[0]);
        GameManager gm = plugin.getGm();

        File playersFile = new File(plugin.getDataFolder(), "players.yml");
        FileConfiguration playersConfig = YamlConfiguration.loadConfiguration(playersFile);
        File scrimFile = new File(plugin.getDataFolder(), "scrim.yml");
        FileConfiguration scrimConfig = YamlConfiguration.loadConfiguration(scrimFile);
        boolean scrimEnabled = scrimConfig.getBoolean("enabled");

        if (p.hasPermission("ctw.host") || p.isOp()) {
            if (gm.getGameByPlayer(p).getState() == State.STARTING || gm.getGameByPlayer(p).getState() == State.WAITING) {

                gm.getGameByPlayer(p).addPlayerRandomTeam(target);
                name = plugin.getGm().getGameByPlayer(p).getTeamPlayer(target).getColor();

                playersConfig.set("jugadores." + target.getUniqueId().toString(), target.getName());
                saveFile(playersConfig, playersFile, p, "§aSuccessfully added!");

                if (name == ChatColor.BLUE) {
                    plugin.getGm().getGameByPlayer(p).sendGameMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName + "&9&l" + target.getName() + "&f has been selected as captain"));
                    gm.getGameByPlayer(p).sendGameSound(Sound.ENDERMAN_TELEPORT);
                    NametagEdit.getApi().setNametag(target, ChatColor.translateAlternateColorCodes('&', "&9&l"), "");
                } else {
                    plugin.getGm().getGameByPlayer(p).sendGameMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName + "&c&l" + target.getName() + "&f has been selected as captain"));
                    gm.getGameByPlayer(p).sendGameSound(Sound.ENDERMAN_TELEPORT);
                    NametagEdit.getApi().setNametag(target, ChatColor.translateAlternateColorCodes('&', "&c&l"), "");
                }

                if (scrimEnabled) {
                    ItemStack pick = createPlayerHead(target);
                    target.getInventory().setItem(4, pick);
                }

                target.setGameMode(GameMode.ADVENTURE);
                target.setAllowFlight(true);
                target.setFlying(true);
                target.setFlySpeed(0.1f);

            } else {
                p.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName + "&cThe match has already started!"));
            }

        } else {
            p.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.plName + "&cYou don't have permission!"));
        }

        return false;
    }

    public ItemStack createPlayerHead(Player player) {
        ItemStack item = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
        SkullMeta meta = (SkullMeta) item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(ChatColor.GREEN + "§lPick Players");
            meta.setOwner(player.getName());

            List<String> lore = new ArrayList<>();
            lore.add("§eClick to pick players!");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }

    private void saveFile(FileConfiguration config, File file, CommandSender sender, String successMessage) {
        try {
            config.save(file);
            sender.sendMessage(successMessage);
        } catch (IOException e) {
            sender.sendMessage("§cAn error occurred while saving players.yml.");
            e.printStackTrace();
        }
    }
}
