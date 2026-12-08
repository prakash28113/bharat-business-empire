package in.bharatempire.game;

import android.widget.LinearLayout;

/** Isolated QA travel entry; optionally connects to persisted Mumbai expansion progression. */
final class CityTravelPreview {
    private static final String[] LABELS={"Mumbai","Hyderabad","Bengaluru","Delhi"};
    // Owner review scope: retain save formats/implementation but pause all travel outside Mumbai.
    static final boolean ENABLED=false;
    static final boolean CONNECTED=ENABLED&&BuildConfig.MUMBAI_PHASE3_BUILD&&BuildConfig.MUMBAI_PHASE2_BUILD;
    private final MainActivity app;
    private final CityTravelFileStore store;

    CityTravelPreview(MainActivity app){this.app=app;store=new CityTravelFileStore(app.getFilesDir(),CONNECTED);}

    void show(){
        app.add(app.content,app.backTitle(CONNECTED?"Mumbai and Hyderabad":"Four-city travel","Back to Menu"),10);
        LinearLayout summary=app.card();
        app.add(summary,app.gameText("Travel lab · QA only",22,app.WHITE,true),6);
        app.add(summary,app.text(CONNECTED?"Travel unlocks from your Mumbai expansion Prestige. Every city keeps its own wallet.":"Travel and prototype districts use a separate save. Real Mumbai progress is unchanged.",13,app.MUTED,false),10);
        app.add(app.content,summary,10);
        long now=System.currentTimeMillis();
        CityTravelState old;
        if(CONNECTED)old=syncMumbai(now);
        else{
            String record=store.read();
            if(record==null){
                store.replaceIfUnchanged(null,CityTravelState.start(now).encode());
                record=store.read();
            }
            old=CityTravelState.decode(record);
        }
        if(old==null){
            app.add(summary,app.text("Travel data could not be opened. Nothing was overwritten.",14,app.MUTED,true),0);
            return;
        }
        CityTravelFileStore.Snapshot snapshot=store.snapshot();
        if(snapshot!=null){
            RegionalDistrict district=snapshot.regions.get(old.active);
            if(district!=null&&old.tick(now).account(old.active).activeMillis>district.clock){
                CityTravelState active=old.tick(now);
                district.advance(active.account(old.active).activeMillis);
                if(store.commitDistrict(snapshot,district,active))old=active.withActiveAccount(district.cash,district.netWorthAssets(),district.localObligations(),district.opened(),district.prestige(),district.localLuxuries());
            }
        }
        CityTravelState current=old.tick(now);
        if(canPrepareReview(current,snapshot)){
            app.add(summary,app.text("Fresh QA install only: load a sample completed Mumbai district to try Hyderabad now. Existing saves are not overwritten.",13,app.MUTED,false),7);
            app.button(summary,BuildConfig.OWNER_HYDERABAD_REVIEW_BUILD?"Unlock Hyderabad preview":"Prepare fresh Hyderabad test",this::prepareReview);
        }
        Music.activeCity(current.active);
        CityTravelState.Summary totals=current.summary();
        if(CONNECTED){
            CityTravelState.Account m=current.account(CityTravelState.City.MUMBAI),h=current.account(CityTravelState.City.HYDERABAD);
            totals=new CityTravelState.Summary(m.netWorth()+h.netWorth(),m.businesses+h.businesses,m.prestige+h.prestige,m.luxuries+h.luxuries);
        }
        app.add(summary,app.gameText("Combined net worth  "+money(totals.combinedNetWorth),18,app.GOLD,true),5);
        app.add(summary,app.text(totals.businesses+" / "+(CONNECTED?34:CityTravelState.ALL_SHOPS)+" sample businesses · "+totals.prestige+" Prestige · "+totals.luxuries+" luxuries",13,app.MUTED,false),8);
        app.add(summary,app.text("Unused test boosters: "+current.unusedBoosters,13,app.MUTED,true),7);
        if(!CONNECTED&&old.account(CityTravelState.City.MUMBAI).businesses==0)
            app.button(summary,"Load Mumbai Prestige test fixture",this::seedMumbai);
        if(current.unusedBoosters>0&&current.account(current.active).boostLeft()==0)
            app.button(summary,"Start a test booster in "+label(current.active),()->apply(CityTravelState.activateBooster(store,System.currentTimeMillis())));
        for(CityTravelState.City city:CityTravelState.City.values()){
            if(BuildConfig.OWNER_HYDERABAD_REVIEW_BUILD&&laterCity(city))continue;
            addCity(current,city);
        }
    }

