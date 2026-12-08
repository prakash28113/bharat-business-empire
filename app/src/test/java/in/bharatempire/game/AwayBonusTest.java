package in.bharatempire.game;

import org.junit.Test;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

public class AwayBonusTest {
    @Test public void neverCreditBeforeEarnAndWriteOnlyOnceAfterCallback(){
        AwayBonus b=new AwayBonus();b.present(500);
        AwayBonus.Claim q=b.begin();AtomicInteger writes=new AtomicInteger();
        assertNull(b.begin());assertFalse(b.persist(q,new HashMap<>(),700,500,m->{writes.incrementAndGet();return true;}));
        assertTrue(b.earn(q));assertFalse(b.earn(q));
        assertTrue(b.persist(q,new HashMap<>(),700,500,m->{writes.incrementAndGet();return true;}));
        assertFalse(b.persist(q,new HashMap<>(),1200,1000,m->{writes.incrementAndGet();return true;}));
        assertEquals(1,writes.get());assertFalse(b.available());assertEquals(0,b.unclaimed(),0);
    }
    @Test public void storageFailureKeepsTheEarnedCallbackWithoutStartingAnotherAd(){
        AwayBonus b=new AwayBonus();b.present(250);AwayBonus.Claim q=b.begin();assertTrue(b.earn(q));
        Map<String,Object> snapshot=new HashMap<>();snapshot.put("cash",Double.doubleToRawLongBits(1000));
        snapshot.put("saved",17L);
        assertFalse(b.persist(q,snapshot,1250,410,m->false));
        assertSame(q,b.earnedClaim());assertFalse(b.cancel(q));assertNull(b.begin());
        assertEquals(Double.doubleToRawLongBits(1000),snapshot.get("cash"));
        AtomicReference<Map<String,Object>> saved=new AtomicReference<>();
        assertTrue(b.persist(q,snapshot,1250,410,m->{saved.set(m);return true;}));
        assertEquals(Double.doubleToRawLongBits(1250),saved.get().get("cash"));
        assertEquals(Double.doubleToRawLongBits(410),saved.get().get("runEarned"));
        assertEquals(17L,saved.get().get("saved"));assertNull(b.earnedClaim());
    }
    @Test public void delayedRewardAndRetryDoNotModifyANewerOffer(){
        AwayBonus b=new AwayBonus();b.present(100);
        AwayBonus.Claim old=b.begin();b.present(300);
        assertFalse(b.isCurrent(old));assertFalse(b.available());assertTrue(b.earn(old));
        assertFalse(b.persist(old,new HashMap<>(),200,100,m->false));
        assertTrue(b.persist(old,new HashMap<>(),200,100,m->true));
        assertTrue(b.available());assertEquals(300,b.begin().amount,0);
    }
    @Test public void cancelBeforeEarnAllowsRetryAndIgnoresOldCallbacks(){
        AwayBonus b=new AwayBonus();b.present(70);
        AwayBonus.Claim canceled=b.begin();assertTrue(b.cancel(canceled));
        AwayBonus.Claim retry=b.begin();assertNotSame(canceled,retry);
        assertFalse(b.earn(canceled));assertFalse(b.cancel(canceled));assertTrue(b.earn(retry));
        assertTrue(b.persist(retry,new HashMap<>(),120,90,m->true));assertNull(b.earnedClaim());
    }
    @Test public void invalidAmountsAndDestroyCannotPay(){
        AwayBonus b=new AwayBonus();
        for(double amount:new double[]{0,.5,-10,Double.NaN,Double.POSITIVE_INFINITY}){
            b.present(amount);assertNull(b.begin());
        }
        b.present(10);AwayBonus.Claim q=b.begin();assertTrue(b.earn(q));b.clear();
        assertFalse(b.persist(q,new HashMap<>(),20,100,m->true));assertFalse(b.earn(q));assertNull(b.begin());
    }
}
