import bank.Bank;
import bank.History;
import bank.Transaction;

import static bank.Transaction.Status.*;
import static bank.Transaction.Type.*;

void main() throws IOException {

    int threadCount = 10;
    int accountCount = 500;
    int operationsPerThreads = 1500;
    Path file = Path.of("history.log");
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
                Future<?> future = executor.submit(() -> performTransfers(bank, accountCount, operationsPerThreads, history));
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
        System.out.println(finalTotal.equals(initialTotal));
        try (ExecutorService executor = Executors.newFixedThreadPool(threadCount)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threadCount; ++i) {
                Future<?> future = executor.submit(() -> performDeposits(bank, accountCount, operationsPerThreads, history));
                futures.add(future);
                Future<?> future1 = executor.submit(() -> performWithdrawals(bank, accountCount, operationsPerThreads, history));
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
}

private static void performDeposits(Bank bank, int accountCount, int transfersPerThreads, History history) {
    for (int i = 0; i < transfersPerThreads; ++i) {
        int id = ThreadLocalRandom.current().nextInt(accountCount);
        long amount = ThreadLocalRandom.current().nextLong(1, 1_000_000_000L);
        try {
            bank.deposit(id, amount);
            Transaction transaction = new Transaction(id, -1, amount, OK, DEPOSIT);
            history.log(transaction);
        } catch (IllegalArgumentException e) {
            Transaction transaction = new Transaction(id, -1, amount, DECLINED, DEPOSIT);
            history.log(transaction);
        } catch (ArithmeticException e) {
            Transaction transaction = new Transaction(id, -1, amount, OVERFLOW, DEPOSIT);
            history.log(transaction);
        }
    }
}

private static void performWithdrawals(Bank bank, int accountCount, int transfersPerThreads, History history) {
    for (int i = 0; i < transfersPerThreads; ++i) {
        int id = ThreadLocalRandom.current().nextInt(accountCount);
        long amount = ThreadLocalRandom.current().nextLong(1, 1_000_000_000L);
        try {
            bank.withdrawal(id, amount);
            Transaction transaction = new Transaction(id, -1, amount, OK, WITHDRAW);
            history.log(transaction);
        } catch (IllegalArgumentException e) {
            Transaction transaction = new Transaction(id, -1, amount, DECLINED, WITHDRAW);
            history.log(transaction);
        } catch (ArithmeticException e) {
            Transaction transaction = new Transaction(id, -1, amount, OVERFLOW, WITHDRAW);
            history.log(transaction);
        }
    }
}

private static void performTransfers(Bank bank, int accountCount, int transfersPerThreads, History history) {
    for (int i = 0; i < transfersPerThreads; ++i) {
        int from = ThreadLocalRandom.current().nextInt(accountCount);
        int to = ThreadLocalRandom.current().nextInt(accountCount - 1);
        if  (from <= to) {
            ++to;
        }
        long amount = ThreadLocalRandom.current().nextLong(1, 1_000_000_000L);
        try {
            bank.transfer(from, to, amount);
            Transaction transaction = new Transaction(from, to, amount, OK, TRANSFER);
            history.log(transaction);
        } catch (IllegalArgumentException e) {
            Transaction transaction = new Transaction(from, to, amount, DECLINED, TRANSFER);
            history.log(transaction);
        } catch (ArithmeticException e) {
            Transaction transaction = new Transaction(from, to, amount, OVERFLOW, TRANSFER);
            history.log(transaction);
        }
    }
}