    private void addCity(CityTravelState state,CityTravelState.City city){
        boolean active=state.active==city;
        CityTravelState.Account a=state.account(city);
        LinearLayout row=app.card();
        app.add(row,app.gameText(label(city)+(active?" · Active":""),17,app.WHITE,true),5);
        if(CONNECTED&&laterCity(city)){
            app.add(row,app.text("Not included in this Hyderabad test",13,app.MUTED,false),0);
        }else if(!state.available(city)){
            app.add(row,app.text("Locked until all 17 businesses in "+LABELS[city.ordinal()-1]+" reach Prestige.",13,app.MUTED,false),0);
        }else{
            app.add(row,app.text("Net worth "+money(a.netWorth())+" · "+a.prestige+" / 17 Prestige",13,app.MUTED,false),5);
            String boost=a.boostLeft()>0?" · "+time(a.boostLeft())+" booster left":"";
            app.add(row,app.text("City clock "+time(a.activeMillis)+(active?" · running":" · paused")+boost,13,app.MUTED,false),7);
            if(!active)app.button(row,"Visit "+label(city)+" · Free",()->travel(city));
            else if(city!=CityTravelState.City.MUMBAI)app.button(row,"Open "+label(city)+" district",()->{app.regionalPlot=0;app.regionalPortfolioCategory=-1;app.openEmpire(19);});
            else if(CONNECTED)app.button(row,"Open Mumbai expansion",()->app.openEmpire(13));
        }
        app.add(app.content,row,8);
    }

    static long mumbaiTime(MainActivity app,long wall){
        if(!CONNECTED&&!BuildConfig.MUMBAI_PHASE2_BUILD)return wall;
        String persisted=new CityTravelFileStore(app.getFilesDir(),true).read();
        if(persisted==null)return wall;
        CityTravelState state=CityTravelState.decode(persisted);
        if(state==null)return wall;
        if(CONNECTED&&state.active!=CityTravelState.City.MUMBAI)return -1;
        if(!ENABLED){
            long adjusted=wall;
            for(CityTravelState.City other:CityTravelState.City.values()){
                if(other==CityTravelState.City.MUMBAI)continue;
                long elapsed=state.account(other).activeMillis;
                if(elapsed>adjusted)return -1;
                adjusted-=elapsed;
            }
            return adjusted;
        }
        return state.virtualWall(CityTravelState.City.MUMBAI,wall);
    }
    private CityTravelState syncMumbai(long now){
        return MumbaiTravelProgress.sync(store,MumbaiDistrictScreen.committedProgress(app),now);
    }
    static boolean laterCity(CityTravelState.City city){
        return city==CityTravelState.City.BENGALURU||city==CityTravelState.City.DELHI;
    }
    private void travel(CityTravelState.City city){
        if(CONNECTED&&laterCity(city))return;
        long now=System.currentTimeMillis();
        if(CONNECTED){
            CityTravelState state=syncMumbai(now);
            if(state==null){app.toast("Mumbai progress could not be verified.");return;}
            if(state.active==CityTravelState.City.MUMBAI&&city!=state.active
                    &&(!app.settleMumbaiForTravel(now)||syncMumbai(now)==null)){
                app.toast("Mumbai could not be saved. You stayed in Mumbai.");return;
            }
        }
        apply(CityTravelState.travel(store,city,now));
    }
    private boolean canPrepareReview(CityTravelState state,CityTravelFileStore.Snapshot snapshot){
        return CONNECTED&&state.active==CityTravelState.City.MUMBAI
                &&state.account(state.active).businesses==0&&snapshot!=null&&snapshot.regions.isEmpty()
                &&MumbaiDistrictScreen.canPrepareFreshHyderabadReview(app);
    }
    private void prepareReview(){
        CityTravelFileStore.Snapshot snapshot=store.snapshot();
        if(snapshot==null||!canPrepareReview(snapshot.state,snapshot)
                ||!MumbaiDistrictScreen.prepareFreshHyderabadReview(app,System.currentTimeMillis())){
            app.toast("This fixture is only available on a fresh test install. Nothing was replaced.");
        }
        app.openEmpire(18);
    }
    private void seedMumbai(){
        if(CONNECTED)return;
        String before=store.read();CityTravelState old=CityTravelState.decode(before);
        if(old==null||old.active!=CityTravelState.City.MUMBAI||old.account(old.active).businesses!=0)return;
        CityTravelState next=old.tick(System.currentTimeMillis()).withActiveAccount(1_000_000,400_000,250_000,17,17,0).withUnusedBoosters(2);
        if(!store.replaceIfUnchanged(before,next.encode()))app.toast("The test fixture wasn't saved.");
        app.openEmpire(18);
    }
    private void apply(CityTravelState.Action action){
        if(action.result!=CityTravelState.Result.APPLIED)app.toast("No city or booster change was saved.");
        app.openEmpire(18);
    }
    private String label(CityTravelState.City city){return LABELS[city.ordinal()];}
    private String money(long p){return app.money(p/100d);}
    private static String time(long ms){
        long seconds=ms/1000;
        return seconds>=3600?(seconds/3600)+"h "+((seconds%3600)/60)+"m":(seconds/60)+"m "+(seconds%60)+"s";
    }
}
