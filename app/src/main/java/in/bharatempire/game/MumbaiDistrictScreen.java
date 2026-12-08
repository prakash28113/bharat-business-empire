package in.bharatempire.game;

import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.RectF;
import java.util.Arrays;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Playable QA expansion district. This is not the 19-plot city layer. */
final class MumbaiDistrictScreen {
    private final MainActivity app;
    private final MumbaiCatalogue.Entry[] entries=MumbaiCatalogue.entries();
    private MumbaiDistrict district;
    private boolean loaded;
    private String loadedRecord;
    private int active, assetCategory;
    private long storedAt;
    private TextView headline;
    private int previousLevel,previousTarget;
    private Object pendingAwayReward;
    MumbaiDistrictScreen(MainActivity app){this.app=app;}
    private static SharedPreferences districtPrefs(MainActivity app){return app.getSharedPreferences("mumbai_phase2_preview",0);}
    private SharedPreferences prefs(){return districtPrefs(app);}
    static String committedProgress(MainActivity app){return districtPrefs(app).getString(MumbaiDistrict.RECORD,null);}
    /** Apply an intact backup to an empty district only. Never replace a newer/live sidecar at launch. */
    static boolean recoverEmptyDistrict(MainActivity app,String record){
        if(MumbaiDistrict.read(record)==null)return false;
        SharedPreferences store=districtPrefs(app);
        if(store.contains(MumbaiDistrict.RECORD)||store.contains(MumbaiVadaPav.ID))return true;
        return store.edit().putString(MumbaiDistrict.RECORD,record).commit();
    }
    static boolean applySelectedCheckpoint(MainActivity app,String record){
        if(MumbaiDistrict.read(record)==null)return false;
        SharedPreferences prefs=districtPrefs(app);
        String previous=prefs.getString(MumbaiDistrict.RECORD,null);
        if(record.equals(previous))return true;
        SharedPreferences.Editor edit=prefs.edit().putString(MumbaiDistrict.RECORD,record);
        if(previous!=null)edit.putString("mumbai:district:before-restore",previous);
        return edit.commit();
    }
    static boolean keepViewedCheckpoint(MainActivity app,String record,boolean providerConflict){
        if(record==null)return true;
        if(MumbaiDistrict.read(record)==null)return false;
        String slot=providerConflict?"mumbai:district:before-provider-choice":"mumbai:district:before-phone-upload";
        return districtPrefs(app).edit().putString(slot,record).commit();
    }
    static boolean canPrepareFreshHyderabadReview(MainActivity app){
        if(!CityTravelPreview.CONNECTED)return false;
        SharedPreferences save=districtPrefs(app);
        return !save.contains(MumbaiVadaPav.ID)
                &&MumbaiDistrict.isUnplayedReviewSave(save.getString(MumbaiDistrict.RECORD,null));
    }
    static boolean prepareFreshHyderabadReview(MainActivity app,long now){
        if(!canPrepareFreshHyderabadReview(app))return false;
        return districtPrefs(app).edit().putString(MumbaiDistrict.RECORD,
                MumbaiDistrict.freshHyderabadReview(now).serialize()).commit();
    }
    private void load(){
        // Travel can replace a pristine auto-checkpoint. Never keep that stale cache.
        String saved=prefs().getString(MumbaiDistrict.RECORD,null);
        if(loaded&&java.util.Objects.equals(saved,loadedRecord))return;
        loaded=true;loadedRecord=saved;
        if(saved!=null)district=MumbaiDistrict.read(saved);
        else{
            MumbaiVadaPav old=MumbaiVadaPav.read(prefs().getString(MumbaiVadaPav.ID,""));
            if(old!=null)district=MumbaiDistrict.fromPilot(old);
        }
    }
    private boolean store(long now){
        if(district==null)return false;
        if(!java.util.Objects.equals(prefs().getString(MumbaiDistrict.RECORD,null),loadedRecord)){
            load();return false;
        }
        String next=district.serialize();
        boolean ok=prefs().edit().putString(MumbaiDistrict.RECORD,next).commit();
        if(ok){storedAt=now;loadedRecord=next;}
        return ok;
    }
    private long districtNow(long wall){return CityTravelPreview.mumbaiTime(app,wall);}
    private long districtNow(){return districtNow(System.currentTimeMillis());}
    void resume(long wall){
        long now=districtNow(wall);
        if(now<0)return;
        load();if(district!=null&&settleDistrict(now,wall,true,false)&&storedAt!=wall)store(wall);
    }
    void pause(long wall){
        long now=districtNow(wall);
        if(district!=null&&now>=0&&settleDistrict(now,wall,false,viewingDistrict())&&storedAt!=wall)store(wall);
    }
    boolean settleForDeparture(long wall){
        long now=districtNow(wall);
        if(now<0)return false;
        load();
        if(district==null)return false;
        String original=district.serialize(), expected=loadedRecord;
        district.advance(now,false,app.selectedTab==4&&app.empireView>=13&&app.empireView<=17);
        if(store(wall))return true;
        rollback(original,expected);
        return false;
    }
    // A failed write can be either I/O or an external replacement. Never
    // attach stale in-memory progress to the newly loaded record on conflict.
    private void rollback(String before,String expected){
        if(java.util.Objects.equals(prefs().getString(MumbaiDistrict.RECORD,null),expected))
            district=MumbaiDistrict.read(before);
        else load();
    }
    private boolean viewingDistrict(){return app.selectedTab==4&&app.empireView>=13&&app.empireView<=17;}
    private boolean settleDistrict(long now,long wall,boolean offline,boolean marketActive){
        if(district==null)return false;
        long spent=district.spent;
        String before=district.hasSalariedManagers()?district.serialize():null, expected=loadedRecord;
        district.advance(now,offline,marketActive);
        if(district.spent==spent||store(wall))return true;
        rollback(before,expected);return false;
    }
    private Board activeBoard;
    private static boolean suppliesOut(MumbaiDistrict.Shop s,long now){
        return s.level>0&&s.target==0&&!s.closed&&!s.licenseHold&&!s.taxSuspended(now)&&s.stock<=0;
    }
    void tick(long wall){
        if(district==null)return;
        long now=districtNow(wall);
        if(now<0)return;
        if(!settleDistrict(now,wall,false,viewingDistrict()))return;
        if(wall-storedAt>=15_000)store(wall);
        if(app.selectedTab==4&&app.empireView==13&&activeBoard!=null)activeBoard.refreshWarnings(now);
        if(app.selectedTab==4&&app.empireView==14&&headline!=null){
            MumbaiDistrict.Shop s=district.shops[active];
            if(s.level!=previousLevel||s.target!=previousTarget)app.showTab(4);
            else headline.setText(status(active,now));
        }
    }
    private String money(long paise){return app.money(paise/100d);}
    private String status(int i,long now){
        MumbaiDistrict.Shop s=district.shops[i];
        if(s.target>0)return (s.level==0?"Building":"Upgrading to level "+s.target)+" · "+BusinessStatus.remainingTime(s.due-now);
        if(s.level==0)return district.eligible(i)?s.licence?"Ready to build":"License required":"Requires "+entries[i-1].title+" level "+MumbaiDistrictData.ROWS[i].gate;
        if(s.closed)return "Closed · no sales";
        if(s.licenseHold)return "License hold · no sales";
        if(s.taxSuspended(now))return "Tax overdue · no sales";
        if(s.stock<=0)return "Out of supplies · no sales";
        return "Open · "+money(district.rate(i))+" per minute";
    }
    private boolean invalid(){
        if(districtNow()<0){
            app.add(app.content,app.text("Return to Mumbai to manage this district.",14,app.MUTED,false),8);
            app.button(app.content,"Open city travel",()->app.openEmpire(18));
            return true;
        }
        load();
        if(district!=null)return false;
        app.add(app.content,app.text("QA district data is not recognized. Nothing was overwritten.",14,app.MUTED,false),12);return true;
    }
    void map(){
        app.add(app.content,app.backTitle("Mumbai Expansion","Back to Menu"),10);
        if(invalid())return;
        LinearLayout info=app.card();
        app.add(info,app.gameText("17 reserved business plots",19,app.WHITE,true),8);
        app.add(info,app.text("QA district. Tap a painted plot or choose from the list. The original city stays unchanged.",13,app.MUTED,false),8);
        app.add(info,app.gameText("QA wallet: "+money(district.wallet()),18,app.GOLD,true),7);
        app.add(info,app.text("District net worth: "+money(district.worth()),13,app.MUTED,false),6);
        app.add(info,app.text("Funding "+money(district.funds)+" • Sales "+money(district.earned)+" • Spent "+money(district.spent),13,app.MUTED,false),8);
        long awayBonus=district.availableAwayBonus();
        if(awayBonus>0){
            app.add(info,app.text("30% of stocked offline sales is already in the wallet.",13,app.MUTED,false),6);
            if(Ads.TEST_MODE&&pendingAwayReward==null)
                app.button(info,"Optional reward test · "+money(awayBonus),()->claimAwayTestReward(awayBonus));
        }
        app.button(info,"District accounts (QA)",()->app.openEmpire(15));
        app.button(info,"Missions and construction credits",()->app.openEmpire(17));
        app.button(info,"Add sandbox test funds",()->change(7,0));
        app.add(app.content,info,10);
        activeBoard=new Board();app.add(app.content,activeBoard,10);
        long now=districtNow();
        for(int i=0;i<entries.length;i++){
            final int n=i;
            MumbaiDistrict.Shop s=district.shops[i];
            LinearLayout tile=app.card();tile.setMinimumHeight(app.dp(58));
            String t=entries[i].title;
            app.add(tile,app.gameText((i+1)+". "+t,15,app.WHITE,true),3);
            TextView detail=app.text((s.level>0?"Level "+s.level+" · ":"")+status(i,now),12,app.MUTED,false);
            app.add(tile,detail,0);
            activeBoard.warningTile[i]=tile;activeBoard.warningText[i]=detail;
            tile.setContentDescription(t+". Open expansion plot."+(suppliesOut(s,now)?" Out of supplies.":""));
            tile.setFocusable(true);tile.setOnClickListener(v->open(n));
            app.add(app.content,tile,7);
        }
        activeBoard.refreshWarnings(now);
    }
    private void open(int i){active=i;app.openEmpire(14);}
    void detail(){
        app.add(app.content,app.backTitle(entries[active].title,"Back to Menu"),10);
        app.button(app.content,"Back to expansion map",()->app.openEmpire(13));
        if(invalid())return;
        int i=active;MumbaiDistrict.Shop s=district.shops[i];
        previousLevel=s.level;previousTarget=s.target;
        LinearLayout c=app.card();
        app.add(c,app.gameText("Expansion plot "+(i+1),17,app.GOLD,true),5);
        if(MumbaiDistrictArt.resource(app,i,1)!=0)app.add(c,new MumbaiVadaScreen.PlotArt(app,s.art(),s.target!=0,i,entries[i].title),8);
        else app.add(c,app.text(entries[i].sector+" · Level "+s.level+" of 10 · building art pending",13,app.MUTED,false),8);
        headline=app.gameText(status(i,districtNow()),15,app.WHITE,true);app.add(c,headline,8);
        app.add(c,app.text("QA wallet: "+money(district.wallet())+"    Stock: "+BusinessStatus.remainingTime(s.stock),13,app.MUTED,false),8);
        if(s.level==10)app.add(c,app.gameText("Prestige ★",18,app.GOLD,true),8);
        if(!s.licence&&district.eligible(i))
            app.button(c,i==0?"Approve starter license":"Buy license · "+money(district.licence(i)),()->change(0,0));
        if(s.licence&&s.target==0&&s.level<10)
            app.button(c,(s.level==0?"Build":"Upgrade to level "+(s.level+1))+" · "+money(district.quote(i)),()->change(1,0));
        if(s.target!=0){
            if(district.missions.credits>0)app.button(c,"Use construction credit · "+district.missions.credits+" available",()->change(19,0));
            app.button(c,"Finish timer (QA only)",()->change(6,0));
        }
        if(s.level>0){
            app.button(c,"Refill supplies · "+money(district.restockQuote(i)),()->change(2,0));
            long salary=MumbaiManagedRefills.dailySalary(district.restockQuote(i));
            app.add(c,app.text(s.salariedManager?"Manager refills automatically when the district wallet can pay."
                    :"Hire a manager to refill automatically. Supplies cost extra and are paid from this district’s wallet.",
                    13,app.MUTED,false),7);
            app.button(c,s.salariedManager?"Pause manager":"Hire manager · "+money(salary)+" / day",()->change(22,0));
            app.button(c,s.closed?"Reopen":"Close temporarily",()->change(3,0));
            app.button(c,s.licenseHold?"Clear license hold (QA)":"Simulate license hold (QA)",()->change(10,0));
            if(s.tax>0){app.add(c,app.text("Sample tax bill: "+money(s.tax)+(s.taxSuspended(districtNow())?" · overdue":" · within grace"),13,app.MUTED,false),5);app.button(c,"Pay sample tax bill",()->change(12,0));}
            else app.button(c,"Issue sample tax bill (QA)",()->change(11,0));
            app.add(c,app.gameText("Staff · "+s.count()+" / "+district.capacity(i),15,app.WHITE,true),6);
            if(district.bulkStaffQuote(i,false)>0)app.button(c,"Hire all · "+money(district.bulkStaffQuote(i,false)),()->change(16,0));
            if(district.bulkStaffQuote(i,true)>0)app.button(c,"Train all · "+money(district.bulkStaffQuote(i,true)),()->change(17,0));
            for(int j=0;j<district.capacity(i);j++){
                final int role=j;int l=s.staff[j];
                if(l<10)app.button(c,(l==0?"Hire ":"Train ") + role(i,j)+(l>0?" Lv "+(l+1):"")+" · "+money(district.staffQuote(i,j)),()->change(4,role));
                else app.add(c,app.text(role(i,j)+" · Level 10",13,app.MUTED,false),5);
                if(l>0)app.button(c,"Dismiss "+role(i,j),()->app.confirm("Dismiss "+role(i,role)+"?","This QA action has no refund.",()->change(18,role)));
            }
        }
        app.add(app.content,c,10);
    }
    void accounts(){
        app.add(app.content,app.backTitle("District accounts (QA)","Back to Menu"),10);
        app.button(app.content,"Back to expansion map",()->app.openEmpire(13));
        if(invalid())return;
        LinearLayout c=app.card();
        app.add(c,app.gameText("Wallet: "+money(district.wallet()),18,app.GOLD,true),6);
        app.add(c,app.text("Funding "+money(district.funds)+" • Sales "+money(district.earned)+" • Loan principal "+money(district.borrowed)+" • Spent "+money(district.spent),13,app.MUTED,false),10);
        app.add(c,app.gameText("Loan obligations: "+money(district.debt()),16,app.WHITE,true),7);
        app.add(c,app.text("Asset sale credits "+money(district.investments.proceeds)+" • Rent "+money(district.investments.rent)+" • Test mission rewards "+money(district.missions.rewards)+" • Tax owed "+money(district.taxDebt()),13,app.MUTED,false),9);
        app.add(c,app.gameText("Net worth: "+money(district.worth()),17,app.GOLD,true),8);
        app.button(c,"Open Investments",()->app.openEmpire(16));
        app.add(c,app.text("Test terms only: borrow "+money(MumbaiDistrict.TEST_LOAN)+", repay "+money(MumbaiDistrict.TEST_LOAN_DUE)+". Maximum three simultaneous test loans.",13,app.MUTED,false),10);
        app.button(c,"Take sample loan (QA)",()->change(8,0));
        for(int n=0;n<district.loans.length;n++)if(district.loans[n]>0){final int loan=n;app.button(c,"Repay loan "+(n+1)+" · "+money(district.loans[n]),()->change(9,loan));}
        app.add(app.content,c,12);
    }
    void investments(){
        app.add(app.content,app.backTitle("District investments (QA)","Back to Menu"),10);
        app.button(app.content,"Back to accounts",()->app.openEmpire(15));
        if(invalid())return;
        String[] categories={"Stocks","Crypto","Properties","Luxuries"};
        LinearLayout summary=app.card();
        app.add(summary,app.gameText("Wallet: "+money(district.wallet()),18,app.GOLD,true),5);
        app.add(summary,app.text("District net worth: "+money(district.worth())+" • Fictional QA prices only.",13,app.MUTED,false),8);
        for(int n=0;n<categories.length;n++){final int j=n;app.button(summary,categories[n],()->{assetCategory=j;app.showTab(4);});}
        app.add(app.content,summary,10);
        MumbaiDistrictInvestments x=district.investments;
        int start=x.range(assetCategory),end=x.range(assetCategory+1);
        for(int i=start;i<end;i++){
            final int j=i;
            final long buyQuote=x.price(i),sellQuote=x.sellQuote(i);
            LinearLayout c=app.card();
            app.add(c,app.gameText(MumbaiDistrictInvestments.NAMES[i],17,app.WHITE,true),5);
            app.add(c,app.text("Quote "+money(x.price(i))+" · Owned "+x.held[i],13,app.MUTED,false),6);
            if(i>=MumbaiDistrictInvestments.PROPERTY&&i<MumbaiDistrictInvestments.LUXURY)
                app.add(c,app.text("Amenity level "+x.amenity[i-MumbaiDistrictInvestments.PROPERTY]+" • district rent "+money(x.rentRate())+"/min",12,app.MUTED,false),6);
            if(i>=MumbaiDistrictInvestments.LUXURY&&!district.allPrestige())app.add(c,app.text("All 17 businesses must reach Prestige.",13,app.MUTED,false),7);
            else if(i<MumbaiDistrictInvestments.PROPERTY||x.held[i]==0)app.button(c,"Buy "+MumbaiDistrictInvestments.NAMES[i],()->trade(13,j,buyQuote));
            if(i<MumbaiDistrictInvestments.LUXURY&&x.held[i]>0){
                app.button(c,"Sell "+MumbaiDistrictInvestments.NAMES[i],()->trade(14,j,sellQuote));
                if(i>=MumbaiDistrictInvestments.PROPERTY&&x.amenity[i-MumbaiDistrictInvestments.PROPERTY]<3)
                    app.button(c,"Improve amenities · "+money(x.amenityCost(i)),()->change(15,j));
            }
            app.add(app.content,c,8);
        }
    }
    void missions(){
        app.add(app.content,app.backTitle("District missions (QA)","Back to Menu"),10);
        app.button(app.content,"Back to expansion map",()->app.openEmpire(13));
        if(invalid())return;
        LinearLayout c=app.card();
        app.add(c,app.gameText("Construction credits: "+district.missions.credits,18,app.GOLD,true),6);
        app.add(c,app.text("Earn credits through goals and use them on construction timers. Optional test rewards are not required.",13,app.MUTED,false),9);
        for(int i=0;i<MumbaiDistrictMissions.NAMES.length;i++){
            final int goal=i;String title=MumbaiDistrictMissions.NAMES[i];
            if(district.missions.ready(district,i))app.button(c,"Claim: "+title,()->change(20,goal));
            else app.add(c,app.text(title+((district.missions.claimed&(1<<i))!=0?" ✓":" · In progress"),13,app.MUTED,false),8);
        }
        if(district.missions.lastAdDay<districtNow()/86_400_000L)
            app.button(c,"Optional reward test (+1 credit)",this::optionalTestReward);
        else app.add(c,app.text("Optional test reward already claimed today.",13,app.MUTED,false),8);
        app.add(app.content,c,10);
    }
    private void optionalTestReward(){
        if(!BuildConfig.MUMBAI_PHASE2_BUILD||!Ads.TEST_MODE||district==null)return;
        Ads.show(app,new Ads.Reward(){
            public void granted(){change(21,0);}
            public void unavailable(){app.toast("Optional reward unavailable. No changes made.");}
        });
    }
    private void claimAwayTestReward(long amount){
        if(!BuildConfig.MUMBAI_PHASE2_BUILD||!Ads.TEST_MODE||pendingAwayReward!=null||district==null)return;
        // Sanity-check the displayed quote and bind the reward callback to this district history.
        if(amount<=0||amount!=district.availableAwayBonus()){app.showTab(4);return;}
        final String eligibleRecord=loadedRecord;
        final Object ticket=new Object();
        pendingAwayReward=ticket;
        Ads.show(app,new Ads.Reward(){
            public void granted(){
                if(pendingAwayReward!=ticket)return;
                pendingAwayReward=null;
                if(!java.util.Objects.equals(prefs().getString(MumbaiDistrict.RECORD,null),loadedRecord)
                        ||!java.util.Objects.equals(eligibleRecord,loadedRecord)){
                    load();app.toast("District progress changed. Review the bonus again.");return;
                }
                long now=System.currentTimeMillis();
                if(district==null||districtNow(now)<0)return;
                String original=district.serialize(), expected=loadedRecord;
                if(!district.claimAwayBonus(amount)){app.toast("This reward is no longer available.");return;}
                if(!store(now)){rollback(original,expected);app.toast("The bonus was not saved. You can try again.");return;}
                if(app.selectedTab==4&&app.empireView==13)app.showTab(4);
            }
            public void unavailable(){
                if(pendingAwayReward!=ticket)return;
                pendingAwayReward=null;
                app.toast("Optional reward unavailable. No changes made.");
            }
        });
    }
    private String role(int i,int j){
        String sector=entries[i].sector;
        if(j==0){
            if("Food".equals(sector))return "Food specialist";
            if("Logistics".equals(sector))return "Dispatch lead";
            if("Finance".equals(sector))return "Accounts specialist";
            if("Manufacturing".equals(sector))return "Machine specialist";
            if("Media".equals(sector))return "Production lead";
            return "Service specialist";
        }
        return new String[]{"","Service assistant","Stock assistant","Floor supervisor"}[j];
    }
    private void trade(int action,int arg,long quoted){
        if(district==null)return;
        long wall=System.currentTimeMillis(), now=districtNow(wall);
        if(now<0||!settleDistrict(now,wall,false,true)){app.toast("The district change could not be saved.");return;}
        if((action==13?district.investments.price(arg):district.investments.sellQuote(arg))!=quoted){
            app.toast("The quote changed. Review the new amount.");app.showTab(4);return;
        }
        change(action,arg);
    }
    private void change(int action,int arg){
        if(district==null)return;
        long wall=System.currentTimeMillis();
        long now=districtNow(wall);
        if(now<0){app.toast("Return to Mumbai to change this district.");return;}
        if(action!=13&&action!=14&&!settleDistrict(now,wall,false,viewingDistrict())){
            app.toast("The manager’s supplies could not be saved. No changes made.");return;
        }
        String before=district.serialize(), expected=loadedRecord;
        boolean changed;
        switch(action){
            case 0:changed=district.license(active);break;
            case 1:changed=district.buy(active,now);break;
            case 2:changed=district.supplies(active);break;
            case 3:changed=district.close(active);break;
            case 4:changed=district.staff(active,arg);break;
            case 6:changed=district.completeQaTimer(active,now);break;
            case 7:changed=district.topUp();break;
            case 8:changed=district.borrow();break;
            case 9:changed=district.repay(arg);break;
            case 10:changed=district.licenceHold(active);break;
            case 11:changed=district.sampleBill(active,now);break;
            case 12:changed=district.payBill(active);break;
            case 13:changed=district.investments.buy(district,arg);break;
            case 14:changed=district.investments.sell(district,arg);break;
            case 15:changed=district.investments.improve(district,arg);break;
            case 16:changed=district.bulkStaff(active,false);break;
            case 17:changed=district.bulkStaff(active,true);break;
            case 18:changed=district.dismissStaff(active,arg);break;
            case 19:changed=district.missions.useCredit(district,active,now);break;
            case 20:changed=district.missions.claim(district,arg);break;
            case 21:changed=district.missions.optionalTestReward(now/86_400_000L);break;
            case 22:changed=district.setSalariedManager(active,!district.shops[active].salariedManager);break;
            default:changed=false;
        }
        if(!changed){app.toast("Not available or not enough QA funds.");return;}
        if(!store(wall)){rollback(before,expected);app.toast("The district change could not be saved.");return;}
        app.showTab(4);
    }

