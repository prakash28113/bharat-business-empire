package in.bharatempire.game;
import java.util.HashMap;
public class IntradayStakeChecks {
 static int n;
 static void ok(boolean test){n++;if(!test)throw new AssertionError(n);}
 static void same(double a,double b){ok(Math.abs(a-b)<1e-7);}
 public static void main(String[] args)throws Exception{
  long s=IntradayMarket.nextAt(1797065730000L);
  var empty=new IntradayMarket.Ledger(GameContent.STOCK_BASE.length);
  var funded=empty.earn(2000);
  ok(empty.order(0,500,false,s,50)==null);
  ok(funded.order(0,2000.01,true,s,50)==null);
  ok(funded.order(0,1,false,s-1,50)==null);
  ok(funded.order(0,1,true,s+IntradayMarket.DURATION,50)==null);
  ok(funded.order(0,Double.NaN,true,s,50)==null);
  var shortOpen=funded.order(0,123.45,false,s,50);
  ok(!shortOpen.closed&&shortOpen.shortSide);
  same(shortOpen.cashDelta,-123.45);same(shortOpen.ledger.basis[0],123.45);
  same(shortOpen.ledger.held[0],-2.469);
  var shortClose=shortOpen.ledger.order(0,123.45,true,s+20_000,40);
  ok(shortClose.closed&&shortClose.shortSide);
  same(shortClose.cashDelta,148.14);same(shortClose.pnl,24.69);
  same(shortClose.ledger.held[0],0);
  var shortLoss=shortOpen.ledger.order(0,123.45,true,s+20_000,60);
  same(shortLoss.cashDelta,98.76);same(shortLoss.pnl,-24.69);
  var wipe=shortOpen.ledger.order(0,123.45,true,s+20_000,130);
  same(wipe.cashDelta,0);same(wipe.pnl,-123.45);
  var longOpen=funded.order(1,333.42,true,s,100);
  ok(!longOpen.closed&&!longOpen.shortSide);
  same(longOpen.cashDelta,-333.42);same(longOpen.ledger.basis[1],333.42);
  var partial=longOpen.ledger.order(1,100.11,false,s+20_000,120);
  same(partial.cashDelta,120.13);same(partial.pnl,20.02);same(partial.ledger.basis[1],233.31);
  ok(partial.ledger.order(1,300,false,s+20_000,120)==null);
  var both=shortOpen.ledger.order(1,333.42,true,s,100).ledger;
  var f=new HashMap<String,Object>();f.put("cash",Double.doubleToRawLongBits(1543.13));f.put("s0",99);f.put("intradayV3",both.encode());
  var recovered=SaveCodec.decode(SaveCodec.encode(f,s),s);
  var live=IntradayMarket.Ledger.decode(recovered.get("intradayV3"),GameContent.STOCK_BASE.length);
  ok(recovered.get("s0").equals("99"));
  same(live.basis[1],333.42);same(live.held[0],-2.469);
  var close=live.settle(s+IntradayMarket.DURATION,(i,t)->i==0?60:120);
  same(close.available-live.available,498.86);
  ok(close.settle(s+IntradayMarket.DAY,(i,t)->90)==close);
  var prior=funded.trade(0,1,true,s,(i,t)->50);
  var old=IntradayMarket.Ledger.decode(prior.encode().replace(":1.0:",":1:"),GameContent.STOCK_BASE.length);
  same(old.held[0],1);same(old.basis[0],50);
  System.out.println("Desired stakes, short/long, strict limits and save: "+n+" checks.");
 }
}
