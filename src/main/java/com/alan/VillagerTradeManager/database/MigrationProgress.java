package com.alan.VillagerTradeManager.database;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;


public class MigrationProgress {
    private final long startTime;
    private volatile String status;
    private volatile String currentTable;
    private final AtomicInteger totalTables;
    private final AtomicInteger completedTables;
    private final AtomicInteger totalRecords;
    private final AtomicInteger currentRecords;
    private final AtomicLong totalRecordsMigrated;

    public MigrationProgress() {
        this.startTime = System.currentTimeMillis();
        this.status = "Initializing...";
        this.totalTables = new AtomicInteger(0);
        this.completedTables = new AtomicInteger(0);
        this.totalRecords = new AtomicInteger(0);
        this.currentRecords = new AtomicInteger(0);
        this.totalRecordsMigrated = new AtomicLong(0);
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public void setCurrentTable(String currentTable) {
        this.currentTable = currentTable;
    }

    public String getCurrentTable() {
        return currentTable;
    }

    public void setTotalTables(int totalTables) {
        this.totalTables.set(totalTables);
    }

    public int getTotalTables() {
        return totalTables.get();
    }

    public void incrementCompletedTables() {
        completedTables.incrementAndGet();
    }

    public int getCompletedTables() {
        return completedTables.get();
    }

    public void setTotalRecords(int totalRecords) {
        this.totalRecords.set(totalRecords);
    }

    public int getTotalRecords() {
        return totalRecords.get();
    }

    public void setCurrentRecords(int currentRecords) {
        this.currentRecords.set(currentRecords);
    }

    public int getCurrentRecords() {
        return currentRecords.get();
    }

    public void addMigratedRecords(int count) {
        totalRecordsMigrated.addAndGet(count);
    }

    public long getTotalRecordsMigrated() {
        return totalRecordsMigrated.get();
    }

    public long getElapsedTimeMs() {
        return System.currentTimeMillis() - startTime;
    }

    public double getOverallProgress() {
        int total = getTotalTables();
        if (total == 0) return 0.0;

        int completed = getCompletedTables();
        double tableProgress = (double) completed / total;

        
        if (currentTable != null && getTotalRecords() > 0) {
            double currentTableProgress = (double) getCurrentRecords() / getTotalRecords();
            tableProgress += currentTableProgress / total;
        }

        return Math.min(tableProgress * 100.0, 100.0);
    }

    public long getEstimatedTimeRemainingMs() {
        long elapsed = getElapsedTimeMs();
        double progress = getOverallProgress() / 100.0;

        if (progress <= 0.0 || elapsed <= 0) {
            return -1; 
        }

        double remainingProgress = 1.0 - progress;
        return (long) (elapsed / progress * remainingProgress);
    }

    public String getFormattedProgress() {
        return String.format("%.1f%% complete (%d/%d tables, %d records migrated)",
            getOverallProgress(),
            getCompletedTables(),
            getTotalTables(),
            getTotalRecordsMigrated());
    }

    public String getFormattedTimeRemaining() {
        long remaining = getEstimatedTimeRemainingMs();
        if (remaining < 0) {
            return "Calculating...";
        } else if (remaining < 1000) {
            return "< 1 second";
        } else if (remaining < 60000) {
            return String.format("%.1f seconds", remaining / 1000.0);
        } else if (remaining < 3600000) {
            return String.format("%.1f minutes", remaining / 60000.0);
        } else {
            return String.format("%.1f hours", remaining / 3600000.0);
        }
    }

    @Override
    public String toString() {
        return String.format("Migration Progress: %s | %s | ETA: %s",
            getStatus(),
            getFormattedProgress(),
            getFormattedTimeRemaining());
    }
}

