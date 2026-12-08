package in.bharatempire.game;

import java.util.HashMap;
import java.util.Map;

/** Closed-test stock ledger. One credit runs one owned unit for one second. */
final class BusinessSupplies {
    static boolean enabled(boolean packagedSupply, boolean qaPackage, boolean launcherOverride) {
        return packagedSupply || (qaPackage && launcherOverride);
    }

    static final String[] INPUTS = {
        "Tea leaves \u00b7 Milk \u00b7 Sugar", "Groceries \u00b7 Packaged stock", "Ingredients \u00b7 Takeaway packaging",
        "Fresh produce \u00b7 Kitchen supplies", "Fuel \u00b7 Packing supplies", "Yarn \u00b7 Dyes",
        "Server credits \u00b7 Software credits", "Retail stock \u00b7 Operating supplies", "Maintenance parts \u00b7 Inverter supplies",
        "Operating supplies \u00b7 Service contracts", "Reagents \u00b7 Packaging", "Battery cells \u00b7 Components"
    };
    static final int START_SECONDS = 600, MAX_SECONDS = 1800;
    static final double OFFLINE_AUTOMATIC = .30;
    static double offlineBonus(double stockedNet){
        return Double.isFinite(stockedNet) && stockedNet > 0 ? stockedNet * (1-OFFLINE_AUTOMATIC) : 0;
    }
    static final double MAX_STOCK = 1_000_000.0 * MAX_SECONDS;
    private final double[] stock = new double[GameContent.BUSINESS_NAMES.length];
    private final double[] basis = new double[stock.length];
    private final boolean[] started = new boolean[stock.length];

    void activate(int j, int units) {
        if (units <= 0 || started[j]) return;
        started[j] = true;
        stock[j] = (double) units * START_SECONDS;
    }
    double credits(int j){return stock[j];}
    double costBasis(int j){return basis[j];}
    double useManagedBalance(int j,double balance,double refillSpend,double lastRefillCost,double lastBatchSize){
        double old=basis[j];
        basis[j]=ManagerProfit.remainingBasis(old,stock[j],refillSpend,lastRefillCost,lastBatchSize,balance);
        stock[j]=clean(balance);
        return ManagerProfit.usedBasis(old,refillSpend,basis[j]);
    }
    double available(int j, int units) { return units > 0 ? stock[j] / units : 0; }
    double consume(int j, int units, double requestedSeconds) {
        if (units <= 0 || requestedSeconds <= 0 || !Double.isFinite(requestedSeconds)) return 0;
        activate(j, units);
        double used = Math.min(requestedSeconds, available(j, units));
        useManagedBalance(j, Math.max(0, stock[j] - used * units), 0,0,0);
        return used;
    }
    double refillCredits(int j, int units) {
        if (units <= 0) return 0;
        activate(j, units);
        return Math.max(0, (double) units * MAX_SECONDS - stock[j]);
    }
    /** Only buy stock already disclosed in the quote; stock used since then is not a price increase. */
    double quotedRefillCredits(int j,int units,double quotedCredits) {
        if(!Double.isFinite(quotedCredits)||quotedCredits<=0)return 0;
        return Math.min(refillCredits(j,units),quotedCredits);
    }
    double refillPrice(int j, double credits) {
        return credits > 0 ? Math.max(1, Math.ceil(GameContent.BUSINESS_RATE[j] * credits * .20)) : 0;
    }
    void refill(int j, double credits) {
        stock[j] = clean(stock[j] + clean(credits));
        if(credits>0)basis[j]+=refillPrice(j,credits);
    }
    interface Writer { boolean save(Map<String,Object> state); }

    /** Stage the debit and stock together. Update the live model only after the writer succeeds. */
    boolean persistRefill(Map<String,Object> before,int j,double credits,double remainingCash,Writer writer) {
        if(j<0||j>=stock.length||!started[j]||!Double.isFinite(credits)||credits<=0
            ||!Double.isFinite(remainingCash)||remainingCash<0)return false;
        Map<String,Object> next=new HashMap<>(before);
        next.put("cash",Double.doubleToRawLongBits(remainingCash));
        next.put("suInit"+j,1);
        next.put("su"+j,Double.doubleToRawLongBits(clean(stock[j]+clean(credits))));
        next.put("suCost"+j,Double.doubleToRawLongBits(basis[j]+refillPrice(j,credits)));
        return writer.save(next);
    }
    void load(Map<String, String> values) {
        for (int j = 0; j < stock.length; j++) {
            started[j] = "1".equals(values.get("suInit" + j));
            try { stock[j] = started[j] ? clean(Double.longBitsToDouble(Long.parseLong(values.get("su" + j)))) : 0; }
            catch (RuntimeException ignored) { stock[j] = 0; }
            try { basis[j] = stock[j]>0?Math.max(0,ManagerProfit.clean(Double.longBitsToDouble(
                Long.parseLong(values.get("suCost"+j))))):0; }
            catch (RuntimeException ignored) { basis[j]=0; }
        }
    }
    void save(Map<String, Object> values) {
        for (int j = 0; j < stock.length; j++) {
            if (!started[j]) continue;
            values.put("suInit" + j, 1);
            values.put("su"+j, Double.doubleToLongBits(stock[j]));
            values.put("suCost"+j,Double.doubleToLongBits(basis[j]));
        }
    }
    static double clean(double amount) {
        return Double.isFinite(amount) ? Math.max(0, Math.min(amount, MAX_STOCK)) : 0;
    }
}
