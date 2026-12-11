

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CashFlowApi {

    private static final int PORT = 8080;
    private static final FriendDAO friendDAO = new FriendDAO();
    private static final ExpenseDAO expenseDAO = new ExpenseDAO();

    static class Person {
        String name;
        BigDecimal balance;

        Person(String name, BigDecimal balance) {
            this.name = name;
            this.balance = balance;
        }
    }

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(
            new InetSocketAddress(PORT), 0
        );

        server.createContext("/api/friends", CashFlowApi::friends);
        server.createContext("/api/expenses", CashFlowApi::expenses);
        server.createContext("/api/balances", CashFlowApi::balances);
        server.createContext("/api/settlements", CashFlowApi::settlements);
        server.createContext("/", CashFlowApi::website);

        server.start();

        System.out.println("CashFlow Minimizer API started.");
        System.out.println("Open http://localhost:8080");
        System.out.println("Keep this terminal running.");
    }

    // ---------------- FRIENDS ----------------

    private static void friends(HttpExchange ex) throws IOException {
        try {
            if ("GET".equalsIgnoreCase(ex.getRequestMethod())) {
                List<Map<String, Object>> result = new ArrayList<>();

                String sql =
                    "SELECT friend_id, name FROM friends ORDER BY friend_id";

                try (Connection con = DatabaseConnection.getConnection();
                     PreparedStatement ps = con.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {
                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("friendId", rs.getInt("friend_id"));
                        item.put("name", rs.getString("name"));
                        result.add(item);
                    }
                }

                sendJson(ex, 200, jsonArray(result));
                return;
            }

            if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
                String name = getString(readBody(ex), "name");

                if (name == null || name.isBlank()) {
                    throw new IllegalArgumentException("Friend name is required.");
                }

                String sql = "INSERT INTO friends(name) VALUES(?)";

                try (Connection con = DatabaseConnection.getConnection();
                     PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, name.trim());
                    ps.executeUpdate();
                }

                sendJson(ex, 201, "{\"message\":\"Friend added successfully\"}");
                return;
            }

            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");

        } catch (Exception e) {
            handleError(ex, e);
        }
    }

    // ---------------- EXPENSES ----------------

    private static void expenses(HttpExchange ex) throws IOException {
        try {
            if ("GET".equalsIgnoreCase(ex.getRequestMethod())) {
                List<String> items = new ArrayList<>();

                String sql =
                    "SELECT e.expense_id, e.description, e.amount, " +
                    "f.name AS payer, e.created_at, " +
                    "GROUP_CONCAT(p.name ORDER BY p.name SEPARATOR ', ') AS participants " +
                    "FROM expenses e " +
                    "JOIN friends f ON e.paid_by = f.friend_id " +
                    "LEFT JOIN expense_participants ep ON e.expense_id = ep.expense_id " +
                    "LEFT JOIN friends p ON ep.friend_id = p.friend_id " +
                    "GROUP BY e.expense_id, e.description, e.amount, f.name, e.created_at " +
                    "ORDER BY e.expense_id DESC";

                try (Connection con = DatabaseConnection.getConnection();
                     PreparedStatement ps = con.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {
                        String item =
                            "{\"expenseId\":" + rs.getInt("expense_id") +
                            ",\"description\":" + quote(rs.getString("description")) +
                            ",\"amount\":" + rs.getBigDecimal("amount").toPlainString() +
                            ",\"payer\":" + quote(rs.getString("payer")) +
                            ",\"participants\":" + quote(rs.getString("participants")) +
                            ",\"createdAt\":" + quote(String.valueOf(rs.getTimestamp("created_at"))) +
                            "}";

                        items.add(item);
                    }
                }

                sendJson(ex, 200, "[" + String.join(",", items) + "]");
                return;
            }

            if ("POST".equalsIgnoreCase(ex.getRequestMethod())) {
                String body = readBody(ex);

                String description = getString(body, "description");
                BigDecimal amount = new BigDecimal(getNumber(body, "amount"));
                int payerId = Integer.parseInt(getNumber(body, "paidBy"));

                String splitType = getString(body, "splitType");

                if (splitType == null || splitType.equalsIgnoreCase("equal")) {

                    List<Integer> participantIds =
                        getIntArray(body, "participantIds");

                    if (participantIds.isEmpty()) {
                        throw new IllegalArgumentException(
                            "Select at least one participant."
                        );
                    }

                    Set<Integer> uniqueIds = new HashSet<>(participantIds);

                    if (uniqueIds.size() != participantIds.size()) {
                        throw new IllegalArgumentException(
                            "Duplicate participants are not allowed."
                        );
                    }

                    String payerName = findFriendName(payerId);
                    List<String> participantNames = new ArrayList<>();

                    for (int id : participantIds) {
                        participantNames.add(findFriendName(id));
                    }

                    expenseDAO.addExpense(
                        description,
                        payerName,
                        amount,
                        participantNames
                    );

                } else if (splitType.equalsIgnoreCase("custom")) {

                    Map<Integer, BigDecimal> shares =
                        getParticipantShares(body);

                    expenseDAO.addCustomExpense(
                        description,
                        payerId,
                        amount,
                        shares
                    );

                } else {
                    throw new IllegalArgumentException(
                        "Invalid split type. Choose equal or custom."
                    );
                }

                sendJson(ex, 201, "{\"message\":\"Expense added successfully\"}");
                return;
            }

            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");

        } catch (Exception e) {
            handleError(ex, e);
        }
    }

    private static String findFriendName(int id) throws SQLException {
        String sql = "SELECT name FROM friends WHERE friend_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("name");
                }
            }
        }

        throw new IllegalArgumentException("Friend ID not found: " + id);
    }

    // ---------------- BALANCES ----------------

    private static void balances(HttpExchange ex) throws IOException {
        try {
            if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
                sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }

            List<String> items = new ArrayList<>();

            String sql =
                "SELECT f.name, " +
                "COALESCE(p.total_paid, 0) - COALESCE(s.total_share, 0) AS balance " +
                "FROM friends f " +
                "LEFT JOIN (SELECT paid_by, SUM(amount) AS total_paid " +
                "FROM expenses GROUP BY paid_by) p ON f.friend_id = p.paid_by " +
                "LEFT JOIN (SELECT friend_id, SUM(share_amount) AS total_share " +
                "FROM expense_participants GROUP BY friend_id) s ON f.friend_id = s.friend_id " +
                "ORDER BY f.friend_id";

            try (Connection con = DatabaseConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    items.add(
                        "{\"name\":" + quote(rs.getString("name")) +
                        ",\"balance\":" + rs.getBigDecimal("balance").toPlainString() +
                        "}"
                    );
                }
            }

            sendJson(ex, 200, "[" + String.join(",", items) + "]");

        } catch (Exception e) {
            handleError(ex, e);
        }
    }

    // ---------------- SETTLEMENTS ----------------

    private static void settlements(HttpExchange ex) throws IOException {
        try {
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
                sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }

            List<Person> debtors = new ArrayList<>();
            List<Person> creditors = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;

            String sql =
                "SELECT f.name, " +
                "COALESCE(p.total_paid, 0) - COALESCE(s.total_share, 0) AS balance " +
                "FROM friends f " +
                "LEFT JOIN (SELECT paid_by, SUM(amount) AS total_paid " +
                "FROM expenses GROUP BY paid_by) p ON f.friend_id = p.paid_by " +
                "LEFT JOIN (SELECT friend_id, SUM(share_amount) AS total_share " +
                "FROM expense_participants GROUP BY friend_id) s ON f.friend_id = s.friend_id " +
                "ORDER BY f.friend_id";

            try (Connection con = DatabaseConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    BigDecimal balance = rs.getBigDecimal("balance")
                        .setScale(2, RoundingMode.HALF_UP);

                    total = total.add(balance);

                    if (balance.signum() < 0) {
                        debtors.add(new Person(
                            rs.getString("name"), balance.negate()
                        ));
                    } else if (balance.signum() > 0) {
                        creditors.add(new Person(
                            rs.getString("name"), balance
                        ));
                    }
                }
            }

            if (total.compareTo(BigDecimal.ZERO) != 0) {
                throw new SQLException(
                    "Balances do not match. Check expense records."
                );
            }

            debtors.sort((a, b) -> b.balance.compareTo(a.balance));
            creditors.sort((a, b) -> b.balance.compareTo(a.balance));

            List<String> result = new ArrayList<>();
            int d = 0;
            int c = 0;

            while (d < debtors.size() && c < creditors.size()) {
                Person debtor = debtors.get(d);
                Person creditor = creditors.get(c);

                BigDecimal payment = debtor.balance.min(creditor.balance);

                result.add(
                    "{\"from\":" + quote(debtor.name) +
                    ",\"to\":" + quote(creditor.name) +
                    ",\"amount\":" + payment.toPlainString() +
                    "}"
                );

                debtor.balance = debtor.balance.subtract(payment);
                creditor.balance = creditor.balance.subtract(payment);

                if (debtor.balance.signum() == 0) d++;
                if (creditor.balance.signum() == 0) c++;
            }

            sendJson(ex, 200, "[" + String.join(",", result) + "]");

        } catch (Exception e) {
            handleError(ex, e);
        }
    }

    // ---------------- WEBSITE FILES ----------------

    private static void website(HttpExchange ex) throws IOException {
        try {
            String requested = ex.getRequestURI().getPath();

            if (requested == null || requested.equals("/")) {
                requested = "/index.html";
            }

            Path root = Path.of("web").toAbsolutePath().normalize();
            Path file = root.resolve(requested.substring(1)).normalize();

            if (!file.startsWith(root) ||
                !Files.exists(file) ||
                Files.isDirectory(file)) {
                sendText(ex, 404, "File not found");
                return;
            }

            String type = "text/plain; charset=UTF-8";
            String name = file.getFileName().toString();

            if (name.endsWith(".html")) type = "text/html; charset=UTF-8";
            else if (name.endsWith(".css")) type = "text/css; charset=UTF-8";
            else if (name.endsWith(".js")) type = "application/javascript; charset=UTF-8";

            byte[] bytes = Files.readAllBytes(file);

            ex.getResponseHeaders().set("Content-Type", type);
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();

        } catch (Exception e) {
            handleError(ex, e);
        }
    }

    // ---------------- JSON HELPERS ----------------

    private static String readBody(HttpExchange ex) throws IOException {
        return new String(
            ex.getRequestBody().readAllBytes(),
            StandardCharsets.UTF_8
        );
    }

    private static String getString(String json, String key) {
        Pattern p = Pattern.compile(
            "\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\""
        );

        Matcher m = p.matcher(json);

        if (!m.find()) return null;

        return m.group(1)
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .replace("\\n", "\n");
    }

    private static String getNumber(String json, String key) {
        Pattern p = Pattern.compile(
            "\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)"
        );

        Matcher m = p.matcher(json);

        if (!m.find()) {
            throw new IllegalArgumentException("Missing field: " + key);
        }

        return m.group(1);
    }

    private static List<Integer> getIntArray(String json, String key) {
        Pattern p = Pattern.compile(
            "\"" + Pattern.quote(key) + "\"\\s*:\\s*\\[([^\\]]*)\\]"
        );

        Matcher m = p.matcher(json);
        List<Integer> values = new ArrayList<>();

        if (!m.find()) return values;

        Matcher number = Pattern.compile("\\d+").matcher(m.group(1));

        while (number.find()) {
            values.add(Integer.parseInt(number.group()));
        }

        return values;
    }

    // Parse custom participant shares
    private static Map<Integer, BigDecimal> getParticipantShares(String json) {

        Pattern pattern = Pattern.compile(
            "\"participantShares\"\\s*:\\s*\\[(.*?)\\]",
            Pattern.DOTALL
        );

        Matcher matcher = pattern.matcher(json);

        if (!matcher.find()) {
            throw new IllegalArgumentException("Custom shares are required.");
        }

        String arrayContent = matcher.group(1);

        Pattern itemPattern = Pattern.compile(
            "\\{\\s*\"friendId\"\\s*:\\s*(\\d+)\\s*,\\s*" +
            "\"amount\"\\s*:\\s*\"?(\\d+(?:\\.\\d{1,2})?)\"?\\s*\\}"
        );

        Matcher itemMatcher = itemPattern.matcher(arrayContent);

        Map<Integer, BigDecimal> shares = new LinkedHashMap<>();
        int parsedItems = 0;

        while (itemMatcher.find()) {
            int friendId = Integer.parseInt(itemMatcher.group(1));
            BigDecimal amount = new BigDecimal(itemMatcher.group(2));

            if (shares.putIfAbsent(friendId, amount) != null) {
                throw new IllegalArgumentException("Duplicate participant.");
            }

            parsedItems++;
        }

        if (shares.isEmpty() ||
            parsedItems != arrayContent.split("\\},").length) {
            throw new IllegalArgumentException("Invalid participant shares.");
        }

        return shares;
    }

    private static String quote(String value) {
        if (value == null) return "null";

        return "\"" + value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r") + "\"";
    }

    private static String jsonArray(List<Map<String, Object>> values) {
        List<String> items = new ArrayList<>();

        for (Map<String, Object> item : values) {
            items.add(
                "{\"friendId\":" + item.get("friendId") +
                ",\"name\":" + quote((String) item.get("name")) + "}"
            );
        }

        return "[" + String.join(",", items) + "]";
    }

    // ---------------- RESPONSE HELPERS ----------------

    private static void sendJson(
        HttpExchange ex, int status, String body
    ) throws IOException {
        sendText(ex, status, body, "application/json; charset=UTF-8");
    }

    private static void sendText(
        HttpExchange ex, int status, String body
    ) throws IOException {
        sendText(ex, status, body, "text/plain; charset=UTF-8");
    }

    private static void sendText(
        HttpExchange ex, int status, String body, String contentType
    ) throws IOException {

        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }

    private static void handleError(
        HttpExchange ex, Exception e
    ) throws IOException {

        e.printStackTrace();

        int status = (e instanceof IllegalArgumentException) ? 400 : 500;

        sendJson(
            ex,
            status,
            "{\"error\":" + quote(
                e.getMessage() == null ? "Server error" : e.getMessage()
            ) + "}"
        );
    }
}

