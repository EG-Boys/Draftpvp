package com.draftpvp.draft;

import com.draftpvp.DraftPvP;
import com.draftpvp.data.PlayerData;
import com.draftpvp.managers.SpawnManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.geysermc.floodgate.api.FloodgateApi;

import java.time.Duration;
import java.util.*;

public class DraftManager {

    private final DraftPvP plugin;
    private final Map<UUID, DraftSession> activeSessions = new HashMap<>();
    private final Set<UUID> frozenPlayers = new HashSet<>();
    private final Map<UUID, Long> lastClickTime = new HashMap<>();

    public static final String DRAFT_GUI_TITLE = "§1§l⚔ Draft Your Loadout ⚔";

    public DraftManager(DraftPvP plugin) {
        this.plugin = plugin;
    }

    public void openDraftGUI(Player player) {
        UUID uuid = player.getUniqueId();

        PlayerData data = plugin.getPlayerData(uuid);
        int budget = plugin.getConfig().getInt("general.default-budget", 10);

        boolean hasLegendary = data.getCurrentStreak() >= plugin.getConfig().getInt("killstreak.legendary-kills", 5);

        DraftSession session = new DraftSession(uuid, budget, hasLegendary);
        activeSessions.put(uuid, session);

        freezePlayer(player);

        if (FloodgateApi.getInstance().isFloodgatePlayer(uuid)) {
            new BedrockDraftHandler(plugin).openBedrockDraft(player, session);
        } else {
            Inventory gui = buildDraftInventory(session);
            player.openInventory(gui);
        }

        int timeLimit = plugin.getConfig().getInt("general.draft-time-limit", 45);
        if (timeLimit > 0) {
            int taskId = new BukkitRunnable() {
                int remaining = timeLimit;

                @Override
                public void run() {
                    if (!activeSessions.containsKey(uuid)) {
                        cancel();
                        return;
                    }
                    Player p = Bukkit.getPlayer(uuid);
                    if (p == null || !p.isOnline()) {
                        activeSessions.remove(uuid);
                        frozenPlayers.remove(uuid);
                        lastClickTime.remove(uuid);
                        cancel();
                        return;
                    }

                    if (remaining <= 0) {
                        finishDraft(p, true);
                        cancel();
                        return;
                    }

                    if (remaining <= 5) {
                        p.showTitle(Title.title(
                            Component.text(remaining + "s", NamedTextColor.RED, TextDecoration.BOLD),
                            Component.text("Draft closing soon!", NamedTextColor.YELLOW),
                            Title.Times.times(Duration.ZERO, Duration.ofMillis(1100), Duration.ZERO)
                        ));
                    } else if (remaining % 10 == 0) {
                        p.sendActionBar(Component.text("⏱ " + remaining + "s remaining to draft", NamedTextColor.GOLD));
                    }

                    remaining--;
                }
            }.runTaskTimer(plugin, 0L, 20L).getTaskId();

            session.setTaskId(taskId);
        }
    }

    private Inventory buildDraftInventory(DraftSession session) {
        int size = 54;
        Inventory gui = Bukkit.createInventory(null, size, DRAFT_GUI_TITLE);

        int optionsPerSlot = plugin.getConfig().getInt("general.options-per-slot", 3);

        // Row 0 (slots 0-8): Info bar
        gui.setItem(4, createInfoItem(session));

        // Row 1 (slots 9-17): Melee weapons
        placeCategory(gui, session, "melee", 9, optionsPerSlot, Material.RED_STAINED_GLASS_PANE, "&cMelee Weapons");

        // Row 2 (slots 18-26): Ranged weapons
        placeCategory(gui, session, "ranged", 18, optionsPerSlot, Material.BLUE_STAINED_GLASS_PANE, "&9Ranged Weapons");

        // Row 3 (slots 27-35): Armor pieces (mixed)
        placeArmorCategory(gui, session, 27, optionsPerSlot);

        // Row 4 (slots 36-44): Utilities
        placeCategory(gui, session, "utility", 36, optionsPerSlot, Material.GREEN_STAINED_GLASS_PANE, "&aUtilities");

        // Row 5 (slots 45-53): Ready button + Legendary
        gui.setItem(49, createReadyButton());

        if (session.hasLegendarySlot()) {
            DraftItem legendary = plugin.getDraftItemPool().getRandomLegendary();
            if (legendary != null) {
                session.setLegendaryItem(legendary);
                ItemStack legendaryDisplay = legendary.createItemStack();
                ItemMeta meta = legendaryDisplay.getItemMeta();
                if (meta != null) {
                    List<Component> lore = meta.lore();
                    if (lore == null) lore = new ArrayList<>();
                    lore.add(0, LegacyComponentSerializer.legacyAmpersand().deserialize("&d&l★ LEGENDARY ★"));
                    lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&d&lFREE - Killstreak Reward!"));
                    meta.lore(lore);
                    legendaryDisplay.setItemMeta(meta);
                }
                gui.setItem(45, legendaryDisplay);
                session.setSlotItem(45, legendary);
            }
        }

        // Fill borders with glass
        fillBorders(gui, session);

        return gui;
    }

