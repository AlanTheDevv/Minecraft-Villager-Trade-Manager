package com.alan.VillagerTradeManager.api;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.*;
import com.alan.VillagerTradeManager.hooks.TradeHookManager;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Test suite for VillagerTradeAPI.
 */
public class VillagerTradeAPITest {

    @Mock
    private VillagerTradeManager plugin;

    @Mock
    private TradeService tradeService;

    @Mock
    private VillagerLevelService levelService;

    @Mock
    private StockService stockService;

    @Mock
    private ReputationService reputationService;

    @Mock
    private SettingsService settingsService;

    @Mock
    private Player player;

    @Mock
    private Villager villager;

    @Mock
    private java.util.logging.Logger logger;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Setup plugin getters
        when(plugin.getTradeService()).thenReturn(tradeService);
        when(plugin.getVillagerLevelService()).thenReturn(levelService);
        when(plugin.getStockService()).thenReturn(stockService);
        when(plugin.getReputationService()).thenReturn(reputationService);
        when(plugin.getSettingsService()).thenReturn(settingsService);
        when(plugin.getLogger()).thenReturn(logger);
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.getDescription()).thenReturn(mock(org.bukkit.plugin.PluginDescriptionFile.class));
        when(plugin.getDescription().getVersion()).thenReturn("11.5");
    }

    /**
     * Helper method to create API instance using reflection since constructor is private
     */
    private VillagerTradeAPI createAPITestInstance() throws Exception {
        java.lang.reflect.Constructor<VillagerTradeAPI> constructor =
            VillagerTradeAPI.class.getDeclaredConstructor(VillagerTradeManager.class);
        constructor.setAccessible(true);
        return constructor.newInstance(plugin);
    }

    @Test
    public void testGetInstanceWithoutPlugin() {
        try (MockedStatic<org.bukkit.Bukkit> bukkitMock = mockStatic(org.bukkit.Bukkit.class)) {
            org.bukkit.plugin.PluginManager pm = mock(org.bukkit.plugin.PluginManager.class);
            org.bukkit.Server server = mock(org.bukkit.Server.class);

            bukkitMock.when(org.bukkit.Bukkit::getPluginManager).thenReturn(pm);
            when(pm.getPlugin("Minecraft-Villager-Trade-Manager")).thenReturn(null);

            VillagerTradeAPI api = VillagerTradeAPI.getInstance();

            assertNull("API should be null when plugin is not loaded", api);
        }
    }

    @Test
    public void testGetInstanceWithPlugin() {
        try (MockedStatic<org.bukkit.Bukkit> bukkitMock = mockStatic(org.bukkit.Bukkit.class)) {
            org.bukkit.plugin.PluginManager pm = mock(org.bukkit.plugin.PluginManager.class);
            org.bukkit.Server server = mock(org.bukkit.Server.class);

            bukkitMock.when(org.bukkit.Bukkit::getPluginManager).thenReturn(pm);
            when(pm.getPlugin("Minecraft-Villager-Trade-Manager")).thenReturn(plugin);

            VillagerTradeAPI api = VillagerTradeAPI.getInstance();

            assertNotNull("API should not be null when plugin is loaded", api);
            assertEquals("11.5", api.getVersion());
            assertTrue(api.isPluginEnabled());
        }
    }

    @Test
    public void testTradeManagementMethods() throws Exception {
        VillagerTradeAPI api = createAPITestInstance();

        when(tradeService.isTradeManagementEnabled()).thenReturn(true);
        assertTrue(api.isTradeManagementEnabled());

        when(tradeService.getCustomPrices()).thenReturn(Map.of("farmer_wheat", 5));
        Map<String, Integer> prices = api.getCustomPrices();
        assertEquals(1, prices.size());
        assertEquals(Integer.valueOf(5), prices.get("farmer_wheat"));

        // Test price modification
        api.setCustomPrice("farmer_carrot", 3);
        verify(tradeService).setCustomPrice("farmer_carrot", 3);

        api.removeCustomPrice("farmer_wheat");
        verify(tradeService).removeCustomPrice("farmer_wheat");
    }

    @Test
    public void testVillagerLevelMethods() throws Exception {
        VillagerTradeAPI api = createAPITestInstance();

        when(levelService.getVillagerProgression(villager)).thenReturn(
            mock(VillagerLevelService.VillagerProgression.class));

        VillagerLevelService.VillagerProgression progression =
            mock(VillagerLevelService.VillagerProgression.class);
        when(levelService.getVillagerProgression(villager)).thenReturn(progression);
        when(progression.getCurrentLevel()).thenReturn(3);
        when(progression.getCurrentXp()).thenReturn(50);
        when(progression.getTotalXpEarned()).thenReturn(150);

        assertEquals(3, api.getVillagerLevel(villager));
        assertEquals(50, api.getVillagerXP(villager));
        assertEquals(150, api.getVillagerTotalXP(villager));

        // Test level setting
        api.setVillagerLevel(villager, 4);
        verify(levelService).setVillagerLevel(villager, 4);

        // Test XP awarding
        api.awardVillagerXP(villager, 25);
        verify(levelService).addVillagerXp(villager, 25);
    }

    @Test
    public void testStockManagementMethods() throws Exception {
        VillagerTradeAPI api = createAPITestInstance();

        when(stockService.getCurrentStock(villager, "farmer", "wheat_trade")).thenReturn(10);
        assertEquals(10, api.getTradeStock(villager, "farmer", "wheat_trade"));

        when(stockService.isTradeAvailable(villager, "farmer", "wheat_trade")).thenReturn(true);
        assertTrue(api.isTradeAvailable(villager, "farmer", "wheat_trade"));

        // Test stock setting
        api.setTradeStock(villager, "farmer", "wheat_trade", 5);
        verify(stockService).setMaxStock(villager, "farmer", "wheat_trade", 5);
    }

    @Test
    public void testReputationMethods() throws Exception {
        VillagerTradeAPI api = createAPITestInstance();

        when(reputationService.getReputationTier(player.getUniqueId())).thenReturn(ReputationService.ReputationTier.TRUSTED);
        when(reputationService.getPlayerReputation(player.getUniqueId())).thenReturn(75);

        assertEquals("trusted", api.getPlayerReputationTier(player));
        assertEquals(75, api.getPlayerReputationScore(player));

        // Test reputation adjustment
        api.adjustPlayerReputation(player, 10);
        verify(reputationService).addReputationPoints(player.getUniqueId(), 10);
    }

    @Test
    public void testHookRegistration() throws Exception {
        VillagerTradeAPI api = createAPITestInstance();

        // Mock the hook manager
        TradeHookManager hookManager = mock(TradeHookManager.class);
        when(plugin.getTradeHookManager()).thenReturn(hookManager);

        // Test hook registration
        api.registerTradeHook(mock(java.util.function.Consumer.class));
        verify(hookManager).registerTradeHook(any());

        api.registerLevelUpHook(mock(java.util.function.Consumer.class));
        verify(hookManager).registerLevelUpHook(any());

        api.registerStockHook(mock(java.util.function.Consumer.class));
        verify(hookManager).registerStockHook(any());
    }

    @Test
    public void testCacheStatistics() throws Exception {
        VillagerTradeAPI api = createAPITestInstance();

        when(tradeService.getCacheStatistics()).thenReturn(Map.of("size", 100, "hits", 50));

        Map<String, Object> stats = api.getCacheStatistics();
        assertEquals(100, stats.get("size"));
        assertEquals(50, stats.get("hits"));
    }

}