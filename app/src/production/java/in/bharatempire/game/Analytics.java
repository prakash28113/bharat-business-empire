package in.bharatempire.game;

import android.app.Activity;
import android.os.Bundle;
import com.google.firebase.analytics.FirebaseAnalytics;

/**
 * Firebase Analytics for the store build. Anonymous usage events only: no names, no contacts, no location, no save contents.
 * Does nothing (and never crashes) when google-services.json was not part of the build.
 */
final class Analytics {
    private static FirebaseAnalytics fa;
    private Analytics() {}

    static void init(Activity activity) {
        try {
            fa = FirebaseAnalytics.getInstance(activity.getApplicationContext());
            fa.setAnalyticsCollectionEnabled(true);
        } catch (Throwable t) { fa = null; }
    }

    /** event("business_buy", "business", "Chai Stall", "units", 1): key/value pairs, values are text or numbers. */
    static void event(String name, Object... keyValues) {
        if (fa == null) return;
        try {
            Bundle b = new Bundle();
            for (int i = 0; i + 1 < keyValues.length; i += 2) {
                String k = String.valueOf(keyValues[i]);
                Object v = keyValues[i + 1];
                if (v instanceof Number) b.putDouble(k, ((Number) v).doubleValue());
                else b.putString(k, String.valueOf(v));
            }
            fa.logEvent(name, b);
        } catch (Throwable ignored) {}
    }

    static void levelUp(int level) { event(FirebaseAnalytics.Event.LEVEL_UP, FirebaseAnalytics.Param.LEVEL, level); }
}
