package in.bharatempire.game;
final class SupplyManagerCheck {
    static void eq(double expected,double actual){
        if(Math.abs(expected-actual)>1e-7)throw new AssertionError(expected+" != "+actual);
    }
    public static void main(String[] args){
        BusinessSupplies s=new BusinessSupplies();
        double price=s.refillPrice(0,BusinessSupplies.MAX_SECONDS);
        SupplyManager.Plan empty=SupplyManager.plan(s,0,1,0,price-1,true,60);
        eq(0,empty.activeSeconds);eq(0,empty.suppliesSpent);eq(price-1,empty.cash);
        SupplyManager.Plan plan=SupplyManager.plan(s,0,1,0,price,true,60);
        eq(60,plan.activeSeconds);eq(price,plan.suppliesSpent);eq(0,plan.cash);
        eq(BusinessSupplies.MAX_SECONDS-60,plan.stockCredits);eq(price,plan.lastRefillCost);
        SupplyManager.Plan manual=SupplyManager.plan(s,0,1,60,0,false,120);
        eq(60,manual.activeSeconds);eq(0,manual.suppliesSpent);
        s.activate(0,1);s.consume(0,1,BusinessSupplies.START_SECONDS);
        eq(price*(60.0/BusinessSupplies.MAX_SECONDS),s.useManagedBalance(0,plan.stockCredits,
            plan.suppliesSpent,plan.lastRefillCost,plan.lastBatchSize));
        eq(price,s.costBasis(0)+price*(60.0/BusinessSupplies.MAX_SECONDS));
        eq(0,ManagerProfit.cut(-100));eq(0,ManagerProfit.cut(0));eq(25,ManagerProfit.cut(50));
        eq(-1,SupplyManager.productBusiness(null));
        for(int i=0;i<GameContent.BUSINESS_NAMES.length;i++)eq(i,SupplyManager.productBusiness(SupplyManager.productId(i)));
        try{SupplyManager.plan(s,0,1,0,Double.NaN,true,60);throw new AssertionError("NaN accepted");}
        catch(IllegalArgumentException expected){}
        System.out.println("Supply manager: refills, stock basis and positive-profit share passed");
    }
}
