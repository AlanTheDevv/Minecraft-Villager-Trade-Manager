package com.alan.VillagerTradeManager.metrics;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;


public class MetricsEndpoint {

    private final VillagerTradeManager plugin;
    private final MetricsService metricsService;
    private final HealthCheckService healthCheckService;
    private final ObjectMapper objectMapper;

    public MetricsEndpoint(VillagerTradeManager plugin, MetricsService metricsService,
                          HealthCheckService healthCheckService) {
        this.plugin = plugin;
        this.metricsService = metricsService;
        this.healthCheckService = healthCheckService;
        this.objectMapper = new ObjectMapper();
    }

    
    public String getHealthStatusJson() {
        try {
            HealthCheckService.HealthStatus healthStatus = healthCheckService.getLastHealthStatus();
            if (healthStatus == null || !healthCheckService.isHealthStatusCurrent()) {
                
                healthStatus = healthCheckService.performHealthCheck().get();
            }

            Map<String, Object> response = new HashMap<>();
            response.put("status", healthStatus.getOverallStatus().toString().toLowerCase());
            response.put("timestamp", healthStatus.getTimestamp().toString());

            Map<String, Object> components = new HashMap<>();
            for (Map.Entry<String, HealthCheckService.HealthComponent> entry : healthStatus.getComponents().entrySet()) {
                Map<String, Object> componentData = new HashMap<>();
                componentData.put("status", entry.getValue().getStatus().toString().toLowerCase());
                componentData.put("details", entry.getValue().getDetails());
                components.put(entry.getKey(), componentData);
            }
            response.put("components", components);

            return objectMapper.writeValueAsString(response);
        } catch (Exception e) {
            return "{\"status\":\"error\",\"message\":\"" + e.getMessage() + "\"}";
        }
    }

    
    public String getMetricsPrometheus() {
        return metricsService.exportPrometheus();
    }

    
    public String getMetricsJson() {
        try {
            Map<String, Object> metrics = new HashMap<>();
            metrics.put("database", Map.of(
                "connections_active", 0L, 
                "queries_total", 0L,
                "queries_failed", 0L
            ));

            metrics.put("cache", Map.of(
                "hits", 0L,
                "misses", 0L,
                "hit_ratio", metricsService.getCacheHitRatio()
            ));

            metrics.put("plugin", Map.of(
                "commands_executed", 0L,
                "migrations_completed", 0L,
                "health_status", 1.0
            ));

            metrics.put("performance", Map.of(
                "cache_hit_ratio", metricsService.getCacheHitRatio(),
                "query_success_rate", metricsService.getQuerySuccessRate()
            ));

            return objectMapper.writeValueAsString(metrics);
        } catch (Exception e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }

    
    public String getPluginInfoJson() {
        try {
            Map<String, Object> info = new HashMap<>();
            info.put("name", plugin.getPluginMeta().getName());
            info.put("version", plugin.getPluginMeta().getVersion());
            info.put("description", plugin.getPluginMeta().getDescription());
            info.put("authors", plugin.getPluginMeta().getAuthors());
            info.put("website", plugin.getPluginMeta().getWebsite());

            Map<String, Object> server = new HashMap<>();
            server.put("version", plugin.getServer().getVersion());
            server.put("bukkit_version", plugin.getServer().getBukkitVersion());
            server.put("online_players", plugin.getServer().getOnlinePlayers().size());
            server.put("max_players", plugin.getServer().getMaxPlayers());
            server.put("tps", plugin.getServer().getTPS());

            info.put("server", server);
            info.put("database_type", plugin.getDatabaseManager().getDatabaseType().toString());
            info.put("uptime_seconds", System.currentTimeMillis() / 1000);

            return objectMapper.writeValueAsString(info);
        } catch (Exception e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }

    
    public boolean isReady() {
        boolean databaseReady = plugin.getDatabaseManager().isConnected();
        boolean pluginReady = plugin.isEnabled();
        return databaseReady && pluginReady;
    }

    
    public boolean isAlive() {
        return true; 
    }

    
    public void initialize() {
        if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
            plugin.getLogger().info("Metrics endpoint service initialized");
        }
    }

    
    public void shutdown() {
        if (plugin.getConfig().getBoolean("logging.startup_verbose", false)) {
            plugin.getLogger().info("Metrics endpoint service shut down");
        }
    }
}

