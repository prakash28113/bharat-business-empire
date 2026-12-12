package in.bharatempire.game;
import java.util.HashMap;
public final class IntradayPracticeFundingChecks {
    static int checks;
    static void eq(double a,double b) {
        if(Math.abs(a-b)>.00001||!Double.isFinite(a))throw new AssertionError(a+" != "+b);
        checks++;
    }
    static void ok(boolean test){if(!test)throw new AssertionError(checks); checks++;}
    public static void main(String... args)throws Exception{
        long wall=1797065730000L, slot=IntradayMarket.nextAt(wall), end=slot+IntradayMarket.DURATION;
        int n=GameContent.STOCK_BASE.length;
        eq(IntradayMarket.practiceGrant(0),100_000);
        eq(IntradayMarket.practiceGrant(1),98_000);
        eq(IntradayMarket.practiceGrant(2),0);
        var before=new IntradayMarket.Ledger(n).earn(1500);
        double bank=380_000;
        ok(before.limit(bank).order(0,30_000,true,slot,100)==null);
        ok(before.limit(bank).order(0,50_000,false,slot,100)==null);
        var ready=before.earn(IntradayMarket.practiceGrant(1));
        bank+=IntradayMarket.practiceGrant(1);
        eq(ready.available,99500);
        for(boolean buy:new boolean[]{true,false}){
            var order=ready.limit(bank).order(0,50000,buy,slot,100);
            ok(order!=null&&!order.closed);
            eq(order.cashDelta,-50_000);
            eq(order.ledger.available,49500);
            eq(order.ledger.basis[0],50_000);
            eq(order.ledger.held[0],buy?500:-500);
            var s=new HashMap<String,Object>();
            s.put("intradayV3",order.ledger.encode());
            s.put("cash",Double.doubleToRawLongBits(bank+order.cashDelta));
            s.put("s0",8);
            s.put("intradayTestFunded",2);
            s.put("intradayTestWall",wall);
            s.put("intradayTestSlot",slot);
            var decoded=SaveCodec.decode(SaveCodec.encode(s,wall),wall);
            ok(decoded.get("intradayTestFunded").equals("2"));
            ok(decoded.get("s0").equals("8"));
            eq(IntradayMarket.practiceGrant(Integer.parseInt(decoded.get("intradayTestFunded"))),0);
            eq(Double.longBitsToDouble(Long.parseLong(decoded.get("cash"))),428_000);
            var ledger=IntradayMarket.Ledger.decode(decoded.get("intradayV3"),n);
            eq(ledger.basis[0],50_000);
            eq(ledger.held[0],buy?500:-500);
            var closed=ledger.settle(end,(i,t)->buy?110:90);
            eq(closed.available-ledger.available,55_000);
            ok(closed.settle(end+IntradayMarket.DAY,(i,t)->100)==closed);
        }
        System.out.println(checks+" checks passed: exact ₹50,000 long/short, old saves, grant only once, settlement and unchanged holdings.");
    }
}
