package bank;

import java.time.Instant;
import java.time.format.DateTimeFormatter;

public class Transaction {

    private static final int NO_ACCOUNT = -1;
    private final int from;
    private final int to;
    private final long amount;
    private final Status status;
    private final String time;
    private final static DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    public enum Status {
        OK,
        DECLINED,
        OVERFLOW
    }
    public Transaction(int from, int to, long amount, Status status) {
        if (from == to) {
            String message = (from == NO_ACCOUNT)
                    ? "Both 'from' and 'to' accounts cannot be NO_ACCOUNT (-1)"
                    : "Source and destination accounts cannot be the same: " + from;
            throw new IllegalStateException(message);
        }
        this.from = from;
        this.to = to;
        this.amount = amount;
        this.status = status;
        this.time = formatter.format(Instant.now());
    }
    public String format() {
        if (from != NO_ACCOUNT && to != NO_ACCOUNT) {
            return time + " ["  + status + "] from: " + from + ", to: " + to + ", amount: " + amount;
        }
        return time + " ["  + status + "] accountId: " + (from == NO_ACCOUNT ? to : from) + ", amount: " + amount;
    }
}