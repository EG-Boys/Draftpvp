package com.draftpvp.data;

import com.draftpvp.DraftPvP;

import java.io.File;
import java.sql.*;
import java.util.UUID;

public class DatabaseManager {

    private final DraftPvP plugin;
    private Connection connection;

    public DatabaseManager(DraftPvP plugin) {
        this.plugin = plugin;
        initDatabase();
    }

    private void initDatabase() {
        try {
            File dbFile = new File(plugin.getDataFolder(), "playerdata.db");
            if (!dbFile.getParentFile().exists()) {
                dbFile.getParentFile().mkdirs();
            }
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());

            try (Statement stmt = connection.createStatement()) {
                stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS player_data (" +
                    "uuid TEXT PRIMARY KEY, " +
                    "total_kills INTEGER DEFAULT 0, " +
                    "total_deaths INTEGER DEFAULT 0, " +
                    "current_streak INTEGER DEFAULT 0, " +
                    "best_streak INTEGER DEFAULT 0" +
                    ")"
                );
            }
            plugin.getLogger().info("SQLite database initialized successfully.");
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public PlayerData loadPlayerData(UUID uuid) {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT * FROM player_data WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new PlayerData(
                    uuid,
                    rs.getInt("total_kills"),
                    rs.getInt("total_deaths"),
                    rs.getInt("current_streak"),
                    rs.getInt("best_streak")
                );
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load player data: " + e.getMessage());
        }
        return null;
    }

    public void savePlayerData(PlayerData data) {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT OR REPLACE INTO player_data (uuid, total_kills, total_deaths, current_streak, best_streak) " +
                "VALUES (?, ?, ?, ?, ?)")) {
            ps.setString(1, data.getUuid().toString());
            ps.setInt(2, data.getTotalKills());
            ps.setInt(3, data.getTotalDeaths());
            ps.setInt(4, data.getCurrentStreak());
            ps.setInt(5, data.getBestStreak());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to save player data: " + e.getMessage());
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                plugin.getLogger().info("Database connection closed.");
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to close database: " + e.getMessage());
        }
    }
}
