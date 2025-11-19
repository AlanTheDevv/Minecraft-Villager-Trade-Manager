package com.alan.VillagerTradeManager.integration;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.services.*;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Integration tests for service interactions in the Villager Trade Manager.
 * Tests how different services work together to provide complete trade functionality.
 */
public class ServiceIntegrationTest {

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
    private MerchantRecipe recipe;

    @Mock
    private ItemStack result;

    @Mock
    private java.util.logging.Logger logger;

    private StockService stockService;
    private ReputationService reputationService;
    private TradeEnhancementService enhancementService;
    private UUID playerUuid;
    private UUID villagerUuid;

    @Before
    public void setUp() throws DatabaseException {
        MockitoAnnotations.openMocks(this);

        playerUuid = UUID.randomUUID();
        villagerUuid = UUID.randomUUID();

        when(player.getUniqueId()).thenReturn(playerUuid);
        when(villager.getUniqueId()).thenReturn(villagerUuid);
        when(player.getLocation()).thenReturn(location);
        when(location.getWorld()).thenReturn(world);
        when(location.getBlock()).thenReturn(block);
        when(block.getType()).thenReturn(Material.COMPOSTER); // Valid farmer job site

        // Mock settings service
        when(settingsService.getBooleanSetting(anyString())).thenReturn(true);
        when(settingsService.getIntSetting(anyString())).thenReturn(10);

        // Mock database operations
        when(databaseService.executeUpdate(anyString(), any(), anyString())).thenReturn(0);
        // Mock the executeQuery to return a proper StockData object
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(5, 10, 0L, 0L, 0);
            });

        // Mock plugin config and logger
        when(plugin.getConfig()).thenReturn(mock(org.bukkit.configuration.file.FileConfiguration.class));
        when(plugin.getLogger()).thenReturn(logger);

        // Initialize services
        stockService = new StockService(plugin, databaseService, settingsService);
        reputationService = new ReputationService(plugin, databaseService);
        enhancementService = new TradeEnhancementService(plugin, databaseService,
            settingsService, reputationService, mock(TradeService.class));
    }

    @Test
    public void testCompleteTradeWorkflow() throws DatabaseException {
        String tradeId = "farmer_wheat_trade";
        String profession = "farmer";

        // Setup initial state
        when(reputationService.getPlayerReputation(playerUuid)).thenReturn(50);

        // Test 1: Check if trade is available (stock + prerequisites)
        boolean tradeAvailable = stockService.isTradeAvailable(villager, profession, tradeId);
        assertTrue("Trade should be available with stock", tradeAvailable);

        Map<String, Object> context = new HashMap<>();
        boolean enhancedAvailable = enhancementService.isTradeAvailable(tradeId, player, villager, context);
        assertTrue("Enhanced trade should be available", enhancedAvailable);

        // Test 2: Execute trade (stock decrement + reputation impact)
        stockService.recordTradeUsage(villager, profession, tradeId);

        // Verify stock was decremented
        verify(databaseService, atLeastOnce()).executeAsync(any(Runnable.class), anyString());

        // Test 3: Trade completion processing
        enhancementService.onTradeCompleted(tradeId, player, villager);

        // Should trigger discovery and unlock progress recording
        verify(databaseService, atLeast(2)).executeUpdate(anyString(), any(), anyString());
    }

    @Test
    public void testStockAndEnhancementInteraction() throws DatabaseException {
        String tradeId = "librarian_book_trade";
        String profession = "librarian";

        // Setup reputation prerequisite
        enhancementService.addTradePrerequisite(tradeId,
            TradeEnhancementService.PrerequisiteType.REPUTATION_BASED, "25", "Need reputation");

        when(reputationService.getPlayerReputation(playerUuid)).thenReturn(30);

        // Test stock availability
        boolean stockAvailable = stockService.isTradeAvailable(villager, profession, tradeId);
        assertTrue("Stock should be available", stockAvailable);

        // Test enhanced availability (with prerequisites)
        Map<String, Object> context = new HashMap<>();
        boolean enhancedAvailable = enhancementService.isTradeAvailable(tradeId, player, villager, context);
        assertTrue("Enhanced trade should be available with sufficient reputation", enhancedAvailable);

        // Test with insufficient reputation
        when(reputationService.getPlayerReputation(playerUuid)).thenReturn(10);
        boolean notAvailable = enhancementService.isTradeAvailable(tradeId, player, villager, context);
        assertFalse("Enhanced trade should not be available with insufficient reputation", notAvailable);
    }

    @Test
    public void testJobSiteValidationIntegration() throws DatabaseException {
        String tradeId = "farmer_wheat_trade";
        String profession = "farmer";

        // Test with valid job site
        when(block.getType()).thenReturn(Material.COMPOSTER);
        stockService.restockTrade(villager, profession, tradeId);
        verify(databaseService, atLeastOnce()).executeAsync(any(Runnable.class), anyString());

        // Reset mock
        reset(databaseService);
        when(databaseService.executeUpdate(anyString(), any(), anyString())).thenReturn(0);
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(5, 10, 0L, 0L, 0);
            });

        // Test with invalid job site
        when(block.getType()).thenReturn(Material.DIRT);
        stockService.restockTrade(villager, profession, tradeId);

        // Should not trigger database operation due to invalid job site
        verify(databaseService, never()).executeAsync(any(Runnable.class), anyString());
    }

    @Test
    public void testAutomaticRestockingWorkflow() throws DatabaseException {
        String profession = "farmer";

        // Setup villager with low stock
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenAnswer(invocation -> {
                // Create a StockData instance using reflection since it's private
                Class<?> stockDataClass = Class.forName("com.alan.VillagerTradeManager.services.StockService$StockData");
                java.lang.reflect.Constructor<?> constructor = stockDataClass.getDeclaredConstructor(int.class, int.class, long.class, long.class, int.class);
                constructor.setAccessible(true);
                return constructor.newInstance(1, 10, 0L, System.currentTimeMillis() - (31 * 60 * 1000), 0); // 31 minutes ago
            });

        // Process automatic restock
        stockService.processAutomaticRestock(villager, profession);

        // Should trigger restock operation
        verify(databaseService, atLeastOnce()).executeAsync(any(Runnable.class), anyString());
    }

    @Test
    public void testServiceShutdownIntegration() {
        // All services should handle shutdown gracefully
        stockService.shutdown();
        enhancementService.shutdown();

        // Verify caches are cleared
        Map<String, Object> stockStats = stockService.getCacheStatistics();
        assertEquals("Stock cache should be cleared", 0, stockStats.get("stockCacheSize"));

        Map<String, Object> enhancementStats = enhancementService.getCacheStatistics();
        assertEquals("Enhancement cache should be cleared", 0, enhancementStats.get("prerequisiteCacheSize"));
    }

    @Test
    public void testConfigurationChangesPropagation() throws DatabaseException {
        // Test that configuration changes affect service behavior
        stockService.setStockManagementEnabled(false);
        assertFalse("Stock management should be disabled", stockService.isStockManagementEnabled());

        boolean available = stockService.isTradeAvailable(villager, "farmer", "wheat_trade");
        assertTrue("Trade should be available when stock management is disabled", available);

        // Re-enable
        stockService.setStockManagementEnabled(true);
        assertTrue("Stock management should be re-enabled", stockService.isStockManagementEnabled());
    }

    @Test
    public void testErrorHandlingIntegration() throws DatabaseException {
        // Test database error handling
        when(databaseService.executeQuery(anyString(), any(), anyString()))
            .thenThrow(new DatabaseException("Test database error", "test"));

        // Services should handle errors gracefully without throwing
        try {
            stockService.getCurrentStock(villager, "farmer", "wheat_trade");
            enhancementService.getTradePrerequisites("test_trade");
            // If we get here, services handled errors gracefully
            assertTrue("Services handled database errors gracefully", true);
        } catch (Exception e) {
            fail("Services should handle database errors gracefully: " + e.getMessage());
        }
    }

    @Test
    public void testCacheInteractionBetweenServices() throws DatabaseException {
        String tradeId = "farmer_wheat_trade";

        // First access should load from database
        stockService.getCurrentStock(villager, "farmer", tradeId);
        verify(databaseService).executeQuery(anyString(), any(), anyString());

        // Second access should use cache
        reset(databaseService);
        stockService.getCurrentStock(villager, "farmer", tradeId);
        verify(databaseService, never()).executeQuery(anyString(), any(), anyString());
    }

    @Test
    public void testPerformanceUnderLoad() throws DatabaseException {
        // Test performance with multiple operations
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 100; i++) {
            stockService.getCurrentStock(villager, "farmer", "trade_" + i);
            enhancementService.getTradePrerequisites("trade_" + i);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        // Should complete within reasonable time (allowing for test environment)
        assertTrue("Operations should complete within 5 seconds", duration < 5000);
    }

}