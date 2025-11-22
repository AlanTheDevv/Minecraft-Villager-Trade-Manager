# Villager Trade Manager - Ultimate Minecraft Villager Trade Plugin (1.20.x - 1.21.x, Folia Compatible)

[![Paper](https://img.shields.io/badge/Paper-1.20.x--1.21.x-blue.svg)](https://papermc.io) [![Spigot](https://img.shields.io/badge/Spigot-1.20.x--1.21.x-orange.svg)](https://www.spigotmc.org) [![Purpur](https://img.shields.io/badge/Purpur-1.20.x--1.21.x-purple.svg)](https://purpurmc.org) [![Folia](https://img.shields.io/badge/Folia-1.20.x--1.21.x-green.svg)](https://papermc.io/downloads/folia) [![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT) [![Java 21+](https://img.shields.io/badge/Java-21+-red.svg)](https://adoptium.net/)

**The most advanced Minecraft villager trade manager plugin** for custom villager trades, villager leveling, stock management, wandering trader customization, dynamic pricing, and full economy control. Perfect for Spigot, Paper, Purpur, Folia servers.

## 🌟 Why Choose Villager Trade Manager?

Tired of random villager trades ruining your server's economy? **Villager Trade Manager** gives you **complete control**:

- **Custom Pricing**: Set exact emerald costs for every trade across all 13 professions
- **Item Banning**: Block overpowered items like diamond swords from trades
- **Villager Leveling**: Progressive unlocks based on player interactions
- **Stock & Restock**: Realistic inventory management with custom intervals
- **Wandering Traders**: Custom trades and llama companions
- **Multi-DB Support**: SQLite, PostgreSQL, Supabase with HikariCP pooling
- **Folia Optimized**: Thread-safe for modern servers
- **AI Assistant**: In-game help powered by Groq

**SEO Keywords**: Minecraft villager trade plugin 1.21, custom villager trades Spigot, villager economy manager Paper, Folia villager plugin, ban villager items, villager leveling system Minecraft.

## 🚀 Quick Installation & Setup

1. **Download** [latest JAR](https://github.com/Eldrath-Dev/Minecraft-Villager-Trade-Manager/releases)
2. **Stop server** & place JAR in `plugins/`
3. **Paper/Folia**: Dependencies auto-downloaded
4. **Start server** → config auto-generated
5. **Test**: `/vtrade status`

**Non-Paper servers**: Manually add dependencies (OkHttp, Jackson, Caffeine, Micrometer, HikariCP, SQLite/PostgreSQL JDBC) to `plugins/`.

## 🎮 Key Features

### 💰 Custom Trade Pricing & Banning
```
 /vtrade setprice armorer diamond_leggings 25
 /vtrade banitem diamond_sword
 /vtrade listtrades armorer
```
- All 13 professions (armorer, librarian, farmer, etc.)
- Per-trade pricing with legacy enchantment support
- Global item bans (auto-blocks enchanted variants)

### 📈 Villager Leveling System
- XP-based progression (Novice → Master)
- Hide unavailable trades until leveled
- Level-up effects, particles, broadcasts
- Custom XP rewards per trade tier

### 📦 Stock & Restock Management
```
 /vtrade restock on
 /vtrade restocktime 45
 /vtrade stock inspect
```
- Realistic stock limits & auto-restock
- Job site validation
- Instant/manual restock options

### 🐪 Wandering Trader Mastery
```
 /vtrade wanderer add nautilus_shell 10
 /vtrade wanderer list
```
- Custom trades registry
- Llama companion tracking
- Rarity-weighted special offers

### 🗄️ Enterprise Database Support
- **SQLite**: Zero-config local DB (default)
- **PostgreSQL**: Direct JDBC for scale
- **Supabase**: Cloud REST API
- HikariCP pooling, auto-migrations, fallbacks

### 📊 Real-Time Monitoring
- MetricsService, HealthCheckService, AdaptiveCache
- Prometheus endpoints, performance logs
- Performance optimization for high-traffic servers

### 🤖 **AI-Powered Help System** ⭐ *NEW in V11*
- **Interactive AI Assistant**: `/vtrade help askquestion "How do I ban diamond items?"`
- **Smart Q&A**: Natural language questions about plugin features  
- **Knowledge Base**: Comprehensive built-in help system
- **Groq API Integration**: Advanced AI responses with plugin context
- **Context-Aware**: Understands your server's specific configuration
- **24/7 Support**: Instant answers without leaving the game
- **Plugin Expertise**: Specialized knowledge about villager trade mechanics

**Example AI Interactions:**
```
/vtrade help askquestion "How do I set up custom prices for armorers?"
/vtrade help askquestion "What items should I ban to prevent economy exploits?"
/vtrade help askquestion "How does the villager leveling system work?"
```

### 💳 Economy Integration
- VaultEconomyService for seamless econ plugins
- ReputationService with tiered discounts/markups
- PriceCalculationService (demand, hero discounts)

## 📋 Full Commands Reference

| Category | Command | Description | Permission |
|----------|---------|-------------|------------|
| Core | `/vtrade on/off/status/reload` | Enable/disable/check plugin | `villagertrade.manage` |
| Pricing | `/vtrade setprice/resetprice/listtrades <prof> <trade> [cost]` | Custom prices | `villagertrade.price` |
| Banning | `/vtrade banitem/unbanitem/listbanneditems <item>` | Item control | `villagertrade.itembanning` |
| Restock | `/vtrade restock [on/off/time/limit]/unlimitedrestock/instantrestock` | Inventory mgmt | `villagertrade.restock` |
| Analysis | `/vtrade analyzetrades/inspectvillager/exporttrades` | Stats & export | `villagertrade.analysis` |
| Levels | `/vtrade level [set/reset/stats] <villager> [level]` | Level management | `villagertrade.enhancement` |
| Stock | `/vtrade stock [inspect/refill/reset] <villager>` | Stock control | `villagertrade.enhancement` |
| Wanderer | `/vtrade wanderer [add/remove/list/clear] <item> [cost]` | Custom traders | `villagertrade.wanderer` |
| Help | `/vtrade help [askquestion <q>]` | AI assistance | `villagertrade.manage` |

**Tab completion** for all args. **OP default**.

## ⚙️ Configuration Highlights

`plugins/VillagerTradeManager/config.yml` (1200+ lines, auto-generated):

```yaml
database:
  type: "sqlite"  # sqlite/postgresql/supabase
core:
  trade_management_enabled: true
economy:
  custom_restock_enabled: false
  stock_management_enabled: true
level_progression:
  enabled: true
  xp_requirements:
    level_5: 1000
trade_enhancements:
  enabled: true
ai_assistant:
  groq:
    enabled: true
    api_key: "your-key"
```

**Full config**: Pricing for 100+ vanilla trades, profession toggles, performance tuning.

## 🗄️ Database Setup

### SQLite (Recommended)
```yaml
database:
  type: "sqlite"
```
Zero-setup, file-based.

### PostgreSQL
```yaml
database:
  type: "postgresql"
  postgresql:
    host: "localhost"
    port: 5432
    database: "vtm"
    username: "user"
    password: "pass"
```

### Supabase
```yaml
database:
  type: "supabase"
  supabase:
    url: "https://project.supabase.co"
    apiKey: "anon-key"
    serviceKey: "service-key"
```

**Auto-migrations**, pooling, fallbacks included.

## 🚀 Advanced Usage

### Villager Leveling
Villagers gain XP from trades, unlock higher tiers. Configurable requirements/rewards.

### Trade Chains Example
```
/vtrade addprerequisite toolsmith diamond_pickaxe iron_pickaxe
/vtrade addchain toolsmith iron_pickaxe diamond_pickaxe
```
Unlock diamond tools after iron mastery.

### Dynamic Economy
Reputation tiers, demand pricing, hero discounts. Integrates with Vault.

## 🔧 Troubleshooting

| Issue | Solution |
|-------|----------|
| Plugin not loading | Java 21+, check console for deps |
| DB errors | Verify creds, fallback to SQLite |
| Commands fail | `villagertrade.manage` perm |
| High CPU | Increase `trade_monitor_frequency` |
| Folia issues | Enabled by default |

**Debug**: `logging.level: "DEBUG"`, check console.

## 📈 Performance & Compatibility

- **Folia**: Region-threaded, zero main-thread blocks
- **Cache**: AdaptiveCache for hot trades
- **Pool**: HikariCP (10 max conn)
- **Metrics**: /health, Prometheus-ready

Tested: Paper 1.21.4, Folia 1.21, Spigot 1.20.6.

## 📜 Changelog

See [CHANGELOG.md](CHANGELOG.md) for v12.0 (leveling, stock, enhancements).

## 🤝 Support & Community

- [GitHub Issues](https://github.com/Eldrath-Dev/Minecraft-Villager-Trade-Manager/issues)
- [Discord](link-if-any)
- Modrinth/Spigot reviews

**MIT Licensed** - Free for all servers.

⭐ **Star on GitHub** if useful! Download [v12](releases).
