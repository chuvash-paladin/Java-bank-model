package bank;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class Account {
    private final int id;
    private long balance; // в копейках
    private final ReentrantLock lock = new ReentrantLock();

    public Account (int id, long balance) {
        if (balance < 0) {
            throw new IllegalArgumentException("Balance cannot be negative");
        }
        this.balance = balance;
        this.id = id;
    }
    void setBalance (long balance) {
        if (balance < 0) {
            throw new IllegalArgumentException("Balance cannot be negative");
        }
        this.balance = balance;
    }
    public long getBalance() { return  this.balance; }
    public int getId() { return  this.id; }
    @Override
    public String toString() {
        return "ClientId: " + id + ", balance=" + java.math.BigDecimal.valueOf(balance, 2);
    }
    public Lock getLock() {
        return lock;
    }
}