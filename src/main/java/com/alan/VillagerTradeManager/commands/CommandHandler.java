package com.alan.VillagerTradeManager.commands;

import org.bukkit.command.CommandSender;


public interface CommandHandler {

    
    boolean handle(CommandSender sender, String[] args);

    
    default java.util.List<String> getTabCompletions(CommandSender sender, String[] args) {
        return null;
    }
}
