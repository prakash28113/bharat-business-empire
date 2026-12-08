package in.bharatempire.game;

import java.util.Map;

/**
 * Rules for choosing between this phone's save and the cloud save. No Android dependencies, so it is host-testable.
 * Both inputs are normalized maps from {@link SaveCodec}. Never infer authority from XP or wall time.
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

    static final String CHANGED = "cloud changed";

    /** Only an empty slot or our last acknowledged cloud revision can be uploaded silently. */
    static Decision decide(Map<String, String> local, Map<String, String> cloud, long syncedRev) {
        if (cloud == null) return Decision.UPLOAD;
        if (equivalent(local, cloud)) return Decision.SAME;
        if (!preservesReceipts(local,cloud)||!MumbaiProgressCapsule.doesNotOmitDistrict(local,cloud)) return Decision.ASK_RESTORE;
        if (rev(cloud) != 0 && rev(cloud) == syncedRev) {
            return compare(local, cloud) < 0 ? Decision.ASK_RESTORE : Decision.UPLOAD;
        }
        return Decision.ASK_RESTORE;
    }

    /** The provider choice is not permission to overwrite the chosen copy with this phone. */
    static Decision afterChoosingCloudVersion(Map<String,String> local,Map<String,String> chosen){
        return chosen!=null&&equivalent(local,chosen)?Decision.SAME:Decision.ASK_RESTORE;
    }

    static long rev(Map<String, String> s) { return num(s, "rev"); }

    /** Ignore storage timestamps, but keep cash, debts, items, purchases, and all game state. */
    static boolean equivalent(Map<String, String> a, Map<String, String> b) {
        for (Map.Entry<String, String> e : a.entrySet()) {
            String key = e.getKey();
            if ("packTokens".equals(key)) {
                if (!preservesReceipts(a,b)||!preservesReceipts(b,a))return false;
            } else if (!"saved".equals(key) && !"rev".equals(key) && !MumbaiProgressCapsule.APPLY_KEY.equals(key) && !java.util.Objects.equals(e.getValue(), b.get(key))) return false;
        }
        for (String key : b.keySet()) {
            if (!"saved".equals(key) && !"rev".equals(key) && !MumbaiProgressCapsule.APPLY_KEY.equals(key) && !a.containsKey(key)) return false;
        }
        return true;
    }

    /** Write only over the exact bytes read at reconciliation. Null/empty mean the same empty slot. */
    static boolean matchesExpected(byte[] expected, byte[] actual) {
        boolean emptyExpected = expected == null || expected.length == 0;
        boolean emptyActual = actual == null || actual.length == 0;
        return emptyExpected ? emptyActual : !emptyActual && java.util.Arrays.equals(expected, actual);
    }

    /** Never discard a known paid receipt, and never merge ledgers without their awarded state. */
    static boolean preservesReceipts(Map<String,String> retained,Map<String,String> replaced){
        return replaced==null||(retained!=null&&PurchaseTokens.covers(retained.get("packTokens"),replaced.get("packTokens")));
    }

    /** Reward claims are one-way: a claim made on either phone stays claimed. */
    static int mergedRewardMask(Map<String, String> local, Map<String, String> cloud) {
        return rewardMask(local) | (cloud == null ? 0 : rewardMask(cloud));
    }

    /** The save to write when the player accepts the cloud save: the cloud save, keeping every reward claimed here. */
    static Map<String, String> restored(Map<String, String> local, Map<String, String> cloud) {
        return restored(local,cloud,null);
    }

    static Map<String, String> restored(Map<String, String> local, Map<String, String> cloud,
                                       MumbaiProgressCapsule.RestoreChoice choice) {
        if(!preservesReceipts(cloud,local))throw new IllegalArgumentException("Keep both purchase histories");
        boolean different=!MumbaiProgressCapsule.compatibleDistrictCopies(local,cloud);
        if(different&&(choice==null||!choice.matches(local,cloud)))
            throw new IllegalArgumentException("Keep both Mumbai district histories");
        Map<String, String> out = new java.util.TreeMap<>(cloud);
        // Only this app's explicit local selection can schedule a district replacement.
        out.remove(MumbaiProgressCapsule.APPLY_KEY);
        out.put("rewardMask", Integer.toString(mergedRewardMask(local, cloud)));
        MumbaiProgressCapsule.keepLocalIfOmitted(local,out);
        if(different)out.put(MumbaiProgressCapsule.APPLY_KEY,"1");
        return out;
    }

    /** A progress hint for the Play Games display, never used here to resolve a conflict automatically. */
    static long progressValue(Map<String, String> s) {
        return prestige(s) * 1000L + (long) (Math.max(0, Math.log10(Math.max(0, xp(s)) + 1)) * 10);
    }

    /** Short line shown in the restore prompt and in the cloud description. */
    static String summary(Map<String, String> s, java.text.DateFormat date) {
        return businesses(s) + " businesses · prestige " + prestige(s) + " · saved " + date.format(new java.util.Date(saved(s)));
    }
}
