package com.draftpvp.managers;

import com.draftpvp.DraftPvP;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CombatManager {

    private final DraftPvP plugin;
    private final Map<UUID, Long> combatTags = new HashMap<>();
    private int cleanupTaskId = -1;

    public CombatManager(DraftPvP plugin) {
        this.plugin = plugin;
        startCleanupTask();
    }

    public void tagPlayer(Player player) {
        long duration = plugin.getConfig().getInt("combat.tag-duration", 10) * 1000L;
        boolean wasTagged = isInCombat(player.getUniqueId());
        combatTags.put(player.getUniqueId(), System.currentTimeMillis() + duration);

        if (!wasTagged) {
            player.sendActionBar(LegacyComponentSerializer.legacyAmpersand().deserialize(
                "&c⚔ You are now in combat! Do not log out!"));
        }
    }

    public boolean isInCombat(UUID uuid) {
        Long expiry = combatTags.get(uuid);
        if (expiry == null) return false;
        if (System.currentTimeMillis() > expiry) {
            combatTags.remove(uuid);
            return false;
        }
        return true;
    }

    public void removeTag(UUID uuid) {
        combatTags.remove(uuid);
    }

    public long getRemainingCombatTime(UUID uuid) {
        Long expiry = combatTags.get(uuid);
        if (expiry == null) return 0;
        long remaining = expiry - System.currentTimeMillis();
        return Math.max(0, remaining);
    }

    private void startCleanupTask() {
        cleanupTaskId = new BukkitRunnable() {
            @Override
            public void run() {
                long now = System.currentTimeMillis();
                combatTags.entrySet().removeIf(entry -> {
                    if (now > entry.getValue()) {
                        Player player = Bukkit.getPlayer(entry.getKey());
                        if (player != null && player.isOnline()) {
                            player.sendActionBar(LegacyComponentSerializer.legacyAmpersand().deserialize(
                                "&a✔ You are no longer in combat."));
                        }
                        return true;
                    }
                    return false;
                });
            }
        }.runTaskTimer(plugin, 20L, 20L).getTaskId();
    }

    public void shutdown() {
        if (cleanupTaskId != -1) {
            Bukkit.getScheduler().cancelTask(cleanupTaskId);
        }
        combatTags.clear();
    }
}
