package com.alan.VillagerTradeManager.database;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;


public class ConnectionMonitor {

    private static final ConnectionMonitor instance = new ConnectionMonitor();

    
    private final ConcurrentHashMap<String, AtomicInteger> activeConnectionsByType = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicInteger> totalConnectionsByType = new ConcurrentHashMap<>();

    
    private final AtomicInteger globalActiveConnections = new AtomicInteger(0);
    private final AtomicInteger globalTotalConnections = new AtomicInteger(0);

    private ConnectionMonitor() {
        
    }

    public static ConnectionMonitor getInstance() {
        return instance;
    }

    
    public void connectionOpened(String providerType) {
        activeConnectionsByType.computeIfAbsent(providerType, k -> new AtomicInteger(0)).incrementAndGet();
        totalConnectionsByType.computeIfAbsent(providerType, k -> new AtomicInteger(0)).incrementAndGet();

        globalActiveConnections.incrementAndGet();
        globalTotalConnections.incrementAndGet();

        
        int active = globalActiveConnections.get();
        if (active > 50) { 
            System.err.println("WARNING: High number of active database connections: " + active);
        }
    }

    
    public void connectionClosed(String providerType) {
        activeConnectionsByType.computeIfAbsent(providerType, k -> new AtomicInteger(0)).decrementAndGet();
        globalActiveConnections.decrementAndGet();

        
        int active = activeConnectionsByType.computeIfAbsent(providerType, k -> new AtomicInteger(0)).get();
        if (active < 0) {
            System.err.println("WARNING: Negative connection count for " + providerType + ": " + active + " - possible leak detection bug");
        }
    }

    
    public java.util.Map<String, Object> getConnectionStatistics() {
        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("globalActiveConnections", globalActiveConnections.get());
        stats.put("globalTotalConnections", globalTotalConnections.get());

        java.util.Map<String, Object> byType = new java.util.HashMap<>();
        for (String type : activeConnectionsByType.keySet()) {
            java.util.Map<String, Object> typeStats = new java.util.HashMap<>();
            typeStats.put("active", activeConnectionsByType.get(type).get());
            typeStats.put("total", totalConnectionsByType.get(type).get());
            byType.put(type, typeStats);
        }
        stats.put("connectionsByType", byType);

        return stats;
    }

    
    public void reset() {
        activeConnectionsByType.clear();
        totalConnectionsByType.clear();
        globalActiveConnections.set(0);
        globalTotalConnections.set(0);
    }

    
    public boolean checkForPotentialLeaks() {
        int active = globalActiveConnections.get();
        
        return active > 20;
    }
}

