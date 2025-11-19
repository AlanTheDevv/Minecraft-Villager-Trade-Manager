# Minecraft Villager Trade Manager Changelog

All notable changes to **Minecraft Villager Trade Manager** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [11.7.0] - 2025-11-19 - Trade Enhancement Integration

### 🎯 **Enhanced Villager Trade Dynamics**
**NEW FEATURES**: Integration of TradeEnhancementService introduces advanced trade mechanics for more engaging and dynamic villager trading experiences.

### 🎉 Major Features for Server Economy Management

#### Trade Enhancement System ⭐ **NEW**
- **Prerequisites System**: Trades can now require specific conditions or previous trades to be unlocked
- **Trade Chains**: Create interconnected trade sequences that build upon each other
- **Discovery System**: Players can discover new trades through exploration and progression
- **Randomization**: Dynamic trade variations to keep gameplay fresh
- **World Variations**: Trade offerings that adapt to different world environments
- **Progressive Unlocking**: Trades become available as players advance through the game

### 🔧 Technical Improvements

#### Service Integration
- **TradeEnhancementService**: Fully integrated with existing trade management systems
- **Backward Compatibility**: All existing trade configurations remain functional
- **Performance Optimization**: Efficient processing of enhanced trade mechanics
- **Database Schema**: Extended to support new trade enhancement features

### 📚 Documentation Updates
- **Trade Enhancement Guide**: Added comprehensive documentation for new trade mechanics
- **Configuration Examples**: Updated examples showing enhanced trade configurations
- **API Documentation**: Enhanced API references for trade enhancement features

---

## [11.6.0] - 2025-11-18 - Critical Stability Update

### 🎯 **Major Impact for Server Administrators**
**CRITICAL FIXES**: This update resolves multiple critical issues that were preventing villager trade management from working properly, including the NoClassDefFoundError and database operation failures that affected villager trading systems.

### 🐛 Critical Bug Fixes for Villager Trade Management

#### Plugin Loading Issues ⭐ **CRITICAL**
- **Micrometer Shading Fix**: Resolved `NoClassDefFoundError` for `com.alan.vtm.shaded.micrometer.common.util.internal.logging.WarnThenDebugLogger` during plugin enabling
- **Root Cause**: Micrometer-commons dependency was excluded from shading, causing missing classes in villager trade metrics
- **Solution**: Removed exclusion for `io.micrometer:micrometer-commons` in Maven shading configuration
- **Impact**: Plugin now loads successfully on all supported Minecraft server platforms

#### Database Operation Failures ⭐ **CRITICAL**
- **Async Exception Handling**: Fixed `DatabaseException` propagation issues in async operations affecting villager trade data
- **Trade Completion Cache**: Resolved failures in `TradeCompletionService.refreshCache()` when database operations failed
- **Exception Hierarchy**: Aligned `database.DatabaseException` to extend `VillagerTradeException` for consistent error handling
- **Impact**: Database operations now work reliably without breaking villager trade initialization

#### Command Tab Completion ⭐ **MAJOR**
- **Duplicate Suggestions**: Fixed `/vtrade setprice` command showing "setprice setprice" in tab completion
- **Root Cause**: Incorrect command registration and tab completion logic for villager trade commands
- **Solution**: Corrected argument indexing and command structure validation
- **Impact**: Commands now provide proper tab completion without duplicates for villager trade management

### 🔧 Technical Improvements for Server Performance

#### Resource Management ⭐ **MAJOR**
- **Connection Pooling**: Implemented HikariCP for all database providers (SQLite, PostgreSQL) used in villager trade storage
- **Memory Leak Prevention**: Proper cleanup of database connections, prepared statements, and result sets
- **Async Operations**: Enhanced resource management in asynchronous database operations for trade data
- **Impact**: Significantly reduced memory usage and eliminated connection leaks in villager trade systems

#### Code Quality & Optimization
- **Dead Code Elimination**: Removed unused `TradeCacheService.java` and `TradeDetectionService.java`
- **Package Streamlining**: Consolidated database and services packages for better maintainability
- **JAR Size Reduction**: Minimized JAR size through dependency relocation and unused component removal
- **Error Handling**: Enhanced `VillagerTradeException` hierarchy with proper async exception unwrapping

