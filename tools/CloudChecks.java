package in.bharatempire.game;

import java.util.*;

/** Host checks for the cloud-save merge rules: never lose progress, never overwrite silently. */
public class CloudChecks {
    static int pass;
    static long SYNC = 0;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError(m); pass++; }

    static Map<String, String> save(int prestige, double xp, long saved, int mask, int shops) {
        Map<String, Object> m = new HashMap<>();
        m.put("prestige", prestige); m.put("xp", Double.doubleToRawLongBits(xp)); m.put("saved", saved); m.put("rewardMask", mask);
        for (int i = 0; i < shops; i++) m.put("b" + i, 1);
        return SaveCodec.normalize(m, 1_000_000L);
    }

    public static void main(String[] args) throws Exception {
        long t = 1_700_000_000_000L;
        Map<String, String> fresh = save(0, 0, t, 0, 0), mid = save(0, 5000, t, 0, 3), later = save(1, 10, t, 0, 1);

        ok(CloudMerge.decide(mid, null, SYNC) == CloudMerge.Decision.UPLOAD, "No cloud save: upload this phone");
        ok(CloudMerge.decide(fresh, mid, SYNC) == CloudMerge.Decision.ASK_RESTORE, "New phone, cloud ahead: ask, never silent");
        ok(CloudMerge.decide(mid, fresh, SYNC) == CloudMerge.Decision.ASK_RESTORE, "XP alone is not permission to upload");
        ok(CloudMerge.decide(mid, later, SYNC) == CloudMerge.Decision.ASK_RESTORE, "Higher prestige beats more experience");
        ok(CloudMerge.decide(later, mid, SYNC) == CloudMerge.Decision.ASK_RESTORE, "Prestige alone is not permission to upload");

        // Equal progress is only pushed silently over this phone's own earlier upload (same revision stamp).
        mid.put("rev", "7"); SYNC = 7;
        Map<String, String> same = save(0, 5000, t, 0, 3), sameLater = save(0, 5000, t + 120_000L, 0, 3), sameSoon = save(0, 5000, t + 30_000L, 0, 3);
        ok(CloudMerge.decide(same, mid, SYNC) == CloudMerge.Decision.SAME, "Equal saves: nothing to do");
        ok(CloudMerge.decide(sameLater, mid, SYNC) == CloudMerge.Decision.SAME, "A later storage timestamp alone does not warrant an upload");
        ok(CloudMerge.decide(sameSoon, mid, SYNC) == CloudMerge.Decision.SAME, "Equal progress, saved within a minute: leave it");

        Map<String,String> changed = save(0,5000,t+1000,0,4);
        ok(CloudMerge.decide(changed,mid,SYNC) == CloudMerge.Decision.UPLOAD,"Reviewed revision can accept genuine local changes");
        ok(!CloudMerge.matchesExpected(new byte[]{1},new byte[]{2}),"Writes must reject newly changed remote bytes");
        ok(CloudMerge.matchesExpected(null,new byte[0]),"Empty slots are equivalent");

        SYNC = 0;
        // Another phone saved the same progress with different holdings: ask, never upload.
        Map<String, String> otherPhone = save(0, 5000, t, 0, 3); otherPhone.put("rev", "9");
        ok(CloudMerge.decide(save(0, 5000, t + 600_000L, 0, 4), otherPhone, 7) == CloudMerge.Decision.ASK_RESTORE, "Same XP, other phone differs, this phone saved later: ask");
        ok(CloudMerge.decide(save(0, 5000, t + 600_000L, 0, 3), otherPhone, 7) == CloudMerge.Decision.SAME, "Same XP, same holdings: nothing to do");

        // Reward claims survive both ways.
        Map<String, String> localClaims = save(0, 100, t, 0b00101, 1), cloudClaims = save(0, 9000, t, 0b01010, 2);
        ok(CloudMerge.mergedRewardMask(localClaims, cloudClaims) == 0b01111, "Claims from both phones are kept");
        ok(CloudMerge.mergedRewardMask(localClaims, null) == 0b00101, "No cloud save: own claims only");
        Map<String, String> back = CloudMerge.restored(localClaims, cloudClaims);
        ok(back.get("xp").equals(cloudClaims.get("xp")) && CloudMerge.rewardMask(back) == 0b01111, "Restore takes the cloud save and keeps local claims");
        ok(CloudMerge.rewardMask(cloudClaims) == 0b01010, "Restore does not edit the cloud map it was given");

        // A restored save round-trips through the real codec.
        Map<String, String> round = SaveCodec.decode(SaveCodec.encode(back, t), t);
        ok(CloudMerge.rewardMask(round) == 0b01111 && CloudMerge.xp(round) == 9000, "Restored save survives encode and decode");

        ok(CloudMerge.progressValue(later) > CloudMerge.progressValue(mid), "Progress value follows prestige");
        ok(CloudMerge.progressValue(mid) > CloudMerge.progressValue(fresh), "Progress value follows experience");
        ok(CloudMerge.businesses(mid) == 3 && CloudMerge.businesses(fresh) == 0, "Business count for the prompt");
        ok(CloudMerge.summary(mid, java.text.DateFormat.getDateInstance()).contains("3 businesses"), "Summary text");
        System.out.println("CloudChecks PASS: " + pass);
    }
}
