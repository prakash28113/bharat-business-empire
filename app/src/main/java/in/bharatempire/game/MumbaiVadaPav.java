package in.bharatempire.game;

/** Isolated QA economy. No indices, balances or plot IDs from the 12 legacy businesses. */
final class MumbaiVadaPav {
    static final String ID = "mumbai:vada-pav-stall", SLOT = "mumbai-expansion:01";
    static final double STOCK_MAX = 600, RESTOCK_COST = 10, START_WALLET = 20000;
    static final long BUILD_MS = 120_000, OFFLINE_CAP_MS = 8L*60*60*1000;
    private static final int[] QUOTE = {0,1500,480,634,836,1104,1457,1924,2539,3352,4424};
    private static final int[] RATE = {0,10,12,15,19,24,29,36,45,56,80};
    int level, target;
    long due, last;
    double stock, wallet=START_WALLET;
    boolean closed;

    int artLevel(){return level==0?1:MumbaiCatalogue.artLevel(level);}
    boolean prestige(){return MumbaiCatalogue.prestigeBadge(level);}
    int nextPrice(){return target!=0||level>=10?0:QUOTE[level+1];}
    int rate(){return RATE[level];}
    boolean selling(){return level>0&&!closed&&stock>0;}
    boolean active(){return level>0||target>0;}

    void advance(long now, double incomeShare) {
        if (now<=0 || now<last) return;
        if (last==0) last=now;
        long start=Math.max(last,now-OFFLINE_CAP_MS);
        if(target>0&&due<=now){
            long split=Math.max(start,due);
            sell((split-start)/1000d,incomeShare);
            boolean opening=level==0;
            level=target;target=0;due=0;
            if(opening)stock=STOCK_MAX;
            start=split;
        }
        sell((now-start)/1000d,incomeShare);
        last=now;
    }
    private void sell(double seconds,double share){
        if(!selling()||seconds<=0)return;
        double served=Math.min(stock,seconds);
        stock-=served;
        wallet=Math.min(1e9,wallet+served*rate()/60d*Math.max(0,Math.min(1,share)));
    }
    boolean buyNext(long now){
        if(now<=0||now<last||level>=10||target!=0||wallet<nextPrice())return false;
        wallet-=nextPrice();
        if(level==0||MumbaiCatalogue.timedUpgrade(level)){
            target=level+1;
            due=now+BUILD_MS;
        }else level++;
        last=now;
        return true;
    }
    boolean restock(){
        if(level==0||stock>=STOCK_MAX||wallet<RESTOCK_COST)return false;
        wallet-=RESTOCK_COST; stock=STOCK_MAX; return true;
    }
    boolean toggleClosure(){if(level==0)return false;closed=!closed;return true;}
    String serialize(){return "1|"+level+"|"+target+"|"+due+"|"+last+"|"+stock+"|"+wallet+"|"+(closed?1:0);}
    static MumbaiVadaPav read(String raw){
        if(raw==null||raw.isEmpty())return new MumbaiVadaPav();
        String[] p=raw.split("\\|",-1);
        if(p.length!=8||!"1".equals(p[0]))return null;
        try{
            MumbaiVadaPav m=new MumbaiVadaPav();
            m.level=Integer.parseInt(p[1]);m.target=Integer.parseInt(p[2]);m.due=Long.parseLong(p[3]);m.last=Long.parseLong(p[4]);
            m.stock=Double.parseDouble(p[5]);m.wallet=Double.parseDouble(p[6]);m.closed="1".equals(p[7]);
            if(m.level<0||m.level>10||m.target<0||m.last<0||
                !Double.isFinite(m.stock)||m.stock<0||m.stock>STOCK_MAX||
                !Double.isFinite(m.wallet)||m.wallet<0||m.wallet>1e9||
                !("0".equals(p[7])||"1".equals(p[7]))) return null;
            if(m.target==0?m.due!=0:(m.level!=0&&m.level!=4&&m.level!=9)
                ||m.target!=m.level+1||m.due<=m.last||m.due-m.last>BUILD_MS)return null;
            if(m.level==0&&(m.stock>0||m.closed))return null;
            return m;
        }catch(RuntimeException e){return null;}
    }
}
