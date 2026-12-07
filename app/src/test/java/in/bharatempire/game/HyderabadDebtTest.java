package in.bharatempire.game;
import org.junit.Test;
import static org.junit.Assert.*;
public class HyderabadDebtTest {
    static final CityTravelState.City H=CityTravelState.City.HYDERABAD;
    static final long DAY=HyderabadQaDebt.DAY;
    @Test public void practiceTaxGraceCutsOffRevenueAndPaymentRemovesOnlyTaxHold(){
        RegionalDistrict d=new RegionalDistrict(H,0);d.addQaFunds();
        d.shops[0].level=1;
        assertTrue(d.debt.issueBill(d,0));
        assertFalse(d.debt.issueBill(d,0));
        d.advance(DAY);
        assertEquals(HyderabadQaDebt.SAMPLE_BILL,d.localObligations());assertFalse(d.taxLocked(0));
        d.advance(2*DAY-30_000);
        assertTrue(d.restock(0));long sales=d.cash;
        d.advance(2*DAY+30_000);
        assertEquals(sales+d.rate(0)/2,d.cash);assertTrue(d.taxLocked(0));
        assertTrue(d.toggleClosed(0));
        assertTrue(d.debt.payBill(d,0));
        assertFalse(d.taxLocked(0));assertTrue(d.isClosed(0));
        assertEquals(0,d.localObligations());
        assertEquals(d.encode(),RegionalDistrict.decode(H,d.encode()).encode());
    }
    @Test public void loansAreLocalCappedAndFullInterestSurvivesEarlyPayoff(){
        RegionalDistrict d=new RegionalDistrict(H,0);d.addQaFunds();
        d.shops[0].level=5;d.shops[0].stock=RegionalDistrict.STOCK;
        long initial=d.cash,total=0;
        for(int i=0;i<3;i++){
            long quote=d.debt.loanQuote(d,0);
            assertTrue(d.debt.borrow(d,0,quote));total+=quote;
        }
        assertEquals(initial+total,d.cash);assertEquals(0,d.debt.loanQuote(d,0));
        long payoff=d.debt.loanDue(0,d.clock);
        assertTrue(payoff>d.debt.loans[0].principal);
        assertFalse(d.debt.repay(d,0,false,d.debt.installmentDue(0,d.clock)));
        assertTrue(d.debt.repay(d,0,true,payoff));assertNull(d.debt.loans[0]);
        d.advance(3*DAY);assertTrue(d.loanLocked(0));assertFalse(d.buy(0));
        assertTrue(d.debt.repay(d,1,false,d.debt.installmentDue(1,d.clock)));
        assertTrue(d.loanLocked(0));
        assertTrue(d.debt.repay(d,2,true,d.debt.loanDue(2,d.clock)));assertFalse(d.loanLocked(0));
        String rec=d.encode();assertTrue(rec.startsWith("GT_REGIONAL_6|"));
        assertEquals(rec,RegionalDistrict.decode(H,rec).encode());
        assertNull(RegionalDistrict.decode(CityTravelState.City.BENGALURU,rec.replace("HYDERABAD","BENGALURU")));
    }
}
