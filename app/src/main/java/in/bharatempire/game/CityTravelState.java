package in.bharatempire.game;

import java.util.Objects;

/**
 * Phase 3 QA foundation only. Four city-local records, one active clock and one shared
 * inventory of unused powers. Amounts are input snapshots, not new game economy rules.
 */
final class CityTravelState {
    enum City { MUMBAI, HYDERABAD, BENGALURU, DELHI }
    enum Result { APPLIED, LOCKED, ALREADY_THERE, NO_POWER, ALREADY_ACTIVE, STALE_OR_FAILED, INVALID_SAVE }
    private static final City[] CITIES=City.values();
    static final int SHOPS_PER_CITY=17, ALL_SHOPS=CITIES.length*SHOPS_PER_CITY;
    static final long BOOST_MS=3_600_000L, MAX_AMOUNT=Long.MAX_VALUE/16;
    private static final String VERSION="GT_TRAVEL_1";
    private static final int POWER_LIMIT=1_000_000;

    static final class Account {
        final long cash, investments, obligations, activeMillis, boosterUntil;
        final int businesses, prestige, luxuries;
        Account(long cash,long investments,long obligations,int businesses,int prestige,int luxuries,
                long activeMillis,long boosterUntil) {
            if(!amount(cash)||!amount(investments)||!amount(obligations)||businesses<0||businesses>SHOPS_PER_CITY
                    ||prestige<0||prestige>businesses||luxuries<0||luxuries>4||(luxuries>0&&prestige<SHOPS_PER_CITY)
                    ||activeMillis<0||boosterUntil<0)throw new IllegalArgumentException("Invalid city account");
            this.cash=cash;this.investments=investments;this.obligations=obligations;
            this.businesses=businesses;this.prestige=prestige;this.luxuries=luxuries;
            this.activeMillis=activeMillis;this.boosterUntil=boosterUntil;
        }
        long netWorth(){return cash+investments-obligations;} // Luxuries don't add worth.
        long boostLeft(){return Math.max(0,boosterUntil-activeMillis);}
        Account elapsed(long dt){return new Account(cash,investments,obligations,businesses,prestige,luxuries,
                saturatedAdd(activeMillis,dt),boosterUntil);}
        Account boost(){return new Account(cash,investments,obligations,businesses,prestige,luxuries,
                activeMillis,saturatedAdd(activeMillis,BOOST_MS));}
    }
    static final class Summary {
        final long combinedNetWorth;
        final int businesses, prestige, luxuries;
        Summary(long worth,int b,int p,int l){combinedNetWorth=worth;businesses=b;prestige=p;luxuries=l;}
    }
    /** The adapter must compare and replace one whole record atomically. Null means an empty store. */
    interface Store {
        String read();
        boolean replaceIfUnchanged(String expected,String replacement);
    }
    static final class Action {
        final Result result;
        final CityTravelState state;
        Action(Result result,CityTravelState state){this.result=result;this.state=state;}
    }

    final City active;
    final long lastWallMillis;
    final int unusedBoosters;
    private final Account[] folders;

    private CityTravelState(City active,long lastWallMillis,int unusedBoosters,Account[] folders) {
        if(active==null||lastWallMillis<0||unusedBoosters<0||unusedBoosters>POWER_LIMIT
                ||folders.length!=CITIES.length)throw new IllegalArgumentException("Invalid travel state");
        this.active=active;this.lastWallMillis=lastWallMillis;this.unusedBoosters=unusedBoosters;this.folders=folders.clone();
        if(!available(active))throw new IllegalArgumentException("Active city is locked");
    }

    static CityTravelState start(long now){
        return new CityTravelState(City.MUMBAI,now,0,new Account[]{empty(),empty(),empty(),empty()});
    }
    static Account empty(){return new Account(0,0,0,0,0,0,0,0);}
    Account account(City city){return folders[Objects.requireNonNull(city).ordinal()];}
    boolean available(City city){
        for(int i=0;i<Objects.requireNonNull(city).ordinal();i++)if(folders[i].prestige!=SHOPS_PER_CITY)return false;
        return true;
    }
    Summary summary(){
        long w=0;int b=0,p=0,l=0;
        for(Account a:folders){w+=a.netWorth();b+=a.businesses;p+=a.prestige;l+=a.luxuries;}
        return new Summary(w,b,p,l);
    }

