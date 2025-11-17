package com.alan.VillagerTradeManager.database;


public class ConnectionException extends DatabaseException {

    public ConnectionException(String message) {
        super(message);
    }

    public ConnectionException(String message, Throwable cause) {
        super(message, cause);
    }

    public ConnectionException(String message, DatabaseType databaseType, String operation) {
        super(message, databaseType, operation);
    }

    public ConnectionException(String message, DatabaseType databaseType, String operation, Throwable cause) {
        super(message, databaseType, operation, cause);
    }
}

