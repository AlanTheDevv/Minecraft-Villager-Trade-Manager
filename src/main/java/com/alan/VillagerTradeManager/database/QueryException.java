package com.alan.VillagerTradeManager.database;


public class QueryException extends DatabaseException {

    public QueryException(String message) {
        super(message);
    }

    public QueryException(String message, Throwable cause) {
        super(message, cause);
    }

    public QueryException(String message, DatabaseType databaseType, String operation) {
        super(message, databaseType, operation);
    }

    public QueryException(String message, DatabaseType databaseType, String operation, Throwable cause) {
        super(message, databaseType, operation, cause);
    }
}

