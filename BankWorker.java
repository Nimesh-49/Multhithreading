package src;

import java.util.concurrent.CountDownLatch;

/**
 * ============================================================
 * BankWorker.java — Runnable Task for the Thread Pool
 * ============================================================
 * CONCEPTS DEMONSTRATED:
 *   • Runnable interface     — the standard way to define a task
 *                              that a thread can execute
 *   • CountDownLatch         — coordination tool; main thread waits
 *                              until all workers call countDown()
 *   • Thread.sleep()         — simulates real-world processing delay;
 *                              also releases CPU to other threads
 *   • Thread.currentThread() — inspect which thread is running this task
 *
 * A BankWorker represents a single bank transaction request.
 * It is submitted to an ExecutorService (thread pool) in Main.java.
 * The pool assigns it to one of its worker threads automatically.
 * ============================================================
 */
public class BankWorker implements Runnable {

    private final String          transactionId;
    private final BankAccount     source;
    private final BankAccount     destination;
    private final double          amount;
    private final TransferService transferService;

    /**
     * CountDownLatch: shared object between all workers and Main.
     * Each worker decrements the count by 1 when it finishes.
     * Main blocks at latch.await() until count reaches 0.
     */
    private final CountDownLatch latch;

    public BankWorker(String transactionId,
                      BankAccount source,
                      BankAccount destination,
                      double amount,
                      TransferService transferService,
                      CountDownLatch latch) {
        this.transactionId   = transactionId;
        this.source          = source;
        this.destination     = destination;
        this.amount          = amount;
        this.transferService = transferService;
        this.latch           = latch;
    }

    /**
     * run() is called by the thread pool when a thread picks up this task.
     * This method defines WHAT the thread does.
     */
    @Override
    public void run() {
        try {
            // ── Simulate network/processing delay (e.g., fraud check) ──
            // Thread.sleep() suspends THIS thread, freeing the CPU
            // for other threads to run — this is cooperative multithreading
            long delay = (long)(Math.random() * 300 + 50); // 50–350 ms
            Thread.sleep(delay);

            // ── Perform the transfer via TransferService ──
            transferService.transfer(transactionId, source, destination, amount);

        } catch (InterruptedException e) {
            // If the thread is interrupted (e.g., during shutdown),
            // restore the interrupt flag so callers can handle it
            Thread.currentThread().interrupt();
            System.out.println("[" + transactionId + "] ✗ Worker thread interrupted");

        } finally {
            // ── Signal completion to the main thread ──
            // This MUST be in finally — we always count down, even on error,
            // so the main thread is never left waiting forever
            latch.countDown();
        }
    }
}
