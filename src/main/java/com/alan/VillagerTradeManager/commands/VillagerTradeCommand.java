package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.RestockService;
import com.alan.VillagerTradeManager.services.SettingsService;
import com.alan.VillagerTradeManager.services.TradeService;
import com.alan.VillagerTradeManager.services.TradeRegistry;
import com.alan.VillagerTradeManager.services.SimpleTradeMapper;
import com.alan.VillagerTradeManager.services.TradeCompletionService;
import com.alan.VillagerTradeManager.services.DynamicTradeDetector;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.util.StringUtil;

import java.util.*;
import java.util.stream.Collectors;


public class VillagerTradeCommand implements CommandExecutor, TabCompleter {

    private final VillagerTradeManager plugin;
    private final SettingsService settingsService;
    private final TradeService tradeService;
    private final RestockService restockService;
    private final TradeCompletionService tradeCompletionService;
    private final CommandRegistry commandRegistry;

    public VillagerTradeCommand(VillagerTradeManager plugin, SettingsService settingsService,
                                TradeService tradeService, RestockService restockService) {
        this.plugin = plugin;
        this.settingsService = settingsService;
        this.tradeService = tradeService;
        this.restockService = restockService;
        this.tradeCompletionService = plugin.getTradeCompletionService();

        
        this.commandRegistry = new CommandRegistry();
        registerCommandHandlers();
    }

