package in.bharatempire.game;

import android.app.Activity;

/** QA build: no Google services, analytics is off so device tests stay offline and deterministic. */
final class Analytics {
    private Analytics() {}
    static void init(Activity activity) {}
    static void event(String name, Object... keyValues) {}
    static void levelUp(int level) {}
}
