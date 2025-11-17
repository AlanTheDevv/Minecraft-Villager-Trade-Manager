package com.alan.VillagerTradeManager.cache;

import java.util.concurrent.atomic.AtomicLong;


public class CacheMetrics {

    
    private final AtomicLong hits = new AtomicLong(0);
    private final AtomicLong misses = new AtomicLong(0);
    private final AtomicLong evictions = new AtomicLong(0);

    
    private final AtomicLong currentSize = new AtomicLong(0);
    private final AtomicLong maxSize = new AtomicLong(0);
    private final AtomicLong totalRequests = new AtomicLong(0);

    
    private final AtomicLong totalHitTime = new AtomicLong(0);
    private final AtomicLong totalMissTime = new AtomicLong(0);
    private final AtomicLong totalEvictionTime = new AtomicLong(0);

    
    private final AtomicLong estimatedMemoryUsage = new AtomicLong(0);

    
    private final AtomicLong sizeAdjustments = new AtomicLong(0);
    private final AtomicLong lastSizeAdjustment = new AtomicLong(System.currentTimeMillis());

    
    private volatile long lastResetTime = System.currentTimeMillis();

    
    public void recordHit(long accessTime) {
        hits.incrementAndGet();
        totalRequests.incrementAndGet();
        totalHitTime.addAndGet(accessTime);
    }

    
    public void recordMiss(long accessTime) {
        misses.incrementAndGet();
        totalRequests.incrementAndGet();
        totalMissTime.addAndGet(accessTime);
    }

    
    public long getHits() {
        return hits.get();
    }

    
    public long getMisses() {
        return misses.get();
    }

    
    public void recordEviction(long evictionTime) {
        evictions.incrementAndGet();
        totalEvictionTime.addAndGet(evictionTime);
    }

    
    public void updateSize(int newSize) {
        currentSize.set(newSize);
        if (newSize > maxSize.get()) {
            maxSize.set(newSize);
        }
    }

    
    public void recordSizeAdjustment() {
        sizeAdjustments.incrementAndGet();
        lastSizeAdjustment.set(System.currentTimeMillis());
    }

    
    public void updateMemoryUsage(long memoryBytes) {
        estimatedMemoryUsage.set(memoryBytes);
    }

    
    public double getHitRate() {
        long total = totalRequests.get();
        if (total == 0) return 0.0;
        return (double) hits.get() / total * 100.0;
    }

    
    public double getMissRate() {
        long total = totalRequests.get();
        if (total == 0) return 0.0;
        return (double) misses.get() / total * 100.0;
    }

    
    public double getAverageHitTime() {
        long hitCount = hits.get();
        if (hitCount == 0) return 0.0;
        return (double) totalHitTime.get() / hitCount;
    }

    
    public double getAverageMissTime() {
        long missCount = misses.get();
        if (missCount == 0) return 0.0;
        return (double) totalMissTime.get() / missCount;
    }

    
    public double getAverageEvictionTime() {
        long evictionCount = evictions.get();
        if (evictionCount == 0) return 0.0;
        return (double) totalEvictionTime.get() / evictionCount;
    }

    
    public double getEvictionRate() {
        long total = totalRequests.get();
        if (total == 0) return 0.0;
        return (double) evictions.get() / total;
    }

    
    public double getUtilization() {
        long max = maxSize.get();
        if (max == 0) return 0.0;
        return (double) currentSize.get() / max * 100.0;
    }

    
    public boolean isHitRateAboveTarget(double targetPercentage) {
        return getHitRate() >= targetPercentage;
    }

    
    public CacheMetricsSnapshot getSnapshot() {
        return new CacheMetricsSnapshot(
            hits.get(),
            misses.get(),
            evictions.get(),
            currentSize.get(),
            maxSize.get(),
            totalRequests.get(),
            getHitRate(),
            getAverageHitTime(),
            getAverageMissTime(),
            getAverageEvictionTime(),
            estimatedMemoryUsage.get(),
            sizeAdjustments.get(),
            lastSizeAdjustment.get(),
            System.currentTimeMillis() - lastResetTime
        );
    }

    
    public void reset() {
        hits.set(0);
        misses.set(0);
        evictions.set(0);
        totalRequests.set(0);
        totalHitTime.set(0);
        totalMissTime.set(0);
        totalEvictionTime.set(0);
        maxSize.set(currentSize.get());
        sizeAdjustments.set(0);
        lastResetTime = System.currentTimeMillis();
    }

    
    public static class CacheMetricsSnapshot {
        public final long hits;
        public final long misses;
        public final long evictions;
        public final long currentSize;
        public final long maxSize;
        public final long totalRequests;
        public final double hitRate;
        public final double averageHitTime;
        public final double averageMissTime;
        public final double averageEvictionTime;
        public final long estimatedMemoryUsage;
        public final long sizeAdjustments;
        public final long lastSizeAdjustment;
        public final long uptimeMillis;

        public CacheMetricsSnapshot(long hits, long misses, long evictions, long currentSize,
                                  long maxSize, long totalRequests, double hitRate,
                                  double averageHitTime, double averageMissTime,
                                  double averageEvictionTime, long estimatedMemoryUsage,
                                  long sizeAdjustments, long lastSizeAdjustment, long uptimeMillis) {
            this.hits = hits;
            this.misses = misses;
            this.evictions = evictions;
            this.currentSize = currentSize;
            this.maxSize = maxSize;
            this.totalRequests = totalRequests;
            this.hitRate = hitRate;
            this.averageHitTime = averageHitTime;
            this.averageMissTime = averageMissTime;
            this.averageEvictionTime = averageEvictionTime;
            this.estimatedMemoryUsage = estimatedMemoryUsage;
            this.sizeAdjustments = sizeAdjustments;
            this.lastSizeAdjustment = lastSizeAdjustment;
            this.uptimeMillis = uptimeMillis;
        }
    }
}