    private final class Board extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        final RectF rect=new RectF();
        final Bitmap plate;
        final Bitmap[] buildings=new Bitmap[MumbaiDistrict.SIZE];
        final MumbaiSpriteRenderer[] painters=new MumbaiSpriteRenderer[MumbaiDistrict.SIZE];
        final Integer[] z=new Integer[MumbaiDistrict.SIZE];
        final LinearLayout[] warningTile=new LinearLayout[MumbaiDistrict.SIZE];
        final TextView[] warningText=new TextView[MumbaiDistrict.SIZE];
        final SupplyWarningBadge supplyBadge=new SupplyWarningBadge();
        int warningMask=-1;
        void refreshWarnings(long now){
            int mask=0;
            for(int i=0;i<warningTile.length;i++)if(suppliesOut(district.shops[i],now))mask|=1<<i;
            if(mask==warningMask)return;
            int change=mask^warningMask;warningMask=mask;
            for(int i=0;i<warningTile.length;i++)if((change&(1<<i))!=0&&warningTile[i]!=null){
                MumbaiDistrict.Shop shop=district.shops[i];
                warningTile[i].setContentDescription(entries[i].title+". Open expansion plot."
                    +((mask&(1<<i))!=0?" Out of supplies.":""));
                warningText[i].setText((shop.level>0?"Level "+shop.level+" · ":"")+status(i,now));
            }
            invalidate();
        }

