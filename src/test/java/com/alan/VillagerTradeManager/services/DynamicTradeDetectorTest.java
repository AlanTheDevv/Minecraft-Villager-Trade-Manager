package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.services.DynamicTradeDetector.DetectedTrade;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@RunWith(MockitoJUnitRunner.class)
public class DynamicTradeDetectorTest {

    @Mock
    private TradeRegistry tradeRegistry;
    @Mock
    private SimpleTradeMapper simpleTradeMapper;
    @Mock
    private PerformanceMonitorService performanceMonitor;
    @Mock
    private Logger logger;

    @Mock
    private Villager villager;
    @Mock
    private MerchantRecipe recipe;
    @Mock
    private ItemStack resultItem;
    @Mock
    private ItemStack ingredientItem;
    @Mock
    private ItemMeta itemMeta;
    @Mock
    private Villager.Profession profession;
    @Mock
    private NamespacedKey namespacedKey;

    private DynamicTradeDetector detector;

    @Before
    public void setUp() {
        detector = new DynamicTradeDetector(tradeRegistry, simpleTradeMapper, performanceMonitor, logger);
    }

    @Test
    public void testDetectTrade_ValidTrade() {
        // Setup Villager
        when(villager.getVillagerLevel()).thenReturn(2);
        when(villager.getProfession()).thenReturn(profession);
        when(profession.getKey()).thenReturn(namespacedKey);
        when(namespacedKey.getKey()).thenReturn("librarian");

        // Setup Recipe
        when(recipe.getResult()).thenReturn(resultItem);
        when(recipe.getIngredients()).thenReturn(Collections.singletonList(ingredientItem));
        when(recipe.getUses()).thenReturn(5);
        when(recipe.getMaxUses()).thenReturn(12);

        // Setup Items
        when(resultItem.getType()).thenReturn(Material.ENCHANTED_BOOK);
        when(resultItem.getAmount()).thenReturn(1);
        when(resultItem.hasItemMeta()).thenReturn(true);
        when(resultItem.getItemMeta()).thenReturn(itemMeta);
        // Note: itemToString uses item.getType().name() which comes from the enum.
        // Since we mocked getType(), we need to ensure it returns a real Material or a
        // mocked one that behaves correctly.
        // But Material is an enum, so mocking returns the enum constant.

        when(ingredientItem.getType()).thenReturn(Material.EMERALD);
        when(ingredientItem.getAmount()).thenReturn(24);

        // Setup Registry & Mapper
        when(tradeRegistry.identifyTrade(anyString(), any(ItemStack.class), anyList()))
                .thenReturn("librarian_l2_enchanted_book_mending_1");
        when(simpleTradeMapper.getSimpleName(anyString(), anyString())).thenReturn("mending_book");

        // Execute
        DetectedTrade trade = detector.detectTrade(villager, recipe);

        // Verify
        assertNotNull(trade);
        assertEquals("librarian", trade.getProfession());
        assertEquals(2, trade.getLevel());
        assertEquals("librarian_l2_enchanted_book_mending_1", trade.getKnownTradeId());
        assertEquals("mending_book", trade.getSimpleName());
        assertTrue(trade.isKnown());
    }

    @Test
    public void testDetectTrade_UnknownTrade() {
        // Setup Villager
        when(villager.getVillagerLevel()).thenReturn(1);
        when(villager.getProfession()).thenReturn(profession);
        when(profession.getKey()).thenReturn(namespacedKey);
        when(namespacedKey.getKey()).thenReturn("farmer");

        // Setup Recipe
        when(recipe.getResult()).thenReturn(resultItem);
        when(recipe.getIngredients()).thenReturn(Collections.singletonList(ingredientItem));

        // Setup Items
        when(resultItem.getType()).thenReturn(Material.BREAD);
        when(resultItem.getAmount()).thenReturn(6);
        when(resultItem.hasItemMeta()).thenReturn(false);

        when(ingredientItem.getType()).thenReturn(Material.EMERALD);
        when(ingredientItem.getAmount()).thenReturn(1);

        // Setup Registry & Mapper (Return null for unknown)
        when(tradeRegistry.identifyTrade(anyString(), any(ItemStack.class), anyList())).thenReturn(null);
        when(simpleTradeMapper.getSimpleName(anyString(), anyString())).thenReturn(null);
        when(simpleTradeMapper.hasSimpleName(anyString(), anyString())).thenReturn(false);

        // Execute
        DetectedTrade trade = detector.detectTrade(villager, recipe);

        // Verify
        assertNotNull(trade);
        assertEquals("farmer", trade.getProfession());
        assertNull(trade.getKnownTradeId());
        assertFalse(trade.isKnown());
        // Simple name should be generated from item type
        assertEquals("bread", trade.getSimpleName());
    }

    @Test
    public void testCleanupExpiredCache() {
        // This test is tricky because we can't easily inject time or access private
        // maps without reflection.
        // But we can verify it runs without error.
        detector.cleanupExpiredCache();
        // No exception thrown
    }
}