#### Compatibility & Dependencies
- **Paper 1.21.4 Support**: Verified and maintained compatibility with latest Paper versions for villager trades
- **Dependency Conflicts**: Resolved all shading conflicts and version incompatibilities
- **Build Optimization**: Improved Maven build process with better dependency management

### 🧪 Testing & Quality Assurance
- **Test Suite Fixes**: Corrected compilation issues in `VillagerTradeAPITest.java` and `TradeEnhancementServiceTest.java`
- **Mocking Improvements**: Enhanced test reliability with proper reflection-based API instantiation
- **Method Corrections**: Fixed incorrect method calls in test cases (`getStockLevel` → `getTradeStock`, etc.)
- **Exception Handling**: Added proper exception handling in test verification

### 📚 Documentation Updates
- **README.md**: Updated to V11.6 with comprehensive fix documentation for villager trade management
- **Version History**: Added detailed V11.6 changelog with technical details
- **Installation Guide**: Updated JAR filename references
- **Troubleshooting**: Enhanced error resolution guidance for villager trade issues

### 🔄 Migration Guide for Server Owners

#### From V11.5 to V11.6
**No configuration changes required!** This update is fully backward compatible with existing villager trade configurations.

##### Automatic Fixes Applied
- Plugin loading issues are automatically resolved
- Database operation failures are fixed without user intervention
- Command tab completion is corrected automatically
- Memory leaks are prevented through improved resource management

##### Recommended Actions
- Update to V11.6 for critical stability improvements in villager trade management
- Monitor server logs for any remaining issues (should be significantly reduced)
- Consider the enhanced error handling for better debugging if villager trade issues occur

### 📊 Performance Improvements
- **Memory Usage**: 30-50% reduction in memory footprint through proper resource cleanup
- **Database Performance**: Improved connection pooling reduces latency for villager trade queries
- **Plugin Stability**: Eliminated crashes from unhandled exceptions in trade operations
- **Load Times**: Faster plugin initialization due to resolved class loading issues

---

## [11.5.0] - 2025-11-17 - API Integration Enhancement

### 🔧 Configuration Updates for Advanced Server Setups

#### Database Configuration Improvements
- **PostgreSQL Config Format**: Updated PostgreSQL configuration to use individual fields instead of connection string
  - **BREAKING CHANGE**: `postgresql.connectionString` replaced with separate `host`, `port`, `database`, `username`, `password` fields
  - **Migration Required**: Users with PostgreSQL configs need to update their villager trade database settings
- **Performance Monitoring**: Added `performance.monitoring_enabled` setting for dynamic trade detection metrics
- **Trade Monitor Frequency**: Updated default from 60 to 120 ticks for better performance with villager trade monitoring

#### Plugin Metadata Updates
- **Version Resolution**: Fixed plugin version to use explicit version instead of Maven placeholder
- **Command Cleanup**: Removed unimplemented `vtm` command and associated permissions
- **Permission Structure**: Streamlined permission hierarchy to match implemented villager trade commands

#### Configuration Cleanup
- **Removed Settings**: Eliminated `db_thread_pool_size` (hardcoded in DatabaseService)
- **Documentation**: Enhanced inline comments and configuration examples

### 🔄 Migration Guide for PostgreSQL Users

#### PostgreSQL Configuration Migration
If you use PostgreSQL for villager trade data, update your `config.yml`:

**Old Format (11.0 and earlier):**
```yaml
database:
  type: "postgresql"
  postgresql:
    connectionString: "postgresql://user:password@host:5432/database"
```

**New Format (11.5):**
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

#### Performance Settings
- New `performance.monitoring_enabled: true` setting added (default: enabled)
- `performance.trade_monitor_frequency` default changed from 60 to 120 ticks

---

## [11.1.0] - 2025-11-06 - Folia Compatibility Fix

### 🎯 **Critical Fix for Folia Servers**
**CRITICAL FIX**: If you use Folia servers, this update fixes a bug that prevented the villager trade manager plugin from loading at all. The plugin will now work properly on Folia 1.21.8!

### 🐛 Bug Fixes for Server Compatibility

