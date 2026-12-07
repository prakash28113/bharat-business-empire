package in.bharatempire.game;

/** Sample local rewards and free construction credits, never a fake rewarded-ad flow. */
final class HyderabadQaMissions {
    static final String[] TITLES={"Open your first Hyderabad business","Open three Hyderabad businesses","Reach level 5","Earn your first Hyderabad Prestige"};
    private static final long[] QA_REWARD={5000,12000,20000,50000};
    private static final int[] QA_CREDITS={1,1,2,3};
    int claimed,credits;
    boolean used;
    boolean complete(RegionalDistrict d,int n){
        if(!d.hasLocalServices()||n<0||n>=TITLES.length)return false;
        if(n<=1)return d.opened()>=(n==0?1:3);
        if(n==3)return d.prestige()>0;
        for(RegionalDistrict.Shop s:d.shops)if(s.level>=5)return true;
        return false;
    }
    boolean claimed(int n){return (claimed&(1<<n))!=0;}
    boolean claim(RegionalDistrict d,int n){
        if(!complete(d,n)||claimed(n)||QA_REWARD[n]>RegionalDistrict.LIMIT-d.savings-d.cash||credits>1000-QA_CREDITS[n])return false;
        d.enableWorkforce();
        claimed|=1<<n;credits+=QA_CREDITS[n];d.cash+=QA_REWARD[n];used=true;return true;
    }
    boolean use(RegionalDistrict d,int i){
        if(!d.hasLocalServices()||i<0||i>=d.shops.length||credits<=0)return false;
        RegionalDistrict.Shop s=d.shops[i];
        if(s.target==0||d.isClosed(i)||d.operationsLocked(i))return false;
        if(s.level==0)s.stock=RegionalDistrict.STOCK;
        s.level=s.target;s.target=0;s.due=0;
        credits--;used=true;return true;
    }
    String encode(){return "missions|"+claimed+"|"+credits;}
    boolean read(String record,RegionalDistrict d){
        String[] b=record.split("\\|",-1);
        if(b.length!=3||!"missions".equals(b[0]))return false;
        try{
            claimed=Integer.parseInt(b[1]);credits=Integer.parseInt(b[2]);
            if(claimed<0||claimed>=1<<TITLES.length||credits<0)return false;
            int earned=0;
            for(int i=0;i<TITLES.length;i++)if(claimed(i)){
                if(!complete(d,i))return false;
                earned+=QA_CREDITS[i];
            }
            if(credits>earned)return false;
            used=true;
            return encode().equals(record);
        }catch(NumberFormatException e){return false;}
    }
}
