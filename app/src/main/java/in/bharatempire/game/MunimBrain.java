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
        double cash, savings, debt, nextCost, worth;
        int level = 1, typesOwned, totalTypes = 12, taxDue, taxOverdue, taxClosed, managers, creditScore = 650, offlineHours = 8;
        boolean canAffordNext, boostActive, stockedSales, adFree, cloudAvailable, cloudSignedIn, cloudPaused, tutorialDone = true;
        /** How much of the game is open: 0 shops, 1 +market, 2 +properties and bank, 3 +luxury, 4 +listing. Default 9 = everything. */
        int stage = 9;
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
        TIPS.put("bank", new String[]{"Tip: your bank balance earns no interest, so put it to work in shops that pay back fast, but keep a little for tax bills.", "Tip: your credit score starts at 650. Each on-time repayment adds 30 points; a late one costs 60. A higher score lets you borrow a bigger share of what you own.", "Tip: never take a loan to buy luxury. Take it only if the business you buy pays back faster than 3% a day."});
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
        new Topic("festival", "festival", "holi", "wedding", "season", "celebration", "event", "tyohar"),
        new Topic("hustle", "hustle", "side job", "gig", "tap to earn", "first money", "starting money", "no money", "broke", "zero cash", "cash khatam", "paise nahi"),
        new Topic("save", "save", "saved", "progress", "lost", "backup", "cloud", "new phone", "uninstall", "reinstall", "data"),
        new Topic("premium", "premium", "remove ads", "no ads", "pay", "purchase", "subscription", "in app", "buy coins", "store", "shop screen"),
        new Topic("notify", "notification", "notifications", "reminder", "alert", "remind me", "not getting", "no notification"),
        new Topic("people", "people", "customers", "residents", "walk", "crowd", "houses", "citizens", "who are they", "log"),
        new Topic("who", "who are you", "who is munim", "munim", "your name", "are you a bot", "are you ai", "what can you do", "kaun ho", "nuvvu evaru", "can you help"),
        new Topic("level", "level", "xp", "experience", "level up", "levels"),
        new Topic("licence2", "licence needed", "license needed", "locked business", "cannot build", "cant build", "why cant i build", "reputation needed", "business locked"),
        new Topic("networth", "net worth", "networth", "assets", "wealth", "how rich", "total value"),
        new Topic("payback", "payback", "pays back", "roi", "which first", "what to buy first", "best business", "which business", "best investment"),
        new Topic("manager2", "manager", "hire manager", "managers"),
        new Topic("hurdle", "repair", "audit", "power cut", "event", "setback", "lost money", "why did i lose", "money gone", "loss", "problem in game"),
        new Topic("slow", "slow", "stuck", "not growing", "boring", "too long", "income low", "low income", "waiting", "grind", "so slow"),
        new Topic("sell", "sell business", "sell shop", "sell", "refund", "undo"),
        new Topic("settings", "settings", "sound", "music", "dark mode", "theme", "vibration", "haptic", "volume", "mute"),
        new Topic("language", "hindi", "telugu", "tamil", "language", "bhasha", "marathi", "bengali"),
        new Topic("free", "free", "pay to win", "do i have to pay", "paid", "price", "cost of game", "money required"),
        new Topic("contact", "bug", "crash", "support", "contact", "feedback", "report", "developer", "not working", "error", "hang", "freeze", "lag"),
        new Topic("privacy", "privacy", "my data", "permission", "permissions", "safe to play", "tracking"),
        new Topic("goal", "goal", "ending", "end of game", "win", "finish the game", "objective", "purpose", "what is the aim", "aim of game"),
        new Topic("unlock", "unlock", "locked", "why locked", "how to unlock", "lock", "not open", "opens when"),
        new Topic("bubbles", "coin bubble", "bubbles", "collect coins", "tap shops", "coins above", "tijori"),
        new Topic("traffic", "traffic", "vehicles", "road", "roads", "bus", "auto", "rickshaw"),
        new Topic("gold", "gold", "crypto", "bitcoin", "forex", "silver", "bonds", "fd", "mutual funds"),
        new Topic("multiplayer", "friends", "online", "multiplayer", "leaderboard", "rank", "compare", "share my city"),
        new Topic("rate", "rate the game", "review", "rating", "play store"),
        new Topic("playtime", "how long", "how many hours", "time to finish", "how many days"),
        new Topic("cheat", "cheat", "hack", "unlimited money", "mod", "free money"),
        new Topic("newgame", "new game", "reset game", "start fresh", "delete progress", "erase"),
        new Topic("sharesbuy", "buy low", "sell high", "which share", "which stock", "best stock", "profit in shares", "stock tips", "dividend"),
        new Topic("window", "daily reward", "streak", "login bonus", "come back", "tomorrow"),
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
        if (best == null) return fallback(q, f, m, ses);
        ses.fallbacks = 0;
        Answer lockA = locked(best.id, f, m); if (lockA != null) { ses.last = ""; return lockA.with("", pick("next")); }
        if (best.id.equals(ses.last) && TIPS.containsKey(best.id)) return deeper(best.id, f, m, ses);
        ses.last = best.id; ses.lastDepth = 0;
        return answer(best.id, f, m).with(best.id, pick(best.id));
    }


    /** Features still closed for this player: explain when they open instead of describing them. */
    private static Answer locked(String id, Facts f, Money m) {
        int need; String what, how;
        switch (id) {
            case "shares": case "sharesbuy": need = 1; what = "The Market"; how = "own 2 different kinds of business"; break;
            case "property": need = 2; what = "Properties"; how = "reach ₹1 lakh net worth"; break;
            case "bank": need = 2; what = "The Bank"; how = "reach ₹1 lakh net worth"; break;
            case "luxury": need = 3; what = "Luxury"; how = "reach ₹10 lakh net worth"; break;
            case "prestige": need = 4; what = "The Bharat Exchange listing"; how = "open all 12 businesses"; break;
            default: return null;
        }
        if (f.stage >= need) return null;
        return new Answer(what + " is not open yet, Seth. It opens when you " + how + (f.worth > 0 ? " (you are at " + m.of(f.worth) + ")" : "") + ". Grow your shops first — I will explain it the moment it opens.", "tab:1", "Open Business");
    }

    private static boolean isFollowUp(String q) {
        if (q.split(" ").length > 4) return false;
        for (String k : FOLLOW) if (q.equals(k) || q.startsWith(k + " ") || q.endsWith(" " + k)) return true;
        return false;
    }

    private static Answer deeper(String topic, Facts f, Money m, Session ses) {
        String[] tips = f.stockedSales&&topic.equals("offline")?new String[]{
            "Only the time covered by stock counts. The clock stops after "+f.offlineHours+" hours even if supplies remain.",
            "Managers still lift each stocked sale by 15%. An empty shop does not sell."}:TIPS.get(topic);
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
    private static Answer fallback() { return fallback("", new Facts(), v -> String.valueOf(Math.round(v)), new Session()); }
    private static final String[] LEAD = {
        "I do not have a ready answer for that exact question, Seth, but here is what I would do right now: ",
        "Let me answer as your accountant, Seth: ",
        "Not my usual topic, but I never leave you without advice. Right now: ",
        "Put differently, Seth, the best use of this moment is: "
    };
    private static Answer fallback(String q, Facts f, Money m, Session ses) {
        String lead = LEAD[ses.fallbacks % LEAD.length]; ses.fallbacks++;
        int n = ses.fallbacks;
        Answer nx = next(f, m);
        return new Answer(lead + nx.text, nx.action, nx.actionLabel).with("", CHIPS[(n * 2) % CHIPS.length], CHIPS[(n * 2 + 1) % CHIPS.length], CHIPS[(n * 2 + 3) % CHIPS.length]);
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
            case "cantpay": return new Answer("If you cannot pay a tax bill yet: collect coin bubbles, take a boost, sell a little luxury (it returns 70%) or sell a share. A small loan costs 3% a day, so only borrow if it keeps a shop open. Remember: 72 hours after the due date the shop closes, so act early, Seth.", "empire:6", "Open Tax Centre");
            case "bank": return bank(f, m);
            case "shares": return new Answer("The Market tab has 8 fictional companies and the Bharat 50 index, open 24/7. Prices move on a fixed schedule, so watch the candles: buy when a company has dipped, sell after it rises. Do not put all your cash in one company, and keep enough for your taxes — you cannot invest money you owe the tax office." + (f.cash > 0 ? " You have " + m.of(f.cash) + " in cash right now." : ""), "tab:2", "Open Market");
            case "property": return new Answer("Properties in Pune, Hyderabad, Bengaluru, Delhi and Mumbai pay rent steadily and their value grows when you upgrade them. They are slower than businesses but safe, and rent keeps coming while you are away. Buy one when your businesses already pay well; upgrade it before buying a second.", "tab:3", "See Properties");
            case "luxury": return new Answer("Luxury — supercars, mansions, jets, yachts — does not pay rent. It raises your reputation and shows your status, and some items need Prestige or a high net worth. Buy luxury after your income, tax money and savings are comfortable. Luxury sells back at 70%, so think before you splurge, Seth.", "empire:1", "Open Luxury");
            case "prestige": return new Answer("When you list on the Bharat Exchange you restart your businesses and cash, but keep properties, shares, luxury, savings and XP. In return you get Founder Shares: each ₹1 crore of value earns a share, and every share gives +2% income forever. List when growth has slowed down.", "empire:4", "Open Empire");
            case "earn": return earn(f, m);
            case "build": return new Answer("Tap a green plot with a + on the map and choose a business. A new business takes time to build, and bigger ones need a higher level and a licence (reputation). Place them where you like — the map is wide, so swipe left and right to find empty plots." + (!f.nextName.isEmpty() ? " Next on your list: " + f.nextName + (f.nextCost > 0 ? " for " + m.of(f.nextCost) + "." : ".") : ""), "tab:0", "Go Home");
            case "upgrade": if(f.stockedSales)return new Answer("Upgrades and managers improve each stocked sale. Managers add 15% to income, and supplies set how long sales continue.", "tab:1", "Open Business");
                return new Answer("Buy more units to earn more from the same business. Upgrades and staff raise income further, and a manager makes your shop earn 80% (instead of 60%) while you are away. Upgrade the business that pays back fastest — the detail page shows \"Pays back in\".", "tab:1", "Open Business");
            case "offline": if(f.stockedSales)return new Answer(
                "Stocked businesses pay 30% automatically for up to "+f.offlineHours+" hours. "+
                (f.adFree?"Claim the remaining 70% with no ad.":"Watch an optional ad for the remaining 70%.")+
                " Empty shops don't sell; property rent and dividends are separate.", null, null);
                return new Answer("While you are away your shops keep earning — 60% of the normal rate, or 80% if the shop has a manager — for up to 8 hours. Open the app to collect. Taxes keep building up in the meantime, so check them when you return.", null, null);
            case "boost": return new Answer("A boost doubles your income for 30 minutes per video, stacking up to 4 hours, up to " + Boost.PER_DAY + " times a day. Use it when you will play for a while, or before you go away.", "tab:0", "Go Home");
            case "missions": return new Answer("Missions refresh daily and pay cash; awards (milestones) pay once. Log in every day to keep your streak — a longer streak pays a bigger daily reward. Claim them from the Empire tab.", "empire:3", "Open Missions");
            case "cities": return new Answer("New cities are coming in a later update, Seth. For now you grow your empire in one city, and once Properties open you will find homes and flats across Pune, Hyderabad, Bengaluru, Delhi and Mumbai.", null, null);
            case "festival": return new Answer("Festivals like Holi and Wedding Season give a bonus to some businesses for a limited time (you will see a banner on Home). Build before the festival and collect while it lasts.", null, null);
            case "hustle": return new Answer("Hustles are quick side jobs on Home — tap and earn. They are how you get your first rupees. Once you own a few shops, hustles matter less, but they still pay a festival bonus.", "tab:0", "Go Home");
            case "save":
                String local = "Your progress saves on this phone. ";
                String backup = !f.cloudAvailable ? "Cloud backup isn't available in this build."
                    : f.cloudPaused ? "Cloud backup is paused on this phone. You can resume it in Settings."
                    : !f.cloudSignedIn ? "Use the Play Games sign-in in Settings to set up cloud backup."
                    : "You're signed in to Play Games. Check the backup status in Settings; signing in alone doesn't confirm a backup.";
                return new Answer(local + backup + " Don't uninstall until you've verified your backup.", "empire:5", "Open Settings");
            case "premium": return new Answer("The Shop has Remove Ads and other upgrades. Ads in this game are optional boosts — you choose to watch them. Nothing is ever required to pay.", "empire:8", "Open Shop");
            case "notify": return new Answer("Reminders tell you when your shops have earned a lot, a tax bill is due, or a festival starts. If you are not getting them, allow notifications for this app in your phone Settings and turn reminders on in the game Settings.", "empire:5", "Open Settings");
            case "level": return new Answer("You gain XP from hustles, buying, missions and upgrades. Each level opens bigger businesses — the Business tab shows the level a locked business needs. You are level " + f.level + ".", "tab:1", "Open Business");
            case "licence2": return new Answer("Bigger businesses need two things: enough level and a licence, which comes from reputation. Pay taxes on time, finish missions and hustles, and buy luxury later to raise it. The Licences card in Empire shows exactly what the next one needs.", "empire:9", "Open Licences");
            case "networth": return new Answer("Net worth is your cash plus everything you own: shops, properties, shares and luxury. It decides what opens next — Properties and the Bank at ₹1 lakh, Luxury at ₹10 lakh, the Exchange listing at ₹1 crore." + (f.worth > 0 ? " You are at " + m.of(f.worth) + "." : ""), null, null);
            case "payback": return new Answer("Always look at \"Pays back in\" on the business page and buy the shortest one first. Cheap upgrades on a business you already own usually beat a brand-new expensive shop early on." + (!f.nextName.isEmpty() ? " Your next new business is " + f.nextName + "." : ""), "tab:1", "Open Business");
            case "manager2": if(f.stockedSales)return new Answer("A manager adds 15% to stocked sales, but does not stretch stock or change the offline split.", "tab:1", "Open Business");
                return new Answer("A manager runs the shop while you are away: offline earnings rise from 60% to 80%. Buy one for the businesses that earn the most, once you can spare the money." + (f.managers > 0 ? " You already have " + f.managers + "." : ""), "tab:1", "Open Business");
            case "hurdle": return new Answer("Money can leave too: taxes, late fees, loan interest, luxury sell-back loss and shops closed for unpaid tax. Keep a cash reserve, pay bills on time and do not borrow for luxury. Most losses in this game are avoidable.", "empire:6", "Open Taxes");
            case "slow": return new Answer("Growth feels slow when money sits idle. Spend on the shortest payback first, collect the coin bubbles, use a boost while you play, and keep taxes paid. Come back a few times a day — offline earnings add up to 8 hours each time.", "tab:1", "Open Business");
            case "sell": return new Answer("You can sell a business, property or luxury item, but you lose part of its value — luxury returns 70%. Selling is rarely better than upgrading, so only do it if you need cash for tax.", null, null);
            case "settings": return new Answer("Sound, music, vibration, reminders, theme and your company name are in Settings (the gear on the Empire tab).", "empire:5", "Open Settings");
            case "language": return new Answer("The game is in English for now, but I understand Hindi, Telugu and Tamil spellings when you type. Hindi and Telugu screens are planned for a later update.", null, null);
            case "free": return new Answer("The game is free and you can play it fully without paying. Ads are optional boosts. The Shop has Remove Ads, packs and the Seth Pass for people who want to support the game — nothing is required.", "empire:8", "Open Shop");
            case "contact": return new Answer("Sorry you hit a problem, Seth. Close and reopen the app first — your progress is saved automatically. If it keeps happening, use the \"Tell the developer\" link under my answers or the developer contact on the Play Store page, and tell us your phone model and what you tapped.", "empire:5", "Open Settings");
            case "privacy": return new Answer("The game works offline and keeps your progress on this phone. I never send your questions anywhere. Ads and purchases use Google services as the Play Store requires — the privacy policy in Settings explains it.", "empire:5", "Open Settings");
            case "goal": return new Answer("Build every business, grow to a huge net worth, and then list on the Bharat Exchange to restart with permanent Founder Shares. Each restart makes you faster. There is no final end — the aim is the biggest empire in India.", null, null);
            case "unlock": return new Answer("Things open as you grow: the Market with 2 kinds of business, Properties and the Bank at ₹1 lakh net worth, Luxury at ₹10 lakh. The Exchange listing opens at the very end, once every business is open. Bigger businesses need level and a licence. " + (f.stage < 9 ? "Keep growing — the next one will open soon." : ""), null, null);
            case "bubbles": return new Answer("The coins floating above your shops are their earnings so far. Tap them to collect — they also fill up while you are away (the tijori), so open the app regularly.", "tab:0", "Go Home");
            case "traffic": return new Answer("The cars, autos and buses on the roads, and the people on the pavements, are the life of your city. They are for show and for fun — your income comes from your businesses.", null, null);
            case "gold": return new Answer("Gold, crypto and fixed deposits are not in this game. You can invest in shares in the Market, buy Properties for rent and keep savings in the Bank — those are the money tools here.", null, null);
            case "multiplayer": return new Answer("The game is single-player and works offline. There are no friend lists or rankings yet — they may come in a later update.", null, null);
            case "rate": return new Answer("If you enjoy the game, a rating on the Play Store helps us a lot. Thank you, Seth!", null, null);
            case "playtime": return new Answer("The first businesses open in minutes, the bigger ones take days of short visits, and each Exchange listing starts a faster second round. Short visits a few times a day work best.", null, null);
            case "cheat": return new Answer("No shortcuts in my books, Seth — the game keeps honest accounts. The fastest legal way is the shortest payback, boosts while you play, and taxes always paid.", null, null);
            case "newgame": return new Answer("Starting again is in Settings. It erases your progress, so think twice — if you only want a faster second round, list on the Bharat Exchange instead and keep your Founder Shares.", "empire:5", "Open Settings");
            case "sharesbuy": return new Answer("Buy a company after a dip and sell some after a long rise; spread across several companies; never put your tax money in shares. Prices follow a fixed schedule, so the candles and the Bharat 50 index show the trend.", "tab:2", "Open Market");
            case "window": return new Answer("Come back every day: the daily reward grows with your login streak, and missions refresh daily. Missing a day resets the streak.", "empire:3", "Open Missions");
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
        String s = "Everything you earn goes straight into your bank balance, which pays no interest. You can hold up to 3 loans at once, each at 3% a day, and pay any of them back at any time. Together they can reach about half of what you own, set by your credit score — expensive, so repay quickly. Pay late and the bank adds a 5% fee, doubles the interest and takes half your income until it is cleared. Paying on time raises your credit score.";
        if (f.cash > 0) s += " Your bank balance: " + m.of(f.cash) + ".";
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
        return new Answer("Keep upgrading the business that pays back fastest, collect coin bubbles, and keep taxes paid. You are doing well, Seth!", "tab:1", "Open Business");
    }
}
