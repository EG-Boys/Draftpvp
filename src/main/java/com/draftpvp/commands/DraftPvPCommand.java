package com.draftpvp.commands;

import com.draftpvp.DraftPvP;
import com.draftpvp.data.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class DraftPvPCommand implements CommandExecutor {

    private final DraftPvP plugin;

    public DraftPvPCommand(DraftPvP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> handleReload(sender);
            case "stats" -> handleStats(sender, args);
            case "spectate" -> handleSpectate(sender);
            case "setspawn" -> handleSetSpawn(sender);
            default -> sendHelp(sender);
        }

        return true;
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("draftpvp.admin")) {
            sender.sendMessage(Component.text("✘ No permission!", NamedTextColor.RED));
            return;
        }

        plugin.reloadPlugin();
        sender.sendMessage(Component.text("✔ DraftPvP configuration reloaded!", NamedTextColor.GREEN));
    }

    private void handleStats(CommandSender sender, String[] args) {
        if (!sender.hasPermission("draftpvp.stats")) {
            sender.sendMessage(Component.text("✘ No permission!", NamedTextColor.RED));
            return;
        }

        Player target;
        if (args.length > 1) {
            target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(Component.text("✘ Player not found: " + args[1], NamedTextColor.RED));
                return;
            }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            sender.sendMessage(Component.text("✘ Specify a player name!", NamedTextColor.RED));
            return;
        }

        UUID uuid = target.getUniqueId();
        PlayerData data = plugin.getPlayerData(uuid);

        sender.sendMessage(Component.text("═══════════════════════", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("  ⚔ Stats: ", NamedTextColor.GOLD, TextDecoration.BOLD)
            .append(Component.text(target.getName(), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("═══════════════════════", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("  Kills: ", NamedTextColor.GRAY)
            .append(Component.text(String.valueOf(data.getTotalKills()), NamedTextColor.GREEN)));
        sender.sendMessage(Component.text("  Deaths: ", NamedTextColor.GRAY)
            .append(Component.text(String.valueOf(data.getTotalDeaths()), NamedTextColor.RED)));

        double kdr = data.getTotalDeaths() > 0 ?
            (double) data.getTotalKills() / data.getTotalDeaths() : data.getTotalKills();
        sender.sendMessage(Component.text("  K/D Ratio: ", NamedTextColor.GRAY)
            .append(Component.text(String.format("%.2f", kdr), NamedTextColor.YELLOW)));

        sender.sendMessage(Component.text("  Current Streak: ", NamedTextColor.GRAY)
            .append(Component.text(String.valueOf(data.getCurrentStreak()), NamedTextColor.AQUA)));
        sender.sendMessage(Component.text("  Best Streak: ", NamedTextColor.GRAY)
            .append(Component.text(String.valueOf(data.getBestStreak()), NamedTextColor.LIGHT_PURPLE)));
        sender.sendMessage(Component.text("═══════════════════════", NamedTextColor.GOLD));
    }

    private void handleSpectate(CommandSender sender) {
        if (!sender.hasPermission("draftpvp.admin")) {
            sender.sendMessage(Component.text("✘ No permission! Admin only.", NamedTextColor.RED));
            return;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("✘ Only players can use this!", NamedTextColor.RED));
            return;
        }

        if (player.getGameMode() == GameMode.SPECTATOR) {
            player.setGameMode(GameMode.SURVIVAL);
            player.sendMessage(Component.text("✔ Spectator mode disabled.", NamedTextColor.GREEN));
        } else {
            // Cancel any draft session
            plugin.getDraftManager().cancelSession(player.getUniqueId());
            plugin.getCombatManager().removeTag(player.getUniqueId());
            player.setGameMode(GameMode.SPECTATOR);
            player.sendMessage(Component.text("✔ Spectator mode enabled.", NamedTextColor.GREEN));
        }
    }

    private void handleSetSpawn(CommandSender sender) {
        if (!sender.hasPermission("draftpvp.admin")) {
            sender.sendMessage(Component.text("✘ No permission!", NamedTextColor.RED));
            return;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("✘ Only players can use this!", NamedTextColor.RED));
            return;
        }

        player.getWorld().setSpawnLocation(player.getLocation());
        plugin.getConfig().set("spawn.world", player.getWorld().getName());
        plugin.saveConfig();

        sender.sendMessage(Component.text("✔ World spawn set to your location! Config updated.", NamedTextColor.GREEN));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("═══════════════════════", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("  ⚔ DraftPvP Commands", NamedTextColor.GOLD, TextDecoration.BOLD));
        sender.sendMessage(Component.text("═══════════════════════", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("  /dpvp stats [player]", NamedTextColor.YELLOW)
            .append(Component.text(" - View kill stats", NamedTextColor.GRAY)));

        if (sender.hasPermission("draftpvp.admin")) {
            sender.sendMessage(Component.text("  /dpvp reload", NamedTextColor.YELLOW)
                .append(Component.text(" - Reload config", NamedTextColor.GRAY)));
            sender.sendMessage(Component.text("  /dpvp spectate", NamedTextColor.YELLOW)
                .append(Component.text(" - Toggle spectator", NamedTextColor.GRAY)));
            sender.sendMessage(Component.text("  /dpvp setspawn", NamedTextColor.YELLOW)
                .append(Component.text(" - Set world spawn reference", NamedTextColor.GRAY)));
        }
        sender.sendMessage(Component.text("═══════════════════════", NamedTextColor.GOLD));
    }
}
