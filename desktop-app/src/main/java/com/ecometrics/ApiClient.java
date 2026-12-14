package com.ecometrics;

import com.ecometrics.Models.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ApiClient {
    private static final String BASE_URL = "http://localhost:4000/api";
    private final HttpClient http;
    private final ObjectMapper mapper;

    public ApiClient() {
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.mapper = new ObjectMapper();
    }

    public CompletableFuture<CalcResult> calculate(CalcRequest req) {
        return post("/calculate", req, CalcResult.class);
    }

    public CompletableFuture<FootprintRecord> saveFootprint(SaveFootprintRequest req) {
        return post("/footprints", req, FootprintRecord.class);
    }

    public CompletableFuture<List<FootprintRecord>> listFootprints() {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/footprints"))
                .GET()
                .build();
        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> parse(res, new TypeReference<>() {}));
    }

    public CompletableFuture<Void> deleteFootprint(String id) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/footprints/" + id))
                .DELETE()
                .build();
        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(res -> {
                    if (res.statusCode() >= 400) {
                        throw new RuntimeException("Delete failed: " + res.body());
                    }
                });
    }

    public CompletableFuture<CommunityStats> getStats() {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/stats"))
                .GET()
                .build();
        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> parse(res, new TypeReference<>() {}));
    }
    public CompletableFuture<Benchmarks> getBenchmarks() {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/benchmarks"))
                .GET()
                .build();
        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> parse(res, new TypeReference<>() {}));
    }
    private <T> CompletableFuture<T> post(String path, Object body, Class<T> responseType) {
        try {
            String json = mapper.writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + path))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            return http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply(res -> {
                        if (res.statusCode() >= 400) {
                            throw new RuntimeException("API Error (" + res.statusCode() + "): " + res.body());
                        }
                        try {
                            return mapper.readValue(res.body(), responseType);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    private <T> T parse(HttpResponse<String> res, TypeReference<T> type) {
        if (res.statusCode() >= 400) {
            throw new RuntimeException("API Error (" + res.statusCode() + "): " + res.body());
        }
        try {
            return mapper.readValue(res.body(), type);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}