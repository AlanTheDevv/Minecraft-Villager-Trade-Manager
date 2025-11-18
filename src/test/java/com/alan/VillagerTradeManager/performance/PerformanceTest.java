package com.alan.VillagerTradeManager.performance;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.services.*;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Performance tests for the Villager Trade Manager services.
 * Tests execution times, memory usage, and throughput under various load conditions.
 */
public class PerformanceTest {

    @Mock
    private VillagerTradeManager plugin;

    @Mock
    private DatabaseService databaseService;

    @Mock
    private SettingsService settingsService;

    @Mock
    private Player player;

    @Mock
    private Villager villager;

    @Mock
    private World world;

    @Mock
    private Location location;

    @Mock
    private Block block;

    private StockService stockService;
    private ReputationService reputationService;
    private TradeEnhancementService enhancementService;
    private UUID playerUuid;
    private UUID villagerUuid;

    @Before
    public void setUp() throws DatabaseException {
        MockitoAnnotations.openMocks(this);

        playerUuid = UUID.randomUUID();
        villagerUuid = UUID.randomUUID();

        when(player.getUniqueId()).thenReturn(playerUuid);
        when(villager.getUniqueId()).thenReturn(villagerUuid);
        when(player.getLocation()).thenReturn(location);
        when(location.getWorld()).thenReturn(world);
        when(location.getBlock()).thenReturn(block);
        when(block.getType()).thenReturn(Material.COMPOSTER);

        // Mock settings service
        when(settingsService.getBooleanSetting(anyString())).thenReturn(true);
        when(settingsService.getIntSetting(anyString())).thenReturn(10);

        // Mock database operations with fast responses
        when(databaseService.executeUpdate(anyString(), any(), anyString())).thenReturn(0);
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenReturn(createMockStockData(5, 10, 0L, 0L, 0));
        // Mock async operations

        // Mock plugin config
        when(plugin.getConfig()).thenReturn(mock(org.bukkit.configuration.file.FileConfiguration.class));

        // Initialize services
        stockService = new StockService(plugin, databaseService, settingsService);
        reputationService = new ReputationService(plugin, databaseService);
        enhancementService = new TradeEnhancementService(plugin, databaseService,
            settingsService, reputationService, mock(TradeService.class));
    }

    @Test
    public void testStockServicePerformance_UnderLoad() {
        int iterations = 1000;
        long startTime = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            stockService.getCurrentStock(villager, "farmer", "trade_" + i);
            stockService.isTradeAvailable(villager, "farmer", "trade_" + i);
        }

        long endTime = System.nanoTime();
        long durationMs = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        // Should complete within reasonable time (allowing for test environment variability)
        assertTrue("Stock operations should complete within 2 seconds for " + iterations + " iterations",
            durationMs < 2000);

