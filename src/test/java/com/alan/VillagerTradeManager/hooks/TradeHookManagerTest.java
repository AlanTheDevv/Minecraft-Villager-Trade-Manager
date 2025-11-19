package com.alan.VillagerTradeManager.hooks;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * Test suite for TradeHookManager.
 */
public class TradeHookManagerTest {

    @Mock
    private VillagerTradeManager plugin;

    @Mock
    private Player player;

    @Mock
    private Villager villager;

    @Mock
    private MerchantRecipe recipe;

    @Mock
    private ItemStack result;

    @Mock
    private java.util.logging.Logger logger;

    private TradeHookManager hookManager;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        when(plugin.getLogger()).thenReturn(logger);
        hookManager = new TradeHookManager(plugin);
    }

    @Test
    public void testRegisterTradeHook() {
        Consumer<TradeEventData> hook = mock(Consumer.class);

        hookManager.registerTradeHook(hook);

        assertEquals(1, hookManager.getTradeHookCount());
    }

    @Test
    public void testRegisterLevelUpHook() {
        Consumer<LevelUpEventData> hook = mock(Consumer.class);

        hookManager.registerLevelUpHook(hook);

        assertEquals(1, hookManager.getLevelUpHookCount());
    }

    @Test
    public void testRegisterStockHook() {
        Consumer<StockEventData> hook = mock(Consumer.class);

        hookManager.registerStockHook(hook);

        assertEquals(1, hookManager.getStockHookCount());
    }

    @Test
    public void testUnregisterTradeHook() {
        Consumer<TradeEventData> hook = mock(Consumer.class);

        hookManager.registerTradeHook(hook);
        assertEquals(1, hookManager.getTradeHookCount());

        hookManager.unregisterTradeHook(hook);
        assertEquals(0, hookManager.getTradeHookCount());
    }

    @Test
    public void testFireTradeEvent() {
        AtomicBoolean hookCalled = new AtomicBoolean(false);

        Consumer<TradeEventData> hook = eventData -> {
            hookCalled.set(true);
            assertEquals(player, eventData.getPlayer());
            assertEquals(villager, eventData.getVillager());
            assertEquals(recipe, eventData.getRecipe());
            assertEquals(result, eventData.getResult());
            assertEquals(3, eventData.getTradeTier());
            assertEquals(5.0, eventData.getXpAwarded(), 0.01);
        };

        hookManager.registerTradeHook(hook);
        hookManager.fireTradeEvent(player, villager, recipe, result, 3, 5.0);

        assertTrue("Trade hook should have been called", hookCalled.get());
    }

    @Test
    public void testFireLevelUpEvent() {
        AtomicBoolean hookCalled = new AtomicBoolean(false);

        Consumer<LevelUpEventData> hook = eventData -> {
            hookCalled.set(true);
            assertEquals(villager, eventData.getVillager());
            assertEquals(2, eventData.getOldLevel());
            assertEquals(3, eventData.getNewLevel());
            assertEquals(10, eventData.getXpEarned());
            assertEquals(150, eventData.getTotalXpEarned());
        };

        hookManager.registerLevelUpHook(hook);
        hookManager.fireLevelUpEvent(villager, 2, 3, 10, 150);

        assertTrue("Level up hook should have been called", hookCalled.get());
    }

    @Test
    public void testFireStockEvent() {
        AtomicBoolean hookCalled = new AtomicBoolean(false);

        Consumer<StockEventData> hook = eventData -> {
            hookCalled.set(true);
            assertEquals(villager, eventData.getVillager());
            assertEquals("farmer", eventData.getProfession());
            assertEquals("wheat_trade", eventData.getTradeId());
            assertEquals(5, eventData.getOldStock());
            assertEquals(3, eventData.getNewStock());
            assertEquals("trade_completed", eventData.getChangeReason());
        };

        hookManager.registerStockHook(hook);
        hookManager.fireStockEvent(villager, "farmer", "wheat_trade", 5, 3, "trade_completed");

        assertTrue("Stock hook should have been called", hookCalled.get());
    }

    @Test
    public void testHookExceptionHandling() {
        Consumer<TradeEventData> failingHook = eventData -> {
            throw new RuntimeException("Test exception");
        };

        Consumer<TradeEventData> workingHook = eventData -> {
            // This should still be called even if the first hook fails
        };

        hookManager.registerTradeHook(failingHook);
        hookManager.registerTradeHook(workingHook);

        // This should not throw an exception
        hookManager.fireTradeEvent(player, villager, recipe, result, 1, 1.0);

        // Verify both hooks are still registered (failing hook wasn't removed)
        assertEquals(2, hookManager.getTradeHookCount());
    }

    @Test
    public void testClearAllHooks() {
        Consumer<TradeEventData> tradeHook = mock(Consumer.class);
        Consumer<LevelUpEventData> levelUpHook = mock(Consumer.class);
        Consumer<StockEventData> stockHook = mock(Consumer.class);

        hookManager.registerTradeHook(tradeHook);
        hookManager.registerLevelUpHook(levelUpHook);
        hookManager.registerStockHook(stockHook);

        assertEquals(1, hookManager.getTradeHookCount());
        assertEquals(1, hookManager.getLevelUpHookCount());
        assertEquals(1, hookManager.getStockHookCount());

        hookManager.clearAllHooks();

        assertEquals(0, hookManager.getTradeHookCount());
        assertEquals(0, hookManager.getLevelUpHookCount());
        assertEquals(0, hookManager.getStockHookCount());
    }

    @Test
    public void testMultipleHooks() {
        AtomicBoolean hook1Called = new AtomicBoolean(false);
        AtomicBoolean hook2Called = new AtomicBoolean(false);

        Consumer<TradeEventData> hook1 = eventData -> hook1Called.set(true);
        Consumer<TradeEventData> hook2 = eventData -> hook2Called.set(true);

        hookManager.registerTradeHook(hook1);
        hookManager.registerTradeHook(hook2);

        hookManager.fireTradeEvent(player, villager, recipe, result, 1, 1.0);

        assertTrue("First trade hook should have been called", hook1Called.get());
        assertTrue("Second trade hook should have been called", hook2Called.get());
    }

    @Test
    public void testStockEventDataMethods() {
        StockEventData eventData = new StockEventData(villager, "farmer", "wheat_trade", 10, 7, "trade_completed");

        assertEquals(villager, eventData.getVillager());
        assertEquals("farmer", eventData.getProfession());
        assertEquals("wheat_trade", eventData.getTradeId());
        assertEquals(10, eventData.getOldStock());
        assertEquals(7, eventData.getNewStock());
        assertEquals(-3, eventData.getStockChange());
        assertEquals("trade_completed", eventData.getChangeReason());
        assertTrue(eventData.isStockDecrease());
        assertFalse(eventData.isStockIncrease());
        assertFalse(eventData.isOutOfStock());
    }

    @Test
    public void testTradeEventDataMethods() {
        when(villager.getVillagerLevel()).thenReturn(3);
        when(villager.getProfession()).thenReturn(org.bukkit.entity.Villager.Profession.FARMER);

        TradeEventData eventData = new TradeEventData(player, villager, recipe, result, 3, 15.0);

        assertEquals(player, eventData.getPlayer());
        assertEquals(villager, eventData.getVillager());
        assertEquals(recipe, eventData.getRecipe());
        assertEquals(result, eventData.getResult());
        assertEquals(3, eventData.getTradeTier());
        assertEquals(15.0, eventData.getXpAwarded(), 0.01);
        assertEquals(3, eventData.getVillagerLevel());
        assertEquals("farmer", eventData.getVillagerProfession());
        assertTrue(eventData.getTimestamp() > 0);
    }

    @Test
    public void testLevelUpEventDataMethods() {
        when(villager.getUniqueId()).thenReturn(java.util.UUID.randomUUID());
        when(villager.getProfession()).thenReturn(org.bukkit.entity.Villager.Profession.FARMER);

        LevelUpEventData eventData = new LevelUpEventData(villager, 2, 3, 25, 150);

        assertEquals(villager, eventData.getVillager());
        assertEquals(2, eventData.getOldLevel());
        assertEquals(3, eventData.getNewLevel());
        assertEquals(25, eventData.getXpEarned());
        assertEquals(150, eventData.getTotalXpEarned());
        assertEquals("farmer", eventData.getVillagerProfession());
        assertNotNull(eventData.getVillagerId());
        assertTrue(eventData.getTimestamp() > 0);
    }
}