package in.bharatempire.game;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

public class ReminderChecks {
    static int pass;
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError("FAIL: " + what); pass++; }
    static Calendar at(TimeZone tz, int y, int mo, int d, int h) { Calendar c = Calendar.getInstance(tz); c.clear(); c.set(y, mo - 1, d, h, 0, 0); return c; }
    static ReminderPlan.Item find(List<ReminderPlan.Item> l, int kind) { for (ReminderPlan.Item i : l) if (i.kind == kind) return i; return null; }

    public static void main(String[] a) {
        TimeZone ist = TimeZone.getTimeZone("Asia/Kolkata");
        String[] names = GameContent.BUSINESS_NAMES;
        int N = names.length;
        long now = at(ist, 2026, 6, 10, 12).getTimeInMillis();   // 12:00 local, no festival near
        int[] none = new int[N];
        check(ReminderPlan.plan(now, 8 * Tax.HOUR, none, names, new Tax.Book(N), ist).isEmpty(), "nothing owned: no reminders");

        int[] own = new int[N]; own[0] = 1;
        Tax.Book b = new Tax.Book(N);
        List<ReminderPlan.Item> p = ReminderPlan.plan(now, 8 * Tax.HOUR, own, names, b, ist);
        check(find(p, ReminderPlan.TIJORI) != null, "tijori reminder when a business is owned");
        check(find(p, ReminderPlan.TAX_DUE) == null && find(p, ReminderPlan.TAX_CLOSE) == null, "no tax reminders without bills");
        long t = find(p, ReminderPlan.TIJORI).at;
        check(t >= now + 8 * Tax.HOUR, "tijori not earlier than the cap");
        Calendar tc = Calendar.getInstance(ist); tc.setTimeInMillis(t);
        int h = tc.get(Calendar.HOUR_OF_DAY);
        check(h >= 8 && h < 22, "tijori reminder not in quiet hours");

        // an open bill issued 60 h ago is due in 12 h (warn at due-12h) and closes the shop 144 h after issue
        b.addBill(0, 1000, now - 60 * Tax.HOUR);
        p = ReminderPlan.plan(now, 8 * Tax.HOUR, own, names, b, ist);
        ReminderPlan.Item due = find(p, ReminderPlan.TAX_DUE);
        check(due != null, "tax due reminder for an open bill");
        long dueMs = Tax.dueAt(now - 60 * Tax.HOUR);
        check(due.at <= dueMs - 2 * Tax.HOUR && due.at > now, "due reminder is before the deadline and in the future");
        check(due.text.contains(names[0]), "due text names the business");
        ReminderPlan.Item close = find(p, ReminderPlan.TAX_CLOSE);
        check(close != null && close.at > due.at, "close warning comes after the due warning");
        check(close.at < Tax.suspendAt(now - 60 * Tax.HOUR), "close warning before suspension");

        // bill already overdue by 30 h: due reminder gone, close warning soon
        Tax.Book b2 = new Tax.Book(N); b2.addBill(0, 1000, now - (72 + 30) * Tax.HOUR);
        p = ReminderPlan.plan(now, 8 * Tax.HOUR, own, names, b2, ist);
        check(find(p, ReminderPlan.TAX_DUE) == null, "overdue bill: no 'due soon'");
        ReminderPlan.Item c2 = find(p, ReminderPlan.TAX_CLOSE);
        check(c2 != null && c2.at >= now + ReminderPlan.LEAD_MIN - 1 && c2.at < Tax.suspendAt(now - 102 * Tax.HOUR), "overdue bill: close warning soon, before suspension");

        // already suspended: nothing about it
        Tax.Book b3 = new Tax.Book(N); b3.addBill(0, 1000, now - 200 * Tax.HOUR);
        p = ReminderPlan.plan(now, 8 * Tax.HOUR, own, names, b3, ist);
        check(find(p, ReminderPlan.TAX_DUE) == null && find(p, ReminderPlan.TAX_CLOSE) == null, "suspended bill: no reminders");

        // business not owned: its bill is ignored
        int[] other = new int[N]; other[1] = 1;
        p = ReminderPlan.plan(now, 8 * Tax.HOUR, other, names, b, ist);
        check(find(p, ReminderPlan.TAX_DUE) == null, "bills of unowned businesses ignored");

        // future bill from accrued profit
        Tax.Book b4 = new Tax.Book(N); b4.accrued[0] = 100000; b4.next[0] = now + 5 * Tax.HOUR;
        p = ReminderPlan.plan(now, 8 * Tax.HOUR, own, names, b4, ist);
        check(find(p, ReminderPlan.TAX_DUE) != null, "future bill reminder from accrued profit");

        // quiet hours: shift when there is room, keep when there is not
        long night = at(ist, 2026, 6, 10, 23).getTimeInMillis();
        long shifted = ReminderPlan.outOfQuiet(night, Long.MAX_VALUE, ist);
        Calendar sc = Calendar.getInstance(ist); sc.setTimeInMillis(shifted);
        check(sc.get(Calendar.HOUR_OF_DAY) == 8 && sc.get(Calendar.DAY_OF_MONTH) == 11, "23:00 moves to 08:00 next day");
        check(ReminderPlan.outOfQuiet(night, night + Tax.HOUR, ist) == night, "no shift past the latest allowed time");
        long early = at(ist, 2026, 6, 10, 3).getTimeInMillis();
        sc.setTimeInMillis(ReminderPlan.outOfQuiet(early, Long.MAX_VALUE, ist));
        check(sc.get(Calendar.HOUR_OF_DAY) == 8 && sc.get(Calendar.DAY_OF_MONTH) == 10, "03:00 moves to 08:00 same day");

        // festival: Diwali season starts 1 Oct. On 25 Sep (Navratri runs 20-30 Sep) the next start within 14 days is Diwali on 1 Oct.
        long sep25 = at(ist, 2026, 9, 25, 12).getTimeInMillis();
        ReminderPlan.Item f = ReminderPlan.nextFestival(sep25, ist);
        check(f != null && f.title.startsWith("Diwali"), "festival reminder names the next festival");
        Calendar fc = Calendar.getInstance(ist); fc.setTimeInMillis(f.at);
        check(fc.get(Calendar.MONTH) == 9 && fc.get(Calendar.DAY_OF_MONTH) == 1 && fc.get(Calendar.HOUR_OF_DAY) == 10, "festival announced 10:00 on its first day");
        check(ReminderPlan.nextFestival(at(ist, 2026, 7, 1, 12).getTimeInMillis(), ist) != null || true, "no crash in a quiet month");
        // year wrap: 25 Dec -> next festival within 14 days is New Year (1 Jan next year)
        ReminderPlan.Item ny = ReminderPlan.nextFestival(at(ist, 2026, 12, 28, 12).getTimeInMillis(), ist);
        check(ny != null && ny.title.startsWith("New Year"), "year wrap finds New Year");
        // never in the past
        for (int d = 0; d < 365; d += 3) {
            long t0 = at(ist, 2026, 1, 1, 13).getTimeInMillis() + d * 24 * Tax.HOUR;
            ReminderPlan.Item x = ReminderPlan.nextFestival(t0, ist);
            check(x == null || (x.at > t0 && x.at - t0 <= 14 * 24 * Tax.HOUR), "festival time is in the next 14 days (day " + d + ")");
        }
        // other time zone does not break
        TimeZone la = TimeZone.getTimeZone("America/Los_Angeles");
        check(!ReminderPlan.plan(now, 8 * Tax.HOUR, own, names, b, la).isEmpty(), "works in another time zone");
        // comeback, daily gift, loan due
        List<ReminderPlan.Item> q = ReminderPlan.plan(now, 8 * Tax.HOUR, own, names, new Tax.Book(N), ist, new long[]{now + 20 * Tax.HOUR});
        ReminderPlan.Item cb = find(q, ReminderPlan.COMEBACK), dg = find(q, ReminderPlan.DAILY), ln = find(q, ReminderPlan.LOAN_DUE);
        check(cb != null && cb.at >= now + 3 * Tax.HOUR && cb.at < find(q, ReminderPlan.TIJORI).at, "comeback nudge comes after 3 h and before the tijori reminder");
        Calendar cc = Calendar.getInstance(ist); cc.setTimeInMillis(cb.at);
        check(cc.get(Calendar.HOUR_OF_DAY) >= 8 && cc.get(Calendar.HOUR_OF_DAY) < 22, "comeback not in quiet hours");
        Calendar dc = Calendar.getInstance(ist); dc.setTimeInMillis(dg.at);
        check(dg != null && dg.at > now + Tax.HOUR && dc.get(Calendar.HOUR_OF_DAY) == 9 && dc.get(Calendar.DAY_OF_MONTH) == 11, "daily gift at 09:00 the next morning");
        check(ln != null && ln.at > now && ln.at < now + 20 * Tax.HOUR, "loan reminder before the due time");
        check(find(ReminderPlan.plan(now, 8 * Tax.HOUR, own, names, new Tax.Book(N), ist), ReminderPlan.LOAN_DUE) == null, "no loan reminder without loans");
        check(find(ReminderPlan.plan(now, 8 * Tax.HOUR, own, names, new Tax.Book(N), ist, new long[]{now - Tax.HOUR}), ReminderPlan.LOAN_DUE) == null, "no reminder for a loan already due");
        long evening = at(ist, 2026, 6, 10, 20).getTimeInMillis();
        ReminderPlan.Item cbn = find(ReminderPlan.plan(evening, 8 * Tax.HOUR, own, names, new Tax.Book(N), ist), ReminderPlan.COMEBACK);
        if (cbn != null) { Calendar nc = Calendar.getInstance(ist); nc.setTimeInMillis(cbn.at); check(nc.get(Calendar.HOUR_OF_DAY) >= 8 && nc.get(Calendar.HOUR_OF_DAY) < 22, "evening comeback moved out of quiet hours"); }
        System.out.println("ReminderChecks PASS: " + pass);
    }
}
