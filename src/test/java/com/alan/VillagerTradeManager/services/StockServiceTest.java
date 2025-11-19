package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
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

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Comprehensive unit test suite for StockService.
 * Tests stock management, job site validation, automatic restocking, and cache functionality.
 */
public class StockServiceTest {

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

    @Mock
    private java.util.logging.Logger logger;

    private StockService stockService;
    private UUID villagerUuid;
    private UUID playerUuid;

    @Before
    public void setUp() throws DatabaseException {
        MockitoAnnotations.openMocks(this);

        villagerUuid = UUID.randomUUID();
        playerUuid = UUID.randomUUID();

        when(villager.getUniqueId()).thenReturn(villagerUuid);
        when(player.getUniqueId()).thenReturn(playerUuid);
        when(villager.getLocation()).thenReturn(location);
        when(location.getWorld()).thenReturn(world);
        when(location.getBlock()).thenReturn(block);
        when(plugin.getLogger()).thenReturn(logger);

        // Mock settings service
        when(settingsService.getBooleanSetting("stock_management_enabled")).thenReturn(true);
        when(settingsService.getIntSetting("default_max_stock")).thenReturn(10);
        when(settingsService.getIntSetting("stock_restock_interval_minutes")).thenReturn(30);
        when(settingsService.getBooleanSetting("job_site_validation_enabled")).thenReturn(true);
        when(settingsService.getBooleanSetting("automatic_restocking_enabled")).thenReturn(true);

        // Mock database service for table creation
        when(databaseService.executeUpdate(anyString(), any(), anyString())).thenReturn(0);

        stockService = new StockService(plugin, databaseService, settingsService);
    }

    @Test
    public void testInitialization() throws DatabaseException {
        // Verify table creation was called
        verify(databaseService, times(2)).executeUpdate(anyString(), any(), anyString());
        verify(settingsService, times(5)).getBooleanSetting(anyString());
        verify(settingsService, times(2)).getIntSetting(anyString());
    }

    @Test
    public void testIsTradeAvailable_StockManagementDisabled() throws DatabaseException {
        when(settingsService.getBooleanSetting("stock_management_enabled")).thenReturn(false);
        StockService disabledService = new StockService(plugin, databaseService, settingsService);

        boolean available = disabledService.isTradeAvailable(villager, "farmer", "wheat_trade");
        assertTrue("Trade should be available when stock management is disabled", available);
    }

