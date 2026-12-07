package in.bharatempire.game;

/** Fictional local QA catalogue. Prices, risk and rent are test fixtures, not final economy tuning. */
final class HyderabadQaPortfolio {
    static final int CRYPTO=3, PROPERTY=6, LUXURY=10;
    static final String[] TITLES={
        "Pearl Basket","Deccan Transit","Granite Circuit",
        "Tank Bund Token","Minaret Coin","Monsoon Spark",
        "Begumpet apartment","Mokila villa","Abids commercial unit","Deccan land parcel",
        "Ruby roadster","Cobalt private jet","Lakeview yacht","Jubilee mansion"
    };
    static final String[] RISKS={"Low","Medium","High","Higher","Very high","Very high"};
    static final long[] SAMPLE_PAISE={
        13700,20500,33000,9800,24800,48700,
        13000000,39000000,79000000,28000000,
        18000000,53000000,66000000,125000000
    };
    private static final int[] DELTA={3,8,15,21,33,48};
    private static final long[] RENT_PER_MIN={3900,6900,12000,0};
    static final String[] FURNISH={"Paint","Electricity","Water","Furniture","Renovation"};
    final int[] held=new int[TITLES.length],amenityMask=new int[LUXURY-PROPERTY];
    final long[] basis=new long[PROPERTY];
    long realized, rentRemainder;
    boolean used;
    int first(int category){return category==0?0:category==1?CRYPTO:category==2?PROPERTY:LUXURY;}
    int end(int category){return category==0?CRYPTO:category==1?PROPERTY:category==2?LUXURY:TITLES.length;}
    boolean valid(int i){return i>=0&&i<TITLES.length;}
    long quote(int i,long time){
        if(i>=PROPERTY&&i!=LUXURY-1)return SAMPLE_PAISE[i];
        long cycle=(time/30_000+17L*i)%120;
        long wave=(cycle<=60?cycle:120-cycle)-30;
        int depth=i<PROPERTY?DELTA[i]:7;
        return Math.max(1,SAMPLE_PAISE[i]*(3000+wave*depth)/3000);
    }
    long upgradeQuote(int i,int amenity){return SAMPLE_PAISE[i]*(4L+amenity)/100;}
    long value(int i,long time){
        if(i>=LUXURY)return 0;
        long amount=quote(i,time);
        if(i>=PROPERTY)for(int j=0;j<FURNISH.length;j++)if((amenityMask[i-PROPERTY]&(1<<j))!=0)amount+=upgradeQuote(i,j);
        return amount*held[i];
    }
    long assets(long time){long worth=0;for(int i=0;i<LUXURY;i++)worth+=value(i,time);return worth;}
    int luxuries(){int n=0;for(int i=LUXURY;i<held.length;i++)n+=held[i];return n;}
    boolean buy(RegionalDistrict d,int i){
        if(!d.hasLocalServices()||!valid(i))return false;
        if(i>=PROPERTY?held[i]!=0:held[i]>=1000)return false;
        if(i>=LUXURY&&(d.prestige()<CityTravelState.SHOPS_PER_CITY||d.localObligations()>d.cash+d.savings))return false;
        long quote=quote(i,d.clock);
        if(i<CRYPTO&&quote>d.cash*40/100)return false; // Provisional fixture cap, not production policy.
        if(quote>d.cash)return false;
        d.enableWorkforce();d.cash-=quote;held[i]++;
        if(i<PROPERTY)basis[i]+=quote;
        used=true;return true;
    }
    boolean sell(RegionalDistrict d,int i){
        if(!d.hasLocalServices()||i<0||i>=LUXURY||held[i]==0)return false;
        long quote=i<PROPERTY?quote(i,d.clock):value(i,d.clock);
        if(quote>RegionalDistrict.LIMIT-d.savings-d.cash)return false;
        if(i<PROPERTY){
            long cost=basis[i]/held[i],delta=quote-cost;
            if(delta>0&&realized>RegionalDistrict.LIMIT-delta||delta<0&&realized<-RegionalDistrict.LIMIT-delta)return false;
            basis[i]-=cost;realized+=delta;
        }else amenityMask[i-PROPERTY]=0;
        d.enableWorkforce();held[i]--;d.cash+=quote;used=true;return true;
    }
    boolean improve(RegionalDistrict d,int i,int amenity){
        if(!d.hasLocalServices()||i<PROPERTY||i>=LUXURY||held[i]!=1||amenity<0||amenity>=FURNISH.length)return false;
        int flag=1<<amenity,k=i-PROPERTY;
        if((amenityMask[k]&flag)!=0)return false;
        long amount=upgradeQuote(i,amenity);
        if(amount>d.cash)return false;
        d.enableWorkforce();d.cash-=amount;amenityMask[k]|=flag;used=true;return true;
    }
    long rentRate(){
        long n=0;
        for(int k=0;k<RENT_PER_MIN.length;k++){
            int improvement=Integer.bitCount(amenityMask[k]);
            n+=held[PROPERTY+k]*RENT_PER_MIN[k]*(100+improvement*8)/100;
        }
        return n;
    }
    void settleRent(RegionalDistrict d,long elapsed){
        long rate=rentRate();
        if(elapsed<=0||rate<=0)return;
        long room=RegionalDistrict.LIMIT-d.savings-d.cash;
        long min=elapsed/60_000;
        if(min>room/rate){d.cash+=room;rentRemainder=0;return;}
        long num=(elapsed%60_000)*rate+rentRemainder;
        long credit=min*rate+num/60_000;
        d.cash+=Math.min(room,credit);
        rentRemainder=credit<room?num%60_000:0;
    }
    String encode(){
        StringBuilder s=new StringBuilder("portfolio|").append(realized).append('|').append(rentRemainder);
        for(int n:held)s.append('|').append(n);
        for(long n:basis)s.append('|').append(n);
        for(int n:amenityMask)s.append('|').append(n);
        return s.toString();
    }
    boolean read(String record,int prestige){
        String[] r=record.split("\\|",-1);
        if(r.length!=3+held.length+basis.length+amenityMask.length||!"portfolio".equals(r[0]))return false;
        try{
            realized=Long.parseLong(r[1]);rentRemainder=Long.parseLong(r[2]);
            if(realized< -RegionalDistrict.LIMIT||realized>RegionalDistrict.LIMIT||rentRemainder<0||rentRemainder>=60000)return false;
            int k=3;
            for(int i=0;i<held.length;i++){
                int n=Integer.parseInt(r[k++]);
                if(n<0||n>(i<PROPERTY?1000:1)||i>=LUXURY&&n>0&&prestige<CityTravelState.SHOPS_PER_CITY)return false;
                held[i]=n;
            }
            for(int i=0;i<basis.length;i++){
                long n=Long.parseLong(r[k++]);
                if(n<0||n>(SAMPLE_PAISE[i]*2)*held[i]||((held[i]==0)!=(n==0)))return false;
                basis[i]=n;
            }
            for(int i=0;i<amenityMask.length;i++){
                int n=Integer.parseInt(r[k++]);
                if(n<0||n>=(1<<FURNISH.length)||held[i+PROPERTY]==0&&n!=0)return false;
                amenityMask[i]=n;
            }
            used=true;
            return encode().equals(record);
        }catch(IllegalArgumentException e){return false;}
    }
}
