package src;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * ============================================================
 * TransferService.java — Deadlock-Safe Money Transfers
 * ============================================================
 * CONCEPTS DEMONSTRATED:
 *   • ReentrantLock       — explicit lock object, more flexible than synchronized
 *   • Lock ordering       — always acquire locks in a CONSISTENT order
 *                           (by account ID hash) to prevent deadlocks
 *   • tryLock()           — attempt to acquire without blocking forever
 *   • lock/unlock in try-finally — ensures lock is ALWAYS released
 *
 * WHY DEADLOCK CAN HAPPEN:
 *   Thread A holds lock(Alice) and waits for lock(Bob)
 *   Thread B holds lock(Bob)   and waits for lock(Alice)
 *   → Both wait forever = DEADLOCK
 *
 * SOLUTION: Always acquire the two locks in the same global order
 *   (e.g., lowest hashCode first). Now both threads compete for
 *   the same "first" lock, and only one proceeds at a time.
 * ============================================================
 */
public class TransferService {

    private final AuditLog auditLog;

    // Each BankAccount gets its own ReentrantLock stored here
    // In a real system these would be inside the account or a lock map
    private final ReentrantLock lockAlice = new ReentrantLock();
    private final ReentrantLock lockBob   = new ReentrantLock();
    private final ReentrantLock lockCarol = new ReentrantLock();

    public TransferService(AuditLog auditLog) {
        this.auditLog = auditLog;
    }

    /**
     * Transfers `amount` from `source` to `destination`.
     *
     * Uses lock ordering to prevent deadlock:
     *   We always lock the account with the smaller System.identityHashCode first.
     */
    public boolean transfer(String transactionId,
                            BankAccount source,
                            BankAccount destination,
                            double amount) {

        System.out.printf("%n[%s] 🔄 Transfer $%.2f from %s → %s (Thread: %s)%n",
                transactionId, amount,
                source.getOwner(), destination.getOwner(),
                Thread.currentThread().getName());  // shows which thread handles this

        // ── Determine lock acquisition ORDER to prevent deadlock ──
        // System.identityHashCode gives a unique integer per object instance
        int srcHash  = System.identityHashCode(source);
        int destHash = System.identityHashCode(destination);

        // The account with the LOWER hash is always locked FIRST
        Lock firstLock  = (srcHash <= destHash) ? getLock(source)      : getLock(destination);
        Lock secondLock = (srcHash <= destHash) ? getLock(destination)  : getLock(source);

        // ── Acquire both locks before touching any balance ──
        firstLock.lock();   // blocks until lock is free
        try {
            secondLock.lock();  // blocks until second lock is free
            try {

                // ── Both accounts are now exclusively locked ──
                // No other thread can touch either account until we unlock

                boolean withdrawn = source.withdraw(amount);

                if (!withdrawn) {
                    // Not enough funds — transaction fails cleanly
                    auditLog.recordFailure(transactionId, source.getOwner(),
                            destination.getOwner(), amount);
                    return false;
                }

                destination.deposit(amount);
                auditLog.recordSuccess(transactionId, source.getOwner(),
                        destination.getOwner(), amount);

                System.out.printf("[%s] ✔ Transfer complete%n", transactionId);
                return true;

            } finally {
                // ALWAYS release secondLock, even if an exception was thrown
                secondLock.unlock();
            }
        } finally {
            // ALWAYS release firstLock, even if an exception was thrown
            firstLock.unlock();
        }
    }

    /**
     * Maps a BankAccount to its dedicated ReentrantLock.
     * In a production system you'd use a ConcurrentHashMap<AccountId, Lock>.
     */
    private Lock getLock(BankAccount account) {
        // Simple name-based mapping for this demo
        switch (account.getOwner()) {
            case "Alice": return lockAlice;
            case "Bob":   return lockBob;
            default:      return lockCarol;
        }
    }
}
