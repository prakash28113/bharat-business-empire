package in.bharatempire.game;

/** QA-only operational slice. Time is the district's logical city clock, not wall time. */
final class RegionalDistrict {
    static final long STOCK=600_000L, LIMIT=90_000_000_000_000L;
    private static final String VERSION="GT_REGIONAL_1";
    static final class Shop {
        int level,target;
        long due,stock,remainder;
    }
    final CityTravelState.City city;
    final RegionalCatalogue.Spec[] catalogue;
    final Shop[] shops=new Shop[17];
    long clock, cash;
    RegionalDistrict(CityTravelState.City city,long clock){
        if(clock<0)throw new IllegalArgumentException("Invalid city clock");
        this.city=city;this.clock=clock;catalogue=RegionalCatalogue.forCity(city);
        cash=Math.max(250_000,catalogue[0].costs[0]*200L);
        for(int i=0;i<shops.length;i++)shops[i]=new Shop();
    }
    boolean eligible(int i){return i>0?shops[i-1].level>=5:i==0;}
    int opened(){int n=0;for(Shop s:shops)if(s.level>0)n++;return n;}
    int prestige(){int n=0;for(Shop s:shops)if(s.level==10)n++;return n;}
    long assets(){long n=0;for(int i=0;i<shops.length;i++)for(int j=0;j<shops[i].level;j++)n+=catalogue[i].costs[j]*100L;return n;}
    long quote(int i){return shops[i].level>=10?0:catalogue[i].costs[shops[i].level]*100L;}
    long rate(int i){return shops[i].level==0?0:catalogue[i].rates[shops[i].level-1]*100L;}
    long restockCost(int i){return Math.max(1000,rate(i));}
    boolean buy(int i){
        if(i<0||i>=shops.length||!eligible(i))return false;
        Shop s=shops[i];if(s.target!=0||s.level>=10||quote(i)>cash)return false;
        int target=s.level+1;long delay=catalogue[i].minutes[target-1]*60_000L;
        if(clock>Long.MAX_VALUE-delay)return false;
        cash-=quote(i);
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
        if(cash>=LIMIT)return false;
        cash=Math.min(LIMIT,cash+2_000_000_000_000L);return true;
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
            if(s.level==0||s.stock==0)continue;
            long usage=Math.min(s.stock,now-from);
            long value=usage*rate(i)+s.remainder;
            cash=Math.min(LIMIT,cash+value/60_000L);
            s.remainder=value%60_000L;
            s.stock-=usage;
        }
        clock=now;
    }
    String encode(){
        StringBuilder out=new StringBuilder(VERSION).append('|').append(city).append('|').append(clock).append('|').append(cash);
        for(int i=0;i<shops.length;i++){
            Shop s=shops[i];out.append('\n').append(catalogue[i].id).append('|').append(s.level).append('|').append(s.target)
                    .append('|').append(s.due).append('|').append(s.stock).append('|').append(s.remainder);
        }
        return out.toString();
    }
    static RegionalDistrict decode(CityTravelState.City city,String record){
        if(record==null||record.length()>3000)return null;
        try{
            String[] rows=record.split("\\n",-1);
            String[] h=rows[0].split("\\|",-1);
            if(rows.length!=18||h.length!=4||!VERSION.equals(h[0])||!city.name().equals(h[1]))return null;
            RegionalDistrict d=new RegionalDistrict(city,Long.parseLong(h[2]));d.cash=Long.parseLong(h[3]);
            if(d.cash<0||d.cash>LIMIT)return null;
            for(int i=0;i<d.shops.length;i++){
                String[] x=rows[i+1].split("\\|",-1);
                if(x.length!=6||!d.catalogue[i].id.equals(x[0]))return null;
                Shop s=d.shops[i];s.level=Integer.parseInt(x[1]);s.target=Integer.parseInt(x[2]);
                s.due=Long.parseLong(x[3]);s.stock=Long.parseLong(x[4]);s.remainder=Long.parseLong(x[5]);
                if(s.level<0||s.level>10||s.target<0||s.target>10||s.stock<0||s.stock>STOCK||s.remainder<0||s.remainder>=60_000
                        ||(s.level==0&&(s.stock!=0||s.remainder!=0))||(s.target==0&&s.due!=0)
                        ||(s.target>0&&(s.target!=s.level+1||d.catalogue[i].minutes[s.target-1]==0||s.due<=d.clock))
                        ||((s.level>0||s.target>0)&&!d.eligible(i)))return null;
            }
            return d.encode().equals(record)?d:null;
        }catch(IllegalArgumentException ex){return null;}
    }
}
