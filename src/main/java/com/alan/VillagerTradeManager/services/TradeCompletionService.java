package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import org.bukkit.util.StringUtil;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;


public class TradeCompletionService {

    private final VillagerTradeManager plugin;
    private final TradeRegistry tradeRegistry;
    private final SimpleTradeMapper simpleTradeMapper;
    private final DynamicTradeStorageService dynamicTradeStorage;

    
    private volatile Map<String, Set<String>> professionSimpleNames = new HashMap<>();
    private volatile Map<String, Set<String>> professionTradeIds = new HashMap<>();
    private volatile long lastCacheUpdate = 0;
    private static final long CACHE_TIMEOUT_MS = 300000; 

    public TradeCompletionService(VillagerTradeManager plugin, TradeRegistry tradeRegistry,
                                SimpleTradeMapper simpleTradeMapper, DynamicTradeStorageService dynamicTradeStorage) {
        this.plugin = plugin;
        this.tradeRegistry = tradeRegistry;
        this.simpleTradeMapper = simpleTradeMapper;
        this.dynamicTradeStorage = dynamicTradeStorage;
    }

    
    public Set<String> getAllProfessions() {
        Set<String> professions = new HashSet<>();

        
        professions.addAll(tradeRegistry.getAllProfessions());

        
        try {
            dynamicTradeStorage.getTradeStatistics().thenAccept(stats -> {
                stats.keySet().stream()
                    .filter(key -> !key.equals("total"))
                    .forEach(professions::add);
            }).get(); 
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to load dynamic professions for completion: " + e.getMessage());
        }

        return professions;
    }

    
    public List<String> getProfessionCompletions(String input) {
        Set<String> professions = getAllProfessions();
        List<String> completions = new ArrayList<>();

        StringUtil.copyPartialMatches(input, professions, completions);
        Collections.sort(completions);

        return completions;
    }

    
    public List<String> getTradeCompletions(String profession, String input) {
        ensureCacheFresh();

        Set<String> allTrades = new HashSet<>();

        
        Set<String> simpleNames = professionSimpleNames.get(profession.toLowerCase());
        if (simpleNames != null) {
            allTrades.addAll(simpleNames);
        }

        
        Set<String> tradeIds = professionTradeIds.get(profession.toLowerCase());
        if (tradeIds != null) {
            allTrades.addAll(tradeIds);
        }

        List<String> completions = new ArrayList<>();
        StringUtil.copyPartialMatches(input, allTrades, completions);
        Collections.sort(completions);

        return completions;
    }

    
    public List<String> getEmeraldCostCompletions(String input) {
        List<String> commonCosts = Arrays.asList(
            "1", "2", "3", "4", "5", "6", "7", "8", "9", "10",
            "15", "20", "25", "30", "35", "40", "45", "50", "55", "60", "64"
        );

        List<String> completions = new ArrayList<>();
        StringUtil.copyPartialMatches(input, commonCosts, completions);
        Collections.sort(completions);

        return completions;
    }

    
    public CompletableFuture<Void> refreshCache() {
        return CompletableFuture.runAsync(() -> {
            try {
                Map<String, Set<String>> newSimpleNames = new HashMap<>();
                Map<String, Set<String>> newTradeIds = new HashMap<>();

                
                for (String profession : tradeRegistry.getAllProfessions()) {
                    Set<String> simpleNames = SimpleTradeMapper.getSimpleNames(profession);
                    if (!simpleNames.isEmpty()) {
                        newSimpleNames.put(profession.toLowerCase(), new HashSet<>(simpleNames));
                    }

                    List<String> tradeIds = TradeRegistry.getTradesForProfession(profession);
                    if (!tradeIds.isEmpty()) {
                        newTradeIds.put(profession.toLowerCase(), new HashSet<>(tradeIds));
                    }
                }

                
                try {
                    dynamicTradeStorage.loadAllDynamicTrades().thenAccept(dynamicTrades -> {
                        for (DynamicTradeDetector.DetectedTrade trade : dynamicTrades.values()) {
                            String prof = trade.getProfession().toLowerCase();


                            newSimpleNames.computeIfAbsent(prof, k -> new HashSet<>())
                                         .add(trade.getSimpleName());


                            newTradeIds.computeIfAbsent(prof, k -> new HashSet<>())
                                       .add(trade.getTradeId());
                        }


                        professionSimpleNames = newSimpleNames;
                        professionTradeIds = newTradeIds;
                        lastCacheUpdate = System.currentTimeMillis();

                        plugin.getLogger().fine("Refreshed trade completion cache with " +
                            dynamicTrades.size() + " dynamic trades");

                    }).get();
                } catch (Exception e) {
                    // Handle database exceptions from loadAllDynamicTrades
                    if (e.getCause() instanceof DatabaseException) {
                        plugin.getLogger().warning("Failed to load dynamic trades for cache refresh: " +
                            e.getCause().getMessage());
                    } else {
                        plugin.getLogger().warning("Failed to refresh trade completion cache: " + e.getMessage());
                    }
                    // Continue with static trades only
                }

            } catch (Exception e) {
                plugin.getLogger().warning("Failed to refresh trade completion cache: " + e.getMessage());
            }
        });
    }

    
    private void ensureCacheFresh() {
        if (System.currentTimeMillis() - lastCacheUpdate > CACHE_TIMEOUT_MS) {
            try {
                refreshCache().get(); 
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to refresh completion cache: " + e.getMessage());
            }
        }
    }

    
    public Map<String, Integer> getCacheStatistics() {
        Map<String, Integer> stats = new HashMap<>();
        stats.put("professions", professionSimpleNames.size());
        stats.put("total_simple_names", professionSimpleNames.values().stream().mapToInt(Set::size).sum());
        stats.put("total_trade_ids", professionTradeIds.values().stream().mapToInt(Set::size).sum());
        stats.put("cache_age_seconds", (int) ((System.currentTimeMillis() - lastCacheUpdate) / 1000));
        return stats;
    }

    
    public boolean professionHasTrades(String profession) {
        ensureCacheFresh();
        String prof = profession.toLowerCase();
        return (professionSimpleNames.containsKey(prof) && !professionSimpleNames.get(prof).isEmpty()) ||
               (professionTradeIds.containsKey(prof) && !professionTradeIds.get(prof).isEmpty());
    }

    
    public String getProfessionTradeSummary(String profession) {
        ensureCacheFresh();
        String prof = profession.toLowerCase();

        int simpleNames = professionSimpleNames.getOrDefault(prof, Collections.emptySet()).size();
        int tradeIds = professionTradeIds.getOrDefault(prof, Collections.emptySet()).size();

        return String.format("%s: %d simple names, %d trade IDs",
            profession, simpleNames, tradeIds);
    }

    
    public void forceCacheRefresh() {
        lastCacheUpdate = 0; 
    }
}

