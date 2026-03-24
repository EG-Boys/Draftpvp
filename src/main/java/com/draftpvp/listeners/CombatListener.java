package com.draftpvp.listeners;

import com.draftpvp.DraftPvP;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class CombatListener implements Listener {

    private final DraftPvP plugin;

    public CombatListener(DraftPvP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        Player attacker = null;
        Player victim = null;

        if (event.getDamager() instanceof Player p) {
            attacker = p;
        } else if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            attacker = p;
        }

        if (event.getEntity() instanceof Player p) {
            victim = p;
        }

        if (attacker == null || victim == null) return;
        if (attacker.equals(victim)) return;

        // Don't allow hitting frozen/drafting players
        if (plugin.getDraftManager().isFrozen(victim.getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        // Don't allow drafting players to hit others
        if (plugin.getDraftManager().isFrozen(attacker.getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        // Tag both players
        plugin.getCombatManager().tagPlayer(attacker);
        plugin.getCombatManager().tagPlayer(victim);
    }
}
