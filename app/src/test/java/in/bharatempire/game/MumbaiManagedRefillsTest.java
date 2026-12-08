package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiManagedRefillsTest {
    private static final long STOCK=MumbaiDistrict.STOCK, TIME=24_000_000L, REFILL=10_000L, SALARY=2_000L;
    private static MumbaiManagedRefills.Plan plan(long from,long duration,long stock,long wallet,boolean hired,long until){
        return MumbaiManagedRefills.plan(from,duration,stock,STOCK,wallet,REFILL,hired,until);
    }
    @Test public void salaryUsesSameMinimumAndWholeRupeeRule(){
        assertEquals(1_000L,MumbaiManagedRefills.dailySalary(100));
        assertEquals(SALARY,MumbaiManagedRefills.dailySalary(10_000));
        assertEquals(2_100L,MumbaiManagedRefills.dailySalary(10_001));
    }
    @Test public void emptyShopStartsOnlyWhenWalletCanPaySalaryAndStockTogether(){
        MumbaiManagedRefills.Plan below=plan(TIME,60_000L,0,REFILL+SALARY-1,true,0);
        assertEquals(0,below.sellingMs);assertEquals(0,below.expenses());assertEquals(0,below.paidUntil);
        MumbaiManagedRefills.Plan exact=plan(TIME,60_000L,0,REFILL+SALARY,true,0);
        assertEquals(60_000L,exact.sellingMs);assertEquals(STOCK-60_000L,exact.remainingStock);
        assertEquals(REFILL,exact.refills);assertEquals(SALARY,exact.salary);
        assertEquals(TIME+MumbaiManagedRefills.DAY_MS,exact.paidUntil);
    }
    @Test public void oneShiftHandlesMultipleRefillsWithoutDoubleSalaryOrUnfundedStock(){
        MumbaiManagedRefills.Plan a=plan(TIME,STOCK*3L,0,REFILL*2+SALARY,true,0);
        assertEquals(STOCK*2L,a.sellingMs);assertEquals(REFILL*2,a.refills);assertEquals(SALARY,a.salary);
        assertEquals(0,a.remainingStock);
    }
    @Test public void crossingShiftEndChargesOnceAndNoDebtForMissedDays(){
        long expiry=TIME+30_000L;
        MumbaiManagedRefills.Plan a=plan(TIME,60_000L,60_000L,REFILL+SALARY,true,expiry);
        assertEquals(60_000L,a.sellingMs);assertEquals(0,a.refills);assertEquals(SALARY,a.salary);
        assertEquals(expiry+MumbaiManagedRefills.DAY_MS,a.paidUntil);
        MumbaiManagedRefills.Plan b=plan(TIME+18*MumbaiManagedRefills.DAY_MS,
                1,STOCK,100_000L,true,TIME);
        assertEquals(SALARY,b.salary);
        assertEquals(TIME+19*MumbaiManagedRefills.DAY_MS,b.paidUntil);
    }
    @Test public void noManagerOrUnaffordableSalaryKeepsExistingStockUsable(){
        MumbaiManagedRefills.Plan a=plan(TIME,STOCK+1,STOCK,100_000L,false,TIME+300L);
        assertEquals(STOCK,a.sellingMs);assertEquals(0,a.expenses());
        MumbaiManagedRefills.Plan b=plan(TIME,STOCK+1,STOCK,SALARY-1,true,0);
        assertEquals(STOCK,b.sellingMs);assertEquals(0,b.expenses());
        MumbaiManagedRefills.Plan zero=plan(TIME,0,STOCK,100_000L,true,0);
        assertEquals(0,zero.expenses());assertEquals(STOCK,zero.remainingStock);
    }
}