    private void placeCategory(Inventory gui, DraftSession session, String category,
                                int startSlot, int count, Material borderMat, String label) {
        // Label pane at start
        gui.setItem(startSlot, createLabelPane(borderMat, label));

        List<DraftItem> options = plugin.getDraftItemPool().getRandomFromCategory(category, count);
        int slot = startSlot + 1;
        for (DraftItem item : options) {
            if (slot > startSlot + 7) break;
            gui.setItem(slot, item.createItemStack());
            session.setSlotItem(slot, item);
            slot++;
        }
    }

    private void placeArmorCategory(Inventory gui, DraftSession session, int startSlot, int optionsPerSlot) {
        gui.setItem(startSlot, createLabelPane(Material.YELLOW_STAINED_GLASS_PANE, "&eArmor"));

        String[] armorCategories = {"armor_helmet", "armor_chestplate", "armor_leggings", "armor_boots"};
        int slot = startSlot + 1;

        for (String cat : armorCategories) {
            List<DraftItem> options = plugin.getDraftItemPool().getRandomFromCategory(cat, 2);
            for (DraftItem item : options) {
                if (slot > startSlot + 8) break;
                gui.setItem(slot, item.createItemStack());
                session.setSlotItem(slot, item);
                slot++;
            }
        }
    }

