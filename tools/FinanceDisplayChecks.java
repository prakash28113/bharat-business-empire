package in.bharatempire.game;
import java.util.Locale;
public class FinanceDisplayChecks {
 static int checks;
 static void eq(String expected,String actual){checks++;if(!expected.equals(actual))throw new AssertionError(expected+" != "+actual);}
 static void check(boolean value){checks++;if(!value)throw new AssertionError("Check "+checks);}
 public static void main(String[] args){
  eq("₹0",FinanceDisplay.money(0));eq("₹0",FinanceDisplay.money(-0.0));
  eq("₹0",FinanceDisplay.money(-.001));eq("−₹0.01",FinanceDisplay.money(-.005));
  eq("₹12.35",FinanceDisplay.money(12.345));eq("₹1,235",FinanceDisplay.money(1234.5));
  eq("₹12,346",FinanceDisplay.money(12345.67));eq("₹4,000",FinanceDisplay.money(4000.01));eq("₹999.99",FinanceDisplay.money(999.99));eq("₹99,000",FinanceDisplay.money(99000));
  eq("₹1 lakh",FinanceDisplay.money(99999.99));eq("₹1 lakh",FinanceDisplay.money(100000));eq("₹1.23 lakh",FinanceDisplay.money(123456));
  eq("₹1 crore",FinanceDisplay.money(10000000));eq("₹3.82 crore",FinanceDisplay.money(38200000));
  eq("₹1 crore",FinanceDisplay.money(9999999.99));
  eq("₹1,000 cr",FinanceDisplay.money(9999999999.99));
  eq("₹4,520 cr",FinanceDisplay.money(45200000000.0));eq("₹99,90,00,000 cr",FinanceDisplay.money(9.99e15));eq("₹1×10^16",FinanceDisplay.money(1e16));eq("₹1×10^100",FinanceDisplay.money(1e100));eq("−₹2.5×10^30",FinanceDisplay.money(-2.5e30));eq("₹1×10^17",FinanceDisplay.money(9.999e16));eq("₹1.8×10^308",FinanceDisplay.money(Double.MAX_VALUE));
  eq("−₹1.23 lakh",FinanceDisplay.money(-123456));
  for(double n:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){
   eq("—",FinanceDisplay.money(n));eq("—/min",FinanceDisplay.perMinute(n));
  }
  eq("₹26.4/min",FinanceDisplay.perMinute(.44));eq("₹30/min",FinanceDisplay.perMinute(.5));
  eq("₹0/min",FinanceDisplay.perMinute(0));eq("−₹60/min",FinanceDisplay.perMinute(-1));
  eq("₹2.08 lakh/min",FinanceDisplay.perMinute(208000.0/60));
  Locale before=Locale.getDefault();try{Locale.setDefault(Locale.GERMANY);eq("₹1.23 lakh",FinanceDisplay.money(123456));eq("₹26.4/min",FinanceDisplay.perMinute(.44));}finally{Locale.setDefault(before);}
  for(double n:new double[]{Double.MIN_VALUE,1,999,99999,1e7,1e10,1e100,Double.MAX_VALUE}){
   String amount=FinanceDisplay.money(n),rate=FinanceDisplay.perMinute(n);
   check(amount.startsWith("₹")&&!amount.contains("E")&&!amount.contains("Infinity"));
   check(rate.startsWith("₹")&&rate.endsWith("/min")&&!rate.contains("Infinity"));
  }
  // UI conversion must not change the time unit of settlement or saved gameplay.
  eq("₹26.4/min",FinanceDisplay.perMinute(new Simulation().businessGross(0,.5,1)-new Simulation().businessCosts(0,.5,1)));
  System.out.println("PASS: "+checks+" finance display and rate-unit assertions");
 }
}
