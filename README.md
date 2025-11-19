# Minecraft Villager Trade Manager - Ultimate Villager Trading System

[![Paper](https://img.shields.io/badge/Paper-1.20.x--1.21.x-blue.svg)](https://papermc.io)
[![Spigot](https://img.shields.io/badge/Spigot-1.20.x--1.21.x-orange.svg)](https://www.spigotmc.org)
[![Purpur](https://img.shields.io/badge/Purpur-1.20.x--1.21.x-purple.svg)](https://purpurmc.org)
[![Bukkit](https://img.shields.io/badge/Bukkit-1.20.x--1.21.x-red.svg)](https://bukkit.org)
[![Folia](https://img.shields.io/badge/Folia-1.20.x--1.21.x-green.svg)](https://papermc.io/downloads/folia)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Java 17+](https://img.shields.io/badge/Java-17+-red.svg)](https://adoptium.net/)

**Complete Control Over Minecraft Villager Trades** - Customize villager trading prices, ban unwanted items, and create the perfect server economy. Advanced villager trading system with trade prerequisites, progression chains, and discovery mechanics for enhanced Minecraft server gameplay.

## 🔥 Why Choose Villager Trade Manager?

- **🎯 Universal Trade Control** - Set custom prices for ALL villager professions and trades
- **🚫 Smart Item Banning** - Prevent villagers from selling unwanted items like diamond swords
- **💾 Multi-Database Support** - SQLite, PostgreSQL, and cloud databases
- **⚡ Advanced Restock System** - Instant trade refresh and custom intervals
- **🎮 Multi-Platform Compatible** - Works on Paper, Spigot, Purpur, Folia, and Bukkit
- **🔗 Trade Enhancement System** - Advanced villager trading with prerequisites and progression chains

---

## 📋 Table of Contents

- [Key Features](#-key-features)
- [Installation](#-installation)
- [Configuration](#-configuration)
- [Commands](#-commands)
- [Database Setup](#-database-options)
- [Advanced Features](#-advanced-features)
- [Troubleshooting](#-troubleshooting)
- [Support](#-support)

---

## 🎯 Key Features

### 💰 **Complete Villager Trade Customization**
- **All 13 Professions Supported**: Armorer, Butcher, Cartographer, Cleric, Farmer, Fisherman, Fletcher, Leatherworker, Librarian, Mason, Shepherd, Toolsmith, Weaponsmith
- **Per-Trade Pricing**: Set emerald costs for any specific villager trade
- **Simple Commands**: `/vtrade setprice armorer diamond_leggings 30`
- **Legacy Support**: Full backward compatibility maintained

### 🚫 **Advanced Item Banning System**
- **Complete Item Control**: Ban entire items from all villager trades
- **Smart Filtering**: Automatically prevents enchanted variants when base items are banned
- **Easy Management**: `/vtrade banitem diamond_sword`, `/vtrade unbanitem diamond_sword`
- **List Banned Items**: `/vtrade listbanneditems` shows all banned items

### 💾 **Multi-Database Support**
- **SQLite**: Local file-based database (recommended for most servers)
- **PostgreSQL**: Direct JDBC connections for advanced setups
- **Supabase**: Cloud REST API for multi-server synchronization
- **Automatic Fallback**: SQLite backup if cloud databases fail

### ⚡ **Professional Restock Management**
- **Instant Restock**: `/vtrade instantrestock on` for immediate trade refresh
- **Custom Intervals**: Set restock times with `/vtrade restocktime <minutes>`
- **Daily Limits**: Control restocks per day with `/vtrade restocklimit <count>`
- **Unlimited Mode**: `/vtrade unlimitedrestock on` for no restrictions

### 🎮 **Server Performance Optimized**
- **Folia Support**: Region-threaded scheduling for optimal performance
- **Paper/Purpur**: Full API compatibility with latest versions
- **Thread-Safe**: All operations are concurrency-safe
- **Memory Efficient**: Minimal server resource usage

### 📊 **Real-Time Trade Analytics**
- **Trade Statistics**: Monitor villager trade patterns and volumes
- **Performance Metrics**: Track plugin performance and server health
- **Dynamic Detection**: Automatically discovers new villager trades
- **Health Monitoring**: Built-in system monitoring and alerts

### 🎯 **Advanced Trade Enhancement System**
- **Trade Prerequisites**: Set requirements for unlocking advanced villager trades
- **Trade Chain Progression**: Create sequential trade unlock systems for villager trading progression
- **Trade Discovery Mechanics**: Advanced villager trading system with unlockable content
- **Enhancement Statistics**: Monitor trade enhancement performance and cache metrics

---

## 🎯 Advanced Trade Enhancement Features

### Minecraft Villager Trade Prerequisites System
The advanced trade enhancement system introduces sophisticated villager trade prerequisites that create meaningful progression in Minecraft villager trading. Server administrators can now set specific requirements that players must meet before unlocking advanced villager trades, creating a structured trade progression system that enhances gameplay depth.

### Trade Chain Progression Mechanics
Implement sequential trade unlock systems where completing certain villager trades unlocks access to more advanced trading options. This trade chain progression creates a natural flow of villager trading advancement, encouraging players to engage deeply with the villager economy system.

### Advanced Villager Trading Discovery
The trade discovery mechanics allow for dynamic villager trade progression where new trading opportunities become available as players meet specific criteria. This advanced villager trading system supports complex prerequisite chains and multi-stage trade unlocks, providing server owners with powerful tools to create engaging economic progression paths.

### Key Enhancement Features
- **Prerequisite Types**: Support for multiple prerequisite types including item possession, player level, permission requirements, and custom conditions
- **Trade Chain Management**: Create and manage complex trade progression chains with configurable unlock requirements
- **Performance Optimized**: Efficient caching system ensures minimal server impact during trade enhancement operations
- **Comprehensive Monitoring**: Built-in statistics and monitoring for trade enhancement system performance

---

## 📦 Installation Guide

### System Requirements
- **Minecraft Version**: 1.20.x - 1.21.x
- **Java Version**: 17 or higher
- **Server Software**: Paper, Spigot, Purpur, Folia, or Bukkit
- **RAM**: Additional 50MB (varies with trade volume)

### Quick Installation Steps

1. **Download** the plugin JAR file
2. **Stop** your Minecraft server
3. **Place** `Minecraft-Villager-Trade-Manager-11.7.jar` in the `plugins/` folder
4. **Start** your server to generate configuration files
5. **Configure** `plugins/VillagerTradeManager/config.yml` as needed
6. **Restart** server or use `/reload` (not recommended for production)

### Verification Commands
```bash
# Check plugin status
/version VillagerTradeManager

# Test basic functionality
/vtrade status
```

---

## ⚙️ Configuration Setup

### Basic Configuration
```yaml
# Enable/disable villager trade management
settings:
  trade_management_enabled: true

# Choose your database type
database:
  type: "sqlite"  # Options: sqlite, supabase, postgresql

# Restock system settings
custom_restock_enabled: false
restock_interval_minutes: 30
restock_limit_per_day: 3
unlimited_restock: false
instant_restock_enabled: false
```

### Database Configuration Examples

#### SQLite (Recommended)
```yaml
database:
  type: "sqlite"
  sqlite:
    file: "villager_trade_data.db"
```

#### PostgreSQL (Advanced)
```yaml
database:
  type: "postgresql"
  postgresql:
    host: "your-host"
    port: 5432
    database: "your-database"
    username: "your-username"
    password: "your-password"
```

#### Supabase (Cloud)
```yaml
database:
  type: "supabase"
  supabase:
    url: "https://your-project.supabase.co"
    apiKey: "your-anon-key"
    serviceKey: "your-service-key"
```

---

## 🖥️ Complete Command Reference

### Main Control Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade on/off` | Enable/disable villager trade management | `/vtrade on` |
| `/vtrade status` | Show current settings and banned items | `/vtrade status` |
| `/vtrade reload` | Reload configuration (use with caution) | `/vtrade reload` |

### Trade Pricing Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade setprice <profession> <item> <cost>` | Set custom price for any trade | `/vtrade setprice armorer diamond_leggings 30` |
| `/vtrade resetprice <profession> <trade>` | Reset trade to default price | `/vtrade resetprice armorer armorer_l4_emerald_13_diamond_boots_1` |
| `/vtrade listtrades <profession>` | List all trades for a profession | `/vtrade listtrades armorer` |

### Item Banning Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade banitem <item>` | Ban item from all villager trades | `/vtrade banitem diamond_sword` |
| `/vtrade unbanitem <item>` | Allow item in villager trades | `/vtrade unbanitem diamond_sword` |
| `/vtrade listbanneditems` | Show all currently banned items | `/vtrade listbanneditems` |

### Restock Management Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade restock on/off` | Enable custom restock system | `/vtrade restock on` |
| `/vtrade restocktime <minutes>` | Set restock interval | `/vtrade restocktime 45` |
| `/vtrade restocklimit <count>` | Set daily restock limit | `/vtrade restocklimit 5` |
| `/vtrade unlimitedrestock on/off` | Toggle unlimited restocks | `/vtrade unlimitedrestock on` |
| `/vtrade instantrestock on/off` | Enable instant restock | `/vtrade instantrestock on` |

### Analysis Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade analyzetrades` | Show trade statistics | `/vtrade analyzetrades` |
| `/vtrade inspectvillager` | Analyze nearest villager's trades | `/vtrade inspectvillager` |

### Advanced Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade exporttrades json/yaml` | Export trade configuration | `/vtrade exporttrades json` |
| `/vtrade tradedetection on/off/status` | Control dynamic trade detection | `/vtrade tradedetection status` |
| `/vtrade cleardynamictrades` | Clear old dynamic trade data | `/vtrade cleardynamictrades` |

### Trade Enhancement Commands
| Command | Description | Example |
|---------|-------------|---------|
| `/vtrade addprerequisite <tradeId> <type> <value> [description]` | Add prerequisite for trade unlock | `/vtrade addprerequisite armorer_diamond_leggings item diamond 5` |
| `/vtrade removeprerequisite <prerequisiteId>` | Remove trade prerequisite | `/vtrade removeprerequisite prereq_123` |
| `/vtrade listprerequisites <tradeId>` | List prerequisites for a trade | `/vtrade listprerequisites armorer_diamond_leggings` |
| `/vtrade addchain <parentTrade> <childTrade> [completions]` | Create trade progression chain | `/vtrade addchain armorer_iron_leggings armorer_diamond_leggings 10` |
| `/vtrade removechain <parentTrade> <childTrade>` | Remove trade chain | `/vtrade removechain armorer_iron_leggings armorer_diamond_leggings` |
| `/vtrade listchains` | List all trade chains | `/vtrade listchains` |
| `/vtrade enhancementstats` | View enhancement system statistics | `/vtrade enhancementstats` |

---

## 💾 Database Options

### SQLite Database (Recommended)
- **Best for**: Most Minecraft servers
- **Zero Configuration**: Works out of the box
- **Local Storage**: File-based database
- **Performance**: Excellent for typical server loads
- **Backup**: Easy file-based backups

### PostgreSQL Database (Advanced)
- **Best for**: Large servers and advanced setups
- **Direct Connection**: JDBC-based database access
- **Cloud Compatible**: Works with AWS RDS, Google Cloud SQL
- **Multi-Server**: Can be shared across multiple servers
- **Performance**: Optimized for high-volume trade data

### Supabase Database (Cloud)
- **Best for**: Multi-server networks
- **REST API**: Cloud-based database access
- **Real-time Sync**: Automatic data synchronization
- **Managed Service**: No server maintenance required
- **Scalability**: Handles growing server networks

---

## 🔧 Advanced Features

### Item Banning Examples
```bash
# Ban overpowered items
/vtrade banitem diamond_sword
/vtrade banitem enchanted_golden_apple

# Check what's banned
/vtrade listbanneditems

# Allow items again
/vtrade unbanitem diamond_sword
```

### Custom Pricing Examples
```bash
# Simple format (recommended)
/vtrade setprice armorer diamond_leggings 25
/vtrade setprice librarian protection_4 30
/vtrade setprice farmer emerald 2

# Universal format (advanced)
/vtrade setprice armorer armorer_l4_emerald_13_diamond_boots_1 15 20

# Legacy format (enchantments)
/vtrade setprice efficiency 5 45
```

### API Integration for Developers

#### Vault Economy Integration
```java
VillagerTradeAPI api = VillagerTradeAPI.getInstance();
if (api != null && api.isEconomyEnabled()) {
    // Check player balance
    double balance = api.getPlayerBalance(player);

    // Charge for trade
    boolean success = api.chargePlayer(player, 10.0);
}
```

#### External Hook System
```java
// Register trade completion hooks
api.registerTradeHook(eventData -> {
    Player player = eventData.getPlayer();
    Villager villager = eventData.getVillager();
    ItemStack result = eventData.getResult();

    // Custom trade logic
    player.sendMessage("Trade completed!");
});
```

---

## 🔧 Troubleshooting Guide

### Common Issues & Solutions

#### Plugin Won't Load
**Error**: `Could not load plugin`
**Solution**: Ensure Java 17+ and compatible Minecraft version

#### Database Connection Failed
**Error**: `Failed to establish database connection`
**Solutions**:
- Check database credentials
- Verify network connectivity for cloud databases
- Plugin automatically falls back to SQLite

#### Commands Not Working
**Error**: `/vtrade: Unknown command`
**Solution**: Check server logs for permission errors

#### High Server CPU Usage
**Solutions**:
- Reduce `trade_monitor_frequency` in config
- Decrease `villager_scan_radius`
- Consider Folia for better performance

### Debug Configuration
```yaml
logging:
  debug_database: true
  debug_trades: true
  debug_restock: true
```

### Performance Tuning
```yaml
performance:
  trade_monitor_frequency: 60  # Ticks between checks
  villager_scan_radius: 32     # Blocks to scan
```

---

## 📊 Monitoring & Metrics

### Health Check Endpoints
- **HTTP Endpoint**: `http://localhost:8080/health` (if enabled)
- **Automatic Monitoring**: System health checks every 30 seconds
- **Performance Metrics**: CPU, memory, and trade statistics

### Prometheus Integration
```yaml
metrics:
  enabled: true
  prometheus:
    enabled: true
```

---

## 🤝 Support & Community

### Getting Help
- **Documentation**: Complete usage guide in repository
- **Bug Reports**: Submit detailed issues on GitHub
- **Community**: Join our Discord for community support
- **Compatibility**: Minecraft 1.20.x - 1.21.x, Java 17+

### System Requirements Summary
- **RAM**: +50MB (varies with trade volume)
- **CPU**: Minimal server impact
- **Storage**: ~1MB for SQLite database
- **Network**: Required only for cloud databases

---

## 📈 Version History

### V11.7 (Latest) - Advanced Trade Enhancement Features
- 🎯 **Trade Prerequisites System** - Set requirements for villager trades to unlock
- 🔗 **Trade Chain Progression** - Create sequential trade unlock systems
- 🔍 **Trade Discovery Mechanics** - Advanced villager trading progression system
- 📊 **Enhancement Statistics** - Monitor trade enhancement performance
- 🏗️ **Enhanced Command System** - New commands for managing trade enhancements

### V11.6 - Critical Fixes & Performance
- 🐛 **Fixed NoClassDefFoundError** preventing plugin loading
- 🔧 **Resolved database operation failures** in async operations
- 💾 **Implemented HikariCP connection pooling** for better performance
- 🖥️ **Fixed command tab completion** duplicates
- 📊 **Enhanced error handling** with improved exception hierarchy
- 🏗️ **Code optimization** with dead code removal and package streamlining

### V11.5 - API Integration Points
- 🔌 **Vault economy integration** for server economies
- 🎣 **External hook system** for trade events
- 📡 **Public API** for programmatic access
- 🎯 **Custom events** for external plugins
- 🧪 **Comprehensive testing** for new features

### V11.0 - Major Feature Update
- ✅ **Item banning system** - Ban items from all villager trades
- ✅ **PostgreSQL support** - Direct database connections
- ✅ **Enhanced commands** - Better tab completion and error messages
- ✅ **Bug fixes** - Resolved Supabase and database issues

---

## 📜 License

**MIT License** - Free for personal and commercial use with proper attribution.

---

## 🎮 Perfect for Minecraft Servers

**Villager Trade Manager V11.7** gives you complete control over your server's villager economy. Whether you're running an economy-focused server, managing a large network, or just want to balance villager trades perfectly - this plugin delivers professional-grade villager trade management for Minecraft servers.

**Ready to master your villager trading system? Download Villager Trade Manager today!**
