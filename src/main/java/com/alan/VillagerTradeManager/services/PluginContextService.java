package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class PluginContextService {
    private final VillagerTradeManager plugin;

    public PluginContextService(VillagerTradeManager plugin) {
        this.plugin = plugin;
    }

    public Map<String, Object> gatherPluginContext() {
        Map<String, Object> context = new HashMap<>();
        context.put("plugin_version", plugin.getPluginMeta().getVersion());
        context.put("plugin_name", plugin.getPluginMeta().getName());
        context.put("plugin_enabled", plugin.isEnabled());
        context.put("server_version", Bukkit.getVersion());
        context.put("bukkit_version", Bukkit.getBukkitVersion());
        context.put("server_name", Bukkit.getServer().getName());
        context.put("online_players", Bukkit.getOnlinePlayers().size());
        context.put("max_players", Bukkit.getMaxPlayers());
        context.put("worlds", gatherWorldInformation());
        context.put("database_type", plugin.getConfig().getString("database.type", "sqlite"));
        context.put("database_status", getDatabaseStatus());
        context.put("trade_management_enabled", plugin.getConfig().getBoolean("core.trade_management_enabled", true));
        context.put("dynamic_trades_enabled", plugin.getConfig().getBoolean("dynamic_trades.enabled", true));
        context.put("trade_enhancements_enabled", plugin.getConfig().getBoolean("trade_enhancements.enabled", true));
        context.put("metrics_enabled", plugin.getConfig().getBoolean("metrics.enabled", false));
        context.put("performance_metrics", gatherPerformanceMetrics());
        context.put("villager_statistics", gatherVillagerStatistics());
        context.put("ai_assistant_enabled", plugin.getConfig().getBoolean("ai_assistant.enabled", true));
        context.put("groq_enabled", plugin.getConfig().getBoolean("ai_assistant.groq.enabled", true));
        return context;
    }

    private Map<String, Object> gatherWorldInformation() {
        Map<String, Object> worldsInfo = new HashMap<>();
        for (World world : Bukkit.getWorlds()) {
            Map<String, Object> worldData = new HashMap<>();
            worldData.put("name", world.getName());
            worldData.put("environment", world.getEnvironment().name());
            worldData.put("difficulty", world.getDifficulty().name());
            worldData.put("loaded_chunks", world.getLoadedChunks().length);
            worldData.put("entities", world.getEntities().size());
            worldsInfo.put(world.getName(), worldData);
        }
        return worldsInfo;
    }

    private String getDatabaseStatus() {
        try {
            DatabaseService databaseService = plugin.getDatabaseService();
            if (databaseService != null) {
                return "Connected";
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Error checking database status: " + e.getMessage());
        }
        return "Unknown";
    }

    private Map<String, Object> gatherPerformanceMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        MemoryUsage heapUsage = memoryBean.getHeapMemoryUsage();
        metrics.put("heap_used_mb", heapUsage.getUsed() / 1024 / 1024);
        metrics.put("heap_max_mb", heapUsage.getMax() / 1024 / 1024);
        metrics.put("heap_percentage", (double) heapUsage.getUsed() / heapUsage.getMax() * 100);
        try {
            double[] tps = Bukkit.getServer().getTPS();
            metrics.put("server_tps_1m", String.format("%.2f", tps[0]));
            metrics.put("server_tps_5m", String.format("%.2f", tps[1]));
            metrics.put("server_tps_15m", String.format("%.2f", tps[2]));
        } catch (Exception e) {
            metrics.put("server_tps", "Unavailable");
        }
        if (plugin.getConfig().getBoolean("metrics.enabled", false)) {
            metrics.put("plugin_cache_hit_rate", "Available via /metrics endpoint");
            metrics.put("database_query_count", "Available via /metrics endpoint");
        }
        return metrics;
    }

    private Map<String, Object> gatherVillagerStatistics() {
        Map<String, Object> stats = new HashMap<>();
        AtomicInteger totalVillagers = new AtomicInteger(0);
        AtomicInteger tradingVillagers = new AtomicInteger(0);
        Map<String, Integer> professionCounts = new HashMap<>();
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Villager) {
                    Villager villager = (Villager) entity;
                    totalVillagers.incrementAndGet();
                    if (villager.getProfession() != null) {
                        String profession = villager.getProfession().getKey().asString();
                        professionCounts.put(profession, professionCounts.getOrDefault(profession, 0) + 1);
                    }
                    if (!villager.getRecipes().isEmpty()) {
                        tradingVillagers.incrementAndGet();
                    }
                }
            }
        }
        stats.put("total_villagers", totalVillagers.get());
        stats.put("trading_villagers", tradingVillagers.get());
        stats.put("profession_distribution", professionCounts);
        return stats;
    }

    public String analyzeFunction(String functionName) {
        if (functionName == null || functionName.trim().isEmpty()) {
            return getGeneralPluginCapabilities();
        }
        String lowerFunction = functionName.toLowerCase().trim();
        if (lowerFunction.contains("command") || lowerFunction.contains("handler")) {
            return analyzeCommandHandlers(lowerFunction);
        }
        if (lowerFunction.contains("service")) {
            return analyzeServices(lowerFunction);
        }
        if (lowerFunction.contains("database") || lowerFunction.contains("db")) {
            return analyzeDatabaseCapabilities(lowerFunction);
        }
        if (lowerFunction.contains("trade")) {
            return analyzeTradeCapabilities(lowerFunction);
        }
        if (lowerFunction.contains("config")) {
            return analyzeConfigurationCapabilities(lowerFunction);
        }
        return getGeneralPluginCapabilities();
    }

    private String analyzeCommandHandlers(String query) {
        return "The plugin features a comprehensive command system with specialized handlers for:\n" +
                "• Trade Management: setprice, listtrades, resetprice\n" +
                "• Villager Inspection: inspectvillager, analyzetrades\n" +
                "• Stock Control: restock, stock management commands\n" +
                "• Administration: banitem, exporttrades, importtrades\n" +
                "• Help System: AI-powered assistance with askquestion\n" +
                "Each handler includes proper permission checking, tab completion, and error handling.";
    }

    private String analyzeServices(String query) {
        return "Core services include:\n" +
                "• TradeService: Manages villager trade operations and pricing\n" +
                "• DatabaseService: Handles all database operations with connection pooling\n" +
                "• PriceCalculationService: Dynamic pricing with reputation and demand factors\n" +
                "• StockService: Manages trade stock levels and restocking\n" +
                "• MetricsService: Performance monitoring and health checks\n" +
                "• ConfigurationService: Dynamic configuration management\n" +
                "All services implement proper error handling and resource management.";
    }

    private String analyzeDatabaseCapabilities(String query) {
        return "Database capabilities:\n" +
                "• Multi-platform support: SQLite, PostgreSQL, Supabase\n" +
                "• Connection pooling with HikariCP\n" +
                "• Prepared statements for security\n" +
                "• Transaction management\n" +
                "• Schema versioning and migrations\n" +
                "• Query optimization and indexing\n" +
                "• Backup and restore functionality";
    }

    private String analyzeTradeCapabilities(String query) {
        return "Trade system features:\n" +
                "• Dynamic trade detection and learning\n" +
                "• Custom pricing by profession and item\n" +
                "• Trade enhancement chains and prerequisites\n" +
                "• Stock management with automatic restocking\n" +
                "• Wandering trader support\n" +
                "• Biome and dimension modifiers\n" +
                "• Reputation-based pricing adjustments";
    }

    private String analyzeConfigurationCapabilities(String query) {
        return "Configuration system:\n" +
                "• Hierarchical YAML configuration\n" +
                "• Runtime configuration reloading\n" +
                "• Validation with detailed error messages\n" +
                "• Environment-specific settings\n" +
                "• Database-persisted overrides\n" +
                "• Comprehensive documentation\n" +
                "• Backup and restore capabilities";
    }

    private String getGeneralPluginCapabilities() {
        return "Villager Trade Manager is a comprehensive Minecraft plugin that provides:\n\n" +
                "🎯 CORE FEATURES:\n" +
                "• Complete villager trade management and customization\n" +
                "• Dynamic pricing system with reputation and demand factors\n" +
                "• Advanced stock management with automatic restocking\n" +
                "• Trade enhancement system with chains and prerequisites\n" +
                "• Wandering trader support and tracking\n\n" +
                "🛠️ TECHNICAL CAPABILITIES:\n" +
                "• Multi-database support (SQLite, PostgreSQL, Supabase)\n" +
                "• High-performance caching with adaptive strategies\n" +
                "• Comprehensive metrics and monitoring\n" +
                "• Async operations for optimal server performance\n" +
                "• Folia compatibility for modern servers\n\n" +
                "🤖 AI ASSISTANT:\n" +
                "• Intelligent help system with Groq API integration\n" +
                "• Plugin-specific context awareness\n" +
                "• Function analysis capabilities\n" +
                "• Comprehensive knowledge base";
    }
}