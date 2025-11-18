package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import org.bukkit.entity.Villager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class VillagerLevelServiceTest {

    @Mock
    private VillagerTradeManager plugin;

    @Mock
    private DatabaseService databaseService;

    @Mock
    private Villager villager;

    private VillagerLevelService levelService;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Mock plugin config
        org.bukkit.configuration.file.FileConfiguration mockConfig = mock(org.bukkit.configuration.file.FileConfiguration.class);
        when(plugin.getConfig()).thenReturn(mockConfig);

        // Mock XP requirements
        when(mockConfig.getInt("level_progression.xp_requirements.level_1", 0)).thenReturn(0);
        when(mockConfig.getInt("level_progression.xp_requirements.level_2", 100)).thenReturn(100);
        when(mockConfig.getInt("level_progression.xp_requirements.level_3", 250)).thenReturn(250);
        when(mockConfig.getInt("level_progression.xp_requirements.level_4", 500)).thenReturn(500);
        when(mockConfig.getInt("level_progression.xp_requirements.level_5", 1000)).thenReturn(1000);

        // Mock XP rewards
        when(mockConfig.getInt("level_progression.xp_rewards.tier_1", 5)).thenReturn(5);
        when(mockConfig.getInt("level_progression.xp_rewards.tier_2", 10)).thenReturn(10);
        when(mockConfig.getInt("level_progression.xp_rewards.tier_3", 15)).thenReturn(15);
        when(mockConfig.getInt("level_progression.xp_rewards.tier_4", 20)).thenReturn(20);
        when(mockConfig.getInt("level_progression.xp_rewards.tier_5", 25)).thenReturn(25);

        // Mock other settings
        when(mockConfig.getBoolean("level_progression.enabled", true)).thenReturn(true);
        when(mockConfig.getBoolean("level_progression.trade_availability.hide_unavailable_trades", true)).thenReturn(true);
        when(mockConfig.getDouble("level_progression.bonuses.xp_multiplier", 1.0)).thenReturn(1.0);

        levelService = new VillagerLevelService(plugin, databaseService);
    }

    @Test
    public void testConfigurationLoading() {
        // Test that configuration is loaded correctly
        int[] requirements = levelService.getLevelXpRequirements();
        assertNotNull(requirements);
        assertTrue(requirements.length > 1);

        int reward = levelService.getXpRewardForTradeTier(1);
        assertTrue(reward > 0);
    }

    @Test
    public void testLevelProgressionEnabled() {
        // Test that level progression is enabled by default
        assertTrue(levelService.isEnabled());
    }

    @Test
    public void testXpRequirements() {
        int[] requirements = levelService.getLevelXpRequirements();
        assertEquals(100, requirements[2]); // Level 2 should require 100 XP
        assertEquals(250, requirements[3]); // Level 3 should require 250 XP
    }

    @Test
    public void testXpRewards() {
        assertEquals(5, levelService.getXpRewardForTradeTier(1)); // Tier 1 = 5 XP
        assertEquals(10, levelService.getXpRewardForTradeTier(2)); // Tier 2 = 10 XP
        assertEquals(15, levelService.getXpRewardForTradeTier(3)); // Tier 3 = 15 XP
    }
}