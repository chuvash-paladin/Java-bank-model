package bank;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

public class History implements AutoCloseable {
    private final BlockingQueue<Optional<Transaction>> history = new LinkedBlockingQueue<>();
    private final BufferedWriter writer;
    private final Thread writerThread;
    private final AtomicBoolean isClosed = new AtomicBoolean(false);
    private volatile Exception failure;

    public History(Path file) throws IOException {
        this.writer = new BufferedWriter(new FileWriter(file.toFile(), StandardCharsets.UTF_8, false));
        this.writerThread = new Thread(this::runWriter);
        this.writerThread.start();
    }

    private void runWriter() {
        try {
            while (true) {
                Optional<Transaction> transaction = history.take();
                if (transaction.isEmpty()) {
                    return;
                }
                writer.write(transaction.get().format());
                writer.newLine();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            failure = e;
        } catch (IOException e) {
            failure = e;
        }
    }

    public void log(Transaction transaction) {
        history.add(Optional.of(transaction));
    }

    @Override
    public void close() throws IOException {
        if (!isClosed.compareAndSet(false, true)) {
            return;
        }
        history.add(Optional.empty());

        boolean interrupted = false;
        while (writerThread.isAlive()) {
            try {
                writerThread.join();
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }

        IOException closeError = null;
        try {
            writer.close();
        } catch (IOException e) {
            closeError = e;
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }

        if (closeError != null) {
            if (failure != null) {
                closeError.addSuppressed(failure);
            }
            throw closeError;
        }
        if (failure != null) {
            throw new RuntimeException("Transaction writing error", failure);
        }
    }

}