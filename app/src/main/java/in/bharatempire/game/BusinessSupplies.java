package in.bharatempire.game;

import java.util.Map;

/** Closed-test stock ledger. One credit runs one owned unit for one second. */
final class BusinessSupplies {
    static final String[] INPUTS = {
        "Tea leaves, milk and sugar", "Groceries and packaged stock", "Food ingredients and packaging",
        "Fresh produce and cooking supplies", "Fuel and packing supplies", "Yarn and dyes",
        "Server and software credits", "Retail stock and operating supplies", "Maintenance and inverter supplies",
        "Operating supplies and service contracts", "Lab reagents and packaging", "Battery cells and components"
    };
    static final int START_SECONDS = 600, MAX_SECONDS = 1800;
    static final double MAX_STOCK = 1_000_000.0 * MAX_SECONDS;
    private final double[] stock = new double[GameContent.BUSINESS_NAMES.length];
    private final boolean[] started = new boolean[stock.length];

    void activate(int j, int units) {
        if (units <= 0 || started[j]) return;
        started[j] = true;
        stock[j] = (double) units * START_SECONDS;
    }
    double available(int j, int units) { return units > 0 ? stock[j] / units : 0; }
    double consume(int j, int units, double requestedSeconds) {
        if (units <= 0 || requestedSeconds <= 0 || !Double.isFinite(requestedSeconds)) return 0;
        activate(j, units);
        double used = Math.min(requestedSeconds, available(j, units));
        stock[j] = Math.max(0, stock[j] - used * units);
        return used;
    }
    double refillCredits(int j, int units) {
        if (units <= 0) return 0;
        activate(j, units);
        return Math.max(0, (double) units * MAX_SECONDS - stock[j]);
    }
    double refillPrice(int j, double credits) {
        return credits > 0 ? Math.max(1, Math.ceil(GameContent.BUSINESS_RATE[j] * credits * .20)) : 0;
    }
    void refill(int j, double credits) {
        stock[j] = clean(stock[j] + clean(credits));
    }
    void load(Map<String, String> values) {
        for (int j = 0; j < stock.length; j++) {
            started[j] = "1".equals(values.get("suInit" + j));
            try { stock[j] = started[j] ? clean(Double.longBitsToDouble(Long.parseLong(values.get("su" + j)))) : 0; }
            catch (RuntimeException ignored) { stock[j] = 0; }
        }
    }
    void save(Map<String, Object> values) {
        for (int j = 0; j < stock.length; j++) {
            if (!started[j]) continue;
            values.put("suInit" + j, 1);
            values.put("su" + j, Double.doubleToLongBits(stock[j]));
        }
    }
    static double clean(double amount) {
        return Double.isFinite(amount) ? Math.max(0, Math.min(amount, MAX_STOCK)) : 0;
    }
}