    private ItemStack createInfoItem(DraftSession session) {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize(
                "&6&lDraft Budget: &e" + session.getBudget() + " Points"));
            List<Component> lore = new ArrayList<>();
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Remaining: &a" + session.getRemainingPoints()));
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Click items to purchase them."));
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Click &aReady &7when done."));
            if (session.hasLegendarySlot()) {
                lore.add(Component.empty());
                lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&d★ Legendary Slot Available! ★"));
            }
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createReadyButton() {
        ItemStack item = new ItemStack(Material.LIME_WOOL);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize("&a&l✔ READY - Deploy!"));
            List<Component> lore = new ArrayList<>();
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&7Click to deploy with your selected items."));
            lore.add(LegacyComponentSerializer.legacyAmpersand().deserialize("&cUnspent points will be lost!"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createLabelPane(Material material, String name) {
        ItemStack pane = new ItemStack(material);
        ItemMeta meta = pane.getItemMeta();
        if (meta != null) {
            meta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize(name));
            pane.setItemMeta(meta);
        }
        return pane;
    }

    private void fillBorders(Inventory gui, DraftSession session) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(" "));
            filler.setItemMeta(meta);
        }

        for (int i = 0; i < gui.getSize(); i++) {
            if (gui.getItem(i) == null) {
                gui.setItem(i, filler);
            }
        }
    }

    public void handleClick(Player player, int slot) {
        UUID uuid = player.getUniqueId();
        DraftSession session = activeSessions.get(uuid);
        if (session == null) return;

        // Anti-double click for Bedrock compatibility/lag
        long now = System.currentTimeMillis();
        if (lastClickTime.getOrDefault(uuid, 0L) > now - 200) {
            return;
        }
        lastClickTime.put(uuid, now);

        // Ready button
        if (slot == 49) {
            finishDraft(player, false);
            return;
        }

        DraftItem item = session.getSlotItem(slot);
        if (item == null) return;

        // Legendary items are free
        if (item.getCost() == 0) {
            session.getSelectedItems().add(item);
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                "&d&l★ &fLegendary item &d" + (item.getName() != null ? item.getName() : item.getMaterial().name()) + " &fadded!"));

            // Remove from GUI
            player.getOpenInventory().getTopInventory().setItem(slot,
                createLabelPane(Material.PURPLE_STAINED_GLASS_PANE, "&dSelected!"));
            session.getSlotItems().remove(slot);
            updateInfoItem(player, session);
            return;
        }

        if (!session.canAfford(item)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                "&c✘ Not enough points! Need &e" + item.getCost() + "&c, have &e" + session.getRemainingPoints()));
            return;
        }

        if (session.purchaseItem(item)) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                "&a✔ Purchased &f" + (item.getName() != null ? item.getName() : item.getMaterial().name()) +
                " &afor &e" + item.getCost() + " &apoints. Remaining: &e" + session.getRemainingPoints()));

            // Replace slot with "purchased" indicator
            player.getOpenInventory().getTopInventory().setItem(slot,
                createLabelPane(Material.LIME_STAINED_GLASS_PANE, "&aPurchased!"));
            session.getSlotItems().remove(slot);

            updateInfoItem(player, session);

            if (session.getRemainingPoints() <= 0) {
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        finishDraft(player, false);
                    }
                }.runTaskLater(plugin, 5L);
            }
        }
    }

    private void updateInfoItem(Player player, DraftSession session) {
        ItemStack info = createInfoItem(session);
        player.getOpenInventory().getTopInventory().setItem(4, info);
    }

    public void finishDraft(Player player, boolean timeout) {
        UUID uuid = player.getUniqueId();
        DraftSession session = activeSessions.remove(uuid);
        if (session == null) return;

        if (session.getTaskId() != -1) {
            Bukkit.getScheduler().cancelTask(session.getTaskId());
        }

        unfreezePlayer(player);
        player.closeInventory();
        lastClickTime.remove(uuid);

        // Give selected items
        List<DraftItem> selected = session.getSelectedItems();

        if (timeout && selected.isEmpty()) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                "&c⏱ Draft timed out! Deploying empty-handed."));
        } else if (timeout) {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                "&e⏱ Draft timed out! Deploying with " + selected.size() + " items."));
        } else {
            player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                "&a⚔ Deploying with " + selected.size() + " items! Good luck!"));
        }

        for (DraftItem draftItem : selected) {
            ItemStack itemStack = draftItem.createCleanItemStack();
            // Equip armor automatically
            if (isArmor(draftItem.getMaterial())) {
                equipArmor(player, itemStack);
            } else {
                player.getInventory().addItem(itemStack);
            }
        }

        // Give free Elytra and Fireworks
        NamespacedKey freeKey = new NamespacedKey(plugin, "free_item");

        ItemStack elytra = new ItemStack(Material.ELYTRA);
        ItemMeta elytraMeta = elytra.getItemMeta();
        if (elytraMeta != null) {
            elytraMeta.getPersistentDataContainer().set(freeKey, PersistentDataType.BYTE, (byte) 1);
            elytraMeta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize("&bFree Elytra"));
            elytra.setItemMeta(elytraMeta);
        }
        player.getInventory().addItem(elytra);

        ItemStack fireworks = new ItemStack(Material.FIREWORK_ROCKET, 32);
        ItemMeta fwMeta = fireworks.getItemMeta();
        if (fwMeta != null) {
            fwMeta.getPersistentDataContainer().set(freeKey, PersistentDataType.BYTE, (byte) 1);
            fwMeta.displayName(LegacyComponentSerializer.legacyAmpersand().deserialize("&bFree Fireworks"));
            fireworks.setItemMeta(fwMeta);
        }
        player.getInventory().addItem(fireworks);

        // Teleport to random location
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Location loc = plugin.getSpawnManager().getRandomSafeLocation();
            if (loc != null) {
                player.teleport(loc);
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                    "&7Teleported to combat zone!"));
                
                String msg = String.format("&a[Spawn] &7%s teleported to &eX: %d, Y: %d, Z: %d",
                        player.getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                Bukkit.broadcast(LegacyComponentSerializer.legacyAmpersand().deserialize(msg));
            } else {
                player.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                    "&cCould not find safe location. Spawning at world spawn."));
            }
        }, 5L);
    }

    private boolean isArmor(Material material) {
        String name = material.name();
        return name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE") ||
               name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS");
    }

    private void equipArmor(Player player, ItemStack item) {
        String name = item.getType().name();
        if (name.endsWith("_HELMET")) {
            if (player.getInventory().getHelmet() == null) {
                player.getInventory().setHelmet(item);
            } else {
                player.getInventory().addItem(item);
            }
        } else if (name.endsWith("_CHESTPLATE")) {
            if (player.getInventory().getChestplate() == null) {
                player.getInventory().setChestplate(item);
            } else {
                player.getInventory().addItem(item);
            }
        } else if (name.endsWith("_LEGGINGS")) {
            if (player.getInventory().getLeggings() == null) {
                player.getInventory().setLeggings(item);
            } else {
                player.getInventory().addItem(item);
            }
        } else if (name.endsWith("_BOOTS")) {
            if (player.getInventory().getBoots() == null) {
                player.getInventory().setBoots(item);
            } else {
                player.getInventory().addItem(item);
            }
        }
    }

    private void freezePlayer(Player player) {
        frozenPlayers.add(player.getUniqueId());
        player.setInvulnerable(true);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, Integer.MAX_VALUE, 255, false, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP, Integer.MAX_VALUE, 250, false, false, false));
    }

    private void unfreezePlayer(Player player) {
        frozenPlayers.remove(player.getUniqueId());
        player.setInvulnerable(false);
        player.removePotionEffect(PotionEffectType.SLOW);
        player.removePotionEffect(PotionEffectType.JUMP);
    }

    public boolean isFrozen(UUID uuid) {
        return frozenPlayers.contains(uuid);
    }

    public boolean hasDraftSession(UUID uuid) {
        return activeSessions.containsKey(uuid);
    }

    public DraftSession getSession(UUID uuid) {
        return activeSessions.get(uuid);
    }

    public void cancelSession(UUID uuid) {
        DraftSession session = activeSessions.remove(uuid);
        if (session != null && session.getTaskId() != -1) {
            Bukkit.getScheduler().cancelTask(session.getTaskId());
        }
        frozenPlayers.remove(uuid);
        lastClickTime.remove(uuid);
        Player player = Bukkit.getPlayer(uuid);
        if (player != null && player.isOnline()) {
            unfreezePlayer(player);
        }
    }

    public void shutdown() {
        for (UUID uuid : new HashSet<>(activeSessions.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                finishDraft(player, true);
            } else {
                cancelSession(uuid);
            }
        }
    }
}