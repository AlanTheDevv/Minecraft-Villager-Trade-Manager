package com.alan.VillagerTradeManager.database;


public class MigrationException extends DatabaseException {

    public MigrationException(String message) {
        super(message);
    }

    public MigrationException(String message, Throwable cause) {
        super(message, cause);
    }

    public MigrationException(String message, DatabaseType databaseType, String operation) {
        super(message, databaseType, operation);
    }

    public MigrationException(String message, DatabaseType databaseType, String operation, Throwable cause) {
        super(message, databaseType, operation, cause);
    }
}

