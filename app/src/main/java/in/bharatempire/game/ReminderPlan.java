package in.bharatempire.game;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * Pure planner for the optional reminders (no Android classes, so it is checked on the host).
 * It reads the game state when the player leaves and returns at most one notification per kind:
 * tijori full, tax bill due soon, shop about to close for unpaid tax, and a festival that is about to start.
 * It never changes the game; it only decides what to say and when.
 */
final class ReminderPlan {
    static final int TIJORI = 0, TAX_DUE = 1, TAX_CLOSE = 2, FESTIVAL = 3, COMEBACK = 4, DAILY = 5, LOAN_DUE = 6, KINDS = 7;
    static final long MIN = 60_000L, HOUR = 3_600_000L, WARN = 12 * HOUR, LEAD_MIN = 10 * MIN, HORIZON = 4 * 24 * HOUR, FESTIVAL_LOOKAHEAD_DAYS = 14;
    static final int QUIET_FROM = 22, QUIET_TO = 8, FESTIVAL_HOUR = 10, DAILY_HOUR = 9;
    static final long COMEBACK_AFTER = 3 * HOUR;
    private ReminderPlan() {}

    static final class Item {
        final int kind; final long at; final String title, text;
        Item(int kind, long at, String title, String text) { this.kind = kind; this.at = at; this.title = title; this.text = text; }
    }

    /** Moves a time out of the quiet hours (22:00 to 08:00 local) to 08:00, unless that would be later than {@code latest}. */
    static long outOfQuiet(long at, long latest, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(at);
        int h = c.get(Calendar.HOUR_OF_DAY);
        if (h >= QUIET_TO && h < QUIET_FROM) return at;
        if (h >= QUIET_FROM) c.add(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, QUIET_TO); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        long shifted = c.getTimeInMillis();
        return shifted <= latest ? shifted : at;
    }

    static String hours(long ms) {
        long h = Math.round(ms / (double) HOUR);
        return h <= 0 ? "less than an hour" : h == 1 ? "about 1 hour" : "about " + h + " hours";
    }

    /**
     * @param tijoriDelayMs how long the shops can earn while the player is away (the offline cap)
     * @param owned businesses owned per type (index = business id)
     */
    static List<Item> plan(long now, long tijoriDelayMs, int[] owned, String[] names, Tax.Book book, TimeZone tz) {
        return plan(now, tijoriDelayMs, owned, names, book, tz, null);
    }

