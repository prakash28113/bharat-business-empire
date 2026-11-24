package in.bharatempire.game;

import java.util.Locale;

/**
 * Munim-ji's offline brain: answers a player's typed or tapped question from a fixed set of topics, using live game
 * numbers. Pure Java (no Android) so it can be checked on a laptop. Understands English and Hinglish/Tenglish spellings.
 */
final class MunimBrain {
    private MunimBrain() {}

    /** Formats rupees the way the game does. */
    interface Money { String of(double v); }

    /** A snapshot of the player's game, taken when the question is asked. */
    static final class Facts {
        double cash, savings, debt, nextCost;
        int level = 1, typesOwned, totalTypes = 12, taxDue, taxOverdue, taxClosed, managers, creditScore = 650;
        boolean canAffordNext, boostActive, tutorialDone = true;
        String city = "your city", nextName = "";
    }

    /** The reply and an optional shortcut: "tab:N", "empire:N" or null. */
    static final class Answer {
        final String text, action, actionLabel; String[] suggestions = new String[0]; String topic = "";
        Answer(String text, String action, String actionLabel) { this.text = text; this.action = action; this.actionLabel = actionLabel; }
        Answer with(String topic, String... suggest) { this.topic = topic; this.suggestions = suggest; return this; }
    }

    /** One conversation: remembers the last topic so repeated or follow-up questions get new information, never the same lines. */
    static final class Session { String last = ""; int lastDepth, fallbacks; }

    private static final java.util.Map<String, String[]> TIPS = new java.util.HashMap<>();
    static {
        TIPS.put("tax", new String[]{"Tip: keep a small cash reserve for taxes. Bills come about every day or two per profitable business, so the more businesses you own, the more often you will pay.", "Tip: Premium players can turn on tax autopay in Settings, so a bill is never missed while you are away.", "Remember: paying on time keeps your reputation up, and reputation unlocks licences for the bigger businesses."});
        TIPS.put("bank", new String[]{"Tip: savings pay 1% a day, but only up to 8 hours of interest is collected per visit — so open the app a few times a day.", "Tip: your credit score starts at 650. Each on-time repayment adds 30 points; a late one costs 60. A higher score lets you borrow a bigger share of what you own.", "Tip: never take a loan to buy luxury. Take it only if the business you buy pays back faster than 3% a day."});
        TIPS.put("shares", new String[]{"Tip: look at the candle colours. A run of red candles on a good company is often a buying chance; a long green run is a time to think about selling some.", "Tip: spread across several companies. The Bharat 50 index shows how the whole market is doing.", "Tip: shares are not needed for taxes — keep cash for the tax bill first, then invest what is left."});
        TIPS.put("property", new String[]{"Tip: upgrade a property before you buy a second one — upgrades raise both rent and sale value.", "Tip: rent keeps coming in while you are away, so properties are a steady base under your businesses.", "Tip: selling a property is possible, but you lose some value. Buy ones you intend to keep."});
        TIPS.put("luxury", new String[]{"Tip: each luxury item adds to your reputation score, which helps you unlock licences for bigger businesses.", "Tip: some items unlock only after Prestige or a high net worth — check the lock label on the card.", "Tip: luxury sells back at 70% of its price, so it is a store of value but not free."});
        TIPS.put("earn", new String[]{"Tip: the Business tab shows \"Pays back in\" for every purchase. Always buy the one with the shortest payback first.", "Tip: managers pay for themselves quickly if you often play in short sessions or go offline for hours.", "Tip: collect the coin bubbles above shops — and never let a tax bill go overdue, because a closed shop earns nothing."});
        TIPS.put("build", new String[]{"Tip: licences need reputation. Pay taxes on time and finish hustles and luxury purchases to raise it.", "Tip: the plot you choose does not change income, so place shops where you like the view — near houses gets more customers walking by.", "Tip: only one business of each type fits the map at a time, so the 14 plots fill up as you grow."});
        TIPS.put("upgrade", new String[]{"Tip: upgrades have levels — a few small ones can beat one big purchase. Compare payback times.", "Tip: staff in the Staff tab of a business raise how many customers visit.", "Tip: once a business reaches the next growth stage, its building art changes and its income jumps."});
        TIPS.put("prestige", new String[]{"Tip: wait until your income has slowed down before you list — you restart your businesses and cash.", "Tip: Founder Shares add +2% income each, permanently, so the second restart is faster than the first."});
        TIPS.put("boost", new String[]{"Tip: boost minutes stack — watch several videos in a row before a long play session.", "Tip: a boost also applies to offline earnings only while it is running, so use it when you are actually playing."});
        TIPS.put("offline", new String[]{"Tip: managers lift offline earnings from 60% to 80%. They are worth it if you often come back after hours.", "Tip: the 8-hour cap means checking in morning, afternoon and night collects the most."});
        TIPS.put("start", new String[]{"Tip: the first Chai Stall costs about ₹500 — do a few hustles to afford it, then keep buying units.", "Tip: the red dot on my portrait means I have a tip for you. Tap it any time."});
    }

