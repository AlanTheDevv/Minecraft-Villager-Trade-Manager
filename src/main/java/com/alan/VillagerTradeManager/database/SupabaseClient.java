package com.alan.VillagerTradeManager.database;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.alan.VillagerTradeManager.exception.DatabaseException;
import okhttp3.*;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;


public class SupabaseClient {

    private final OkHttpClient httpClient;
    private final String baseUrl;
    private final String apiKey;
    private final String serviceKey;
    private final String schema;
    private final ObjectMapper objectMapper;

    public SupabaseClient(String baseUrl, String apiKey, String serviceKey, String schema) {
        this.baseUrl = baseUrl.replaceAll("/$", ""); 
        this.apiKey = apiKey;
        this.serviceKey = serviceKey;
        this.schema = schema;
        this.objectMapper = new ObjectMapper();

        
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .addInterceptor(new SupabaseAuthInterceptor(apiKey))
                .build();
    }

    
    public CompletableFuture<SupabaseResponse> select(String table, Map<String, Object> filters) {
        String url = buildUrl(table);
        if (filters != null && !filters.isEmpty()) {
            url += buildQueryString(filters);
        }

        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        return executeRequest(request);
    }

    
    public CompletableFuture<SupabaseResponse> insert(String table, Object data) {
        return executeMutation("POST", table, data);
    }

    
    public CompletableFuture<SupabaseResponse> update(String table, Object data, Map<String, Object> filters) {
        String url = buildUrl(table);
        if (filters != null && !filters.isEmpty()) {
            url += buildQueryString(filters);
        }

        return executeMutation("PATCH", url, data);
    }

    
    public CompletableFuture<SupabaseResponse> delete(String table, Map<String, Object> filters) {
        String url = buildUrl(table);
        if (filters != null && !filters.isEmpty()) {
            url += buildQueryString(filters);
        }

        Request request = new Request.Builder()
                .url(url)
                .delete()
                .build();

        return executeRequest(request);
    }

    
    private CompletableFuture<SupabaseResponse> executeMutation(String method, String tableOrUrl, Object data) {
        try {
            String jsonData = objectMapper.writeValueAsString(data);
            RequestBody body = RequestBody.create(jsonData, MediaType.parse("application/json"));

            Request.Builder builder = new Request.Builder();
            if (tableOrUrl.startsWith("http")) {
                builder.url(tableOrUrl);
            } else {
                builder.url(buildUrl(tableOrUrl));
            }

            Request request = builder
                    .method(method, body)
                    .build();

            return executeRequest(request);
        } catch (Exception e) {
            CompletableFuture<SupabaseResponse> future = new CompletableFuture<>();
            future.completeExceptionally(new DatabaseException("Failed to serialize request data", "executeMutation", e));
            return future;
        }
    }

    
    private CompletableFuture<SupabaseResponse> executeRequest(Request request) {
        return CompletableFuture.supplyAsync(() -> {
            try (Response response = httpClient.newCall(request).execute()) {
                String responseBody = response.body() != null ? response.body().string() : "";
                return new SupabaseResponse(response.code(), responseBody, response.headers());
            } catch (IOException e) {
                throw new RuntimeException(new DatabaseException("HTTP request failed", "executeRequest", e));
            }
        });
    }

    
    private String buildUrl(String table) {
        
        String urlBase = baseUrl;
        if (!baseUrl.contains("/rest/v1/")) {
            urlBase = baseUrl + "/rest/v1";
        }
        return String.format("%s/%s?select=*", urlBase, table);
    }

    
    private String buildQueryString(Map<String, Object> filters) {
        StringBuilder query = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, Object> entry : filters.entrySet()) {
            if (first) {
                query.append("&");
                first = false;
            } else {
                query.append("&");
            }
            query.append(entry.getKey()).append("=").append(entry.getValue());
        }
        return query.toString();
    }



    
    private static class SupabaseAuthInterceptor implements Interceptor {
        private final String apiKey;

        public SupabaseAuthInterceptor(String apiKey) {
            this.apiKey = apiKey;
        }

        @Override
        public Response intercept(Chain chain) throws IOException {
            Request request = chain.request().newBuilder()
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=representation")
                    .build();
            return chain.proceed(request);
        }
    }

    
    public static class SupabaseResponse {
        private final int statusCode;
        private final String body;
        private final Headers headers;

        public SupabaseResponse(int statusCode, String body, Headers headers) {
            this.statusCode = statusCode;
            this.body = body;
            this.headers = headers;
        }

        public int getStatusCode() { return statusCode; }
        public String getBody() { return body; }
        public Headers getHeaders() { return headers; }
        public boolean isSuccessful() { return statusCode >= 200 && statusCode < 300; }
    }

    
    public void close() {
        httpClient.dispatcher().executorService().shutdown();
        httpClient.connectionPool().evictAll();
    }
}

