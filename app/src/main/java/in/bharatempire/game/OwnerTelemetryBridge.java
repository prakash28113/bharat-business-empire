package in.bharatempire.game;

import android.content.Context;

/** Only the explicitly selected isolated debug variant includes an implementation. */
interface OwnerTelemetryBridge extends OwnerTelemetryGate.Sink {
    boolean available();
    boolean optedIn();
    boolean setOptIn(boolean allowed);

    static OwnerTelemetryBridge load(Context context) {
        if (BuildConfig.DEBUG && BuildConfig.OWNER_TELEMETRY_PILOT
                && "in.gullytycoon.game.qa.telemetry".equals(context.getPackageName())) {
            try {
                return (OwnerTelemetryBridge) Class.forName("in.bharatempire.game.FirebaseOwnerTelemetry")
                        .getConstructor(Context.class).newInstance(context.getApplicationContext());
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // The game can still run offline when Analytics is unavailable.
            }
        }
        return new OwnerTelemetryBridge() {
            public boolean available() { return false; }
            public boolean optedIn() { return false; }
            public boolean setOptIn(boolean allowed) { return false; }
            public void session() {}
            public void foregroundMillis(long amount) {}
        };
    }
}
