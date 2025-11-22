package com.alan.VillagerTradeManager.model;
public class CustomTradeDefinition {
    private final String itemType;
    private final int quantity;
    private final int emeraldCost;
    private final long createdAt;
    public CustomTradeDefinition(String itemType, int quantity, int emeraldCost, long createdAt) {
        this.itemType = itemType;
        this.quantity = quantity;
        this.emeraldCost = emeraldCost;
        this.createdAt = createdAt;
    }
    public CustomTradeDefinition(String itemType, int quantity, int emeraldCost) {
        this(itemType, quantity, emeraldCost, System.currentTimeMillis());
    }
    public String getItemType() {
        return itemType;
    }
    public int getQuantity() {
        return quantity;
    }
    public int getEmeraldCost() {
        return emeraldCost;
    }
    public long getCreatedAt() {
        return createdAt;
    }
    public String getTradeId() {
        return itemType.toLowerCase() + "_" + quantity;
    }
    @Override
    public String toString() {
        return quantity + "x " + itemType + " for " + emeraldCost + " emeralds";
    }
}
