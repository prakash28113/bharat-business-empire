import java.util.*;

/**
 * Design check for the proposed connected-progression gates (nothing here touches game code).
 * Exhaustively tests every possible set of owned businesses (2^12 = 4096 legacy saves):
 *  1. Grandfathering: owning business N counts as completing every milestone below N, so no business below
 *     the highest one owned is ever newly blocked.
 *  2. Reachability: from every possible owned set, the player can still reach all 12 businesses (no deadlock).
 *  3. Monotonic: owning more never turns a satisfied requirement unsatisfied (nothing relocks).
 *  4. Acyclic: every hard prerequisite (a specific business) has a lower ID.
 * Counting requirements (own N types) only ever count owned types, so they cannot create a cycle.
 */
public class GateCompatibilityCheck {
    static final int N = 12;
    static final int[] INDUSTRY = {0, 1, 0, 2, 3, 4, 5, 1, 6, 7, 8, 9};
    /** Hard prerequisites (specific businesses that must be owned for the gate's tasks to be doable). */
    static final int[][] HARD = {{}, {0}, {0, 1}, {0, 1, 2}, {}, {4}, {1, 3, 4}, {1, 4, 5}, {5}, {}, {5}, {4, 8}};
    /** Minimum number of distinct business types owned. */
    static final int[] TYPES = {0, 0, 0, 3, 4, 5, 6, 0, 0, 0, 0, 0};

    static int count(int mask) { return Integer.bitCount(mask); }
    static int industries(int mask) { int s = 0; for (int i = 0; i < N; i++) if ((mask >> i & 1) != 0) s |= 1 << INDUSTRY[i]; return Integer.bitCount(s); }
    static int highest(int mask) { return mask == 0 ? -1 : 31 - Integer.numberOfLeadingZeros(mask); }
    /** Ownership part of gate j: everything the player must HAVE; tasks and purchases are then doable with time and cash. */
    static boolean gate(int mask, int j) {
        for (int p : HARD[j]) if ((mask >> p & 1) == 0) return false;
        if (count(mask) < TYPES[j]) return false;
        if (j == 9 && industries(mask) < 4) return false;
        return true;
    }
    static boolean grandfathered(int mask, int j) { return j < highest(mask) || gate(mask, j); }

    public static void main(String[] a) {
        int checks = 0;
        // 4. acyclic: hard prerequisites point to lower IDs
        for (int j = 0; j < N; j++) for (int p : HARD[j]) { if (p >= j) throw new AssertionError("prerequisite of " + j + " is not lower: " + p); checks++; }
        // 1 + 2 + 3 over every owned set
        for (int mask = 0; mask < (1 << N); mask++) {
            int hi = highest(mask);
            for (int j = 0; j < N; j++) {
                boolean owns = (mask >> j & 1) != 0;
                // 1. nothing below the highest owned business is blocked by the new design
                if (!owns && j < hi && !grandfathered(mask, j)) throw new AssertionError("blocked below highest: mask=" + mask + " j=" + j);
                checks++;
                // 3. monotonic: adding a business never makes a satisfied gate unsatisfied
                for (int k = 0; k < N; k++) if ((mask >> k & 1) == 0 && gate(mask, j) && !gate(mask | 1 << k, j)) throw new AssertionError("relock: mask=" + mask + " j=" + j);
            }
            // 2. reachability: keep buying any business whose gate is open (cash is assumed to come with time)
            int cur = mask; boolean moved = true;
            while (moved) { moved = false; for (int j = 0; j < N; j++) if ((cur >> j & 1) == 0 && grandfathered(cur, j)) { cur |= 1 << j; moved = true; } }
            if (cur != (1 << N) - 1) throw new AssertionError("deadlock from owned set " + Integer.toBinaryString(mask));
            checks++;
        }
        // fresh start must also reach everything WITHOUT grandfathering
        int cur = 0; boolean moved = true; List<Integer> order = new ArrayList<>();
        while (moved) { moved = false; for (int j = 0; j < N; j++) if ((cur >> j & 1) == 0 && gate(cur, j)) { cur |= 1 << j; order.add(j); moved = true; break; } }
        if (cur != (1 << N) - 1) throw new AssertionError("fresh start deadlock");
        System.out.println("PASS: " + checks + " assertions over all 4096 owned-business sets. Fresh-start unlock order " + order);
    }
}
