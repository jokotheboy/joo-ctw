package io.github.Leonardo0013YT.UltraCTW.managers;

import io.github.Leonardo0013YT.UltraCTW.UltraCTW;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.stream.Collectors;

public class TiendaManager {

    public FileConfiguration config;
    private final String title;
    private final int size;
    private final Map<Integer, String> slotToId = new HashMap<>();
    private final UltraCTW plugin;

    public TiendaManager(FileConfiguration config, UltraCTW plugin) {
        this.config = config;
        this.plugin = plugin;
        this.title = ChatColor.translateAlternateColorCodes('&', config.getString("menu.title"));
        this.size = config.getInt("menu.size");
    }

    public void recargar(FileConfiguration nuevaConfig) {
        this.config = nuevaConfig;
        this.slotToId.clear();
    }

    public void abrirMenu(org.bukkit.entity.Player player) {
        org.bukkit.inventory.Inventory inv = Bukkit.createInventory(null, size, title);

        for (String id : config.getConfigurationSection("menu.items").getKeys(false)) {
            String path = "menu.items." + id;
            int slot = config.getInt(path + ".slot");
            if (slot < 0 || slot >= size) {
                Bukkit.getLogger().warning("[Tienda] El ítem '" + id + "' tiene un slot inválido (" + slot + "). Saltado.");
                continue;
            }

            Material material = Material.getMaterial(config.getString(path + ".material"));
            if (material == null) {
                Bukkit.getLogger().warning("[Tienda] El material del ítem '" + id + "' es inválido. Saltado.");
                continue;
            }

            ItemStack item;

            if (id.equalsIgnoreCase("money_display")) {
                double dinero = 0;
                if (player != null && player.isOnline()) {
                    dinero = plugin.getGm().getGameByPlayer(player).getGamePlayer(player).getCoins();
                }
                item = getItem(id);
                if (item != null) {
                    ItemMeta meta = item.getItemMeta();
                    if (meta != null) {
                        meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "§eYour balance: $" + dinero));
                        item.setItemMeta(meta);
                    }
                }
            } else {
                item = getItem(id);
            }

            if (item == null) continue;

            inv.setItem(slot, item);
            slotToId.put(slot, id);
        }

        player.openInventory(inv);
    }

    public boolean esMenu(String titulo) {
        return ChatColor.stripColor(titulo).equalsIgnoreCase(ChatColor.stripColor(title));
    }

    public String obtenerIdPorSlot(int slot) {
        return slotToId.get(slot);
    }

    public int getPrecio(String id) {
        return config.getInt("menu.items." + id + ".precio");
    }

    public ItemStack getItem(String id) {
        String path = "menu.items." + id;
        Material material = Material.getMaterial(config.getString(path + ".material"));
        if (material == null) return null;

        int cantidad = config.getInt(path + ".cantidad", 1);
        ItemStack item = new ItemStack(material, cantidad);

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String displayName = ChatColor.translateAlternateColorCodes('&', config.getString(path + ".display_name"));
            meta.setDisplayName(displayName);

            List<String> lore = config.getStringList(path + ".lore").stream()
                    .map(line -> ChatColor.translateAlternateColorCodes('&', line))
                    .collect(Collectors.toList());
            meta.setLore(lore);

            if (config.contains(path + ".enchantments")) {
                ConfigurationSection enchSection = config.getConfigurationSection(path + ".enchantments");
                for (String enchName : enchSection.getKeys(false)) {
                    Enchantment ench = Enchantment.getByName(enchName);
                    int level = config.getInt(path + ".enchantments." + enchName);
                    if (ench != null && level > 0) {
                        meta.addEnchant(ench, level, true);
                    } else {
                        Bukkit.getLogger().warning("[Tienda] Encantamiento inválido '" + enchName + "' en " + path);
                    }
                }
            }

            item.setItemMeta(meta);
        }

        return item;
    }

    public Map<String, ItemStack> getKitItems(String id) {
        String basePath = "menu.items." + id + ".kit";
        if (!config.contains(basePath)) return null;

        Map<String, ItemStack> kitItems = new HashMap<>();
        ConfigurationSection kitSection = config.getConfigurationSection(basePath);

        for (String slotName : kitSection.getKeys(false)) {
            String itemPath = basePath + "." + slotName;

            Material material = Material.getMaterial(config.getString(itemPath + ".material"));
            if (material == null) continue;

            ItemStack item = new ItemStack(material);
            ItemMeta meta = item.getItemMeta();

            if (config.contains(itemPath + ".display_name") && meta != null) {
                meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', config.getString(itemPath + ".display_name")));
            }

            if (config.contains(itemPath + ".lore") && meta != null) {
                List<String> lore = config.getStringList(itemPath + ".lore").stream()
                        .map(line -> ChatColor.translateAlternateColorCodes('&', line))
                        .collect(Collectors.toList());
                meta.setLore(lore);
            }

            if (config.contains(itemPath + ".enchantments") && meta != null) {
                ConfigurationSection enchSection = config.getConfigurationSection(itemPath + ".enchantments");
                for (String enchName : enchSection.getKeys(false)) {
                    Enchantment ench = Enchantment.getByName(enchName);
                    int level = enchSection.getInt(enchName);
                    if (ench != null && level > 0) {
                        meta.addEnchant(ench, level, true);
                    } else {
                        Bukkit.getLogger().warning("[Tienda] Encantamiento inválido '" + enchName + "' en " + itemPath);
                    }
                }
            }

            if (meta != null) {
                item.setItemMeta(meta);
            }

            if (config.contains(itemPath + ".cantidad")) {
                item.setAmount(config.getInt(itemPath + ".cantidad"));
            }

            kitItems.put(slotName, item);
        }

        return kitItems;
    }

    public String getTitle() {
        return title;
    }

    public boolean esKit(String id) {
        return config.contains("menu.items." + id + ".kit");
    }

    public List<String> getKits() {
        ConfigurationSection section = config.getConfigurationSection("menu.items");

        if (section == null) {
            return Collections.emptyList();
        }

        return section.getKeys(false).stream()
                .filter(this::esKit)
                .collect(Collectors.toList());
    }

    public String getDisplayName(String id) {
        String name = config.getString("menu.items." + id + ".display_name", id);
        return ChatColor.translateAlternateColorCodes('&', name);
    }


}
