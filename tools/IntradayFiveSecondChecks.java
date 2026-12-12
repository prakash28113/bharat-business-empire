package in.bharatempire.game;
public final class IntradayFiveSecondChecks {
 static int checks;
 static void ok(boolean b){checks++;if(!b)throw new AssertionError(checks);}
 static int oldMove(int stock,long start,long tick){
  if(tick==0)return 0;
  long bits=(start/20_000)*0x9E3779B97F4A7C15L^(stock+1)*0xD1B54A32D192ED03L^tick*0x94D049BB133111EBL;
  bits=(bits^(bits>>>30))*0xBF58476D1CE4E5B9L;
  bits=(bits^(bits>>>27))*0x94D049BB133111EBL;
  bits^=bits>>>31;
  long bucket=Math.floorMod(bits,10_000L);
  return bucket<3500?(int)Math.floorMod(bits>>>13,401)-200:(bucket%2==0?1:-1)*(350+(int)Math.floorMod(bits>>>13,851));
 }
 public static void main(String[] args){
  ok(IntradayMarket.QUOTE_TICK==5000);
  var base=(IntradayMarket.Quotes)(i,t)->100;
  long slot=IntradayMarket.nextAt(1797065730000L);
  int stocks=GameContent.STOCK_BASE.length;
  for(int d=0;d<3;d++){
   for(int i=0;i<stocks;i++){
    double prev=100;int rises=0,falls=0;
    for(int j=0;j<=180;j++){
     long t=slot+j*5000L;
     double q=IntradayMarket.sessionQuote(i,slot,t,base);
     ok(q>=86&&q<=114);
     if(j%4==0)ok(IntradayMarket.moveBasisPoints(i,slot,t)==oldMove(i,slot,j/4));
     ok(q==IntradayMarket.sessionQuote(i,slot,t+4999,base));
     if(q>prev)rises++;
     if(q<prev)falls++;
     prev=q;
    }
    ok(rises>45&&falls>45);
    double q=IntradayMarket.sessionQuote(i,slot,slot+5000,base);
    var order=new IntradayMarket.Ledger(stocks).orderFromBank(380000,i,50000,true,slot+5000,q);
    ok(order!=null&&order.cashDelta==-50000&&Math.abs(order.ledger.held[i]*q-50000)<.00001);
   }
   slot=IntradayMarket.nextAt(slot);
  }
  System.out.println(checks+" checks passed: 3 sessions, 64 stocks, exact 5s quotes and unchanged original 20s/closing checkpoints.");
 }
}
