package in.bharatempire.game;

import android.app.Activity;
import android.content.Context;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

/** Rewarded ads through Google AdMob. Ad unit comes from the build (Google's public test unit unless a real one is set via CI secrets). */
final class Ads {
    interface Reward { void granted(); void unavailable(); }
    static final boolean TEST_MODE = BuildConfig.ADMOB_TEST;
    private static RewardedAd ad;
    private static boolean loading, started;
    private Ads() {}

    static void init(Activity activity) {
        if (started) return;
        started = true;
        Context app = activity.getApplicationContext();
        new Thread(() -> MobileAds.initialize(app, status -> activity.runOnUiThread(() -> load(app))), "ads-init").start();
    }

    static boolean ready() { return ad != null; }

    static void load(Context context) {
        if (ad != null || loading) return;
        loading = true;
        RewardedAd.load(context, BuildConfig.ADMOB_REWARDED, new AdRequest.Builder().build(), new RewardedAdLoadCallback() {
            @Override public void onAdLoaded(RewardedAd loaded) { ad = loaded; loading = false; }
            @Override public void onAdFailedToLoad(LoadAdError error) { loading = false; }
        });
    }

    static void show(Activity activity, Reward reward) {
        RewardedAd shown = ad;
        Context app = activity.getApplicationContext();
        if (shown == null) { reward.unavailable(); load(app); return; }
        ad = null;
        final boolean[] earned = {false};
        shown.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override public void onAdDismissedFullScreenContent() { if (earned[0]) reward.granted(); load(app); }
            @Override public void onAdFailedToShowFullScreenContent(AdError error) { reward.unavailable(); load(app); }
        });
        shown.show(activity, item -> earned[0] = true);
    }
}
