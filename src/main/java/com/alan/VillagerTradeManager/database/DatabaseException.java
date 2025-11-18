package com.alan.VillagerTradeManager.database;

import com.alan.VillagerTradeManager.exception.VillagerTradeException;

public class DatabaseException extends VillagerTradeException {

    private final DatabaseType databaseType;
    private final String operation;

    public DatabaseException(String message) {
        super(message, "Database", null, false);
        this.databaseType = null;
        this.operation = null;
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, "Database", null, false, cause);
        this.databaseType = null;
        this.operation = null;
    }

    public DatabaseException(String message, DatabaseType databaseType, String operation) {
        super(message, "Database", operation, false);
        this.databaseType = databaseType;
        this.operation = operation;
    }

    public DatabaseException(String message, DatabaseType databaseType, String operation, Throwable cause) {
        super(message, "Database", operation, false, cause);
        this.databaseType = databaseType;
        this.operation = operation;
    }

    public DatabaseType getDatabaseType() {
        return databaseType;
    }

    public String getOperation() {
        return operation;
    }

    @Override
    public String getMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append(super.getMessage());
        if (databaseType != null) {
            sb.append(" [Database: ").append(databaseType.getDisplayName()).append("]");
        }
        if (operation != null) {
            sb.append(" [Operation: ").append(operation).append("]");
        }
        return sb.toString();
    }
}