    /** @param loanDueAt when each open, not yet late loan falls due (epoch ms), or null */
    static List<Item> plan(long now, long tijoriDelayMs, int[] owned, String[] names, Tax.Book book, TimeZone tz, long[] loanDueAt) {
        List<Item> out = new ArrayList<>();
        boolean any = false;
        for (int n : owned) if (n > 0) any = true;
        if (!any) return out;

        long tAt = now + Math.max(MIN, tijoriDelayMs);
        out.add(new Item(TIJORI, outOfQuiet(tAt, Long.MAX_VALUE, tz), "Your tijori is full, Seth!", "Your shops earned all they can while you were away. Come and collect."));

        // A gentle comeback nudge a few hours after the player leaves (earlier than the tijori), outside quiet hours.
        long cAt = outOfQuiet(now + COMEBACK_AFTER, Long.MAX_VALUE, tz);
        if (cAt < tAt - 30 * MIN) out.add(new Item(COMEBACK, cAt, "Your shops are busy, Seth", "Money is piling up in your tijori. Come and collect it."));

        // The daily gift: next 09:00 local, at least an hour from now.
        Calendar d = Calendar.getInstance(tz);
        d.setTimeInMillis(now + HOUR);
        if (d.get(Calendar.HOUR_OF_DAY) >= DAILY_HOUR) d.add(Calendar.DAY_OF_MONTH, 1);
        d.set(Calendar.HOUR_OF_DAY, DAILY_HOUR); d.set(Calendar.MINUTE, 0); d.set(Calendar.SECOND, 0); d.set(Calendar.MILLISECOND, 0);
        out.add(new Item(DAILY, d.getTimeInMillis(), "Your daily gift is waiting", "Open the game and claim today's gift, Seth."));

        // Loans: warn a few hours before the earliest due loan.
        if (loanDueAt != null) {
            long best = Long.MAX_VALUE;
            for (long due : loanDueAt) if (due > now + LEAD_MIN && due < best) best = due;
            if (best != Long.MAX_VALUE && best - now <= HORIZON) {
                long at = outOfQuiet(Math.max(best - 3 * HOUR, now + LEAD_MIN), best - HOUR, tz);
                out.add(new Item(LOAN_DUE, at, "A loan is due soon", "Repay it in " + hours(best - at) + " to avoid the late fee."));
            }
        }

        long dueAt = Long.MAX_VALUE, dueDeadline = 0, closeAt = Long.MAX_VALUE, closeDeadline = 0;
        String dueName = "", closeName = "";
        int n = Math.min(book.businesses(), Math.min(owned.length, names.length));
        for (int j = 0; j < n; j++) {
            if (owned[j] <= 0) continue;
            for (int k = 0; k < book.count(j); k++) {
                long issued = book.issuedAt[j][k];
                if (!Tax.open(book.principal[j][k], issued)) continue;
                long due = Tax.dueAt(issued), close = Tax.suspendAt(issued);
                if (due > now && due - now <= HORIZON) { long a = Math.max(due - WARN, now + LEAD_MIN); if (a < dueAt) { dueAt = a; dueDeadline = due; dueName = names[j]; } }
                if (close > now && close - now <= HORIZON) { long a = Math.max(close - WARN, now + LEAD_MIN); if (a < closeAt) { closeAt = a; closeDeadline = close; closeName = names[j]; } }
            }
            // A bill that will be issued while the player is away, if profit has accrued.
            if (book.next[j] > now && book.accrued[j] * Tax.rate(j) >= 1) {
                long due = Tax.dueAt(book.next[j]);
                if (due - now <= HORIZON) { long a = Math.max(due - WARN, now + LEAD_MIN); if (a < dueAt) { dueAt = a; dueDeadline = due; dueName = names[j]; } }
            }
        }
        if (dueAt != Long.MAX_VALUE) {
            long at = outOfQuiet(dueAt, dueDeadline - 2 * HOUR, tz);
            out.add(new Item(TAX_DUE, at, "Tax bill due soon", dueName + " tax is due in " + hours(dueDeadline - at) + ". Pay on time to avoid the late fee."));
        }
        if (closeAt != Long.MAX_VALUE) {
            long at = outOfQuiet(closeAt, closeDeadline - 2 * HOUR, tz);
            out.add(new Item(TAX_CLOSE, at, "Shop about to close", closeName + " shuts in " + hours(closeDeadline - at) + " if its tax stays unpaid."));
        }

        Item fest = nextFestival(now, tz);
        if (fest != null) out.add(fest);
        return out;
    }

    /** The first festival that starts within the next two weeks (not one already running), announced at 10:00 local on its first day. */
    static Item nextFestival(long now, TimeZone tz) {
        Calendar today = Calendar.getInstance(tz);
        today.setTimeInMillis(now);
        long best = Long.MAX_VALUE; int bestIdx = -1;
        for (int y = 0; y <= 1; y++) {
            for (int i = 0; i < Shop.FESTIVALS.length; i++) {
                Calendar s = Calendar.getInstance(tz);
                s.clear();
                s.set(today.get(Calendar.YEAR) + y, Shop.FESTIVALS[i][0] - 1, Shop.FESTIVALS[i][1], FESTIVAL_HOUR, 0, 0);
                long at = s.getTimeInMillis();
                if (at > now + LEAD_MIN && at - now <= FESTIVAL_LOOKAHEAD_DAYS * 24 * HOUR && at < best) { best = at; bestIdx = i; }
            }
        }
        if (bestIdx < 0) return null;
        return new Item(FESTIVAL, best, Shop.FESTIVAL_NAMES[bestIdx] + " has started!", "Hustles pay 25% more during the festival. Come and play.");
    }
}