    private void registerCommandHandlers() {
        
        commandRegistry.registerHandler("setprice", new PriceCommandHandler(plugin, tradeService));
        commandRegistry.registerHandler("listtrades", new PriceCommandHandler(plugin, tradeService));
        commandRegistry.registerHandler("resetprice", new PriceCommandHandler(plugin, tradeService));

        
        commandRegistry.registerHandler("restock", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("restocktime", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("restocklimit", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("unlimitedrestock", new RestockCommandHandler(restockService, settingsService));
        commandRegistry.registerHandler("instantrestock", new RestockCommandHandler(restockService, settingsService));

        
        commandRegistry.registerHandler("on", new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
        commandRegistry.registerHandler("off", new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
        commandRegistry.registerHandler("status", new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
        commandRegistry.registerHandler("memory", new AdminCommandHandler(plugin, tradeService, restockService, settingsService));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("villagertrade")) {
            if (args.length == 0) {
                sender.sendMessage("§cUsage: /villagertrade <on|off|status|setprice|listtrades|resetprice|inspectvillager|analyzetrades|exporttrades|importtrades|cleardynamictrades|tradedetection|restock|restocktime|restocklimit|unlimitedrestock|instantrestock|banitem|unbanitem|listbanneditems>");
                sender.sendMessage("§7Current status: " + (tradeService.isTradeManagementEnabled() ? "§aActive" : "§cInactive"));
                return true;
            }

            String subCommand = args[0].toLowerCase();

            
            if (commandRegistry.isCommandRegistered(subCommand)) {
                String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
                return commandRegistry.handleCommand(sender, subCommand, subArgs);
            }

            
            switch (subCommand) {
                case "inspectvillager":
                    return handleInspectVillagerCommand(sender, Arrays.copyOfRange(args, 1, args.length));
                case "analyzetrades":
                    return handleAnalyzeTradesCommand(sender, Arrays.copyOfRange(args, 1, args.length));
                case "exporttrades":
                    return handleExportTradesCommand(sender, Arrays.copyOfRange(args, 1, args.length));
                case "importtrades":
                    return handleImportTradesCommand(sender, Arrays.copyOfRange(args, 1, args.length));
                case "cleardynamictrades":
                    return handleClearDynamicTradesCommand(sender, Arrays.copyOfRange(args, 1, args.length));
                case "tradedetection":
                    return handleTradeDetectionCommand(sender, Arrays.copyOfRange(args, 1, args.length));
                case "banitem":
                    return handleBanItemCommand(sender, Arrays.copyOfRange(args, 1, args.length));
                case "unbanitem":
                    return handleUnbanItemCommand(sender, Arrays.copyOfRange(args, 1, args.length));
                case "listbanneditems":
                    return handleListBannedItemsCommand(sender, Arrays.copyOfRange(args, 1, args.length));
                default:
                    sender.sendMessage("§cUsage: /villagertrade <on|off|status|setprice|listtrades|resetprice|inspectvillager|analyzetrades|exporttrades|importtrades|cleardynamictrades|tradedetection|restock|restocktime|restocklimit|unlimitedrestock|instantrestock|banitem|unbanitem|listbanneditems>");
                    sender.sendMessage("§7Current status: " + (tradeService.isTradeManagementEnabled() ? "§aActive" : "§cInactive"));
                    return true;
            }
        }
        return false;
    }




    private boolean handleInspectVillagerCommand(CommandSender sender, String[] args) {
        
        if (!(sender instanceof org.bukkit.entity.Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;

        
        org.bukkit.entity.Villager targetVillager = null;
        org.bukkit.block.Block targetBlock = player.getTargetBlockExact(5);

        if (targetBlock != null && targetBlock.getState() instanceof org.bukkit.block.CreatureSpawner) {
            
            for (org.bukkit.entity.Entity entity : targetBlock.getWorld().getNearbyEntities(targetBlock.getLocation(), 3, 3, 3)) {
                if (entity instanceof org.bukkit.entity.Villager) {
                    targetVillager = (org.bukkit.entity.Villager) entity;
                    break;
                }
            }
        }

        
        if (targetVillager == null) {
            org.bukkit.util.RayTraceResult rayTrace = player.getWorld().rayTraceEntities(
                player.getEyeLocation(),
                player.getEyeLocation().getDirection(),
                5.0,
                entity -> entity instanceof org.bukkit.entity.Villager
            );

            if (rayTrace != null && rayTrace.getHitEntity() instanceof org.bukkit.entity.Villager) {
                targetVillager = (org.bukkit.entity.Villager) rayTrace.getHitEntity();
            }
        }

        if (targetVillager == null) {
            sender.sendMessage("§cNo villager found! Look directly at a villager and try again.");
            sender.sendMessage("§7Make sure you're within 5 blocks of the villager.");
            return true;
        }

        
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

        
        List<org.bukkit.inventory.MerchantRecipe> recipes = targetVillager.getRecipes();
        if (recipes.isEmpty()) {
            sender.sendMessage("§7This villager has no trades available.");
            return true;
        }

        sender.sendMessage("§6Current Trades (" + recipes.size() + "):");

        for (int i = 0; i < recipes.size(); i++) {
            org.bukkit.inventory.MerchantRecipe recipe = recipes.get(i);
            org.bukkit.inventory.ItemStack result = recipe.getResult();
            List<org.bukkit.inventory.ItemStack> ingredients = recipe.getIngredients();

            
            String tradeId = TradeRegistry.identifyTrade(profession, result, ingredients);
            String simpleName = null;
            String tradeType = "§cUnknown";

            if (tradeId != null) {
                tradeType = "§aRegistry";
                simpleName = SimpleTradeMapper.getSimpleName(profession, tradeId);
            } else {
                
                try {
                    DynamicTradeDetector.DetectedTrade detectedTrade = plugin.getDynamicTradeStorageService().getDetectedTrade(profession, result, ingredients).get();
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
                if (j > 0) ingredientsStr.append(" + ");
                org.bukkit.inventory.ItemStack ingredient = ingredients.get(j);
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
        sender.sendMessage("§7Use §f/villagertrade setprice §7to customize prices for these trades.");

        return true;
    }

    private boolean handleAnalyzeTradesCommand(CommandSender sender, String[] args) {
        sender.sendMessage("§6=== Trade Analysis ===");

        
        try {
            Map<String, Integer> stats = plugin.getDynamicTradeStorageService().getTradeStatistics().get();

            sender.sendMessage("§7Dynamic Trade Detection:");
            sender.sendMessage("  §7Total Detected Trades: §a" + stats.getOrDefault("total", 0));
            sender.sendMessage("  §7Active Trades: §a" + stats.getOrDefault("total", 0));
            sender.sendMessage("  §7Unique Trade Types: §a" + stats.size());
            sender.sendMessage("  §7Last Detection: §a" + "Real-time");

            
            if (!stats.isEmpty()) {
                sender.sendMessage("");
                sender.sendMessage("§7Trades by Profession:");
                stats.entrySet().stream()
                    .filter(entry -> !entry.getKey().equals("total"))
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .forEach(entry -> {
                        String professionDisplay = TradeRegistry.getProfessionDisplayName(entry.getKey());
                        sender.sendMessage("  §7" + professionDisplay + ": §a" + entry.getValue());
                    });
            }

        } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
            sender.sendMessage("§cFailed to retrieve trade statistics: " + e.getMessage());
        }

        
        Map<String, Integer> customPrices = tradeService.getCustomPrices();
        sender.sendMessage("");
        sender.sendMessage("§7Custom Pricing:");
        sender.sendMessage("  §7Total Custom Prices: §a" + customPrices.size());

        if (!customPrices.isEmpty()) {
            
            Map<String, Integer> professionPrices = new HashMap<>();
            for (String key : customPrices.keySet()) {
                String profession = key.split("_")[0];
                professionPrices.put(profession, professionPrices.getOrDefault(profession, 0) + 1);
            }

            sender.sendMessage("  §7Prices by Profession:");
            professionPrices.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .forEach(entry -> {
                    String professionDisplay = TradeRegistry.getProfessionDisplayName(entry.getKey());
                    sender.sendMessage("    §7" + professionDisplay + ": §a" + entry.getValue());
                });
        }

        return true;
    }

    private boolean handleExportTradesCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof org.bukkit.entity.Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        String format = args.length > 1 ? args[1].toLowerCase() : "json";
        if (!format.equals("json") && !format.equals("yaml")) {
            sender.sendMessage("§cInvalid format! Use 'json' or 'yaml'.");
            return true;
        }

        try {
            java.io.File exportFile = new java.io.File(plugin.getDataFolder(),
                "trade_export_" + System.currentTimeMillis() + "." + format);

            Map<String, Object> exportData = new HashMap<>();
            exportData.put("export_timestamp", System.currentTimeMillis());
            exportData.put("plugin_version", "11.0");
            exportData.put("server_version", plugin.getServer().getVersion());
            exportData.put("custom_prices", tradeService.getCustomPrices());

            
            try {
                Map<String, Integer> dynamicStats = plugin.getDynamicTradeStorageService().getTradeStatistics().get();
                exportData.put("dynamic_trade_stats", dynamicStats);
            } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
                exportData.put("dynamic_trade_stats", "Export failed: " + e.getMessage());
            }

            
            try (java.io.FileWriter writer = new java.io.FileWriter(exportFile)) {
                if (format.equals("json")) {
                    
                    writer.write("{\n");
                    writer.write("  \"export_info\": {\n");
                    writer.write("    \"timestamp\": " + exportData.get("export_timestamp") + ",\n");
                    writer.write("    \"plugin_version\": \"" + exportData.get("plugin_version") + "\",\n");
                    writer.write("    \"server_version\": \"" + exportData.get("server_version") + "\"\n");
                    writer.write("  },\n");
                    writer.write("  \"custom_prices\": {\n");

                    @SuppressWarnings("unchecked")
                    Map<String, Integer> prices = (Map<String, Integer>) exportData.get("custom_prices");
                    int i = 0;
                    for (Map.Entry<String, Integer> entry : prices.entrySet()) {
                        writer.write("    \"" + entry.getKey() + "\": " + entry.getValue());
                        if (i < prices.size() - 1) writer.write(",");
                        writer.write("\n");
                        i++;
                    }
                    writer.write("  }\n");
                    writer.write("}\n");
                } else {
                    
                    writer.write("# Villager Trade Manager Export\n");
                    writer.write("# Generated: " + new java.util.Date() + "\n");
                    writer.write("# Plugin Version: " + exportData.get("plugin_version") + "\n\n");
                    writer.write("export_info:\n");
                    writer.write("  timestamp: " + exportData.get("export_timestamp") + "\n");
                    writer.write("  plugin_version: \"" + exportData.get("plugin_version") + "\"\n");
                    writer.write("  server_version: \"" + exportData.get("server_version") + "\"\n\n");
                    writer.write("custom_prices:\n");

                    @SuppressWarnings("unchecked")
                    Map<String, Integer> prices = (Map<String, Integer>) exportData.get("custom_prices");
                    for (Map.Entry<String, Integer> entry : prices.entrySet()) {
                        writer.write("  " + entry.getKey() + ": " + entry.getValue() + "\n");
                    }
                }
            }

            sender.sendMessage("§aTrade configuration exported to: §f" + exportFile.getName());
            sender.sendMessage("§7File location: §f" + exportFile.getAbsolutePath());

        } catch (Exception e) {
            sender.sendMessage("§cFailed to export trade configuration: " + e.getMessage());
        }

        return true;
    }

    private boolean handleImportTradesCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof org.bukkit.entity.Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage("§cUsage: /villagertrade importtrades <filename>");
            sender.sendMessage("§7File should be in the plugin's data folder.");
            return true;
        }

        String filename = args[1];
        java.io.File importFile = new java.io.File(plugin.getDataFolder(), filename);

        if (!importFile.exists()) {
            sender.sendMessage("§cFile not found: §f" + filename);
            sender.sendMessage("§7Files should be placed in: §f" + plugin.getDataFolder().getAbsolutePath());
            return true;
        }

        try {
            sender.sendMessage("§6Importing trade configuration from: §f" + filename);

            
            String format = filename.toLowerCase().endsWith(".yaml") || filename.toLowerCase().endsWith(".yml") ? "yaml" : "json";

            
            Map<String, Object> importData = parseImportFile(importFile, format);

            if (importData == null) {
                sender.sendMessage("§cFailed to parse import file. Invalid format or corrupted file.");
                return true;
            }

            
            @SuppressWarnings("unchecked")
            Map<String, Integer> customPrices = (Map<String, Integer>) importData.get("custom_prices");
            if (customPrices != null && !customPrices.isEmpty()) {
                tradeService.getCustomPrices().putAll(customPrices);
                sender.sendMessage("§aImported §f" + customPrices.size() + " §acustom prices.");
            } else {
                sender.sendMessage("§7No custom prices found in import file.");
            }

            
            sender.sendMessage("§aTrade configuration imported successfully!");
            sender.sendMessage("§7Imported by: §f" + sender.getName());
            sender.sendMessage("§7Use §f/villagertrade status §7to verify the changes.");

        } catch (Exception e) {
            sender.sendMessage("§cFailed to import trade configuration: " + e.getMessage());
            plugin.getLogger().warning("Import error: " + e.getMessage());
        }

        return true;
    }

    
    private Map<String, Object> parseImportFile(java.io.File file, String format) throws Exception {
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))) {
            if (format.equals("json")) {
                return parseJsonImport(reader);
            } else {
                return parseYamlImport(reader);
            }
        }
    }

    
    private Map<String, Object> parseJsonImport(java.io.BufferedReader reader) throws Exception {
        StringBuilder jsonContent = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            jsonContent.append(line);
        }

        
        String content = jsonContent.toString().trim();
        Map<String, Object> result = new HashMap<>();

        
        int pricesStart = content.indexOf("\"custom_prices\":");
        if (pricesStart != -1) {
            int braceStart = content.indexOf("{", pricesStart);
            int braceEnd = content.lastIndexOf("}");

            if (braceStart != -1 && braceEnd != -1 && braceEnd > braceStart) {
                String pricesSection = content.substring(braceStart + 1, braceEnd);
                Map<String, Integer> prices = parseJsonPrices(pricesSection);
                result.put("custom_prices", prices);
            }
        }

        return result;
    }

    
    private Map<String, Object> parseYamlImport(java.io.BufferedReader reader) throws Exception {
        Map<String, Object> result = new HashMap<>();
        Map<String, Integer> prices = new HashMap<>();
        boolean inCustomPrices = false;

        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();

            if (line.startsWith("custom_prices:")) {
                inCustomPrices = true;
                continue;
            }

            if (inCustomPrices && !line.isEmpty() && !line.startsWith("#")) {
                if (line.startsWith("export_info:") || line.startsWith("dynamic_trade_stats:")) {
                    inCustomPrices = false;
                    continue;
                }

                
                int colonIndex = line.indexOf(":");
                if (colonIndex != -1) {
                    String key = line.substring(0, colonIndex).trim();
                    String valueStr = line.substring(colonIndex + 1).trim();
                    try {
                        int value = Integer.parseInt(valueStr);
                        prices.put(key, value);
                    } catch (NumberFormatException e) {
                        
                    }
                }
            }
        }

        result.put("custom_prices", prices);
        return result;
    }

    
    private Map<String, Integer> parseJsonPrices(String pricesSection) {
        Map<String, Integer> prices = new HashMap<>();
        String[] entries = pricesSection.split(",");

        for (String entry : entries) {
            entry = entry.trim();
            if (entry.isEmpty()) continue;

            int colonIndex = entry.indexOf(":");
            if (colonIndex != -1) {
                String key = entry.substring(0, colonIndex).trim();
                String valueStr = entry.substring(colonIndex + 1).trim();

                
                if (key.startsWith("\"") && key.endsWith("\"")) {
                    key = key.substring(1, key.length() - 1);
                }

                try {
                    int value = Integer.parseInt(valueStr);
                    prices.put(key, value);
                } catch (NumberFormatException e) {
                    
                }
            }
        }

        return prices;
    }

