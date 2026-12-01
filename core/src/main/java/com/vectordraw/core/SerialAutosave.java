package com.vectordraw.core;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** One in-flight immutable snapshot, with owner-thread completion and an ordered flush barrier.
 * Owner methods must be called from a single thread; dispatcher must enqueue on that thread.
 */
public final class SerialAutosave implements AutoCloseable {
    public interface Writer { void write(File target, Document snapshot) throws IOException; }
    public static final class Result {
        public final File target; public final Document snapshot; public final Throwable failure;
        private Result(File target, Document snapshot, Throwable failure) {
            this.target = target; this.snapshot = snapshot; this.failure = failure;
        }
        public boolean ok() { return failure == null; }
    }
    private final Writer writer;
    private final Executor dispatcher;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private Future<Result> active;
    private long generation;
    private boolean closed;
    public SerialAutosave(Writer writer, Executor dispatcher) { this.writer=writer; this.dispatcher=dispatcher; }
    public boolean busy() { return active != null; }
    public boolean enqueue(File target, Document snapshot, Consumer<Result> callback) {
        if (closed) throw new IllegalStateException("Autosave closed");
        if (active != null) return false;
        final long token = ++generation;
        active = worker.submit(() -> {
            Throwable failure = null;
            try { writer.write(target, snapshot); }
            catch (IOException | RuntimeException | OutOfMemoryError ex) { failure = ex; }
            Result result = new Result(target, snapshot, failure);
            dispatcher.execute(() -> {
                if (token != generation || closed) return;
                active = null;
                callback.accept(result);
            });
            return result;
        });
        return true;
    }
    /** Called for lifecycle and workspace switches. Never races an earlier disk write. */
    public void flush(File target, Document snapshot) throws IOException {
        if (closed) throw new IllegalStateException("Autosave closed");
        if (active != null) {
            Result completed;
            try { completed=active.get(); }
            catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw new IOException("Autosave wait interrupted", ex); }
            catch (ExecutionException ex) { throw new IOException("Autosave worker failed", ex.getCause()); }
            ++generation; active = null;
            // Avoid rotating a recovery checkpoint to identical content during a lifecycle flush.
            if(completed.ok()&&completed.target.equals(target)&&completed.snapshot==snapshot)return;
        }
        writer.write(target, snapshot);
    }
    @Override public void close() { closed = true; ++generation; worker.shutdown(); }
}
