# Villager Trade Manager for Minecraft

[![Paper](https://img.shields.io/badge/Paper-1.20.x--1.21.x-blue.svg)](https://papermc.io)
[![Spigot](https://img.shields.io/badge/Spigot-1.20.x--1.21.x-orange.svg)](https://www.spigotmc.org)
[![Purpur](https://img.shields.io/badge/Purpur-1.20.x--1.21.x-purple.svg)](https://purpurmc.org)
[![Bukkit](https://img.shields.io/badge/Bukkit-1.20.x--1.21.x-red.svg)](https://bukkit.org)
[![Folia](https://img.shields.io/badge/Folia-1.20.x--1.21.x-green.svg)](https://papermc.io/downloads/folia)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Java 17+](https://img.shields.io/badge/Java-17+-red.svg)](https://adoptium.net/)

## What is Villager Trade Manager?

Villager Trade Manager is a Minecraft plugin that gives you complete control over what villagers sell and how much they charge. Instead of random trades that can be unfair or unbalanced, you can customize every aspect of the villager economy on your server.

**Perfect for:** Server owners who want a balanced economy, custom gameplay experiences, or to prevent overpowered items from being too easy to get.

---

## What Problem Does It Solve?

In vanilla Minecraft, villagers offer random trades that can create problems for server owners:

- **Unbalanced Economy**: Some trades are too cheap, others too expensive
- **Overpowered Items**: Players can get diamond swords or enchanted golden apples too easily
- **Inconsistent Experience**: Every server restart brings different trades
- **No Server Control**: Server owners can't customize the economy to fit their gameplay style

Villager Trade Manager solves these problems by letting you:
- Set custom prices for any villager trade
- Ban unwanted items from appearing in trades
- Create a consistent, balanced economy that fits your server's needs

---

## Quick Start Guide

Getting started is simple! Follow these 3 steps:

### 1. Download and Install
- Download `Minecraft-Villager-Trade-Manager-11.6.jar` from the releases page
- Stop your Minecraft server
- Place the JAR file in your server's `plugins/` folder
- Start your server (this creates the config files)

### 2. Basic Setup
The plugin works out of the box with default settings. Your villagers will now have consistent trades!

### 3. Try It Out
Run `/vtrade status` in-game to see that the plugin is working.

**That's it!** Your server now has controlled villager trading.

---

## Basic Usage Examples

Here are the most common things you'll want to do:

### Check Plugin Status
```
/vtrade status
```
Shows if the plugin is working and lists any banned items.

### Set a Custom Price
```
/vtrade setprice armorer diamond_leggings 25
```
Makes diamond leggings cost 25 emeralds instead of the default price.

### Ban an Overpowered Item
```
/vtrade banitem diamond_sword
```
Prevents villagers from ever selling diamond swords.

### See What a Villager Sells
```
/vtrade inspectvillager
```
Look at the nearest villager and see all their current trades.

### List All Trades for a Profession
```
/vtrade listtrades armorer
```
Shows every possible trade that armorers can offer.

---

## Key Features

### 🎯 Custom Pricing
- Change the emerald cost for any villager trade
- Works with all 13 villager professions (armorer, librarian, farmer, etc.)
- Prices are saved and stay the same after server restarts

### 🚫 Item Banning
- Completely remove items from villager trades
- Ban base items (like "diamond_sword") and it automatically bans all enchanted versions
- Perfect for preventing overpowered items from being too accessible

### 💾 Database Storage
- Choose between local file storage (SQLite) or cloud databases
- Trades and settings persist across server restarts
- Supports large servers with many players

### ⚡ Smart Restocking
- Control how often villagers refresh their trades
- Set daily limits on restocking
- Option for unlimited restocking if you prefer vanilla behavior

### 🎮 Server Compatibility
- Works on Paper, Spigot, Purpur, Folia, and Bukkit servers
- Optimized for performance on modern server software
- Java 17+ required

---

## Advanced Features

### Trade Prerequisites System
Set requirements that players must meet before certain trades become available:
- Item possession requirements
- Player level requirements
- Permission-based unlocks

### Trade Chain Progression
Create sequences where completing one trade unlocks access to better trades, encouraging progression through the villager economy.

### Dynamic Trade Discovery
Advanced system where new trades become available as players explore and complete other trades, adding mystery and discovery to the economy.

### Performance Monitoring
Built-in metrics and health checks to monitor plugin performance and server impact.

### API Integration
For developers: Public API for integrating with other plugins, economy systems, and custom features.

---

## Configuration

The plugin creates a `config.yml` file in `plugins/VillagerTradeManager/` when you first run it. Here are the most important settings:

### Basic Settings
```yaml
# Enable/disable the plugin
core:
  trade_management_enabled: true

# Choose your database (sqlite is recommended for most servers)
database:
  type: "sqlite"

# Control villager restocking
economy:
  custom_restock_enabled: false  # Set to true to control restocking
  restock_interval_minutes: 30   # How often trades refresh
  restock_limit_per_day: 3       # Daily restock limit
```

### Item Banning
```yaml
# Ban unwanted items from all villager trades
items:
  banned_items:
    - "diamond_sword"
    - "enchanted_golden_apple"
```

### Performance Settings (for advanced users)
```yaml
performance:
  trade_monitor_frequency: 120  # How often to check trades (in ticks)
  villager_scan_radius: 32      # How far to scan for villagers
```

**Tip:** Most servers work fine with the default settings. Only change performance settings if you have lag issues.

---

## Commands Reference

### Main Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade on/off` | Turn the plugin on or off | `/vtrade on` |
| `/vtrade status` | Check plugin status and banned items | `/vtrade status` |
| `/vtrade reload` | Reload configuration (use carefully) | `/vtrade reload` |

### Pricing Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade setprice <profession> <item> <cost>` | Set custom price for a trade | `/vtrade setprice armorer diamond_leggings 25` |
| `/vtrade resetprice <profession> <trade>` | Reset trade to default price | `/vtrade resetprice armorer armorer_l4_emerald_13_diamond_boots_1` |
| `/vtrade listtrades <profession>` | Show all trades for a profession | `/vtrade listtrades armorer` |

### Item Banning Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade banitem <item>` | Ban item from all trades | `/vtrade banitem diamond_sword` |
| `/vtrade unbanitem <item>` | Allow item in trades again | `/vtrade unbanitem diamond_sword` |
| `/vtrade listbanneditems` | Show all banned items | `/vtrade listbanneditems` |

### Restock Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade restock on/off` | Enable custom restocking | `/vtrade restock on` |
| `/vtrade restocktime <minutes>` | Set restock interval | `/vtrade restocktime 45` |
| `/vtrade restocklimit <count>` | Set daily restock limit | `/vtrade restocklimit 5` |
| `/vtrade unlimitedrestock on/off` | Allow unlimited restocking | `/vtrade unlimitedrestock on` |

### Analysis Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade analyzetrades` | Show trade statistics | `/vtrade analyzetrades` |
| `/vtrade inspectvillager` | Analyze nearest villager | `/vtrade inspectvillager` |

### Advanced Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade exporttrades json/yaml` | Export trade configuration | `/vtrade exporttrades json` |
| `/vtrade tradedetection on/off/status` | Control trade detection | `/vtrade tradedetection status` |

---

## Troubleshooting

### Plugin Won't Load
**Problem:** Server says "Could not load plugin"

**Solutions:**
- Make sure you're using Java 17 or higher
- Check that the JAR file is in the `plugins/` folder
- Verify you're using a compatible Minecraft version (1.20.x - 1.21.x)

### Commands Don't Work
**Problem:** `/vtrade` commands show "Unknown command"

**Solutions:**
- Check server console for errors when the plugin loads
- Make sure you have the `villagertrade.manage` permission (or OP status)
- Try `/vtrade status` first to see if the plugin is enabled

### Database Connection Failed
**Problem:** Plugin shows database errors

**Solutions:**
- For SQLite (default): Usually works automatically
- For cloud databases: Check your connection settings in `config.yml`
- The plugin will automatically fall back to SQLite if cloud databases fail

### Server Lag
**Problem:** Server performance decreased after installing

**Solutions:**
- Increase `trade_monitor_frequency` in config (higher numbers = less checking)
- Decrease `villager_scan_radius` if you have many villagers
- Consider using Folia server software for better performance

### Trades Not Changing
**Problem:** Custom prices or bans aren't working

**Solutions:**
- Run `/vtrade status` to verify the plugin is enabled
- Check that you're using the correct item/profession names
- Try restarting the server (some changes need a restart)

### Need More Help?
- Check the server console for detailed error messages
- Join our Discord community for support
- Create an issue on GitHub with your server log

---

## Version History

### V11.7 (Latest) - Trade Enhancement Features
- **Trade Prerequisites**: Set requirements for unlocking advanced trades
- **Trade Chains**: Create sequential trade progression systems
- **Trade Discovery**: Advanced mechanics for discovering new trades
- **Enhancement Statistics**: Monitor trade enhancement performance

### V11.6 - Critical Stability Fixes
- **Fixed Loading Issues**: Resolved NoClassDefFoundError preventing plugin startup
- **Database Fixes**: Fixed async operation failures in trade management
- **Command Improvements**: Fixed tab completion duplicates
- **Performance**: Implemented HikariCP connection pooling for better stability

### V11.5 - API Integration
- **Vault Economy**: Integration with economy plugins
- **External Hooks**: API for other plugins to interact with trades
- **PostgreSQL Support**: Direct database connections (advanced users)

### V11.0 - Major Update
- **Item Banning**: Ban any items from villager trades
- **PostgreSQL**: Direct database support for large servers
- **Enhanced Commands**: Better error messages and tab completion

### V10.x - Previous Versions
- Universal trade pricing for all professions
- Folia compatibility and performance optimizations
- Advanced restock system with instant restock
- Dynamic trade detection and storage

---

**Ready to take control of your server's villager economy?** Download Villager Trade Manager today and create the perfect trading experience for your players!

*Free for personal and commercial use under MIT License*
