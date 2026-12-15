import bank.Bank;
import bank.History;
import bank.Transaction;

import static bank.Transaction.Status.*;
import static bank.Transaction.Type.*;

void main() throws IOException {

    int threadCount = 10;
    int accountCount = 500;
    int operationsPerThreads = 1500;
    int typeCount = Transaction.Type.values().length;
    int statusCount = Transaction.Status.values().length;
    LongAdder[][] matrix = new LongAdder[typeCount][statusCount];
    for (int i = 0; i < matrix.length; i++) {
        for (int j = 0; j < matrix[i].length; j++) {
            matrix[i][j] = new LongAdder();
        }
    }

    System.out.println("ThreadCount: " + threadCount);
    System.out.println("AccountCount: " + accountCount);
    System.out.println("OperationsPerThreads: " + operationsPerThreads);
    Path file = Path.of("history.log");
    System.out.println("Path to history.log: " + file.toAbsolutePath());
    try (History history = new History(file)) {

        Bank bank = new Bank();
        for (int i = 0; i < accountCount; ++i) {
            bank.createAccount(i, ThreadLocalRandom.current().nextLong(1_000_000_000L));
        }
        BigDecimal initialTotal = BigDecimal.valueOf(0);
        for (int i = 0; i < accountCount; ++i) {
            initialTotal = initialTotal.add(BigDecimal.valueOf(bank.getAccount(i).getBalance()));
        }
        try (ExecutorService executor = Executors.newFixedThreadPool(threadCount)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threadCount; ++i) {
                Future<?> future = executor.submit(() -> performTransfers(bank, accountCount, operationsPerThreads, history, matrix));
                futures.add(future);
            }
            for (final Future<?> future : futures) {
                future.get();
            }
        } catch (ExecutionException e) {
            throw new RuntimeException("Worker task failed", e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
        BigDecimal finalTotal = BigDecimal.valueOf(0);
        for (int i = 0; i < accountCount; ++i) {
            finalTotal = finalTotal.add(BigDecimal.valueOf(bank.getAccount(i).getBalance()));
        }
        System.out.println(finalTotal.equals(initialTotal) ? "Initial and final amounts match" : "Initial and final amounts differ");
        try (ExecutorService executor = Executors.newFixedThreadPool(threadCount)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threadCount; ++i) {
                Future<?> future = executor.submit(() -> performDeposits(bank, accountCount, operationsPerThreads, history, matrix));
                futures.add(future);
                Future<?> future1 = executor.submit(() -> performWithdrawals(bank, accountCount, operationsPerThreads, history, matrix));
                futures.add(future1);
            }
            for (final Future<?> future : futures) {
                future.get();
            }
        } catch (ExecutionException e) {
            throw new RuntimeException("Worker task failed", e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }
    for (int i = 0; i < typeCount; ++i) {
        System.out.println(Transaction.Type.values()[i]);
        for (int j = 0; j < statusCount; ++j) {
            System.out.print(Transaction.Status.values()[j] + " " + matrix[i][j] + " ");
        }
        System.out.println();
    }
}

private static void performDeposits(Bank bank, int accountCount, int transfersPerThreads, History history, LongAdder[][] matrix) {
    String threadName = Thread.currentThread().getName();
    for (int i = 0; i < transfersPerThreads; ++i) {
        int id = ThreadLocalRandom.current().nextInt(accountCount);
        long amount = ThreadLocalRandom.current().nextLong(1, 1_000_000_000L);
        try {
            bank.deposit(id, amount);
            Transaction transaction = new Transaction(id, Transaction.NO_ACCOUNT, amount, OK, DEPOSIT, threadName);
            history.log(transaction);
            matrix[DEPOSIT.ordinal()][OK.ordinal()].increment();
        } catch (IllegalArgumentException e) {
            Transaction transaction = new Transaction(id, Transaction.NO_ACCOUNT, amount, DECLINED, DEPOSIT, threadName);
            history.log(transaction);
            matrix[DEPOSIT.ordinal()][DECLINED.ordinal()].increment();
        } catch (ArithmeticException e) {
            Transaction transaction = new Transaction(id, Transaction.NO_ACCOUNT, amount, OVERFLOW, DEPOSIT, threadName);
            history.log(transaction);
            matrix[DEPOSIT.ordinal()][OVERFLOW.ordinal()].increment();
        }
    }
}

private static void performWithdrawals(Bank bank, int accountCount, int transfersPerThreads, History history, LongAdder[][] matrix) {
    String threadName = Thread.currentThread().getName();
    for (int i = 0; i < transfersPerThreads; ++i) {
        int id = ThreadLocalRandom.current().nextInt(accountCount);
        long amount = ThreadLocalRandom.current().nextLong(1, 1_000_000_000L);
        try {
            bank.withdrawal(id, amount);
            Transaction transaction = new Transaction(id, Transaction.NO_ACCOUNT, amount, OK, WITHDRAW, threadName);
            history.log(transaction);
            matrix[WITHDRAW.ordinal()][OK.ordinal()].increment();
        } catch (IllegalArgumentException e) {
            Transaction transaction = new Transaction(id, Transaction.NO_ACCOUNT, amount, DECLINED, WITHDRAW, threadName);
            history.log(transaction);
            matrix[WITHDRAW.ordinal()][DECLINED.ordinal()].increment();
        } catch (ArithmeticException e) {
            Transaction transaction = new Transaction(id, Transaction.NO_ACCOUNT, amount, OVERFLOW, WITHDRAW, threadName);
            history.log(transaction);
            matrix[WITHDRAW.ordinal()][OVERFLOW.ordinal()].increment();
        }
    }
}

private static void performTransfers(Bank bank, int accountCount, int transfersPerThreads, History history,  LongAdder[][] matrix) {
    String threadName = Thread.currentThread().getName();
    for (int i = 0; i < transfersPerThreads; ++i) {
        int from = ThreadLocalRandom.current().nextInt(accountCount);
        int to = ThreadLocalRandom.current().nextInt(accountCount - 1);
        if  (from <= to) {
            ++to;
        }
        long amount = ThreadLocalRandom.current().nextLong(1, 1_000_000_000L);
        try {
            bank.transfer(from, to, amount);
            Transaction transaction = new Transaction(from, to, amount, OK, TRANSFER, threadName);
            history.log(transaction);
            matrix[TRANSFER.ordinal()][OK.ordinal()].increment();
        } catch (IllegalArgumentException e) {
            Transaction transaction = new Transaction(from, to, amount, DECLINED, TRANSFER, threadName);
            history.log(transaction);
            matrix[TRANSFER.ordinal()][DECLINED.ordinal()].increment();
        } catch (ArithmeticException e) {
            Transaction transaction = new Transaction(from, to, amount, OVERFLOW, TRANSFER, threadName);
            history.log(transaction);
            matrix[TRANSFER.ordinal()][OVERFLOW.ordinal()].increment();
        }
    }

}
