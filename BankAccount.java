package src;

/**
 * ============================================================
 * BankAccount.java — Thread-Safe Bank Account
 * ============================================================
 * CONCEPTS DEMONSTRATED:
 *   • synchronized methods   — only one thread can call deposit()
 *                              or withdraw() on THIS account at a time
 *   • volatile keyword       — ensures `balance` reads are always
 *                              fresh from main memory, not a CPU cache
 *   • Object-level locking   — Java locks on `this` for synchronized methods
 * ============================================================
 */
public class BankAccount {

    private final String owner;

    /**
     * volatile: every thread always reads the latest written value.
     * Without volatile, a thread might see a stale cached copy.
     * NOTE: volatile alone isn't enough for compound operations (read-modify-write),
     * which is why we ALSO use synchronized methods below.
     */
    private volatile double balance;

    // A unique ID for each account (purely for display)
    private final String accountId;

    public BankAccount(String owner, double initialBalance) {
        this.owner     = owner;
        this.balance   = initialBalance;
        this.accountId = "ACC-" + owner.toUpperCase().charAt(0) + (int)(Math.random() * 9000 + 1000);
    }

    // ── DEPOSIT ──────────────────────────────────────────────
    /**
     * synchronized: only ONE thread can execute this method on
     * this particular account object at a time. Other threads
     * calling deposit() or withdraw() on the SAME account will
     * block until the lock is released.
     */
    public synchronized boolean deposit(double amount) {
        if (amount <= 0) {
            System.out.println("  [" + owner + "] ✗ Invalid deposit amount: " + amount);
            return false;
        }

        // This read-then-write is safe because we hold the lock
        double oldBalance = this.balance;
        this.balance += amount;

        System.out.printf("  [%s] ↑ Deposit  +$%.2f  |  $%.2f → $%.2f%n",
                owner, amount, oldBalance, this.balance);
        return true;
    }

    // ── WITHDRAW ─────────────────────────────────────────────
    /**
     * Also synchronized — shares the same object lock as deposit().
     * This prevents a situation where deposit() and withdraw()
     * run simultaneously and corrupt the balance.
     */
    public synchronized boolean withdraw(double amount) {
        if (amount <= 0) {
            System.out.println("  [" + owner + "] ✗ Invalid withdrawal amount: " + amount);
            return false;
        }

        // Check funds INSIDE the synchronized block — no race condition here
        if (this.balance < amount) {
            System.out.printf("  [%s] ✗ Insufficient funds: requested $%.2f, available $%.2f%n",
                    owner, amount, this.balance);
            return false;
        }

        double oldBalance = this.balance;
        this.balance -= amount;

        System.out.printf("  [%s] ↓ Withdraw -$%.2f  |  $%.2f → $%.2f%n",
                owner, amount, oldBalance, this.balance);
        return true;
    }

    // ── GETTERS ──────────────────────────────────────────────

    /**
     * synchronized getter — ensures we read a consistent value
     * even if another thread is mid-way through a deposit/withdraw
     */
    public synchronized double getBalance() {
        return balance;
    }

    public String getOwner() {
        return owner;
    }

    public String getAccountId() {
        return accountId;
    }

    @Override
    public String toString() {
        return String.format("  %s (%s) — Balance: $%.2f", owner, accountId, balance);
    }
}
