package com.alan.VillagerTradeManager.database;


public class MigrationResult {
    private final boolean success;
    private final String errorMessage;
    private final int recordsMigrated;
    private final long durationMs;

    private MigrationResult(boolean success, String errorMessage, int recordsMigrated, long durationMs) {
        this.success = success;
        this.errorMessage = errorMessage;
        this.recordsMigrated = recordsMigrated;
        this.durationMs = durationMs;
    }

    public static MigrationResult success(int recordsMigrated) {
        return new MigrationResult(true, null, recordsMigrated, 0);
    }

    public static MigrationResult failure(String errorMessage) {
        return new MigrationResult(false, errorMessage, 0, 0);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public int getRecordsMigrated() {
        return recordsMigrated;
    }

    public long getDurationMs() {
        return durationMs;
    }

    @Override
    public String toString() {
        if (success) {
            return String.format("Migration successful: %d records migrated", recordsMigrated);
        } else {
            return String.format("Migration failed: %s", errorMessage);
        }
    }
}

