package com.draftpvp.data;

import java.util.UUID;

public class PlayerData {

    private final UUID uuid;
    private int totalKills;
    private int totalDeaths;
    private int currentStreak;
    private int bestStreak;

    public PlayerData(UUID uuid) {
        this.uuid = uuid;
        this.totalKills = 0;
        this.totalDeaths = 0;
        this.currentStreak = 0;
        this.bestStreak = 0;
    }

    public PlayerData(UUID uuid, int totalKills, int totalDeaths, int currentStreak, int bestStreak) {
        this.uuid = uuid;
        this.totalKills = totalKills;
        this.totalDeaths = totalDeaths;
        this.currentStreak = currentStreak;
        this.bestStreak = bestStreak;
    }

    public UUID getUuid() {
        return uuid;
    }

    public int getTotalKills() {
        return totalKills;
    }

    public void addKill() {
        totalKills++;
        currentStreak++;
        if (currentStreak > bestStreak) {
            bestStreak = currentStreak;
        }
    }

    public void addDeath() {
        totalDeaths++;
        currentStreak = 0;
    }

    public int getTotalDeaths() {
        return totalDeaths;
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public void resetStreak() {
        currentStreak = 0;
    }

    public int getBestStreak() {
        return bestStreak;
    }

    public void setTotalKills(int totalKills) {
        this.totalKills = totalKills;
    }

    public void setTotalDeaths(int totalDeaths) {
        this.totalDeaths = totalDeaths;
    }

    public void setCurrentStreak(int currentStreak) {
        this.currentStreak = currentStreak;
    }

    public void setBestStreak(int bestStreak) {
        this.bestStreak = bestStreak;
    }
}
