package in.bharatempire.game;

import java.util.HashMap;
import java.util.Map;

/** All expansion records and transactions are QA-only, independent of legacy money and plots. */
final class MumbaiDistrict {
    static final int SIZE=17;
    static final long STOCK=600_000, WINDOW=28_800_000, DEN=600_000, OLD_DEN=300_000;
    static final long START=2_000_000L, TEST_TOP_UP=2_000_000_000_000L, LIMIT=90_000_000_000_000L;
    static final long TEST_LOAN=500_000L, TEST_LOAN_DUE=525_000L, TEST_TAX=25_000L, TAX_DELAY=259_200_000L;
    static final String RECORD="mumbai:district:v1";
    static final class Shop {
        int level,target;
        long due, stock, remainder, tax, taxDue;
        boolean licence,closed,licenseHold,salariedManager;
        long managerProfitDay;
        double managerDailyProfit, stockBasis;
        final int[] staff=new int[4];
        int count(){int n=0;for(int l:staff)if(l>0)n++;return n;}
        boolean selling(){return level>0&&licence&&!licenseHold&&!closed&&stock>0;}
        boolean taxSuspended(long now){return tax>0&&taxDue<=now;}
        boolean selling(long now){return selling()&&!taxSuspended(now);}
        int art(){return level==0?0:MumbaiCatalogue.artLevel(level);}
    }
    final Shop[] shops=new Shop[SIZE];
    long funds=START, earned, spent, clock, borrowed;
    private long awayBonus, awayBonusRemainder;
    final long[] loans=new long[3];
    final MumbaiDistrictInvestments investments=new MumbaiDistrictInvestments();
    final MumbaiDistrictMissions missions=new MumbaiDistrictMissions();
    long taxDebt(){long tax=0;for(Shop s:shops)tax+=s.tax;return tax;}
    long operatingAssets(){long n=0;for(int i=0;i<SIZE;i++)for(int l=0;l<shops[i].level;l++)n+=paise(MumbaiDistrictData.ROWS[i].cost[l]);return n;}
    long worth(){return wallet()+investments.assets()+operatingAssets()-debt()-taxDebt();}
    boolean allPrestige(){for(Shop s:shops)if(s.level<10)return false;return true;}
    long availableAwayBonus(){return Math.min(awayBonus,LIMIT-earned);}
    /** The caller must have received the optional reward; it commits this change before reporting success. */
    boolean claimAwayBonus(long quoted){
        if(quoted<=0||quoted>availableAwayBonus())return false;
        earned+=quoted;awayBonus-=quoted;return true;
    }
    long debt(){return loans[0]+loans[1]+loans[2];}
    boolean borrow(){
        if(borrowed>LIMIT-TEST_LOAN)return false;
        for(int i=0;i<loans.length;i++)if(loans[i]==0){loans[i]=TEST_LOAN_DUE;borrowed+=TEST_LOAN;return true;}
        return false;
    }
    boolean repay(int i){if(i<0||i>=loans.length||loans[i]==0||!expense(loans[i]))return false;loans[i]=0;return true;}
    boolean licenceHold(int i){Shop s=shops[i];if(!s.licence)return false;s.licenseHold=!s.licenseHold;return true;}
    boolean sampleBill(int i,long now){
        Shop s=shops[i];if(s.level==0||s.tax!=0||now<=0||now>Long.MAX_VALUE-TAX_DELAY)return false;
        s.tax=TEST_TAX;s.taxDue=now+TAX_DELAY;return true;
    }
    boolean payBill(int i){Shop s=shops[i];if(s.tax==0||!expense(s.tax))return false;s.tax=s.taxDue=0;return true;}
    MumbaiDistrict(){for(int i=0;i<SIZE;i++)shops[i]=new Shop();}
    long wallet(){return funds+earned+borrowed+investments.proceeds+investments.rent+missions.rewards-spent;}
    static long paise(long rupees){return rupees*100L;}
    boolean eligible(int i){
        return i==0||shops[i-1].level>=MumbaiDistrictData.ROWS[i].gate;
    }
    long licence(int i){return i==0?0:paise(MumbaiDistrictData.ROWS[i].licence);}
    long quote(int i){return shops[i].level<10?paise(MumbaiDistrictData.ROWS[i].cost[shops[i].level]):0;}
    long restockQuote(int i){Shop s=shops[i];return s.level>0?paise(i==0?10:Math.max(10,MumbaiDistrictData.ROWS[i].rate[s.level-1])):0;}
    long rate(int i){Shop s=shops[i];if(s.level==0)return 0;long base=paise(MumbaiDistrictData.ROWS[i].rate[s.level-1]);int bonus=0;for(int level:s.staff)bonus+=level;return base*(100L+bonus*2)/100;}
    int capacity(int i){Shop s=shops[i];return s.level==0?0:MumbaiDistrictData.ROWS[i].capacity[s.level-1];}
    long staffQuote(int i,int k){return Math.max(100L,rate(i))*(shops[i].staff[k]+1);}
    boolean expense(long p){if(p<0||p>wallet())return false;spent+=p;return true;}
    boolean topUp(){if(funds>LIMIT-TEST_TOP_UP)return false;funds+=TEST_TOP_UP;return true;}
    boolean license(int i){Shop s=shops[i];if(s.licence||!eligible(i)||!expense(licence(i)))return false;s.licence=true;return true;}
    boolean buy(int i,long now){
        Shop s=shops[i];if(now<=0||now<clock||now>Long.MAX_VALUE-3_600_000L||s.level==10||s.target!=0||!eligible(i)||!s.licence||s.licenseHold||s.taxSuspended(now)||!expense(quote(i)))return false;
        int level=s.level+1, minutes=MumbaiDistrictData.ROWS[i].minutes[level-1];
        if(minutes>0){s.target=level;s.due=now+minutes*60_000L;}
        else s.level=level;
        if(clock==0)clock=now;
        return true;
    }
    boolean supplies(int i){Shop s=shops[i];if(s.level==0||s.stock>=STOCK||!expense(restockQuote(i)))return false;s.stock=STOCK;s.stockBasis+=restockQuote(i);return true;}
    boolean hasSalariedManagers(){for(Shop s:shops)if(s.salariedManager)return true;return false;}
    boolean setSalariedManager(int i,boolean on){
        if(i<0||i>=SIZE||shops[i].level==0||shops[i].salariedManager==on)return false;
        shops[i].salariedManager=on;return true;
    }
    boolean close(int i){Shop s=shops[i];if(s.level==0)return false;s.closed=!s.closed;return true;}
    boolean staff(int i,int k){
        Shop s=shops[i];if(k<0||k>=capacity(i)||s.staff[k]>=10||!expense(staffQuote(i,k)))return false;
        s.staff[k]++;return true;
    }
    long bulkStaffQuote(int i,boolean train){
        long quote=0;
        for(int j=0;j<capacity(i);j++){
            int l=shops[i].staff[j];
            if(train?l>0&&l<10:l==0)quote+=staffQuote(i,j);
        }
        return quote;
    }
    boolean bulkStaff(int i,boolean train){
        long quote=bulkStaffQuote(i,train);
        if(quote<=0||!expense(quote))return false;
        for(int j=0;j<capacity(i);j++){
            int l=shops[i].staff[j];
            if(train?l>0&&l<10:l==0)shops[i].staff[j]++;
        }
        return true;
    }
    boolean dismissStaff(int i,int slot){
        if(slot<0||slot>=capacity(i)||shops[i].staff[slot]==0)return false;
        shops[i].staff[slot]=0;return true;
    }
    boolean completeQaTimer(int i,long now){
        if(shops[i].target==0||now<clock||now<=0)return false;
        shops[i].due=now;advance(now,false);return true;
    }
    void advance(long now,boolean offline){advance(now,offline,false);}
    void advance(long now,boolean offline,boolean marketActive){
        if(now<=0||now<clock)return;
        long start=clock==0?now:Math.max(clock,now-WINDOW);
        // Managers can spend only the opening wallet for this simulation interval,
        // not uncommitted earnings from a shop visited earlier in the loop.
        long[] managementBudget={wallet()};
        ManagerProfit.Offer[] offers=offline?new ManagerProfit.Offer[SIZE]:null;
        long[] earnedBonus={0}; // This settlement only; existing claimed or pending bonus is untouched.
        for(int i=0;i<SIZE;i++){
            Shop s=shops[i];long salesFrom=start;
            if(s.target!=0&&s.due<=now){
                long ended=Math.max(start,s.due);credit(i,start,ended,offline,managementBudget,offers,earnedBonus);
                boolean opening=s.level==0;
                s.level=s.target;s.target=0;s.due=0;
                if(opening){s.stock=STOCK;s.stockBasis=0;}
                salesFrom=ended;
            }
            credit(i,salesFrom,now,offline,managementBudget,offers,earnedBonus);
        }
        if(offline)awayBonus+=Math.min(LIMIT-awayBonus,Math.max(0,earnedBonus[0]));
        investments.advance(now-start,offline,marketActive);
        clock=now;
    }
    private void credit(int i,long start,long end,boolean offline,long[] managementBudget,ManagerProfit.Offer[] offers,long[] earnedBonus){
        Shop s=shops[i];
        long elapsed=(s.tax>0?Math.min(end,s.taxDue):end)-start;
        if(elapsed<=0||s.level==0||!s.licence||s.licenseHold||s.closed)return;
        while(elapsed>0){
            long slice=Math.min(elapsed,ManagerProfit.untilTomorrow(start));
            creditSlice(i,s,start,slice,offline,managementBudget,offers,earnedBonus);
            start+=slice;elapsed-=slice;
        }
    }
    private void creditSlice(int i,Shop s,long start,long elapsed,boolean offline,long[] managementBudget,ManagerProfit.Offer[] offers,long[] earnedBonus){
        long used, beforeStock=s.stock, refillSpend=0;
        double beforeBasis=s.stockBasis;
        if(s.salariedManager){
            MumbaiManagedRefills.Plan plan=MumbaiManagedRefills.plan(elapsed,s.stock,STOCK,
                    managementBudget[0],restockQuote(i),true);
            used=plan.sellingMs;s.stock=plan.remainingStock;
            refillSpend=plan.refills;
            spent+=refillSpend;managementBudget[0]-=refillSpend;
        }else{used=Math.min(s.stock,elapsed);s.stock-=used;}
        if(used==0)return;
        s.stockBasis=ManagerProfit.remainingBasis(beforeBasis,beforeStock,refillSpend,
                refillSpend>0?restockQuote(i):0,STOCK,s.stock);
        long stockValue=used*rate(i);
        long value=stockValue*(offline?3L:10L)+s.remainder;
        long sales=value/DEN;
        s.remainder=value%DEN;
        long salary=0, offerHold=0;
        long day=ManagerProfit.day(start);
        if(s.salariedManager&&s.managerProfitDay<=day){
            if(s.managerProfitDay!=day){s.managerProfitDay=day;s.managerDailyProfit=0;}
            long before=ManagerProfit.cutPaise(s.managerDailyProfit);
            s.managerDailyProfit=ManagerProfit.clean(s.managerDailyProfit+sales
                    - ManagerProfit.usedBasis(beforeBasis,refillSpend,s.stockBasis));
            long after=ManagerProfit.cutPaise(s.managerDailyProfit);
            salary=after-before;
            if(offline){
                if(offers[i]==null)offers[i]=new ManagerProfit.Offer();
                offerHold=(long)offers[i].withhold(day,s.managerDailyProfit,stockValue*7.0/DEN,true);
            }
        }
        earned+=Math.min(LIMIT-earned,sales-salary);
        if(offline){
            long remaining=stockValue*7L+awayBonusRemainder;
            earnedBonus[0]+=remaining/DEN-offerHold;
            awayBonusRemainder=remaining%DEN;
        }
    }
    static boolean isUnplayedReviewSave(String persisted){
        if(persisted==null)return true;
        MumbaiDistrict current=read(persisted);
        if(current==null)return false;
        MumbaiDistrict initial=new MumbaiDistrict();
        initial.clock=current.clock;
        return initial.serialize().equals(current.serialize());
    }
    static MumbaiDistrict freshHyderabadReview(long now){
        MumbaiDistrict fixture=new MumbaiDistrict();
        fixture.clock=now;
        fixture.funds=LIMIT;
        for(Shop shop:fixture.shops){shop.level=10;shop.licence=true;}
        return fixture;
    }
    static MumbaiDistrict fromPilot(MumbaiVadaPav v){
        MumbaiDistrict out=new MumbaiDistrict();
        if(v!=null&&v.active()){
            Shop s=out.shops[0];s.level=v.level;s.target=v.target;s.due=v.due;s.licence=true;s.closed=v.closed;
            s.stock=Math.round(v.stock*1000);out.clock=v.last;out.funds=Math.round(v.wallet*100);
        }
        return out;
    }
    String serialize(){
        StringBuilder b=new StringBuilder("7|").append(clock).append('|').append(funds).append('|').append(earned).append('|').append(spent).append('|').append(borrowed);
        for(long loan:loans)b.append('|').append(loan);
        b.append('|').append(awayBonus).append('|').append(awayBonusRemainder);
        for(int i=0;i<SIZE;i++){
            Shop s=shops[i];b.append('\n').append(MumbaiDistrictData.ROWS[i].id).append('|').append(s.level).append('|').append(s.target).append('|').append(s.due)
             .append('|').append(s.stock).append('|').append(s.remainder).append('|').append(s.licence?1:0).append('|').append(s.closed?1:0);
            for(int staff:s.staff)b.append('|').append(staff); b.append('|').append(s.licenseHold?1:0).append('|').append(s.tax).append('|').append(s.taxDue);
            b.append('|').append(s.salariedManager?1:0).append('|').append(s.managerProfitDay)
             .append('|').append(s.managerDailyProfit).append('|').append(s.stockBasis);
        }return b.append('\n').append(investments.encode()).append('\n').append(missions.encode()).toString();
    }
    static MumbaiDistrict read(String raw){
        if(raw==null||raw.length()>10_000)return null;
        try{
            String[] lines=raw.split("\\n",-1);if(lines.length<SIZE+1||lines.length>SIZE+3)return null;
            String[] t=lines[0].split("\\|",-1);boolean v1=t.length==5&&"1".equals(t[0]), v2=t.length==9&&"2".equals(t[0]), v3=t.length==9&&"3".equals(t[0]), v4=t.length==9&&"4".equals(t[0]), v5=t.length==11&&"5".equals(t[0]), v6=t.length==11&&"6".equals(t[0]), v7=t.length==11&&"7".equals(t[0]);
            if(!v1&&!v2&&!v3&&!v4&&!v5&&!v6&&!v7 || lines.length!=SIZE+(v4||v5||v6||v7?3:v3?2:1))return null;
            MumbaiDistrict out=new MumbaiDistrict();out.clock=number(t[1],Long.MAX_VALUE);
            out.funds=number(t[2],LIMIT);out.earned=number(t[3],LIMIT);
            if(!v1){out.borrowed=number(t[5],LIMIT);for(int j=0;j<3;j++){
                out.loans[j]=number(t[6+j],TEST_LOAN_DUE);
                if(out.loans[j]!=0&&out.loans[j]!=TEST_LOAN_DUE)return null;
            }}
            if(out.borrowed<out.debt()/TEST_LOAN_DUE*TEST_LOAN)return null;
            if(v3||v4||v5||v6||v7)out.investments.decode(lines[SIZE+1]);
            if(v4||v5||v6||v7)out.missions.decode(lines[SIZE+2]);
            if(v5||v6||v7){
                out.awayBonus=number(t[9],LIMIT);
                out.awayBonusRemainder=number(t[10],DEN-1);
            }
            out.spent=number(t[4],out.funds+out.earned+out.borrowed+out.investments.proceeds+out.investments.rent+out.missions.rewards);
            Map<String,Integer> ids=new HashMap<>();for(int i=0;i<SIZE;i++)ids.put(MumbaiDistrictData.ROWS[i].id,i);
            for(int k=1;k<=SIZE;k++){
                String[] p=lines[k].split("\\|",-1);if(p.length!=(v1?12:v7?19:v6?17:15))return null;
                Integer idx=ids.remove(p[0]);if(idx==null)return null;
                Shop s=out.shops[idx];s.level=(int)number(p[1],10);s.target=(int)number(p[2],10);s.due=number(p[3],Long.MAX_VALUE);
                s.stock=number(p[4],STOCK);s.remainder=(v5||v6||v7)?number(p[5],DEN-1):number(p[5],OLD_DEN-1)*2;s.licence=number(p[6],1)==1;s.closed=number(p[7],1)==1;
                for(int j=0;j<4;j++)s.staff[j]=(int)number(p[8+j],j<out.capacity(idx)?10:0);
                if(!v1){
                    s.licenseHold=number(p[12],1)==1;s.tax=number(p[13],TEST_TAX);s.taxDue=number(p[14],Long.MAX_VALUE);
                    if(s.licenseHold&&!s.licence||(s.tax==0)!=(s.taxDue==0)||s.level==0&&s.tax>0)return null;
                }
                if(v6||v7){
                    s.salariedManager=number(p[15],1)==1;
                    if(v6){ // Prior fixed-salary timestamp is not profit and must never be recharged.
                        if(number(p[16],Long.MAX_VALUE)>0&&s.level==0)return null;
                    }else{
                        s.managerProfitDay=number(p[16],ManagerProfit.day(out.clock));
                        s.managerDailyProfit=Double.parseDouble(p[17]);s.stockBasis=Double.parseDouble(p[18]);
                        if(!Double.isFinite(s.managerDailyProfit)||Math.abs(s.managerDailyProfit)>LIMIT
                                ||!Double.isFinite(s.stockBasis)||s.stockBasis<0||s.stockBasis>LIMIT
                                ||s.stock==0&&s.stockBasis!=0||s.managerProfitDay==0&&s.managerDailyProfit!=0)return null;
                    }
                    if(s.level==0&&s.salariedManager)return null;
                }
                if((s.level!=0||s.target!=0)&&!s.licence)return null;
                if(s.level==0&&(s.closed||s.stock!=0||s.remainder!=0))return null;
                if(s.target==0?s.due!=0:(s.level!=0&&s.level!=4&&s.level!=9)||s.target!=s.level+1||s.due<=out.clock)return null;
            }
            return out;
        }catch(RuntimeException e){return null;}
    }
    static long number(String s,long max){long n=Long.parseLong(s);if(n<0||n>max)throw new IllegalArgumentException();return n;}
}
