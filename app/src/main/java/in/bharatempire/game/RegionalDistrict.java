package in.bharatempire.game;

/** QA-only operational slice. Time is the district's logical city clock, not wall time. */
final class RegionalDistrict {
    static final long STOCK=600_000L, LIMIT=90_000_000_000_000L;
    private static final String VERSION="GT_REGIONAL_1", HYDERABAD_SERVICES="GT_REGIONAL_2", HYDERABAD_WORKFORCE="GT_REGIONAL_3", HYDERABAD_PORTFOLIO="GT_REGIONAL_4", HYDERABAD_MISSIONS="GT_REGIONAL_5", HYDERABAD_DEBT="GT_REGIONAL_6";
    static final class Shop {
        int level,target,staffPacked;
        long due,stock,remainder;
    }
    final CityTravelState.City city;
    final RegionalCatalogue.Spec[] catalogue;
    final Shop[] shops=new Shop[17];
    long clock, cash;
    long savings;
    int closedMask,licensedMask;
    boolean workforceActive;
    final HyderabadQaPortfolio portfolio=new HyderabadQaPortfolio();
    final HyderabadQaMissions missions=new HyderabadQaMissions();
    final HyderabadQaDebt debt=new HyderabadQaDebt();
    RegionalDistrict(CityTravelState.City city,long clock){
        if(clock<0)throw new IllegalArgumentException("Invalid city clock");
        this.city=city;this.clock=clock;catalogue=RegionalCatalogue.forCity(city);
        workforceActive=hasLocalServices();
        cash=Math.max(250_000,catalogue[0].costs[0]*200L);
        for(int i=0;i<shops.length;i++)shops[i]=new Shop();
    }
    boolean eligible(int i){return i>0?shops[i-1].level>=5:i==0;}
    int opened(){int n=0;for(Shop s:shops)if(s.level>0)n++;return n;}
    int prestige(){int n=0;for(Shop s:shops)if(s.level==10)n++;return n;}
    long assets(){long n=0;for(int i=0;i<shops.length;i++)for(int j=0;j<shops[i].level;j++)n+=catalogue[i].costs[j]*100L;return n;}
    boolean hasLocalServices(){return city==CityTravelState.City.HYDERABAD;}
    boolean isClosed(int i){return i>=0&&i<shops.length&&(closedMask&(1<<i))!=0;}
    long netWorthAssets(){return assets()+savings+portfolio.assets(clock);}
    int localLuxuries(){return portfolio.luxuries();}
    long localObligations(){return debt.obligations(clock);}
    boolean taxLocked(int i){return validShop(i)&&debt.taxLocked(i,clock);}
    boolean loanLocked(int i){return validShop(i)&&debt.loanLocked(i,clock);}
    boolean operationsLocked(int i){return licenseLocked(i)||taxLocked(i)||loanLocked(i);}
    boolean changeSavings(long amount,boolean deposit){
        if(!hasLocalServices()||amount<=0)return false;
        if(deposit){
            if(amount>cash||amount>LIMIT-savings)return false;
            cash-=amount;savings+=amount;
        }else{
            if(amount>savings||amount>LIMIT-cash)return false;
            savings-=amount;cash+=amount;
        }
        return true;
    }
    boolean toggleClosed(int i){
        if(!hasLocalServices()||i<0||i>=shops.length)return false;
        Shop s=shops[i];
        if(s.level==0||s.target!=0)return false;
        closedMask^=1<<i;
        return true;
    }
    private boolean validShop(int i){return i>=0&&i<shops.length;}
    boolean licensed(int i){return validShop(i)&&(licensedMask&(1<<i))!=0;}
    boolean licenseLocked(int i){return workforceActive&&validShop(i)&&!licensed(i)&&shops[i].level>=HyderabadQaWorkforce.lockLevel(i);}
    boolean licenseWarning(int i){return workforceActive&&validShop(i)&&!licensed(i)&&!licenseLocked(i)&&shops[i].level>=HyderabadQaWorkforce.firstWarning(i);}
    long licenseQuote(int i){return validShop(i)&&hasLocalServices()?HyderabadQaWorkforce.licenseQuote(i):0;}
    void enableWorkforce(){
        if(!hasLocalServices()||workforceActive)return;
        // Old Hyderabad QA fixtures did not track licenses. Keep existing eligible shops operating.
        for(int i=0;i<shops.length;i++)if(shops[i].level>=HyderabadQaWorkforce.lockLevel(i))licensedMask|=1<<i;
        workforceActive=true;
    }
    boolean buyLicense(int i){
        if(!hasLocalServices()||!validShop(i)||shops[i].level==0)return false;
        long price=licenseQuote(i);
        if(licensed(i)||price>cash||(!workforceActive&&shops[i].level>=HyderabadQaWorkforce.lockLevel(i)))return false;
        enableWorkforce();
        cash-=price;licensedMask|=1<<i;return true;
    }
    int staffCapacity(int i){return !hasLocalServices()||!validShop(i)?0:HyderabadQaWorkforce.capacity(shops[i].level);}
    int staffLevel(int i,int slot){return (shops[i].staffPacked>>>(4*slot))&15;}
    long staffQuote(int i,int slot){return HyderabadQaWorkforce.charge(baseRate(i),staffLevel(i,slot));}
    long staffContribution(int i,int slot){return HyderabadQaWorkforce.contribution(baseRate(i),staffLevel(i,slot));}
    private void setStaffLevel(int i,int slot,int value){int step=4*slot;shops[i].staffPacked=(shops[i].staffPacked&~(15<<step))|(value<<step);}
    boolean changeStaff(int i,int slot,boolean dismiss){
        if(!hasLocalServices()||!validShop(i)||slot<0||slot>=staffCapacity(i)||shops[i].target!=0)return false;
        if(isClosed(i)||operationsLocked(i))return false;
        int n=staffLevel(i,slot);
        if(dismiss){
            if(n==0)return false;
            enableWorkforce();setStaffLevel(i,slot,0);return true; // explicit QA fixture: no refund.
        }
        long cost=staffQuote(i,slot);
        if(n>=10||cost>cash)return false;
        enableWorkforce();cash-=cost;setStaffLevel(i,slot,n+1);return true;
    }
    boolean bulkStaff(int i,boolean hire){
        if(!hasLocalServices()||!validShop(i)||shops[i].target!=0)return false;
        if(isClosed(i)||operationsLocked(i))return false;
        long total=0;int mask=0;
        for(int j=0;j<staffCapacity(i);j++){
            int n=staffLevel(i,j);
            if(hire?n==0:n>0&&n<10){mask|=1<<j;total+=staffQuote(i,j);}
        }
        if(mask==0||total>cash)return false;
        enableWorkforce();cash-=total;
        for(int j=0;j<staffCapacity(i);j++)if((mask&(1<<j))!=0)setStaffLevel(i,j,staffLevel(i,j)+1);
        return true;
    }
    long quote(int i){return shops[i].level>=10?0:catalogue[i].costs[shops[i].level]*100L;}
    long baseRate(int i){return shops[i].level==0?0:catalogue[i].rates[shops[i].level-1]*100L;}
    long rate(int i){
        long amount=baseRate(i);
        if(workforceActive)for(int j=0;j<staffCapacity(i);j++)amount+=staffContribution(i,j);
        return amount;
    }
    long restockCost(int i){return Math.max(1000,baseRate(i));}
    boolean buy(int i){
        if(i<0||i>=shops.length||!eligible(i))return false;
        Shop s=shops[i];if(s.target!=0||s.level>=10||isClosed(i)||operationsLocked(i)||quote(i)>cash)return false;
        int target=s.level+1;long delay=catalogue[i].minutes[target-1]*60_000L;
        if(clock>Long.MAX_VALUE-delay)return false;
        enableWorkforce();cash-=quote(i);
        if(delay==0)s.level=target;
        else{s.target=target;s.due=clock+delay;}
        return true;
    }
    boolean restock(int i){
        if(i<0||i>=shops.length)return false;
        Shop s=shops[i];long cost=restockCost(i);
        if(s.level==0||s.stock>=STOCK||cost>cash)return false;
        cash-=cost;s.stock=STOCK;return true;
    }
    boolean addQaFunds(){
        long limit=LIMIT-savings;
        if(cash>=limit)return false;
        cash=Math.min(limit,cash+2_000_000_000_000L);return true;
    }
    void advance(long now){
        if(now<=clock)return;
        for(int i=0;i<shops.length;i++){
            Shop s=shops[i];long from=clock;
            // The upgrade pauses sales until finished in this QA economy.
            if(s.target!=0){
                if(now<s.due)continue;
                from=Math.max(from,s.due);
                if(s.level==0)s.stock=STOCK;
                s.level=s.target;s.target=0;s.due=0;
            }
            if(s.level==0||s.stock==0||isClosed(i)||licenseLocked(i))continue;
            long incomeThrough=Math.min(now,debt.salesCutoff(i));
            if(incomeThrough<=from)continue;
            long usage=Math.min(s.stock,incomeThrough-from);
            long value=usage*rate(i)+s.remainder;
            cash=Math.min(LIMIT-savings,cash+value/60_000L);
            s.remainder=value%60_000L;
            s.stock-=usage;
        }
        if(hasLocalServices())portfolio.settleRent(this,now-clock);
        clock=now;
    }
    String encode(){
        boolean extended=workforceActive||savings!=0||closedMask!=0;
        StringBuilder out=new StringBuilder(debt.used?HYDERABAD_DEBT:missions.used?HYDERABAD_MISSIONS:portfolio.used?HYDERABAD_PORTFOLIO:workforceActive?HYDERABAD_WORKFORCE:extended?HYDERABAD_SERVICES:VERSION)
            .append('|').append(city).append('|').append(clock).append('|').append(cash);
        if(extended)out.append('|').append(savings).append('|').append(closedMask);
        if(workforceActive)out.append('|').append(licensedMask);
        for(int i=0;i<shops.length;i++){
            Shop s=shops[i];out.append('\n').append(catalogue[i].id).append('|').append(s.level).append('|').append(s.target)
                    .append('|').append(s.due).append('|').append(s.stock).append('|').append(s.remainder);
            if(workforceActive)out.append('|').append(s.staffPacked);
        }
        if(portfolio.used||missions.used||debt.used)out.append((char)10).append(portfolio.encode());
        if(missions.used||debt.used)out.append((char)10).append(missions.encode());
        if(debt.used)out.append((char)10).append(debt.encode());
        return out.toString();
    }
    static RegionalDistrict decode(CityTravelState.City city,String record){
        if(record==null||record.length()>3000)return null;
        try{
            String[] rows=record.split("\\n",-1);
            String[] h=rows[0].split("\\|",-1);
            boolean debt=h.length==7&&HYDERABAD_DEBT.equals(h[0])&&city==CityTravelState.City.HYDERABAD;
            boolean missions=debt||h.length==7&&HYDERABAD_MISSIONS.equals(h[0])&&city==CityTravelState.City.HYDERABAD;
            boolean portfolio=missions||h.length==7&&HYDERABAD_PORTFOLIO.equals(h[0])&&city==CityTravelState.City.HYDERABAD;
            boolean workforce=portfolio||(h.length==7&&HYDERABAD_WORKFORCE.equals(h[0])&&city==CityTravelState.City.HYDERABAD);
            boolean extended=workforce||(h.length==6&&HYDERABAD_SERVICES.equals(h[0])&&city==CityTravelState.City.HYDERABAD);
            if(rows.length!=(debt?21:missions?20:portfolio?19:18)||(!extended&&(h.length!=4||!VERSION.equals(h[0])))||!city.name().equals(h[1]))return null;
            RegionalDistrict d=new RegionalDistrict(city,Long.parseLong(h[2]));d.cash=Long.parseLong(h[3]);
            d.workforceActive=workforce;
            if(workforce){
                d.licensedMask=Integer.parseInt(h[6]);
                if(d.licensedMask<0||d.licensedMask>=(1<<d.shops.length))return null;
            }
            if(extended){
                d.savings=Long.parseLong(h[4]);
                d.closedMask=Integer.parseInt(h[5]);
                if(d.savings<0||d.savings>LIMIT||d.closedMask<0||d.closedMask>=(1<<d.shops.length))return null;
            }
            if(d.cash<0||d.cash>LIMIT-d.savings)return null;
            for(int i=0;i<d.shops.length;i++){
                String[] x=rows[i+1].split("\\|",-1);
                if(x.length!=(workforce?7:6)||!d.catalogue[i].id.equals(x[0]))return null;
                Shop s=d.shops[i];s.level=Integer.parseInt(x[1]);s.target=Integer.parseInt(x[2]);
                s.due=Long.parseLong(x[3]);s.stock=Long.parseLong(x[4]);s.remainder=Long.parseLong(x[5]);
                if(s.level<0||s.level>10||s.target<0||s.target>10||s.stock<0||s.stock>STOCK||s.remainder<0||s.remainder>=60_000
                        ||(s.level==0&&(s.stock!=0||s.remainder!=0))||(s.target==0&&s.due!=0)||(d.isClosed(i)&&(s.level==0||s.target!=0))
                        ||(s.target>0&&(s.target!=s.level+1||d.catalogue[i].minutes[s.target-1]==0||s.due<=d.clock))
                        ||((s.level>0||s.target>0)&&!d.eligible(i)))return null;
                if(workforce){
                    s.staffPacked=Integer.parseInt(x[6]);
                    if(s.staffPacked<0||s.staffPacked>0xFFFF||(d.licensed(i)&&s.level==0))return null;
                    for(int j=0;j<4;j++)if(d.staffLevel(i,j)>(j<d.staffCapacity(i)?10:0))return null;
                }
            }
            if(portfolio&&!d.portfolio.read(rows[18],d.prestige()))return null;
            if(missions&&!d.missions.read(rows[19],d))return null;
            if(debt&&!d.debt.read(rows[20],d))return null;
            return d.encode().equals(record)?d:null;
        }catch(IllegalArgumentException ex){return null;}
    }
}
