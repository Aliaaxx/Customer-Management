package com.orderking.desktop.api;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.orderking.desktop.model.Customer;
import com.orderking.desktop.model.CustomerPage;
import com.orderking.desktop.model.CustomerSearch;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.Map;

public class CustomerApiClient {

    public static final String BASE_URL = "http://localhost:8080";
    public static final int DEFAULT_PAGE_SIZE = 20;

    private final HttpClient httpClient;
    private final Gson gson;

    public CustomerApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.gson = new Gson();
    }

    public CustomerPage fetchPage(int page, int size, CustomerSearch search) throws IOException, InterruptedException {
        String url = buildListUrl(page, size, search);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .timeout(Duration.ofSeconds(10))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        ensureSuccess(response);

        CustomerPage result = gson.fromJson(response.body(), CustomerPage.class);
        if (result.getContent() == null) {
            result.setContent(Collections.emptyList());
        }
        return result;
    }

    public Customer create(Customer customer) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/customers"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(toPayload(customer))))
                .timeout(Duration.ofSeconds(10))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        ensureSuccess(response);
        return gson.fromJson(response.body(), Customer.class);
    }

    public Customer update(long id, Customer customer) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/customers/" + id))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(toPayload(customer))))
                .timeout(Duration.ofSeconds(10))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        ensureSuccess(response);
        return gson.fromJson(response.body(), Customer.class);
    }

    public void delete(long id) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/customers/" + id))
                .DELETE()
                .timeout(Duration.ofSeconds(10))
                .build();

        HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() == 404) {
            throw new ApiException(404, "Customer not found.");
        }
        if (response.statusCode() >= 400) {
            throw new ApiException(response.statusCode(), "Delete failed (HTTP " + response.statusCode() + ").");
        }
    }

    public static boolean isUnreachable(Throwable error) {
        Throwable cause = error;
        while (cause != null) {
            if (cause instanceof ConnectException) {
                return true;
            }
            String message = cause.getMessage();
            if (message != null && (message.contains("Connection refused")
                    || message.contains("connect timed out"))) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private Map<String, String> toPayload(Customer customer) {
        return Map.of(
                "name", nullToEmpty(customer.getName()),
                "email", nullToEmpty(customer.getEmail()),
                "phone", customer.getPhone() != null ? customer.getPhone() : ""
        );
    }

    private static String nullToEmpty(String value) {
        return value != null ? value : "";
    }

    private String buildListUrl(int page, int size, CustomerSearch search) {
        StringBuilder url = new StringBuilder(BASE_URL)
                .append("/customers?page=").append(page)
                .append("&size=").append(size)
                .append("&sort=id,asc");
        if (search != null && !search.isEmpty()) {
            appendQueryParam(url, "search", search.getSearch());
            appendQueryParam(url, "name", search.getName());
            appendQueryParam(url, "email", search.getEmail());
            appendQueryParam(url, "phone", search.getPhone());
        }
        return url.toString();
    }

    private static void appendQueryParam(StringBuilder url, String name, String value) {
        if (value != null && !value.isBlank()) {
            url.append("&")
                    .append(name)
                    .append("=")
                    .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
        }
    }

    private void ensureSuccess(HttpResponse<String> response) {
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return;
        }
        String message = extractMessage(response.body());
        if (message == null) {
            message = "Request failed (HTTP " + status + ").";
        }
        throw new ApiException(status, message);
    }

    private String extractMessage(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
            StringBuilder message = new StringBuilder();
            if (json.has("message") && !json.get("message").isJsonNull()) {
                message.append(json.get("message").getAsString());
            }
            if (json.has("errors") && json.get("errors").isJsonObject()) {
                json.getAsJsonObject("errors").entrySet().forEach(entry ->
                        message.append(message.length() > 0 ? "\n" : "")
                                .append(capitalizeField(entry.getKey()))
                                .append(": ")
                                .append(entry.getValue().getAsString()));
            }
            return message.length() > 0 ? message.toString() : null;
        } catch (RuntimeException ignored) {
            // not JSON
        }
        return null;
    }

    private static String capitalizeField(String field) {
        if (field == null || field.isEmpty()) {
            return field;
        }
        return Character.toUpperCase(field.charAt(0)) + field.substring(1);
    }

    public static class ApiException extends RuntimeException {
        private final int statusCode;

        public ApiException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }

        public int getStatusCode() {
            return statusCode;
        }
    }
}
