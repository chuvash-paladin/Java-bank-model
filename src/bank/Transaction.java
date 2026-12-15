package bank;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class Transaction {

    public static final int NO_ACCOUNT = -1;
    private final int from;
    private final int to;
    private final long amount;
    private final Status status;
    private final Type type;
    private final String time;
    private final static DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss:SSS").withZone(ZoneId.systemDefault());
    private final String threadName;

    public enum Status {
        OK,
        DECLINED,
        OVERFLOW
    }
    public enum Type {
        DEPOSIT,
        WITHDRAW,
        TRANSFER
    }
    public Transaction(int from, int to, long amount, Status status, Type type, String threadName) {
        if (from == to) {
            String message = (from == NO_ACCOUNT)
                    ? "Both 'from' and 'to' accounts cannot be NO_ACCOUNT (-1)"
                    : "Source and destination accounts cannot be the same: " + from;
            throw new IllegalStateException(message);
        }
        this.threadName = threadName;
        this.from = from;
        this.to = to;
        this.amount = amount;
        this.status = status;
        this.type = type;
        this.time = formatter.format(Instant.now());
    }
    public String format() {
        if (type == Type.TRANSFER) {
            return time + " ["  + status + "] TRANSFER from: " + from + ", to: " + to + ", amount: " + BigDecimal.valueOf(amount, 2) + ", "  + threadName;
        }
        return time + " ["  + status + "] " + type + " accountId: " + (from == NO_ACCOUNT ? to : from) + ", amount: " + BigDecimal.valueOf(amount, 2) + ", " + threadName;
    }
}