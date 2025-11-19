package com.alan.VillagerTradeManager.cache;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class AdaptiveCache<K, V> {

    private final CacheMetrics metrics;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    private final Map<K, CacheEntry<V>> cache = new ConcurrentHashMap<>();
    private final Map<K, Long> accessTimes = new ConcurrentHashMap<>();
    private final Map<K, AtomicInteger> accessFrequencies = new ConcurrentHashMap<>();

    private volatile int minSize;
    private volatile int maxSize;
    private volatile int currentMaxSize;
    private final long sizeAdjustmentIntervalMs;
    private final double targetHitRate;
    private final double sizeAdjustmentFactor;

    private volatile long lastSizeAdjustment = System.currentTimeMillis();
    private volatile double currentHitRate = 0.0;
    private volatile boolean adaptiveSizingEnabled = true;

    private static final double FREQUENCY_WEIGHT = 0.6;
    private static final double RECENCY_WEIGHT = 0.4;
    private static final int MIN_SIZE_ADJUSTMENT_INTERVAL = 30000;
    private static final double HIT_RATE_IMPROVEMENT_THRESHOLD = 2.0;

    private static class CacheEntry<V> {
        final V value;
        final long creationTime;
        volatile long lastAccessTime;
        volatile int accessCount;

        CacheEntry(V value) {
            this.value = value;
            this.creationTime = System.currentTimeMillis();
            this.lastAccessTime = creationTime;
            this.accessCount = 1;
        }

        void recordAccess() {
            lastAccessTime = System.currentTimeMillis();
            accessCount++;
        }
    }

    public AdaptiveCache(int initialMinSize, int initialMaxSize, double targetHitRate,
            long sizeAdjustmentIntervalMs, double sizeAdjustmentFactor) {
        this.minSize = initialMinSize;
        this.maxSize = initialMaxSize;
        this.currentMaxSize = initialMaxSize;
        this.targetHitRate = targetHitRate;
        this.sizeAdjustmentIntervalMs = Math.max(sizeAdjustmentIntervalMs, MIN_SIZE_ADJUSTMENT_INTERVAL);
        this.sizeAdjustmentFactor = Math.max(0.1, Math.min(sizeAdjustmentFactor, 0.5));
        this.metrics = new CacheMetrics();
    }

    public AdaptiveCache(int initialMaxSize) {
        this(Math.max(10, initialMaxSize / 10), initialMaxSize, 85.0, 60000, 0.2);
    }

    public V get(K key) {
        long startTime = System.nanoTime();

        lock.readLock().lock();
        try {
            CacheEntry<V> entry = cache.get(key);
            if (entry != null) {
                entry.recordAccess();
                accessTimes.put(key, entry.lastAccessTime);
                accessFrequencies.computeIfAbsent(key, k -> new AtomicInteger(0)).incrementAndGet();

                long accessTime = System.nanoTime() - startTime;
                metrics.recordHit(accessTime);
                return entry.value;
            } else {
                long accessTime = System.nanoTime() - startTime;
                metrics.recordMiss(accessTime);
                return null;
            }
        } finally {
            lock.readLock().unlock();
        }
    }

    public void put(K key, V value) {
        lock.writeLock().lock();
        try {
            if (cache.size() >= currentMaxSize && !cache.containsKey(key)) {
                performEviction();
            }

            CacheEntry<V> entry = cache.computeIfAbsent(key, k -> new CacheEntry<>(value));
            if (entry.value != value) {
                entry = new CacheEntry<>(value);
                cache.put(key, entry);
            }

            accessTimes.put(key, entry.lastAccessTime);
            accessFrequencies.computeIfAbsent(key, k -> new AtomicInteger(0)).set(entry.accessCount);

            metrics.updateSize(cache.size());
            updateMemoryUsage();

            checkAdaptiveSizing();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public V remove(K key) {
        lock.writeLock().lock();
        try {
            CacheEntry<V> entry = cache.remove(key);
            if (entry != null) {
                accessTimes.remove(key);
                accessFrequencies.remove(key);
                metrics.updateSize(cache.size());
                updateMemoryUsage();
                return entry.value;
            }
            return null;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean containsKey(K key) {
        return cache.containsKey(key);
    }

    public int size() {
        return cache.size();
    }

    public int getMaxSize() {
        return currentMaxSize;
    }

    public CacheMetrics getMetrics() {
        return metrics;
    }

    public void clear() {
        lock.writeLock().lock();
        try {
            cache.clear();
            accessTimes.clear();
            accessFrequencies.clear();
            metrics.updateSize(0);
            updateMemoryUsage();
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void performEviction() {
        long startTime = System.nanoTime();

        int evictionsNeeded = Math.max(1, cache.size() - currentMaxSize + 1);

        // Optimization: Use a PriorityQueue to keep track of the worst candidates found
        // so far.
        // We want to evict items with the LOWEST scores.
        // The PriorityQueue should keep the 'evictionsNeeded' items with the lowest
        // scores.
        // To do this efficiently, we use a Max-Heap of size 'evictionsNeeded'.
        // If we find an item with a score LOWER than the MAX in the heap, we replace
        // the max with the new item.
        // This ensures the heap always contains the items with the lowest scores we've
        // seen.
        PriorityQueue<Map.Entry<K, Double>> evictionCandidates = new PriorityQueue<>(
                evictionsNeeded + 1,
                (e1, e2) -> Double.compare(e2.getValue(), e1.getValue()) // Max heap based on score
        );

        long currentTime = System.currentTimeMillis();
        int sampleSize = 0;
        // Optimization: Don't iterate the entire cache if it's large. Sample a subset.
        // 50 samples or 5x needed evictions, whichever is larger, but capped at cache
        // size.
        int maxSamples = Math.min(cache.size(), Math.max(50, evictionsNeeded * 5));

        for (Map.Entry<K, CacheEntry<V>> cacheEntry : cache.entrySet()) {
            K key = cacheEntry.getKey();
            CacheEntry<V> entry = cacheEntry.getValue();

            long timeSinceAccess = currentTime - entry.lastAccessTime;
            double recencyScore = Math.max(0, 1.0 - (timeSinceAccess / (double) sizeAdjustmentIntervalMs));

            int frequency = accessFrequencies.getOrDefault(key, new AtomicInteger(0)).get();
            double frequencyScore = Math.min(1.0, frequency / 100.0);

            double combinedScore = (FREQUENCY_WEIGHT * frequencyScore) + (RECENCY_WEIGHT * recencyScore);

            evictionCandidates.offer(new AbstractMap.SimpleEntry<>(key, combinedScore));

            if (evictionCandidates.size() > evictionsNeeded) {
                evictionCandidates.poll(); // Remove the one with the highest score (least likely to be evicted)
            }

            sampleSize++;
            if (sampleSize >= maxSamples) {
                break;
            }
        }

        // The PQ now contains the items with the lowest scores found in the sample.
        for (Map.Entry<K, Double> candidate : evictionCandidates) {
            K keyToEvict = candidate.getKey();
            cache.remove(keyToEvict);
            accessTimes.remove(keyToEvict);
            accessFrequencies.remove(keyToEvict);
        }

        long evictionTime = System.nanoTime() - startTime;
        metrics.recordEviction(evictionTime);
        metrics.updateSize(cache.size());
    }

    private void checkAdaptiveSizing() {
        if (!adaptiveSizingEnabled)
            return;

        long currentTime = System.currentTimeMillis();
        if (currentTime - lastSizeAdjustment < sizeAdjustmentIntervalMs)
            return;

        double newHitRate = metrics.getHitRate();
        double hitRateChange = newHitRate - currentHitRate;

        if (metrics.getSnapshot().totalRequests < 100)
            return;

        int newMaxSize = currentMaxSize;

        if (hitRateChange > HIT_RATE_IMPROVEMENT_THRESHOLD) {
            if (newHitRate >= targetHitRate) {
                newMaxSize = (int) Math.min(maxSize, currentMaxSize * (1.0 + sizeAdjustmentFactor));
            }
        } else if (hitRateChange < -HIT_RATE_IMPROVEMENT_THRESHOLD) {
            if (newHitRate < targetHitRate) {
                newMaxSize = (int) Math.max(minSize, currentMaxSize * (1.0 - sizeAdjustmentFactor));
            }
        }

        if (newMaxSize != currentMaxSize) {
            currentMaxSize = newMaxSize;
            lastSizeAdjustment = currentTime;
            metrics.recordSizeAdjustment();

            if (cache.size() > currentMaxSize) {
                performEviction();
            }
        }

        currentHitRate = newHitRate;
    }

    private void updateMemoryUsage() {
        long estimatedBytes = cache.size() * 1024L;
        metrics.updateMemoryUsage(estimatedBytes);
    }

    public void setAdaptiveSizingEnabled(boolean enabled) {
        this.adaptiveSizingEnabled = enabled;
    }

    public void setSizeBounds(int minSize, int maxSize) {
        this.minSize = Math.max(1, minSize);
        this.maxSize = Math.max(minSize, maxSize);
        this.currentMaxSize = Math.min(Math.max(currentMaxSize, minSize), maxSize);
    }

    public Map<String, Object> getStatistics() {
        CacheMetrics.CacheMetricsSnapshot snapshot = metrics.getSnapshot();
        Map<String, Object> stats = new HashMap<>();

        stats.put("currentSize", cache.size());
        stats.put("maxSize", currentMaxSize);
        stats.put("minSize", minSize);
        stats.put("absoluteMaxSize", maxSize);
        stats.put("hitRate", snapshot.hitRate);
        stats.put("missRate", metrics.getMissRate());
        stats.put("evictionRate", metrics.getEvictionRate());
        stats.put("averageHitTime", snapshot.averageHitTime);
        stats.put("averageMissTime", snapshot.averageMissTime);
        stats.put("totalRequests", snapshot.totalRequests);
        stats.put("totalEvictions", snapshot.evictions);
        stats.put("estimatedMemoryUsage", snapshot.estimatedMemoryUsage);
        stats.put("sizeAdjustments", snapshot.sizeAdjustments);
        stats.put("adaptiveSizingEnabled", adaptiveSizingEnabled);
        stats.put("targetHitRate", targetHitRate);

        return stats;
    }
}
