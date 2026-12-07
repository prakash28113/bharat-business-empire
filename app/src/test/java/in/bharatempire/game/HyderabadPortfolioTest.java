package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;
public class HyderabadPortfolioTest {
    static final CityTravelState.City H=CityTravelState.City.HYDERABAD;
    @Test public void buySellReconcilesAndRealizedProfitPersists(){
        RegionalDistrict d=new RegionalDistrict(H,0);assertTrue(d.addQaFunds());
        long cash=d.cash,before=d.cash+d.netWorthAssets();
        long x=d.portfolio.quote(0,0);
        assertTrue(d.portfolio.buy(d,0));assertEquals(x,d.portfolio.basis[0]);
        assertEquals(before,d.cash+d.netWorthAssets());
        d.advance(1_800_000);
        long y=d.portfolio.quote(0,d.clock);
        assertTrue(d.portfolio.sell(d,0));assertEquals(y-x,d.portfolio.realized);
        assertEquals(cash+y-x,d.cash);assertEquals(0,d.portfolio.basis[0]);
        String r=d.encode();assertTrue(r.startsWith("GT_REGIONAL_4|"));
        assertEquals(r,RegionalDistrict.decode(H,r).encode());
    }
    @Test public void cityClockDeterminesRentAndOneTimeImprovementsDontDuplicate(){
        RegionalDistrict d=new RegionalDistrict(H,0);assertTrue(d.addQaFunds());
        assertTrue(d.portfolio.buy(d,6));
        assertFalse(d.portfolio.buy(d,6));
        assertTrue(d.portfolio.improve(d,6,0));
        assertFalse(d.portfolio.improve(d,6,0));
        long rent=d.portfolio.rentRate(),before=d.cash;
        d.advance(30_000);d.advance(60_000);
        assertEquals(before+rent,d.cash);
        assertEquals(d.encode(),RegionalDistrict.decode(H,d.encode()).encode());
        assertTrue(d.portfolio.sell(d,6));
        assertEquals(0,d.portfolio.amenityMask[0]);assertEquals(0,d.portfolio.rentRate());
    }
    @Test public void luxuriesHaveNoNetWorthAndCannotBeResold(){
        RegionalDistrict d=new RegionalDistrict(H,0);d.addQaFunds();
        assertFalse(d.portfolio.buy(d,10));
        for(RegionalDistrict.Shop s:d.shops)s.level=10;
        d.licensedMask=(1<<17)-1;
        long before=d.netWorthAssets(),cash=d.cash;
        assertTrue(d.portfolio.buy(d,10));
        assertEquals(1,d.localLuxuries());
        assertEquals(before,d.netWorthAssets());
        assertEquals(cash-d.portfolio.quote(10,d.clock),d.cash);
        assertFalse(d.portfolio.sell(d,10));
        assertEquals(d.encode(),RegionalDistrict.decode(H,d.encode()).encode());
        RegionalDistrict other=new RegionalDistrict(CityTravelState.City.DELHI,0);
        assertFalse(other.portfolio.buy(other,0));assertTrue(other.encode().startsWith("GT_REGIONAL_1|"));
    }
}
