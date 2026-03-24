package com.draftpvp.managers;

import com.draftpvp.DraftPvP;
import com.draftpvp.data.PlayerData;
import com.draftpvp.draft.DraftItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.UUID;

public class KillstreakManager {

    private final DraftPvP plugin;

    public KillstreakManager(DraftPvP plugin) {
        this.plugin = plugin;
    }

    public void processKill(Player killer, Player victim) {
        PlayerData killerData = plugin.getPlayerData(killer.getUniqueId());
        PlayerData victimData = plugin.getPlayerData(victim.getUniqueId());

        killerData.addKill();
        victimData.addDeath();

        int streak = killerData.getCurrentStreak();
        int legendaryKills = plugin.getConfig().getInt("killstreak.legendary-kills", 5);

        killer.sendMessage(Component.text("✦ ", NamedTextColor.GOLD)
            .append(Component.text("Kill! ", NamedTextColor.GREEN, TextDecoration.BOLD))
            .append(Component.text("Streak: " + streak, NamedTextColor.YELLOW))
            .append(Component.text(" | Total: " + killerData.getTotalKills(), NamedTextColor.GRAY)));

        if (streak == legendaryKills) {
            DraftItem reward = plugin.getDraftItemPool().getRandomEnhancedItem();
            if (reward != null) {
                killer.getInventory().addItem(reward.createItemStack());
                killer.sendMessage(Component.text("★ ", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD)
                    .append(Component.text("KILLSTREAK REWARD! ", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD))
                    .append(Component.text("You received a random enhanced item!", NamedTextColor.WHITE)));
                killerData.resetStreak(); // Reset streak after reward
            } else {
                 killer.sendMessage(Component.text("★ ", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD)
                    .append(Component.text("LEGENDARY UNLOCKED! ", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD))
                    .append(Component.text("Your next draft includes a Legendary slot!", NamedTextColor.WHITE)));
            }

            killer.playSound(killer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

            Bukkit.broadcast(Component.text("⚡ ", NamedTextColor.GOLD)
                .append(Component.text(killer.getName(), NamedTextColor.RED, TextDecoration.BOLD))
                .append(Component.text(" is on a ", NamedTextColor.YELLOW))
                .append(Component.text(streak + " killstreak!", NamedTextColor.RED, TextDecoration.BOLD)));
        } else if (streak > 0 && streak % 3 == 0) {
            killer.playSound(killer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.5f);
        }

        // Save periodically
        plugin.getDatabaseManager().savePlayerData(killerData);
        plugin.getDatabaseManager().savePlayerData(victimData);
    }

    public void resetStreak(UUID uuid) {
        PlayerData data = plugin.getPlayerData(uuid);
        data.resetStreak();
        plugin.getDatabaseManager().savePlayerData(data);
    }

    public boolean hasLegendaryAccess(UUID uuid) {
        PlayerData data = plugin.getPlayerData(uuid);
        return data.getCurrentStreak() >= plugin.getConfig().getInt("killstreak.legendary-kills", 5);
    }
}
