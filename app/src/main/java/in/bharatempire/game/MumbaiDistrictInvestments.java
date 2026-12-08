package in.bharatempire.game;

/** Fictional QA inventory only; prices are not release tuning or real investments. */
final class MumbaiDistrictInvestments {
    static final String[] NAMES={"Koli Basket","Monsoon Freight","Copper Loom","Tide Token","Bazaar Coin","Chawl Apartment","Retail Unit","Warehouse","Touring Car","Marina Yacht","Private Jet","Seafront Mansion"};
    static final long[] BASE={13500,21900,30400,31250,48200,12_000_000,37_500_000,82_000_000,18_000_000,55_000_000,140_000_000,210_000_000};
    static final int SHARES=0, COINS=3, PROPERTY=5, LUXURY=8;
    static final boolean CRYPTO_ENABLED=false;
    static boolean pausedCoin(int i){return !CRYPTO_ENABLED&&i>=COINS&&i<PROPERTY;}
    private static final long RENT_DEN=300_000L;
    final int[] held=new int[NAMES.length];
    final int[] amenity=new int[LUXURY-PROPERTY];
    long proceeds,rent,market,rentCarry;
    int range(int category){return category==0?SHARES:category==1?COINS:category==2?PROPERTY:category==3?LUXURY:NAMES.length;}
    long price(int i){
        if(i>=PROPERTY||pausedCoin(i))return BASE[i];
        long tick=(market/15_000+i*17L)%96;
        int pct=i>=COINS?38:14;
        long wave=(tick<=48?tick:96-tick)-24;
        return BASE[i]*(2400+pct*wave)/2400;
    }
    long amenityCost(int i){return BASE[i]/10*(amenity[i-PROPERTY]+1);}
    long sellQuote(int i){return i>=PROPERTY?assetValue(i):price(i);}
    long assetValue(int i){return i<PROPERTY?price(i):i<LUXURY?BASE[i]+BASE[i]*amenity[i-PROPERTY]/12:0;}
    long assets(){long n=0;for(int i=0;i<LUXURY;i++)n+=held[i]*assetValue(i);return n;}
    long rentRate(){long n=0;for(int i=PROPERTY;i<LUXURY;i++)n+=held[i]*(BASE[i]/2400)*(100+20L*amenity[i-PROPERTY])/100;return n;}
    void advance(long elapsed,boolean offline,boolean marketActive){
        if(elapsed<=0)return;
        if(marketActive&&!offline)market+=Math.min(elapsed,Long.MAX_VALUE-1_000_000L-market);
        long generated=rentRate()*elapsed*(offline?3:5)+rentCarry;
        rent+=Math.min(MumbaiDistrict.LIMIT-rent,generated/RENT_DEN);rentCarry=generated%RENT_DEN;
    }
    boolean buy(MumbaiDistrict d,int i){
        if(i<0||i>=NAMES.length||pausedCoin(i))return false;
        if(i>=LUXURY){if(!d.allPrestige()||held[i]>0)return false;}
        else if(i>=PROPERTY&&held[i]>0||held[i]>=1000)return false;
        if(!d.expense(price(i)))return false;
        held[i]++;return true;
    }
    boolean sell(MumbaiDistrict d,int i){
        if(i<0||i>=LUXURY||pausedCoin(i)||held[i]<=0||proceeds>MumbaiDistrict.LIMIT-sellQuote(i))return false;
        proceeds+=sellQuote(i);held[i]--;
        if(i>=PROPERTY&&held[i]==0)amenity[i-PROPERTY]=0;
        return true;
    }
    boolean improve(MumbaiDistrict d,int i){
        if(i<PROPERTY||i>=LUXURY||held[i]==0||amenity[i-PROPERTY]>=3||!d.expense(amenityCost(i)))return false;
        amenity[i-PROPERTY]++;return true;
    }
    String encode(){
        StringBuilder out=new StringBuilder("portfolio|").append(proceeds).append('|').append(rent).append('|').append(market).append('|').append(rentCarry);
        for(int v:held)out.append('|').append(v);
        for(int v:amenity)out.append('|').append(v);
        return out.toString();
    }
    void decode(String raw){
        String[] row=raw.split("\\|",-1);
        if(row.length!=5+held.length+amenity.length||!"portfolio".equals(row[0]))throw new IllegalArgumentException();
        proceeds=MumbaiDistrict.number(row[1],MumbaiDistrict.LIMIT);rent=MumbaiDistrict.number(row[2],MumbaiDistrict.LIMIT);
        market=MumbaiDistrict.number(row[3],Long.MAX_VALUE-1_000_000L);rentCarry=MumbaiDistrict.number(row[4],RENT_DEN-1);
        for(int i=0;i<held.length;i++)held[i]=(int)MumbaiDistrict.number(row[5+i],i<PROPERTY?1000:1);
        for(int i=0;i<amenity.length;i++)amenity[i]=(int)MumbaiDistrict.number(row[5+held.length+i],held[PROPERTY+i]==1?3:0);
    }
}
