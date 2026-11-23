package in.bharatempire.game;

/**
 * Shop catalog (v0.9). Product ids must match the products created in Google Play Console.
 * Fallback prices are shown until Google Play returns the real local price.
 */
final class Shop {
    static final int ONE_TIME = 0, CONSUMABLE = 1, SUBSCRIPTION = 2;
    static final String STARTER = "starter_pack", REMOVE_ADS = "remove_ads", PASS = "seth_pass_monthly", INCOME_X2 = "income_x2",
            TIJORI_S = "tijori_small", TIJORI_M = "tijori_medium", TIJORI_L = "tijori_large", SKIPS = "build_skips_5", FESTIVAL = "festival_bundle";
    static final String[] IDS = {STARTER, PASS, INCOME_X2, REMOVE_ADS, TIJORI_S, TIJORI_M, TIJORI_L, SKIPS, FESTIVAL};
    static final int[] TYPE = {ONE_TIME, SUBSCRIPTION, ONE_TIME, ONE_TIME, CONSUMABLE, CONSUMABLE, CONSUMABLE, CONSUMABLE, CONSUMABLE};
    static final String[] NAME = {"Starter Pack", "Seth Pass", "2× Income Forever", "Remove Ads", "Small Tijori", "Big Tijori", "Royal Tijori", "5 Construction Skips", "Festival Bundle"};
    static final String[] FALLBACK_PRICE = {"₹49", "₹99/month", "₹299", "₹149", "₹29", "₹99", "₹299", "₹49", "₹199"};
    static final String[] ICON = {"gift", "crown", "bolt", "play", "coin", "coin", "coin", "crane", "star"};
    static final String[] DESC = {
            "2× income for 24 hours, a 4th hustle slot forever and a gold avatar frame. Only in your first 3 days.",
            "Tax autopay, 12 h offline earnings (instead of 8), video rewards without watching, and a 4th hustle slot.",
            "Doubles all business and rent income, forever.",
            "Get every video reward instantly, without watching the video.",
            "4 hours of your current income, instantly.",
            "1 day of your current income, instantly.",
            "4 days of your current income, instantly.",
            "Finish any construction instantly. Use them whenever you like.",
            "3 days of income and the festive avatar frame. Only during festival seasons."};
    /** Hours of income granted by the cash packs (Tijori S/M/L, Festival), and the minimum rupees. */
    static final double TIJORI_S_H = 4, TIJORI_M_H = 24, TIJORI_L_H = 96, FESTIVAL_H = 72;
    static final double TIJORI_S_MIN = 5000, TIJORI_M_MIN = 30000, TIJORI_L_MIN = 150000, FESTIVAL_MIN = 100000;
    static final long STARTER_WINDOW_MS = 3L * 86_400_000L, STARTER_BOOST_MS = 86_400_000L;
    static final int SKIPS_PER_PACK = 5;
    /** Offline earnings cap with the Seth Pass. */
    static final int PASS_OFFLINE_CAP_SECONDS = 12 * 3600;
    private Shop() {}

    static int index(String id) { for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return i; return -1; }
    static int type(String id) { int i = index(id); return i < 0 ? CONSUMABLE : TYPE[i]; }

    /** Cash for a pack: hours × income per second, at least the floor. */
    static double cash(double hours, double floor, double incomePerSecond) {
        double v = Math.max(0, Double.isNaN(incomePerSecond) ? 0 : incomePerSecond) * hours * 3600;
        return Math.max(floor, Math.round(v / 10) * 10.0);
    }

    /** Festival seasons (month 1-12, day): Republic Day, Holi, IPL, Independence Day, Navratri–Diwali, Wedding season. */
    static final int[][] FESTIVALS = {{1, 20, 1, 30}, {3, 1, 3, 20}, {3, 21, 5, 31}, {8, 10, 8, 20}, {10, 1, 11, 10}, {11, 15, 12, 15},
            {1, 1, 1, 9}, {1, 10, 1, 19}, {6, 1, 6, 30}, {8, 25, 9, 10}, {9, 20, 9, 30}, {12, 20, 12, 31}};
    static final String[] FESTIVAL_NAMES = {"Republic Day", "Holi", "IPL Season", "Independence Day", "Diwali", "Wedding Season",
            "New Year", "Sankranti & Pongal", "Monsoon Sale", "Ganesh Chaturthi", "Navratri", "Christmas"};
    static final int DIWALI = 4, NEW_YEAR = 6;
    /** Index of the festival running on this calendar date, or -1. */
    static int festival(int month, int day) {
        int d = month * 100 + day;
        for (int i = 0; i < FESTIVALS.length; i++) { int a = FESTIVALS[i][0] * 100 + FESTIVALS[i][1], b = FESTIVALS[i][2] * 100 + FESTIVALS[i][3]; if (d >= a && d <= b) return i; }
        return -1;
    }
}
