
import java.sql.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class DatabaseSettlementService {

    static class Person {
        String name;
        BigDecimal balance;

        Person(String name, BigDecimal balance) {
            this.name = name;
            this.balance = balance;
        }
    }

    public static void minimizeTransactions() throws SQLException {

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

        PriorityQueue<Person> debtors =
    new PriorityQueue<>(
        (a, b) -> b.balance.compareTo(a.balance)
    );

PriorityQueue<Person> creditors =
    new PriorityQueue<>(
        (a, b) -> b.balance.compareTo(a.balance)
    );
        
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            BigDecimal totalBalance = BigDecimal.ZERO;

            while (rs.next()) {

                String name = rs.getString("name");

                BigDecimal balance = rs.getBigDecimal("balance")
                    .setScale(2, RoundingMode.HALF_UP);

                totalBalance = totalBalance.add(balance);

                if (balance.compareTo(BigDecimal.ZERO) < 0) {

                    debtors.add(
                        new Person(name, balance.negate())
                    );

                } else if (balance.compareTo(BigDecimal.ZERO) > 0) {

                    creditors.add(
                        new Person(name, balance)
                    );
                }
            }

            if (totalBalance.compareTo(BigDecimal.ZERO) != 0) {
                throw new SQLException(
                    "Balances do not match. Check expense records."
                );
            }
        }

        System.out.println("\n================================");
        System.out.println(" OPTIMIZED CASH FLOW SETTLEMENT");
        System.out.println("================================");

        int transactions = 0;

        while (!debtors.isEmpty() && !creditors.isEmpty()) {

            Person debtor = debtors.poll();
            Person creditor = creditors.poll();

            BigDecimal payment =
                debtor.balance.min(creditor.balance);

            System.out.println(
                debtor.name + " pays Rs. " + payment +
                " to " + creditor.name
            );

            debtor.balance = debtor.balance.subtract(payment);

            creditor.balance = creditor.balance.subtract(payment);

            transactions++;

            if (debtor.balance.compareTo(BigDecimal.ZERO) > 0) {
                debtors.add(debtor);
            }

            if (creditor.balance.compareTo(BigDecimal.ZERO) > 0) {
                creditors.add(creditor);
            }
        }

        System.out.println("\nMinimum transactions: " + transactions);
        System.out.println("All balances settled!");
    }
}
