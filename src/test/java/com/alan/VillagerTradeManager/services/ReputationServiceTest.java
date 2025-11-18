package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.DatabaseService;
import org.bukkit.entity.Player;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.UUID;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class ReputationServiceTest {

    @Mock
    private VillagerTradeManager plugin;

    @Mock
    private DatabaseService databaseService;

    @Mock
    private Player player;

    private ReputationService reputationService;
    private UUID testPlayerUuid;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        reputationService = new ReputationService(plugin, databaseService);
        testPlayerUuid = UUID.randomUUID();

        when(player.getUniqueId()).thenReturn(testPlayerUuid);
        when(player.getName()).thenReturn("TestPlayer");
    }

    @Test
    public void testGetPlayerReputation_NewPlayer() {
        // Test getting reputation for a new player (should return 0)
        int reputation = reputationService.getPlayerReputation(testPlayerUuid);
        assertEquals(0, reputation);
    }

    @Test
    public void testGetReputationTier() {
        // Test reputation tier calculation
        assertEquals(ReputationService.ReputationTier.HOSTILE,
            reputationService.getReputationTier(-300));
        assertEquals(ReputationService.ReputationTier.SUSPICIOUS,
            reputationService.getReputationTier(-100));
        assertEquals(ReputationService.ReputationTier.NEUTRAL,
            reputationService.getReputationTier(0));
        assertEquals(ReputationService.ReputationTier.FRIENDLY,
            reputationService.getReputationTier(100));
        assertEquals(ReputationService.ReputationTier.TRUSTED,
            reputationService.getReputationTier(300));
        assertEquals(ReputationService.ReputationTier.HEROIC,
            reputationService.getReputationTier(600));
    }

    @Test
    public void testReputationTierPriceMultipliers() {
        // Test that reputation tiers have correct price multipliers
        assertEquals(1.5, ReputationService.ReputationTier.HOSTILE.getPriceMultiplier(), 0.001);
        assertEquals(1.2, ReputationService.ReputationTier.SUSPICIOUS.getPriceMultiplier(), 0.001);
        assertEquals(1.0, ReputationService.ReputationTier.NEUTRAL.getPriceMultiplier(), 0.001);
        assertEquals(0.9, ReputationService.ReputationTier.FRIENDLY.getPriceMultiplier(), 0.001);
        assertEquals(0.8, ReputationService.ReputationTier.TRUSTED.getPriceMultiplier(), 0.001);
        assertEquals(0.7, ReputationService.ReputationTier.HEROIC.getPriceMultiplier(), 0.001);
    }

    @Test
    public void testConstants() {
        // Test that reputation constants are properly defined
        assertEquals(50, ReputationService.RAID_PARTICIPATION_POINTS);
        assertEquals(-30, ReputationService.HERO_VILLAGER_KILL_POINTS);
        assertEquals(-500, ReputationService.MIN_REPUTATION);
        assertEquals(1000, ReputationService.MAX_REPUTATION);
        assertEquals(0, ReputationService.NEUTRAL_REPUTATION);
    }
}