package com.sentinel;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;

public class PythonConnector {

    private static final String LOCAL_SERVER_URL = "http://127.0.0.1:8000";
    private static final String DEFAULT_SERVER_URL =
            "https://sentinel-analysis-api.onrender.com";


    // SYNCHRONOUS CONNECTION TEST

    public static String testConnection() {

        ensureServiceReady();

        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(endpoint("/java-test"))
                .GET()
                .build();

        try {

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            return response.body();

        } catch (IOException | InterruptedException e) {

            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            throw new RuntimeException(
                    "Could not connect to Genuine analysis engine.", e
            );
        }
    }

    public static void ensureServiceReady() {
        if (usesLocalService()) {
            PythonServiceManager.ensureRunning();
            return;
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(endpoint("/java-test"))
                .GET()
                .build();
        try {
            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Hosted Genuine service returned HTTP " + response.statusCode()
                );
            }
        } catch (IOException | InterruptedException error) {
            if (error instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException(
                    "Could not reach the hosted Genuine service. Check the service URL and try again.",
                    error
            );
        }
    }

    public static boolean usesLocalService() {
        return configuredBaseUrl().equals(LOCAL_SERVER_URL);
    }

    private static URI endpoint(String path) {
        return URI.create(configuredBaseUrl() + path);
    }

    private static String configuredBaseUrl() {
        String configured = System.getProperty("sentinel.apiBaseUrl");
        if (configured == null || configured.isBlank()) {
            configured = System.getenv("SENTINEL_API_BASE_URL");
        }
        if (configured == null || configured.isBlank()) {
            return DEFAULT_SERVER_URL;
        }
        String baseUrl = configured.trim();
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl;
    }


    // ASYNCHRONOUS CONNECTION TEST

    public static CompletableFuture<String> testConnectionAsync() {

        return CompletableFuture.supplyAsync(
                PythonConnector::testConnection
        );
    }


    // MESSAGE TRANSMISSION

    public static CompletableFuture<String> analyseMessageAsync(
            String sender,
            String message) {

        return CompletableFuture.supplyAsync(() -> {

            try {

                ensureServiceReady();

                HttpClient client = HttpClient.newHttpClient();

                String json = """
                        {
                            "sender": "%s",
                            "message": "%s"
                        }
                        """.formatted(
                        escapeJson(sender),
                        escapeJson(message)
                );

                HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                        .uri(endpoint("/analyse-message"))
                        .header("Content-Type", "application/json");
                addBetaAccessCode(requestBuilder);
                HttpRequest request = requestBuilder
                        .POST(HttpRequest.BodyPublishers.ofString(
                                json,
                                StandardCharsets.UTF_8
                        ))
                        .build();

                HttpResponse<String> response = client.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

                if (response.statusCode() < 200 ||
                        response.statusCode() >= 300) {

                    throw new RuntimeException(
                            "Python returned HTTP " + response.statusCode() + ": " + response.body()
                    );
                }

                return response.body();

            } catch (Exception e) {

                throw new RuntimeException(
                        "Message transmission failed: " + rootMessage(e), e
                );
            }
        });
    }

    public static CompletableFuture<String> compareIdentityAsync(
            String firstUsername, String firstPlatform, String firstHandle,
            String secondUsername, String secondPlatform, String secondHandle) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                ensureServiceReady();
                String json = """
                        {"first_username":"%s","first_platform":"%s","first_handle":"%s",
                         "second_username":"%s","second_platform":"%s","second_handle":"%s"}
                        """.formatted(escapeJson(firstUsername), escapeJson(firstPlatform),
                        escapeJson(firstHandle), escapeJson(secondUsername),
                        escapeJson(secondPlatform), escapeJson(secondHandle));
                HttpRequest.Builder builder = HttpRequest.newBuilder()
                        .uri(endpoint("/compare-identity"))
                        .header("Content-Type", "application/json");
                addBetaAccessCode(builder);
                HttpResponse<String> response = HttpClient.newHttpClient().send(
                        builder.POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8)).build(),
                        HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw new RuntimeException("Python returned HTTP " + response.statusCode() + ": " + response.body());
                }
                return response.body();
            } catch (Exception e) {
                throw new RuntimeException("Identity comparison failed: " + rootMessage(e), e);
            }
        });
    }


    // SCREENSHOT TRANSMISSION

    public static CompletableFuture<String> analyseScreenshotsAsync(
            List<BufferedImage> screenshots) {

        return CompletableFuture.supplyAsync(() -> {

            String boundary = "----GenuineBoundary" + UUID.randomUUID();

            try {

                ensureServiceReady();

                ByteArrayOutputStream output = new ByteArrayOutputStream();

                for (int i = 0; i < screenshots.size(); i++) {

                    BufferedImage screenshot = screenshots.get(i);

                    String filename = "screenshot-" + (i + 1) + ".png";

                    output.write((
                            "--" + boundary + "\r\n" +
                                    "Content-Disposition: form-data; name=\"files\"; filename=\"" +
                                    filename + "\"\r\n" +
                                    "Content-Type: image/png\r\n\r\n"
                    ).getBytes(StandardCharsets.UTF_8));

                    ImageIO.write(screenshot, "png", output);

                    output.write("\r\n".getBytes(StandardCharsets.UTF_8));
                }

                output.write((
                        "--" + boundary + "--\r\n"
                ).getBytes(StandardCharsets.UTF_8));

                HttpClient client = HttpClient.newHttpClient();

                HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                        .uri(endpoint("/analyse-screenshots"))
                        .header(
                                "Content-Type",
                                "multipart/form-data; boundary=" + boundary
                        );
                addBetaAccessCode(requestBuilder);
                HttpRequest request = requestBuilder
                        .POST(HttpRequest.BodyPublishers.ofByteArray(
                                output.toByteArray()
                        ))
                        .build();

                HttpResponse<String> response = client.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

                if (response.statusCode() < 200 ||
                        response.statusCode() >= 300) {

                    throw new RuntimeException(
                            "Python returned HTTP " + response.statusCode() + ": " + response.body()
                    );
                }

                return response.body();

            } catch (Exception e) {

                throw new RuntimeException(
                        "Screenshot transmission failed: " + rootMessage(e), e
                );
            }
        });
    }


    // JSON ESCAPING

    private static String escapeJson(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String rootMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    private static void addBetaAccessCode(HttpRequest.Builder requestBuilder) {
        String accessCode = BetaAccessCodeStore.getAccessCode();
        if (!accessCode.isBlank()) {
            requestBuilder.header("Authorization", "Bearer " + accessCode);
        }
    }

}
