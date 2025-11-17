package com.alan.VillagerTradeManager.database;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;


public class SupabaseDatabaseProvider implements DatabaseProvider {

    private final SupabaseClient supabaseClient;
    private final String connectionString;
    private final ObjectMapper objectMapper;
    private boolean connected = false;

    public SupabaseDatabaseProvider(DatabaseConfig.SupabaseConfig config) {
        this.supabaseClient = new SupabaseClient(
            config.getUrl(),
            config.getApiKey(),
            config.getServiceKey(),
            config.getSchema()
        );
        this.connectionString = config.getUrl();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public DatabaseType getType() {
        return DatabaseType.SUPABASE;
    }

    @Override
    public CompletableFuture<Connection> getConnection() {
        
        
        return CompletableFuture.completedFuture(new SupabaseConnection(this));
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    @Override
    public void close() {
        supabaseClient.close();
        connected = false;
    }

    @Override
    public String getConnectionString() {
        return connectionString;
    }

    @Override
    public CompletableFuture<Boolean> testConnection() {
        
        return supabaseClient.select("settings", null)
                .thenApply(response -> {
                    boolean success = response.isSuccessful();
                    connected = success; 
                    return success;
                })
                .exceptionally(throwable -> {
                    
                    connected = false;
                    return false;
                });
    }

    @Override
    public DatabaseCapabilities getCapabilities() {
        return DatabaseCapabilities.supabase();
    }

    
    public CompletableFuture<SupabaseResultSet> executeQuery(String table, Map<String, Object> filters) {
        return supabaseClient.select(table, filters)
                .thenApply(response -> {
                    if (!response.isSuccessful()) {
                        throw new RuntimeException(new QueryException("Query failed with status: " + response.getStatusCode(),
                            DatabaseType.SUPABASE, "executeQuery"));
                    }
                    try {
                        JsonNode jsonNode = objectMapper.readTree(response.getBody());
                        return new SupabaseResultSet(jsonNode);
                    } catch (Exception e) {
                        throw new RuntimeException(new QueryException("Failed to parse response", DatabaseType.SUPABASE, "executeQuery", e));
                    }
                });
    }

    
    public CompletableFuture<Integer> executeInsert(String table, Map<String, Object> data) {
        return supabaseClient.insert(table, data)
                .thenApply(response -> {
                    if (!response.isSuccessful()) {
                        throw new RuntimeException(new QueryException("Insert failed with status: " + response.getStatusCode(),
                            DatabaseType.SUPABASE, "executeInsert"));
                    }
                    return 1; 
                });
    }

    
    public CompletableFuture<Integer> executeUpdate(String table, Map<String, Object> data, Map<String, Object> filters) {
        return supabaseClient.update(table, data, filters)
                .thenApply(response -> {
                    if (!response.isSuccessful()) {
                        throw new RuntimeException(new QueryException("Update failed with status: " + response.getStatusCode(),
                            DatabaseType.SUPABASE, "executeUpdate"));
                    }
                    try {
                        JsonNode jsonNode = objectMapper.readTree(response.getBody());
                        return jsonNode.size(); 
                    } catch (Exception e) {
                        return 1; 
                    }
                });
    }

    
    public CompletableFuture<Integer> executeDelete(String table, Map<String, Object> filters) {
        return supabaseClient.delete(table, filters)
                .thenApply(response -> {
                    if (!response.isSuccessful()) {
                        throw new RuntimeException(new QueryException("Delete failed with status: " + response.getStatusCode(),
                            DatabaseType.SUPABASE, "executeDelete"));
                    }
                    return 1; 
                });
    }

    
    private static class SupabaseConnection implements Connection {
        private final SupabaseDatabaseProvider provider;

        public SupabaseConnection(SupabaseDatabaseProvider provider) {
            this.provider = provider;
        }

        
        @Override
        public java.sql.Statement createStatement() {
            throw new UnsupportedOperationException("Supabase doesn't support JDBC Statement");
        }

        @Override
        public java.sql.PreparedStatement prepareStatement(String sql) {
            throw new UnsupportedOperationException("Supabase doesn't support JDBC PreparedStatement");
        }

        @Override
        public void close() {
            provider.close();
        }

        @Override
        public boolean isClosed() {
            return !provider.isConnected();
        }

        
        @Override public boolean isValid(int timeout) { return provider.isConnected(); }
        @Override public void setAutoCommit(boolean autoCommit) {}
        @Override public boolean getAutoCommit() { return true; }
        @Override public void commit() {}
        @Override public void rollback() {}
        @Override public java.sql.Savepoint setSavepoint() { return null; }
        @Override public java.sql.Savepoint setSavepoint(String name) { return null; }
        @Override public void rollback(java.sql.Savepoint savepoint) {}
        @Override public void releaseSavepoint(java.sql.Savepoint savepoint) {}
        @Override public java.sql.CallableStatement prepareCall(String sql) { return null; }
        @Override public java.sql.CallableStatement prepareCall(String sql, int resultSetType, int resultSetConcurrency) { return null; }
        @Override public java.sql.CallableStatement prepareCall(String sql, int resultSetType, int resultSetConcurrency, int resultSetHoldability) { return null; }
        @Override public java.sql.PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency) { return null; }
        @Override public java.sql.PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency, int resultSetHoldability) { return null; }
        @Override public String nativeSQL(String sql) { return sql; }
        @Override public void setReadOnly(boolean readOnly) {}
        @Override public boolean isReadOnly() { return false; }
        @Override public void setCatalog(String catalog) {}
        @Override public String getCatalog() { return null; }
        @Override public void setTransactionIsolation(int level) {}
        @Override public int getTransactionIsolation() { return TRANSACTION_NONE; }
        @Override public java.sql.SQLWarning getWarnings() { return null; }
        @Override public void clearWarnings() {}
        @Override public java.sql.Statement createStatement(int resultSetType, int resultSetConcurrency) { return null; }
        @Override public java.sql.Statement createStatement(int resultSetType, int resultSetConcurrency, int resultSetHoldability) { return null; }
        @Override public java.sql.PreparedStatement prepareStatement(String sql, int autoGeneratedKeys) { return null; }
        @Override public java.sql.PreparedStatement prepareStatement(String sql, int[] columnIndexes) { return null; }
        @Override public java.sql.PreparedStatement prepareStatement(String sql, String[] columnNames) { return null; }
        @Override public java.sql.Clob createClob() { return null; }
        @Override public java.sql.Blob createBlob() { return null; }
        @Override public java.sql.NClob createNClob() { return null; }
        @Override public java.sql.SQLXML createSQLXML() { return null; }
        @Override public boolean isWrapperFor(Class<?> iface) { return false; }
        @Override public <T> T unwrap(Class<T> iface) { return null; }
        @Override public java.sql.DatabaseMetaData getMetaData() { return null; }
        @Override public void setSchema(String schema) {}
        @Override public String getSchema() { return null; }
        @Override public void abort(java.util.concurrent.Executor executor) {}
        @Override public void setNetworkTimeout(java.util.concurrent.Executor executor, int milliseconds) {}
        @Override public int getNetworkTimeout() { return 0; }
        @Override public void setClientInfo(String name, String value) {}
        @Override public void setClientInfo(java.util.Properties properties) {}
        @Override public String getClientInfo(String name) { return null; }
        @Override public java.util.Properties getClientInfo() { return null; }
        @Override public int getHoldability() { return ResultSet.HOLD_CURSORS_OVER_COMMIT; }
        @Override public void setHoldability(int holdability) {}
        @Override public void setTypeMap(java.util.Map<String, Class<?>> map) {}
        @Override public java.util.Map<String, Class<?>> getTypeMap() { return null; }
        @Override public java.sql.Array createArrayOf(String typeName, Object[] elements) { return null; }
        @Override public java.sql.Struct createStruct(String typeName, Object[] attributes) { return null; }
    }

    
    public static class SupabaseResultSet {
        private final JsonNode data;
        private int currentIndex = -1;

        public SupabaseResultSet(JsonNode data) {
            this.data = data;
        }

        public boolean next() {
            currentIndex++;
            return currentIndex < data.size();
        }

        public String getString(String columnLabel) {
            if (currentIndex >= 0 && currentIndex < data.size()) {
                JsonNode row = data.get(currentIndex);
                JsonNode value = row.get(columnLabel);
                return value != null ? value.asText() : null;
            }
            return null;
        }

        public int getInt(String columnLabel) {
            if (currentIndex >= 0 && currentIndex < data.size()) {
                JsonNode row = data.get(currentIndex);
                JsonNode value = row.get(columnLabel);
                return value != null ? value.asInt() : 0;
            }
            return 0;
        }

        public long getLong(String columnLabel) {
            if (currentIndex >= 0 && currentIndex < data.size()) {
                JsonNode row = data.get(currentIndex);
                JsonNode value = row.get(columnLabel);
                return value != null ? value.asLong() : 0L;
            }
            return 0L;
        }

        public int size() {
            return data.size();
        }
    }
}