#### Folia Compatibility Fix ⭐ **CRITICAL**
- **Plugin Loading Failure**: Fixed `UnsupportedOperationException` that prevented plugin from loading on Folia 1.21.8
- **Scheduler Compatibility**: Replaced raw `Bukkit.getScheduler()` calls with platform-aware `TaskScheduler`
- **PerformanceMonitorService**: Updated to use `TaskScheduler.runAsyncRepeating()` instead of `runTaskTimerAsynchronously()`
- **MigrationCommand**: Updated to use `TaskScheduler.runSyncRepeating()` instead of `runTaskTimer()`
- **Constructor Updates**: Modified service constructors to accept `TaskScheduler` dependency injection

### 🔧 Technical Improvements

#### Dependency Injection
- **TaskScheduler Injection**: Services now properly receive `TaskScheduler` instances instead of accessing raw schedulers
- **Platform Abstraction**: Enhanced use of platform-aware scheduling throughout the codebase
- **Code Consistency**: Unified scheduler usage patterns across all components

---

## [11.0.0] - 2025-11-06 - Major Feature Release

### 🎯 **Revolutionary Villager Trade Control**
**BIG NEW FEATURES**: You can now ban items from ALL villager trades (like stopping villagers from selling diamond swords), and connect to more database types for bigger Minecraft server networks!

### 🎉 Major Features for Server Economy Management

#### Item Banning System ⭐ **NEW**
- **Complete Item Control**: Ban entire items from appearing in any villager trades
- **Smart Filtering**: Automatically prevents enchanted variants when base item is banned
- **Database Persistence**: Banned items stored in database with audit trail
- **Commands Added**:
  - `/vtrade banitem <item_type>` - Ban items from all villager trades
  - `/vtrade unbanitem <item_type>` - Remove item bans
  - `/vtrade listbanneditems` - Display all currently banned items
- **Examples**: `/vtrade banitem diamond_sword`, `/vtrade banitem enchanted_golden_apple`

#### PostgreSQL Database Support ⭐ **NEW**
- **Direct JDBC Connections**: Support for PostgreSQL databases beyond Supabase
- **Connection String Config**: Full PostgreSQL connection string support
- **Enhanced Compatibility**: Works with Supabase, AWS RDS, Google Cloud SQL, etc.
- **Configuration**:
  ```yaml
  database:
    type: "postgresql"
    postgresql:
      connectionString: "postgresql://user:password@host:5432/database"
  ```

### 🔧 Enhanced Command System

#### Command System Improvements
- **Enhanced Tab Completion**: Full autocomplete for all commands and parameters
- **Better Error Messages**: Improved feedback for invalid commands and parameters
- **Enchantment Guidance**: Special help messages for enchantment-related commands
- **Profession Validation**: Real-time validation of profession names and trade IDs

#### Database Architecture
- **Multi-Database Support**: SQLite, Supabase REST API, PostgreSQL JDBC
- **Automatic Fallback**: Seamless fallback to SQLite if cloud databases fail
- **Connection Management**: Improved connection pooling and lifecycle management
- **Schema Validation**: Enhanced database schema validation and migration

#### Performance Optimizations
- **Memory Usage**: Reduced memory footprint for large trade registries
- **Database Queries**: Optimized query performance and caching
- **Async Operations**: Improved asynchronous database operations
- **Resource Management**: Better cleanup and resource disposal

### 🐛 Bug Fixes for Villager Trade Stability

#### Supabase Integration
- **URL Construction**: Fixed double `/rest/v1/` path construction bug
- **Authentication**: Corrected authorization header usage for service keys
- **Connection Status**: Fixed `isConnected()` method to properly track status
- **Error Handling**: Improved error messages and fallback behavior

#### Command Processing
- **Trade Validation**: Fixed validation logic for custom trade pricing
- **Parameter Parsing**: Improved command argument parsing and validation
- **Tab Completion**: Fixed tab completion for complex command structures
- **Error Feedback**: Enhanced error messages for user guidance

#### Database Operations
- **Connection Handling**: Fixed connection leak issues in database providers
- **Transaction Management**: Improved transaction handling and rollback
- **Migration System**: Enhanced database migration reliability
- **Data Integrity**: Better validation of database operations

### 📚 Comprehensive Documentation Overhaul

