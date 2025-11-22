package com.alan.VillagerTradeManager.commands;

import com.alan.VillagerTradeManager.VillagerTradeManager;
import com.alan.VillagerTradeManager.services.TradeEnhancementService;
import org.bukkit.command.CommandSender;

/**
 * Command handler for trade enhancement features including prerequisites and trade chains.
 *
 * @author Kilo Code
 * @version 1.0.0
 * @since 11.6.0
 */
public class TradeEnhancementCommandHandler implements CommandHandler {

    private final VillagerTradeManager plugin;
    private final TradeEnhancementService enhancementService;

    public TradeEnhancementCommandHandler(VillagerTradeManager plugin, TradeEnhancementService enhancementService) {
        this.plugin = plugin;
        this.enhancementService = enhancementService;
    }

    @Override
    public boolean handle(CommandSender sender, String[] args) {
        // No commands implemented - all enhancement commands removed
        return false;
    }

    @Override
    public java.util.List<String> getTabCompletions(CommandSender sender, String[] args) {
        // No tab completions - all enhancement commands removed
        return null;
    }


}