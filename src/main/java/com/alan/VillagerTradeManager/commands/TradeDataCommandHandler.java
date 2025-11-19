package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.TradeService;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.*;

public class TradeDataCommandHandler implements CommandHandler {

    private final VillagerTradeManager plugin;
    private final TradeService tradeService;

    public TradeDataCommandHandler(VillagerTradeManager plugin, TradeService tradeService) {
        this.plugin = plugin;
        this.tradeService = tradeService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        if (args.length == 0)
            return false;

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "exporttrades":
                return handleExportTrades(sender, args);
            case "importtrades":
                return handleImportTrades(sender, args);
            case "cleardynamictrades":
                return handleClearDynamicTrades(sender, args);
            default:
                return false;
        }
    }

    private boolean handleExportTrades(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        String format = args.length > 1 ? args[1].toLowerCase() : "json";
        if (!format.equals("json") && !format.equals("yaml")) {
            sender.sendMessage("§cInvalid format! Use 'json' or 'yaml'.");
            return true;
        }

        try {
            File exportFile = new File(plugin.getDataFolder(),
                    "trade_export_" + System.currentTimeMillis() + "." + format);

            Map<String, Object> exportData = new HashMap<>();
            exportData.put("export_timestamp", System.currentTimeMillis());
            exportData.put("plugin_version", plugin.getPluginMeta().getVersion());
            exportData.put("server_version", plugin.getServer().getVersion());
            exportData.put("custom_prices", tradeService.getCustomPrices());

            try {
                Map<String, Integer> dynamicStats = plugin.getDynamicTradeStorageService().getTradeStatistics().get();
                exportData.put("dynamic_trade_stats", dynamicStats);
            } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
                exportData.put("dynamic_trade_stats", "Export failed: " + e.getMessage());
            }

            try (FileWriter writer = new FileWriter(exportFile)) {
                if (format.equals("json")) {
                    writeJsonExport(writer, exportData);
                } else {
                    writeYamlExport(writer, exportData);
                }
            }

            sender.sendMessage("§aTrade configuration exported to: §f" + exportFile.getName());
            sender.sendMessage("§7File location: §f" + exportFile.getAbsolutePath());

        } catch (Exception e) {
            sender.sendMessage("§cFailed to export trade configuration: " + e.getMessage());
        }

        return true;
    }

    private void writeJsonExport(FileWriter writer, Map<String, Object> exportData) throws Exception {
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
            if (i < prices.size() - 1)
                writer.write(",");
            writer.write("\n");
            i++;
        }
        writer.write("  }\n");
        writer.write("}\n");
    }

    private void writeYamlExport(FileWriter writer, Map<String, Object> exportData) throws Exception {
        writer.write("# Villager Trade Manager Export\n");
        writer.write("# Generated: " + new Date() + "\n");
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

    private boolean handleImportTrades(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players!");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage("§cUsage: /vtrade importtrades <filename>");
            sender.sendMessage("§7File should be in the plugin's data folder.");
            return true;
        }

        String filename = args[1];
        File importFile = new File(plugin.getDataFolder(), filename);

        if (!importFile.exists()) {
            sender.sendMessage("§cFile not found: §f" + filename);
            sender.sendMessage("§7Files should be placed in: §f" + plugin.getDataFolder().getAbsolutePath());
            return true;
        }

        try {
            sender.sendMessage("§6Importing trade configuration from: §f" + filename);

            String format = filename.toLowerCase().endsWith(".yaml") || filename.toLowerCase().endsWith(".yml") ? "yaml"
                    : "json";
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
            sender.sendMessage("§7Use §f/vtrade status §7to verify the changes.");

        } catch (Exception e) {
            sender.sendMessage("§cFailed to import trade configuration: " + e.getMessage());
            plugin.getLogger().warning("Import error: " + e.getMessage());
        }

        return true;
    }

    private Map<String, Object> parseImportFile(File file, String format) throws Exception {
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            if (format.equals("json")) {
                return parseJsonImport(reader);
            } else {
                return parseYamlImport(reader);
            }
        }
    }

    private Map<String, Object> parseJsonImport(BufferedReader reader) throws Exception {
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

    private Map<String, Object> parseYamlImport(BufferedReader reader) throws Exception {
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
                        // Ignore invalid lines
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
            if (entry.isEmpty())
                continue;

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
                    // Ignore invalid values
                }
            }
        }

        return prices;
    }

    private boolean handleClearDynamicTrades(CommandSender sender, String[] args) {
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

    @Override
    public List<String> getTabCompletions(CommandSender sender, String[] args) {
        if (args.length == 2 && args[0].equalsIgnoreCase("exporttrades")) {
            List<String> completions = Arrays.asList("json", "yaml");
            List<String> matches = new ArrayList<>();
            StringUtil.copyPartialMatches(args[1], completions, matches);
            Collections.sort(matches);
            return matches;
        }
        return Collections.emptyList();
    }
}
