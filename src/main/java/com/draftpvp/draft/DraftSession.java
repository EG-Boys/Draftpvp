package com.draftpvp.draft;

import java.util.*;

public class DraftSession {

    private final UUID playerUuid;
    private final int budget;
    private int spentPoints;
    private final Map<Integer, DraftItem> slotItems;
    private final List<DraftItem> selectedItems;
    private final boolean hasLegendarySlot;
    private DraftItem legendaryItem;
    private long startTime;
    private int taskId = -1;

    public DraftSession(UUID playerUuid, int budget, boolean hasLegendarySlot) {
        this.playerUuid = playerUuid;
        this.budget = budget;
        this.spentPoints = 0;
        this.slotItems = new HashMap<>();
        this.selectedItems = new ArrayList<>();
        this.hasLegendarySlot = hasLegendarySlot;
        this.startTime = System.currentTimeMillis();
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public int getBudget() {
        return budget;
    }

    public int getRemainingPoints() {
        return budget - spentPoints;
    }

    public int getSpentPoints() {
        return spentPoints;
    }

    public boolean canAfford(DraftItem item) {
        return item.getCost() <= getRemainingPoints();
    }

    public boolean purchaseItem(DraftItem item) {
        if (!canAfford(item)) return false;
        spentPoints += item.getCost();
        selectedItems.add(item);
        return true;
    }

    public Map<Integer, DraftItem> getSlotItems() {
        return slotItems;
    }

    public void setSlotItem(int slot, DraftItem item) {
        slotItems.put(slot, item);
    }

    public DraftItem getSlotItem(int slot) {
        return slotItems.get(slot);
    }

    public List<DraftItem> getSelectedItems() {
        return selectedItems;
    }

    public boolean hasLegendarySlot() {
        return hasLegendarySlot;
    }

    public DraftItem getLegendaryItem() {
        return legendaryItem;
    }

    public void setLegendaryItem(DraftItem legendaryItem) {
        this.legendaryItem = legendaryItem;
    }

    public long getStartTime() {
        return startTime;
    }

    public int getTaskId() {
        return taskId;
    }

    public void setTaskId(int taskId) {
        this.taskId = taskId;
    }
}
