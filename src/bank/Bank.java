package bank;

import java.util.concurrent.ConcurrentHashMap;

public class Bank {
    private final ConcurrentHashMap<Integer, Account> accounts;

    public Bank() {
        accounts = new ConcurrentHashMap<>();
    }

    public void createAccount(int id, long balance) {
        if (this.accounts.putIfAbsent(id, new Account(id, balance)) != null) {
            throw new IllegalStateException("Account already exists!");
        }
    }
    public Account getAccount(int id) {
        Account account = this.accounts.get(id);
        if (account == null) {
            throw new IllegalArgumentException("Account with id " + id + " does not exist");
        }
        return account;
    }

    public void deposit(int id, long sum) {
        Account account = getAccount(id);
        if (sum <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        account.getLock().lock();
        try {
            long balance = account.getBalance();
            account.setBalance(Math.addExact(balance, sum));
        }  finally {
            account.getLock().unlock();
        }
    }
    public void withdrawal(int id, long sum) {
        Account account = getAccount(id);
        if (sum <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        account.getLock().lock();
        try {
            long balance = account.getBalance();
            if (balance < sum) {
                throw new IllegalArgumentException("Insufficient balance");
            }
            account.setBalance(Math.subtractExact(balance, sum));
        }  finally {
            account.getLock().unlock();
        }
    }

    public void transfer(int from, int to, long amount) {
        if (from == to) { throw new IllegalArgumentException("Target and Source accounts cannot be the same"); }
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        Account fromAccount = getAccount(from);
        Account toAccount = getAccount(to);

        Account firstLock = from < to ? fromAccount : toAccount;
        Account secondLock = from < to ? toAccount : fromAccount;

        firstLock.getLock().lock();
        try {
            secondLock.getLock().lock();
            try {
                if (toAccount.getBalance() > Long.MAX_VALUE - amount) {
                    throw new ArithmeticException("Target account balance overflow");
                }
                long fromBalance = fromAccount.getBalance();
                long toBalance = toAccount.getBalance();

                if (fromBalance < amount) {
                    throw new IllegalArgumentException("Insufficient balance");
                }

                fromAccount.setBalance(Math.subtractExact(fromBalance, amount));
                toAccount.setBalance(Math.addExact(toBalance, amount));
            } finally {
                secondLock.getLock().unlock();
            }
        } finally {
            firstLock.getLock().unlock();
        }
    }
}