        Board(){
            super(app);setContentDescription("Painted Mumbai expansion map. Seventeen selectable business plots. Accessible list follows.");
            int res=app.getResources().getIdentifier("mumbai_district_overview","drawable",app.getPackageName());
            if(res==0)res=R.drawable.city_map_mumbai;
            BitmapFactory.Options opt=new BitmapFactory.Options();opt.inSampleSize=2;
            plate=BitmapFactory.decodeResource(app.getResources(),res,opt);
            for(int i=0;i<z.length;i++){
                z[i]=i;int stage=district.shops[i].art(),sprite=MumbaiDistrictArt.resource(app,i,stage);
                if(sprite!=0){buildings[i]=BitmapFactory.decodeResource(app.getResources(),sprite,opt);painters[i]=new MumbaiSpriteRenderer(MumbaiSpriteProjection.of(i,stage));}
            }
            Arrays.sort(z,(a,b)->Float.compare(MumbaiDistrictLayout.y(a),MumbaiDistrictLayout.y(b)));
        }
        @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);setMeasuredDimension(width,width*MumbaiDistrictLayout.HEIGHT/MumbaiDistrictLayout.WIDTH);}
        @Override protected void onDraw(Canvas c){
            c.save();float s=getWidth()/(float)MumbaiDistrictLayout.WIDTH;c.scale(s,s);
            rect.set(0,0,MumbaiDistrictLayout.WIDTH,MumbaiDistrictLayout.HEIGHT);
            if(plate!=null)c.drawBitmap(plate,null,rect,paint);
            for(int i:z)if(buildings[i]!=null){
                float x=MumbaiDistrictLayout.x(i)-MumbaiSpriteProjection.PIN_X*MumbaiDistrictLayout.SIZE;
                float y=MumbaiDistrictLayout.y(i)-MumbaiSpriteProjection.PIN_Y*MumbaiDistrictLayout.SIZE;
                rect.set(x,y,x+MumbaiSpriteProjection.WIDTH*MumbaiDistrictLayout.SIZE,y+MumbaiSpriteProjection.HEIGHT*MumbaiDistrictLayout.SIZE);
                paint.setColor(0xffffffff);
                painters[i].draw(c,buildings[i],rect,paint);
            }
            paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);paint.setTextSize(45);
            for(int i:z){
                MumbaiDistrict.Shop shop=district.shops[i];
                float x=MumbaiDistrictLayout.x(i),y=MumbaiDistrictLayout.y(i)+(buildings[i]!=null?100:0);
                paint.setColor(shop.target>0?0xff85511f:0xee3b3228);
                c.drawRoundRect(x-42,y-33,x+42,y+33,18,18,paint);paint.setColor(0xffffffff);c.drawText(""+(i+1),x,y+16,paint);
                if(warningMask>0&&(warningMask&(1<<i))!=0)supplyBadge.draw(c,x+58,y-17,app.dp(8)/s);
            }
            c.restore();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN)return true;
            if(e.getActionMasked()!=MotionEvent.ACTION_UP)return super.onTouchEvent(e);
            float unit=getWidth()/(float)MumbaiDistrictLayout.WIDTH;float x=e.getX()/unit,y=e.getY()/unit;
            int i=MumbaiDistrictLayout.hit(x,y);
            if(i<0)for(int k=z.length-1;k>=0;k--){
                int slot=z[k];if(buildings[slot]==null)continue;
                float left=MumbaiDistrictLayout.x(slot)-MumbaiSpriteProjection.PIN_X*MumbaiDistrictLayout.SIZE;
                float top=MumbaiDistrictLayout.y(slot)-MumbaiSpriteProjection.PIN_Y*MumbaiDistrictLayout.SIZE;
                if(x>=left&&x<=left+MumbaiSpriteProjection.WIDTH*MumbaiDistrictLayout.SIZE&&y>=top&&y<=top+MumbaiSpriteProjection.HEIGHT*MumbaiDistrictLayout.SIZE){i=slot;break;}
            }
            if(i>=0){performClick();open(i);}return true;
        }
        @Override public boolean performClick(){return super.performClick();}
    }
}
