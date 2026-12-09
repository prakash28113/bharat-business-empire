package in.bharatempire.game;

/** Monotonic, opt-in foreground timing. No event is queued while disabled. */
final class OwnerTelemetryGate {
    interface Sink { void session(); void foregroundMillis(long amount); }
    private static final long CHECKPOINT_MS = 60_000L;
    private boolean optedIn, foreground;
    private long start = -1L;

    void setOptIn(boolean allowed, long now, Sink sink) {
        if (optedIn == allowed) return;
        optedIn = allowed;
        start = allowed && foreground ? now : -1L;
        if (start >= 0) sink.session();
    }

    void setForeground(boolean shown, long now, Sink sink) {
        if (foreground == shown) return;
        if (!shown) flush(now, sink);
        foreground = shown;
        start = shown && optedIn ? now : -1L;
        if (start >= 0) sink.session();
    }

    void tick(long now, Sink sink) {
        if (start >= 0 && now >= start && now - start >= CHECKPOINT_MS) flush(now, sink);
    }

    private void flush(long now, Sink sink) {
        if (!optedIn || start < 0) return;
        if (now > start) sink.foregroundMillis(now - start);
        if (now >= start) start = now;
    }
}
