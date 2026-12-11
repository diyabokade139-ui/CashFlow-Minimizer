
import java.util.*;
import java.math.BigDecimal;
import java.sql.SQLException;

public class Main {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        FriendDAO friendDAO = new FriendDAO();
        ExpenseDAO expenseDAO = new ExpenseDAO();

        System.out.println("==================================");
        System.out.println("       CASHFLOW MINIMIZER");
        System.out.println("       MySQL Database Edition");
        System.out.println("==================================");

        // Test database connection
        try (var connection =
                 DatabaseConnection.getConnection()) {

            System.out.println(
                "MySQL connected successfully!"
            );

        } catch (SQLException e) {

            System.out.println(
                "Database connection failed: " + e.getMessage()
            );

            sc.close();
            return;
        }

        int choice = 0;

        while (choice != 7) {

            System.out.println("\n========== MAIN MENU ==========");
System.out.println("1. Add Friend");
System.out.println("2. View All Friends");
System.out.println("3. Add Expense");
System.out.println("4. View Balances");
System.out.println("5. View Expense History");
System.out.println("6. Minimize Cash Flow");
System.out.println("7. Exit");
            System.out.print("\nEnter your choice: ");

            try {

                choice = Integer.parseInt(
                    sc.nextLine().trim()
                );

                switch (choice) {

                    case 1:

                        System.out.print("Enter friend name: ");

                        String name = sc.nextLine();

                        friendDAO.addFriend(name);

                        break;

                    case 2:

                        System.out.println("\n===== FRIEND LIST =====");

                        List<String> friends =
                            friendDAO.getAllFriends();

                        if (friends.isEmpty()) {
                            System.out.println("No friends found.");
                        }

                        for (String friend : friends) {
                            System.out.println("- " + friend);
                        }

                        break;

                    case 3:

                        System.out.print(
                            "Enter expense description: "
                        );

                        String description = sc.nextLine();

                        System.out.print("Who paid? ");

                        String payer = sc.nextLine();

                        System.out.print("Enter amount: ");

                        BigDecimal amount = new BigDecimal(
                            sc.nextLine().trim()
                        );

                        System.out.print(
                            "Enter participants separated by commas: "
                        );

                        String input = sc.nextLine();

                        List<String> participants =
                            Arrays.asList(input.split(","));

                        expenseDAO.addExpense(
                            description,
                            payer,
                            amount,
                            participants
                        );

                        break;

                    case 4:

                        expenseDAO.showBalances();

                        break;

                    case 5:

                        expenseDAO.showExpenses();

                        break;

                    case 6:

    DatabaseSettlementService.minimizeTransactions();

    break;

case 7:

    System.out.println(
        "Thank you for using CashFlow Minimizer!"
    );

    break;

                    default:

                        System.out.println("Invalid choice!");

                }

            } catch (NumberFormatException e) {

                System.out.println(
                    "Please enter a valid number or amount."
                );

            } catch (IllegalArgumentException e) {

                System.out.println(
                    "Input error: " + e.getMessage()
                );

            } catch (SQLException e) {

                System.out.println(
                    "Database error: " + e.getMessage()
                );
            }
        }

        sc.close();
    }
}
