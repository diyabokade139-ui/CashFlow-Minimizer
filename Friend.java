import java.math.BigDecimal;

public class Friend {

    private String name;
    private BigDecimal balance;

    public Friend(String name) {
        this.name = name;
        this.balance = BigDecimal.ZERO;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void updateBalance(BigDecimal amount) {
        balance = balance.add(amount);
    }

    public void display() {
        System.out.println(
            name + " : Rs. " + balance
        );
    }
}
