package in.bharatempire.game;

import java.util.concurrent.atomic.AtomicLong;

/** Fences a queued Play manager ownership snapshot against later reads and purchases. */
final class ManagerRestoreFence {
    private final AtomicLong epoch = new AtomicLong();
    long beginRestore() { return epoch.incrementAndGet(); }
    void notePurchase() { epoch.incrementAndGet(); }
    boolean isCurrent(long ticket) { return epoch.get() == ticket; }
}
