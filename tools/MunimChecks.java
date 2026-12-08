package in.bharatempire.game;

/** Host checks for Munim-ji's offline question answering. */
public class MunimChecks {
    static int pass;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError(m); pass++; }
    static final MunimBrain.Money M = v -> "₹" + Math.round(v);
    static MunimBrain.Answer a(String q, MunimBrain.Facts f) { return MunimBrain.ask(q, f, M); }
    static void topic(String q, String must) {
        MunimBrain.Answer r = a(q, new MunimBrain.Facts());
        ok(r.text.toLowerCase().contains(must.toLowerCase()), "\"" + q + "\" should mention \"" + must + "\" but said: " + r.text);
    }
    public static void main(String... args) {
        topic("How do taxes work?", "72 hours"); topic("tax kaise bharna hai", "72 hours"); topic("my shop got closed because of tax", "closes");
        topic("how does the bank work", "bank balance"); topic("loan lena hai", "3% a day"); topic("udhaar", "3% a day");
        topic("How do I invest in shares?", "Bharat 50"); topic("stock market kaise", "Bharat 50"); topic("should I trade", "Bharat 50");
        topic("Should I buy properties?", "rent"); topic("real estate", "rent");
        topic("what is luxury for", "reputation"); topic("buy a supercar", "reputation");
        topic("what are founder shares?", "+2%"); topic("ipo", "+2%");
        topic("how to earn more", "managers"); topic("paisa kaise kamaye", "managers"); topic("kamai badhao", "managers");
        topic("what happens when I close the app", "8 hours"); topic("offline earnings", "8 hours");
        topic("watch video boost", "30 minutes"); topic("how do i play", "Hustles"); topic("tutorial", "Hustles");
        topic("new phone how to keep progress", "cloud backup"); topic("remove ads", "Remove Ads"); topic("no notification coming", "notifications");
        topic("hello", "Namaste"); topic("thank you", "pleasure"); topic("who are you", "Munim-ji"); topic("Holi", "Festivals");
        topic("what is the empty plot", "swipe"); topic("people walking out of houses", "houses"); topic("hyderabad unlock", "city");
        // Release-readiness audit: Munim-ji must never claim a feature that is not built and tested.
        String[] featureQs = {"cloud save", "google play games sign in", "backup to google drive", "leaderboard", "play with friends", "multiplayer", "sync across devices", "restore my progress on new phone", "login with google", "online ranking"};
        for (String q : featureQs) { String x = a(q, new MunimBrain.Facts()).text.toLowerCase(java.util.Locale.US);
            for (String banned : new String[]{"signed in to google", "synced to", "backed up to", "leaderboard", "play games", "friends can", "multiplayer is", "restore from the cloud", "cloud save is on", "cloud save is enabled"})
                ok(!x.contains(banned), "Munim must not claim a missing feature (" + banned + ") for: " + q); }
        ok(a("new phone how to keep progress", new MunimBrain.Facts()).text.toLowerCase(java.util.Locale.US).contains("isn't available"), "save answer says cloud backup is unavailable");
        MunimBrain.Facts cloud = new MunimBrain.Facts(); cloud.cloudAvailable=true;
        ok(a("restore my progress on a new phone",cloud).text.contains("Play Games sign-in"),"supported but signed-out branch offers setup");
        cloud.cloudSignedIn=true;
        ok(a("restore my progress on a new phone",cloud).text.contains("signing in alone doesn't confirm a backup"),"signed-in branch does not claim a verified backup");
        // v14: every question gets a useful reply; closed features say when they open.
        topic("what is net worth", "cash plus"); topic("which business should I buy first", "Pays back"); topic("is the game free", "free");
        topic("game crash ho gaya", "Close and reopen"); topic("how do I unlock things", "₹1 lakh"); topic("can I play with friends", "single-player");
        topic("gold or bitcoin", "not in this game"); topic("why is my income so slow", "shortest payback"); topic("how long to finish", "short visits");
        topic("is there a cheat", "honest accounts"); topic("language hindi", "English");
        MunimBrain.Facts early = new MunimBrain.Facts(); early.stage = 0; early.worth = 5000;
        ok(a("how does the bank work", early).text.contains("not open yet"), "bank locked early");
        ok(a("should i buy luxury", early).text.contains("₹10 lakh"), "luxury locked early");
        ok(a("how to invest in shares", early).text.contains("2 different"), "market locked early");
        ok(!a("how does the bank work", new MunimBrain.Facts()).text.contains("not open yet"), "bank open late");
        ok(a("blah blah quantum physics", new MunimBrain.Facts()).text.length() > 40, "unknown question still gets advice");
        // Fallback never blank and offers help.
        MunimBrain.Answer f = a("qwertyuiop zxcv", new MunimBrain.Facts()); ok(f.topic.isEmpty() && f.suggestions.length >= 2, "fallback offers suggestions");
        ok(a("", new MunimBrain.Facts()).text.length() > 5, "empty question"); ok(a(null, new MunimBrain.Facts()).text.length() > 5, "null question");
        ok(a(new String(new char[5000]).replace('\0', 'a'), new MunimBrain.Facts()).text.length() > 5, "huge input");
        for (String c : MunimBrain.CHIPS) { MunimBrain.Answer r = a(c, new MunimBrain.Facts()); ok(!r.topic.isEmpty(), "chip answered: " + c); }
        // Personalised answers use live numbers.
        MunimBrain.Facts t = new MunimBrain.Facts(); t.taxClosed = 2; t.typesOwned = 3;
        MunimBrain.Answer n = a("what should I do next", t); ok(n.text.contains("2 shops") && "empire:6".equals(n.action), "closed shops come first: " + n.text);
        t = new MunimBrain.Facts(); t.typesOwned = 2; t.canAffordNext = true; t.nextName = "Dhaba"; t.nextCost = 50000;
        n = a("kya karu", t); ok(n.text.contains("Dhaba") && n.text.contains("₹50000"), "build advice: " + n.text);
        t = new MunimBrain.Facts(); t.cash = 1234; t.debt = 777;
        n = a("bank", t); ok(n.text.contains("₹1234") && n.text.contains("₹777"), "bank facts: " + n.text);
        t = new MunimBrain.Facts(); n = a("what should I do next", t); ok(n.text.contains("Hustles"), "new player: " + n.text);
        n = a("taxes", new MunimBrain.Facts()); ok("empire:6".equals(n.action), "tax action");
        // Repeats and follow-ups never give the same words twice; typos still work.
        MunimBrain.Session ses = new MunimBrain.Session(); MunimBrain.Facts ff = new MunimBrain.Facts();
        String r1 = MunimBrain.ask("how do taxes work", ff, M, ses).text, r2 = MunimBrain.ask("how do taxes work", ff, M, ses).text, r3 = MunimBrain.ask("tell me more", ff, M, ses).text;
        ok(!r1.equals(r2) && !r2.equals(r3) && !r1.equals(r3), "no repeated answers");
        ses = new MunimBrain.Session(); java.util.HashSet<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < 4; i++) seen.add(MunimBrain.ask("zzzz qqqq " + i, ff, M, ses).text); ok(seen.size() == 4, "fallback varies: " + seen.size());
        ok(MunimBrain.ask("zzzz qqqq", ff, M, ses).suggestions.length >= 2, "fallback suggests questions");
        topic("how do taxs work", "72 hours"); topic("banck loan", "3% a day"); topic("propertys", "rent"); topic("what if i cannot pay my tax", "70%");
        ses = new MunimBrain.Session(); for (int i = 0; i < 12; i++) ok(MunimBrain.ask("how does the bank work", ff, M, ses).text.length() > 5, "exhausting tips is safe");
        System.out.println("MunimChecks PASS: " + pass);
    }
}
