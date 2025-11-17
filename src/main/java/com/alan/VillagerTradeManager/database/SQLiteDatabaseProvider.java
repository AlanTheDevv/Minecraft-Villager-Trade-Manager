package com.alan.VillagerTradeManager.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.ReentrantLock;


public class SQLiteDatabaseProvider implements DatabaseProvider {

    
    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("SQLite JDBC driver not found", e);
        }
    }

    private final String databaseFile;
    private final String connectionString;
    
    private volatile Connection connection;
    private volatile boolean connected = false;
    
    private final ReentrantLock connectionLock = new ReentrantLock();

    public SQLiteDatabaseProvider(String databaseFile) {
        this.databaseFile = databaseFile;
        this.connectionString = "jdbc:sqlite:" + databaseFile;
    }

    @Override
    public DatabaseType getType() {
        return DatabaseType.SQLITE;
    }

    @Override
    public CompletableFuture<Connection> getConnection() {
        return CompletableFuture.supplyAsync(() -> {
            connectionLock.lock();
            try {
                
                Connection currentConnection = connection;
                if (currentConnection != null) {
                    try {
                        if (!currentConnection.isClosed() && currentConnection.isValid(5)) {
                            return currentConnection;
                        }
                    } catch (SQLException e) {
                        
                        connection = null;
                        connected = false;
                    }
                }

                
                try {
                    Connection newConnection = DriverManager.getConnection(connectionString);
                    
                    
                    try {
                        newConnection.setAutoCommit(true); 
                        
                        try (java.sql.Statement stmt = newConnection.createStatement()) {
                            stmt.execute("PRAGMA journal_mode=WAL;");
                            stmt.execute("PRAGMA synchronous=NORMAL;");
                            stmt.execute("PRAGMA cache_size=1000;");
                            stmt.execute("PRAGMA temp_store=memory;");
                        }
                    } catch (SQLException configEx) {
                        
                        java.util.logging.Logger.getLogger("VillagerTradeManager").warning(
                            "SQLite configuration warning: " + configEx.getMessage());
                    }

                    
                    connection = newConnection;
                    connected = true;
                    return newConnection;
                } catch (SQLException e) {
                    connected = false;
                    connection = null;
                    throw new RuntimeException(new ConnectionException("Failed to get SQLite connection", DatabaseType.SQLITE, "getConnection", e));
                }
            } finally {
                connectionLock.unlock();
            }
        });
    }

    @Override
    public boolean isConnected() {
        connectionLock.lock();
        try {
            
            Connection currentConnection = connection;
            if (currentConnection == null) {
                return false;
            }
            try {
                return !currentConnection.isClosed() && currentConnection.isValid(5);
            } catch (SQLException e) {
                connected = false;
                connection = null;
                return false;
            }
        } finally {
            connectionLock.unlock();
        }
    }

    @Override
    public void close() {
        connectionLock.lock();
        try {
            
            Connection currentConnection = connection;
            if (currentConnection != null) {
                try {
                    if (!currentConnection.isClosed()) {
                        currentConnection.close();
                    }
                } catch (SQLException e) {
                    
                    java.util.logging.Logger.getLogger("VillagerTradeManager").warning("Failed to close SQLite connection: " + e.getMessage());
                } finally {
                    
                    connection = null;
                    connected = false;
                }
            }
        } finally {
            connectionLock.unlock();
        }
    }

    @Override
    public String getConnectionString() {
        return connectionString;
    }

    @Override
    public CompletableFuture<Boolean> testConnection() {
        return getConnection().thenApply(conn -> {
            try {
                return !conn.isClosed();
            } catch (SQLException e) {
                return false;
            }
        }).exceptionally(throwable -> false);
    }

    @Override
    public DatabaseCapabilities getCapabilities() {
        return DatabaseCapabilities.sqlite();
    }

    
    public String getDatabaseFile() {
        return databaseFile;
    }

    
    public void initializeConnection() throws ConnectionException {
        connectionLock.lock();
        try {
            Connection currentConnection = connection;
            if (currentConnection == null) {
                try {
                    connection = DriverManager.getConnection(connectionString);
                    connected = true;
                } catch (SQLException e) {
                    connected = false;
                    connection = null;
                    throw new ConnectionException("Failed to initialize SQLite connection", DatabaseType.SQLITE, "initializeConnection", e);
                }
            } else {
                
                try {
                    if (currentConnection.isClosed()) {
                        try {
                            connection = DriverManager.getConnection(connectionString);
                            connected = true;
                        } catch (SQLException e) {
                            connected = false;
                            connection = null;
                            throw new ConnectionException("Failed to initialize SQLite connection", DatabaseType.SQLITE, "initializeConnection", e);
                        }
                    }
                } catch (SQLException e) {
                    
                    try {
                        connection = DriverManager.getConnection(connectionString);
                        connected = true;
                    } catch (SQLException e2) {
                        connected = false;
                        connection = null;
                        throw new ConnectionException("Failed to initialize SQLite connection", DatabaseType.SQLITE, "initializeConnection", e2);
                    }
                }
            }
        } finally {
            connectionLock.unlock();
        }
    }

    
    public Connection getRawConnection() throws ConnectionException {
        connectionLock.lock();
        try {
            if (connection == null || !isConnected()) {
                initializeConnection();
            }
            return connection;
        } finally {
            connectionLock.unlock();
        }
    }
}

