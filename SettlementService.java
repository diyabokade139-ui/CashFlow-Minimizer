
import java.math.BigDecimal;
import java.util.*;

public class SettlementService {

    static class Person {

        Friend friend;
        BigDecimal amount;

        Person(Friend friend, BigDecimal amount) {
            this.friend = friend;
            this.amount = amount;
        }
    }

    public static void minimizeTransactions(
            Collection<Friend> friends) {

        PriorityQueue<Person> debtors =
            new PriorityQueue<>(
                (a, b) -> b.amount.compareTo(a.amount)
            );

        PriorityQueue<Person> creditors =
            new PriorityQueue<>(
                (a, b) -> b.amount.compareTo(a.amount)
            );

        // Separate debtors and creditors
        for (Friend friend : friends) {

            BigDecimal balance = friend.getBalance();

            if (balance.compareTo(BigDecimal.ZERO) < 0) {

                debtors.add(
                    new Person(friend, balance.negate())
                );

            } else if (balance.compareTo(BigDecimal.ZERO) > 0) {

                creditors.add(
                    new Person(friend, balance)
                );
            }
        }

        System.out.println("\n===== OPTIMIZED SETTLEMENT =====");

        int transactions = 0;

        while (!debtors.isEmpty() && !creditors.isEmpty()) {

            Person debtor = debtors.poll();
            Person creditor = creditors.poll();

            BigDecimal payment = debtor.amount.min(
                creditor.amount
            );

            System.out.println(
                debtor.friend.getName()
                + " pays Rs. " + payment
                + " to "
                + creditor.friend.getName()
            );

            debtor.amount = debtor.amount.subtract(payment);

            creditor.amount = creditor.amount.subtract(payment);

            transactions++;

            // Add remaining amounts back to queues
            if (debtor.amount.compareTo(BigDecimal.ZERO) > 0) {
                debtors.add(debtor);
            }

            if (creditor.amount.compareTo(BigDecimal.ZERO) > 0) {
                creditors.add(creditor);
            }
        }

        if (!debtors.isEmpty() || !creditors.isEmpty()) {
            System.out.println(
                "Warning: Balances could not be fully settled."
            );
            return;
        }

        System.out.println("\nMinimum transactions: " + transactions);
        System.out.println("All balances settled!");
    }
}
