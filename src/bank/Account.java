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
        if (id < 0) {
            throw new IllegalArgumentException("Account ID cannot be negative");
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
    public long getBalance() {
        lock.lock();
        try {
            return balance;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public String toString() {
        lock.lock();
        try {
            return "ClientId: " + id + ", balance=" + java.math.BigDecimal.valueOf(balance, 2);
        } finally {
            lock.unlock();
        }
    }
    Lock getLock() {
        return lock;
    }
}