    private boolean handleClearDynamicTradesCommand(CommandSender sender, String[] args) {
        sender.sendMessage("§6=== Clearing Dynamic Trade Data ===");

        try {
            int clearedCount = plugin.getDynamicTradeStorageService().clearOldTrades(30).get(); 
            sender.sendMessage("§aCleared §f" + clearedCount + " §aold dynamic trade records.");

            
            plugin.getTradeCompletionService().refreshCache();
            sender.sendMessage("§aTrade completion cache refreshed.");

        } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
            sender.sendMessage("§cFailed to clear dynamic trade data: " + e.getMessage());
        }

        return true;
    }

    private boolean handleTradeDetectionCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /villagertrade tradedetection <on|off|status>");
            boolean isEnabled = settingsService.getBooleanSetting("dynamic_trade_detection_enabled");
            sender.sendMessage("§7Current status: " + (isEnabled ? "§aEnabled" : "§cDisabled"));
            return true;
        }

        String action = args[1].toLowerCase();

        if (action.equals("on")) {
            settingsService.saveSettingToDatabase("dynamic_trade_detection_enabled", "true");
            sender.sendMessage("§aDynamic trade detection enabled!");
        } else if (action.equals("off")) {
            settingsService.saveSettingToDatabase("dynamic_trade_detection_enabled", "false");
            sender.sendMessage("§aDynamic trade detection disabled!");
        } else if (action.equals("status")) {
            boolean isEnabled = settingsService.getBooleanSetting("dynamic_trade_detection_enabled");
            sender.sendMessage("§7Dynamic trade detection is currently: " + (isEnabled ? "§aEnabled" : "§cDisabled"));
        } else {
            sender.sendMessage("§cInvalid action! Use 'on', 'off', or 'status'.");
        }

        return true;
    }



    private boolean handleBanItemCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /villagertrade banitem <item_type>");
            sender.sendMessage("§7Example: /villagertrade banitem diamond_helmet");
            sender.sendMessage("§7This will disable ALL trades that result in diamond helmets (including enchanted ones).");
            return true;
        }

        String itemType = args[1].toUpperCase();

        
        try {
            Material.valueOf(itemType);
        } catch (IllegalArgumentException e) {
            sender.sendMessage("§cInvalid item type! §f" + itemType + " §cis not a valid Minecraft item.");
            sender.sendMessage("§7Use item names like: DIAMOND_HELMET, ENCHANTED_GOLDEN_APPLE, etc.");
            return true;
        }

        
        if (settingsService.isItemBanned(itemType)) {
            sender.sendMessage("§cItem §f" + itemType.toLowerCase() + " §cis already banned!");
            return true;
        }

        
        String bannedBy = sender.getName();
        settingsService.banItem(itemType, bannedBy);

        sender.sendMessage("§aSuccessfully banned item §f" + itemType.toLowerCase() + "§a from villager trades.");
        sender.sendMessage("§7All villagers will no longer offer trades for this item.");
        sender.sendMessage("§7Banned by: §f" + bannedBy);

        return true;
    }

    private boolean handleUnbanItemCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /villagertrade unbanitem <item_type>");
            sender.sendMessage("§7Use §f/villagertrade listbanneditems §7to see banned items.");
            return true;
        }

        String itemType = args[1].toUpperCase();

        
        if (!settingsService.isItemBanned(itemType)) {
            sender.sendMessage("§cItem §f" + itemType.toLowerCase() + " §cis not currently banned!");
            return true;
        }

        
        settingsService.unbanItem(itemType);

        sender.sendMessage("§aSuccessfully unbanned item §f" + itemType.toLowerCase() + "§a.");
        sender.sendMessage("§7Villagers can now offer trades for this item again.");
        sender.sendMessage("§7Unbanned by: §f" + sender.getName());

        return true;
    }


    private boolean handleListBannedItemsCommand(CommandSender sender, String[] args) {
        java.util.List<String> bannedItems = settingsService.getAllBannedItems();

        if (bannedItems.isEmpty()) {
            sender.sendMessage("§6=== Banned Items ===");
            sender.sendMessage("§7No items are currently banned from villager trades.");
            return true;
        }

        sender.sendMessage("§6=== Banned Items ===");
        sender.sendMessage("§7These items cannot be obtained through villager trades:");

        for (String itemType : bannedItems) {
            sender.sendMessage("  §7- §c" + itemType.toLowerCase());
        }

        sender.sendMessage("");
        sender.sendMessage("§7Use §f/villagertrade unbanitem <item> §7to allow trades for an item again.");
        sender.sendMessage("§7Total banned items: §c" + bannedItems.size());

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (command.getName().equalsIgnoreCase("villagertrade")) {
            if (args.length == 1) {
                List<String> completions = new ArrayList<>();
                List<String> commands = Arrays.asList(
                        "on", "off", "status", "setprice", "listtrades", "resetprice",
                        "inspectvillager", "analyzetrades", "exporttrades", "importtrades",
                        "cleardynamictrades", "tradedetection",
                        "restock", "restocktime", "restocklimit", "unlimitedrestock", "instantrestock",
                        "banitem", "unbanitem", "listbanneditems"
                );

                StringUtil.copyPartialMatches(args[0], commands, completions);
                Collections.sort(completions);
                return completions;
            } else {
                
                String subCommand = args[0].toLowerCase();
                if (commandRegistry.isCommandRegistered(subCommand)) {
                    String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
                    List<String> completions = commandRegistry.getTabCompletions(sender, subCommand, subArgs);
                    if (completions != null) {
                        return completions;
                    }
                }

                
                if (args.length == 2 && args[0].equalsIgnoreCase("exporttrades")) {
                    List<String> completions = Arrays.asList("json", "yaml");
                    List<String> matches = new ArrayList<>();
                    StringUtil.copyPartialMatches(args[1], completions, matches);
                    Collections.sort(matches);
                    return matches;
                } else if (args.length == 2 && (args[0].equalsIgnoreCase("banitem") ||
                        args[0].equalsIgnoreCase("unbanitem"))) {
                    
                    List<String> itemCompletions = Arrays.stream(Material.values())
                        .map(material -> material.name().toLowerCase())
                        .collect(Collectors.toList());
                    List<String> matches = new ArrayList<>();
                    StringUtil.copyPartialMatches(args[1], itemCompletions, matches);
                    Collections.sort(matches);
                    return matches;
                }
            }
        }
        return Collections.emptyList();
    }
}

