package in.bharatempire.game;

import java.util.Map;

/** Android-independent v0.8 rules. All money and investments are fictional. */
final class Simulation {
    /** Offline economy rules v2 (approved 20 Nov 2026, Figma handoff): 60% offline efficiency,
     * 80% for businesses with a manager, 8-hour cap. Replaces the v1 flat 50%. */
    static final double OFFLINE_EFFICIENCY=.6,MANAGER_OFFLINE_EFFICIENCY=.8;
    static final int OFFLINE_CAP_SECONDS=28800,OFFLINE_RULES_VERSION=2;
    static double offlineEfficiency(boolean managed){return managed?MANAGER_OFFLINE_EFFICIENCY:OFFLINE_EFFICIENCY;}

    static final int BUSINESSES=GameContent.BUSINESS_NAMES.length, PROPERTIES=GameContent.PROPERTY_NAMES.length, STOCKS=GameContent.STOCK_NAMES.length;
    final int[] upgrades=new int[BUSINESSES], staff=new int[BUSINESSES], training=new int[BUSINESSES], managers=new int[BUSINESSES], automation=new int[BUSINESSES], propertyUpgrades=new int[PROPERTIES], watch=new int[STOCKS],luxury=new int[Luxury.COUNT];
    final double[] basis=new double[STOCKS];
    double savings,debt,loanSeconds,dividends,realized,interestPaid,revenueEarned,expensesPaid;
    int missionDay=-1,missionMask,city,prestige,founderShares,chapterClaimed,boostDay=-1,boostCount;double runEarned,boostSeconds,taxPaid;final Tax.Book tax=new Tax.Book(BUSINESSES);
    static double safe(double value){return Economy.balance(value,0);}
    static double clamp(double value,double min,double max){return Math.max(min,Math.min(max,Economy.finite(value)?value:min));}

