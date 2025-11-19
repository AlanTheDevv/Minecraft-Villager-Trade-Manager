package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import com.alan.VillagerTradeManager.services.TradeService;
import com.alan.VillagerTradeManager.services.TradeRegistry;
import com.alan.VillagerTradeManager.services.SimpleTradeMapper;
import com.alan.VillagerTradeManager.validation.InputValidator;
import com.alan.VillagerTradeManager.validation.ValidationResult;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;

import java.util.*;
import java.util.stream.Collectors;


public class PriceCommandHandler implements CommandHandler {

    private final VillagerTradeManager plugin;
    private final TradeService tradeService;

    public PriceCommandHandler(VillagerTradeManager plugin, TradeService tradeService) {
        this.plugin = plugin;
        this.tradeService = tradeService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length == 0) return false;

        String subCommand = args[0].toLowerCase();
        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);

        switch (subCommand) {
            case "setprice":
                return handleSetPriceCommand(sender, subArgs);
            case "listtrades":
                return handleListTradesCommand(sender, subArgs);
            case "resetprice":
                return handleResetPriceCommand(sender, subArgs);
            default:
                return false;
        }
    }

    @Override
    public java.util.List<String> getTabCompletions(CommandSender sender, String[] args) {
        // Handle tab completion for the first argument (profession)
        if (args.length == 0) {
            return getProfessionCompletions("");
        } else if (args.length == 1) {
            return getProfessionCompletions(args[0]);
        } else if (args.length == 2) {
            // Check if args[0] is a valid profession - if so, show trade completions
            String potentialProfession = args[0].toLowerCase();
            if (TradeRegistry.isValidProfession(potentialProfession)) {
                return getTradeCompletions(potentialProfession, args[1]);
            }
            // Otherwise, check the subcommand
            if (args[0].equalsIgnoreCase("setprice") || args[0].equalsIgnoreCase("listtrades") ||
                args[0].equalsIgnoreCase("resetprice")) {
                return getProfessionCompletions(args[1]);
            }
        } else if (args.length == 3) {
            // For setprice/resetprice with profession specified
            if ((args[0].equalsIgnoreCase("setprice") || args[0].equalsIgnoreCase("resetprice"))) {
                String profession = args[1].toLowerCase();
                return getTradeCompletions(profession, args[2]);
            }
        } else if (args.length == 4 && args[0].equalsIgnoreCase("setprice")) {
            // Price completion for simple format
            List<String> completions = Arrays.asList("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "15", "20", "25", "30", "35", "40", "45", "50", "55", "60", "64");
            List<String> matches = new ArrayList<>();
            StringUtil.copyPartialMatches(args[3], completions, matches);
            Collections.sort(matches);
            return matches;
        } else if (args.length == 5 && args[0].equalsIgnoreCase("setprice")) {
            // Emerald cost completion for universal format
            List<String> completions = Arrays.asList("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "15", "20", "25", "30", "35", "40", "45", "50", "55", "60", "64");
            List<String> matches = new ArrayList<>();
            StringUtil.copyPartialMatches(args[4], completions, matches);
            Collections.sort(matches);
            return matches;
        }
        return null;
    }

    private boolean handleSetPriceCommand(CommandSender sender, String[] args) {
        
        

        if (args.length == 3) {
            
            return handleLegacySetPriceCommand(sender, args);
        } else if (args.length == 4) {
            
            return handleSimpleSetPriceCommand(sender, args);
        } else if (args.length == 5) {
            
            return handleUniversalSetPriceCommand(sender, args);
        } else {
            sender.sendMessage("§cUsage:");
            sender.sendMessage("§7Simple: /vtrade setprice <profession> <item_name> <emerald_cost>");
            sender.sendMessage("§7Legacy: /vtrade setprice <enchant> <level> <price>");
            sender.sendMessage("§7Universal: /vtrade setprice <profession> <trade_id> <price> <emerald_cost>");
            sender.sendMessage("§7Examples:");
            sender.sendMessage("  §7/vtrade setprice armorer diamond_leggings 30");
            sender.sendMessage("  §7/vtrade setprice efficiency 1 20");
            sender.sendMessage("  §7/vtrade setprice armorer armorer_l1_coal_15_emerald_1 5 10");
            return true;
        }
    }

    
    private boolean isLegacyEnchantFormat(String[] args) {
        if (args.length != 3) return false;

        String enchantName = args[1].toLowerCase();
        
        return enchantName.matches("^(efficiency|fortune|silk_touch|unbreaking|sharpness|smite|bane_of_arthropods|knockback|fire_aspect|looting|sweeping|protection|fire_protection|feather_falling|blast_protection|projectile_protection|respiration|aqua_affinity|thorns|depth_strider|frost_walker|mending|curse_of_vanishing|curse_of_binding|power|punch|flame|infinity|mending|loyalty|impaling|riptide|channeling|multishot|piercing|quick_charge|soul_speed|swift_sneak)$");
    }

    private boolean handleLegacySetPriceCommand(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§cUsage: /vtrade setprice <enchant> <level> <price>");
            return true;
        }

        String enchantName = args[0].toLowerCase();

        ValidationResult<Integer> levelResult = InputValidator.validateEnchantmentLevel(args[1]);
        if (levelResult.isInvalid()) {
            sender.sendMessage("§c" + levelResult.getFirstError().orElse("Invalid enchantment level"));
            return true;
        }

        ValidationResult<Integer> priceResult = InputValidator.validateEmeraldCost(args[2]);
        if (priceResult.isInvalid()) {
            sender.sendMessage("§c" + priceResult.getFirstError().orElse("Invalid price"));
            return true;
        }

        int level = levelResult.getValue();
        int price = priceResult.getValue();

        
        String itemKey = "enchanted_book_" + enchantName + "_" + level;

        tradeService.getCustomPrices().put(itemKey, price);
        try {
            tradeService.saveCustomPricesToFile(plugin.getPricesFile());
            sender.sendMessage("§aSet custom price for §7" + enchantName + " " + level + " §ato §e" + price + " §aemeralds.");
        } catch (DatabaseException e) {
            sender.sendMessage("§cFailed to save custom price: " + e.getMessage());
            plugin.getLogger().severe("Failed to save custom price for " + enchantName + " " + level + ": " + e.getMessage());
        }

        return true;
    }

    private boolean handleUniversalSetPriceCommand(CommandSender sender, String[] args) {
        
        ValidationResult<String> professionResult = InputValidator.validateProfession(args[1]);
        if (professionResult.isInvalid()) {
            sender.sendMessage("§c" + professionResult.getFirstError().orElse("Invalid profession"));
            return true;
        }

        
        ValidationResult<String> tradeIdResult = InputValidator.validateTradeIdForProfession(args[2], professionResult.getValue());
        if (tradeIdResult.isInvalid()) {
            sender.sendMessage("§c" + tradeIdResult.getFirstError().orElse("Invalid trade ID"));
            return true;
        }

        
        ValidationResult<Integer> priceResult = InputValidator.validateEmeraldCost(args[3]);
        if (priceResult.isInvalid()) {
            sender.sendMessage("§c" + priceResult.getFirstError().orElse("Invalid price"));
            return true;
        }

        
        ValidationResult<Integer> emeraldCostResult = InputValidator.validateEmeraldCost(args[4]);
        if (emeraldCostResult.isInvalid()) {
            sender.sendMessage("§c" + emeraldCostResult.getFirstError().orElse("Invalid emerald cost"));
            return true;
        }

        String profession = professionResult.getValue();
        String tradeId = tradeIdResult.getValue();
        int emeraldCost = emeraldCostResult.getValue();

        
        String priceKey = profession + "_" + tradeId;
        tradeService.getCustomPrices().put(priceKey, emeraldCost);
        try {
            tradeService.saveCustomPricesToFile(plugin.getPricesFile());
            String tradeDescription = TradeRegistry.getTradeDescription(tradeId);
            sender.sendMessage("§aSet custom price for §7" + TradeRegistry.getProfessionDisplayName(profession) +
                " §f" + tradeDescription + " §ato §e" + emeraldCost + " §aemeralds.");
        } catch (DatabaseException e) {
            sender.sendMessage("§cFailed to save custom price: " + e.getMessage());
            plugin.getLogger().severe("Failed to save custom price for " + profession + " " + tradeId + ": " + e.getMessage());
        }

        return true;
    }

    private boolean handleSimpleSetPriceCommand(CommandSender sender, String[] args) {
        
        ValidationResult<String> professionResult = InputValidator.validateProfession(args[1]);
        if (professionResult.isInvalid()) {
            sender.sendMessage("§c" + professionResult.getFirstError().orElse("Invalid profession"));
            return true;
        }

        
        ValidationResult<String> tradeResult = InputValidator.validateSimpleTradeName(args[2], professionResult.getValue());
        if (tradeResult.isInvalid()) {
            sender.sendMessage("§c" + tradeResult.getFirstError().orElse("Invalid trade"));
            sender.sendMessage("§7You can use either simple names (e.g., 'diamond_leggings') or technical IDs.");

            
            String simpleName = args[2].toLowerCase();
            if (simpleName.matches("^(efficiency|fortune|silk_touch|unbreaking|sharpness|smite|bane_of_arthropods|knockback|fire_aspect|looting|sweeping|protection|fire_protection|feather_falling|blast_protection|projectile_protection|respiration|aqua_affinity|thorns|depth_strider|frost_walker|mending|curse_of_vanishing|curse_of_binding|power|punch|flame|infinity|mending|loyalty|impaling|riptide|channeling|multishot|piercing|quick_charge|soul_speed|swift_sneak)$")) {
                sender.sendMessage("§7For enchantments, you must specify the level: §f" + simpleName + "_1§7, §f" + simpleName + "_2§7, etc.");
            }

            return true;
        }

        
        ValidationResult<Integer> costResult = InputValidator.validateEmeraldCost(args[3]);
        if (costResult.isInvalid()) {
            sender.sendMessage("§c" + costResult.getFirstError().orElse("Invalid emerald cost"));
            return true;
        }

        String profession = professionResult.getValue();
        String technicalId = tradeResult.getValue();
        int emeraldCost = costResult.getValue();

        
        String displayName = SimpleTradeMapper.getSimpleName(profession, technicalId);
        if (displayName == null) {
            displayName = technicalId;
        }

        
        String priceKey = profession + "_" + technicalId;
        tradeService.getCustomPrices().put(priceKey, emeraldCost);
        try {
            tradeService.saveCustomPricesToFile(plugin.getPricesFile());
            sender.sendMessage("§aSet custom price for §7" + profession + " " + displayName + " §ato §e" + emeraldCost + " §aemeralds.");
        } catch (DatabaseException e) {
            sender.sendMessage("§cFailed to save custom price: " + e.getMessage());
            plugin.getLogger().severe("Failed to save custom price for " + profession + " " + displayName + ": " + e.getMessage());
        }

        return true;
    }

    private boolean handleListTradesCommand(CommandSender sender, String[] args) {
        if (args.length < 1) {
            // List all professions and their trade counts
            sender.sendMessage("§6Available Professions and Trade Counts:");
            for (String profession : TradeRegistry.getAllProfessions()) {
                List<String> tradeIds = TradeRegistry.getTradesForProfession(profession);
                String displayName = TradeRegistry.getProfessionDisplayName(profession);
                sender.sendMessage("  §a" + displayName + "§7: " + tradeIds.size() + " trades");
            }
            sender.sendMessage("");
            sender.sendMessage("§7Use §f/vtrade listtrades <profession> §7to see detailed trades for a specific profession.");
            return true;
        }

        
        ValidationResult<String> professionResult = InputValidator.validateProfession(args[0]);
        if (professionResult.isInvalid()) {
            sender.sendMessage("§c" + professionResult.getFirstError().orElse("Invalid profession"));
            sender.sendMessage("§7Available professions: " +
                TradeRegistry.getAllProfessions().stream()
                    .map(TradeRegistry::getProfessionDisplayName)
                    .collect(Collectors.joining(", ")));
            return true;
        }

        String profession = professionResult.getValue();

        List<String> tradeIds = TradeRegistry.getTradesForProfession(profession);
        sender.sendMessage("§6" + TradeRegistry.getProfessionDisplayName(profession) + " Trades:");

        
        Set<String> simpleNames = SimpleTradeMapper.getSimpleNames(profession);
        if (!simpleNames.isEmpty()) {
            sender.sendMessage("§7Simple Names (recommended):");
            for (String simpleName : simpleNames) {
                String technicalId = SimpleTradeMapper.getTechnicalId(profession, simpleName);
                Integer customPrice = tradeService.getCustomPrices().get(profession + "_" + technicalId);
                String priceInfo = customPrice != null ? " §7(Custom: §e" + customPrice + "§7)" : "";
                sender.sendMessage("  §a" + simpleName + priceInfo);
            }
            sender.sendMessage("");
        }

        
        sender.sendMessage("§7Technical IDs:");
        for (String tradeId : tradeIds) {
            String description = TradeRegistry.getTradeDescription(tradeId);
            Integer customPrice = tradeService.getCustomPrices().get(profession + "_" + tradeId);
            String priceInfo = customPrice != null ? " §7(Custom: §e" + customPrice + "§7)" : "";
            sender.sendMessage("  §7" + tradeId + ": §f" + description + priceInfo);
        }

        sender.sendMessage("§7Use §f/vtrade setprice " + profession + " <simple_name> <emerald_cost> §7for simple commands.");
        sender.sendMessage("§7Or §f/vtrade setprice " + profession + " <trade_id> <price> <emerald_cost> §7for technical commands.");

        return true;
    }

    private boolean handleResetPriceCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /vtrade resetprice <profession> <trade_id>");
            sender.sendMessage("§7Use §f/vtrade listtrades <profession> §7to see available trades.");
            return true;
        }

        
        ValidationResult<String> professionResult = InputValidator.validateProfession(args[0]);
        if (professionResult.isInvalid()) {
            sender.sendMessage("§c" + professionResult.getFirstError().orElse("Invalid profession"));
            return true;
        }

        
        ValidationResult<String> tradeIdResult = InputValidator.validateTradeIdForProfession(args[1], professionResult.getValue());
        if (tradeIdResult.isInvalid()) {
            sender.sendMessage("§c" + tradeIdResult.getFirstError().orElse("Invalid trade ID"));
            sender.sendMessage("§7Use §f/vtrade listtrades " + professionResult.getValue() + " §7to see available trades.");
            return true;
        }

        String profession = professionResult.getValue();
        String tradeId = tradeIdResult.getValue();

        
        String priceKey = profession + "_" + tradeId;
        Integer removedPrice = tradeService.getCustomPrices().remove(priceKey);

        if (removedPrice != null) {
            try {
                tradeService.saveCustomPricesToFile(plugin.getPricesFile());
                String tradeDescription = TradeRegistry.getTradeDescription(tradeId);
                sender.sendMessage("§aReset price for §7" + TradeRegistry.getProfessionDisplayName(profession) +
                    " §f" + tradeDescription + " §ato default.");
            } catch (DatabaseException e) {
                sender.sendMessage("§cFailed to save price reset: " + e.getMessage());
                plugin.getLogger().severe("Failed to save price reset for " + profession + " " + tradeId + ": " + e.getMessage());
            }
        } else {
            sender.sendMessage("§7No custom price was set for this trade.");
        }

        return true;
    }

    private List<String> getProfessionCompletions(String prefix) {
        List<String> professions = TradeRegistry.getAllProfessions().stream()
            .map(TradeRegistry::getProfessionDisplayName)
            .collect(Collectors.toList());
        List<String> matches = new ArrayList<>();
        StringUtil.copyPartialMatches(prefix, professions, matches);
        Collections.sort(matches);
        return matches;
    }

    private List<String> getTradeCompletions(String profession, String prefix) {
        if (!TradeRegistry.isValidProfession(profession)) {
            return Collections.emptyList();
        }

        // Only show simple names, not technical IDs to avoid duplication
        Set<String> simpleNames = SimpleTradeMapper.getSimpleNames(profession);
        List<String> matches = new ArrayList<>();
        StringUtil.copyPartialMatches(prefix, simpleNames, matches);
        Collections.sort(matches);
        return matches;
    }
}
