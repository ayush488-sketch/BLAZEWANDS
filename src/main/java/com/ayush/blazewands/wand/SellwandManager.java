package com.ayush.blazewands.wand;

import com.ayush.blazewands.BLAZEWANDS;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class SellwandManager {

    public static final class WandType {
        private final String key;
        private final String id;
        private final String displayName;
        private final int maxUses;
        private final double multiplier;
        private final List<String> loreTemplate;

        public WandType(String key, String id, String displayName, int maxUses, double multiplier, List<String> loreTemplate) {
            this.key = key;
            this.id = id;
            this.displayName = displayName;
            this.maxUses = maxUses;
            this.multiplier = multiplier;
            this.loreTemplate = loreTemplate;
        }

        public String getKey() {
            return key;
        }

        public String getId() {
            return id;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getMaxUses() {
            return maxUses;
        }

        public double getMultiplier() {
            return multiplier;
        }

        public List<String> getLoreTemplate() {
            return loreTemplate;
        }
    }

    private final BLAZEWANDS plugin;
    private final NamespacedKey typeKey;
    private final NamespacedKey usesKey;
    private final Map<String, WandType> wandsByKey = new LinkedHashMap<>();

    public SellwandManager(BLAZEWANDS plugin) {
        this.plugin = plugin;
        this.typeKey = new NamespacedKey(plugin, "wand_type");
        this.usesKey = new NamespacedKey(plugin, "wand_uses_left");
        reload();
    }

    public void reload() {
        wandsByKey.clear();
        ConfigurationSection wandsSec = plugin.getConfig().getConfigurationSection("sellwands.wands");
        if (wandsSec == null) return;

        for (String key : wandsSec.getKeys(false)) {
            ConfigurationSection sec = wandsSec.getConfigurationSection(key);
            if (sec == null) continue;
            String id = sec.getString("id", key);
            String name = sec.getString("display-name", "&6Sellwand");
            int maxUses = Math.max(1, sec.getInt("max-uses", 5));
            double mult = Math.max(1.0, sec.getDouble("multiplier", 2.0));
            List<String> lore = sec.getStringList("lore");
            wandsByKey.put(key.toLowerCase(Locale.ROOT), new WandType(key, id, name, maxUses, mult, lore));
        }
    }

    public WandType findByName(String input) {
        if (input == null) return null;
        String clean = input.trim().toLowerCase(Locale.ROOT);
        if (wandsByKey.containsKey(clean)) {
            return wandsByKey.get(clean);
        }
        for (WandType wt : wandsByKey.values()) {
            if (wt.getId().equalsIgnoreCase(clean)) {
                return wt;
            }
        }
        return null;
    }

    public Collection<WandType> getAllWands() {
        return wandsByKey.values();
    }

    public ItemStack createSellwand(WandType type, int usesLeft) {
        ItemStack item = new ItemStack(Material.BLAZE_ROD, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(type.getDisplayName()));
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

            List<String> formattedLore = new ArrayList<>();
            for (String line : type.getLoreTemplate()) {
                String replaced = line
                        .replace("%uses%", String.valueOf(usesLeft))
                        .replace("%max_uses%", String.valueOf(type.getMaxUses()))
                        .replace("%multiplier%", String.valueOf(type.getMultiplier()));
                formattedLore.add(color(replaced));
            }
            meta.setLore(formattedLore);

            meta.getPersistentDataContainer().set(typeKey, PersistentDataType.STRING, type.getKey());
            meta.getPersistentDataContainer().set(usesKey, PersistentDataType.INTEGER, usesLeft);
            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean isSellwand(ItemStack item) {
        if (item == null || item.getType() != Material.BLAZE_ROD || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(typeKey, PersistentDataType.STRING);
    }

    public WandType getWandType(ItemStack item) {
        if (!isSellwand(item)) return null;
        String key = item.getItemMeta().getPersistentDataContainer().get(typeKey, PersistentDataType.STRING);
        return key == null ? null : wandsByKey.get(key.toLowerCase(Locale.ROOT));
    }

    public int getUsesLeft(ItemStack item) {
        if (!isSellwand(item)) return 0;
        WandType type = getWandType(item);
        int defaultUses = type != null ? type.getMaxUses() : 1;
        Integer stored = item.getItemMeta().getPersistentDataContainer().get(usesKey, PersistentDataType.INTEGER);
        return stored != null ? stored : defaultUses;
    }

    public ItemStack updateUses(ItemStack item, int newUsesLeft) {
        if (newUsesLeft <= 0) {
            return null;
        }
        WandType type = getWandType(item);
        if (type == null) return null;
        return createSellwand(type, newUsesLeft);
    }

    public static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s == null ? "" : s);
    }
          }
      
