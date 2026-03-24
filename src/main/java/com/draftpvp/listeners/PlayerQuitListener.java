package com.draftpvp.listeners;

import com.draftpvp.DraftPvP;
import com.draftpvp.data.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class PlayerQuitListener implements Listener {

    private final DraftPvP plugin;

    public PlayerQuitListener(DraftPvP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        // Combat logging check
        if (plugin.getConfig().getBoolean("combat.kill-on-combat-log", true) &&
            plugin.getCombatManager().isInCombat(uuid)) {

            // Kill the player (combat log)
            player.setHealth(0);
            player.getInventory().clear();

            Bukkit.broadcast(Component.text("☠ ", NamedTextColor.RED)
                .append(Component.text(player.getName(), NamedTextColor.RED))
                .append(Component.text(" combat logged! Items destroyed.", NamedTextColor.GRAY)));
        }

        // Reset streak on disconnect
        if (plugin.getConfig().getBoolean("killstreak.reset-on-disconnect", true)) {
            plugin.getKillstreakManager().resetStreak(uuid);
        }

        // Cancel any active draft session
        plugin.getDraftManager().cancelSession(uuid);

        // Remove combat tag
        plugin.getCombatManager().removeTag(uuid);

        // Save data
        PlayerData data = plugin.getPlayerData(uuid);
        plugin.getDatabaseManager().savePlayerData(data);
    }
}
