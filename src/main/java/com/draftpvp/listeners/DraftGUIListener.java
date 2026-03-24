package com.draftpvp.listeners;

import com.draftpvp.DraftPvP;
import com.draftpvp.draft.DraftManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerMoveEvent;

public class DraftGUIListener implements Listener {

    private final DraftPvP plugin;

    public DraftGUIListener(DraftPvP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = event.getView().getTitle();
        if (!title.equals(DraftManager.DRAFT_GUI_TITLE)) return;

        event.setCancelled(true);

        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        plugin.getDraftManager().handleClick(player, event.getRawSlot());
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;

        String title = event.getView().getTitle();
        if (!title.equals(DraftManager.DRAFT_GUI_TITLE)) return;

        // If they still have a session, reopen the GUI (prevent escaping)
        if (plugin.getDraftManager().hasDraftSession(player.getUniqueId())) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline() && plugin.getDraftManager().hasDraftSession(player.getUniqueId())) {
                    plugin.getDraftManager().getSession(player.getUniqueId());
                    // Reopen - rebuild inventory
                    plugin.getDraftManager().finishDraft(player, true);
                }
            }, 1L);
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (plugin.getDraftManager().isFrozen(event.getPlayer().getUniqueId())) {
            if (event.getFrom().getBlockX() != event.getTo().getBlockX() ||
                event.getFrom().getBlockY() != event.getTo().getBlockY() ||
                event.getFrom().getBlockZ() != event.getTo().getBlockZ()) {
                event.setCancelled(true);
            }
        }
    }
}
