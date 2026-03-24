package com.draftpvp.listeners;

import com.draftpvp.DraftPvP;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class PlayerDeathListener implements Listener {

    private final DraftPvP plugin;

    public PlayerDeathListener(DraftPvP plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        Location deathLoc = victim.getLocation();

        // Broadcast death location
        String deathMsg;
        if (killer != null && killer != victim) {
            deathMsg = String.format("&c[Death] &7%s was killed by %s at &eX: %d, Y: %d, Z: %d",
                    victim.getName(), killer.getName(), deathLoc.getBlockX(), deathLoc.getBlockY(), deathLoc.getBlockZ());
            // Process killstreak
            plugin.getKillstreakManager().processKill(killer, victim);
        } else {
            deathMsg = String.format("&c[Death] &7%s died at &eX: %d, Y: %d, Z: %d",
                    victim.getName(), deathLoc.getBlockX(), deathLoc.getBlockY(), deathLoc.getBlockZ());
        }
        Bukkit.broadcast(LegacyComponentSerializer.legacyAmpersand().deserialize(deathMsg));

        // Reset victim's streak
        if (plugin.getConfig().getBoolean("killstreak.reset-on-death", true)) {
            plugin.getKillstreakManager().resetStreak(victim.getUniqueId());
        }

        // Remove combat tag
        plugin.getCombatManager().removeTag(victim.getUniqueId());

        // Handle drops: filter free items, drop 4 vanilla, 1 random stays
        handleCustomDrops(event);

        // Immediate respawn + draft GUI
        if (plugin.getConfig().getBoolean("general.immediate-respawn", true)) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (victim.isDead()) {
                    victim.spigot().respawn();
                }
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (victim.isOnline()) {
                        plugin.getDraftManager().openDraftGUI(victim);
                    }
                }, 5L);
            }, 1L);
        }
    }

    private void handleCustomDrops(PlayerDeathEvent event) {
        List<ItemStack> allDrops = new ArrayList<>(event.getDrops());
        event.getDrops().clear();

        // Ensure inventory is cleared and not kept
        event.setKeepInventory(false);
        event.setKeepLevel(false);

        if (allDrops.isEmpty()) return;

        // --- FILTER OUT FREE ITEMS ---
        NamespacedKey freeItemKey = new NamespacedKey(plugin, "free_item");
        allDrops.removeIf(item -> {
            if (item == null || !item.hasItemMeta()) return false;
            return item.getItemMeta().getPersistentDataContainer().has(freeItemKey, PersistentDataType.BYTE);
        });
        // -----------------------------

        if (allDrops.isEmpty()) return;

        int vanillaDropCount = plugin.getConfig().getInt("death.vanilla-drops", 4);
        int draftedDropCount = plugin.getConfig().getInt("death.drafted-item-drops", 1);
        int totalDrops = vanillaDropCount + draftedDropCount;

        // Shuffle and pick items to drop
        Collections.shuffle(allDrops);

        int toDrop = Math.min(totalDrops, allDrops.size());
        for (int i = 0; i < toDrop; i++) {
            event.getDrops().add(allDrops.get(i));
        }
    }
}