    /** Quick questions shown as chips. */
    static final String[] CHIPS = {
        "What should I do next?", "How do taxes work?", "How do I invest in shares?", "Should I buy properties?",
        "What is luxury for?", "How does the bank work?", "How do I earn more?", "What are founder shares?"
    };

    private static final class Topic {
        final String id; final String[] keys;
        Topic(String id, String... keys) { this.id = id; this.keys = keys; }
    }

    private static final Topic[] TOPICS = {
        new Topic("next", "what next", "what should i do", "what do i do", "next step", "suggest", "advice", "advise", "help me", "kya karu", "kya karna", "ab kya", "em cheyali", "emi cheyali", "guide me", "tip"),
        new Topic("start", "how to play", "how do i play", "how to start", "tutorial", "beginner", "new here", "basics", "how does this game", "explain the game", "kaise khele", "kaise khelna", "ela aadali", "game kya hai", "what is this game", "getting started"),
        new Topic("tax", "tax", "taxes", "gst", "challan", "bill due", "closed", "suspend", "overdue", "late fee", "kar ", "tax kaise", "pannu", "pannulu"),
        new Topic("cantpay", "cannot pay", "cant pay", "can not pay", "dont have money for tax", "no cash for tax", "pay nahi", "afford tax", "not enough money"),
        new Topic("bank", "bank", "savings", "saving", "deposit", "loan", "borrow", "credit score", "interest", "emi", "udhaar", "karz", "byaj", "bank balance", "withdraw"),
        new Topic("shares", "share", "shares", "stock", "stocks", "market", "invest", "investment", "bharat 50", "index", "candle", "sensex", "nifty", "trade", "trading", "equity", "sip", "mutual"),
        new Topic("property", "property", "properties", "real estate", "flat", "apartment", "rent", "land", "plot of land", "rental", "ghar kharidna", "house to buy", "mansion rent"),
        new Topic("luxury", "luxury", "supercar", "yacht", "jet", "mansion", "car", "reputation", "status", "prestige item", "flex", "show off", "private jet", "watch"),
        new Topic("prestige", "founder share", "founder shares", "list on", "exchange listing", "ipo", "reset", "restart", "prestige", "start over", "listing", "bharat exchange"),
        new Topic("earn", "earn more", "more money", "make money", "income", "increase income", "grow faster", "faster", "paisa", "kamai", "kamao", "profit", "earning", "money kaise", "double income"),
        new Topic("build", "build", "plot", "empty plot", "new business", "buy business", "shop", "construction", "kaise banau", "dukaan", "licence", "license", "permit"),
        new Topic("upgrade", "upgrade", "staff", "employee", "hire", "manager", "workers", "units", "unit", "look", "style"),
        new Topic("offline", "offline", "offline earnings", "earnings while away", "earn while away", "away", "while i sleep", "closed the app", "close the app", "close app", "quit", "not playing", "idle", "background", "welcome back", "when i am away", "bahar", "app band"),
        new Topic("boost", "boost", "ad", "ads", "watch video", "double", "2x", "rewarded", "free coins"),
        new Topic("missions", "mission", "missions", "daily", "reward", "streak", "award", "milestone", "gift", "bonus", "roz"),
        new Topic("cities", "city", "cities", "mumbai", "delhi", "bengaluru", "bangalore", "hyderabad", "pune", "chennai", "kolkata", "ahmedabad", "unlock city", "new city"),
        new Topic("festival", "festival", "diwali", "holi", "wedding", "season", "celebration", "event", "tyohar"),
        new Topic("hustle", "hustle", "side job", "gig", "tap to earn", "first money", "starting money", "no money", "broke", "zero cash", "cash khatam", "paise nahi"),
        new Topic("save", "save", "saved", "progress", "lost", "backup", "cloud", "new phone", "uninstall", "reinstall", "data"),
        new Topic("premium", "premium", "remove ads", "no ads", "pay", "purchase", "subscription", "in app", "buy coins", "store", "shop screen"),
        new Topic("notify", "notification", "notifications", "reminder", "alert", "remind me", "not getting", "no notification"),
        new Topic("people", "people", "customers", "residents", "walk", "crowd", "houses", "citizens", "who are they", "log"),
        new Topic("who", "who are you", "who is munim", "munim", "your name", "are you a bot", "are you ai", "what can you do", "kaun ho", "nuvvu evaru", "can you help"),
        new Topic("hello", "hello", "hi", "hey", "namaste", "namaskar", "good morning", "good evening", "vanakkam", "hii", "hiii"),
        new Topic("thanks", "thanks", "thank you", "thx", "dhanyavad", "shukriya", "great", "nice", "super", "bagundi"),
    };

