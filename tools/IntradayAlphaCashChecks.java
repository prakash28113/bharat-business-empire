package in.bharatempire.game;
import java.util.HashMap;
public final class IntradayAlphaCashChecks {
    static int checks;
    static void ok(boolean condition){checks++;if(!condition)throw new AssertionError(checks);}
    public static void main(String... argv)throws Exception{
        long now=IntradayMarket.nextAt(1797065730000L);
        long end=now+IntradayMarket.DURATION;
        int n=GameContent.STOCK_BASE.length;
        var eligible=IntradayMarket.alphaLedger(n,380_000,false);
        ok(eligible.available==380_000);
        ok(eligible.limit(380_000).order(0,380_000.01,true,now,100)==null);
        ok(eligible.limit(380_000).order(0,50_000,true,now,100).cashDelta==-50_000);
        ok(eligible.limit(380_000).order(0,50_000,false,now,100).cashDelta==-50_000);
        // With existing receipts or debt, the old save lacks funding provenance.
        var uncertain=IntradayMarket.alphaLedger(n,380_000,true);
        ok(uncertain.available==0);
        ok(uncertain.limit(380_000).order(0,1,true,now,100)==null);
        // New gameplay earnings can trade; separate purchases or loan proceeds do not add eligibility.
        var playing=uncertain.earn(62_500);
        ok(playing.limit(380_000+20_000+35_000).available==62_500);
        ok(playing.limit(435_000).order(0,62_500.01,false,now,100)==null);
        var shot=playing.limit(435_000).order(0,50_000,false,now,100);
        ok(shot.ledger.available==12_500&&shot.ledger.held[0]==-500);
        var s=new HashMap<String,Object>();
        s.put("intradayV3",shot.ledger.encode());
        s.put("cash",Double.doubleToRawLongBits(385_000d));
        s.put("s0",6);
        var read=SaveCodec.decode(SaveCodec.encode(s,now),now);
        ok(!read.containsKey("intradayTestWall"));
        ok("6".equals(read.get("s0")));
        var reopened=IntradayMarket.Ledger.decode(read.get("intradayV3"),n);
        ok(reopened.limit(385_000).available==12_500&&reopened.basis[0]==50_000);
        ok(!reopened.canTrade(end));
        var closed=reopened.settle(end,(i,t)->90);
        ok(closed.available==67_500&&closed.held[0]==0);
        ok(closed.settle(end+60_000,(i,t)->100)==closed);
        ok(eligible.limit(15_000).limit(75_000).available==15_000);
        System.out.println(checks+" Closed Alpha cash, migration, timed session and settlement tests passed.");
    }
}