    @Test
    public void testIsTradeAvailable_StockAvailable() throws DatabaseException {
        // Mock database to return stock data with current stock > 0
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(5, 10, 0L, 0L, 0);
            });

        boolean available = stockService.isTradeAvailable(villager, "farmer", "wheat_trade");
        assertTrue("Trade should be available when stock > 0", available);
    }

    @Test
    public void testIsTradeAvailable_OutOfStock() throws DatabaseException {
        // Mock database to return stock data with current stock = 0
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(0, 10, 0L, 0L, 0);
            });

        boolean available = stockService.isTradeAvailable(villager, "farmer", "wheat_trade");
        assertFalse("Trade should not be available when stock = 0", available);
    }

    @Test
    public void testGetCurrentStock_StockManagementDisabled() throws DatabaseException {
        when(settingsService.getBooleanSetting("stock_management_enabled")).thenReturn(false);
        StockService disabledService = new StockService(plugin, databaseService, settingsService);

        int stock = disabledService.getCurrentStock(villager, "farmer", "wheat_trade");
        assertEquals(-1, stock);
    }

    @Test
    public void testGetCurrentStock_FromDatabase() throws DatabaseException {
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(7, 10, 0L, 0L, 0);
            });

        int stock = stockService.getCurrentStock(villager, "farmer", "wheat_trade");
        assertEquals(7, stock);
    }

    @Test
    public void testGetMaxStock_FromDatabase() throws DatabaseException {
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(5, 15, 0L, 0L, 0);
            });

        int maxStock = stockService.getMaxStock(villager, "farmer", "wheat_trade");
        assertEquals(15, maxStock);
    }

    @Test
    public void testSetMaxStock_ValidValue() throws DatabaseException {
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(5, 10, 0L, 0L, 0);
            });

        stockService.setMaxStock(villager, "farmer", "wheat_trade", 20);

        // Database update should have been triggered
    }

    @Test
    public void testRestockTrade_JobSiteValidationDisabled() throws DatabaseException {
        when(settingsService.getBooleanSetting("job_site_validation_enabled")).thenReturn(false);
        StockService disabledValidationService = new StockService(plugin, databaseService, settingsService);

        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(0, 10, 0L, 0L, 0);
            });

        disabledValidationService.restockTrade(villager, "farmer", "wheat_trade");

        verify(databaseService).executeAsync((Runnable) any(), anyString());
    }

    @Test
    public void testRestockTrade_JobSiteValidationEnabled_ValidJobSite() throws DatabaseException {
        when(block.getType()).thenReturn(Material.COMPOSTER); // Valid farmer job site

        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(0, 10, 0L, 0L, 0);
            });

        stockService.restockTrade(villager, "farmer", "wheat_trade");

        verify(databaseService).executeAsync(any(Runnable.class), anyString());
    }

    @Test
    public void testRestockTrade_JobSiteValidationEnabled_InvalidJobSite() throws DatabaseException {
        when(block.getType()).thenReturn(Material.DIRT); // Invalid job site

        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(0, 10, 0L, 0L, 0);
            });

        stockService.restockTrade(villager, "farmer", "wheat_trade");

        // Should not call executeAsync due to invalid job site
        verify(databaseService, never()).executeAsync(any(Runnable.class), anyString());
    }

    @Test
    public void testGetVillagerStockStats() throws DatabaseException {
        // Mock database to return stock statistics
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenReturn(java.util.Arrays.asList(
                java.util.Map.of("profession", "farmer", "tradeId", "wheat_trade", "currentStock", 5, "maxStock", 10, "totalUsed", 3)
            ));

        Map<String, Object> stats = stockService.getVillagerStockStats(villager);

        assertNotNull(stats);
        assertEquals(1, stats.get("totalTrades"));
        assertTrue(stats.containsKey("tradeStocks"));
    }

    @Test
    public void testConfigurationGettersAndSetters() {
        assertTrue(stockService.isStockManagementEnabled());
        assertEquals(10, stockService.getDefaultMaxStock());
        assertEquals(30, stockService.getRestockIntervalMinutes());
        assertTrue(stockService.isJobSiteValidationEnabled());
        assertTrue(stockService.isAutomaticRestockingEnabled());

        stockService.setStockManagementEnabled(false);
        stockService.setDefaultMaxStock(20);
        stockService.setRestockIntervalMinutes(60);
        stockService.setJobSiteValidationEnabled(false);
        stockService.setAutomaticRestockingEnabled(false);

        assertFalse(stockService.isStockManagementEnabled());
        assertEquals(20, stockService.getDefaultMaxStock());
        assertEquals(60, stockService.getRestockIntervalMinutes());
        assertFalse(stockService.isJobSiteValidationEnabled());
        assertFalse(stockService.isAutomaticRestockingEnabled());
    }

    @Test
    public void testShutdown() throws DatabaseException {
        // Add some data to cache
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(5, 10, 0L, 0L, 0);
            });
        stockService.getCurrentStock(villager, "farmer", "wheat_trade");

        stockService.shutdown();

        // Cache should be cleared
        Map<String, Object> cacheStats = stockService.getCacheStatistics();
        assertEquals(0, cacheStats.get("stockCacheSize"));
    }

    @Test
    public void testGetCacheStatistics() {
        Map<String, Object> stats = stockService.getCacheStatistics();

        assertNotNull(stats);
        assertTrue(stats.containsKey("stockCacheSize"));
        assertTrue(stats.containsKey("stockCacheMax"));
        assertEquals(10000, stats.get("stockCacheMax"));
    }

}