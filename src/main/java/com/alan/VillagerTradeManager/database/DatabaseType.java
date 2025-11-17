package com.alan.VillagerTradeManager.database;


public enum DatabaseType {
    SQLITE("SQLite", "Local file-based database"),
    SUPABASE("Supabase", "Cloud PostgreSQL via REST API"),
    POSTGRESQL("PostgreSQL", "Direct PostgreSQL database connection");

    private final String displayName;
    private final String description;

    DatabaseType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isLocal() {
        return this == SQLITE;
    }

    public boolean isCloud() {
        return this == SUPABASE;
    }

    @Override
    public String toString() {
        return displayName;
    }
}

