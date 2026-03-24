package com.draftpvp.listeners;

import com.draftpvp.DraftPvP;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.geysermc.floodgate.api.FloodgateApi;

public class PlayerJoinListener implements Listener {

    private final DraftPvP plugin;

    public PlayerJoinListener(DraftPvP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getPlayerData(player.getUniqueId());

        // Use a longer delay for Bedrock players to ensure the GUI has time to load.
        long delay = 1L; // Default delay for Java players
        if (Bukkit.getPluginManager().isPluginEnabled("floodgate")) {
            if (FloodgateApi.getInstance().isFloodgatePlayer(player.getUniqueId())) {
                delay = 40L; // 2-second delay for Bedrock players
            }
        }

        if (!player.hasPlayedBefore()) {
            player.sendMessage(Component.text("⚔ ", NamedTextColor.RED, TextDecoration.BOLD)
                .append(Component.text("Welcome to Draft-PvP!", NamedTextColor.GOLD, TextDecoration.BOLD)));
            player.sendMessage(Component.text("Opening your first Draft menu...", NamedTextColor.YELLOW));
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                plugin.getDraftManager().openDraftGUI(player);
            }
        }, delay);
    }
}
