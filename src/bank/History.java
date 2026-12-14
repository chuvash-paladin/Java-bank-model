package bank;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class History implements AutoCloseable {
    private final BlockingQueue<Optional<Transaction>> history = new LinkedBlockingQueue<>();
    private final BufferedWriter writer;
    private final Thread writerThread;

    public History(Path file) throws IOException {
        this.writer = new BufferedWriter(new FileWriter(file.toFile(), StandardCharsets.UTF_8, true));
        this.writerThread = new Thread(this::runWriter);
        this.writerThread.start();
    }

    private void runWriter() {

    }

    @Override
    public void close() {

    }
}