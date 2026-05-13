package tr.com.havelsan.gytmap;

import com.google.protobuf.Message;
import com.google.protobuf.util.JsonFormat;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

public final class WebConsoleServer {
    private final MapEventBus eventBus;
    private final HttpServer server;

    public WebConsoleServer(int port, MapEventBus eventBus) throws IOException {
        this.eventBus = eventBus;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.setExecutor(Executors.newFixedThreadPool(8));
        registerContexts();
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    private void registerContexts() {
        server.createContext("/", this::handleIndex);
        server.createContext("/assets/styles.css", exchange -> serveStatic(exchange, "/static/styles.css", "text/css; charset=utf-8"));
        server.createContext("/assets/app.js", exchange -> serveStatic(exchange, "/static/app.js", "application/javascript; charset=utf-8"));
        server.createContext("/api/status", this::handleStatus);
        server.createContext("/api/publish/node-position", exchange -> handleProtoPublish(
            exchange,
            NodeGeoPosition::newBuilder,
            builder -> eventBus.publishNodePosition(builder.build()),
            "NodeGeoPosition"
        ));
        server.createContext("/api/publish/node-remove", exchange -> handleProtoPublish(
            exchange,
            NodeGeoPosition::newBuilder,
            builder -> eventBus.publishNodeRemove(builder.build()),
            "NodeRemove"
        ));
        server.createContext("/api/publish/plan", exchange -> handleProtoPublish(
            exchange,
            Plan::newBuilder,
            builder -> eventBus.publishPlan(builder.build()),
            "Plan"
        ));
        server.createContext("/api/publish/position", exchange -> handleProtoPublish(
            exchange,
            Position::newBuilder,
            builder -> eventBus.publishPosition(builder.build()),
            "Position"
        ));
    }

    private void handleIndex(HttpExchange exchange) throws IOException {
        if (!"/".equals(exchange.getRequestURI().getPath())) {
            sendJson(exchange, 404, "{\"status\":\"error\",\"message\":\"Not found.\"}");
            return;
        }

        serveStatic(exchange, "/static/index.html", "text/html; charset=utf-8");
    }

    private void handleStatus(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange, "GET");
            return;
        }

        Map<String, Integer> counts = eventBus.snapshotSubscriberCounts();
        String json = String.format(
            "{\"nodePositionUpdate\":%d,\"nodeRemove\":%d,\"planUpdate\":%d}",
            counts.get("nodePositionUpdate"),
            counts.get("nodeRemove"),
            counts.get("planUpdate")
        );
        sendJson(exchange, 200, json);
    }

    private void serveStatic(HttpExchange exchange, String resourcePath, String contentType) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange, "GET");
            return;
        }

        byte[] body = loadResource(resourcePath);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    private byte[] loadResource(String resourcePath) throws IOException {
        try (InputStream inputStream = WebConsoleServer.class.getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                throw new IOException("Resource not found: " + resourcePath);
            }
            return inputStream.readAllBytes();
        }
    }

    private <T extends Message.Builder> void handleProtoPublish(
        HttpExchange exchange,
        Supplier<T> builderSupplier,
        BuilderConsumer<T> builderConsumer,
        String messageType
    ) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange, "POST");
            return;
        }

        try {
            String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (requestBody.isBlank()) {
                sendJson(exchange, 400, "{\"status\":\"error\",\"message\":\"Request body is empty.\"}");
                return;
            }

            T builder = builderSupplier.get();
            JsonFormat.parser().ignoringUnknownFields().merge(requestBody, builder);
            builderConsumer.accept(builder);
            sendJson(exchange, 200, "{\"status\":\"ok\",\"message\":\"" + escapeJson(messageType) + " published.\"}");
        } catch (Exception exception) {
            sendJson(
                exchange,
                400,
                "{\"status\":\"error\",\"message\":\"" + escapeJson(exception.getMessage()) + "\"}"
            );
        }
    }

    private void sendMethodNotAllowed(HttpExchange exchange, String expectedMethod) throws IOException {
        Headers headers = exchange.getResponseHeaders();
        headers.set("Allow", expectedMethod);
        sendJson(exchange, 405, "{\"status\":\"error\",\"message\":\"Method not allowed.\"}");
    }

    private void sendJson(HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "Unknown error.";
        }

        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\r", " ")
            .replace("\n", " ");
    }

    @FunctionalInterface
    private interface BuilderConsumer<T extends Message.Builder> {
        void accept(T builder);
    }
}