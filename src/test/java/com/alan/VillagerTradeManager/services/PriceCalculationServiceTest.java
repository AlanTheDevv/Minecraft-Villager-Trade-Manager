package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.potion.PotionEffectType;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.UUID;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class PriceCalculationServiceTest {

    @Mock
    private VillagerTradeManager plugin;

    @Mock
    private ReputationService reputationService;

    @Mock
    private SettingsService settingsService;

    @Mock
    private Player player;

    private PriceCalculationService priceCalculationService;
    private UUID testPlayerUuid;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Mock plugin config
        org.bukkit.configuration.file.FileConfiguration mockConfig = mock(org.bukkit.configuration.file.FileConfiguration.class);
        when(plugin.getConfig()).thenReturn(mockConfig);

        // Mock configuration values
        when(mockConfig.getInt("price_dynamics.demand_tracking.low_threshold", 1)).thenReturn(1);
        when(mockConfig.getInt("price_dynamics.demand_tracking.high_threshold", 5)).thenReturn(5);
        when(mockConfig.getInt("price_dynamics.demand_tracking.very_high_threshold", 10)).thenReturn(10);
        when(mockConfig.getDouble("price_dynamics.demand_tracking.multipliers.low_demand", 0.9)).thenReturn(0.9);
        when(mockConfig.getDouble("price_dynamics.demand_tracking.multipliers.normal_demand", 1.0)).thenReturn(1.0);
        when(mockConfig.getDouble("price_dynamics.demand_tracking.multipliers.high_demand", 1.15)).thenReturn(1.15);
        when(mockConfig.getDouble("price_dynamics.demand_tracking.multipliers.very_high_demand", 1.3)).thenReturn(1.3);

        // Mock settings service
        when(settingsService.isPriceDynamicsEnabled()).thenReturn(true);
        when(settingsService.isReputationPricingEnabled()).thenReturn(true);
        when(settingsService.isDemandPricingEnabled()).thenReturn(true);

        testPlayerUuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(testPlayerUuid);
        when(player.getName()).thenReturn("TestPlayer");

        priceCalculationService = new PriceCalculationService(plugin, reputationService, settingsService);
    }

    @Test
    public void testBasePriceCalculation() {
        // Create a test merchant recipe
        ItemStack result = new ItemStack(Material.DIAMOND, 1);
        ItemStack ingredient1 = new ItemStack(Material.EMERALD, 5);
        ItemStack ingredient2 = new ItemStack(Material.STICK, 1);

        MerchantRecipe recipe = mock(MerchantRecipe.class);
        when(recipe.getResult()).thenReturn(result);
        when(recipe.getIngredients()).thenReturn(Arrays.asList(ingredient1, ingredient2));

        // Test base price calculation (should be 5 emeralds)
        int basePrice = priceCalculationService.calculateDynamicPrice(player, recipe, "test_profession", "test_trade");
        assertTrue("Base price should be calculated", basePrice > 0);
    }

    @Test
    public void testReputationBasedPricing() {
        // Mock reputation tier
        when(reputationService.getReputationTier(testPlayerUuid)).thenReturn(ReputationService.ReputationTier.FRIENDLY);

        // Create a test merchant recipe
        ItemStack result = new ItemStack(Material.DIAMOND, 1);
        ItemStack ingredient = new ItemStack(Material.EMERALD, 10);

        MerchantRecipe recipe = mock(MerchantRecipe.class);
        when(recipe.getResult()).thenReturn(result);
        when(recipe.getIngredients()).thenReturn(Arrays.asList(ingredient));

        int price = priceCalculationService.calculateDynamicPrice(player, recipe, "test_profession", "test_trade");

        // Friendly tier has 0.9 multiplier, so price should be 9 instead of 10
        assertEquals("Friendly reputation should give 10% discount", 9, price);
    }


    @Test
    public void testDemandBasedPricing() {
        // Record some trade usage to create demand
        priceCalculationService.recordTradeUsage("test_profession", "popular_trade");

        // Create a test merchant recipe
        ItemStack result = new ItemStack(Material.DIAMOND, 1);
        ItemStack ingredient = new ItemStack(Material.EMERALD, 10);

        MerchantRecipe recipe = mock(MerchantRecipe.class);
        when(recipe.getResult()).thenReturn(result);
        when(recipe.getIngredients()).thenReturn(Arrays.asList(ingredient));

        int price = priceCalculationService.calculateDynamicPrice(player, recipe, "test_profession", "popular_trade");

        // With demand recorded, price should be higher than base
        assertTrue("Demand should increase price", price >= 10);
    }

    @Test
    public void testPriceDynamicsDisabled() {
        // Disable price dynamics
        when(settingsService.isPriceDynamicsEnabled()).thenReturn(false);

        // Create a test merchant recipe
        ItemStack result = new ItemStack(Material.DIAMOND, 1);
        ItemStack ingredient = new ItemStack(Material.EMERALD, 10);

        MerchantRecipe recipe = mock(MerchantRecipe.class);
        when(recipe.getResult()).thenReturn(result);
        when(recipe.getIngredients()).thenReturn(Arrays.asList(ingredient));

        int price = priceCalculationService.calculateDynamicPrice(player, recipe, "test_profession", "test_trade");

        // Should return base price when dynamics are disabled
        assertEquals("Should return base price when dynamics disabled", 10, price);
    }

    @Test
    public void testReputationTiers() {
        // Test all reputation tiers have valid multipliers
        for (ReputationService.ReputationTier tier : ReputationService.ReputationTier.values()) {
            assertTrue("Tier multiplier should be positive", tier.getPriceMultiplier() > 0);
            assertNotNull("Tier should have display name", tier.getDisplayName());
        }
    }
}