        double avgTimePerOperation = (double) durationMs / iterations;
        System.out.println("StockService performance: " + iterations + " operations in " + durationMs +
            "ms, avg " + String.format("%.3f", avgTimePerOperation) + "ms per operation");
    }

    @Test
    public void testEnhancementServicePerformance_UnderLoad() {
        int iterations = 500;
        Map<String, Object> context = new HashMap<>();

        // Setup some prerequisites for realistic testing
        for (int i = 0; i < 10; i++) {
            enhancementService.addTradePrerequisite("trade_" + i,
                TradeEnhancementService.PrerequisiteType.REPUTATION_BASED, "10", "Test prerequisite");
        }

        when(reputationService.getPlayerReputation(playerUuid)).thenReturn(50);

        long startTime = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            enhancementService.isTradeAvailable("trade_" + (i % 10), player, villager, context);
            enhancementService.getTradePrerequisites("trade_" + (i % 10));
        }

        long endTime = System.nanoTime();
        long durationMs = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        assertTrue("Enhancement operations should complete within 3 seconds for " + iterations + " iterations",
            durationMs < 3000);

        double avgTimePerOperation = (double) durationMs / iterations;
        System.out.println("EnhancementService performance: " + iterations + " operations in " + durationMs +
            "ms, avg " + String.format("%.3f", avgTimePerOperation) + "ms per operation");
    }

    @Test
    public void testCachePerformance_StockService() {
        int cacheWarmupIterations = 100;
        int testIterations = 1000;

        // Warm up cache
        for (int i = 0; i < cacheWarmupIterations; i++) {
            stockService.getCurrentStock(villager, "farmer", "cached_trade_" + i);
        }

        // Test cached performance
        long startTime = System.nanoTime();

        for (int i = 0; i < testIterations; i++) {
            stockService.getCurrentStock(villager, "farmer", "cached_trade_" + (i % cacheWarmupIterations));
        }

        long endTime = System.nanoTime();
        long durationMs = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        assertTrue("Cached operations should be very fast", durationMs < 500);

        double avgTimePerOperation = (double) durationMs / testIterations;
        System.out.println("StockService cache performance: " + testIterations + " cached operations in " + durationMs +
            "ms, avg " + String.format("%.4f", avgTimePerOperation) + "ms per operation");
    }

    @Test
    public void testMemoryUsage_UnderLoad() {
        Runtime runtime = Runtime.getRuntime();
        long initialMemory = runtime.totalMemory() - runtime.freeMemory();

        int iterations = 5000;

        // Perform operations that might allocate memory
        for (int i = 0; i < iterations; i++) {
            stockService.getCurrentStock(villager, "farmer", "memory_test_" + i);
            enhancementService.getTradePrerequisites("memory_test_" + i);
        }

        // Force garbage collection
        System.gc();
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        long finalMemory = runtime.totalMemory() - runtime.freeMemory();
        long memoryIncrease = finalMemory - initialMemory;

        // Memory increase should be reasonable (less than 50MB for test environment)
        assertTrue("Memory usage should not increase excessively: " + memoryIncrease + " bytes",
            memoryIncrease < 50 * 1024 * 1024);

        System.out.println("Memory usage test: " + iterations + " operations, memory increase: " +
            (memoryIncrease / 1024) + " KB");
    }

    @Test
    public void testConcurrentAccessPerformance() throws InterruptedException, ExecutionException, TimeoutException {
        int threadCount = 10;
        int operationsPerThread = 100;
        CompletableFuture<Void>[] futures = new CompletableFuture[threadCount];

        long startTime = System.nanoTime();

        // Launch concurrent operations
        for (int t = 0; t < threadCount; t++) {
            final int threadId = t;
            futures[t] = CompletableFuture.runAsync(() -> {
                for (int i = 0; i < operationsPerThread; i++) {
                    stockService.getCurrentStock(villager, "farmer", "concurrent_trade_" + threadId + "_" + i);
                    try {
                        enhancementService.getTradePrerequisites("concurrent_trade_" + threadId + "_" + i);
                    } catch (Exception e) {
                        // Ignore exceptions in performance test
                    }
                }
            });
        }

        // Wait for all operations to complete
        CompletableFuture.allOf(futures).get(10, TimeUnit.SECONDS);

        long endTime = System.nanoTime();
        long durationMs = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        int totalOperations = threadCount * operationsPerThread;
        assertTrue("Concurrent operations should complete within 5 seconds",
            durationMs < 5000);

        double avgTimePerOperation = (double) durationMs / totalOperations;
        System.out.println("Concurrent performance: " + totalOperations + " operations across " + threadCount +
            " threads in " + durationMs + "ms, avg " + String.format("%.3f", avgTimePerOperation) + "ms per operation");
    }

    @Test
    public void testDatabaseOperationLatency() throws DatabaseException {
        int iterations = 100;

        // Test database query latency
        long startTime = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            stockService.getCurrentStock(villager, "farmer", "latency_test_" + i);
        }

        long endTime = System.nanoTime();
        long durationMs = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        // Database operations should be reasonably fast (allowing for mock overhead)
        assertTrue("Database operations should complete within 1 second for " + iterations + " iterations",
            durationMs < 1000);

        double avgTimePerOperation = (double) durationMs / iterations;
        System.out.println("Database latency: " + iterations + " operations in " + durationMs +
            "ms, avg " + String.format("%.3f", avgTimePerOperation) + "ms per operation");
    }

    @Test
    public void testServiceStartupPerformance() throws DatabaseException {
        long startTime = System.nanoTime();

        // Create new service instances (simulating plugin startup)
        StockService newStockService = new StockService(plugin, databaseService, settingsService);
        ReputationService newReputationService = new ReputationService(plugin, databaseService);
        TradeEnhancementService newEnhancementService = new TradeEnhancementService(plugin, databaseService,
            settingsService, newReputationService, mock(TradeService.class));

        long endTime = System.nanoTime();
        long durationMs = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        // Service initialization should be fast
        assertTrue("Service initialization should complete within 500ms", durationMs < 500);

        System.out.println("Service startup performance: " + durationMs + "ms for 3 services");
    }

    @Test
    public void testCacheSizeLimits() {
        // Test that cache size limits are enforced
        Map<String, Object> initialStats = stockService.getCacheStatistics();
        int initialSize = (Integer) initialStats.get("stockCacheSize");

        // Add many entries to cache
        for (int i = 0; i < 15000; i++) {
            stockService.getCurrentStock(mock(Villager.class), "farmer", "cache_limit_test_" + i);
        }

        Map<String, Object> finalStats = stockService.getCacheStatistics();
        int finalSize = (Integer) finalStats.get("stockCacheSize");
        int maxSize = (Integer) finalStats.get("stockCacheMax");

        // Cache should not exceed maximum size
        assertTrue("Cache size should not exceed maximum", finalSize <= maxSize);
        assertTrue("Cache should have enforced size limits", finalSize < 15000);

        System.out.println("Cache size limit test: initial=" + initialSize + ", final=" + finalSize +
            ", max=" + maxSize);
    }

    @Test
    public void testBulkOperationPerformance() throws DatabaseException {
        int bulkSize = 1000;

        long startTime = System.nanoTime();

        // Perform bulk stock operations
        for (int i = 0; i < bulkSize; i++) {
            stockService.getCurrentStock(villager, "farmer", "bulk_test_" + i);
            stockService.getMaxStock(villager, "farmer", "bulk_test_" + i);
            stockService.isTradeAvailable(villager, "farmer", "bulk_test_" + i);
        }

        long endTime = System.nanoTime();
        long durationMs = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        assertTrue("Bulk operations should complete within 2 seconds", durationMs < 2000);

        double avgTimePerOperation = (double) durationMs / (bulkSize * 3); // 3 operations per iteration
        System.out.println("Bulk operation performance: " + (bulkSize * 3) + " operations in " + durationMs +
            "ms, avg " + String.format("%.3f", avgTimePerOperation) + "ms per operation");
    }

    @Test
    public void testErrorHandlingPerformance() {
        int iterations = 1000;

        // Test performance when database operations fail
        try {
            when(databaseService.executeQuery(anyString(), any(), anyString()))
                .thenThrow(new RuntimeException("Simulated database error"));
        } catch (Exception e) {
            // Handle mock setup
        }

        long startTime = System.nanoTime();

        // Operations should handle errors gracefully without significant performance impact
        for (int i = 0; i < iterations; i++) {
            try {
                stockService.getCurrentStock(villager, "farmer", "error_test_" + i);
            } catch (Exception e) {
                // Expected in error scenario
            }
        }

        long endTime = System.nanoTime();
        long durationMs = TimeUnit.NANOSECONDS.toMillis(endTime - startTime);

        // Error handling should not be excessively slow
        assertTrue("Error handling should complete within 2 seconds for " + iterations + " iterations",
            durationMs < 2000);

        System.out.println("Error handling performance: " + iterations + " error operations in " + durationMs + "ms");
    }

    /**
     * Helper method to create mock stock data
     */
    private Object createMockStockData(int currentStock, int maxStock, long lastUsed, long lastRestocked, int totalUsed) {
        return new Object() {
            public int getCurrentStock() { return currentStock; }
            public int getMaxStock() { return maxStock; }
            public long getLastUsed() { return lastUsed; }
            public long getLastRestocked() { return lastRestocked; }
            public int getTotalUsed() { return totalUsed; }
        };
    }
}