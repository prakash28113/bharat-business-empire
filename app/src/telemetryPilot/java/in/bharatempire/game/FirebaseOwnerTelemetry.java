package in.bharatempire.game;

import android.content.Context;
import android.os.Bundle;
import android.util.AtomicFile;
import com.google.firebase.FirebaseApp;
import com.google.firebase.analytics.FirebaseAnalytics;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.EnumMap;

public final class FirebaseOwnerTelemetry implements OwnerTelemetryBridge {
    private final AtomicFile consent;
    private final FirebaseAnalytics analytics;
    private boolean allowed;

    public FirebaseOwnerTelemetry(Context context) {
        consent = new AtomicFile(new File(context.getNoBackupFilesDir(), "telemetry-permission"));
        analytics = FirebaseApp.getApps(context).isEmpty() ? null : FirebaseAnalytics.getInstance(context);
        if (analytics != null) configure(readConsent());
    }

    private boolean readConsent() {
        try { return java.util.Arrays.equals(consent.readFully(), new byte[]{1}); }
        catch (IOException | SecurityException ignored) { return false; }
    }

    private void configure(boolean enable) {
        var values = new EnumMap<FirebaseAnalytics.ConsentType,FirebaseAnalytics.ConsentStatus>(FirebaseAnalytics.ConsentType.class);
        for (var kind : FirebaseAnalytics.ConsentType.values()) values.put(kind, FirebaseAnalytics.ConsentStatus.DENIED);
        if (enable) values.put(FirebaseAnalytics.ConsentType.ANALYTICS_STORAGE, FirebaseAnalytics.ConsentStatus.GRANTED);
        if (!enable) analytics.setAnalyticsCollectionEnabled(false);
        analytics.setConsent(values);
        if (enable) analytics.setAnalyticsCollectionEnabled(true);
        allowed = enable;
    }

    @Override public boolean available() { return analytics != null; }
    @Override public boolean optedIn() { return available() && allowed; }
    @Override public boolean setOptIn(boolean enable) {
        if (!available()) return false;
        if (!enable) {
            configure(false);
            analytics.resetAnalyticsData();
        }
        FileOutputStream out = null;
        try {
            out = consent.startWrite();
            out.write(enable ? 1 : 0);
            consent.finishWrite(out);
        } catch (IOException | SecurityException error) {
            if (out != null) consent.failWrite(out);
            if (!enable) consent.delete();
            return false;
        }
        if (enable) configure(true);
        return true;
    }
    @Override public void session() {
        if (optedIn()) analytics.logEvent("gt_pilot_open", null);
    }
    @Override public void foregroundMillis(long amount) {
        if (!optedIn() || amount <= 0) return;
        Bundle payload = new Bundle();
        payload.putLong("foreground_ms", amount);
        analytics.logEvent("gt_foreground_time", payload);
    }
}
