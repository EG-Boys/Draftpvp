package com.draftpvp.listeners;

import com.draftpvp.DraftPvP;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;

public class RespawnListener implements Listener {

    private final DraftPvP plugin;

    public RespawnListener(DraftPvP plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        // The draft manager handles teleportation after draft is complete.
        // The respawn location here doesn't matter much since they'll be frozen + teleported.
    }
}
