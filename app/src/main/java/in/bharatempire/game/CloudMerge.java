package in.bharatempire.game;

import java.util.Map;

/**
 * Rules for choosing between this phone's save and the cloud save. No Android dependencies, so it is host-testable.
 * Both inputs are normalized maps from {@link SaveCodec}. A cloud save is never replaced unless this phone is
 * clearly ahead, and this phone's save is never replaced unless the player says so.
 */
final class CloudMerge {
    enum Decision { UPLOAD, SAME, ASK_RESTORE }
    private CloudMerge() {}

    static int prestige(Map<String, String> s) { return (int) num(s, "prestige"); }
    static double xp(Map<String, String> s) { return Double.longBitsToDouble(num(s, "xp")); }
    static double cash(Map<String, String> s) { return Double.longBitsToDouble(num(s, "cash")); }
    static long saved(Map<String, String> s) { return num(s, "saved"); }
    static int rewardMask(Map<String, String> s) { return (int) num(s, "rewardMask"); }
    static int businesses(Map<String, String> s) { int n = 0; for (int i = 0; i < Simulation.BUSINESSES; i++) if (num(s, "b" + i) > 0) n++; return n; }

    private static long num(Map<String, String> s, String key) {
        try { String v = s.get(key); return v == null ? 0 : Long.parseLong(v); } catch (NumberFormatException e) { return 0; }
    }

    /** Orders saves by progress: prestige first, then experience. Positive when a is further along than b. */
    static int compare(Map<String, String> a, Map<String, String> b) {
        int p = Integer.compare(prestige(a), prestige(b));
        if (p != 0) return p;
        double xa = xp(a), xb = xp(b);
        if (Math.abs(xa - xb) <= Math.max(1e-9, Math.max(Math.abs(xa), Math.abs(xb)) * 1e-9)) return 0;
        return xa > xb ? 1 : -1;
    }

    /** What to do on this launch. A missing cloud save means upload; a cloud save that is ahead means ask first. */
    static Decision decide(Map<String, String> local, Map<String, String> cloud) {
        if (cloud == null) return Decision.UPLOAD;
        int c = compare(local, cloud);
        if (c < 0) return Decision.ASK_RESTORE;
        if (c > 0) return Decision.UPLOAD;
        // Same progress: only push if this phone saved clearly later (cash, tax and other small changes).
        return saved(local) > saved(cloud) + 60_000L ? Decision.UPLOAD : Decision.SAME;
    }

    /** Reward claims are one-way: a claim made on either phone stays claimed. */
    static int mergedRewardMask(Map<String, String> local, Map<String, String> cloud) {
        return rewardMask(local) | (cloud == null ? 0 : rewardMask(cloud));
    }

    /** The save to write when the player accepts the cloud save: the cloud save, keeping every reward claimed here. */
    static Map<String, String> restored(Map<String, String> local, Map<String, String> cloud) {
        Map<String, String> out = new java.util.TreeMap<>(cloud);
        out.put("rewardMask", Integer.toString(mergedRewardMask(local, cloud)));
        return out;
    }

    /** Monotonic number Play Games uses to pick the better of two uploads made at the same time on different phones. */
    static long progressValue(Map<String, String> s) {
        return prestige(s) * 1000L + (long) (Math.max(0, Math.log10(Math.max(0, xp(s)) + 1)) * 10);
    }

    /** Short line shown in the restore prompt and in the cloud description. */
    static String summary(Map<String, String> s, java.text.DateFormat date) {
        return businesses(s) + " businesses · prestige " + prestige(s) + " · saved " + date.format(new java.util.Date(saved(s)));
    }
}
