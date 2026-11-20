package in.bharatempire.game;
public class EconomyChecks {
 static int passed=0;
 static void check(boolean value){if(!value)throw new AssertionError("Check "+(passed+1));passed++;}
 public static void main(String[] args){
  check(Economy.balance(Double.NaN,1000)==1000);
  check(Economy.balance(-1,1000)==1000);
  check(Economy.balance(Double.POSITIVE_INFINITY,0)==Economy.LIMIT);
  check(Economy.count(-8,200)==0);
  check(Economy.count(Integer.MAX_VALUE,200)==200);
  check(Economy.price(500,1.16,0)==500);
  check(Double.isInfinite(Economy.price(500,1.16,1000000)));
  check(!Economy.canSpend(1000,Double.POSITIVE_INFINITY));
  check(!Economy.canSpend(1000,Double.NaN));
  check(!Economy.canSpend(1000,-100));
  check(!Economy.canSpend(499.99999999,500));
  check(Economy.canSpend(500,500));
  check(Economy.offline(10,10000,5000)==0);
  check(Math.abs(Economy.offline(10,0,86400000)-172800)<1e-6);check(Math.abs(Economy.offline(10,0,86400000,.8)-230400)<1e-6);check(Simulation.offlineEfficiency(false)==.6&&Simulation.offlineEfficiency(true)==.8&&Simulation.OFFLINE_CAP_SECONDS==28800);
  check(Math.abs(Economy.offline(10,0,1000)-6)<1e-9);
  check(Economy.offline(0,0,86400000)==0);
  check(Economy.stock(Double.NaN,120)==120);
  check(Economy.stock(-50,120)==30);
  check(Economy.stock(Double.POSITIVE_INFINITY,120)==480);
  for(int n=0;n<500;n++){double price=Economy.price(500,1.16,n);check(price>0 && (Double.isFinite(price)||!Economy.canSpend(Economy.LIMIT,price)));}
  System.out.println("PASS: "+passed+" economy regression assertions");
 }
}
