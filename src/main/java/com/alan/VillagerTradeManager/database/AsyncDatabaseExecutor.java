package com.alan.VillagerTradeManager.database;

import org.bukkit.plugin.Plugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;


public class AsyncDatabaseExecutor {

    private final Plugin plugin;
    private final ExecutorService databaseExecutor;
    private final int threadPoolSize;

    public AsyncDatabaseExecutor(Plugin plugin, int threadPoolSize) {
        this.plugin = plugin;
        this.threadPoolSize = threadPoolSize;
        this.databaseExecutor = Executors.newFixedThreadPool(threadPoolSize);
        plugin.getLogger().info("Async Database Executor started (" + threadPoolSize + " threads)");
    }

    
    public void executeAsync(Runnable operation) {
        databaseExecutor.execute(() -> {
            try {
                operation.run();
        } catch (Exception e) {
            plugin.getLogger().severe("Async database operation failed: " + e.getMessage());
            if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                plugin.getLogger().warning("Stack trace: " + e);
            }
        }
        });
    }

    
    public <T> CompletableFuture<T> queryAsync(Function<Connection, T> queryFunction, Connection connection) {
        return CompletableFuture.supplyAsync(() -> queryFunction.apply(connection), databaseExecutor);
    }

    
    public void shutdown() {
        plugin.getLogger().info("Shutting down Async Database Executor...");
        databaseExecutor.shutdown();
        try {
            if (!databaseExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Database executor did not terminate in time, forcing shutdown");
                databaseExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            plugin.getLogger().severe("Interrupted while shutting down database executor: " + e.getMessage());
            databaseExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        plugin.getLogger().info("Async Database Executor shutdown complete");
    }

    public int getThreadPoolSize() {
        return threadPoolSize;
    }
}

