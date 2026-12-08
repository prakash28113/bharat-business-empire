package in.bharatempire.game;

import android.app.Activity;

/** QA build: a fake rewarded ad that pays out immediately, so device tests are deterministic and offline. */
final class Ads {
    interface Reward { void granted(); void unavailable(); default void dismissed() {} }
    static final boolean TEST_MODE = true;
    static boolean available = true;
    static int shown;
    static boolean dismissNextForTest;
    private Ads() {}
    static void init(Activity activity) {}
    static boolean ready() { return available; }
    static boolean privacyOptionsRequired() { return false; }
    static void showPrivacyOptions(Activity activity) {}
    static void show(Activity activity, Reward reward) { shown++; if (!available) reward.unavailable(); else if(dismissNextForTest){dismissNextForTest=false;reward.dismissed();} else reward.granted(); }
}
