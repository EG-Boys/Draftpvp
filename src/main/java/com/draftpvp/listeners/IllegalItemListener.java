package com.draftpvp.listeners;

import com.draftpvp.DraftPvP;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class IllegalItemListener implements Listener {

    private final DraftPvP plugin;

    public IllegalItemListener(DraftPvP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        ItemStack item = event.getItem().getItemStack();
        if (plugin.getDraftItemPool().isIllegal(item.getType())) {
            event.setCancelled(true);
            event.getItem().remove();
            player.sendMessage(Component.text("✘ Illegal item removed: " + item.getType().name(), NamedTextColor.RED));
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        ItemStack current = event.getCurrentItem();
        if (current != null && plugin.getDraftItemPool().isIllegal(current.getType())) {
            event.setCancelled(true);
            event.setCurrentItem(null);
            player.sendMessage(Component.text("✘ Illegal item removed: " + current.getType().name(), NamedTextColor.RED));
        }
    }
}
