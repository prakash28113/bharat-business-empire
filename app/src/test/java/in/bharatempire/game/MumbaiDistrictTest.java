package in.bharatempire.game;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiDistrictTest {
    static final long START=5_000_000L;
    @Test public void everyPlotAndAll170LevelsUseStableIdsAndCandidateGates(){
        MumbaiDistrict d=new MumbaiDistrict();assertTrue(d.topUp());
        MumbaiCatalogue.Entry[] e=MumbaiCatalogue.entries();
        Set<String> plots=new HashSet<>();
        int timed=0;
        for(int i=0;i<17;i++){
            MumbaiDistrictData.Spec spec=MumbaiDistrictData.ROWS[i];
            assertEquals(e[i].id,spec.id);assertTrue(plots.add(spec.plot));
            assertEquals("mumbai-expansion:"+String.format(Locale.ROOT,"%02d",i+1),spec.plot);
            assertTrue(d.eligible(i));assertTrue(d.license(i));assertFalse(d.license(i));
            for(int next=1;next<=10;next++){
                long cash=d.wallet(),cost=d.quote(i);assertTrue(d.buy(i,START));
                assertEquals(cash-cost,d.wallet());
                MumbaiDistrict.Shop s=d.shops[i];
                if(next==1||next==5||next==10){
                    timed++;
                    assertTrue(s.due>START);assertEquals(next,s.target);assertEquals(next-1,s.level);
                    assertFalse(d.buy(i,START));
                    MumbaiDistrict resumed=MumbaiDistrict.read(d.serialize());
                    assertNotNull(resumed);
                    assertEquals(s.due,resumed.shops[i].due);
                    assertTrue(d.completeQaTimer(i,START));
                }
                assertEquals(next,s.level);
                assertEquals(next<5?1:next<10?5:10,s.art());
            }
            assertFalse(d.buy(i,START));assertTrue(MumbaiCatalogue.prestigeBadge(d.shops[i].level));
        }
        assertEquals(51,timed);assertEquals(17,plots.size());assertEquals(12,Simulation.BUSINESSES);
        assertEquals(d.serialize(),MumbaiDistrict.read(d.serialize()).serialize());
    }
    @Test public void realTimeStockClosureAndWorkerCostsReconcileExactly(){
        MumbaiDistrict d=new MumbaiDistrict();assertFalse(d.eligible(1));assertFalse(d.license(1));assertTrue(d.license(0));assertTrue(d.buy(0,START));
        long due=d.shops[0].due;
        d.advance(due-1,false);assertEquals(0,d.earned);d.advance(due,false);assertEquals(MumbaiDistrict.STOCK,d.shops[0].stock);
        d.advance(due+60_000,false);assertEquals(1000,d.earned);assertEquals(540000,d.shops[0].stock);
        assertFalse(d.staff(0,1));assertTrue(d.staff(0,0));assertEquals(1020,d.rate(0));assertTrue(d.close(0));
        d.advance(due+120_000,false);assertEquals(1000,d.earned);assertEquals(540000,d.shops[0].stock);
        assertTrue(d.close(0));d.advance(due+1_000_000,true);assertEquals(0,d.shops[0].stock);assertEquals(3754,d.earned);assertEquals(6426,d.availableAwayBonus());
        long q=d.wallet();assertTrue(d.supplies(0));assertEquals(q-1000,d.wallet());
        assertFalse(d.supplies(0));assertEquals(d.funds+d.earned-d.spent,d.wallet());
    }
    @Test public void earlierPaintedPilotRestoresAndRowsAreNotIndexKeyed(){
        MumbaiVadaPav old=new MumbaiVadaPav();assertTrue(old.buyNext(START));
        MumbaiDistrict d=MumbaiDistrict.fromPilot(old);
        assertEquals(1,d.shops[0].target);assertEquals(1850000,d.wallet());
        assertEquals(old.due,d.shops[0].due);assertTrue(d.shops[0].licence);
        String[] rows=d.serialize().split("\\n");Collections.reverse(Arrays.asList(rows).subList(1,MumbaiDistrict.SIZE+1));
        assertEquals(d.serialize(),MumbaiDistrict.read(String.join("\n",rows)).serialize());
        rows[1]=rows[2];assertNull(MumbaiDistrict.read(String.join("\n",rows)));
        assertNull(MumbaiDistrict.read("garbage"));
    }
    @Test public void loansReconcileAndEnforceThreeSlots(){
        MumbaiDistrict d=new MumbaiDistrict();
        for(int i=0;i<3;i++)assertTrue(d.borrow());
        assertFalse(d.borrow());assertEquals(3*MumbaiDistrict.TEST_LOAN_DUE,d.debt());
        assertEquals(MumbaiDistrict.START+3*MumbaiDistrict.TEST_LOAN,d.wallet());
        assertTrue(d.repay(1));assertFalse(d.repay(1));assertTrue(d.borrow());
        assertEquals(d.funds+d.earned+d.borrowed-d.spent,d.wallet());
        assertEquals(d.serialize(),MumbaiDistrict.read(d.serialize()).serialize());
    }

    @Test public void clearingTaxNeverClearsOtherSuspensions(){
        MumbaiDistrict d=new MumbaiDistrict();assertTrue(d.license(0));assertTrue(d.buy(0,START));assertTrue(d.completeQaTimer(0,START));
        MumbaiDistrict.Shop s=d.shops[0];
        assertTrue(d.sampleBill(0,START));assertFalse(d.sampleBill(0,START));
        s.taxDue=START+30_000;
        d.advance(START+60_000,false);assertEquals(500,d.earned);
        assertTrue(s.taxSuspended(START+60_000));assertFalse(s.selling(START+60_000));
        assertTrue(d.close(0));assertTrue(d.licenceHold(0));
        assertTrue(d.payBill(0));assertFalse(d.payBill(0));
        assertFalse(s.taxSuspended(START+60_000));assertTrue(s.closed&&s.licenseHold);
        assertTrue(d.close(0));assertFalse(s.selling(START+60_000));
        assertTrue(d.licenceHold(0));assertTrue(s.selling(START+60_000));
        assertEquals(d.serialize(),MumbaiDistrict.read(d.serialize()).serialize());
    }

    @Test public void migratesExistingDistrictRecordWithoutChangingBusinessState(){
        MumbaiDistrict d=new MumbaiDistrict();assertTrue(d.license(0));assertTrue(d.buy(0,START));
        String[] lines=Arrays.copyOf(d.serialize().split("\n"),MumbaiDistrict.SIZE+1);
        String[] header=lines[0].split("\\|");header[0]="1";lines[0]=String.join("|",Arrays.copyOf(header,5));
        for(int i=1;i<lines.length;i++)lines[i]=String.join("|",Arrays.copyOf(lines[i].split("\\|"),12));
        assertEquals(d.serialize(),MumbaiDistrict.read(String.join("\n",lines)).serialize());
    }
    @Test public void stockedSalesCreditThirtyAndExactlyOneOptionalSeventy() {
        MumbaiDistrict d=new MumbaiDistrict();
        assertTrue(d.license(0));assertTrue(d.buy(0,START));assertTrue(d.completeQaTimer(0,START));
        long base=d.wallet();
        d.advance(START+60_000L,true);
        assertEquals(base+300,d.wallet());assertEquals(700,d.availableAwayBonus());
        assertEquals(MumbaiDistrict.STOCK-60_000L,d.shops[0].stock);
        MumbaiDistrict resumed=MumbaiDistrict.read(d.serialize());
        assertNotNull(resumed);assertEquals(700,resumed.availableAwayBonus());
        assertFalse(resumed.claimAwayBonus(701));assertFalse(resumed.claimAwayBonus(0));
        assertTrue(resumed.claimAwayBonus(700));
        MumbaiDistrict reloaded=MumbaiDistrict.read(resumed.serialize());
        assertEquals(base+1000,reloaded.wallet());assertEquals(0,reloaded.availableAwayBonus());
        assertFalse(reloaded.claimAwayBonus(700));
        reloaded.advance(START+120_000L,false);
        assertEquals(base+2000,reloaded.wallet());assertEquals(0,reloaded.availableAwayBonus());
    }
    @Test public void emptyOrClosedShopsCannotBuildAwayBonus() {
        MumbaiDistrict d=new MumbaiDistrict();
        assertTrue(d.license(0));assertTrue(d.buy(0,START));assertTrue(d.completeQaTimer(0,START));
        d.shops[0].stock=0;
        d.advance(START+28_800_000L,true);
        assertEquals(0,d.availableAwayBonus());assertEquals(0,d.earned);
        assertTrue(d.supplies(0));assertTrue(d.close(0));
        d.advance(START+57_600_000L,true);
        assertEquals(0,d.availableAwayBonus());assertEquals(0,d.earned);
        assertEquals(MumbaiDistrict.STOCK,d.shops[0].stock);
    }
    @Test public void multipleStockedShopsAndFractionalIntervalsRoundWithoutDrift() {
        MumbaiDistrict base=MumbaiDistrict.freshHyderabadReview(START);
        for(MumbaiDistrict.Shop s:base.shops)s.stock=MumbaiDistrict.STOCK;
        long rate=0;
        for(int i=0;i<MumbaiDistrict.SIZE;i++)rate+=base.rate(i);
        MumbaiDistrict once=MumbaiDistrict.read(base.serialize()), split=MumbaiDistrict.read(base.serialize());
        once.advance(START+60_000L,true);
        for(int i=1;i<600;i++){
            split.advance(START+100L*i,true);
            if(i%9==0)split=MumbaiDistrict.read(split.serialize());
        }
        split.advance(START+60_000L,true);
        assertEquals(rate*7/10,once.availableAwayBonus());
        assertEquals(once.availableAwayBonus(),split.availableAwayBonus());
        assertEquals(once.earned,split.earned);
        for(int i=0;i<MumbaiDistrict.SIZE;i++)assertEquals(once.shops[i].remainder,split.shops[i].remainder);
    }
    @Test public void v4FractionMigratesWithoutRepricingEarlierSalesOrCreatingOffer(){
        MumbaiDistrict d=new MumbaiDistrict();
        assertTrue(d.license(0));assertTrue(d.buy(0,START));assertTrue(d.completeQaTimer(0,START));
        String[] saved=d.serialize().split("\\n");
        String[] header=saved[0].split("\\|");
        header[0]="4";header[3]="23";saved[0]=String.join("|",Arrays.copyOf(header,9));
        for(int i=1;i<=MumbaiDistrict.SIZE;i++)saved[i]=String.join("|",Arrays.copyOf(saved[i].split("\\|"),15));
        String[] p=saved[1].split("\\|");p[5]="234567";saved[1]=String.join("|",p);
        MumbaiDistrict restored=MumbaiDistrict.read(String.join("\n",saved));
        assertNotNull(restored);assertEquals(23,restored.earned);
        assertEquals(469134,restored.shops[0].remainder);
        assertEquals(0,restored.availableAwayBonus());
        assertEquals(restored.serialize(),MumbaiDistrict.read(restored.serialize()).serialize());
    }

    @Test public void expansionManagersRefillSeventeenExactShopsWithoutUpfrontSalary() {
        MumbaiDistrict d=MumbaiDistrict.freshHyderabadReview(START);
        long expense=0;
        for(int i=0;i<MumbaiDistrict.SIZE;i++){
            assertTrue(d.setSalariedManager(i,true));assertFalse(d.setSalariedManager(i,true));
            expense+=d.restockQuote(i);
        }
        d.advance(START+60_000L,false);
        assertEquals(expense,d.spent);
        for(MumbaiDistrict.Shop s:d.shops){
            assertEquals(MumbaiDistrict.STOCK-60_000L,s.stock);
            assertEquals(ManagerProfit.day(START),s.managerProfitDay);
        }
        MumbaiDistrict next=MumbaiDistrict.read(d.serialize());
        assertNotNull(next);assertEquals(d.serialize(),next.serialize());
        next.advance(START+120_000L,false);
        assertEquals(expense,next.spent);
        assertTrue(next.earned>d.earned);
        assertTrue(next.setSalariedManager(0,false));
        assertEquals(ManagerProfit.day(START),next.shops[0].managerProfitDay);
    }
    @Test public void closedAndDelinquentShopsNeverPayManagers() {
        MumbaiDistrict d=MumbaiDistrict.freshHyderabadReview(START);
        assertTrue(d.setSalariedManager(0,true));assertTrue(d.setSalariedManager(1,true));assertTrue(d.setSalariedManager(2,true));
        assertTrue(d.close(0));assertTrue(d.licenceHold(1));
        assertTrue(d.sampleBill(2,START));d.shops[2].taxDue=START;
        d.advance(START+60_000L,true);
        assertEquals(0,d.spent);assertEquals(0,d.earned);assertEquals(0,d.availableAwayBonus());
        for(int i=0;i<3;i++){assertEquals(0,d.shops[i].managerProfitDay);assertEquals(0,d.shops[i].stock);}
    }
    @Test public void v5BonusOfferSurvivesWithNoImplicitHires() {
        MumbaiDistrict d=MumbaiDistrict.freshHyderabadReview(START);
        d.shops[0].stock=MumbaiDistrict.STOCK;
        d.advance(START+60_000L,true);
        String[] rows=d.serialize().split("\n");
        rows[0]="5"+rows[0].substring(1);
        for(int i=1;i<=MumbaiDistrict.SIZE;i++)
            rows[i]=String.join("|",Arrays.copyOf(rows[i].split("\\|"),15));
        MumbaiDistrict next=MumbaiDistrict.read(String.join("\n",rows));
        assertNotNull(next);assertFalse(next.hasSalariedManagers());
        assertEquals(d.availableAwayBonus(),next.availableAwayBonus());
        assertEquals(d.serialize(),next.serialize());
    }

    @Test public void managerDoesNotBorrowCurrentIntervalSalesFromAnotherShop() {
        MumbaiDistrict d=MumbaiDistrict.freshHyderabadReview(START);
        d.spent=d.funds;d.shops[0].stock=MumbaiDistrict.STOCK;
        assertTrue(d.setSalariedManager(1,true));
        long initialSpent=d.spent;
        d.advance(START+180_000L,false);
        assertEquals(initialSpent,d.spent);assertEquals(0,d.shops[1].stock);
        assertTrue(d.wallet()>=d.restockQuote(1));
        d.advance(START+180_001L,false);
        assertTrue(d.spent>initialSpent);assertEquals(MumbaiDistrict.STOCK-1L,d.shops[1].stock);
    }


    @Test public void shareTracksPositiveProfitAfterStockCostAcrossRestart(){
        long morning=ManagerProfit.DAY_MS+START;
        MumbaiDistrict managed=MumbaiDistrict.freshHyderabadReview(morning);
        MumbaiDistrict unmanaged=MumbaiDistrict.freshHyderabadReview(morning);
        assertTrue(managed.supplies(0));assertTrue(unmanaged.supplies(0));
        assertTrue(managed.setSalariedManager(0,true));
        long stockCost=managed.restockQuote(0),duration=100_000;
        managed.advance(morning+duration/2,false);
        managed=MumbaiDistrict.read(managed.serialize());assertNotNull(managed);
        managed.advance(morning+duration,false);unmanaged.advance(morning+duration,false);
        double usedCost=stockCost*(double)duration/MumbaiDistrict.STOCK;
        assertEquals(ManagerProfit.cutPaise(unmanaged.earned-usedCost),unmanaged.earned-managed.earned);
        assertEquals(unmanaged.spent,managed.spent);
        assertEquals(ManagerProfit.day(morning),managed.shops[0].managerProfitDay);
        assertEquals(unmanaged.shops[0].stock,managed.shops[0].stock);
        assertEquals(unmanaged.earned-usedCost,managed.shops[0].managerDailyProfit,.00001);
    }
    @Test public void v6ShiftSaveMigratesOptInAndCashButNotOldSalary(){
        MumbaiDistrict d=MumbaiDistrict.freshHyderabadReview(START);
        assertTrue(d.setSalariedManager(0,true));d.spent=1_500;
        String[] rows=d.serialize().split("\n");
        rows[0]="6"+rows[0].substring(1);
        for(int i=1;i<=MumbaiDistrict.SIZE;i++){
            String[] cols=Arrays.copyOf(rows[i].split("\\|"),17);
            cols[16]=i==1?Long.toString(START+ManagerProfit.DAY_MS):"0";
            rows[i]=String.join("|",cols);
        }
        MumbaiDistrict next=MumbaiDistrict.read(String.join("\n",rows));assertNotNull(next);
        assertEquals(d.wallet(),next.wallet());assertTrue(next.shops[0].salariedManager);
        assertEquals(0,next.shops[0].managerProfitDay);assertEquals(0,next.shops[0].managerDailyProfit,0);
    }
}
