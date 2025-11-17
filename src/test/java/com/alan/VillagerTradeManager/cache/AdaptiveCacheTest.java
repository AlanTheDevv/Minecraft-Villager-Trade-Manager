package com.alan.VillagerTradeManager.cache;

import org.junit.Test;
import static org.junit.Assert.*;


public class AdaptiveCacheTest {

    @Test
    public void testBasicCacheOperations() {
        AdaptiveCache<String, String> cache = new AdaptiveCache<>(10, 100, 85.0, 60000, 0.2);

        
        cache.put("key1", "value1");
        assertEquals("value1", cache.get("key1"));
        assertNull(cache.get("nonexistent"));

        
        assertTrue(cache.containsKey("key1"));
        assertFalse(cache.containsKey("nonexistent"));
    }

    @Test
    public void testCacheEviction() {
        AdaptiveCache<String, String> cache = new AdaptiveCache<>(2, 5, 85.0, 60000, 0.2);

        
        cache.put("key1", "value1");
        cache.put("key2", "value2");
        cache.put("key3", "value3");
        cache.put("key4", "value4");

        
        assertTrue(cache.size() <= 5);
    }

    @Test
    public void testCacheMetrics() {
        AdaptiveCache<String, String> cache = new AdaptiveCache<>(10, 100, 85.0, 60000, 0.2);

        
        cache.put("key1", "value1");
        cache.get("key1"); 
        cache.get("key2"); 

        CacheMetrics metrics = cache.getMetrics();
        assertTrue(metrics.getHitRate() >= 0.0);
        assertTrue(metrics.getMissRate() >= 0.0);
        assertEquals(1L, metrics.getHits());
        assertEquals(1L, metrics.getMisses());
    }

    @Test
    public void testCacheStatistics() {
        AdaptiveCache<String, String> cache = new AdaptiveCache<>(10, 100, 85.0, 60000, 0.2);

        cache.put("key1", "value1");
        cache.get("key1");

        java.util.Map<String, Object> stats = cache.getStatistics();
        assertNotNull(stats);
        assertTrue(stats.containsKey("hitRate"));
        assertTrue(stats.containsKey("currentSize"));
        assertTrue(stats.containsKey("maxSize"));
    }

    @Test
    public void testCacheClear() {
        AdaptiveCache<String, String> cache = new AdaptiveCache<>(10, 100, 85.0, 60000, 0.2);

        cache.put("key1", "value1");
        cache.put("key2", "value2");
        assertEquals(2, cache.size());

        cache.clear();
        assertEquals(0, cache.size());
        assertNull(cache.get("key1"));
    }

    @Test
    public void testRemoveOperation() {
        AdaptiveCache<String, String> cache = new AdaptiveCache<>(10, 100, 85.0, 60000, 0.2);

        cache.put("key1", "value1");
        assertEquals("value1", cache.remove("key1"));
        assertNull(cache.get("key1"));
        assertNull(cache.remove("nonexistent"));
    }
}
