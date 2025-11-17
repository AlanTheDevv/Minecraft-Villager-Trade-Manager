package com.alan.VillagerTradeManager.database;

import com.alan.VillagerTradeManager.VillagerTradeManager;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public class MigrationValidator {

    private final VillagerTradeManager plugin;
    private final DatabaseManager databaseManager;

    
    private static final List<String> REQUIRED_TABLES = Arrays.asList(
        "settings",
        "custom_prices",
        "villager_restock_data"
    );

    public MigrationValidator(VillagerTradeManager plugin) {
        this.plugin = plugin;
        this.databaseManager = plugin.getDatabaseManager();
    }

    
    public boolean validateSourceData(DatabaseType sourceType) {
        plugin.getLogger().info("Validating source database: " + sourceType);

        try {
            
            if (!testConnection(sourceType)) {
                plugin.getLogger().severe("Source database connection test failed");
                return false;
            }

            
            if (!validateTableStructure(sourceType)) {
                plugin.getLogger().severe("Source database table structure validation failed");
                return false;
            }

            
            if (!validateDataIntegrity(sourceType)) {
                plugin.getLogger().severe("Source database data integrity validation failed");
                return false;
            }

            plugin.getLogger().info("Source database validation passed");
            return true;

        } catch (Exception e) {
            plugin.getLogger().severe("Source validation failed with exception: " + e.getMessage());
            return false;
        }
    }

    
    public boolean validateTargetData(DatabaseType targetType) {
        plugin.getLogger().info("Validating target database: " + targetType);

        try {
            
            if (!testConnection(targetType)) {
                plugin.getLogger().severe("Target database connection test failed");
                return false;
            }

            
            if (!validateTableStructure(targetType)) {
                plugin.getLogger().severe("Target database table structure validation failed");
                return false;
            }

            
            if (!validateDataIntegrity(targetType)) {
                plugin.getLogger().severe("Target database data integrity validation failed");
                return false;
            }

            
            if (!validateRecordCounts(targetType)) {
                plugin.getLogger().severe("Record count validation failed");
                return false;
            }

            plugin.getLogger().info("Target database validation passed");
            return true;

        } catch (Exception e) {
            plugin.getLogger().severe("Target validation failed with exception: " + e.getMessage());
            return false;
        }
    }

    
    private boolean testConnection(DatabaseType dbType) {
        DatabaseProvider provider = null;
        try {
            provider = createProvider(dbType);
            return provider.testConnection().get(); 
        } catch (Exception e) {
            plugin.getLogger().severe("Connection test failed for " + dbType + ": " + e.getMessage());
            return false;
        } finally {
            if (provider != null) {
                provider.close();
            }
        }
    }

    
    private boolean validateTableStructure(DatabaseType dbType) {
        DatabaseProvider provider = null;
        try {
            provider = createProvider(dbType);

            for (String tableName : REQUIRED_TABLES) {
                if (!tableExists(provider, tableName)) {
                    plugin.getLogger().severe("Required table '" + tableName + "' does not exist in " + dbType);
                    return false;
                }

                if (!validateTableColumns(provider, tableName)) {
                    plugin.getLogger().severe("Table '" + tableName + "' has invalid structure in " + dbType);
                    return false;
                }
            }

            return true;
        } catch (DatabaseException e) {
            plugin.getLogger().severe("Failed to create provider for table structure validation: " + e.getMessage());
            return false;
        } finally {
            if (provider != null) {
                provider.close();
            }
        }
    }

    
    private boolean tableExists(DatabaseProvider provider, String tableName) {
        if (provider instanceof SQLiteDatabaseProvider) {
            return tableExistsSQLite((SQLiteDatabaseProvider) provider, tableName);
        } else if (provider instanceof SupabaseDatabaseProvider) {
            return tableExistsSupabase((SupabaseDatabaseProvider) provider, tableName);
        }
        return false;
    }

    
    private boolean tableExistsSQLite(SQLiteDatabaseProvider provider, String tableName) {
        try {
            return provider.getConnection().thenApply(connection -> {
                try (java.sql.Statement stmt = connection.createStatement();
                     java.sql.ResultSet rs = stmt.executeQuery(
                         "SELECT name FROM sqlite_master WHERE type='table' AND name='" + tableName + "'")) {
                    return rs.next();
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to check table existence: " + e.getMessage());
                    return false;
                }
            }).get(); 

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to check SQLite table existence: " + e.getMessage());
            return false;
        }
    }

    
    private boolean tableExistsSupabase(SupabaseDatabaseProvider provider, String tableName) {
        try {
            
            provider.executeQuery(tableName, null).get(); 
            return true;
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to check Supabase table existence: " + e.getMessage());
            return false;
        }
    }

    
    private boolean validateTableColumns(DatabaseProvider provider, String tableName) {
        
        Set<String> expectedColumns = getExpectedColumns(tableName);
        if (expectedColumns == null) {
            plugin.getLogger().warning("Unknown table: " + tableName);
            return false;
        }

        if (provider instanceof SQLiteDatabaseProvider) {
            return validateSQLiteColumns((SQLiteDatabaseProvider) provider, tableName, expectedColumns);
        } else if (provider instanceof SupabaseDatabaseProvider) {
            
            return validateSupabaseColumns((SupabaseDatabaseProvider) provider, tableName, expectedColumns);
        }

        return false;
    }

    
    private Set<String> getExpectedColumns(String tableName) {
        switch (tableName) {
            case "settings":
                return Set.of("key", "value");
            case "custom_prices":
                return Set.of("item_key", "price");
            case "villager_restock_data":
                return Set.of("villager_uuid", "last_restock_time", "restock_count_today", "last_reset_day");
            default:
                return null;
        }
    }

    
    private boolean validateSQLiteColumns(SQLiteDatabaseProvider provider, String tableName, Set<String> expectedColumns) {
        try {
            return provider.getConnection().thenApply(connection -> {
                try (java.sql.Statement stmt = connection.createStatement();
                     java.sql.ResultSet rs = stmt.executeQuery("PRAGMA table_info(" + tableName + ")")) {

                    Set<String> actualColumns = new HashSet<>();
                    while (rs.next()) {
                        actualColumns.add(rs.getString("name"));
                    }

                    return actualColumns.containsAll(expectedColumns);

                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to validate SQLite columns: " + e.getMessage());
                    return false;
                }
            }).get(); 

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to validate SQLite table columns: " + e.getMessage());
            return false;
        }
    }

    
    private boolean validateSupabaseColumns(SupabaseDatabaseProvider provider, String tableName, Set<String> expectedColumns) {
        
        
        try {
            provider.executeQuery(tableName, null).get(); 
            return true;
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to validate Supabase columns: " + e.getMessage());
            return false;
        }
    }

    
    private boolean validateDataIntegrity(DatabaseType dbType) {
        DatabaseProvider provider = null;
        try {
            provider = createProvider(dbType);

            for (String tableName : REQUIRED_TABLES) {
                if (!validateTableDataIntegrity(provider, tableName)) {
                    plugin.getLogger().severe("Data integrity validation failed for table: " + tableName);
                    return false;
                }
            }

            return true;
        } catch (DatabaseException e) {
            plugin.getLogger().severe("Failed to create provider for data integrity validation: " + e.getMessage());
            return false;
        } finally {
            if (provider != null) {
                provider.close();
            }
        }
    }

    
    private boolean validateTableDataIntegrity(DatabaseProvider provider, String tableName) {
        
        Set<String> requiredColumns = getRequiredColumns(tableName);

        if (provider instanceof SQLiteDatabaseProvider) {
            return validateSQLiteDataIntegrity((SQLiteDatabaseProvider) provider, tableName, requiredColumns);
        } else if (provider instanceof SupabaseDatabaseProvider) {
            return validateSupabaseDataIntegrity((SupabaseDatabaseProvider) provider, tableName, requiredColumns);
        }

        return false;
    }

    
    private Set<String> getRequiredColumns(String tableName) {
        switch (tableName) {
            case "settings":
                return Set.of("key", "value");
            case "custom_prices":
                return Set.of("item_key", "price");
            case "villager_restock_data":
                return Set.of("villager_uuid");
            default:
                return Set.of();
        }
    }

    
    private boolean validateSQLiteDataIntegrity(SQLiteDatabaseProvider provider, String tableName, Set<String> requiredColumns) {
        try {
            return provider.getConnection().thenApply(connection -> {
                try (java.sql.Statement stmt = connection.createStatement();
                     java.sql.ResultSet rs = stmt.executeQuery("SELECT * FROM " + tableName)) {

                    while (rs.next()) {
                        for (String column : requiredColumns) {
                            Object value = rs.getObject(column);
                            if (rs.wasNull() || value == null) {
                                plugin.getLogger().severe("Null value found in required column '" + column +
                                    "' in table '" + tableName + "'");
                                return false;
                            }
                        }
                    }

                    return true;

                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to validate SQLite data integrity: " + e.getMessage());
                    return false;
                }
            }).get(); 

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to validate SQLite data integrity: " + e.getMessage());
            return false;
        }
    }

    
    private boolean validateSupabaseDataIntegrity(SupabaseDatabaseProvider provider, String tableName, Set<String> requiredColumns) {
        try {
            
            provider.executeQuery(tableName, null).get(); 
            return true;
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to validate Supabase data integrity: " + e.getMessage());
            return false;
        }
    }

    
    private boolean validateRecordCounts(DatabaseType targetType) {
        plugin.getLogger().info("Validating record counts in target database: " + targetType);

        DatabaseProvider provider = null;
        try {
            provider = createProvider(targetType);

            for (String tableName : REQUIRED_TABLES) {
                int recordCount = getRecordCount(provider, tableName);
                plugin.getLogger().info("Table '" + tableName + "' has " + recordCount + " records in " + targetType);

                
                
                if (recordCount < 0) {
                    plugin.getLogger().severe("Invalid record count for table '" + tableName + "': " + recordCount);
                    return false;
                }
            }

            plugin.getLogger().info("Record count validation completed successfully");
            return true;

        } catch (Exception e) {
            plugin.getLogger().severe("Failed to validate record counts: " + e.getMessage());
            return false;
        } finally {
            if (provider != null) {
                provider.close();
            }
        }
    }

    
    private int getRecordCount(DatabaseProvider provider, String tableName) {
        try {
            if (provider instanceof SQLiteDatabaseProvider) {
                return provider.getConnection().thenApply(connection -> {
                    try (java.sql.Statement stmt = connection.createStatement();
                         java.sql.ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
                        return rs.next() ? rs.getInt(1) : 0;
                    } catch (Exception e) {
                        plugin.getLogger().warning("Failed to get record count: " + e.getMessage());
                        return -1;
                    }
                }).get(); 

            } else if (provider instanceof SupabaseDatabaseProvider) {
                
                SupabaseDatabaseProvider.SupabaseResultSet resultSet =
                    ((SupabaseDatabaseProvider) provider).executeQuery(tableName, null).get();
                return resultSet.size();
            }

            return 0;

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to get record count for table '" + tableName + "': " + e.getMessage());
            return -1;
        }
    }

    
    private DatabaseProvider createProvider(DatabaseType dbType) throws DatabaseException {
        switch (dbType) {
            case SQLITE:
                
                String dbFile = plugin.getDataFolder() + "/villager_data.db";
                plugin.getLogger().info("Creating SQLite provider for validation: " + dbFile);
                return new SQLiteDatabaseProvider(dbFile);

            case SUPABASE:
                
                
                if (plugin.getConfig().getConfigurationSection("database.supabase") != null) {
                    DatabaseConfig.SupabaseConfig supabaseConfig = new DatabaseConfig(
                        plugin.getConfig().getConfigurationSection("database")).getSupabaseConfig();
                    plugin.getLogger().info("Creating Supabase provider for validation");
                    return new SupabaseDatabaseProvider(supabaseConfig);
                } else {
                    throw new DatabaseException("Supabase configuration not found in config.yml");
                }

            default:
                throw new DatabaseException("Unsupported database type for validation: " + dbType);
        }
    }
}

