package in.bharatempire.game;

/** Cumulative per-shop profit; day boundaries match the game's UTC daily mechanics. */
final class ManagerProfit {
    static final long DAY_MS = 86_400_000L;
    private ManagerProfit() {}
    static long day(long when) { return 1+Math.floorDiv(when,DAY_MS); }
    static long untilTomorrow(long when) { return DAY_MS-Math.floorMod(when,DAY_MS); }
    static double clean(double value) {
        return Double.isFinite(value)&&Math.abs(value)<=1e100?value:0;
    }
    static double cut(double netProfit) {return Math.max(0,clean(netProfit))*.5;}
    static long cutPaise(double netProfit) {
        return (long)Math.floor(Math.min(Long.MAX_VALUE,cut(netProfit))+1e-8);
    }
    /** Computes the contingent salary once across every slice of one offline offer (per business and day). */
    static final class Offer {
        private long saleDay=-1;
        private double extra,previous;
        double withhold(long day,double realizedProfit,double newBonus,boolean paise){
            if(day!=saleDay){saleDay=day;extra=0;previous=0;}
            extra+=Math.max(0,newBonus);
            double next=paise?cutPaise(realizedProfit+extra)-cutPaise(realizedProfit)
                             :cut(realizedProfit+extra)-cut(realizedProfit);
            double adjustment=next-previous;
            previous=next;
            return adjustment;
        }
    }
    /** Unspent paid stock basis; free starter stock and older saves default to zero. */
    static double remainingBasis(double beforeBasis,double beforeStock,double refillSpend,
           double lastRefillCost,double latestBatchSize,double remainingStock) {
        if(remainingStock<=0)return 0;
        if(refillSpend>0)return lastRefillCost*remainingStock/latestBatchSize;
        return beforeStock>0?beforeBasis*Math.min(1,remainingStock/beforeStock):0;
    }
    static double usedBasis(double beforeBasis,double refillSpend,double remainder) {
        return Math.max(0,beforeBasis+refillSpend-remainder);
    }
}
