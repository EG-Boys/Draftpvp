package com.draftpvp.draft;

import com.draftpvp.DraftPvP;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.potion.PotionType;

import java.util.*;
import java.util.stream.Collectors;

public class DraftItemPool {

    private final DraftPvP plugin;
    private final Map<String, List<DraftItem>> categoryItems = new HashMap<>();
    private final List<DraftItem> legendaryItems = new ArrayList<>();
    private final Set<Material> illegalMaterials = new HashSet<>();

    public DraftItemPool(DraftPvP plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        categoryItems.clear();
        legendaryItems.clear();
        illegalMaterials.clear();

        loadIllegalItems();
        loadItems();
    }

    private void loadIllegalItems() {
        List<String> illegals = plugin.getConfig().getStringList("illegal-items");
        for (String matName : illegals) {
            try {
                Material mat = Material.valueOf(matName.toUpperCase());
                illegalMaterials.add(mat);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Unknown illegal material: " + matName);
            }
        }
    }

    private void loadItems() {
        ConfigurationSection itemsSection = plugin.getConfig().getConfigurationSection("items");
        if (itemsSection == null) {
            plugin.getLogger().severe("No 'items' section found in config.yml!");
            return;
        }

        for (String category : itemsSection.getKeys(false)) {
            ConfigurationSection catSection = itemsSection.getConfigurationSection(category);
            if (catSection == null) continue;

            List<DraftItem> items = new ArrayList<>();

            for (String itemId : catSection.getKeys(false)) {
                ConfigurationSection itemSection = catSection.getConfigurationSection(itemId);
                if (itemSection == null) continue;

                DraftItem draftItem = parseItem(itemId, category, itemSection);
                if (draftItem != null) {
                    items.add(draftItem);
                }
            }

            if (category.equals("legendary")) {
                legendaryItems.addAll(items);
            } else {
                categoryItems.put(category, items);
            }

            plugin.getLogger().info("Loaded " + items.size() + " items in category: " + category);
        }
    }

    private DraftItem parseItem(String id, String category, ConfigurationSection section) {
        String matName = section.getString("material");
        if (matName == null) {
            plugin.getLogger().warning("Item " + id + " has no material defined!");
            return null;
        }

        Material material;
        try {
            material = Material.valueOf(matName.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Unknown material for item " + id + ": " + matName);
            return null;
        }

        if (illegalMaterials.contains(material)) {
            plugin.getLogger().warning("Item " + id + " uses illegal material: " + matName);
            return null;
        }

        int cost = section.getInt("cost", 1);
        int amount = section.getInt("amount", 1);
        String name = section.getString("name", null);

        Map<Enchantment, Integer> enchantments = new HashMap<>();
        ConfigurationSection enchSection = section.getConfigurationSection("enchantments");
        if (enchSection != null) {
            for (String enchName : enchSection.getKeys(false)) {
                Enchantment enchantment = Registry.ENCHANTMENT.match(enchName.toLowerCase());
                if (enchantment != null) {
                    enchantments.put(enchantment, enchSection.getInt(enchName));
                } else {
                    plugin.getLogger().warning("Unknown enchantment for item " + id + ": " + enchName);
                }
            }
        }

        PotionType potionType = null;
        String potionTypeName = section.getString("potion-type", null);
        if (potionTypeName != null) {
            try {
                potionType = PotionType.valueOf(potionTypeName.toUpperCase());
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Unknown potion type for item " + id + ": " + potionTypeName);
            }
        }

        return new DraftItem(id, material, cost, amount, name, category, enchantments, potionType);
    }

    public List<DraftItem> getRandomFromCategory(String category, int count) {
        List<DraftItem> pool = categoryItems.getOrDefault(category, new ArrayList<>());
        if (pool.isEmpty()) return new ArrayList<>();

        List<DraftItem> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled);
        return shuffled.subList(0, Math.min(count, shuffled.size()));
    }

    public DraftItem getRandomLegendary() {
        if (legendaryItems.isEmpty()) return null;
        return legendaryItems.get(new Random().nextInt(legendaryItems.size()));
    }

    public DraftItem getRandomEnhancedItem() {
        List<DraftItem> enhancedItems = categoryItems.values().stream()
                .flatMap(List::stream)
                .filter(item -> !item.getEnchantments().isEmpty())
                .collect(Collectors.toList());
        if (enhancedItems.isEmpty()) return null;
        return enhancedItems.get(new Random().nextInt(enhancedItems.size()));
    }

    public List<DraftItem> getLegendaryItems() {
        return legendaryItems;
    }

    public Map<String, List<DraftItem>> getCategoryItems() {
        return categoryItems;
    }

    public Set<Material> getIllegalMaterials() {
        return illegalMaterials;
    }

    public boolean isIllegal(Material material) {
        return illegalMaterials.contains(material);
    }
}
