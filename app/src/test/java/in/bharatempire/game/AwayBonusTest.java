package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class AwayBonusTest {
    @Test public void oneOfferPaysExactlyOnceAndNextReturnCanEarn(){
        AwayBonus b=new AwayBonus();b.present(500);
        AwayBonus.Claim q=b.begin();
        assertNull(b.begin());assertEquals(500,b.grant(q),0);assertEquals(0,b.grant(q),0);
        assertFalse(b.available());b.present(250);
        assertEquals(250,b.grant(b.begin()),0);
    }
    @Test public void delayedRewardDoesNotMutateTheNewOffer(){
        AwayBonus b=new AwayBonus();b.present(100);
        AwayBonus.Claim old=b.begin();b.present(300);
        assertFalse(b.isCurrent(old));assertFalse(b.available());
        assertEquals(100,b.grant(old),0);assertTrue(b.available());
        assertEquals(300,b.grant(b.begin()),0);assertFalse(b.available());
    }
    @Test public void cancelAllowsRetryAndIgnoresOldCallbacks(){
        AwayBonus b=new AwayBonus();b.present(70);
        AwayBonus.Claim canceled=b.begin();assertTrue(b.cancel(canceled));
        AwayBonus.Claim retry=b.begin();assertNotSame(canceled,retry);
        assertEquals(0,b.grant(canceled),0);assertFalse(b.cancel(canceled));
        assertEquals(70,b.grant(retry),0);
    }
    @Test public void invalidAmountsAndDestroyCannotPay(){
        AwayBonus b=new AwayBonus();
        for(double amount:new double[]{0,.5,-10,Double.NaN,Double.POSITIVE_INFINITY}){
            b.present(amount);assertNull(b.begin());
        }
        b.present(10);AwayBonus.Claim old=b.begin();b.clear();
        assertEquals(0,b.grant(old),0);assertNull(b.begin());
    }
}
