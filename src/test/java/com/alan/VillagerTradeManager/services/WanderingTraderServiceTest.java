package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.DatabaseService;
import com.alan.VillagerTradeManager.services.SettingsService;
import com.alan.VillagerTradeManager.services.WanderingTraderService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class WanderingTraderServiceTest {

    @Mock
    private VillagerTradeManager plugin;

    @Mock
    private DatabaseService databaseService;

    @Mock
    private SettingsService settingsService;

    @Mock
    private World world;

    private WanderingTraderService wanderingTraderService;
    private UUID testTraderId;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Mock configuration
        when(plugin.getConfig()).thenReturn(mock(org.bukkit.configuration.file.FileConfiguration.class));
        when(plugin.getConfig().getBoolean("wandering_traders.enabled", true)).thenReturn(true);
        when(plugin.getConfig().getLong("wandering_traders.despawn_warning_minutes", 5L)).thenReturn(5L);
        when(plugin.getConfig().getInt("wandering_traders.max_llamas_per_trader", 2)).thenReturn(2);
        when(plugin.getConfig().getBoolean("wandering_traders.track_llama_companions", true)).thenReturn(true);
        when(plugin.getConfig().getBoolean("wandering_traders.enable_special_trades", true)).thenReturn(true);
        when(plugin.getConfig().getBoolean("logging.debug_trades", false)).thenReturn(false);

        wanderingTraderService = new WanderingTraderService(plugin, databaseService, settingsService);
        testTraderId = UUID.randomUUID();

        when(world.getName()).thenReturn("world");
    }

    @Test
    public void testServiceInitialization() {
        // Test that the service initializes properly
        assertNotNull(wanderingTraderService);
        assertTrue(wanderingTraderService.isWanderingTraderManagementEnabled());
        assertTrue(wanderingTraderService.isTrackLlamaCompanions());
        assertTrue(wanderingTraderService.isEnableSpecialTrades());
        assertEquals(2, wanderingTraderService.getMaxLlamasPerTrader());
    }

    @Test
    public void testSpecialTradeRegistry() {
        // Test that special trades are loaded
        Collection<WanderingTraderService.WanderingTraderTrade> specialTrades =
            wanderingTraderService.getAllSpecialTrades();

        assertNotNull(specialTrades);
        assertFalse(specialTrades.isEmpty());

        // Should have at least the default trades
        assertTrue(specialTrades.size() >= 5);

        // Test getting a specific trade
        WanderingTraderService.WanderingTraderTrade nautilusTrade =
            wanderingTraderService.getSpecialTrade("nautilus_shell_trade");
        assertNotNull(nautilusTrade);
        assertEquals("nautilus_shell_trade", nautilusTrade.getTradeId());
        assertEquals(4, nautilusTrade.getRarity()); // Epic rarity
    }

    @Test
    public void testSpecialTradesByRarity() {
        // Test filtering trades by rarity
        List<WanderingTraderService.WanderingTraderTrade> rareTrades =
            wanderingTraderService.getSpecialTradesByRarity(3, 5); // Rare to Legendary

        assertNotNull(rareTrades);

        // Verify all returned trades are within the rarity range
        for (WanderingTraderService.WanderingTraderTrade trade : rareTrades) {
            assertTrue(trade.getRarity() >= 3 && trade.getRarity() <= 5);
        }
    }

    @Test
    public void testTraderDataCreation() {
        // Test creating trader data
        Location location = new Location(world, 100, 64, 200);
        long spawnTime = System.currentTimeMillis();
        long despawnTime = spawnTime + (50 * 60 * 1000); // 50 minutes
        List<String> availableTrades = Arrays.asList("nautilus_shell_trade", "blue_ice_trade");

        WanderingTraderService.WanderingTraderData data = new WanderingTraderService.WanderingTraderData(
            testTraderId, location, spawnTime, despawnTime, availableTrades);

        assertEquals(testTraderId, data.getTraderId());
        assertEquals(location, data.getSpawnLocation());
        assertEquals(spawnTime, data.getSpawnTime());
        assertEquals(despawnTime, data.getDespawnTime());
        assertEquals(availableTrades, data.getAvailableTrades());
        assertFalse(data.isExpired());
        assertTrue(data.getTimeUntilDespawn() > 0);
    }

    @Test
    public void testExpiredTraderData() {
        // Test expired trader data
        Location location = new Location(world, 100, 64, 200);
        long currentTime = System.currentTimeMillis();
        long spawnTime = currentTime - (60 * 60 * 1000); // 1 hour ago
        long despawnTime = currentTime - (10 * 60 * 1000); // 10 minutes ago (expired)
        List<String> availableTrades = Arrays.asList("phantom_membrane_trade");

        WanderingTraderService.WanderingTraderData data = new WanderingTraderService.WanderingTraderData(
            testTraderId, location, spawnTime, despawnTime, availableTrades);

        assertTrue(data.isExpired());
        assertEquals(0, data.getTimeUntilDespawn()); // Should return 0 for expired traders
    }

    @Test
    public void testSpecialTradeCreation() {
        // Test creating a custom special trade
        List<ItemStack> ingredients = Arrays.asList(new ItemStack(Material.EMERALD, 10));
        ItemStack result = new ItemStack(Material.DIAMOND, 1);
        WanderingTraderService.WanderingTraderTrade trade = new WanderingTraderService.WanderingTraderTrade(
            "test_trade", ingredients, result, 2, true, 25, 0.0f, 3);

        assertEquals("test_trade", trade.getTradeId());
        assertEquals(ingredients, trade.getIngredients());
        assertEquals(result, trade.getResult());
        assertEquals(2, trade.getMaxUses());
        assertTrue(trade.hasExperienceReward());
        assertEquals(25, trade.getVillagerExperience());
        assertEquals(0.0f, trade.getPriceMultiplier(), 0.001f);
        assertEquals(3, trade.getRarity());

        // Test merchant recipe creation
        MerchantRecipe recipe = trade.toMerchantRecipe();
        assertNotNull(recipe);
        assertEquals(result, recipe.getResult());
        assertEquals(ingredients, recipe.getIngredients());
        assertEquals(2, recipe.getMaxUses());
        assertTrue(recipe.hasExperienceReward());
        assertEquals(25, recipe.getVillagerExperience());
    }

    @Test
    public void testAddSpecialTrade() {
        // Test adding a new special trade
        String tradeId = "custom_test_trade";
        List<ItemStack> ingredients = Arrays.asList(new ItemStack(Material.GOLD_INGOT, 5));
        ItemStack result = new ItemStack(Material.GOLDEN_APPLE, 1);

        WanderingTraderService.WanderingTraderTrade trade = new WanderingTraderService.WanderingTraderTrade(
            tradeId, ingredients, result, 1, false, 0, 0.0f, 5);

        wanderingTraderService.addSpecialTrade(trade);

        WanderingTraderService.WanderingTraderTrade retrieved = wanderingTraderService.getSpecialTrade(tradeId);
        assertNotNull(retrieved);
        assertEquals(tradeId, retrieved.getTradeId());
        assertEquals(5, retrieved.getRarity());
    }

    @Test
    public void testServiceShutdown() {
        // Test that shutdown works without errors
        wanderingTraderService.shutdown();
        // Should not throw any exceptions
    }
}