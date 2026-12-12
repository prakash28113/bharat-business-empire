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
        var before=new IntradayMarket.Ledger(n).earn(1500);
        double bank=380_000;
        ok(before.limit(bank).order(0,50_000,true,slot,100)==null);
        ok(before.orderFromBank(bank,0,380000.01,true,slot,100)==null);
        ok(before.orderFromBank(bank,0,50000,true,slot-1,100)==null);
        var decimalOrder=before.orderFromBank(bank,0,71_234.56,true,slot,123.45);
        eq(decimalOrder.cashDelta,-71_234.56);
        eq(before.orderFromBank(bank,0,bank,true,slot,100).ledger.available,0);
        var large=before.orderFromBank(4e10,0,4e10,false,slot,10);
        eq(large.ledger.held[0],-4e9);
        eq(IntradayMarket.Ledger.decode(large.ledger.encode(),n).held[0],-4e9);
        for(boolean buy:new boolean[]{true,false}){
            var order=before.orderFromBank(bank,0,50000,buy,slot,100);
            ok(order!=null&&!order.closed);
            eq(order.cashDelta,-50_000);
            eq(order.ledger.available,330000);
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
            eq(Double.longBitsToDouble(Long.parseLong(decoded.get("cash"))),330_000);
            var ledger=IntradayMarket.Ledger.decode(decoded.get("intradayV3"),n);
            eq(ledger.basis[0],50_000);
            eq(ledger.held[0],buy?500:-500);
            var close=ledger.orderFromBank(0,0,50_000,!buy,slot,buy?110:90);
            ok(close!=null&&close.closed);
            eq(close.cashDelta,55_000);
            var closed=ledger.settle(end,(i,t)->buy?110:90);
            eq(closed.available-ledger.available,55_000);
            ok(closed.settle(end+IntradayMarket.DAY,(i,t)->100)==closed);
        }
        System.out.println(checks+" checks passed: desired Bank amount, cash cap and decimals, exact ₹50,000 long/short, old saves and single settlement.");
    }
}
