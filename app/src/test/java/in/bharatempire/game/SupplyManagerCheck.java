package in.bharatempire.game;

final class SupplyManagerCheck {
    private static final long START = 1_796_696_000_000L;
    private static final BusinessSupplies SUPPLIES = new BusinessSupplies();
    private static int checks;
    private static void eq(double expected, double actual) {
        checks++;
        if (Math.abs(expected - actual) > 0.00000001) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
    private static void check(boolean value) {
        checks++;
        if (!value) throw new AssertionError("Failed check " + checks);
    }
    private static SupplyManager.Plan plan(int units, double stock, double cash, boolean hired,
            boolean permanent, long paidUntil, double salary, long now, double seconds) {
        return SupplyManager.plan(SUPPLIES, 0, units, stock, cash, hired, permanent, paidUntil,
            salary, now, seconds);
    }
    public static void main(String[] args) {
        SupplyManager.Plan p = plan(1,0,1000,true,false,0,5,START,60);
        eq(60,p.activeSeconds);
        eq(815,p.cash); eq(1740,p.stockCredits); eq(180,p.suppliesSpent); eq(5,p.salarySpent);
        eq(START+SupplyManager.DAY_MS,p.paidUntilMs); eq(1,p.refills); check(p.needsAtomicSave());
        SupplyManager.Plan again = plan(1,p.stockCredits,p.cash,true,false,p.paidUntilMs,5,START+60_000,60);
        eq(815,again.cash); eq(1680,again.stockCredits); eq(0,again.salarySpent);
        check(!again.needsAtomicSave());

        p = plan(1,0,179,true,true,0,5,START,60);
        eq(179,p.cash); eq(0,p.activeSeconds); eq(0,p.salarySpent); eq(0,p.refills);
        p = plan(2,0,360,true,true,0,5,START,60);
        eq(0,p.cash); eq(60,p.activeSeconds); eq(0,p.salarySpent); eq(1,p.refills); eq(3480,p.stockCredits);
        p = plan(2,120,5,true,false,0,5,START,120);
        eq(60,p.activeSeconds); eq(0,p.cash); eq(5,p.salarySpent); eq(0,p.refills);
        p = plan(1,5,4,true,false,0,5,START,60);
        eq(5,p.activeSeconds); eq(4,p.cash); eq(0,p.salarySpent); eq(0,p.refills);

        p = plan(1,1800,500,true,false,START+1000,5,START,60);
        eq(60,p.activeSeconds); eq(495,p.cash); eq(5,p.salarySpent);
        eq(START+1000+SupplyManager.DAY_MS,p.paidUntilMs);
        p = plan(1,1800,500,true,false,START+1000,5,START,1);
        eq(500,p.cash); eq(0,p.salarySpent);
        p = plan(1,0,500,true,false,START+SupplyManager.DAY_MS+1,5,START,60);
        eq(500,p.cash); eq(0,p.activeSeconds); eq(0,p.salarySpent);
        p = plan(1,0,400,true,false,START-7*SupplyManager.DAY_MS,5,START,60);
        eq(5,p.salarySpent);
        p = plan(1,0,5000,true,true,0,5,START,28800);
        eq(28800,p.activeSeconds); eq(16,p.refills); eq(2120,p.cash); eq(0,p.salarySpent);
        p = plan(1,0,5000,true,true,0,5,START,Shop.PASS_OFFLINE_CAP_SECONDS);
        eq(43200,p.activeSeconds); eq(24,p.refills); eq(680,p.cash);
        p = plan(1,0,1000,false,false,0,5,START,30);
        eq(1000,p.cash); eq(0,p.activeSeconds);
        p = plan(0,0,1000,true,true,0,5,START,3600);
        eq(1000,p.cash); eq(0,p.activeSeconds); eq(0,p.refills);
        p = plan(1,0,1000,true,false,0,5,START,0);
        eq(1000,p.cash); eq(0,p.salarySpent);
        check(SupplyManager.productBusiness(null)==-1);
        check(SupplyManager.productBusiness("legacy_pack")==-1);
        check(SupplyManager.productId(-1)==null);
        check(SupplyManager.productId(GameContent.BUSINESS_NAMES.length)==null);
        for (int i=0;i<GameContent.BUSINESS_NAMES.length;i++) {
            eq(i,SupplyManager.productBusiness(SupplyManager.productId(i)));
        }
        try {
            plan(1,0,Double.NaN,true,false,0,5,START,60);
            throw new AssertionError("NaN cash accepted");
        } catch (IllegalArgumentException expected) { checks++; }
        try {
            plan(1,0,360,true,false,0,5,START,Shop.PASS_OFFLINE_CAP_SECONDS+1);
            throw new AssertionError("Overlong interval accepted");
        } catch (IllegalArgumentException expected) { checks++; }
        System.out.println("Supply manager policy: " + checks + "/" + checks + " checks passed");
    }
}
