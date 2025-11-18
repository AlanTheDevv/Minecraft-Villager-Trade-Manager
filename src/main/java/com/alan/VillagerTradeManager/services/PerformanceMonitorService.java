package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.Map;


public class PerformanceMonitorService {

    private final VillagerTradeManager plugin;
    private final TaskScheduler taskScheduler;

    
    private final AtomicLong totalTradeDetections = new AtomicLong(0);
    private final AtomicLong totalHashComputations = new AtomicLong(0);
    private final AtomicLong hashCacheHits = new AtomicLong(0);
    private final AtomicLong hashCacheMisses = new AtomicLong(0);
    private final AtomicLong tradeProcessingTime = new AtomicLong(0);
    private final AtomicLong databaseBatchOperations = new AtomicLong(0);
    private final AtomicLong databaseSingleOperations = new AtomicLong(0);

    
    private final Map<String, Long> performanceMetrics = new ConcurrentHashMap<>();

    public PerformanceMonitorService(VillagerTradeManager plugin, TaskScheduler taskScheduler) {
        this.plugin = plugin;
        this.taskScheduler = taskScheduler;
        startMetricsReporting();
    }

    
    public void recordTradeDetection(long processingTimeMs) {
        totalTradeDetections.incrementAndGet();
        tradeProcessingTime.addAndGet(processingTimeMs);
    }

    
    public void recordHashComputation(boolean wasCacheHit) {
        totalHashComputations.incrementAndGet();
        if (wasCacheHit) {
            hashCacheHits.incrementAndGet();
        } else {
            hashCacheMisses.incrementAndGet();
        }
    }

    
    public void recordDatabaseOperation(boolean wasBatch) {
        if (wasBatch) {
            databaseBatchOperations.incrementAndGet();
        } else {
            databaseSingleOperations.incrementAndGet();
        }
    }

    
    public Map<String, Object> getPerformanceStats() {
        Map<String, Object> stats = new ConcurrentHashMap<>();

        long totalDetections = totalTradeDetections.get();
        long totalHashes = totalHashComputations.get();
        long cacheHits = hashCacheHits.get();
        long cacheMisses = hashCacheMisses.get();

        stats.put("total_trade_detections", totalDetections);
        stats.put("total_hash_computations", totalHashes);
        stats.put("hash_cache_hit_rate", totalHashes > 0 ? (double) cacheHits / totalHashes : 0.0);
        stats.put("hash_cache_hits", cacheHits);
        stats.put("hash_cache_misses", cacheMisses);
        stats.put("average_processing_time_ms", totalDetections > 0 ? (double) tradeProcessingTime.get() / totalDetections : 0.0);
        stats.put("database_batch_operations", databaseBatchOperations.get());
        stats.put("database_single_operations", databaseSingleOperations.get());

        
        long totalDbOps = databaseBatchOperations.get() + databaseSingleOperations.get();
        stats.put("database_efficiency_ratio", totalDbOps > 0 ? (double) databaseBatchOperations.get() / totalDbOps : 0.0);

        return stats;
    }

    
    public void resetCounters() {
        totalTradeDetections.set(0);
        totalHashComputations.set(0);
        hashCacheHits.set(0);
        hashCacheMisses.set(0);
        tradeProcessingTime.set(0);
        databaseBatchOperations.set(0);
        databaseSingleOperations.set(0);
    }

    
    private void startMetricsReporting() {

        taskScheduler.runAsyncRepeating(() -> {
            if (plugin.getConfig().getBoolean("performance.monitoring_enabled", true)) {
                Map<String, Object> stats = getPerformanceStats();
                if (plugin.getConfig().getBoolean("logging.performance_metrics", false)) {
                    logPerformanceMetrics(stats);
                }
            }
        }, 6000L, 6000L);
    }

    
    private void logPerformanceMetrics(Map<String, Object> stats) {
        plugin.getLogger().info("=== Dynamic Trade Detection Performance Metrics ===");
        plugin.getLogger().info(String.format("Trade Detections: %d (avg %.2f ms)",
            stats.get("total_trade_detections"),
            stats.get("average_processing_time_ms")));
        plugin.getLogger().info(String.format("Hash Cache: %.2f%% hit rate (%d hits, %d misses)",
            (Double) stats.get("hash_cache_hit_rate") * 100,
            stats.get("hash_cache_hits"),
            stats.get("hash_cache_misses")));
        plugin.getLogger().info(String.format("Database Ops: %d batch, %d single (%.2f%% efficiency)",
            stats.get("database_batch_operations"),
            stats.get("database_single_operations"),
            (Double) stats.get("database_efficiency_ratio") * 100));
        plugin.getLogger().info("==================================================");
    }

    
    public boolean arePerformanceTargetsMet() {
        Map<String, Object> stats = getPerformanceStats();

        
        final double MAX_AVERAGE_PROCESSING_TIME_MS = 5.0;
        final double MIN_HASH_CACHE_HIT_RATE = 0.8;
        final double MIN_DATABASE_EFFICIENCY_RATIO = 0.7;

        double avgProcessingTime = (Double) stats.get("average_processing_time_ms");
        double hashHitRate = (Double) stats.get("hash_cache_hit_rate");
        double dbEfficiency = (Double) stats.get("database_efficiency_ratio");

        boolean processingTimeOk = avgProcessingTime <= MAX_AVERAGE_PROCESSING_TIME_MS;
        boolean cacheHitRateOk = hashHitRate >= MIN_HASH_CACHE_HIT_RATE;
        boolean dbEfficiencyOk = dbEfficiency >= MIN_DATABASE_EFFICIENCY_RATIO;

        if (!processingTimeOk) {
            plugin.getLogger().warning(String.format("Performance target missed: Average processing time %.2f ms > %.2f ms",
                avgProcessingTime, MAX_AVERAGE_PROCESSING_TIME_MS));
        }

        if (!cacheHitRateOk) {
            plugin.getLogger().warning(String.format("Performance target missed: Hash cache hit rate %.2f%% < %.2f%%",
                hashHitRate * 100, MIN_HASH_CACHE_HIT_RATE * 100));
        }

        if (!dbEfficiencyOk) {
            plugin.getLogger().warning(String.format("Performance target missed: Database efficiency %.2f%% < %.2f%%",
                dbEfficiency * 100, MIN_DATABASE_EFFICIENCY_RATIO * 100));
        }

        return processingTimeOk && cacheHitRateOk && dbEfficiencyOk;
    }
}

