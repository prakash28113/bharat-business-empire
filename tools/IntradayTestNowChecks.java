package in.bharatempire.game;
import java.util.HashMap;
public class IntradayTestNowChecks {
 static int n;
 static void ok(boolean x){n++; if(!x)throw new AssertionError(n);}
 public static void main(String[] args)throws Exception{
  long wall=1797065730000L;
  long slot=IntradayMarket.nextAt(wall);
  long earlier=slot-7*60*60000;
  ok(IntradayMarket.startAt(wall)<0);
  ok(IntradayMarket.practiceTime(wall,wall,slot)==slot);
  ok(IntradayMarket.practiceTime(wall-500,wall,slot)==slot);
  ok(IntradayMarket.practiceTime(wall+1000000,wall,slot)==slot+IntradayMarket.DURATION);
  ok(IntradayMarket.practiceTime(wall,0,-1)==wall);
  var quotes=(IntradayMarket.Quotes)(i,t)->t>=slot+IntradayMarket.DURATION?84:100;
  int stocks=GameContent.STOCK_BASE.length;
  var original=new IntradayMarket.Ledger(stocks).earn(2000);
  var buying=original.trade(0,1,true,IntradayMarket.practiceTime(wall,wall,slot),quotes);
  ok(buying.held[0]==1&&buying.available==1900&&buying.basis[0]==100);
  var save=new HashMap<String,Object>();
  save.put("intradayV3",buying.encode());save.put("cash",Double.doubleToRawLongBits(2900d));
  save.put("s0",18);save.put("intradayTestWall",wall);save.put("intradayTestSlot",slot);save.put("intradayTestFunded",1);
  var read=SaveCodec.decode(SaveCodec.encode(save,wall),wall);
  ok("1".equals(read.get("intradayTestFunded"))&&"18".equals(read.get("s0")));
  long storeStart=Long.parseLong(read.get("intradayTestWall")),storeSlot=Long.parseLong(read.get("intradayTestSlot"));
  var restored=IntradayMarket.Ledger.decode(read.get("intradayV3"),stocks);
  ok(restored.openSession==slot&&restored.held[0]==1);
  ok(restored.settle(IntradayMarket.practiceTime(wall+1000,storeStart,storeSlot),quotes)==restored);
  var closed=restored.settle(storeSlot+IntradayMarket.DURATION,quotes);
  ok(closed.available==1984&&closed.held[0]==0);
  ok(closed.settle(slot+IntradayMarket.DAY,quotes)==closed);
  var reset=closed.resetAfterPractice(earlier);
  ok(reset.available==1984&&reset.lastClosed==earlier);
  ok(reset.canTrade(IntradayMarket.nextAt(earlier)));
  save.put("intradayTestSlot",slot+3000);
  ok(!SaveCodec.decode(SaveCodec.encode(save,wall),wall).containsKey("intradayTestSlot"));
  System.out.println("Test Now: "+n+" checks passed");
 }
}
