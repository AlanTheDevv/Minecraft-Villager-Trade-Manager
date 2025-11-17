package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.database.*;
import com.alan.VillagerTradeManager.scheduler.TaskScheduler;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;


public class MigrationCommand implements CommandExecutor, TabCompleter {

    private final VillagerTradeManager plugin;
    private final DatabaseMigrationManager migrationManager;
    private final TaskScheduler taskScheduler;

    public MigrationCommand(VillagerTradeManager plugin, DatabaseMigrationManager migrationManager, TaskScheduler taskScheduler) {
        this.plugin = plugin;
        this.migrationManager = migrationManager;
        this.taskScheduler = taskScheduler;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        
        if (!sender.hasPermission("vtm.admin.migrate")) {
            sender.sendMessage("§cYou don't have permission to use this command.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "migrate":
                return handleMigrate(sender, Arrays.copyOfRange(args, 1, args.length));
            case "status":
                return handleStatus(sender);
            case "cancel":
                return handleCancel(sender);
            case "rollback":
                return handleRollback(sender);
            case "help":
            default:
                sendHelp(sender);
                return true;
        }
    }

    
    private boolean handleMigrate(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /vtm migrate <source> <target> [options]");
            sender.sendMessage("§cExample: /vtm migrate sqlite supabase --backup --batch-size 500");
            return true;
        }

        DatabaseType sourceType;
        DatabaseType targetType;

        try {
            sourceType = DatabaseType.valueOf(args[0].toUpperCase());
            targetType = DatabaseType.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage("§cInvalid database type. Valid types: sqlite, supabase");
            return true;
        }

        
        MigrationOptions options = parseMigrationOptions(Arrays.copyOfRange(args, 2, args.length));

        sender.sendMessage("§6Starting database migration: " + sourceType + " → " + targetType);
        sender.sendMessage("§7Options: " + options.toString());

        
        CompletableFuture<MigrationResult> migrationFuture = migrationManager.migrateDatabase(sourceType, targetType, options);

        migrationFuture.thenAccept(result -> {
            if (result.isSuccess()) {
                sender.sendMessage("§aMigration completed successfully!");
                sender.sendMessage("§aRecords migrated: " + result.getRecordsMigrated());
            } else {
                sender.sendMessage("§cMigration failed: " + result.getErrorMessage());
            }
        });

        
        startProgressMonitoring(sender);

        return true;
    }

    
    private boolean handleStatus(CommandSender sender) {
        if (!migrationManager.isMigrationInProgress()) {
            sender.sendMessage("§7No migration is currently in progress.");
            return true;
        }

        MigrationProgress progress = migrationManager.getCurrentProgress();
        if (progress != null) {
            sender.sendMessage("§6Migration Status:");
            sender.sendMessage("§7" + progress.getStatus());
            sender.sendMessage("§7Progress: " + progress.getFormattedProgress());
            sender.sendMessage("§7Elapsed: " + formatDuration(progress.getElapsedTimeMs()));
            sender.sendMessage("§7ETA: " + progress.getFormattedTimeRemaining());
        } else {
            sender.sendMessage("§7Migration in progress but no progress information available.");
        }

        return true;
    }

    
    private boolean handleCancel(CommandSender sender) {
        if (migrationManager.cancelMigration()) {
            sender.sendMessage("§aMigration cancelled successfully.");
        } else {
            sender.sendMessage("§cNo migration is currently in progress.");
        }
        return true;
    }

    
    private boolean handleRollback(CommandSender sender) {
        
        DatabaseType currentType = plugin.getDatabaseManager().getDatabaseType();
        DatabaseType rollbackTarget;

        
        if (currentType == DatabaseType.SQLITE) {
            rollbackTarget = DatabaseType.SUPABASE;
        } else {
            rollbackTarget = DatabaseType.SQLITE;
        }

        sender.sendMessage("§6Starting database rollback...");
        sender.sendMessage("§7Rolling back from " + currentType + " to " + rollbackTarget);
        sender.sendMessage("§cWarning: This will restore data from backup tables and may cause data loss!");

        
        if (sender instanceof org.bukkit.entity.Player) {
            org.bukkit.entity.Player player = (org.bukkit.entity.Player) sender;
            
            
            sender.sendMessage("§eType §f/vtm rollback confirm §eto proceed with rollback.");
            
            
            return true;
        }

        
        performRollback(sender, currentType, rollbackTarget);
        return true;
    }

    
    private void performRollback(CommandSender sender, DatabaseType currentType, DatabaseType rollbackTarget) {
        try {
            
            
            migrationManager.rollbackMigration(currentType, rollbackTarget);

            sender.sendMessage("§aDatabase rollback completed successfully!");
            sender.sendMessage("§7Data has been restored from backup tables.");

        } catch (Exception e) {
            sender.sendMessage("§cRollback failed: " + e.getMessage());
            sender.sendMessage("§7Manual intervention may be required to restore database consistency.");
        }
    }

    
    private MigrationOptions parseMigrationOptions(String[] args) {
        MigrationOptions.Builder builder = MigrationOptions.builder();

        for (String arg : args) {
            if (arg.startsWith("--")) {
                String option = arg.substring(2);
                switch (option) {
                    case "no-backup":
                        builder.createBackup(false);
                        break;
                    case "backup":
                        builder.createBackup(true);
                        break;
                    case "no-clear":
                        builder.clearTargetTables(false);
                        break;
                    case "clear":
                        builder.clearTargetTables(true);
                        break;
                    case "no-rollback":
                        builder.rollbackOnFailure(false);
                        break;
                    case "rollback":
                        builder.rollbackOnFailure(true);
                        break;
                    case "dry-run":
                        builder.dryRun(true);
                        break;
                    case "continue-on-error":
                        builder.continueOnError(true);
                        break;
                }
            } else if (arg.startsWith("--batch-size=")) {
                try {
                    int batchSize = Integer.parseInt(arg.substring(13));
                    builder.batchSize(Math.max(1, Math.min(10000, batchSize))); 
                } catch (NumberFormatException e) {
                    
                }
            } else if (arg.startsWith("--timeout=")) {
                try {
                    long timeoutMs = Long.parseLong(arg.substring(10));
                    builder.timeoutMs(Math.max(1000, Math.min(36000000, timeoutMs))); 
                } catch (NumberFormatException e) {
                    
                }
            }
        }

        return builder.build();
    }

    
    private void startProgressMonitoring(CommandSender sender) {
        taskScheduler.runSyncRepeating(() -> {
            if (!migrationManager.isMigrationInProgress()) {
                return; 
            }

            MigrationProgress progress = migrationManager.getCurrentProgress();
            if (progress != null && sender instanceof Player) {
                
                
            }
        }, 40L, 40L); 
    }

    
    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6VillagerTradeManager Migration Commands:");
        sender.sendMessage("§e/vtm migrate <source> <target> [options] §7- Start database migration");
        sender.sendMessage("§e/vtm migration status §7- Check migration progress");
        sender.sendMessage("§e/vtm migration cancel §7- Cancel current migration");
        sender.sendMessage("§e/vtm migration rollback §7- Rollback completed migration");
        sender.sendMessage("§e/vtm migration help §7- Show this help");
        sender.sendMessage("");
        sender.sendMessage("§6Database Types:");
        sender.sendMessage("§7sqlite §7- SQLite database");
        sender.sendMessage("§7supabase §7- Supabase cloud database");
        sender.sendMessage("");
        sender.sendMessage("§6Migration Options:");
        sender.sendMessage("§7--backup §7- Create backup before migration (default)");
        sender.sendMessage("§7--no-backup §7- Skip backup creation");
        sender.sendMessage("§7--clear §7- Clear target tables before migration (default)");
        sender.sendMessage("§7--no-clear §7- Don't clear target tables");
        sender.sendMessage("§7--rollback §7- Rollback on failure (default)");
        sender.sendMessage("§7--no-rollback §7- Don't rollback on failure");
        sender.sendMessage("§7--dry-run §7- Preview migration without making changes");
        sender.sendMessage("§7--batch-size=<n> §7- Records per batch (default: 1000)");
        sender.sendMessage("§7--timeout=<ms> §7- Migration timeout in milliseconds");
        sender.sendMessage("§7--continue-on-error §7- Continue migration despite errors");
        sender.sendMessage("");
        sender.sendMessage("§6Examples:");
        sender.sendMessage("§e/vtm migrate sqlite supabase");
        sender.sendMessage("§e/vtm migrate supabase sqlite --no-backup --batch-size=500");
        sender.sendMessage("§e/vtm migrate sqlite supabase --dry-run");
    }

    
    private String formatDuration(long ms) {
        if (ms < 1000) {
            return ms + "ms";
        } else if (ms < 60000) {
            return String.format("%.1fs", ms / 1000.0);
        } else if (ms < 3600000) {
            return String.format("%.1fm", ms / 60000.0);
        } else {
            return String.format("%.1fh", ms / 3600000.0);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            
            String[] subCommands = {"migrate", "status", "cancel", "rollback", "help"};
            for (String subCmd : subCommands) {
                if (subCmd.startsWith(args[0].toLowerCase())) {
                    completions.add(subCmd);
                }
            }
        } else if (args.length == 2 && "migrate".equals(args[0])) {
            
            String[] dbTypes = {"sqlite", "supabase"};
            for (String dbType : dbTypes) {
                if (dbType.startsWith(args[1].toLowerCase())) {
                    completions.add(dbType);
                }
            }
        } else if (args.length == 3 && "migrate".equals(args[0])) {
            
            String[] dbTypes = {"sqlite", "supabase"};
            for (String dbType : dbTypes) {
                if (!dbType.equals(args[1]) && dbType.startsWith(args[2].toLowerCase())) {
                    completions.add(dbType);
                }
            }
        } else if (args.length >= 4 && "migrate".equals(args[0])) {
            
            String[] options = {"--backup", "--no-backup", "--clear", "--no-clear",
                              "--rollback", "--no-rollback", "--dry-run", "--continue-on-error"};
            String current = args[args.length - 1];
            for (String option : options) {
                if (option.startsWith(current)) {
                    completions.add(option);
                }
            }
        }

        return completions;
    }
}

