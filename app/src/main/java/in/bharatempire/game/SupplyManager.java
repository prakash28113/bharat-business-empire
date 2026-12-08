package in.bharatempire.game;

/** Pure planning for opt-in managed supply. Committing a plan is the caller's responsibility. */
final class SupplyManager {
    private SupplyManager() {}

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
        final double activeSeconds, stockCredits, cash, suppliesSpent, lastRefillCost, lastBatchSize;
        final int refills;
        Plan(double active,double stock,double cash,double spent,double lastCost,double lastBatch,int refills){
            activeSeconds=active;stockCredits=stock;this.cash=cash;suppliesSpent=spent;
            lastRefillCost=lastCost;lastBatchSize=lastBatch;this.refills=refills;
        }
        boolean needsAtomicSave(){return suppliesSpent>0;}
    }

    /** Only buys supplies from the opening wallet. Salary is never a prerequisite for operating. */
    static Plan plan(BusinessSupplies supplies,int business,int units,double stockCredits,double cash,
            boolean managed,double requestedSeconds){
        if(supplies==null||business<0||business>=GameContent.BUSINESS_NAMES.length||units<0||units>1_000_000
                ||!finiteNonnegative(cash)||!finiteNonnegative(stockCredits)||stockCredits>BusinessSupplies.MAX_STOCK
                ||!finiteNonnegative(requestedSeconds)||requestedSeconds>MAX_OFFLINE_SECONDS)
            throw new IllegalArgumentException("Invalid supply-manager plan");
        double left=units>0?requestedSeconds:0, active=0, spent=0, lastCost=0, lastBatch=0;
        int refills=0;
        while(left>EPSILON){
            if(stockCredits<=EPSILON){
                if(!managed)break;
                double added=(double)units*BusinessSupplies.MAX_SECONDS-stockCredits;
                double cost=supplies.refillPrice(business,added);
                if(cash<cost)break;
                cash-=cost;spent+=cost;stockCredits+=added;refills++;
                lastCost=cost; lastBatch=stockCredits;
            }
            double seconds=Math.min(left,stockCredits/units);
            if(seconds<=EPSILON)break;
            active+=seconds;left-=seconds;stockCredits=Math.max(0,stockCredits-seconds*units);
        }
        return new Plan(active,stockCredits,cash,spent,lastCost,lastBatch,refills);
    }
    private static boolean finiteNonnegative(double n){return Double.isFinite(n)&&n>=0;}
}
