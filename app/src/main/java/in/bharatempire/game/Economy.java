package in.bharatempire.game;

/** Pure numeric rules shared by gameplay and regression tests. */
final class Economy {
    static final double LIMIT=1e100;
    static boolean finite(double value){return !Double.isNaN(value)&&!Double.isInfinite(value);}
    static double balance(double value,double fallback){return Double.isNaN(value)||value<0?fallback:Math.min(value,LIMIT);}
    static int count(int value,int max){return Math.max(0,Math.min(max,value));}
    static double stock(double value,double base){return Double.isNaN(value)?base:Math.max(base*.25,Math.min(base*4,value));}
    static double price(double base,double growth,int count){double p=base*Math.pow(growth,count);return finite(p)&&p<=LIMIT?p:Double.POSITIVE_INFINITY;}
    static boolean canSpend(double cash,double cost){return finite(cash)&&finite(cost)&&cost>0&&cash>=cost;}
    static double offline(double rate,long saved,long now){return offline(rate,saved,now,Simulation.OFFLINE_EFFICIENCY);}
    static double offline(double rate,long saved,long now,double efficiency){return rate*Math.max(0,Math.min(Simulation.OFFLINE_CAP_SECONDS,(now-saved)/1000.0))*efficiency;}
}