    CityTravelState tick(long now){
        if(now<0)throw new IllegalArgumentException("Negative clock");
        if(now<=lastWallMillis)return this;
        Account[] copy=folders.clone();
        copy[active.ordinal()]=account(active).elapsed(now-lastWallMillis);
        return new CityTravelState(active,now,unusedBoosters,copy);
    }
    /** Epoch-compatible city clock: wall time, minus elapsed time spent in all other cities. */
    long virtualWall(City city,long now) {
        CityTravelState live=tick(now);
        long result=live.lastWallMillis;
        for(City other:CITIES)if(other!=city){
            long elapsed=live.account(other).activeMillis;
            if(elapsed>result)return -1;
            result-=elapsed;
        }
        return result;
    }
    /** Active-city account adapter. The next implementation is responsible for supplying reconciled totals. */
    CityTravelState withActiveAccount(long cash,long investments,long obligations,int owned,int prestige,int luxuries){
        Account old=account(active);
        if(prestige<old.prestige)throw new IllegalArgumentException("Earned prestige cannot disappear");
        return withFolder(new Account(cash,investments,obligations,owned,prestige,luxuries,old.activeMillis,old.boosterUntil),
                unusedBoosters);
    }
    /** Does not grant or sell powers. The caller supplies the already-reconciled QA inventory count. */
    CityTravelState withUnusedBoosters(int count){
        return new CityTravelState(active,lastWallMillis,count,folders);
    }
    private CityTravelState withFolder(Account folder,int boosters){
        Account[] copy=folders.clone();
        copy[active.ordinal()]=folder;
        return new CityTravelState(active,lastWallMillis,boosters,copy);
    }

    static Action travel(Store store,City destination,long now) {
        String before=store.read();
        CityTravelState stored=decode(before);
        if(stored==null)return new Action(Result.INVALID_SAVE,null);
        if(stored.active==destination)return new Action(Result.ALREADY_THERE,stored);
        if(!stored.available(destination))return new Action(Result.LOCKED,stored);
        CityTravelState live=stored.tick(now);
        return persist(store,before,stored,new CityTravelState(destination,live.lastWallMillis,live.unusedBoosters,live.folders));
    }
    static Action activateBooster(Store store,long now){
        String before=store.read();
        CityTravelState stored=decode(before);
        if(stored==null)return new Action(Result.INVALID_SAVE,null);
        CityTravelState live=stored.tick(now);
        if(live.account(live.active).boostLeft()>0)return new Action(Result.ALREADY_ACTIVE,stored);
        if(live.unusedBoosters==0)return new Action(Result.NO_POWER,stored);
        if(live.account(live.active).activeMillis>Long.MAX_VALUE-BOOST_MS)return new Action(Result.INVALID_SAVE,stored);
        return persist(store,before,stored,live.withFolder(live.account(live.active).boost(),live.unusedBoosters-1));
    }
    private static Action persist(Store store,String before,CityTravelState old,CityTravelState next){
        return store.replaceIfUnchanged(before,next.encode())?new Action(Result.APPLIED,next):new Action(Result.STALE_OR_FAILED,old);
    }

    String encode(){
        StringBuilder s=new StringBuilder(VERSION).append('|').append(active.name()).append('|')
                .append(lastWallMillis).append('|').append(unusedBoosters);
        for(int i=0;i<CITIES.length;i++){
            Account x=folders[i];
            s.append('\n').append(CITIES[i].name()).append('|').append(x.cash).append('|').append(x.investments)
                    .append('|').append(x.obligations).append('|').append(x.businesses).append('|').append(x.prestige)
                    .append('|').append(x.luxuries).append('|').append(x.activeMillis).append('|').append(x.boosterUntil);
        }
        return s.toString();
    }
    /** Unsupported, incomplete or noncanonical records fail closed; the adapter must preserve original bytes. */
    static CityTravelState decode(String s){
        if(s==null||s.length()>2048)return null;
        try{
            String[] rows=s.split("\\n",-1);
            if(rows.length!=1+CITIES.length)return null;
            String[] header=rows[0].split("\\|",-1);
            if(header.length!=4||!VERSION.equals(header[0]))return null;
            Account[] city=new Account[CITIES.length];
            for(int i=0;i<city.length;i++){
                String[] x=rows[i+1].split("\\|",-1);
                if(x.length!=9||!CITIES[i].name().equals(x[0]))return null;
                city[i]=new Account(Long.parseLong(x[1]),Long.parseLong(x[2]),Long.parseLong(x[3]),
                        Integer.parseInt(x[4]),Integer.parseInt(x[5]),Integer.parseInt(x[6]),Long.parseLong(x[7]),Long.parseLong(x[8]));
            }
            CityTravelState state=new CityTravelState(City.valueOf(header[1]),Long.parseLong(header[2]),Integer.parseInt(header[3]),city);
            for(int i=1;i<CITIES.length;i++)if(!state.available(CITIES[i])&&!same(city[i],empty()))return null;
            return state.encode().equals(s)?state:null;
        }catch(IllegalArgumentException e){return null;}
    }
    private static boolean same(Account a,Account b){
        return a.cash==b.cash&&a.investments==b.investments&&a.obligations==b.obligations&&a.businesses==b.businesses
                &&a.prestige==b.prestige&&a.luxuries==b.luxuries&&a.activeMillis==b.activeMillis&&a.boosterUntil==b.boosterUntil;
    }
    private static boolean amount(long n){return n>=0&&n<=MAX_AMOUNT;}
    private static long saturatedAdd(long a,long b){return Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;}
}
