
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;

public class CashFlowHttpServer {

    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {

        HttpServer server = HttpServer.create(
            new InetSocketAddress(PORT), 0
        );

        server.createContext("/api/health", exchange -> {
            sendJson(exchange, 200,
                "{\"status\":\"running\",\"message\":\"CashFlow API is active\"}");
        });

        server.createContext("/api/friends", exchange -> {
            handleDatabaseCheck(exchange);
        });

        server.createContext("/api/expenses", exchange -> {
            handleDatabaseCheck(exchange);
        });

        server.createContext("/api/balances", exchange -> {
            handleDatabaseCheck(exchange);
        });

        server.createContext("/api/settlements", exchange -> {
            handleDatabaseCheck(exchange);
        });

        server.setExecutor(null);
        server.start();

        System.out.println("================================");
        System.out.println(" CASHFLOW MINIMIZER API SERVER");
        System.out.println("================================");
        System.out.println("Server running at http://localhost:" + PORT);
        System.out.println("Health: http://localhost:" + PORT + "/api/health");
    }

    private static void handleDatabaseCheck(HttpExchange exchange)
            throws IOException {

        try (Connection connection = DatabaseConnection.getConnection()) {
            sendJson(exchange, 501,
                "{\"error\":\"API endpoint not implemented yet. Database connection is available.\"}");

        } catch (SQLException e) {
            sendJson(exchange, 500,
                "{\"error\":\"Database connection failed. Check DB_PASSWORD and MySQL.\"}");
        }
    }

    private static void sendJson(
            HttpExchange exchange, int status, String response)
            throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=UTF-8"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin", "*"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Methods", "GET, POST, OPTIONS"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Headers", "Content-Type"
        );

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