    static final class Business {
        static double revenue(double base,int owned,int upgrade,int employees,int training,int manager,int automation){
            return safe(base*Economy.count(owned,1000000)*(1+.25*Economy.count(upgrade,20))*(1+.08*Economy.count(employees,20)*(1+.1*Economy.count(training,10))+.15*Economy.count(manager,1)+.15*Economy.count(automation,5)));
        }
        static double expense(double revenue){return revenue*.12;}
        static double upgradeCost(double base,int level){return Economy.price(base*.6,1.8,level);}
        static double saleValue(double base,int owned,int upgrade){return safe(base*Economy.count(owned,1000000)*(.7+.1*Economy.count(upgrade,20)));}
    }
    static final class Workforce {
        static double payroll(double base,int staff,int training,int manager){return base*(.025*staff*(1+.08*training)+.06*manager);}
        static double recruitCost(double base,int staff){return Economy.price(Math.max(100,base*.2),1.2,staff);}
        static double trainingCost(double base,int level){return Economy.price(Math.max(200,base*.3),1.6,level);}
    }
    static final class Bank {
        static final double SAVINGS_DAILY=.01,LOAN_DAILY=.03,TERM_SECONDS=86400;
        static double credit(double assets,int level){return Math.min(10000000,Math.max(0,assets*.4+Math.max(0,level-1)*1000));}
        static double savingsInterest(double principal,double seconds){return safe(principal*SAVINGS_DAILY*Math.max(0,Math.min(seconds,28800))/86400);}
        static double loanInterest(double principal,double seconds){return safe(principal*LOAN_DAILY*Math.max(0,Math.min(seconds,28800))/86400);}
    }
    static final class Property {
        static double rent(double base,int count,int level){return safe(base*count*(1+.2*level));}
        static double maintenance(double gross){return gross*.08;}
        static double sale(double base,int level){return safe(base*(.8+.1*level));}
        static double upgradeCost(double base,int level){return Economy.price(base*.25,1.7,level);}
    }
    static final class Market {
        static final String[] SECTORS={"Technology","Automotive","Renewables","Retail","Banking","Pharma","Logistics","Consumer goods"};
        static double dividend(double price,int shares,double seconds){return safe(price*shares*.005*Math.max(0,Math.min(seconds,28800))/86400);}
        static double nextPrice(double price,double base,double random,int event){return Economy.stock(price*(1+(random-.5)*.12+event*.01),base);}
    }
    static final class Progression {
        static int cityFor(double worth){return worth>=100000000?4:worth>=10000000?3:worth>=1000000?2:worth>=100000?1:0;}
        static final String[] CITIES={"Mumbai","Pune","Bengaluru","Delhi","Across Bharat"};
    }
    double businessGross(int i,double base,int count){return Business.revenue(base,count,upgrades[i],staff[i],training[i],managers[i],automation[i]);}
    double businessCosts(int i,double base,int count){double gross=businessGross(i,base,count);return Business.expense(gross)+(count>0?Workforce.payroll(base,staff[i],training[i],managers[i]):0);}
    double propertyNet(int i,double base,int count){double gross=Property.rent(base,count,propertyUpgrades[i]);return gross-Property.maintenance(gross);}
    boolean deposit(double amount,double cash){if(!Economy.canSpend(cash,amount)||savings>Economy.LIMIT-amount)return false;savings+=amount;return true;}
    boolean withdraw(double amount){if(!Economy.canSpend(savings,amount))return false;savings-=amount;return true;}
    boolean borrow(double amount,double assets,int level){if(debt>0||!Economy.canSpend(Bank.credit(assets,level),amount))return false;debt=amount;loanSeconds=Bank.TERM_SECONDS;return true;}
    double repay(double amount,double cash){double paid=Math.min(debt,Math.min(safe(cash),safe(amount)));debt=Math.max(0,debt-paid);if(debt==0)loanSeconds=0;return paid;}
    void accrue(double seconds){seconds=clamp(seconds,0,28800);savings=safe(savings+Bank.savingsInterest(savings,seconds));if(debt>0){double interest=Bank.loanInterest(debt,seconds);debt=safe(debt+interest);interestPaid=safe(interestPaid+interest);loanSeconds=Math.max(0,loanSeconds-seconds);}}
    void load(Map<String,String> map){
        for(int i=0;i<BUSINESSES;i++){upgrades[i]=integer(map,"bu"+i);staff[i]=integer(map,"w"+i);training[i]=integer(map,"t"+i);managers[i]=integer(map,"m"+i);automation[i]=integer(map,"a"+i);}
        for(int i=0;i<PROPERTIES;i++)propertyUpgrades[i]=integer(map,"pu"+i);
        for(int i=0;i<STOCKS;i++){basis[i]=bits(map,"basis"+i);watch[i]=integer(map,"watch"+i);}for(int i=0;i<Luxury.COUNT;i++)luxury[i]=integer(map,"lux"+i);runEarned=Math.max(0,bits(map,"runEarned"));
        savings=bits(map,"savings");debt=bits(map,"debt");loanSeconds=bits(map,"loanSeconds");dividends=bits(map,"dividends");realized=bits(map,"realized");interestPaid=bits(map,"interestPaid");revenueEarned=bits(map,"revenueEarned");expensesPaid=bits(map,"expensesPaid");missionDay=map.containsKey("missionDay")?Integer.parseInt(map.get("missionDay")):-1;missionMask=integer(map,"missionMask");city=integer(map,"city");prestige=integer(map,"prestige");founderShares=integer(map,"founderShares");if(founderShares<0)founderShares=Prestige.migrateShares(prestige);chapterClaimed=integer(map,"chapterClaimed");if(chapterClaimed<0)chapterClaimed=city;boostSeconds=Boost.clean(bits(map,"boostSeconds"));boostDay=map.containsKey("boostDay")?Integer.parseInt(map.get("boostDay")):-1;taxPaid=bits(map,"taxPaid");for(int i=0;i<BUSINESSES;i++){tax.accrued[i]=bits(map,"txa"+i);tax.bill[i]=bits(map,"txb"+i);tax.issued[i]=longOf(map,"txi"+i);tax.next[i]=longOf(map,"txn"+i);}boostCount=integer(map,"boostCount");
    }
    void save(Map<String,Object> map){
        for(int i=0;i<BUSINESSES;i++){map.put("bu"+i,upgrades[i]);map.put("w"+i,staff[i]);map.put("t"+i,training[i]);map.put("m"+i,managers[i]);map.put("a"+i,automation[i]);}
        for(int i=0;i<PROPERTIES;i++)map.put("pu"+i,propertyUpgrades[i]);
        for(int i=0;i<STOCKS;i++){map.put("basis"+i,Double.doubleToRawLongBits(basis[i]));map.put("watch"+i,watch[i]);}for(int i=0;i<Luxury.COUNT;i++)map.put("lux"+i,luxury[i]);
        String[] keys={"savings","debt","loanSeconds","dividends","realized","interestPaid","revenueEarned","expensesPaid"};double[] values={savings,debt,loanSeconds,dividends,realized,interestPaid,revenueEarned,expensesPaid};for(int i=0;i<keys.length;i++)map.put(keys[i],Double.doubleToRawLongBits(safe(values[i])));
        map.put("missionDay",missionDay);map.put("missionMask",missionMask);map.put("city",city);map.put("prestige",prestige);map.put("founderShares",founderShares);map.put("chapterClaimed",chapterClaimed);map.put("runEarned",Double.doubleToRawLongBits(runEarned));map.put("boostSeconds",Double.doubleToRawLongBits(Boost.clean(boostSeconds)));map.put("boostDay",boostDay);map.put("boostCount",boostCount);map.put("taxPaid",Double.doubleToRawLongBits(taxPaid));for(int i=0;i<BUSINESSES;i++){map.put("txa"+i,Double.doubleToRawLongBits(tax.accrued[i]));map.put("txb"+i,Double.doubleToRawLongBits(tax.bill[i]));map.put("txi"+i,tax.issued[i]);map.put("txn"+i,tax.next[i]);}
    }
    static int integer(Map<String,String> map,String key){try{return Integer.parseInt(map.get(key));}catch(RuntimeException e){return 0;}}
    static long longOf(Map<String,String> map,String key){try{return Math.max(0,Long.parseLong(map.get(key)));}catch(RuntimeException e){return 0;}}
static double bits(Map<String,String> map,String key){try{return safe(Double.longBitsToDouble(Long.parseLong(map.get(key))));}catch(RuntimeException e){return 0;}}
}
