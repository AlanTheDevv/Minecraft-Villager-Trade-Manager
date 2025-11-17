package com.alan.VillagerTradeManager.commands;

import org.bukkit.command.CommandSender;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class CommandRegistry {

    private final Map<String, CommandHandler> handlers = new HashMap<>();

    
    public void registerHandler(String command, CommandHandler handler) {
        handlers.put(command.toLowerCase(), handler);
    }

    
    public boolean handleCommand(CommandSender sender, String command, String[] args) {
        CommandHandler handler = handlers.get(command.toLowerCase());
        if (handler != null) {
            return handler.handle(sender, args);
        }
        return false;
    }

    
    public List<String> getTabCompletions(CommandSender sender, String command, String[] args) {
        CommandHandler handler = handlers.get(command.toLowerCase());
        if (handler != null) {
            return handler.getTabCompletions(sender, args);
        }
        return null;
    }

    
    public boolean isCommandRegistered(String command) {
        return handlers.containsKey(command.toLowerCase());
    }

    
    public java.util.Set<String> getRegisteredCommands() {
        return handlers.keySet();
    }
}
