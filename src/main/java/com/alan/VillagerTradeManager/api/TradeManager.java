package com.alan.VillagerTradeManager.api;
import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.services.*;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
public class TradeManager {
    private final VillagerTradeManager plugin;
    public TradeManager(@NotNull VillagerTradeManager plugin) {
        this.plugin = plugin;
    }
    @Nullable
    public static TradeManager getInstance() {
        VillagerTradeAPI api = VillagerTradeAPI.getInstance();
        if (api == null) return null;
        return new TradeManager((VillagerTradeManager)
            org.bukkit.Bukkit.getPluginManager().getPlugin("Minecraft-Villager-Trade-Manager"));
    }
    @NotNull
    public MerchantRecipe createCustomRecipe(@NotNull ItemStack result,
                                           @NotNull List<ItemStack> ingredients,
                                           int maxUses,
                                           boolean experienceReward,
                                           int villagerExperience) {
        return new MerchantRecipe(result, maxUses);
    }
    public void applyCustomPricing(@NotNull Villager villager,
                                  @NotNull Map<String, Double> priceMultipliers) {
        plugin.getTradeService().processVillagerTrades(villager);
    }
    public void resetVillagerTrades(@NotNull Villager villager) {
        plugin.getLogger().info("Trade reset requested for villager: " + villager.getUniqueId());
    }
    public void applyProfessionPricing(@NotNull String profession,
                                     @NotNull Map<String, Integer> prices) {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            player.getNearbyEntities(32, 32, 32).stream()
                .filter(entity -> entity instanceof Villager)
                .map(entity -> (Villager) entity)
                .filter(villager -> getVillagerProfession(villager).equals(profession))
                .forEach(villager -> {
                    for (Map.Entry<String, Integer> entry : prices.entrySet()) {
                        String tradeKey = profession + "_" + entry.getKey();
                        plugin.getTradeService().getCustomPrices().put(tradeKey, entry.getValue());
                    }
                    plugin.getTradeService().processVillagerTrades(villager);
                });
        }
    }
    public void banItemGlobally(@NotNull org.bukkit.Material material) {
        plugin.getSettingsService().banItem(material.name(), "API");
    }
    public void unbanItemGlobally(@NotNull org.bukkit.Material material) {
        plugin.getSettingsService().unbanItem(material.name());
    }
    @NotNull
    public List<Villager> findVillagersNearby(@NotNull org.bukkit.Location location, double radius) {
        return location.getWorld().getEntitiesByClass(Villager.class).stream()
            .filter(villager -> villager.getLocation().distance(location) <= radius)
            .collect(java.util.stream.Collectors.toList());
    }
    @NotNull
    public VillagerTradeInfo getVillagerTradeInfo(@NotNull Villager villager) {
        VillagerLevelService.VillagerProgression progression = null;
        if (plugin.getVillagerLevelService() != null) {
            try {
                progression = plugin.getVillagerLevelService().getVillagerProgression(villager);
            } catch (DatabaseException e) {
            }
        }
        return new VillagerTradeInfo(
            villager,
            getVillagerProfession(villager),
            plugin.getTradeService().getCacheStatistics(),
            progression
        );
    }
    private String getVillagerProfession(Villager villager) {
        if (villager.getProfession() == null) {
            return "none";
        }
        try {
            return villager.getProfession().getKey().getKey().toLowerCase();
        } catch (Exception e) {
            return villager.getProfession().toString().toLowerCase();
        }
    }
    public static class VillagerTradeInfo {
        private final Villager villager;
        private final String profession;
        private final Map<String, Object> cacheStats;
        private final VillagerLevelService.VillagerProgression progression;
        public VillagerTradeInfo(Villager villager, String profession,
                               Map<String, Object> cacheStats,
                               VillagerLevelService.VillagerProgression progression) {
            this.villager = villager;
            this.profession = profession;
            this.cacheStats = cacheStats;
            this.progression = progression;
        }
        public Villager getVillager() { return villager; }
        public String getProfession() { return profession; }
        public Map<String, Object> getCacheStats() { return cacheStats; }
        public VillagerLevelService.VillagerProgression getProgression() { return progression; }
        public int getLevel() { return progression != null ? progression.getCurrentLevel() : 1; }
        public int getXP() { return progression != null ? progression.getCurrentXp() : 0; }
    }
}