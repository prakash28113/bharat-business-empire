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
    int missionDay=-1,missionMask,city,prestige,founderShares,chapterClaimed,boostDay=-1,boostCount;double runEarned,boostSeconds,taxPaid;final Tax.Book tax=new Tax.Book(BUSINESSES);final Hustle hustle=new Hustle();final Progress progress=new Progress();
    static double safe(double value){return Economy.balance(value,0);}
    static double clamp(double value,double min,double max){return Math.max(min,Math.min(max,Economy.finite(value)?value:min));}

    static final class Business {
        /** Simple model (22 Nov 2026): one Upgrade level (0..MAX_LEVEL) and one Manager per business.
         *  Staff, training and automation were folded into the upgrade level by {@link #migrateLevel}. */
        static final int MAX_LEVEL=120;
        static double revenue(double base,int owned,int upgrade,int employees,int training,int manager,int automation){
            return safe(base*Economy.count(owned,1000000)*(1+.25*Economy.count(upgrade,MAX_LEVEL))*(1+.15*Economy.count(manager,1)));
        }
        /** Pre-simplification multiplier (owned and base excluded). */
        static double legacyMultiplier(int upgrade,int employees,int training,int manager,int automation){
            return (1+.25*Economy.count(upgrade,20))*(1+.08*Economy.count(employees,20)*(1+.1*Economy.count(training,10))+.15*Economy.count(manager,1)+.15*Economy.count(automation,5));
        }
        /** Upgrade level that earns at least as much as the old staff/training/automation setup. */
        static int migrateLevel(int upgrade,int employees,int training,int manager,int automation){
            double target=legacyMultiplier(upgrade,employees,training,manager,automation)/(1+.15*Economy.count(manager,1));
            int level=(int)Math.ceil((target-1)/.25-1e-9);
            return Math.max(Math.max(0,upgrade),Math.min(MAX_LEVEL,level));
        }
        static double expense(double revenue){return revenue*.12;}
        static double upgradeCost(double base,int level){return Economy.price(base*.6,1.8,level);}
        /** Each upgrade lifts every unit, so its price grows with the square root of units owned. */
        static double upgradeCost(double base,int level,int owned){return Economy.price(base*.6*Math.sqrt(Math.max(1,owned)),1.8,level);}
        static double saleValue(double base,int owned,int upgrade){return safe(base*Economy.count(owned,1000000)*(.7+.016*Economy.count(upgrade,MAX_LEVEL)));}
    }
    static final class Workforce {
        /** No payroll in the simple model. */
        static double payroll(double base,int staff,int training,int manager){return 0;}
        static double recruitCost(double base,int staff){return Economy.price(Math.max(100,base*.2),1.2,staff);}
        static double trainingCost(double base,int level){return Economy.price(Math.max(200,base*.3),1.6,level);}
    }
    static final class Bank {
        static final double SAVINGS_DAILY=.01,LOAN_DAILY=.03,TERM_SECONDS=86400;
        /** Loan limit: half of what you own (businesses, properties, stocks, savings), up to ₹100 crore. */
        static final double CREDIT_SHARE=.5,CREDIT_CAP=1e9;
        static double credit(double assets,int level){return Math.min(CREDIT_CAP,Math.max(0,assets*CREDIT_SHARE));}
        /** Bharat Bank credit score 300–900 (starts at 650). It sets the share of assets you may borrow: 30% at 300, 70% at 900. */
        static final int SCORE_MIN=300,SCORE_MAX=900,SCORE_START=650,SCORE_ON_TIME=30,SCORE_LATE=60;
        static double creditShare(int score){return .3+.4*Math.max(0,Math.min(1,(score-SCORE_MIN)/(double)(SCORE_MAX-SCORE_MIN)));}
        static double credit(double assets,int level,int score){return Math.min(CREDIT_CAP,Math.max(0,assets*creditShare(score)));}
        static String scoreLabel(int score){return score>=800?"Excellent":score>=700?"Good":score>=600?"Fair":score>=450?"Poor":"Very poor";}
        /** Overdue loans: one-time 5% late fee, interest doubles, and the bank takes half of your income until it is paid. */
        static final double LOAN_LATE_DAILY=.06,LATE_FEE=.05,GARNISH=.5;
        static double savingsInterest(double principal,double seconds){return safe(principal*SAVINGS_DAILY*Math.max(0,Math.min(seconds,28800))/86400);}
        static double loanInterest(double principal,double seconds){return safe(principal*LOAN_DAILY*Math.max(0,Math.min(seconds,28800))/86400);}
        static double lateInterest(double principal,double seconds){return safe(principal*LOAN_LATE_DAILY*Math.max(0,Math.min(seconds,28800))/86400);}
    }
    static final class Property {
        /** Three upgrade tiers (was ten); each tier adds two thirds of the base rent. */
        static final int MAX_LEVEL=3;
        static double rent(double base,double count,int level){return safe(base*count*(1+(2.0/3)*Math.max(0,Math.min(MAX_LEVEL,level))));}
        /** B 1.10 (provisionally approved 25 Nov 2026, NOT ACTIVE): a unit of tier t bought after the switch earns 1/1.10^t of today's rent. Purchase prices are unchanged. */
        static final double TIER_STEP=1.10;
        static double unitFactor(int tier){return 1/Math.pow(TIER_STEP,Math.max(0,tier));}
        /** Units that count in full: every legacy unit, plus new units at the tier factor. With the flag off this is just the unit count. */
        static double effectiveCount(boolean on,int tier,int count,int legacy){if(count<=0)return 0;if(!on)return count;int l=Math.max(0,Math.min(count,legacy));return l+(count-l)*unitFactor(tier);}
        static int migrateLevel(int legacy){return Math.max(0,Math.min(MAX_LEVEL,(int)Math.ceil(legacy*3/10.0)));}
        static double maintenance(double gross){return gross*.08;}
        static double sale(double base,int level){return safe(base*(.8+.3*Math.max(0,Math.min(MAX_LEVEL,level))));}
        static double upgradeCost(double base,int level){return Economy.price(base*.5,3,level);}
    }
    static final class Market {
        static final String[] SECTORS={"Technology","Automotive","Renewables","Retail","Banking","Pharma","Logistics","Consumer goods"};
        static double dividend(double price,int shares,double seconds){return safe(price*shares*.005*Math.max(0,Math.min(seconds,28800))/86400);}
        static double nextPrice(double price,double base,double random,int event){return Economy.stock(price*(1+(random-.5)*.12+event*.01),base);}
    }
    static final class Progression {
        /** v0.9 long game: chapters at ₹10 lakh, ₹10 crore, ₹1,000 crore and ₹1 lakh crore net worth. */
        static final double[] AT={0,1e6,1e7,1e8,1e9,1e10,1e11,1e12};
        static int cityFor(double worth){int c=0;for(int i=0;i<AT.length;i++)if(worth>=AT[i])c=i;return c;}
        static final String[] CITIES={"Mumbai","Pune","Hyderabad","Bengaluru","Chennai","Delhi","Kolkata","Across Bharat"};
        /** Saves written before v1.0 had five cities (Mumbai, Pune, Bengaluru, Delhi, Across Bharat). */
        static final int[] OLD_CITY={0,1,3,5,7};
    }
    /** PROTOTYPE, QA builds only, never saved, off for players: each unit-count milestone (25, 50, 100, 200 units) doubles that business's income. Derived from the current count, so reloads and offline earnings cannot exploit it. */
    boolean milestones=false;
    static double milestoneFactor(int count){double m=1;for(int s:new int[]{25,50,100,200})if(count>=s)m*=2;return m;}
    double businessGross(int i,double base,int count){return Business.revenue(base,count,upgrades[i],staff[i],training[i],managers[i],automation[i])*(milestones?milestoneFactor(count):1);}
    double businessCosts(int i,double base,int count){double gross=businessGross(i,base,count);return Business.expense(gross)+(count>0?Workforce.payroll(base,staff[i],training[i],managers[i]):0);}
    /** B 1.10 property rent adjustment, approved by the owner on 28 Nov 2026 (new units of tier t earn 1/1.10^t of the old rent; units owned before activation are grandfathered). Configuration, not saved. Set false to switch it off. */
    static final boolean TIER_RENT_ACTIVE=true;
    boolean tierRent=TIER_RENT_ACTIVE;
    /** Units owned before the adjustment, per property. Follows the unit count while the flag is off, so nothing bought before activation is ever reduced. */
    final int[] legacyUnits=new int[PROPERTIES];boolean legacyKnown;
    void syncLegacy(int[] counts){for(int i=0;i<PROPERTIES&&i<counts.length;i++){int c=Math.max(0,counts[i]);legacyUnits[i]=(!legacyKnown||!tierRent)?c:Math.min(legacyUnits[i],c);}legacyKnown=true;}
    double propertyGross(int i,double base,int count){return Property.rent(base,Property.effectiveCount(tierRent,i,count,legacyUnits[i]),propertyUpgrades[i]);}
    double propertyNet(int i,double base,int count){double gross=propertyGross(i,base,count);return gross-Property.maintenance(gross);}
    boolean deposit(double amount,double cash){if(!Economy.canSpend(cash,amount)||savings>Economy.LIMIT-amount)return false;savings+=amount;return true;}
    boolean withdraw(double amount){if(!Economy.canSpend(savings,amount))return false;savings-=amount;return true;}
    int creditScore=Bank.SCORE_START,loanLate;
    /** Construction (v0.9): units ordered for a new business arrive when buildUntil passes; until then the business has no income. */
    final int[] building=new int[BUSINESSES];final long[] buildUntil=new long[BUSINESSES];
    /** Construction skip tokens (shop pack), bills paid before their due date (licence reputation), 2× shop income until (ms). */
    int skips,taxOnTime;long shopBoostUntil;
    double creditLimit(double assets,int level){return Bank.credit(assets,level,creditScore);}
    static final int MAX_LOANS=3;
    /** Up to three loans, each with its own amount, time left and overdue flag. debt, loanSeconds and loanLate summarise them: total owed, soonest due, any overdue. */
    final double[] loanAmt=new double[MAX_LOANS],loanTime=new double[MAX_LOANS];final int[] loanOver=new int[MAX_LOANS];
    void syncLoans(){double d=0,soon=-1;int late=0;for(int k=0;k<MAX_LOANS;k++){if(!(loanAmt[k]>0)){loanAmt[k]=0;loanTime[k]=0;loanOver[k]=0;continue;}d+=loanAmt[k];if(loanOver[k]==1)late=1;else if(soon<0||loanTime[k]<soon)soon=loanTime[k];}debt=safe(d);loanLate=late;loanSeconds=soon<0?0:soon;}
    int loanCount(){int n=0;for(int k=0;k<MAX_LOANS;k++)if(loanAmt[k]>0)n++;return n;}
    /** What the bank will still lend: the credit limit minus everything already owed. */
    double creditLeft(double assets,int level){return Math.max(0,creditLimit(assets,level)-debt);}
    boolean borrow(double amount,double assets,int level){int slot=-1;for(int k=0;k<MAX_LOANS&&slot<0;k++)if(!(loanAmt[k]>0))slot=k;if(slot<0||!(amount>0)||!Economy.canSpend(creditLeft(assets,level),amount))return false;loanAmt[slot]=amount;loanTime[slot]=Bank.TERM_SECONDS;loanOver[slot]=0;syncLoans();return true;}
    /** Pays loans in order: overdue first, then the soonest due. Returns what was paid. */
    double repay(double amount,double cash){double left=Math.min(safe(cash),safe(amount)),paid=0;while(left>0){int k=-1;for(int i=0;i<MAX_LOANS;i++)if(loanAmt[i]>0&&(k<0||loanOver[i]>loanOver[k]||(loanOver[i]==loanOver[k]&&loanTime[i]<loanTime[k])))k=i;if(k<0)break;double p=repayLoan(k,left,left);if(!(p>0))break;paid+=p;left-=p;}syncLoans();return paid;}
    /** Pays one loan. */
    double repayLoan(int k,double amount,double cash){if(k<0||k>=MAX_LOANS||!(loanAmt[k]>0))return 0;double paid=Math.min(loanAmt[k],Math.min(safe(cash),safe(amount)));if(!(paid>0))return 0;loanAmt[k]=Math.max(0,loanAmt[k]-paid);if(loanAmt[k]<=1e-9)loanCleared(k);syncLoans();return paid;}
    private void loanCleared(int k){if(loanOver[k]==0)creditScore=Math.min(Bank.SCORE_MAX,creditScore+Bank.SCORE_ON_TIME);loanAmt[k]=0;loanOver[k]=0;loanTime[k]=0;}
    /** Bank collection on overdue loans: takes half of the given earnings toward them. Returns the amount taken. */
    double garnish(double earned){if(debt<=0||loanLate==0||!(earned>0))return 0;double budget=safe(earned)*Bank.GARNISH,taken=0;for(int k=0;k<MAX_LOANS&&budget>0;k++){if(loanAmt[k]>0&&loanOver[k]==1){double t=Math.min(loanAmt[k],budget);loanAmt[k]-=t;budget-=t;taken+=t;if(loanAmt[k]<=1e-9)loanCleared(k);}}syncLoans();return taken;}
    /** Loan interest only: money in the bank earns nothing. */
    void accrue(double seconds){seconds=clamp(seconds,0,28800);for(int k=0;k<MAX_LOANS;k++){if(!(loanAmt[k]>0))continue;double onTime=Math.min(seconds,Math.max(0,loanTime[k])),late=seconds-onTime;double interest=Bank.loanInterest(loanAmt[k],onTime);loanTime[k]=Math.max(0,loanTime[k]-seconds);if(loanTime[k]<=0&&loanOver[k]==0){loanOver[k]=1;interest+=loanAmt[k]*Bank.LATE_FEE;creditScore=Math.max(Bank.SCORE_MIN,creditScore-Bank.SCORE_LATE);}if(loanOver[k]==1)interest+=Bank.lateInterest(loanAmt[k],late);loanAmt[k]=safe(loanAmt[k]+interest);interestPaid=safe(interestPaid+interest);}syncLoans();}
    /** Old saves kept a separate savings pot; the game now has one account, so the caller moves this into the balance. */
    double takeSavings(){double s=savings;savings=0;return s;}
    void load(Map<String,String> map){
        for(int i=0;i<BUSINESSES;i++){upgrades[i]=integer(map,"bu"+i);staff[i]=integer(map,"w"+i);training[i]=integer(map,"t"+i);managers[i]=integer(map,"m"+i);automation[i]=integer(map,"a"+i);}
        for(int i=0;i<PROPERTIES;i++)propertyUpgrades[i]=integer(map,"pu"+i);legacyKnown=integer(map,"prLv")!=0;for(int i=0;i<PROPERTIES;i++)legacyUnits[i]=legacyKnown?Math.max(0,integer(map,"prL"+i)):0;
        // Simple-model migration: fold staff/training/automation into the upgrade level; ten property tiers become three.
        boolean simple=integer(map,"simpleModel")>=1;
        for(int i=0;i<BUSINESSES;i++){if(!simple&&(staff[i]>0||training[i]>0||automation[i]>0))upgrades[i]=Business.migrateLevel(upgrades[i],staff[i],training[i],managers[i],automation[i]);staff[i]=0;training[i]=0;automation[i]=0;}
        if(!simple){
            for(int i=0;i<PROPERTIES;i++)propertyUpgrades[i]=Property.migrateLevel(propertyUpgrades[i]);}
        for(int i=0;i<BUSINESSES;i++){upgrades[i]=Math.max(0,Math.min(Business.MAX_LEVEL,upgrades[i]));managers[i]=Math.max(0,Math.min(1,managers[i]));}
        for(int i=0;i<PROPERTIES;i++)propertyUpgrades[i]=Math.max(0,Math.min(Property.MAX_LEVEL,propertyUpgrades[i]));
        for(int i=0;i<STOCKS;i++){basis[i]=bits(map,"basis"+i);watch[i]=integer(map,"watch"+i);}for(int i=0;i<Luxury.COUNT;i++)luxury[i]=integer(map,"lux"+i);runEarned=Math.max(0,bits(map,"runEarned"));
        savings=bits(map,"savings");debt=bits(map,"debt");loanSeconds=bits(map,"loanSeconds");dividends=bits(map,"dividends");realized=bits(map,"realized");interestPaid=bits(map,"interestPaid");revenueEarned=bits(map,"revenueEarned");expensesPaid=bits(map,"expensesPaid");missionDay=map.containsKey("missionDay")?Integer.parseInt(map.get("missionDay")):-1;missionMask=integer(map,"missionMask");city=integer(map,"city");prestige=integer(map,"prestige");founderShares=integer(map,"founderShares");if(founderShares<0)founderShares=Prestige.migrateShares(prestige);chapterClaimed=integer(map,"chapterClaimed");if(chapterClaimed<0)chapterClaimed=city;boostSeconds=Boost.clean(bits(map,"boostSeconds"));boostDay=map.containsKey("boostDay")?Integer.parseInt(map.get("boostDay")):-1;taxPaid=bits(map,"taxPaid");tax.read(map);hustle.read(map);progress.read(map);creditScore=map.containsKey("creditScore")?Math.max(Bank.SCORE_MIN,Math.min(Bank.SCORE_MAX,integer(map,"creditScore"))):Bank.SCORE_START;loanLate=Math.max(0,Math.min(1,integer(map,"loanLate")));for(int k=0;k<MAX_LOANS;k++){loanAmt[k]=bits(map,"ln"+k);loanTime[k]=Math.max(0,Math.min(Bank.TERM_SECONDS,bits(map,"lt"+k)));loanOver[k]=Math.max(0,Math.min(1,integer(map,"ll"+k)));}if(!map.containsKey("ln0")){loanAmt[0]=debt;loanTime[0]=loanSeconds;loanOver[0]=loanLate;}syncLoans();for(int i=0;i<BUSINESSES;i++){building[i]=Math.max(0,Math.min(1000,integer(map,"bld"+i)));buildUntil[i]=building[i]>0?Math.max(0,longOf(map,"bldAt"+i)):0;}skips=Math.max(0,Math.min(100000,integer(map,"skips")));taxOnTime=Math.max(0,integer(map,"taxOnTime"));shopBoostUntil=Math.max(0,longOf(map,"shopBoostUntil"));boostCount=integer(map,"boostCount");
    }
    void save(Map<String,Object> map){
        for(int i=0;i<BUSINESSES;i++){map.put("bu"+i,upgrades[i]);map.put("w"+i,staff[i]);map.put("t"+i,training[i]);map.put("m"+i,managers[i]);map.put("a"+i,automation[i]);}
        for(int i=0;i<PROPERTIES;i++)map.put("pu"+i,propertyUpgrades[i]);map.put("prLv",legacyKnown?1:0);for(int i=0;i<PROPERTIES;i++)map.put("prL"+i,legacyUnits[i]);
        map.put("simpleModel",1);
        for(int i=0;i<STOCKS;i++){map.put("basis"+i,Double.doubleToRawLongBits(basis[i]));map.put("watch"+i,watch[i]);}for(int i=0;i<Luxury.COUNT;i++)map.put("lux"+i,luxury[i]);
        String[] keys={"savings","debt","loanSeconds","dividends","realized","interestPaid","revenueEarned","expensesPaid"};double[] values={savings,debt,loanSeconds,dividends,realized,interestPaid,revenueEarned,expensesPaid};for(int i=0;i<keys.length;i++)map.put(keys[i],Double.doubleToRawLongBits(safe(values[i])));
        map.put("missionDay",missionDay);map.put("missionMask",missionMask);map.put("city",city);map.put("cityMap",8);map.put("prestige",prestige);map.put("founderShares",founderShares);map.put("chapterClaimed",chapterClaimed);map.put("runEarned",Double.doubleToRawLongBits(runEarned));map.put("boostSeconds",Double.doubleToRawLongBits(Boost.clean(boostSeconds)));map.put("boostDay",boostDay);map.put("boostCount",boostCount);map.put("taxPaid",Double.doubleToRawLongBits(taxPaid));tax.write(map);hustle.write(map);progress.write(map);map.put("creditScore",creditScore);map.put("loanLate",loanLate);for(int k=0;k<MAX_LOANS;k++){map.put("ln"+k,Double.doubleToRawLongBits(loanAmt[k]));map.put("lt"+k,Double.doubleToRawLongBits(loanTime[k]));map.put("ll"+k,loanOver[k]);}for(int i=0;i<BUSINESSES;i++){map.put("bld"+i,building[i]);map.put("bldAt"+i,Long.toString(buildUntil[i]));}map.put("skips",skips);map.put("taxOnTime",taxOnTime);map.put("shopBoostUntil",Long.toString(shopBoostUntil));
    }
    static int integer(Map<String,String> map,String key){try{return Integer.parseInt(map.get(key));}catch(RuntimeException e){return 0;}}
    static long longOf(Map<String,String> map,String key){try{return Math.max(0,Long.parseLong(map.get(key)));}catch(RuntimeException e){return 0;}}
static double bits(Map<String,String> map,String key){try{return safe(Double.longBitsToDouble(Long.parseLong(map.get(key))));}catch(RuntimeException e){return 0;}}
}
