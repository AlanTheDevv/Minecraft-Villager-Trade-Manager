
# Minecraft Villager Trade Manager Changelog

All notable changes to **Minecraft Villager Trade Manager** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [12.0.0] - 2025-11-20 - Enterprise Edition: Leveling, Stock & Wanderers

### 🎯 **Major Feature Expansion for Advanced Economy Servers**

**NEW FEATURES**: Complete villager economy overhaul with leveling progression, stock management, wandering trader customization, reputation systems, and dynamic pricing.

### 📈 Villager Leveling System ⭐ **NEW**
- **Progressive Levels**: Novice → Apprentice → Journeyman → Expert → Master
- **XP Mechanics**: Trade completions grant XP with configurable rewards per tier
- **Unlock System**: Higher-level trades hidden until villager levels up
- **Visual/Audio Feedback**: Particles, sounds, optional nearby broadcasts
- **Commands**: `/vtrade level set/reset/stats <villager> [level]`
- **Events**: `VillagerLevelUpEvent` for integration
- **Config**: Custom XP requirements (default: 0/100/250/500/1000)

### 📦 Stock & Restock Management ⭐ **NEW**
- **Realistic Inventory**: Configurable max stock per trade
- **Job Site Validation**: Restocks only at valid workstations
- **Auto-Restocking**: Scheduled refills with intervals
- **Manual Controls**: Inspect, refill, reset stock levels
- **Commands**: `/vtrade stock inspect/refill/reset <villager>`
- **Integration**: Full restock system compatibility (time/limit/unlimited)

### 🐪 Wandering Trader Mastery ⭐ **NEW**
- **Custom Trades**: Add/remove/list/clear special offers (`wanderer add/remove/list/clear`)
- **Llama Companions**: Track decorated llamas, enhanced spawning
- **Rarity System**: Common/Uncommon/Rare/Epic/Legendary weights
- **Notifications**: Spawn warnings/announcements

### 💰 Advanced Economy Features
- **ReputationService**: Tiered discounts/markups (Heroic to Hostile)
- **PriceCalculationService**: Demand-based, hero discounts, multipliers
- **VaultEconomyService**: Seamless econ plugin integration

### 🛠️ Technical Improvements
- **DatabaseService**: HikariCP pooling for all backends (SQLite/PostgreSQL/Supabase)
- **AdaptiveCache**: Performance-optimized hot data
- **MetricsService/HealthCheckService**: Expanded monitoring
- **GroqApiService**: AI assistant enhancements
- **FoliaScheduler/BukkitSchedulerWrapper**: Platform-specific optimization
- **Permissions**: Granular controls for all new features

### 📚 Documentation & SEO
- **README.md**: Full rewrite with SEO, commands table, config examples
- **Modrinth README**: Platform-optimized version
- **Config.yml**: 1200+ lines with all features

### 🔄 Migration Guide
**Backward compatible**. New features opt-in via config/commands.

---

## [11.8.0] - 2025-11-19 - AI Assistant Help System

### 🎯 **User Experience Enhancement**
**NEW FEATURES**: Introducing an intelligent AI assistant help system to provide instant answers and comprehensive support for all plugin features.

### 🤖 AI Assistant Features ⭐ **NEW**

#### Interactive Help System
- **AI-Powered Q&A**: New `/vtrade help askquestion <question>` command for instant answers about any plugin feature
- **Comprehensive Knowledge Base**: Built-in knowledge covering all commands, configuration, troubleshooting, and best practices
- **Smart Question Matching**: Intelligent keyword matching and partial match recognition for user questions
- **Contextual Answers**: Detailed explanations with command examples and usage instructions
- **Fallback Support**: Graceful handling of unrecognized questions with helpful guidance

#### Enhanced Help Command
- **General Help**: `/vtrade help` displays comprehensive command reference with all available options
- **Command Categories**: Organized help display with color-coded command groups (Admin, Pricing, Banning, etc.)
- **Tab Completion**: Full autocomplete support for help subcommands
- **User-Friendly Format**: Clear, readable help messages with examples and syntax guidance

### 🔧 Technical Improvements

#### Help System Architecture
- **Modular Design**: Separate HelpCommandHandler with extensible knowledge base system
- **Performance Optimized**: Efficient keyword matching and answer retrieval
- **Memory Efficient**: Lightweight knowledge base with minimal memory footprint
- **Thread Safe**: Safe operation in Minecraft's multi-threaded environment

#### User Interface Enhancements
- **Color-Coded Messages**: Consistent color scheme for different message types (commands, answers, errors)
- **Structured Output**: Well-formatted help displays with clear sections and examples
- **Error Handling**: Comprehensive error messages for invalid commands or missing parameters
- **Accessibility**: Clear syntax and usage examples for all commands

### 📚 Documentation Updates
- **README.md**: Added AI
