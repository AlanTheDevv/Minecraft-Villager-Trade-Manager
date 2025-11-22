package com.alan.VillagerTradeManager.services;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.exception.VillagerTradeException;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.DumperOptions;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class ConfigurationService {
    private final VillagerTradeManager plugin;
    private final Yaml yaml;

    public enum ConfigCategory {
        CORE("core", "Core System Settings"),
        PROFESSIONS("professions", "Profession Trade Toggles"),
        ECONOMY("economy", "Restock & Economy Settings"),
        ITEMS("items", "Item Control Settings"),
        ADVANCED_FEATURES("advanced_features", "Advanced Features Settings"),
        SYSTEM("system", "System Configuration");

        private final String key;
        private final String displayName;

        ConfigCategory(String key, String displayName) {
            this.key = key;
            this.displayName = displayName;
        }

        public String getKey() {
            return key;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum VillagerProfession {
        ARMORER("armorer", "Armorer"),
        BUTCHER("butcher", "Butcher"),
        CARTOGRAPHER("cartographer", "Cartographer"),
        CLERIC("cleric", "Cleric"),
        FARMER("farmer", "Farmer"),
        FISHERMAN("fisherman", "Fisherman"),
        FLETCHER("fletcher", "Fletcher"),
        LEATHERWORKER("leatherworker", "Leatherworker"),
        LIBRARIAN("librarian", "Librarian"),
        MASON("mason", "Mason"),
        SHEPHERD("shepherd", "Shepherd"),
        TOOLSMITH("toolsmith", "Toolsmith"),
        WEAPONSMITH("weaponsmith", "Weaponsmith");

        private final String key;
        private final String displayName;

        VillagerProfession(String key, String displayName) {
            this.key = key;
            this.displayName = displayName;
        }

        public String getKey() {
            return key;
        }

        public String getDisplayName() {
            return displayName;
        }

        public static VillagerProfession fromString(String key) {
            for (VillagerProfession profession : values()) {
                if (profession.key.equalsIgnoreCase(key)) {
                    return profession;
                }
            }
            return null;
        }
    }

    public ConfigurationService(VillagerTradeManager plugin) {
        this.plugin = plugin;
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setPrettyFlow(true);
        this.yaml = new Yaml(options);
    }

    public ValidationResult validateConfiguration() {
        ValidationResult result = new ValidationResult();
        try {
            validateCoreSettings(result);
            validateProfessionSettings(result);
            validateEconomySettings(result);
            validateItemSettings(result);
            validateAdvancedFeatures(result);
            validateSystemSettings(result);
        } catch (Exception e) {
            result.addError("general", "Configuration validation failed: " + e.getMessage());
        }
        return result;
    }

    public Map<String, Object> getDefaultConfiguration() {
        Map<String, Object> defaults = new HashMap<>();
        Map<String, Object> coreDefaults = new HashMap<>();
        coreDefaults.put("trade_management_enabled", true);
        coreDefaults.put("operation_mode", "normal");
        defaults.put("core", coreDefaults);
        Map<String, Object> professionDefaults = new HashMap<>();
        for (VillagerProfession profession : VillagerProfession.values()) {
            Map<String, Object> profConfig = new HashMap<>();
            profConfig.put("enabled", true);
            profConfig.put("description", profession.getDisplayName() + " trades");
            professionDefaults.put(profession.getKey(), profConfig);
        }
        defaults.put("professions", professionDefaults);
        Map<String, Object> economyDefaults = new HashMap<>();
        economyDefaults.put("custom_restock_enabled", false);
        economyDefaults.put("restock_interval_minutes", 30);
        economyDefaults.put("restock_limit_per_day", 3);
        economyDefaults.put("unlimited_restock", false);
        economyDefaults.put("instant_restock_enabled", false);
        economyDefaults.put("stock_management_enabled", false);
        economyDefaults.put("default_max_stock", 10);
        economyDefaults.put("stock_restock_interval_minutes", 60);
        economyDefaults.put("job_site_validation_enabled", true);
        economyDefaults.put("automatic_restocking_enabled", true);
        defaults.put("economy", economyDefaults);
        Map<String, Object> itemDefaults = new HashMap<>();
        itemDefaults.put("banned_items", Arrays.asList("diamond_sword", "enchanted_golden_apple"));
        itemDefaults.put("allow_enchanted_items", true);
        itemDefaults.put("allow_rare_items", true);
        itemDefaults.put("filter_custom_items", false);
        defaults.put("items", itemDefaults);
        Map<String, Object> advancedDefaults = new HashMap<>();
        advancedDefaults.put("dynamic_trades.enabled", true);
        advancedDefaults.put("level_progression.enabled", true);
        advancedDefaults.put("price_dynamics.enabled", true);
        advancedDefaults.put("wandering_traders.enabled", true);
        advancedDefaults.put("trade_enhancements.enabled", true);
        defaults.put("advanced_features", advancedDefaults);
        Map<String, Object> systemDefaults = new HashMap<>();
        systemDefaults.put("async_timeout_seconds", 30);
        systemDefaults.put("folia_optimizations", true);
        systemDefaults.put("paper_optimizations", true);
        systemDefaults.put("spigot_compatibility_mode", false);
        systemDefaults.put("config_backup_enabled", true);
        systemDefaults.put("config_backup_interval_hours", 24);
        systemDefaults.put("max_config_backups", 10);
        defaults.put("system", systemDefaults);
        return defaults;
    }

    public boolean isProfessionEnabled(VillagerProfession profession) {
        return plugin.getConfig().getBoolean("professions." + profession.getKey() + ".enabled", true);
    }

    public Set<VillagerProfession> getEnabledProfessions() {
        return Arrays.stream(VillagerProfession.values())
                .filter(this::isProfessionEnabled)
                .collect(Collectors.toSet());
    }

    public void exportConfiguration(File exportFile) throws VillagerTradeException {
        try {
            Map<String, Object> configData = new HashMap<>();
            for (ConfigCategory category : ConfigCategory.values()) {
                ConfigurationSection section = plugin.getConfig().getConfigurationSection(category.getKey());
                if (section != null) {
                    configData.put(category.getKey(), section.getValues(true));
                }
            }
            try (FileWriter writer = new FileWriter(exportFile)) {
                yaml.dump(configData, writer);
            }
            plugin.getLogger().info("Configuration exported to: " + exportFile.getAbsolutePath());
        } catch (IOException e) {
            throw new VillagerTradeException("Failed to export configuration: " + e.getMessage(), e);
        }
    }

    public ValidationResult importConfiguration(File importFile) throws VillagerTradeException {
        try {
            Object loadedData;
            try (FileReader reader = new FileReader(importFile)) {
                loadedData = yaml.load(reader);
            }
            if (!(loadedData instanceof Map)) {
                throw new VillagerTradeException("Invalid YAML format: expected configuration object, got " +
                        (loadedData != null ? loadedData.getClass().getSimpleName() : "null"));
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> importedData = (Map<String, Object>) loadedData;
            ValidationResult validation = validateImportedData(importedData);
            if (!validation.isValid()) {
                return validation;
            }
            createConfigBackup();
            applyImportedConfiguration(importedData);
            plugin.reloadConfig();
            plugin.getLogger().info("Configuration imported from: " + importFile.getAbsolutePath());
            return validation;
        } catch (IOException e) {
            throw new VillagerTradeException("Failed to import configuration: " + e.getMessage(), e);
        }
    }

    public Map<ConfigCategory, Map<String, Object>> getCategorizedSettings() {
        Map<ConfigCategory, Map<String, Object>> categorized = new LinkedHashMap<>();
        for (ConfigCategory category : ConfigCategory.values()) {
            ConfigurationSection section = plugin.getConfig().getConfigurationSection(category.getKey());
            if (section != null) {
                categorized.put(category, section.getValues(true));
            } else {
                categorized.put(category, new HashMap<>());
            }
        }
        return categorized;
    }

    public Map<String, Object> getFlattenedSettings() {
        Map<String, Object> flattened = new HashMap<>();
        for (ConfigCategory category : ConfigCategory.values()) {
            ConfigurationSection section = plugin.getConfig().getConfigurationSection(category.getKey());
            if (section != null) {
                flattenSection(section, category.getKey(), flattened);
            }
        }
        return flattened;
    }

    private void validateCoreSettings(ValidationResult result) {
        boolean tradeEnabled = plugin.getConfig().getBoolean("core.trade_management_enabled", true);
        String operationMode = plugin.getConfig().getString("core.operation_mode", "normal");
        if (!Arrays.asList("normal", "maintenance", "debug").contains(operationMode)) {
            result.addError("core.operation_mode", "Invalid operation mode: " + operationMode);
        }
    }

    private void validateProfessionSettings(ValidationResult result) {
        for (VillagerProfession profession : VillagerProfession.values()) {
            String path = "professions." + profession.getKey() + ".enabled";
            if (!plugin.getConfig().isBoolean(path)) {
                result.addWarning(path, "Profession toggle should be boolean, using default true");
            }
        }
    }

    private void validateEconomySettings(ValidationResult result) {
        int restockInterval = plugin.getConfig().getInt("economy.restock_interval_minutes", 30);
        if (restockInterval < 1 || restockInterval > 1440) {
            result.addError("economy.restock_interval_minutes", "Restock interval must be between 1-1440 minutes");
        }
        int restockLimit = plugin.getConfig().getInt("economy.restock_limit_per_day", 3);
        if (restockLimit < 0) {
            result.addError("economy.restock_limit_per_day", "Restock limit cannot be negative");
        }
    }

    private void validateItemSettings(ValidationResult result) {
        List<String> bannedItems = plugin.getConfig().getStringList("items.banned_items");
        for (String item : bannedItems) {
            if (item == null || item.trim().isEmpty()) {
                result.addWarning("items.banned_items", "Empty or null item in banned items list");
            }
        }
    }

    private void validateAdvancedFeatures(ValidationResult result) {
    }

    private void validateSystemSettings(ValidationResult result) {
        int asyncTimeout = plugin.getConfig().getInt("system.async_timeout_seconds", 30);
        if (asyncTimeout < 5 || asyncTimeout > 300) {
            result.addError("system.async_timeout_seconds", "Async timeout must be between 5-300 seconds");
        }
    }

    private ValidationResult validateImportedData(Map<String, Object> data) {
        ValidationResult result = new ValidationResult();
        if (data == null) {
            result.addError("general", "Imported data is null");
            return result;
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> metadata = (Map<String, Object>) data.get("metadata");
        if (metadata == null) {
            result.addWarning("metadata", "No metadata found in imported configuration");
        }
        for (ConfigCategory category : ConfigCategory.values()) {
            if (!data.containsKey(category.getKey())) {
                result.addWarning(category.getKey(), "Category missing from imported configuration");
            }
        }
        return result;
    }

    private void createConfigBackup() {
        try {
            File configFile = new File(plugin.getDataFolder(), "config.yml");
            if (configFile.exists()) {
                File backupDir = new File(plugin.getDataFolder(), "config_backups");
                if (!backupDir.exists()) {
                    backupDir.mkdirs();
                }
                String timestamp = String.valueOf(System.currentTimeMillis());
                File backupFile = new File(backupDir, "config_backup_" + timestamp + ".yml");
                Files.copy(configFile.toPath(), backupFile.toPath());
                plugin.getLogger().info("Configuration backup created: " + backupFile.getName());
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to create configuration backup: " + e.getMessage());
        }
    }

    private void applyImportedConfiguration(Map<String, Object> data) {
        data.remove("metadata");
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            String category = entry.getKey();
            @SuppressWarnings("unchecked")
            Map<String, Object> categoryData = (Map<String, Object>) entry.getValue();
            applyCategoryConfiguration(category, categoryData);
        }
    }

    @SuppressWarnings("unchecked")
    private void applyCategoryConfiguration(String category, Map<String, Object> data) {
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            String key = category + "." + entry.getKey();
            Object value = entry.getValue();
            if (value instanceof Map) {
                applyCategoryConfiguration(key, (Map<String, Object>) value);
            } else {
                plugin.getConfig().set(key, value);
            }
        }
    }

    private void flattenSection(ConfigurationSection section, String prefix, Map<String, Object> result) {
        for (String key : section.getKeys(false)) {
            String fullKey = prefix + "." + key;
            Object value = section.get(key);
            if (value instanceof ConfigurationSection) {
                flattenSection((ConfigurationSection) value, fullKey, result);
            } else {
                result.put(fullKey, value);
            }
        }
    }

    public static class ValidationResult {
        private final List<String> errors = new ArrayList<>();
        private final List<String> warnings = new ArrayList<>();
        private final Map<String, String> fieldErrors = new HashMap<>();
        private final Map<String, String> fieldWarnings = new HashMap<>();

        public void addError(String field, String message) {
            errors.add(message);
            fieldErrors.put(field, message);
        }

        public void addWarning(String field, String message) {
            warnings.add(message);
            fieldWarnings.put(field, message);
        }

        public boolean isValid() {
            return errors.isEmpty();
        }

        public List<String> getErrors() {
            return new ArrayList<>(errors);
        }

        public List<String> getWarnings() {
            return new ArrayList<>(warnings);
        }

        public Map<String, String> getFieldErrors() {
            return new HashMap<>(fieldErrors);
        }

        public Map<String, String> getFieldWarnings() {
            return new HashMap<>(fieldWarnings);
        }

        public String getSummary() {
            StringBuilder sb = new StringBuilder();
            if (!errors.isEmpty()) {
                sb.append("Errors: ").append(errors.size()).append(", ");
            }
            if (!warnings.isEmpty()) {
                sb.append("Warnings: ").append(warnings.size());
            }
            return sb.toString();
        }
    }
}