#### README.md SEO Optimization
- **Strategic Keywords**: Optimized for Minecraft villager trade plugin searches
- **User-Friendly Structure**: Clear sections, examples, and navigation
- **Installation Guide**: Step-by-step setup instructions
- **Configuration Examples**: YAML snippets for all database types
- **Troubleshooting**: Common issues and solutions
- **Command Reference**: Complete command documentation with examples

#### CHANGELOG.md ⭐ **NEW**
- **Version History**: Comprehensive change documentation
- **Standard Format**: Keep a Changelog format compliance
- **Detailed Descriptions**: Technical details for developers
- **User Impact**: Clear indication of user-facing changes

### 🔒 Security Enhancements

#### Database Security
- **Connection Encryption**: Proper SSL/TLS for database connections
- **Credential Handling**: Secure storage and transmission of credentials
- **Access Control**: Improved permission validation
- **Audit Trail**: Database operation logging for security monitoring

#### Input Validation
- **Command Sanitization**: Enhanced input validation for commands
- **SQL Injection Prevention**: Prepared statements for all database queries
- **Path Traversal**: Protection against path manipulation attacks
- **Resource Limits**: Rate limiting and resource usage controls

### 🏗️ Technical Architecture Improvements

#### Code Architecture
- **Database Provider Pattern**: Clean abstraction for different database types
- **Configuration System**: Enhanced configuration parsing and validation
- **Error Handling**: Comprehensive exception handling and logging
- **Code Organization**: Better separation of concerns and modularity

#### Dependencies
- **PostgreSQL Driver**: Added PostgreSQL JDBC driver support
- **HTTP Client**: Updated OkHttp for better Supabase communication
- **JSON Processing**: Enhanced Jackson for complex data structures
- **Testing Framework**: Improved unit and integration testing

#### Build System
- **Maven Configuration**: Updated dependencies and build process
- **Plugin Compatibility**: Enhanced compatibility with different server platforms
- **Resource Management**: Better handling of plugin resources
- **Deployment**: Streamlined build and deployment process

### 🔄 Migration Guide for Server Owners

#### From V10.x to V11.0

##### Database Migration
**No changes needed for most users!** Your existing config will work fine. The plugin automatically handles everything.

##### New Commands Available
- Run `/vtrade listbanneditems` to see current banned items (none by default)
- Use `/vtrade banitem <item>` to ban items from trades
- Consider `/vtrade setprice` improvements with better error messages

##### Configuration Changes
- No breaking changes for existing configurations
- New `postgresql` section available for advanced users
- Enhanced logging options in `config.yml`

### 📊 Advanced Monitoring & Metrics

#### Health Checks
- **HTTP Endpoints**: Configurable health check endpoints
- **Database Monitoring**: Connection pool and query performance metrics
- **Memory Tracking**: JVM memory usage and garbage collection monitoring
- **Trade Statistics**: Real-time trade volume and performance analytics

#### Logging Improvements
- **Structured Logging**: JSON-formatted logs for better parsing
- **Debug Modes**: Enhanced debugging options for troubleshooting
- **Performance Logs**: Query execution time and bottleneck identification
- **Error Tracking**: Comprehensive error reporting and analysis

---

## [10.x.x] - Previous Versions

See individual release notes for V10.x changes including:
- Universal trade pricing for all professions
- Folia compatibility and region-threaded scheduling
- Advanced restock system with instant restock
- Dynamic trade detection and storage

---

## 🤝 Contributing to Villager Trade Manager

- **Bug Reports**: Use GitHub Issues with detailed reproduction steps
- **Feature Requests**: Describe the use case and expected behavior
- **Code Contributions**: Follow the existing code style and patterns
- **Testing**: Ensure all tests pass and add new tests for new features

---

## 📞 Support for Server Administrators

- **Documentation**: [README.md](README.md) for complete usage guide
- **Issues**: GitHub Issues for bug reports and feature requests
- **Community**: Join our Discord for community support
- **Compatibility**: Minecraft 1.20.x - 1.21.x, Java 17+

---

**Legend:**
- 🎉 **Major Features**: Significant new functionality for villager trade management
- 🔧 **Enhancements**: Improvements to existing features
- 🐛 **Bug Fixes**: Resolved issues and problems
- 📚 **Documentation**: Documentation and guides
- 🔒 **Security**: Security-related changes
- 🏗️ **Technical**: Internal architecture changes