    /** One-off question (no memory of earlier questions). */
    static Answer ask(String question, Facts f, Money m) { return ask(question, f, m, new Session()); }

    private static final String[] FOLLOW = {"more", "tell me more", "details", "explain", "elaborate", "why", "and", "what else", "aur batao", "aur", "samjhao", "how", "go on", "continue", "next"};

    /** Answers a question. Never returns null; repeats and follow-ups get new information. */
    static Answer ask(String question, Facts f, Money m, Session ses) {
        String q = normalise(question);
        if (q.isEmpty()) return new Answer("Ask me anything about your empire, Seth! Try one of the questions below.", null, null).with("", pick(ses.last));
        // Follow-up ("tell me more") continues the last topic.
        if (!ses.last.isEmpty() && isFollowUp(q)) return deeper(ses.last, f, m, ses);
        Topic best = null; int bestScore = 0;
        for (Topic t : TOPICS) {
            int score = 0;
            for (String k : t.keys) if (matches(q, k)) score += k.length() + (k.indexOf(' ') >= 0 ? 6 : 0);
            if (score > bestScore) { bestScore = score; best = t; }
        }
        if (best == null) {   // typo tolerance
            for (Topic t : TOPICS) { int score = fuzzy(q, t); if (score > bestScore) { bestScore = score; best = t; } }
        }
        if (best == null) return fallback(q, ses);
        ses.fallbacks = 0;
        if (best.id.equals(ses.last) && TIPS.containsKey(best.id)) return deeper(best.id, f, m, ses);
        ses.last = best.id; ses.lastDepth = 0;
        return answer(best.id, f, m).with(best.id, pick(best.id));
    }

    private static boolean isFollowUp(String q) {
        if (q.split(" ").length > 4) return false;
        for (String k : FOLLOW) if (q.equals(k) || q.startsWith(k + " ") || q.endsWith(" " + k)) return true;
        return false;
    }

    private static Answer deeper(String topic, Facts f, Money m, Session ses) {
        String[] tips = TIPS.get(topic);
        if (tips == null || ses.lastDepth >= tips.length) {
            ses.lastDepth = 0; ses.last = "";
            return new Answer("That is everything I know on this one, Seth. Pick something else and I will tell you more.", null, null).with("", CHIPS[(topic.length() + 1) % CHIPS.length], CHIPS[(topic.length() + 3) % CHIPS.length], CHIPS[(topic.length() + 5) % CHIPS.length]);
        }
        Answer base = answer(topic, f, m);
        Answer a = new Answer(tips[ses.lastDepth++], base.action, base.actionLabel);
        return a.with(topic, ses.lastDepth < tips.length ? new String[]{"Tell me more"} : pick(topic));
    }

