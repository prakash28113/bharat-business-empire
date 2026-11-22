package in.bharatempire.game;

/**
 * Luxury assets (Figma 34:183–34:571). All names are fictional. Owning items adds Luxury Score;
 * score raises reputation, which multiplies business and rent income (+1% per 400 score, max +25%).
 * Every item has an upkeep charged per second (at the offline efficiency while away). Items persist
 * across prestige milestones and sell back at 70% of price.
 */
final class Luxury {
    private Luxury() {}

    static final int CARS = 0, MANSIONS = 1, JETS = 2, YACHTS = 3;
    static final String[] CATEGORY = {"Supercars", "Mansions", "Private jets", "Yachts"};
    /** Category unlocks: prestige level and/or net worth. */
    static final int[] CATEGORY_PRESTIGE = {0, 0, 3, 0};
    static final double[] CATEGORY_NET_WORTH = {0, 1e7, 0, 1e8};   // ₹1 crore, ₹10 crore

    static final int[] KIND = {CARS, CARS, CARS, MANSIONS, MANSIONS, MANSIONS, JETS, JETS, JETS, YACHTS, YACHTS, YACHTS};
    static final String[] NAME = {"Bijli E-Volt GT", "Vega Strada V12", "Raja Classic 1962",
            "Lutyens Garden Bungalow", "Malabar Hill Sea House", "Udaipur Lake Palace Suite",
            "Garuda Lite", "Garuda Long-Range", "Vayu Sky Palace",
            "Konkan Cruiser", "Arabian Pearl", "Andaman Superyacht"};
    static final String[] SUBTITLE = {"Fictional Indian EV grand tourer", "Fictional Italian-style supercar", "Fictional restored roadster",
            "Fictional colonial-era bungalow, New Delhi", "Fictional sea-facing villa, Mumbai", "Fictional heritage lake suite, Udaipur",
            "Fictional light business jet", "Fictional long-range jet", "Fictional widebody private airliner",
            "Fictional 60 ft cruiser", "Fictional 120 ft motor yacht", "Fictional 280 ft superyacht"};
    static final String[] STAT_LABEL = {"TOP SPEED", "TOP SPEED", "TOP SPEED", "ROOMS", "ROOMS", "ROOMS", "RANGE", "RANGE", "RANGE", "LENGTH", "LENGTH", "LENGTH"};
    static final String[] STAT = {"260 km/h", "340 km/h", "180 km/h", "8", "14", "22", "4,000 km", "11,000 km", "16,000 km", "60 ft", "120 ft", "280 ft"};
    /** v0.9 long-game prices: 100× v0.8. Resale uses the v0.8 price ({@link #RESALE}). */
    static final double[] RESALE = {85e5, 4.5e7, 1.2e8, 2.5e8, 9e8, 3e9, 6e8, 2.5e9, 1e10, 1e8, 1.5e9, 8e9};
    static final double[] PRICE = {85e7, 4.5e9, 1.2e10, 2.5e10, 9e10, 3e11, 6e10, 2.5e11, 1e12, 1e10, 1.5e11, 8e11};
    static final int[] SCORE = {180, 350, 420, 600, 1100, 2400, 900, 2000, 5000, 500, 1500, 4500};
    /** Upkeep in rupees per minute (displayed); stored per second below. */
    static final double[] UPKEEP_PER_MIN = {900, 4200, 2600, 6000, 15000, 40000, 12000, 35000, 120000, 5000, 25000, 90000};
    static final int[] ITEM_PRESTIGE = {0, 0, 3, 0, 0, 2, 3, 4, 5, 0, 0, 4};
    static final int[] COLOR = {0xff5fd0c0, 0xfff27a66, 0xfff5c15a, 0xfff0a23b, 0xff62cdbf, 0xffe46a95, 0xfff6f0e4, 0xffdcd3c2, 0xfff5b65a, 0xfff6f0e4, 0xffdcd3c2, 0xfff5b65a};
    static final int COUNT = NAME.length;

    static int score(int[] owned) { int s = 0; for (int i = 0; i < COUNT; i++) if (owned[i] > 0) s += SCORE[i]; return s; }
    /** Reputation bonus in percent: +1% per 400 score, capped at +25%. */
    static double reputationPct(int score) { return Math.min(25, score / 400.0); }
    static double multiplier(int[] owned) { return 1 + reputationPct(score(owned)) / 100; }
    /** Simple model: luxury has no upkeep; it only adds reputation (a permanent income boost). */
    static double upkeepPerSecond(int[] owned) { return 0; }
    static double saleValue(int item) { return RESALE[item] * .7; }
    static int ownedIn(int[] owned, int kind) { int n = 0; for (int i = 0; i < COUNT; i++) if (KIND[i] == kind && owned[i] > 0) n++; return n; }

    static boolean categoryUnlocked(int kind, int prestige, double netWorth) { return prestige >= CATEGORY_PRESTIGE[kind] && netWorth >= CATEGORY_NET_WORTH[kind]; }
    /** Null when the item can be bought, otherwise the blocking reason. */
    static String blocker(int item, int[] owned, int prestige, double netWorth, double cash) {
        if (owned[item] > 0) return "Owned";
        int kind = KIND[item];
        if (!categoryUnlocked(kind, prestige, netWorth)) return CATEGORY_PRESTIGE[kind] > 0 ? "Unlocks at Prestige " + CATEGORY_PRESTIGE[kind] : "Unlocks at " + FinanceDisplay.money(CATEGORY_NET_WORTH[kind]) + " net worth";
        if (prestige < ITEM_PRESTIGE[item]) return "Unlocks at Prestige " + ITEM_PRESTIGE[item];
        if (!Economy.canSpend(cash, PRICE[item])) return "Need " + FinanceDisplay.money(PRICE[item] - cash) + " more";
        return null;
    }
}
