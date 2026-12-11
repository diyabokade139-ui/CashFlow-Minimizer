

import java.sql.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class ExpenseDAO {

    // Save expense with equal split
    public void addExpense(
            String description,
            String payerName,
            BigDecimal amount,
            List<String> participantNames) throws SQLException {

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description cannot be empty.");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive.");
        }

        if (participantNames == null || participantNames.isEmpty()) {
            throw new IllegalArgumentException("Add at least one participant.");
        }

        Set<String> uniqueNames = new HashSet<>();

        for (String name : participantNames) {
            String key = name.trim().toLowerCase();

            if (key.isEmpty() || !uniqueNames.add(key)) {
                throw new IllegalArgumentException(
                    "Invalid or duplicate participant: " + name
                );
            }
        }

        String findFriend =
            "SELECT friend_id FROM friends WHERE LOWER(name) = LOWER(?)";

        String insertExpense =
            "INSERT INTO expenses (description, amount, paid_by) VALUES (?, ?, ?)";

        String insertParticipant =
            "INSERT INTO expense_participants " +
            "(expense_id, friend_id, share_amount) VALUES (?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                int payerId;

                try (PreparedStatement ps = con.prepareStatement(findFriend)) {
                    ps.setString(1, payerName.trim());

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Payer not found: " + payerName);
                        }

                        payerId = rs.getInt("friend_id");
                    }
                }

                Map<Integer, String> participants = new LinkedHashMap<>();

                try (PreparedStatement ps = con.prepareStatement(findFriend)) {
                    for (String name : participantNames) {
                        ps.setString(1, name.trim());

                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException("Friend not found: " + name);
                            }

                            participants.put(rs.getInt("friend_id"), name);
                        }
                    }
                }

                BigDecimal share = amount.divide(
                    BigDecimal.valueOf(participants.size()),
                    2,
                    RoundingMode.DOWN
                );

                int expenseId;

                try (PreparedStatement ps = con.prepareStatement(
                        insertExpense, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, description.trim());
                    ps.setBigDecimal(2, amount);
                    ps.setInt(3, payerId);
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Could not create expense ID.");
                        }

                        expenseId = keys.getInt(1);
                    }
                }

                BigDecimal allocated = BigDecimal.ZERO;
                int index = 0;

                try (PreparedStatement ps = con.prepareStatement(insertParticipant)) {
                    for (int friendId : participants.keySet()) {
                        index++;

                        BigDecimal currentShare;

                        if (index == participants.size()) {
                            currentShare = amount.subtract(allocated);
                        } else {
                            currentShare = share;
                        }

                        allocated = allocated.add(currentShare);

                        ps.setInt(1, expenseId);
                        ps.setInt(2, friendId);
                        ps.setBigDecimal(3, currentShare);
                        ps.addBatch();
                    }

                    ps.executeBatch();
                }

                con.commit();

                System.out.println("Equal-split expense saved successfully!");

            } catch (Exception e) {
                con.rollback();

                if (e instanceof SQLException) {
                    throw (SQLException) e;
                }

                if (e instanceof RuntimeException) {
                    throw (RuntimeException) e;
                }

                throw new SQLException(e);
            }
        }
    }

    // Save expense with custom split
    public void addCustomExpense(
            String description,
            int payerId,
            BigDecimal totalAmount,
            Map<Integer, BigDecimal> participantShares) throws SQLException {

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description is required.");
        }

        if (totalAmount == null ||
            totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive.");
        }

        if (participantShares == null || participantShares.isEmpty()) {
            throw new IllegalArgumentException("Select participants.");
        }

        BigDecimal totalShares = BigDecimal.ZERO;

        for (Map.Entry<Integer, BigDecimal> entry : participantShares.entrySet()) {
            BigDecimal share = entry.getValue();

            if (entry.getKey() == null || entry.getKey() <= 0 ||
                share == null || share.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Invalid participant share.");
            }

            totalShares = totalShares.add(share);
        }

        if (totalShares.compareTo(totalAmount) != 0) {
            throw new IllegalArgumentException(
                "Participant shares must equal the total amount."
            );
        }

        String expenseSql =
            "INSERT INTO expenses (description, amount, paid_by) VALUES (?, ?, ?)";

        String participantSql =
            "INSERT INTO expense_participants " +
            "(expense_id, friend_id, share_amount) VALUES (?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                // Check payer
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT friend_id FROM friends WHERE friend_id = ?")) {

                    ps.setInt(1, payerId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Payer not found.");
                        }
                    }
                }

                // Check participants
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT friend_id FROM friends WHERE friend_id = ?")) {

                    for (int friendId : participantShares.keySet()) {
                        ps.setInt(1, friendId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalArgumentException(
                                    "Participant not found: " + friendId
                                );
                            }
                        }
                    }
                }

                // Insert expense
                int expenseId;

                try (PreparedStatement ps = con.prepareStatement(
                        expenseSql, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, description.trim());
                    ps.setBigDecimal(2, totalAmount);
                    ps.setInt(3, payerId);
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Could not create expense.");
                        }

                        expenseId = keys.getInt(1);
                    }
                }

                // Insert individual shares
                try (PreparedStatement ps = con.prepareStatement(participantSql)) {

                    for (Map.Entry<Integer, BigDecimal> entry :
                            participantShares.entrySet()) {

                        ps.setInt(1, expenseId);
                        ps.setInt(2, entry.getKey());
                        ps.setBigDecimal(3, entry.getValue());
                        ps.addBatch();
                    }

                    ps.executeBatch();
                }

                con.commit();

                System.out.println("Custom-split expense saved successfully!");

            } catch (Exception e) {
                con.rollback();

                if (e instanceof SQLException) {
                    throw (SQLException) e;
                }

                if (e instanceof RuntimeException) {
                    throw (RuntimeException) e;
                }

                throw new SQLException(e);

            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // Display calculated balances
    public void showBalances() throws SQLException {

        String sql =
            "SELECT f.name, " +
            "COALESCE(p.total_paid, 0) - " +
            "COALESCE(s.total_share, 0) AS balance " +
            "FROM friends f " +
            "LEFT JOIN (" +
            "SELECT paid_by, SUM(amount) AS total_paid " +
            "FROM expenses GROUP BY paid_by" +
            ") p ON f.friend_id = p.paid_by " +
            "LEFT JOIN (" +
            "SELECT friend_id, SUM(share_amount) AS total_share " +
            "FROM expense_participants GROUP BY friend_id" +
            ") s ON f.friend_id = s.friend_id " +
            "ORDER BY f.friend_id";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n===== DATABASE BALANCES =====");

            while (rs.next()) {
                String name = rs.getString("name");
                BigDecimal balance = rs.getBigDecimal("balance");

                System.out.println(
                    name + " : Rs. " + balance.setScale(2)
                );

                if (balance.compareTo(BigDecimal.ZERO) > 0) {
                    System.out.println("  Gets money back");
                } else if (balance.compareTo(BigDecimal.ZERO) < 0) {
                    System.out.println("  Needs to pay");
                } else {
                    System.out.println("  Settled");
                }
            }
        }
    }

    // Display expense history
    public void showExpenses() throws SQLException {

        String sql =
            "SELECT e.expense_id, e.description, e.amount, " +
            "f.name AS payer, e.created_at, " +
            "GROUP_CONCAT(p.name ORDER BY p.name SEPARATOR ', ') " +
            "AS participants " +
            "FROM expenses e " +
            "JOIN friends f ON e.paid_by = f.friend_id " +
            "JOIN expense_participants ep ON e.expense_id = ep.expense_id " +
            "JOIN friends p ON ep.friend_id = p.friend_id " +
            "GROUP BY e.expense_id, e.description, e.amount, f.name, e.created_at " +
            "ORDER BY e.expense_id";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n===== EXPENSE HISTORY =====");

            while (rs.next()) {
                System.out.println("\nExpense ID: " + rs.getInt("expense_id"));
                System.out.println("Description: " + rs.getString("description"));
                System.out.println("Paid by: " + rs.getString("payer"));
                System.out.println("Amount: Rs. " + rs.getBigDecimal("amount"));
                System.out.println("Participants: " + rs.getString("participants"));
                System.out.println("Date: " + rs.getTimestamp("created_at"));
            }
        }
    }
}