    /** Related questions to offer after an answer. */
    private static String[] pick(String topic) {
        switch (topic) {
            case "tax": return new String[]{"What if I cannot pay my tax?", "How does the bank work?", "What should I do next?"};
            case "bank": return new String[]{"How do taxes work?", "How do I earn more?", "What are founder shares?"};
            case "shares": return new String[]{"Should I buy properties?", "How does the bank work?"};
            case "property": return new String[]{"How do I invest in shares?", "What is luxury for?"};
            case "luxury": return new String[]{"What are founder shares?", "How do I earn more?"};
            case "earn": return new String[]{"What should I do next?", "How do taxes work?"};
            default: return new String[]{"What should I do next?", "How do taxes work?", "How do I earn more?"};
        }
    }

    private static int fuzzy(String q, Topic t) {
        int best = 0;
        for (String w : q.split(" ")) {
            if (w.length() < 4) continue;
            for (String k : t.keys) {
                if (k.indexOf(' ') >= 0 || k.trim().length() < 4) continue;
                int d = edit(w, k.trim()), lim = k.trim().length() >= 7 ? 2 : 1;
                if (d <= lim) best = Math.max(best, k.trim().length() - d);
            }
        }
        return best;
    }

    private static int edit(String a, String b) {
        int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) cur[j] = Math.min(Math.min(cur[j - 1], prev[j]) + 1, prev[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }

    private static String normalise(String s) {
        if (s == null) return "";
        String t = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
        return t.length() > 200 ? t.substring(0, 200) : t;
    }

    /** Whole-word match (keys ending in a space or containing spaces match as phrases). */
    private static boolean matches(String q, String key) {
        String k = key.trim();
        if (k.isEmpty()) return false;
        return (" " + q + " ").contains(" " + k + " ") || (k.length() >= 5 && k.indexOf(' ') < 0 && (" " + q + " ").contains(" " + k));
    }

    private static final String[] MISS = {
        "I am not sure about that one, Seth. I know taxes, the bank, shares, properties, luxury, boosts and how to grow faster — which of these do you need?",
        "That is outside my books, I am afraid. Try asking about one of these, or put it in different words.",
        "Hmm, I cannot answer that yet. I am an accountant, not a magician! Ask me about money, taxes or growing your empire.",
        "Still not clear to me, Seth. Short questions work best — for example \"how do taxes work\" or \"kya karu\"."
    };
    private static Answer fallback() { return fallback("", new Session()); }
    private static Answer fallback(String q, Session ses) {
        String text = MISS[ses.fallbacks % MISS.length]; ses.fallbacks++;
        int n = ses.fallbacks;
        return new Answer(text, null, null).with("", CHIPS[(n * 2) % CHIPS.length], CHIPS[(n * 2 + 1) % CHIPS.length], CHIPS[(n * 2 + 3) % CHIPS.length]);
    }

    private static String pct(double v) { return String.format(Locale.US, "%.0f%%", v * 100); }

    private static Answer answer(String id, Facts f, Money m) {
        switch (id) {
            case "hello": return new Answer("Namaste, Seth! Munim-ji at your service. Ask me about taxes, banking, shares, properties or luxury — or just say \"what should I do next?\"", null, null);
            case "thanks": return new Answer("My pleasure, Seth! A good accountant is always one question away.", null, null);
            case "who": return new Answer("I am Munim-ji, your accountant. I know every rule of this game — taxes, bank, shares, properties, luxury — and I answer from your own books. Ask in English or Hinglish. I work offline and never share your data.", null, null);
            case "next": return next(f, m);
            case "start": return new Answer("Simple, Seth: 1) Tap Hustles on Home to earn your first rupees. 2) Build a Chai Stall on a green plot. 3) Tap the coin bubbles above shops to collect. 4) Buy more units and upgrades, then build the next business. 5) Pay taxes on time and watch the Market once you are rich enough.", "tab:0", "Go Home");
            case "tax": return tax(f, m);
            case "cantpay": return new Answer("If you cannot pay a tax bill yet: collect coin bubbles, take a boost, sell a little luxury (it returns 70%) or withdraw savings. A small loan costs 3% a day, so only borrow if it keeps a shop open. Remember: 72 hours after the due date the shop closes, so act early, Seth.", "empire:6", "Open Tax Centre");
            case "bank": return bank(f, m);
            case "shares": return new Answer("The Market tab has 8 fictional companies and the Bharat 50 index, open 24/7. Prices move on a fixed schedule, so watch the candles: buy when a company has dipped, sell after it rises. Do not put all your cash in one company, and keep enough for your taxes — you cannot invest money you owe the tax office." + (f.cash > 0 ? " You have " + m.of(f.cash) + " in cash right now." : ""), "tab:2", "Open Market");
            case "property": return new Answer("Properties in Pune, Hyderabad, Bengaluru, Delhi and Mumbai pay rent steadily and their value grows when you upgrade them. They are slower than businesses but safe, and rent keeps coming while you are away. Buy one when your businesses already pay well; upgrade it before buying a second.", "tab:3", "See Properties");
            case "luxury": return new Answer("Luxury — supercars, mansions, jets, yachts — does not pay rent. It raises your reputation and shows your status, and some items need Prestige or a high net worth. Buy luxury after your income, tax money and savings are comfortable. Luxury sells back at 70%, so think before you splurge, Seth.", "empire:1", "Open Luxury");
            case "prestige": return new Answer("When you list on the Bharat Exchange you restart your businesses and cash, but keep properties, shares, luxury, savings and XP. In return you get Founder Shares: each ₹1 crore of value earns a share, and every share gives +2% income forever. List when growth has slowed down.", "empire:4", "Open Empire");
            case "earn": return earn(f, m);
            case "build": return new Answer("Tap a green plot with a + on the map and choose a business. A new business takes time to build, and bigger ones need a higher level and a licence (reputation). Place them where you like — the map is wide, so swipe left and right to find empty plots." + (!f.nextName.isEmpty() ? " Next on your list: " + f.nextName + (f.nextCost > 0 ? " for " + m.of(f.nextCost) + "." : ".") : ""), "tab:0", "Go Home");
            case "upgrade": return new Answer("Buy more units to earn more from the same business. Upgrades and staff raise income further, and a manager makes your shop earn 80% (instead of 60%) while you are away. Upgrade the business that pays back fastest — the detail page shows \"Pays back in\".", "tab:1", "Open Business");
            case "offline": return new Answer("While you are away your shops keep earning — 60% of the normal rate, or 80% if the shop has a manager — for up to 8 hours. Open the app to collect. Taxes keep building up in the meantime, so check them when you return.", null, null);
            case "boost": return new Answer("A boost doubles your income for 30 minutes per video, stacking up to 4 hours, up to " + Boost.PER_DAY + " times a day. Use it when you will play for a while, or before you go away.", "tab:0", "Go Home");
            case "missions": return new Answer("Missions refresh daily and pay cash; awards (milestones) pay once. Log in every day to keep your streak — a longer streak pays a bigger daily reward. Claim them from the Empire tab.", "empire:3", "Open Missions");
            case "cities": return new Answer("You unlock new cities as you grow — you are in " + f.city + " now. Each city has its own look and its own mix of houses, shops and parks.", null, null);
            case "festival": return new Answer("Festivals like Diwali, Holi and Wedding Season give a bonus to some businesses for a limited time (you will see a banner on Home). Build before the festival and collect while it lasts.", null, null);
            case "hustle": return new Answer("Hustles are quick side jobs on Home — tap and earn. They are how you get your first rupees. Once you own a few shops, hustles matter less, but they still pay a festival bonus.", "tab:0", "Go Home");
            case "save": return new Answer("Your progress saves automatically on this phone. If you change phones, use Play Games cloud save (in Settings) so you do not lose your empire. Uninstalling without a cloud save deletes it.", "empire:5", "Open Settings");
            case "premium": return new Answer("The Shop has Remove Ads and other upgrades. Ads in this game are optional boosts — you choose to watch them. Nothing is ever required to pay.", "empire:8", "Open Shop");
            case "notify": return new Answer("Reminders tell you when your shops have earned a lot, a tax bill is due, or a festival starts. If you are not getting them, allow notifications for this app in your phone Settings and turn reminders on in the game Settings.", "empire:5", "Open Settings");
            case "people": return new Answer("The residents you see walk out of their houses, visit your open shops, buy something and go home. Busy shops earn well — and a shop closed for unpaid tax loses all its customers!", null, null);
            default: return fallback();
        }
    }

    private static Answer tax(Facts f, Money m) {
        String s = "Each business that earns a profit builds up a tax bill. Rates: " + pct(Tax.RATE[0]) + " for small, up to " + pct(Tax.RATE[3]) + " for corporate businesses. A bill is due 72 hours after it is issued. After that a " + pct(Tax.LATE_FEE) + " late fee and " + String.format(Locale.US, "%.1f%%", Tax.DAILY_INTEREST * 100) + " daily interest apply, and if it stays unpaid another 72 hours the shop closes until you pay.";
        if (f.taxClosed > 0) s += " Right now " + f.taxClosed + " of your shops are CLOSED — pay them first!";
        else if (f.taxOverdue > 0) s += " " + f.taxOverdue + " of your bills are overdue — pay soon, Seth.";
        else if (f.taxDue > 0) s += " You have " + f.taxDue + " bill" + (f.taxDue == 1 ? "" : "s") + " due soon.";
        else s += " You have no bills waiting. Good!";
        return new Answer(s, "empire:6", "Open Tax Centre");
    }

    private static Answer bank(Facts f, Money m) {
        String s = "Savings earn 1% a day (collected for up to 8 hours at a time) and are safe. A loan lets you borrow up to a share of what you own, at 3% a day — expensive, so repay quickly. Pay late and the bank adds a 5% fee, doubles the interest and takes half your income until it is cleared. Paying on time raises your credit score.";
        if (f.savings > 0) s += " Your savings: " + m.of(f.savings) + ".";
        if (f.debt > 0) s += " You owe " + m.of(f.debt) + " — repay it before it grows.";
        return new Answer(s, "empire:7", "Open Bank");
    }

    private static Answer earn(Facts f, Money m) {
        String s = "Five ways to earn more: (1) build more business types, (2) buy more units and upgrades in the ones that pay back fastest, (3) hire managers so shops earn well while you are away, (4) use a boost when you are playing, and (5) keep your taxes paid — a closed shop earns nothing.";
        if (!f.nextName.isEmpty() && f.nextCost > 0) s += " Your next big step is " + f.nextName + " (" + m.of(f.nextCost) + ").";
        return new Answer(s, "tab:1", "Open Business");
    }

    /** Personalised: the single most useful thing to do right now. */
    private static Answer next(Facts f, Money m) {
        if (f.taxClosed > 0) return new Answer("First, Seth: " + f.taxClosed + " shop" + (f.taxClosed == 1 ? " is" : "s are") + " closed for unpaid tax. Pay at the Tax Centre and they reopen at once.", "empire:6", "Pay taxes");
        if (f.taxOverdue > 0) return new Answer("You have overdue tax bills. Pay them now, before the late fee and interest grow.", "empire:6", "Pay taxes");
        if (f.debt > 0 && f.cash >= f.debt) return new Answer("You owe " + m.of(f.debt) + " and have the cash. Repay the loan — it costs 3% a day.", "empire:7", "Open Bank");
        if (f.typesOwned == 0) return new Answer("Start with the Hustles on Home to earn your first rupees, then build a Chai Stall on a green plot.", "tab:0", "Go Home");
        if (f.canAffordNext && !f.nextName.isEmpty()) return new Answer("You can afford a " + f.nextName + " (" + m.of(f.nextCost) + "). Tap an empty plot and build it — more income, more customers.", "tab:0", "Go Home");
        if (f.taxDue > 0) return new Answer("A tax bill is coming up. Keep some cash aside and pay it before the 72 hours are over.", "empire:6", "Open Tax Centre");
        if (!f.boostActive) return new Answer("Use a boost while you play — income doubles for 30 minutes. Then save up for " + (f.nextName.isEmpty() ? "your next upgrade" : "a " + f.nextName) + ".", "tab:0", "Go Home");
        if (f.cash > 0 && f.savings < f.cash / 2 && f.typesOwned >= 3) return new Answer("Put spare cash in savings (1% a day) and keep growing. When you are comfortable, look at the Market and Properties.", "empire:7", "Open Bank");
        return new Answer("Keep upgrading the business that pays back fastest, collect coin bubbles, and keep taxes paid. You are doing well, Seth!", "tab:1", "Open Business");
    }
}
