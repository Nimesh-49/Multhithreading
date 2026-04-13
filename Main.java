package src;

/**
 * ============================================================
 * MAIN ENTRY POINT — Bank Transaction Simulator
 * ============================================================
 * This project demonstrates core Java multithreading concepts:
 *
 *  1. Thread creation & lifecycle         (BankWorker.java)
 *  2. synchronized methods & blocks       (BankAccount.java)
 *  3. ReentrantLock for fine-grained control (TransferService.java)
 *  4. ExecutorService / thread pools      (TransactionManager.java)
 *  5. AtomicInteger for lock-free counters(AuditLog.java)
 *  6. volatile for visibility guarantees  (BankAccount.java)
 *  7. CountDownLatch for coordination     (Main.java)
 *  8. BlockingQueue for producer-consumer (TransactionManager.java)
 * ============================================================
 */

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {

    public static void main(String[] args) throws InterruptedException {

        System.out.println("===========================================");
        System.out.println("   BANK TRANSACTION SIMULATOR STARTED");
        System.out.println("===========================================\n");

        // ── Step 1: Create shared audit log (thread-safe via AtomicInteger) ──
        AuditLog auditLog = new AuditLog();

        // ── Step 2: Open some bank accounts ──
        BankAccount alice = new BankAccount("Alice",   5000.00);
        BankAccount bob   = new BankAccount("Bob",     3000.00);
        BankAccount carol = new BankAccount("Carol",   7000.00);

        System.out.println("Initial balances:");
        System.out.println(alice);
        System.out.println(bob);
        System.out.println(carol);
        System.out.println();

        // ── Step 3: Create the transfer service (uses ReentrantLock) ──
        TransferService transferService = new TransferService(auditLog);

        // ── Step 4: Set up a fixed thread pool (simulates bank tellers) ──
        // Using a pool of 4 threads to handle concurrent transactions
        int TELLER_COUNT = 4;
        ExecutorService tellerPool = Executors.newFixedThreadPool(TELLER_COUNT);

        // ── Step 5: CountDownLatch — wait for ALL transactions to finish
        //    before printing the final summary
        int TOTAL_TRANSACTIONS = 8;
        CountDownLatch latch = new CountDownLatch(TOTAL_TRANSACTIONS);

        System.out.println("Submitting " + TOTAL_TRANSACTIONS + " concurrent transactions...\n");

        // ── Step 6: Submit transactions concurrently ──
        // Each Runnable is a task given to the thread pool.
        // The pool decides which thread runs which task.

        tellerPool.submit(new BankWorker("T1", alice, bob,   500.00, transferService, latch));
        tellerPool.submit(new BankWorker("T2", bob,   carol, 200.00, transferService, latch));
        tellerPool.submit(new BankWorker("T3", carol, alice, 900.00, transferService, latch));
        tellerPool.submit(new BankWorker("T4", alice, carol, 150.00, transferService, latch));
        tellerPool.submit(new BankWorker("T5", bob,   alice, 750.00, transferService, latch));
        tellerPool.submit(new BankWorker("T6", carol, bob,   300.00, transferService, latch));
        tellerPool.submit(new BankWorker("T7", alice, bob,  1200.00, transferService, latch)); // may fail (insufficient funds)
        tellerPool.submit(new BankWorker("T8", bob,   carol,  50.00, transferService, latch));

        // ── Step 7: Block the main thread until all tasks signal "done" ──
        // latch.await() pauses here; each worker calls latch.countDown() when done
        boolean allDone = latch.await(10, TimeUnit.SECONDS);

        if (!allDone) {
            System.out.println("[WARN] Some transactions timed out!");
        }

        // ── Step 8: Graceful shutdown — no new tasks, finish running ones ──
        tellerPool.shutdown();
        tellerPool.awaitTermination(5, TimeUnit.SECONDS);

        // ── Step 9: Print final state ──
        System.out.println("\n===========================================");
        System.out.println("   FINAL BALANCES");
        System.out.println("===========================================");
        System.out.println(alice);
        System.out.println(bob);
        System.out.println(carol);

        System.out.println("\n===========================================");
        System.out.println("   AUDIT SUMMARY");
        System.out.println("===========================================");
        auditLog.printSummary();
    }
}
