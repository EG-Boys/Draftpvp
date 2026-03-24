// ============================================
// FILE: src/main/java/com/draftpvp/DraftPvP.java
// ============================================
package com.draftpvp;

import com.draftpvp.commands.DraftPvPCommand;
import com.draftpvp.commands.DraftPvPTabCompleter;
import com.draftpvp.data.DatabaseManager;
import com.draftpvp.data.PlayerData;
import com.draftpvp.draft.DraftItemPool;
import com.draftpvp.draft.DraftManager;
import com.draftpvp.listeners.*;
import com.draftpvp.managers.CombatManager;
import com.draftpvp.managers.KillstreakManager;
import com.draftpvp.managers.SpawnManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DraftPvP extends JavaPlugin {

    private static DraftPvP instance;
    private DatabaseManager databaseManager;
    private DraftItemPool draftItemPool;
    private DraftManager draftManager;
    private CombatManager combatManager;
    private KillstreakManager killstreakManager;
    private SpawnManager spawnManager;
    private final Map<UUID, PlayerData> playerDataCache = new HashMap<>();

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        this.databaseManager = new DatabaseManager(this);
        this.draftItemPool = new DraftItemPool(this);
        this.spawnManager = new SpawnManager(this);
        this.combatManager = new CombatManager(this);
        this.killstreakManager = new KillstreakManager(this);
        this.draftManager = new DraftManager(this);

        registerListeners();
        registerCommands();

        getLogger().info("DraftPvP has been enabled!");
    }

    @Override
    public void onDisable() {
        if (combatManager != null) {
            combatManager.shutdown();
        }
        if (draftManager != null) {
            draftManager.shutdown();
        }
        for (PlayerData data : playerDataCache.values()) {
            databaseManager.savePlayerData(data);
        }
        playerDataCache.clear();
        if (databaseManager != null) {
            databaseManager.close();
        }
        getLogger().info("DraftPvP has been disabled!");
    }

    private void registerListeners() {
        Bukkit.getPluginManager().registerEvents(new PlayerJoinListener(this), this);
        Bukkit.getPluginManager().registerEvents(new PlayerDeathListener(this), this);
        Bukkit.getPluginManager().registerEvents(new PlayerQuitListener(this), this);
        Bukkit.getPluginManager().registerEvents(new DraftGUIListener(this), this);
        Bukkit.getPluginManager().registerEvents(new CombatListener(this), this);
        Bukkit.getPluginManager().registerEvents(new RespawnListener(this), this);
        Bukkit.getPluginManager().registerEvents(new IllegalItemListener(this), this);
    }

    private void registerCommands() {
        PluginCommand cmd = getCommand("dpvp");
        if (cmd != null) {
            cmd.setExecutor(new DraftPvPCommand(this));
            cmd.setTabCompleter(new DraftPvPTabCompleter());
        }
    }

    public void reloadPlugin() {
        reloadConfig();
        draftItemPool.reload();
        getLogger().info("DraftPvP configuration reloaded!");
    }

    public static DraftPvP getInstance() {
        return instance;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public DraftItemPool getDraftItemPool() {
        return draftItemPool;
    }

    public DraftManager getDraftManager() {
        return draftManager;
    }

    public CombatManager getCombatManager() {
        return combatManager;
    }

    public KillstreakManager getKillstreakManager() {
        return killstreakManager;
    }

    public SpawnManager getSpawnManager() {
        return spawnManager;
    }

    public PlayerData getPlayerData(UUID uuid) {
        return playerDataCache.computeIfAbsent(uuid, id -> {
            PlayerData data = databaseManager.loadPlayerData(id);
            return data != null ? data : new PlayerData(id);
        });
    }

    public Map<UUID, PlayerData> getPlayerDataCache() {
        return playerDataCache;
    }
}
