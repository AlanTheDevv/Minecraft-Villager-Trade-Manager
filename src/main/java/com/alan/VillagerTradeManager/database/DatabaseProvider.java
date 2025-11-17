package com.alan.VillagerTradeManager.database;

import java.sql.Connection;
import java.util.concurrent.CompletableFuture;

public interface DatabaseProvider {
    DatabaseType getType();
    CompletableFuture<Connection> getConnection();
    boolean isConnected();
    void close();
    String getConnectionString();
    CompletableFuture<Boolean> testConnection();
    DatabaseCapabilities getCapabilities();
}

