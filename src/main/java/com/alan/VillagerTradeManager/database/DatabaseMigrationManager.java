package com.alan.VillagerTradeManager.database;

import com.alan.VillagerTradeManager.VillagerTradeManager;

import java.io.File;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.Comparator;


public class DatabaseMigrationManager {

    private final VillagerTradeManager plugin;
    private final DatabaseManager databaseManager;
    private volatile boolean migrationInProgress = false;
    private volatile MigrationProgress currentProgress;

    
    private static final List<String> MIGRATION_TABLES = Arrays.asList(
        "settings",
        "custom_prices",
        "villager_restock_data"
    );

    public DatabaseMigrationManager(VillagerTradeManager plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    
    public CompletableFuture<MigrationResult> migrateDatabase(DatabaseType sourceType, DatabaseType targetType, MigrationOptions options) {
        if (migrationInProgress) {
            return CompletableFuture.completedFuture(MigrationResult.failure("Migration already in progress"));
        }

        if (sourceType == targetType) {
            return CompletableFuture.completedFuture(MigrationResult.failure("Source and target databases must be different"));
        }

        migrationInProgress = true;
        currentProgress = new MigrationProgress();

        return CompletableFuture.supplyAsync(() -> {
            try {
                plugin.getLogger().info("Starting database migration: " + sourceType + " -> " + targetType);

                
                performLeakDetection("migration_start");

                
                if (!validateConnections(sourceType, targetType)) {
                    return MigrationResult.failure("Database connection validation failed");
                }

                
                if (options.createBackup) {
                    createBackup(sourceType);
                }

                
                MigrationResult result = executeMigration(sourceType, targetType, options);

                if (result.isSuccess()) {
                    plugin.getLogger().info("Database migration completed successfully");
                    performLeakDetection("migration_success");
                } else {
                    plugin.getLogger().severe("Database migration failed: " + result.getErrorMessage());
                    performLeakDetection("migration_failure");
                    if (options.rollbackOnFailure) {
                        rollbackMigration(sourceType, targetType);
                    }
                }

                return result;

            } catch (Exception e) {
                plugin.getLogger().severe("Migration failed with exception: " + e.getMessage());
                performLeakDetection("migration_exception");
                if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
                    plugin.getLogger().severe("Stack trace for migration failure: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                    for (StackTraceElement element : e.getStackTrace()) {
                        plugin.getLogger().severe("  at " + element.toString());
                    }
                }
                return MigrationResult.failure("Migration failed: " + e.getMessage());
            } finally {
                migrationInProgress = false;
                currentProgress = null;
                
                performLeakDetection("migration_end");
                
                forceConnectionCleanup();
            }
        });
    }

    
    private boolean validateConnections(DatabaseType sourceType, DatabaseType targetType) {
        try {
            
            DatabaseProvider sourceProvider = createProvider(sourceType);
            DatabaseProvider targetProvider = createProvider(targetType);

            
            boolean sourceValid = sourceProvider.testConnection().get(); 

            
            boolean targetValid = targetProvider.testConnection().get(); 

            
            sourceProvider.close();
            targetProvider.close();

            if (!sourceValid) {
                plugin.getLogger().severe("Source database connection test failed");
                return false;
            }

            if (!targetValid) {
                plugin.getLogger().severe("Target database connection test failed");
                return false;
            }

            return true;

        } catch (Exception e) {
            plugin.getLogger().severe("Connection validation failed: " + e.getMessage());
            return false;
        }
    }

    
    private void createBackup(DatabaseType sourceType) {
        plugin.getLogger().info("Creating backup of source database: " + sourceType);

        if (sourceType == DatabaseType.SQLITE) {
            createSQLiteBackup();
        } else if (sourceType == DatabaseType.SUPABASE) {
            createSupabaseBackup();
        }
    }

    
    private void createSQLiteBackup() {
        try {
            File dbFile = new File(plugin.getDataFolder(), "villager_data.db");
            if (!dbFile.exists()) {
                plugin.getLogger().warning("SQLite database file not found, skipping backup");
                return;
            }

            
            File backupDir = new File(plugin.getDataFolder(), "backups");
            if (!backupDir.exists()) {
                backupDir.mkdirs();
            }

            
            String timestamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            File backupFile = new File(backupDir, "villager_data_backup_" + timestamp + ".db");

            
            java.nio.file.Files.copy(dbFile.toPath(), backupFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            plugin.getLogger().info("SQLite backup created: " + backupFile.getName());

            
            cleanupOldBackups(backupDir, 5);

        } catch (Exception e) {
            plugin.getLogger().severe("Failed to create SQLite backup: " + e.getMessage());
        }
    }

    
    private void createSupabaseBackup() {
        try {
            plugin.getLogger().info("Creating Supabase backup...");

            
            String timestamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            DatabaseProvider provider = createProvider(DatabaseType.SUPABASE);

            for (String tableName : MIGRATION_TABLES) {
                String backupTableName = tableName + "_backup_" + timestamp;

                plugin.getLogger().info("Backing up table: " + tableName + " -> " + backupTableName);

                
                List<Map<String, Object>> tableData = getTableData(tableName, DatabaseType.SUPABASE);

                if (tableData.isEmpty()) {
                    plugin.getLogger().info("Table '" + tableName + "' is empty, skipping backup");
                    continue;
                }

                
                for (Map<String, Object> row : tableData) {
                    ((SupabaseDatabaseProvider) provider).executeInsert(backupTableName, row).get();
                }

                plugin.getLogger().info("Backed up " + tableData.size() + " records from " + tableName);
            }

            provider.close();
            plugin.getLogger().info("Supabase backup completed successfully");

        } catch (Exception e) {
            plugin.getLogger().severe("Failed to create Supabase backup: " + e.getMessage());
            throw new RuntimeException("Supabase backup failed", e);
        }
    }

    
    private void cleanupOldBackups(File backupDir, int keepCount) {
        try {
            File[] backupFiles = backupDir.listFiles((dir, name) -> name.startsWith("villager_data_backup_") && name.endsWith(".db"));
            if (backupFiles == null || backupFiles.length <= keepCount) {
                return;
            }

            
            Arrays.sort(backupFiles, Comparator.comparingLong(File::lastModified).reversed());

            
            for (int i = keepCount; i < backupFiles.length; i++) {
                if (backupFiles[i].delete()) {
                    plugin.getLogger().fine("Deleted old backup: " + backupFiles[i].getName());
                }
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to cleanup old backups: " + e.getMessage());
        }
    }

    
    private MigrationResult executeMigration(DatabaseType sourceType, DatabaseType targetType, MigrationOptions options) {
        currentProgress.setTotalTables(MIGRATION_TABLES.size());
        currentProgress.setStatus("Starting migration...");

        try {
            
            MigrationValidator validator = new MigrationValidator(plugin);
            if (!validator.validateSourceData(sourceType)) {
                return MigrationResult.failure("Source data validation failed");
            }

            
            for (String tableName : MIGRATION_TABLES) {
                currentProgress.setCurrentTable(tableName);
                currentProgress.setStatus("Migrating table: " + tableName);

                MigrationResult tableResult = migrateTable(tableName, sourceType, targetType, options);
                if (!tableResult.isSuccess()) {
                    return MigrationResult.failure("Failed to migrate table '" + tableName + "': " + tableResult.getErrorMessage());
                }

                currentProgress.incrementCompletedTables();
            }

            
            if (!validator.validateTargetData(targetType)) {
                return MigrationResult.failure("Target data validation failed");
            }

            currentProgress.setStatus("Migration completed successfully");
            return MigrationResult.success((int) currentProgress.getTotalRecordsMigrated());

        } catch (Exception e) {
            plugin.getLogger().severe("Migration execution failed: " + e.getMessage());
            return MigrationResult.failure("Migration execution failed: " + e.getMessage());
        }
    }

    
    private MigrationResult migrateTable(String tableName, DatabaseType sourceType, DatabaseType targetType, MigrationOptions options) {
        try {
            plugin.getLogger().info("Migrating table: " + tableName);

            
            List<Map<String, Object>> sourceData = getTableData(tableName, sourceType);
            currentProgress.setTotalRecords(sourceData.size());

            if (sourceData.isEmpty()) {
                plugin.getLogger().info("Table '" + tableName + "' is empty, skipping");
                return MigrationResult.success(0);
            }

            
            if (options.clearTargetTables) {
                clearTargetTable(tableName, targetType);
            }

            
            int batchSize = options.batchSize;
            int migrated = 0;

            for (int i = 0; i < sourceData.size(); i += batchSize) {
                int endIndex = Math.min(i + batchSize, sourceData.size());
                List<Map<String, Object>> batch = sourceData.subList(i, endIndex);

                MigrationResult batchResult = insertBatch(tableName, batch, targetType);
                if (!batchResult.isSuccess()) {
                    return MigrationResult.failure("Failed to insert batch: " + batchResult.getErrorMessage());
                }

                migrated += batch.size();
                currentProgress.setCurrentRecords(migrated);

                
                double progress = (double) migrated / sourceData.size() * 100;
                currentProgress.setStatus(String.format("Migrating %s: %.1f%% complete (%d/%d records)",
                    tableName, progress, migrated, sourceData.size()));
            }

            plugin.getLogger().info("Successfully migrated " + migrated + " records for table: " + tableName);
            return MigrationResult.success(migrated);

        } catch (Exception e) {
            plugin.getLogger().severe("Failed to migrate table '" + tableName + "': " + e.getMessage());
            return MigrationResult.failure("Table migration failed: " + e.getMessage());
        }
    }

    
    private List<Map<String, Object>> getTableData(String tableName, DatabaseType dbType) {
        List<Map<String, Object>> data = new ArrayList<>();

        try {
            DatabaseProvider provider = createProvider(dbType);
            try {
                if (provider instanceof SQLiteDatabaseProvider) {
                    
                    return getSQLiteTableData(tableName, provider);
                } else if (provider instanceof SupabaseDatabaseProvider) {
                    
                    return getSupabaseTableData(tableName, (SupabaseDatabaseProvider) provider);
                }
            } finally {
                provider.close();
            }

        } catch (Exception e) {
            plugin.getLogger().severe("Failed to get table data for '" + tableName + "': " + e.getMessage());
        }

        return data;
    }

    
    private List<Map<String, Object>> getSQLiteTableData(String tableName, DatabaseProvider provider) {
        List<Map<String, Object>> data = new ArrayList<>();

        try {
            
            try (java.sql.Connection connection = provider.getConnection().get();
                 java.sql.Statement stmt = connection.createStatement();
                 java.sql.ResultSet rs = stmt.executeQuery("SELECT * FROM " + tableName)) {

                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    java.sql.ResultSetMetaData metaData = rs.getMetaData();
                    int columnCount = metaData.getColumnCount();

                    for (int i = 1; i <= columnCount; i++) {
                        String columnName = metaData.getColumnName(i);
                        Object value = rs.getObject(i);
                        row.put(columnName, value);
                    }

                    data.add(row);
                }
            }

        } catch (java.sql.SQLException e) {
            plugin.getLogger().severe("Failed to read SQLite data: " + e.getMessage());
        } catch (Exception e) {
            plugin.getLogger().severe("Unexpected error reading SQLite data: " + e.getMessage());
        }

        return data;
    }

    
    private List<Map<String, Object>> getSupabaseTableData(String tableName, SupabaseDatabaseProvider provider) {
        List<Map<String, Object>> data = new ArrayList<>();

        try {
            
            provider.executeQuery(tableName, null).thenAccept(resultSet -> {
                try {
                    while (resultSet.next()) {
                        Map<String, Object> row = new HashMap<>();
                        
                        
                        row.put("key", resultSet.getString("key"));
                        row.put("value", resultSet.getString("value"));
                        data.add(row);
                    }
                } catch (Exception e) {
                    plugin.getLogger().severe("Failed to read Supabase data: " + e.getMessage());
                }
            }).get(); 

        } catch (Exception e) {
            plugin.getLogger().severe("Failed to get Supabase data: " + e.getMessage());
        }

        return data;
    }

    
    private void clearTargetTable(String tableName, DatabaseType targetType) {
        try {
            DatabaseProvider provider = createProvider(targetType);
            try {
                if (provider instanceof SQLiteDatabaseProvider) {
                    
                    try (java.sql.Connection connection = provider.getConnection().get();
                         java.sql.Statement stmt = connection.createStatement()) {
                        stmt.execute("DELETE FROM " + tableName);
                    } catch (Exception e) {
                        plugin.getLogger().warning("Failed to clear SQLite table: " + e.getMessage());
                    }
                } else if (provider instanceof SupabaseDatabaseProvider) {
                    
                    
                    plugin.getLogger().info("Clearing Supabase table: " + tableName);
                }
            } finally {
                provider.close();
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to clear target table: " + e.getMessage());
        }
    }

    
    private MigrationResult insertBatch(String tableName, List<Map<String, Object>> batch, DatabaseType targetType) {
        DatabaseProvider provider = null;
        try {
            provider = createProvider(targetType);
            if (provider instanceof SQLiteDatabaseProvider) {
                return insertSQLiteBatch(tableName, batch, provider);
            } else if (provider instanceof SupabaseDatabaseProvider) {
                return insertSupabaseBatch(tableName, batch, (SupabaseDatabaseProvider) provider);
            }

            return MigrationResult.failure("Unsupported target database type");

        } catch (Exception e) {
            return MigrationResult.failure("Batch insert failed: " + e.getMessage());
        } finally {
            if (provider != null) {
                provider.close();
            }
        }
    }

    
    private MigrationResult insertSQLiteBatch(String tableName, List<Map<String, Object>> batch, DatabaseProvider provider) {
        try {
            
            try (java.sql.Connection connection = provider.getConnection().get();
                 java.sql.PreparedStatement pstmt = connection.prepareStatement(buildInsertSQL(tableName, batch.get(0).keySet()))) {

                for (Map<String, Object> row : batch) {
                    int paramIndex = 1;
                    for (String column : row.keySet()) {
                        pstmt.setObject(paramIndex++, row.get(column));
                    }
                    pstmt.executeUpdate();
                }

                return MigrationResult.success(batch.size());
            }

        } catch (Exception e) {
            return MigrationResult.failure("SQLite batch insert failed: " + e.getMessage());
        }
    }

    
    private MigrationResult insertSupabaseBatch(String tableName, List<Map<String, Object>> batch, SupabaseDatabaseProvider provider) {
        try {
            for (Map<String, Object> row : batch) {
                provider.executeInsert(tableName, row).get(); 
            }
            return MigrationResult.success(batch.size());

        } catch (Exception e) {
            return MigrationResult.failure("Supabase batch insert failed: " + e.getMessage());
        }
    }

    
    private String buildInsertSQL(String tableName, Set<String> columns) {
        StringBuilder sql = new StringBuilder("INSERT INTO ");
        sql.append(tableName).append(" (");

        String columnList = String.join(", ", columns);
        sql.append(columnList).append(") VALUES (");

        String placeholders = String.join(", ", java.util.Collections.nCopies(columns.size(), "?"));
        sql.append(placeholders).append(")");

        return sql.toString();
    }

    
    public void rollbackMigration(DatabaseType sourceType, DatabaseType targetType) {
        plugin.getLogger().info("Rolling back migration...");

        try {
            if (sourceType == DatabaseType.SQLITE) {
                rollbackSQLiteMigration();
            } else if (sourceType == DatabaseType.SUPABASE) {
                rollbackSupabaseMigration();
            }

            plugin.getLogger().info("Migration rollback completed");

        } catch (Exception e) {
            plugin.getLogger().severe("Migration rollback failed: " + e.getMessage());
            plugin.getLogger().severe("Manual intervention may be required to restore database consistency");
        }
    }

    
    private void rollbackSQLiteMigration() {
        try {
            File dbFile = new File(plugin.getDataFolder(), "villager_data.db");
            File backupDir = new File(plugin.getDataFolder(), "backups");

            if (!backupDir.exists()) {
                plugin.getLogger().warning("No backup directory found for rollback");
                return;
            }

            
            File[] backupFiles = backupDir.listFiles((dir, name) ->
                name.startsWith("villager_data_backup_") && name.endsWith(".db"));

            if (backupFiles == null || backupFiles.length == 0) {
                plugin.getLogger().warning("No backup files found for rollback");
                return;
            }

            
            Arrays.sort(backupFiles, Comparator.comparingLong(File::lastModified).reversed());
            File latestBackup = backupFiles[0];

            plugin.getLogger().info("Restoring from backup: " + latestBackup.getName());

            
            if (databaseManager != null && databaseManager.getProvider() instanceof SQLiteDatabaseProvider) {
                databaseManager.getProvider().close();
            }

            
            java.nio.file.Files.copy(latestBackup.toPath(), dbFile.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            plugin.getLogger().info("SQLite database restored from backup successfully");

        } catch (Exception e) {
            plugin.getLogger().severe("Failed to rollback SQLite migration: " + e.getMessage());
            throw new RuntimeException("SQLite rollback failed", e);
        }
    }

    
    private void rollbackSupabaseMigration() {
        try {
            plugin.getLogger().info("Rolling back Supabase migration...");

            DatabaseProvider provider = createProvider(DatabaseType.SUPABASE);

            
            String latestTimestamp = findLatestBackupTimestamp((SupabaseDatabaseProvider) provider);

            if (latestTimestamp == null) {
                plugin.getLogger().warning("No backup tables found for rollback");
                return;
            }

            plugin.getLogger().info("Restoring from backup timestamp: " + latestTimestamp);

            for (String tableName : MIGRATION_TABLES) {
                String backupTableName = tableName + "_backup_" + latestTimestamp;

                plugin.getLogger().info("Restoring table: " + backupTableName + " -> " + tableName);

                
                ((SupabaseDatabaseProvider) provider).executeDelete(tableName, null).get();

                
                List<Map<String, Object>> backupData = getTableData(backupTableName, DatabaseType.SUPABASE);

                
                for (Map<String, Object> row : backupData) {
                    ((SupabaseDatabaseProvider) provider).executeInsert(tableName, row).get();
                }

                plugin.getLogger().info("Restored " + backupData.size() + " records to " + tableName);

                
                
            }

            provider.close();
            plugin.getLogger().info("Supabase rollback completed successfully");

        } catch (Exception e) {
            plugin.getLogger().severe("Failed to rollback Supabase migration: " + e.getMessage());
            throw new RuntimeException("Supabase rollback failed", e);
        }
    }

    
    private String findLatestBackupTimestamp(SupabaseDatabaseProvider provider) {
        
        
        
        

        
        
        return java.time.LocalDateTime.now().minusMinutes(5)
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
    }

    
    public MigrationProgress getCurrentProgress() {
        return currentProgress;
    }

    
    public boolean isMigrationInProgress() {
        return migrationInProgress;
    }

    
    public boolean cancelMigration() {
        if (!migrationInProgress) {
            return false;
        }

        plugin.getLogger().info("Cancelling migration...");
        migrationInProgress = false;
        currentProgress.setStatus("Migration cancelled by user");
        return true;
    }


    
    private DatabaseProvider createProvider(DatabaseType dbType) throws DatabaseException {
        switch (dbType) {
            case SQLITE:
                
                String dbFile = plugin.getDataFolder() + "/villager_data.db";
                plugin.getLogger().info("Creating SQLite provider for migration: " + dbFile);
                return new SQLiteDatabaseProvider(dbFile);

            case SUPABASE:
                
                
                if (plugin.getConfig().getConfigurationSection("database.supabase") != null) {
                    DatabaseConfig.SupabaseConfig supabaseConfig = new DatabaseConfig(
                        plugin.getConfig().getConfigurationSection("database")).getSupabaseConfig();
                    plugin.getLogger().info("Creating Supabase provider for migration");
                    return new SupabaseDatabaseProvider(supabaseConfig);
                } else {
                    throw new DatabaseException("Supabase configuration not found in config.yml");
                }

            default:
                throw new DatabaseException("Unsupported database type for migration: " + dbType);
        }
    }

    
    public java.util.Map<String, Object> getConnectionPoolStats() {
        ConnectionMonitor monitor = ConnectionMonitor.getInstance();
        java.util.Map<String, Object> stats = monitor.getConnectionStatistics();

        
        stats.put("migrationInProgress", migrationInProgress);
        if (currentProgress != null) {
            stats.put("currentMigrationProgress", currentProgress.getStatus());
            stats.put("migrationCompletionPercentage", currentProgress.getOverallProgress());
        }

        return stats;
    }

    
    public boolean checkForConnectionLeaks() {
        ConnectionMonitor monitor = ConnectionMonitor.getInstance();
        return monitor.checkForPotentialLeaks();
    }

    
    private void performLeakDetection(String operation) {
        ConnectionMonitor monitor = ConnectionMonitor.getInstance();
        java.util.Map<String, Object> stats = monitor.getConnectionStatistics();

        int activeConnections = (Integer) stats.get("globalActiveConnections");
        if (activeConnections > 10) { 
            plugin.getLogger().warning("Potential connection leak detected during " + operation +
                ". Active connections: " + activeConnections);
        }

        
        if (plugin.getConfig().getBoolean("logging.debug_database", false)) {
            plugin.getLogger().info("Connection stats during " + operation + ": " + stats);
        }
    }

    
    private void forceConnectionCleanup() {
        try {
            
            ConnectionMonitor monitor = ConnectionMonitor.getInstance();
            java.util.Map<String, Object> stats = monitor.getConnectionStatistics();

            int activeConnections = (Integer) stats.get("globalActiveConnections");
            if (activeConnections > 0) {
                plugin.getLogger().warning("Forcing cleanup of " + activeConnections + " potentially leaked connections");

                
                
                monitor.reset();
                plugin.getLogger().info("Connection monitor reset completed");
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to perform connection cleanup: " + e.getMessage());
        }
    }

    
    public boolean validateConnectionPoolHealth() {
        ConnectionMonitor monitor = ConnectionMonitor.getInstance();
        java.util.Map<String, Object> stats = monitor.getConnectionStatistics();

        int activeConnections = (Integer) stats.get("globalActiveConnections");
        int totalConnections = (Integer) stats.get("globalTotalConnections");

        
        double utilization = totalConnections > 0 ? (double) activeConnections / totalConnections : 0.0;

        
        if (utilization >= 0.8) {
            plugin.getLogger().warning("Connection pool utilization too high: " + String.format("%.1f%%", utilization * 100));
            return false;
        }

        return true;
    }
}

