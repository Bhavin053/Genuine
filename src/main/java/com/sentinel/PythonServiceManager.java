package com.sentinel;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Starts and owns the local Python analysis service for this desktop session. */
public final class PythonServiceManager {

    private static final String HEALTH_URL = "http://127.0.0.1:8000/java-test";
    private static final Duration REQUEST_TIMEOUT = Duration.ofMillis(700);
    private static final long STARTUP_TIMEOUT_MILLIS = 20_000;

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(REQUEST_TIMEOUT)
            .build();

    private static Process managedProcess;

    private PythonServiceManager() {
    }

    public static synchronized void ensureRunning() {
        if (isHealthy()) {
            return;
        }

        Path projectRoot = findProjectRoot();
        if (projectRoot == null) {
            throw new IllegalStateException(
                    "Could not locate the Sentinel project files needed to start the Python service."
            );
        }

        Path engineDirectory = projectRoot.resolve("src/main/java/com/sentinel/AIEngine");
        Path serverScript = engineDirectory.resolve("server.py");
        if (!Files.isRegularFile(serverScript)) {
            throw new IllegalStateException("Sentinel's Python service file is missing: " + serverScript);
        }

        Path python = findVirtualEnvironmentPython(projectRoot);
        List<String> command = new ArrayList<>();
        if (python != null) {
            command.add(python.toString());
        } else {
            command.add(isWindows() ? "python" : "python3");
        }
        command.add(serverScript.toString());

        Path logFile = Path.of(System.getProperty("java.io.tmpdir"), "sentinel-python-service.log");
        try {
            ProcessBuilder builder = new ProcessBuilder(command)
                    .directory(engineDirectory.toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.appendTo(logFile.toFile()));
            managedProcess = builder.start();
        } catch (IOException error) {
            throw new IllegalStateException(
                    "Could not start Python. Check that Python is installed and the project virtual environment exists.",
                    error
            );
        }

        long deadline = System.currentTimeMillis() + STARTUP_TIMEOUT_MILLIS;
        while (System.currentTimeMillis() < deadline) {
            if (isHealthy()) {
                return;
            }
            if (!managedProcess.isAlive()) {
                throw startupFailure(logFile);
            }
            try {
                Thread.sleep(250);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while starting the Python service.", error);
            }
        }

        managedProcess.destroy();
        throw startupFailure(logFile);
    }

    public static synchronized void stop() {
        if (managedProcess != null && managedProcess.isAlive()) {
            managedProcess.destroy();
        }
        managedProcess = null;
    }

    private static boolean isHealthy() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(HEALTH_URL))
                    .timeout(REQUEST_TIMEOUT)
                    .GET()
                    .build();
            HttpResponse<String> response = HTTP.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );
            return response.statusCode() == 200
                    && response.body().contains("Sentinel Python analysis engine is running");
        } catch (IOException error) {
            return false;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static Path findProjectRoot() {
        List<Path> startingPoints = new ArrayList<>();
        startingPoints.add(Path.of(System.getProperty("user.dir")));
        try {
            startingPoints.add(Path.of(PythonServiceManager.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI()));
        } catch (Exception ignored) {
            // The working directory remains the normal IntelliJ launch location.
        }

        for (Path start : startingPoints) {
            Path current = Files.isDirectory(start) ? start : start.getParent();
            while (current != null) {
                if (Files.isRegularFile(current.resolve(
                        "src/main/java/com/sentinel/AIEngine/server.py"))) {
                    return current;
                }
                current = current.getParent();
            }
        }
        return null;
    }

    private static Path findVirtualEnvironmentPython(Path projectRoot) {
        Path candidate = isWindows()
                ? projectRoot.resolve("venv/Scripts/python.exe")
                : projectRoot.resolve("venv/bin/python");
        return Files.isRegularFile(candidate) ? candidate : null;
    }

    private static IllegalStateException startupFailure(Path logFile) {
        String details = "";
        try {
            String log = Files.readString(logFile).trim();
            if (!log.isEmpty()) {
                details = "\n\nPython service output:\n" + log.substring(Math.max(0, log.length() - 2500));
            }
        } catch (IOException ignored) {
            // Keep the startup message useful even if no log was produced.
        }
        return new IllegalStateException(
                "Sentinel could not start its Python analysis service. Check its dependencies and Python installation." + details
        );
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}
