package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.DynamicTradeDetector;
import com.alan.VillagerTradeManager.services.SimpleTradeMapper;
import com.alan.VillagerTradeManager.services.TradeRegistry;
import com.alan.VillagerTradeManager.services.TradeService;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;

import java.util.Collections;
import java.util.List;

public class InspectVillagerCommandHandler implements CommandHandler {

    private final VillagerTradeManager plugin;
    private final TradeService tradeService;

    public InspectVillagerCommandHandler(VillagerTradeManager plugin, TradeService tradeService) {
        this.plugin = plugin;
        this.tradeService = tradeService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        Player player = (Player) sender;
        Villager targetVillager = findTargetVillager(player);

        if (targetVillager == null) {
            sender.sendMessage("§cNo villager found! Look directly at a villager and try again.");
            sender.sendMessage("§7Make sure you're within 5 blocks of the villager.");
            return true;
        }

        inspectVillager(player, targetVillager);
        return true;
    }

    private Villager findTargetVillager(Player player) {
        Villager targetVillager = null;
        org.bukkit.block.Block targetBlock = player.getTargetBlockExact(5);

        if (targetBlock != null && targetBlock.getState() instanceof org.bukkit.block.CreatureSpawner) {
            for (Entity entity : targetBlock.getWorld().getNearbyEntities(targetBlock.getLocation(), 3, 3, 3)) {
                if (entity instanceof Villager) {
                    targetVillager = (Villager) entity;
                    break;
                }
            }
        }

        if (targetVillager == null) {
            RayTraceResult rayTrace = player.getWorld().rayTraceEntities(
                    player.getEyeLocation(),
                    player.getEyeLocation().getDirection(),
                    5.0,
                    entity -> entity instanceof Villager);

            if (rayTrace != null && rayTrace.getHitEntity() instanceof Villager) {
                targetVillager = (Villager) rayTrace.getHitEntity();
            }
        }
        return targetVillager;
    }

    private void inspectVillager(Player sender, Villager targetVillager) {
        String profession = null;
        try {
            if (targetVillager.getProfession() != null && targetVillager.getProfession().getKey() != null) {
                profession = targetVillager.getProfession().getKey().getKey().toLowerCase();
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to get villager profession: " + e.getMessage());
        }

        String professionDisplay = "Unknown";
        if (profession != null) {
            professionDisplay = TradeRegistry.getProfessionDisplayName(profession);
        }

        sender.sendMessage("§6=== Villager Inspection ===");
        sender.sendMessage("§7Profession: §a" + professionDisplay);
        sender.sendMessage("§7Location: §a" + targetVillager.getLocation().getBlockX() + ", " +
                targetVillager.getLocation().getBlockY() + ", " + targetVillager.getLocation().getBlockZ());
        sender.sendMessage("§7UUID: §7" + targetVillager.getUniqueId().toString().substring(0, 8) + "...");
        sender.sendMessage("");

        List<MerchantRecipe> recipes = targetVillager.getRecipes();
        if (recipes.isEmpty()) {
            sender.sendMessage("§7This villager has no trades available.");
            return;
        }

        sender.sendMessage("§6Current Trades (" + recipes.size() + "):");

        for (int i = 0; i < recipes.size(); i++) {
            MerchantRecipe recipe = recipes.get(i);
            ItemStack result = recipe.getResult();
            List<ItemStack> ingredients = recipe.getIngredients();

            String tradeId = TradeRegistry.identifyTrade(profession, result, ingredients);
            String simpleName = null;
            String tradeType = "§cUnknown";

            if (tradeId != null) {
                tradeType = "§aRegistry";
                simpleName = SimpleTradeMapper.getSimpleName(profession, tradeId);
            } else {
                try {
                    DynamicTradeDetector.DetectedTrade detectedTrade = plugin.getDynamicTradeStorageService()
                            .getDetectedTrade(profession, result, ingredients).get();
                    if (detectedTrade != null) {
                        tradeId = detectedTrade.getTradeId();
                        simpleName = detectedTrade.getSimpleName();
                        tradeType = "§eDynamic";
                    }
                } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
                    plugin.getLogger().warning("Failed to check for dynamic trade: " + e.getMessage());
                }
            }

            StringBuilder ingredientsStr = new StringBuilder();
            for (int j = 0; j < ingredients.size(); j++) {
                if (j > 0)
                    ingredientsStr.append(" + ");
                ItemStack ingredient = ingredients.get(j);
                ingredientsStr.append(ingredient.getAmount()).append(" ")
                        .append(ingredient.getType().name().toLowerCase().replace("_", " "));
            }

            sender.sendMessage("§7" + (i + 1) + ". §f" + result.getAmount() + " " +
                    result.getType().name().toLowerCase().replace("_", " ") +
                    " §7← §e" + ingredientsStr.toString());

            StringBuilder metaInfo = new StringBuilder();
            metaInfo.append("     §7Type: ").append(tradeType);

            if (simpleName != null) {
                metaInfo.append(" §7| §7Simple: §a").append(simpleName);
            }

            if (tradeId != null) {
                Integer customPrice = tradeService.getCustomPrices().get(profession + "_" + tradeId);
                if (customPrice != null) {
                    metaInfo.append(" §7| §7Price: §e").append(customPrice).append(" emeralds");
                }
            }

            sender.sendMessage(metaInfo.toString());
        }

        sender.sendMessage("");
        sender.sendMessage("§7Use §f/vtrade setprice §7to customize prices for these trades.");
    }

    @Override
    public List<String> getTabCompletions(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}
