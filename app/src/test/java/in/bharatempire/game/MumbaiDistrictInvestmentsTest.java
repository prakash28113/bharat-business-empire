package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiDistrictInvestmentsTest {
    @Test public void purchaseAndSaleReconcileWithExactPaiseAndNoDividends(){
        MumbaiDistrict d=new MumbaiDistrict();MumbaiDistrictInvestments p=d.investments;long cash=d.wallet();
        assertTrue(p.buy(d,0));assertEquals(1,p.held[0]);assertEquals(cash-p.price(0),d.wallet());assertEquals(cash,d.worth());
        assertFalse(p.buy(d,MumbaiDistrictInvestments.COINS));long active=5_000_000L;d.advance(active,false,true);
        long before=p.price(0),oldWallet=d.wallet();
        d.advance(active+60_000,false,false);assertEquals(before,p.price(0));
        d.advance(active+120_000,true,true);assertEquals(before,p.price(0));assertEquals(oldWallet,d.wallet());
        d.advance(active+180_000,false,true);assertNotEquals(before,p.price(0));assertEquals(oldWallet,d.wallet());
        long proceeds=p.price(0);assertTrue(p.sell(d,0));assertEquals(oldWallet+proceeds,d.wallet());assertFalse(p.sell(d,0));
        assertEquals(d.serialize(),MumbaiDistrict.read(d.serialize()).serialize());
    }
    @Test public void pausedCoinsStayInSaveWithoutTradingOrPriceMovement() {
        MumbaiDistrict d=new MumbaiDistrict();
        int coin=MumbaiDistrictInvestments.COINS;
        d.investments.held[coin]=3;
        long cash=d.wallet(),prior=d.investments.price(coin),directStock=d.investments.price(0);
        String before=d.serialize();
        assertFalse(d.investments.buy(d,coin));assertFalse(d.investments.sell(d,coin));
        assertEquals(before,d.serialize());
        d.advance(2_000_000L,false,true);d.advance(2_060_000L,false,true);
        assertEquals(prior,d.investments.price(coin));assertNotEquals(directStock,d.investments.price(0));
        assertEquals(3,MumbaiDistrict.read(d.serialize()).investments.held[coin]);
        assertEquals(cash,d.wallet());
    }
    @Test public void propertyIncomeAndLuxuriesUseIndependentRules(){
        MumbaiDistrict d=new MumbaiDistrict();d.topUp();MumbaiDistrictInvestments p=d.investments;
        assertTrue(p.buy(d,5));long before=p.rentRate();assertTrue(p.improve(d,5));assertTrue(p.rentRate()>before);
        d.advance(2_000_000L,false);d.advance(2_060_000L,false);assertEquals(p.rentRate(),p.rent);
        assertFalse(p.buy(d,8));for(MumbaiDistrict.Shop s:d.shops){s.level=10;s.licence=true;}
        long worth=d.worth(),price=p.price(8);assertTrue(p.buy(d,8));assertEquals(worth-price,d.worth());assertFalse(p.sell(d,8));
        assertEquals(d.serialize(),MumbaiDistrict.read(d.serialize()).serialize());
    }
    @Test public void previousVersionKeepsDistrictOwnershipAndLoans(){
        MumbaiDistrict d=new MumbaiDistrict();assertTrue(d.license(0));assertTrue(d.borrow());
        String[] rows=d.serialize().split("\n");
        String[] header=rows[0].split("\\|");header[0]="2";
        rows[0]=String.join("|",java.util.Arrays.copyOf(header,9));
        for(int i=1;i<=MumbaiDistrict.SIZE;i++)
            rows[i]=String.join("|",java.util.Arrays.copyOf(rows[i].split("\\|"),15));
        String old=String.join("\n",java.util.Arrays.copyOf(rows,MumbaiDistrict.SIZE+1));MumbaiDistrict restored=MumbaiDistrict.read(old);
        assertNotNull(restored);assertTrue(restored.shops[0].licence);assertEquals(d.wallet(),restored.wallet());assertEquals(d.debt(),restored.debt());
        assertEquals(0,restored.investments.assets());assertEquals(d.serialize(),restored.serialize());
    }
    @Test public void expansionTapCentersKeepOriginalGeometryAndUniqueSlots(){
        assertEquals(19,CityView.PLOTS);assertEquals(12,CityView.LOTS);assertEquals(17,MumbaiDistrict.SIZE);
        for(int j=0;j<MumbaiDistrict.SIZE;j++)assertEquals(j,MumbaiDistrictLayout.hit(MumbaiDistrictLayout.x(j),MumbaiDistrictLayout.y(j)));
        assertEquals(-1,MumbaiDistrictLayout.hit(10,10));
    }
    @Test public void bulkStaffOperationsAreAllOrNothing(){
        MumbaiDistrict d=new MumbaiDistrict();d.shops[0].level=10;d.shops[0].licence=true;
        long initial=d.wallet(),hire=d.bulkStaffQuote(0,false);assertTrue(d.bulkStaff(0,false));
        assertEquals(4,d.shops[0].count());assertEquals(initial-hire,d.wallet());assertFalse(d.bulkStaff(0,false));
        long train=d.bulkStaffQuote(0,true);assertTrue(d.bulkStaff(0,true));assertEquals(initial-hire-train,d.wallet());
        for(int v:d.shops[0].staff)assertEquals(2,v);
        d.spent=d.funds-1;assertFalse(d.bulkStaff(0,true));for(int v:d.shops[0].staff)assertEquals(2,v);
        long money=d.wallet();assertTrue(d.dismissStaff(0,0));assertEquals(3,d.shops[0].count());assertEquals(money,d.wallet());
    }
}
