package src;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * ============================================================
 * AuditLog.java — Thread-Safe Transaction Logger
 * ============================================================
 * CONCEPTS DEMONSTRATED:
 *   • AtomicInteger          — lock-free thread-safe counter using
 *                              CPU-level Compare-And-Swap (CAS)
 *                              No synchronized keyword needed!
 *   • CopyOnWriteArrayList   — thread-safe list where writes create
 *                              a fresh copy of the array; reads are
 *                              always non-blocking (great for read-heavy logs)
 *
 * AtomicInteger vs synchronized int:
 *   synchronized: acquires a mutex lock (can cause contention/blocking)
 *   AtomicInteger: uses CAS instruction — extremely fast, no blocking
 *   → For simple counters, always prefer Atomic* classes
 * ============================================================
 */
public class AuditLog {

    /**
     * AtomicInteger guarantees that incrementAndGet() is:
     *   1. Read current value
     *   2. Add 1
     *   3. Write new value
     * ... all as a single ATOMIC (indivisible) CPU operation.
     * Multiple threads can call this simultaneously without data corruption.
     */
    private final AtomicInteger successCount = new AtomicInteger(0);
    private final AtomicInteger failureCount = new AtomicInteger(0);

    /**
     * CopyOnWriteArrayList: safe to read from many threads at once.
     * When a write happens, it copies the whole array internally.
     * Best for logs where reads >> writes.
     */
    private final CopyOnWriteArrayList<String> entries = new CopyOnWriteArrayList<>();

    // ── Record a successful transfer ──────────────────────────
    public void recordSuccess(String txId, String from, String to, double amount) {
        // incrementAndGet() atomically adds 1 and returns the new value
        int count = successCount.incrementAndGet();

        String entry = String.format("  ✔ [%s] SUCCESS #%d: %s → %s  $%.2f",
                txId, count, from, to, amount);
        entries.add(entry); // thread-safe add
    }

    // ── Record a failed transfer ──────────────────────────────
    public void recordFailure(String txId, String from, String to, double amount) {
        int count = failureCount.incrementAndGet();

        String entry = String.format("  ✗ [%s] FAILURE #%d: %s → %s  $%.2f (insufficient funds)",
                txId, count, from, to, amount);
        entries.add(entry);
    }

    // ── Print audit summary ────────────────────────────────────
    public void printSummary() {
        // get() on AtomicInteger — reads the current value atomically
        System.out.println("  Total Successful : " + successCount.get());
        System.out.println("  Total Failed     : " + failureCount.get());
        System.out.println("  Total Processed  : " + (successCount.get() + failureCount.get()));
        System.out.println();
        System.out.println("  Transaction Log:");

        // Iterating a CopyOnWriteArrayList is always safe — no ConcurrentModificationException
        for (String entry : entries) {
            System.out.println(entry);
        }
    }
}
