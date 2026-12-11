import java.math.BigDecimal;
import java.util.List;

public class Expense {

    private String description;
    private Friend paidBy;
    private BigDecimal amount;
    private List<Friend> participants;

    public Expense(
        String description,
        Friend paidBy,
        BigDecimal amount,
        List<Friend> participants
    ) {
        this.description = description;
        this.paidBy = paidBy;
        this.amount = amount;
        this.participants = List.copyOf(participants);
    }

    public String getDescription() {
        return description;
    }

    public Friend getPaidBy() {
        return paidBy;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public List<Friend> getParticipants() {
        return participants;
    }

    public void displayExpense() {
        System.out.println("\nExpense: " + description);
        System.out.println("Paid by: " + paidBy.getName());
        System.out.println("Amount: Rs. " + amount);

        System.out.print("Participants: ");

        for (Friend friend : participants) {
            System.out.print(friend.getName() + " ");
        }

        System.out.println();
    }
}