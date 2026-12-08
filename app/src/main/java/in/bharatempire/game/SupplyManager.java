package in.bharatempire.game;

/** Pure planning for opt-in managed supply. Committing a plan is the caller's responsibility. */
final class SupplyManager {
    private SupplyManager() {}

    static final long DAY_MS = 86_400_000L;
    static final double MAX_OFFLINE_SECONDS = Shop.PASS_OFFLINE_CAP_SECONDS;
    private static final double EPSILON = 0.000001;
    private static final String[] PRODUCT_IDS = {
        "manager_chai_stall", "manager_kirana_shop", "manager_food_truck",
        "manager_restaurant", "manager_delivery_fleet", "manager_textile_factory",
        "manager_it_startup", "manager_shopping_mall", "manager_solar_farm",
        "manager_business_conglomerate", "manager_pharma_lab", "manager_ev_manufacturing"
    };

    static String productId(int business) {
        return business >= 0 && business < PRODUCT_IDS.length ? PRODUCT_IDS[business] : null;
    }

    /** The product fixes the recipient's business. Restore does not permit switching a SKU to another business. */
    static int productBusiness(String productId) {
        for (int i = 0; i < PRODUCT_IDS.length; i++) {
            if (PRODUCT_IDS[i].equals(productId)) return i;
        }
        return -1;
    }

    static final class Plan {
        final double activeSeconds, stockCredits, cash, salarySpent, suppliesSpent;
        final long paidUntilMs;
        final int refills;
        Plan(double active, double stock, double cash, double salary, double cost, long until, int refills) {
            this.activeSeconds = active;
            this.stockCredits = stock;
            this.cash = cash;
            this.salarySpent = salary;
            this.suppliesSpent = cost;
            this.paidUntilMs = until;
            this.refills = refills;
        }
        boolean needsAtomicSave() { return salarySpent > 0 || suppliesSpent > 0; }
    }

    /**
     * One eligible operating interval: no taxes/construction suspension or speculative future revenue.
     * Caller passes remaining cash in business-index order and never calls this on a disabled feature or
     * invalid wall-clock interval. A salaried manager bills at the start of the first eligible shift and
     * every 24h of wall time after it, only when funds permit; missed days never accrue debt. When stock
     * is empty, funds must cover the salary and first refill together. Permanent
     * managers skip salary but still pay normal refill costs. Existing stock always remains usable.
     */
    static Plan plan(BusinessSupplies supplies, int business, int units, double stockCredits, double cash,
                     boolean hired, boolean permanent, long paidUntilMs, double dailySalary,
                     long startMs, double requestedSeconds) {
        if (supplies == null || business < 0 || business >= GameContent.BUSINESS_NAMES.length || units < 0
                || units > 1_000_000 || !finiteNonnegative(cash) || !finiteNonnegative(stockCredits)
                || stockCredits > BusinessSupplies.MAX_STOCK || paidUntilMs < 0 || startMs < 0
                || startMs > Long.MAX_VALUE - DAY_MS - 2L * (long) (MAX_OFFLINE_SECONDS * 1000)
                || !finiteNonnegative(requestedSeconds) || requestedSeconds > MAX_OFFLINE_SECONDS
                || (hired && !permanent && (!(dailySalary >= 1) || !Double.isFinite(dailySalary)))) {
            throw new IllegalArgumentException("Invalid supply-manager plan");
        }
        double left = units > 0 ? requestedSeconds : 0;
        double active = 0, salarySpent = 0, suppliesSpent = 0;
        int refills = 0;
        long nextDue = paidUntilMs;
        while (left > EPSILON) {
            // Use integral milliseconds for the salary boundary without changing credit precision.
            long now = startMs + Math.round(active * 1000);
            boolean managerOn = permanent || (hired && nextDue > now && nextDue <= now + DAY_MS);
            final boolean empty = stockCredits <= EPSILON;
            final double refillCredits = empty ? Math.max(0, (double) units * BusinessSupplies.MAX_SECONDS - stockCredits) : 0;
            final double refillCost = empty ? supplies.refillPrice(business, refillCredits) : 0;
            // Do not charge for a shift that cannot start. At an empty shop the
            // same wallet must cover both the new salary and the first refill.
            if (!managerOn && hired && nextDue <= now && cash >= dailySalary
                    && (!empty || cash - dailySalary >= refillCost)) {
                cash -= dailySalary;
                salarySpent += dailySalary;
                nextDue = now + DAY_MS;
                managerOn = true;
            }
            if (empty) {
                if (!managerOn || cash < refillCost) break;
                cash -= refillCost;
                stockCredits += refillCredits;
                suppliesSpent += refillCost;
                refills++;
            }
            double seconds = Math.min(left, stockCredits / units);
            if (managerOn && !permanent) {
                seconds = Math.min(seconds, (nextDue - now) / 1000.0);
            }
            if (!(seconds > EPSILON)) break;
            stockCredits = Math.max(0, stockCredits - seconds * units);
            active += seconds;
            left -= seconds;
        }
        return new Plan(active, stockCredits, cash, salarySpent, suppliesSpent, nextDue, refills);
    }

    private static boolean finiteNonnegative(double n) { return Double.isFinite(n) && n >= 0; }
}
