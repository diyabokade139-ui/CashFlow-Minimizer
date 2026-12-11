import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class ExpenseManager {

    private Map<String, Friend> friends = new LinkedHashMap<>();

    private List<Expense> expenses = new ArrayList<>();

    // Add a new friend
    public void addFriend(String name) {

        name = name.trim();

        if (name.isEmpty()) {
            throw new IllegalArgumentException(
                "Friend name cannot be empty."
            );
        }

        if (friends.containsKey(name.toLowerCase())) {
            throw new IllegalArgumentException(
                "Friend already exists!"
            );
        }

        friends.put(name.toLowerCase(), new Friend(name));

        System.out.println(name + " added successfully!");
    }

    // Add a new expense
    public void addExpense(
        String description,
        String payerName,
        BigDecimal amount,
        List<String> participantNames
    ) {

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                "Description cannot be empty."
            );
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                "Amount must be greater than zero."
            );
        }

        if (participantNames == null || participantNames.isEmpty()) {
            throw new IllegalArgumentException(
                "At least one participant is required."
            );
        }

        Friend payer = friends.get(payerName.trim().toLowerCase());

        if (payer == null) {
            throw new IllegalArgumentException(
                "Payer does not exist!"
            );
        }

        List<Friend> participants = new ArrayList<>();

        Set<String> uniqueNames = new HashSet<>();

        for (String name : participantNames) {

            String key = name.trim().toLowerCase();

            if (!uniqueNames.add(key)) {
                throw new IllegalArgumentException(
                    "Duplicate participant: " + name
                );
            }

            Friend friend = friends.get(key);

            if (friend == null) {
                throw new IllegalArgumentException(
                    "Friend not found: " + name
                );
            }

            participants.add(friend);
        }

        // Calculate equal share
        BigDecimal share = amount.divide(
            BigDecimal.valueOf(participants.size()),
            2,
            RoundingMode.HALF_UP
        );

        // Validate all calculations before changing balances
        List<BigDecimal> shares = new ArrayList<>();

        BigDecimal allocated = BigDecimal.ZERO;

        for (int i = 0; i < participants.size(); i++) {

            BigDecimal currentShare;

            if (i == participants.size() - 1) {
                currentShare = amount.subtract(allocated);
            } else {
                currentShare = share;
            }

            shares.add(currentShare);
            allocated = allocated.add(currentShare);
        }

        // Add amount to payer's balance
        payer.updateBalance(amount);

        // Deduct each participant's share
        for (int i = 0; i < participants.size(); i++) {

            participants.get(i).updateBalance(
                shares.get(i).negate()
            );
        }

        // Save expense
        Expense expense = new Expense(
            description,
            payer,
            amount,
            participants
        );

        expenses.add(expense);

        System.out.println("Expense added successfully!");
    }

    // Display all balances
    public void showBalances() {

        System.out.println("\n========== FRIEND BALANCES ==========");

        if (friends.isEmpty()) {
            System.out.println("No friends registered.");
            return;
        }

        for (Friend friend : friends.values()) {

            BigDecimal balance = friend.getBalance();

            System.out.println(
                friend.getName() + " : Rs. "
                + balance.setScale(2, RoundingMode.HALF_UP)
            );

            if (balance.compareTo(BigDecimal.ZERO) > 0) {
                System.out.println("  Gets money back");
            }
            else if (balance.compareTo(BigDecimal.ZERO) < 0) {
                System.out.println("  Needs to pay");
            }
            else {
                System.out.println("  Settled");
            }
        }
    }

    // Display expense history
    public void showExpenses() {

        System.out.println("\n========== EXPENSE HISTORY ==========");

        if (expenses.isEmpty()) {
            System.out.println("No expenses recorded.");
            return;
        }

        for (Expense expense : expenses) {
            expense.displayExpense();
        }
    }
        public void settleExpenses() {

    SettlementService.minimizeTransactions(
        friends.values()
    );
}
    
}