package com.alan.VillagerTradeManager.hooks;

import org.bukkit.entity.Villager;

/**
 * Data container for stock change event information passed to external hooks.
 */
public class StockEventData {

    private final Villager villager;
    private final String profession;
    private final String tradeId;
    private final int oldStock;
    private final int newStock;
    private final String changeReason;
    private final long timestamp;

    public StockEventData(Villager villager, String profession, String tradeId,
                         int oldStock, int newStock, String changeReason) {
        this.villager = villager;
        this.profession = profession;
        this.tradeId = tradeId;
        this.oldStock = oldStock;
        this.newStock = newStock;
        this.changeReason = changeReason;
        this.timestamp = System.currentTimeMillis();
    }

    public Villager getVillager() {
        return villager;
    }

    public String getProfession() {
        return profession;
    }

    public String getTradeId() {
        return tradeId;
    }

    public int getOldStock() {
        return oldStock;
    }

    public int getNewStock() {
        return newStock;
    }

    public int getStockChange() {
        return newStock - oldStock;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getVillagerId() {
        return villager.getUniqueId().toString();
    }

    public boolean isStockIncrease() {
        return newStock > oldStock;
    }

    public boolean isStockDecrease() {
        return newStock < oldStock;
    }

    public boolean isOutOfStock() {
        return newStock <= 0;
    }
}