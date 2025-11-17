package com.alan.VillagerTradeManager.metrics;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import io.micrometer.core.instrument.binder.jvm.JvmMemoryMetrics;
import io.micrometer.core.instrument.binder.jvm.JvmThreadMetrics;
import io.micrometer.core.instrument.binder.system.ProcessorMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.bukkit.configuration.ConfigurationSection;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;


public class MetricsService implements MeterBinder {

    private final VillagerTradeManager plugin;
    private final MeterRegistry registry;
    private final ConcurrentMap<String, AtomicLong> customCounters;
    private final ConcurrentMap<String, AtomicLong> customGauges;

    
    private final AtomicLong activeConnections;
    private final AtomicLong totalQueries;
    private final AtomicLong failedQueries;
    private final AtomicLong cacheHits;
    private final AtomicLong cacheMisses;
    private final AtomicLong commandExecutions;
    private final AtomicLong migrationOperations;

    public MetricsService(VillagerTradeManager plugin) {
        this.plugin = plugin;
        this.registry = new SimpleMeterRegistry();
        this.customCounters = new ConcurrentHashMap<>();
        this.customGauges = new ConcurrentHashMap<>();

        
        this.activeConnections = new AtomicLong(0);
        this.totalQueries = new AtomicLong(0);
        this.failedQueries = new AtomicLong(0);
        this.cacheHits = new AtomicLong(0);
        this.cacheMisses = new AtomicLong(0);
        this.commandExecutions = new AtomicLong(0);
        this.migrationOperations = new AtomicLong(0);

        
        bindSystemMetrics();

        
        bindTo(registry);
    }

    
    private void bindSystemMetrics() {
        
        new JvmMemoryMetrics().bindTo(registry);
        new JvmThreadMetrics().bindTo(registry);

        
        new ProcessorMetrics().bindTo(registry);
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        
        registry.gauge("vtm.database.connections.active", activeConnections, AtomicLong::get);
        registry.gauge("vtm.database.queries.total", totalQueries, AtomicLong::get);
        registry.gauge("vtm.database.queries.failed", failedQueries, AtomicLong::get);

        
        registry.gauge("vtm.cache.hits", cacheHits, AtomicLong::get);
        registry.gauge("vtm.cache.misses", cacheMisses, AtomicLong::get);

        
        registry.gauge("vtm.commands.executed", commandExecutions, AtomicLong::get);
        registry.gauge("vtm.migrations.completed", migrationOperations, AtomicLong::get);

        
        registry.gauge("vtm.health.status", this, MetricsService::getHealthStatus);
    }

    
    public void recordConnectionOpened() {
        activeConnections.incrementAndGet();
    }

    
    public void recordConnectionClosed() {
        activeConnections.decrementAndGet();
    }

    
    public void recordQuerySuccess() {
        totalQueries.incrementAndGet();
    }

    
    public void recordQueryFailure() {
        totalQueries.incrementAndGet();
        failedQueries.incrementAndGet();
    }

    
    public void recordCacheHit() {
        cacheHits.incrementAndGet();
    }

    
    public void recordCacheMiss() {
        cacheMisses.incrementAndGet();
    }

    
    public void recordCommandExecution(String commandName) {
        commandExecutions.incrementAndGet();

        
        getOrCreateCounter("vtm.commands." + commandName).incrementAndGet();
    }

    
    public void recordMigrationOperation(String operationType) {
        migrationOperations.incrementAndGet();

        
        getOrCreateCounter("vtm.migrations." + operationType).incrementAndGet();
    }

    
    public void recordCustomMetric(String name, long value) {
        getOrCreateGauge(name).set(value);
    }

    
    public void incrementCounter(String name) {
        getOrCreateCounter(name).incrementAndGet();
    }

    
    private AtomicLong getOrCreateCounter(String name) {
        return customCounters.computeIfAbsent(name, key -> {
            AtomicLong counter = new AtomicLong(0);
            registry.gauge(key, counter, AtomicLong::get);
            return counter;
        });
    }

    
    private AtomicLong getOrCreateGauge(String name) {
        return customGauges.computeIfAbsent(name, key -> {
            AtomicLong gauge = new AtomicLong(0);
            registry.gauge(key, gauge);
            return gauge;
        });
    }

    
    private double getHealthStatus() {
        
        boolean databaseHealthy = plugin.getDatabaseManager().isConnected();
        boolean pluginEnabled = plugin.isEnabled();

        return (databaseHealthy && pluginEnabled) ? 1.0 : 0.0;
    }

    
    public double getCacheHitRatio() {
        long hits = cacheHits.get();
        long misses = cacheMisses.get();
        long total = hits + misses;

        return total > 0 ? (double) hits / total : 0.0;
    }

    
    public double getQuerySuccessRate() {
        long total = totalQueries.get();
        long failed = failedQueries.get();

        return total > 0 ? (double) (total - failed) / total : 1.0;
    }

    
    public MeterRegistry getRegistry() {
        return registry;
    }

    
    public String exportPrometheus() {
        
        
        StringBuilder sb = new StringBuilder();

        sb.append("# VTM Plugin Metrics\n");
        sb.append("vtm_database_connections_active ").append(activeConnections.get()).append("\n");
        sb.append("vtm_database_queries_total ").append(totalQueries.get()).append("\n");
        sb.append("vtm_database_queries_failed ").append(failedQueries.get()).append("\n");
        sb.append("vtm_cache_hits ").append(cacheHits.get()).append("\n");
        sb.append("vtm_cache_misses ").append(cacheMisses.get()).append("\n");
        sb.append("vtm_commands_executed ").append(commandExecutions.get()).append("\n");
        sb.append("vtm_migrations_completed ").append(migrationOperations.get()).append("\n");
        sb.append("vtm_health_status ").append(getHealthStatus()).append("\n");

        return sb.toString();
    }

    
    public void reset() {
        activeConnections.set(0);
        totalQueries.set(0);
        failedQueries.set(0);
        cacheHits.set(0);
        cacheMisses.set(0);
        commandExecutions.set(0);
        migrationOperations.set(0);

        customCounters.clear();
        customGauges.clear();
    }

    
    public void periodicCleanup() {
        
        

        
        commandExecutions.set(0);

        
        cacheHits.set(0);
        cacheMisses.set(0);

        
        
        if (customCounters.size() > 1000) {
            customCounters.entrySet().removeIf(entry ->
                entry.getValue().get() == 0); 
        }
        if (customGauges.size() > 1000) {
            customGauges.entrySet().removeIf(entry ->
                entry.getValue().get() == 0); 
        }
    }
}

