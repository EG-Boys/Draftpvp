package com.draftpvp.draft;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DraftItem {

    private final String id;
    private final Material material;
    private final int cost;
    private final int amount;
    private final String name;
    private final String category;
    private final Map<Enchantment, Integer> enchantments;
    private final PotionType potionType;

    public DraftItem(String id, Material material, int cost, int amount, String name,
                     String category, Map<Enchantment, Integer> enchantments, PotionType potionType) {
        this.id = id;
        this.material = material;
        this.cost = cost;
        this.amount = amount;
        this.name = name;
        this.category = category;
        this.enchantments = enchantments != null ? enchantments : new HashMap<>();
        this.potionType = potionType;
    }

    public String getId() {
        return id;
    }

    public Material getMaterial() {
        return material;
    }

    public int getCost() {
        return cost;
    }

    public int getAmount() {
        return amount;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public Map<Enchantment, Integer> getEnchantments() {
        return enchantments;
    }

    public ItemStack createItemStack() {
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            if (name != null && !name.isEmpty()) {
                Component displayName = LegacyComponentSerializer.legacyAmpersand().deserialize(name);
                meta.displayName(displayName);
            }

            for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
                meta.addEnchant(entry.getKey(), entry.getValue(), true);
            }

            List<Component> lore = new ArrayList<>();
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Cost: &e" + cost + " points"));
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Category: &b" + category));
            meta.lore(lore);

            if (meta instanceof PotionMeta potionMeta && potionType != null) {
                potionMeta.setBasePotionType(potionType);
            }

            item.setItemMeta(meta);
        }

        return item;
    }

    public ItemStack createCleanItemStack() {
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            if (name != null && !name.isEmpty()) {
                Component displayName = LegacyComponentSerializer.legacyAmpersand().deserialize(name);
                meta.displayName(displayName);
            }

            for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
                meta.addEnchant(entry.getKey(), entry.getValue(), true);
            }

            if (meta instanceof PotionMeta potionMeta && potionType != null) {
                potionMeta.setBasePotionType(potionType);
            }

            item.setItemMeta(meta);
        }

        return item;
    }
}
