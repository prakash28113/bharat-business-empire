package in.bharatempire.game;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Regional QA boards; the Hyderabad art pilot keeps the same sandbox plots and save contract. */
final class RegionalDistrictPreview {
    private final MainActivity app;
    private final CityTravelFileStore store;
    private final int selected;
    RegionalDistrictPreview(MainActivity app,int selected){
        this.app=app;this.selected=Math.max(0,Math.min(RegionalPlotGeometry.COUNT-1,selected));
        store=new CityTravelFileStore(app.getFilesDir(),CityTravelPreview.CONNECTED);
    }
    private void munna(){
        CityTravelFileStore.Snapshot snap=store.snapshot();
        if(snap==null||snap.state.active!=CityTravelState.City.HYDERABAD)return;
        RegionalDistrict current=snap.regions.get(snap.state.active);
        long active=snap.state.tick(System.currentTimeMillis()).account(snap.state.active).activeMillis;
        if(current==null)current=new RegionalDistrict(snap.state.active,active);
        else current.advance(active);
        HyderabadMunna.Tip tip=HyderabadMunna.choose(current,selected);
        int saved=app.playerPrefs().getInt("hyderabad_tip_language",0);
        int choice=saved>=0&&saved<HyderabadMunna.LANGUAGES.length?saved:0;
        new android.app.AlertDialog.Builder(app).setTitle("Munna · Language")
                .setSingleChoiceItems(HyderabadMunna.LANGUAGES,choice,(dialog,language)->{
                    app.playerPrefs().edit().putInt("hyderabad_tip_language",language).apply();
                    dialog.dismiss();showTip(tip,language);
                }).setPositiveButton("Show tip",(dialog,which)->showTip(tip,choice))
                .setNegativeButton("Close",null).show();
    }
    private void showTip(HyderabadMunna.Tip tip,int language){
        new android.app.AlertDialog.Builder(app).setTitle("Munna")
                .setMessage(HyderabadMunna.text(tip,language)).setPositiveButton("OK",null).show();
    }
    private String money(long v){return app.money(v/100.0);}
    private static String name(CityTravelState.City c){
        switch(c){case HYDERABAD:return "Hyderabad";case BENGALURU:return "Bengaluru";case DELHI:return "Delhi";default:return "Mumbai";}
    }
    void show(){
        CityTravelFileStore.Snapshot snap=store.snapshot();
        if(snap==null||snap.state.active==CityTravelState.City.MUMBAI){app.button(app.content,"Back to travel lab",()->app.openEmpire(18));return;}
        CityTravelState live=snap.state.tick(System.currentTimeMillis());
        if(CityTravelPreview.CONNECTED&&CityTravelPreview.laterCity(live.active)){
            app.add(app.content,app.text("This district is not included in the Hyderabad test.",14,app.MUTED,true),8);
            app.button(app.content,"Back to travel lab",()->app.openEmpire(18));return;
        }
        RegionalDistrict d=snap.regions.get(live.active);
        if(d==null)d=new RegionalDistrict(live.active,live.account(live.active).activeMillis);
        d.advance(live.account(live.active).activeMillis);
        if(d.hasLocalServices()&&app.regionalPortfolioCategory==4){debts(d);return;}
        if(d.hasLocalServices()&&app.regionalPortfolioCategory>=0){portfolio(d);return;}
        app.add(app.content,app.backTitle(name(live.active)+" district","Back to travel lab",true),8);
        app.add(app.content,app.text(live.active==CityTravelState.City.HYDERABAD
            ?"QA only · Hyderabad neighborhood and business stages · provisional prices"
            :"QA only · schematic plots · provisional prices",13,app.MUTED,true),7);
        final HyderabadMetroPreview cyber=cyberPreview(d);
        if(cyber!=null)app.add(app.content,cyber,8);
        PlotBoard board=new PlotBoard(d);
        app.add(app.content,board,12);
        LinearLayout card=app.card();
        TextView wallet=app.gameText("",18,app.GOLD,true), status=app.text("",14,app.MUTED,false);
        app.add(card,wallet,6);
        app.add(card,app.gameText(d.catalogue[selected].title,20,app.WHITE,true),5);
        app.add(card,status,8);
        if(d.hasLocalServices())app.button(card,"Ask Munna · Text tips",this::munna);
        TextView action=app.pillButton("Construction",app.SAFFRON,app.WHITE,()->mutate(0));
        TextView restock=app.pillButton("Restock",app.SAFFRON,app.WHITE,()->mutate(1));
        TextView closeShop=app.pillButton("Close temporarily",app.SAFFRON,app.WHITE,()->mutate(3));
        app.add(card,action,7);app.add(card,restock,7);app.add(card,closeShop,7);
        final TextView bankBalance=app.text("",15,app.MUTED,true);
        final TextView credits=app.text("",13,app.MUTED,true);
        final TextView skip=app.pillButton("Use a construction credit",app.SAFFRON,app.WHITE,()->mutate(30));
        final TextView[] goals=new TextView[HyderabadQaMissions.TITLES.length];
        if(d.hasLocalServices()){
            app.add(card,app.gameText("Hyderabad bank",18,app.WHITE,true),6);
            app.add(card,bankBalance,5);
            app.add(card,app.text("Move local cash in or out. This QA account has no interest.",12,app.MUTED,false),6);
            app.button(card,"Deposit ₹1,000",()->mutate(4));
            app.button(card,"Withdraw ₹1,000",()->mutate(5));
            app.button(card,"Withdraw all savings",()->mutate(6));
            app.button(card,"Hyderabad investments · QA",()->{app.regionalPortfolioCategory=0;app.openEmpire(19);});
            app.button(card,"Hyderabad loans and taxes · QA",()->{app.regionalPortfolioCategory=4;app.openEmpire(19);});
            app.add(card,app.gameText("Local missions · QA",18,app.WHITE,true),5);
            app.add(card,credits,4);
            app.add(card,skip,5);
            for(int n=0;n<goals.length;n++){
                int goal=n;
                goals[n]=app.pillButton(HyderabadQaMissions.TITLES[n],app.SAFFRON,app.WHITE,()->mutate(31+goal));
                app.add(card,goals[n],4);
            }
        }
        final LinearLayout people=app.card();
        final TextView licence=app.text("",13,app.MUTED,true);
        final TextView payLicence=app.pillButton("Buy licence",app.SAFFRON,app.WHITE,()->mutate(7));
        final TextView[] staffLabel=new TextView[4],staffChange=new TextView[4],staffDismiss=new TextView[4];
        final TextView hireAll=app.pillButton("Hire all",app.SAFFRON,app.WHITE,()->mutate(8));
        final TextView upgradeAll=app.pillButton("Upgrade all",app.SAFFRON,app.WHITE,()->mutate(9));
        if(d.hasLocalServices()){
            app.add(people,app.gameText("Business licences · QA",17,app.WHITE,true),5);
            app.add(people,licence,4);app.add(people,payLicence,8);
            app.add(people,app.gameText("Staff · QA",17,app.WHITE,true),4);
            app.add(people,app.text("Sample quotes and boosts. Staff are paid once, not on a salary.",12,app.MUTED,false),5);
            for(int i=0;i<4;i++){
                final int slot=i;
                staffLabel[i]=app.text("",13,app.MUTED,false);
                staffChange[i]=app.pillButton("Hire",app.SAFFRON,app.WHITE,()->mutate(10+slot));
                staffDismiss[i]=app.pillButton("Dismiss",app.SAFFRON,app.WHITE,()->app.confirm(
                    "Dismiss this staff member?","This QA fixture pays no refund for dismissal.",()->mutate(14+slot)));
                app.add(people,staffLabel[i],4);
                app.add(people,staffChange[i],4);app.add(people,staffDismiss[i],6);
            }
            app.add(people,hireAll,4);app.add(people,upgradeAll,4);
        }
        app.button(card,"Add QA funds",()->mutate(2));
        app.add(app.content,card,8);
        if(d.hasLocalServices())app.add(app.content,people,8);
        // Re-read whenever this UI is live, so expired construction and stock labels update without navigation.
        RegionalDistrict starter=d;
        Runnable refresh=()->{
            CityTravelFileStore.Snapshot s=store.snapshot();
            if(s==null||s.state.active!=starter.city)return;
            RegionalDistrict q=s.regions.get(starter.city);if(q==null)q=starter;
            q.advance(s.state.tick(System.currentTimeMillis()).account(starter.city).activeMillis);
            board.refresh(q);
            if(cyber!=null)cyber.refreshBuildings(q.shops[0].level,q.shops[1].level,q.shops[2].level);
            RegionalDistrict.Shop shop=q.shops[selected];
            wallet.setText("District cash "+money(q.cash));
            String text=shop.target>0?"Building level "+shop.target+" · "+Math.max(0,(shop.due-q.clock+999)/1000)+"s"
                :shop.level==0?(q.eligible(selected)?"Ready to build":"Requires previous shop at level 5")
                :"Level "+shop.level+" / 10 · "+(shop.level==10?"Prestige · ":"")+(q.isClosed(selected)?"Closed · no sales":q.taxLocked(selected)?"Tax hold · no sales":q.loanLocked(selected)?"Loan hold · no sales":q.licenseLocked(selected)?"Licence locked · no sales":shop.stock==0?"Out of supplies":(shop.stock/1000)+"s stock");
            status.setText(text);
            action.setText((shop.level==0?"Build · ":"Upgrade · ")+money(q.quote(selected)));
            action.setVisibility(shop.target==0&&shop.level<10&&q.eligible(selected)&&!q.isClosed(selected)&&!q.operationsLocked(selected)?View.VISIBLE:View.GONE);
            closeShop.setText(q.isClosed(selected)?"Reopen":"Close temporarily");
            closeShop.setVisibility(q.hasLocalServices()&&shop.target==0&&shop.level>0?View.VISIBLE:View.GONE);
            bankBalance.setText("Savings "+money(q.savings));
            if(q.hasLocalServices()){
                credits.setText("Construction credits "+q.missions.credits);
                skip.setVisibility(shop.target>0&&q.missions.credits>0?View.VISIBLE:View.GONE);
                for(int goal=0;goal<goals.length;goal++){
                    boolean ready=q.missions.complete(q,goal)&&!q.missions.claimed(goal);
                    goals[goal].setText((q.missions.claimed(goal)?"Claimed: ":ready?"Claim: ":"Goal: ")+HyderabadQaMissions.TITLES[goal]);
                    goals[goal].setEnabled(ready);
                }
            }
            restock.setText("Restock · "+money(q.restockCost(selected)));
            restock.setVisibility(shop.level>0&&shop.stock<RegionalDistrict.STOCK?View.VISIBLE:View.GONE);
            if(q.hasLocalServices()){
                people.setVisibility(shop.level>0?View.VISIBLE:View.GONE);
                boolean active=q.workforceActive;
                boolean exempt=!active&&shop.level>=HyderabadQaWorkforce.lockLevel(selected);
                licence.setText(q.licensed(selected)?"Licensed":exempt?"Existing QA licence exemption":
                    q.licenseLocked(selected)?"Unlicensed · operations locked":
                    shop.level<HyderabadQaWorkforce.firstWarning(selected)?"Not yet required":
                    "Unlicensed · locks at level "+HyderabadQaWorkforce.lockLevel(selected));
                payLicence.setText("Buy QA licence · "+money(q.licenseQuote(selected)));
                payLicence.setVisibility(shop.level>0&&!q.licensed(selected)&&!exempt?View.VISIBLE:View.GONE);
                boolean editable=!q.isClosed(selected)&&!q.operationsLocked(selected)&&shop.target==0;
                boolean canHire=false,canUpgrade=false;
                for(int slot=0;slot<4;slot++){
                    int n=q.staffLevel(selected,slot);
                    boolean exists=slot<q.staffCapacity(selected);
                    staffLabel[slot].setVisibility(exists?View.VISIBLE:View.GONE);
                    staffLabel[slot].setText(HyderabadQaWorkforce.role(selected,slot)+" · "+(n==0?"Vacant":
                        "Level "+n+" · +"+money(q.staffContribution(selected,slot))+"/min"));
                    staffChange[slot].setText((n==0?"Hire":"Upgrade")+" · "+money(q.staffQuote(selected,slot)));
                    staffChange[slot].setVisibility(exists&&editable&&n<10?View.VISIBLE:View.GONE);
                    staffDismiss[slot].setVisibility(exists&&editable&&n>0?View.VISIBLE:View.GONE);
                    canHire|=exists&&editable&&n==0;
                    canUpgrade|=exists&&editable&&n>0&&n<10;
                }
                hireAll.setVisibility(canHire?View.VISIBLE:View.GONE);
                upgradeAll.setVisibility(canUpgrade?View.VISIBLE:View.GONE);
            }
        };
        refresh.run();app.liveTickers.add(refresh);
        for(int i=0;i<d.shops.length;i++){
            int plot=i;
            app.button(app.content,(i+1)+". "+d.catalogue[i].title,()->openPlot(plot));
        }
    }
    private void debts(RegionalDistrict d){
        app.add(app.content,app.backTitle("Hyderabad loans and taxes","Back to travel lab",true),8);
        app.button(app.content,"Back to Hyderabad businesses",()->{app.regionalPortfolioCategory=-1;app.openEmpire(19);});
        app.add(app.content,app.text("Practice fixtures only. Hyderabad game cash, no automatic sample bills or final terms.",13,app.MUTED,true),8);
        HyderabadQaDebt debt=d.debt;
        LinearLayout bill=app.card();
        app.add(bill,app.gameText(d.catalogue[selected].title+" taxes",16,app.WHITE,true),5);
        if(debt.taxDue[selected]==0){
            app.add(bill,app.text("No practice bill for this business",13,app.MUTED,false),5);
            if(d.shops[selected].level>0)app.button(bill,"Create practice bill",()->app.confirm("Create a Hyderabad QA tax bill?",
                "A "+money(HyderabadQaDebt.SAMPLE_BILL)+" bill will be due after one local day. Pay individually in game cash.",()->debtAction(0,selected,0)));
        }else{
            long amount=debt.due(selected,d.clock),time=debt.taxDue[selected];
            String status=d.clock<time?"Due in "+timeLeft(time-d.clock):d.taxLocked(selected)?"Suspended":"In grace period";
            app.add(bill,app.text(status+" · "+money(amount),13,app.MUTED,false),5);
            if(d.clock>=time)app.button(bill,"Pay tax · "+money(amount),()->app.confirm("Pay this practice bill?",
                "Game cash only. Other holds are unaffected.",()->debtAction(1,selected,amount)));
        }
        app.add(app.content,bill,8);
        LinearLayout loans=app.card();
        app.add(loans,app.gameText("Local loans",17,app.WHITE,true),5);
        long amount=debt.loanQuote(d,selected);
        if(amount>0){
            long total=HyderabadQaDebt.sampleContract(debt.freeSlot(),amount);
            app.add(loans,app.text("Practice quote linked to "+d.catalogue[selected].title,13,app.MUTED,false),4);
            app.button(loans,"Borrow · "+money(amount),()->app.confirm("Take this Hyderabad practice loan?",
                "Seven local daily payments. Full contracted total: "+money(total)+". No external borrowing.",()->debtAction(2,selected,amount)));
        }
        for(int i=0;i<debt.loans.length;i++){
            final int slot=i;
            HyderabadQaDebt.Loan loan=debt.loans[i];if(loan==null)continue;
            long total=debt.loanDue(i,d.clock),installment=debt.installmentDue(i,d.clock);
            app.add(loans,app.text(d.catalogue[loan.shop].title+" · Payment "+(loan.paid+1)+"/7",13,app.WHITE,true),3);
            app.add(loans,app.text((d.clock<loan.nextDue()?"Next due in "+timeLeft(loan.nextDue()-d.clock):"Payment due")+" · Balance "+money(total),13,app.MUTED,false),5);
            if(d.clock>=loan.nextDue())app.button(loans,"Pay installment · "+money(installment),()->app.confirm(
                "Pay one installment?","Game cash only; unrelated holds stay in effect.",()->debtAction(3,slot,installment)));
            app.button(loans,"Pay off · "+money(total),()->app.confirm("Pay off this practice loan?",
                "Includes full agreed sample interest and any current sample penalty.",()->debtAction(4,slot,total)));
        }
        app.add(app.content,loans,8);
    }
    private String timeLeft(long ms){
        long mins=ms/60000+(ms%60000>0?1:0);
        return mins/60+"h "+mins%60+"m";
    }
    private void debtAction(int action,int item,long expected){
        CityTravelFileStore.Snapshot snap=store.snapshot();
        if(snap==null||snap.state.active!=CityTravelState.City.HYDERABAD)return;
        CityTravelState live=snap.state.tick(System.currentTimeMillis());
        RegionalDistrict d=snap.regions.get(live.active);
        if(d==null)return;
        d.advance(live.account(live.active).activeMillis);
        HyderabadQaDebt q=d.debt;
        boolean ok;
        switch(action){
            case 0:ok=q.issueBill(d,item);break;
            case 1:ok=expected==q.due(item,d.clock)&&q.payBill(d,item);break;
            case 2:ok=q.borrow(d,item,expected);break;
            case 3:case 4:ok=q.repay(d,item,action==4,expected);break;
            default:return;
        }
        if(!ok||!store.commitDistrict(snap,d,live))app.toast("No change saved. Check the balance and updated quote.");
        app.openEmpire(19);
    }
    private void portfolio(RegionalDistrict d){
        app.add(app.content,app.backTitle("Hyderabad investments","Back to travel lab",true),8);
        app.button(app.content,"Back to Hyderabad businesses",()->{app.regionalPortfolioCategory=-1;app.openEmpire(19);});
        final String[] sections={"Stocks","Cryptocurrency","Real estate","Luxuries"};
        int category=Math.min(sections.length-1,app.regionalPortfolioCategory);
        app.add(app.content,app.text("Fictional test prices and yields. Local game cash only.",13,app.MUTED,true),8);
        LinearLayout controls=app.card();
        app.add(controls,app.gameText("District cash  "+money(d.cash),18,app.GOLD,true),5);
        for(int c=0;c<sections.length;c++){
            final int filter=c;
            if(c!=category)app.button(controls,sections[c],()->{app.regionalPortfolioCategory=filter;app.openEmpire(19);});
        }
        app.add(app.content,controls,8);
        app.add(app.content,app.gameText(sections[category],18,app.WHITE,true),8);
        HyderabadQaPortfolio own=d.portfolio;
        if(category<2){
            app.add(app.content,app.text("Realised profit / loss: "+money(own.realized),13,app.MUTED,false),8);
        }else if(category==2){
            app.add(app.content,app.text("Local rent: "+money(own.rentRate())+"/min. Land has no QA rent.",13,app.MUTED,false),8);
        }else{
            app.add(app.content,app.text("Cash only · all 17 businesses must reach Prestige · not part of Net Worth.",13,app.MUTED,false),8);
        }
        for(int i=own.first(category);i<own.end(category);i++){
            final int item=i;
            LinearLayout card=app.card();
            app.add(card,app.gameText(HyderabadQaPortfolio.TITLES[i],16,app.WHITE,true),5);
            long quote=own.quote(i,d.clock);
            String caption="Price "+money(quote)+" · Owned "+own.held[i];
            if(category<2){
                long invested=own.basis[i],mark=own.value(i,d.clock),profit=mark-invested;
                String pct=invested==0?"":String.format(java.util.Locale.ROOT," (%.1f%%)",100d*profit/invested);
                caption+=" · "+HyderabadQaPortfolio.RISKS[i]+" risk\nInvested "+money(invested)+" · Value "+money(mark)+" · P/L "+money(profit)+pct;
            }
            app.add(card,app.text(caption,13,app.MUTED,false),5);
            if((category<2||own.held[i]==0)&&(category!=3||d.prestige()==17)){
                app.button(card,"Buy · "+money(quote),()->app.confirm("Buy "+HyderabadQaPortfolio.TITLES[item]+"?",
                    "QA quote: "+money(quote)+". This uses only Hyderabad game cash.",()->portfolioAction(item,-1,0,quote)));
            }
            if(own.held[i]>0&&category<3){
                long sale=category==2?own.value(i,d.clock):quote;
                app.button(card,"Sell · "+money(sale),()->app.confirm("Sell "+HyderabadQaPortfolio.TITLES[item]+"?",
                    "QA quote: "+money(sale)+". Proceeds only return to Hyderabad.",()->portfolioAction(item,-1,1,sale)));
            }
            if(category==2&&own.held[i]>0)for(int a=0;a<HyderabadQaPortfolio.FURNISH.length;a++){
                final int amenity=a;
                if((own.amenityMask[i-HyderabadQaPortfolio.PROPERTY]&(1<<a))!=0)continue;
                long price=own.upgradeQuote(i,a);
                app.button(card,HyderabadQaPortfolio.FURNISH[a]+" · "+money(price),()->app.confirm(
                    "Improve property?","One-time Hyderabad QA charge of "+money(price)+".",()->portfolioAction(item,amenity,2,price)));
            }
            app.add(app.content,card,8);
        }
    }
    private void portfolioAction(int i,int amenity,int action,long expected){
        CityTravelFileStore.Snapshot snap=store.snapshot();
        if(snap==null||snap.state.active!=CityTravelState.City.HYDERABAD)return;
        CityTravelState live=snap.state.tick(System.currentTimeMillis());
        RegionalDistrict d=snap.regions.get(live.active);
        if(d==null)return;
        d.advance(live.account(live.active).activeMillis);
        HyderabadQaPortfolio p=d.portfolio;
        long actual=action==2?p.upgradeQuote(i,amenity):action==1&&i>=HyderabadQaPortfolio.PROPERTY?p.value(i,d.clock):p.quote(i,d.clock);
        if(actual!=expected){app.toast("Quote changed. Review the new price.");app.openEmpire(19);return;}
        boolean ok=action==0?p.buy(d,i):action==1?p.sell(d,i):p.improve(d,i,amenity);
        if(!ok||!store.commitDistrict(snap,d,live))app.toast("No investment change was saved.");
        app.openEmpire(19);
    }
    private void openPlot(int i){app.regionalPlot=i;app.openEmpire(19);}
    private void mutate(int action){
        CityTravelFileStore.Snapshot s=store.snapshot();
        if(s==null||s.state.active==CityTravelState.City.MUMBAI)return;
        CityTravelState live=s.state.tick(System.currentTimeMillis());
        RegionalDistrict d=s.regions.get(live.active);
        if(d==null)d=new RegionalDistrict(live.active,live.account(live.active).activeMillis);
        d.advance(live.account(live.active).activeMillis);
        boolean ok;
        switch(action){
            case 0:ok=d.buy(selected);break;
            case 1:ok=d.restock(selected);break;
            case 2:ok=d.addQaFunds();break;
            case 3:ok=d.toggleClosed(selected);break;
            case 4:ok=d.changeSavings(100_000,true);break;
            case 5:ok=d.changeSavings(100_000,false);break;
            case 6:ok=d.changeSavings(d.savings,false);break;
            case 7:ok=d.buyLicense(selected);break;
            case 8:ok=d.bulkStaff(selected,true);break;
            case 9:ok=d.bulkStaff(selected,false);break;
            case 10:case 11:case 12:case 13:ok=d.changeStaff(selected,action-10,false);break;
            case 14:case 15:case 16:case 17:ok=d.changeStaff(selected,action-14,true);break;
            case 30:ok=d.missions.use(d,selected);break;
            case 31:case 32:case 33:case 34:ok=d.missions.claim(d,action-31);break;
            default:return;
        }
        if(!ok||!store.commitDistrict(s,d,live))app.toast("No district change was saved.");
        app.openEmpire(19);
    }
    private HyderabadMetroPreview cyberPreview(RegionalDistrict d){
        if(!BuildConfig.MUMBAI_PHASE3_BUILD||d.city!=CityTravelState.City.HYDERABAD)return null;
        Bitmap map=qaBitmap("hyderabad/cyber_metro_map.webp");
        Bitmap train=qaBitmap("hyderabad/cyber_metro_car.webp");
        if(!HyderabadMetroPreview.available(map,train))return null;
        boolean mapped=d.catalogue.length==HyderabadCyberPlots.COUNT;
        for(int i=0;mapped&&i<d.catalogue.length;i++){
            RegionalCatalogue.Spec spec=d.catalogue[i];
            mapped=HyderabadCyberPlots.slotMatches(i,spec.id,spec.plot);
        }
        Bitmap[] art=mapped?new Bitmap[HyderabadCyberBuildings.count()]:null;
        if(art!=null)for(int i=0;i<art.length;i++)art[i]=qaBitmap(HyderabadCyberBuildings.fit(i).path);
        app.add(app.content,app.text(mapped?"Hyderabad metro · tap a business plot":"Hyderabad metro · animated map preview",14,app.MUTED,true),5);
        HyderabadMetroPreview view=new HyderabadMetroPreview(app,map,train,mapped?selected:-1,mapped?this::openPlot:null,art);
        if(mapped)view.refreshBuildings(d.shops[0].level,d.shops[1].level,d.shops[2].level);
        return view;
    }
    // Tiny and QA-only; decode a named bitmap at most once per app process.
    private static final java.util.Map<String,Bitmap> ART=new java.util.HashMap<>();
    private Bitmap qaBitmap(String file) {
        if(!BuildConfig.MUMBAI_PHASE3_BUILD||file==null)return null;
        if(ART.containsKey(file))return ART.get(file);
        Bitmap bitmap=null;
        try(java.io.InputStream in=app.getAssets().open("phase3/"+file)){
            bitmap=BitmapFactory.decodeStream(in);
        }catch(java.io.IOException ignored){}
        ART.put(file,bitmap);return bitmap;
    }
    private final class PlotBoard extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path plot=new Path();
        private final RectF sceneryBounds=new RectF();
        private final Bitmap scenery,terrain,lakeshore,chaiCandidate;
        private final Bitmap[] streetscape=new Bitmap[HyderabadPreviewArt.PROPS.length];
        private final RectF spriteBounds=new RectF();
        private final android.graphics.Rect sourceBounds=new android.graphics.Rect();
        private final boolean hyderabad;
        private final int[] levels=new int[RegionalPlotGeometry.COUNT];
        private final boolean[] empty=new boolean[RegionalPlotGeometry.COUNT];
        private final boolean[] building=new boolean[RegionalPlotGeometry.COUNT];
        private final boolean[] locked=new boolean[RegionalPlotGeometry.COUNT];
        private final CityTravelState.City city;
        PlotBoard(RegionalDistrict d){
            super(app);city=d.city;
            scenery=city==CityTravelState.City.HYDERABAD?qaBitmap("hyderabad_old_city.webp"):null;
            terrain=city==CityTravelState.City.HYDERABAD?qaBitmap("hyderabad/terrain.png"):null;
            hyderabad=terrain!=null;
            Bitmap tile=hyderabad?qaBitmap("hyderabad/terrain_lakeshore.webp"):null;
            lakeshore=tile!=null&&tile.getWidth()==162&&tile.getHeight()==106?tile:null;
            Bitmap chai=hyderabad?qaBitmap(HyderabadPreviewArt.STAGE_ONE_CHAI):null;
            chaiCandidate=chai!=null&&HyderabadPreviewArt.stageOneSize(chai.getWidth(),chai.getHeight())?chai:null;
            if(hyderabad)for(int i=0;i<streetscape.length;i++){
                HyderabadPreviewArt.Prop prop=HyderabadPreviewArt.PROPS[i];
                Bitmap art=qaBitmap(prop.path);
                if(art!=null&&prop.accepts(art.getWidth(),art.getHeight()))streetscape[i]=art;
            }
            refresh(d);
            setContentDescription(name(d.city)+(hyderabad?" district. 17 business plots. A business list follows.":" district. 17 numbered plots. A list follows."));
        }
        void refresh(RegionalDistrict d) {
            boolean changed=false;
            for(int i=0;i<levels.length;i++) {
                RegionalDistrict.Shop shop=d.shops[i];
                boolean lock=d.operationsLocked(i);
                boolean warning=shop.level>0&&shop.stock==0&&shop.target==0&&!d.isClosed(i)&&!lock;
                boolean pending=shop.target>0;
                changed|=levels[i]!=shop.level||empty[i]!=warning||building[i]!=pending||locked[i]!=lock;
                levels[i]=shop.level;empty[i]=warning;building[i]=pending;locked[i]=lock;
            }
            if(changed)invalidate();
        }
        private void drawBusiness(Canvas c,int i) {
            String asset=HyderabadArtGeometry.asset(i,levels[i]);
            int slot=HyderabadArtGeometry.atlasSlot(i,levels[i]);
            if(asset==null&&slot<0)return;
            Bitmap bitmap=chaiCandidate!=null&&HyderabadPreviewArt.usesChaiCandidate(i,HyderabadArtGeometry.stage(levels[i]))
                    ?chaiCandidate:qaBitmap(asset==null?"hyderabad/district_stages.png":"hyderabad/"+asset);
            if(bitmap==null)return;
            if(slot>=0&&(bitmap.getWidth()!=HyderabadArtGeometry.ATLAS_WIDTH||bitmap.getHeight()!=HyderabadArtGeometry.ATLAS_HEIGHT))return;
            float x=HyderabadArtGeometry.left(i),y=HyderabadArtGeometry.top(i);
            spriteBounds.set(x,y,x+HyderabadArtGeometry.W,y+HyderabadArtGeometry.H);
            p.setColor(0xffffffff);p.setFilterBitmap(true);
            if(slot<0){c.drawBitmap(bitmap,null,spriteBounds,p);return;}
            int left=slot%HyderabadArtGeometry.COLS*HyderabadArtGeometry.CELL_W;
            int top=slot/HyderabadArtGeometry.COLS*HyderabadArtGeometry.CELL_H;
            sourceBounds.set(left,top,left+HyderabadArtGeometry.CELL_W,top+HyderabadArtGeometry.CELL_H);
            c.drawBitmap(bitmap,sourceBounds,spriteBounds,p);
        }
        private void warning(Canvas c,float x,float y) {
            p.setColor(0xff673d29);c.drawCircle(x,y+1,5.4f,p);
            p.setColor(0xfff4ba56);c.drawCircle(x,y,5.1f,p);
            p.setColor(0xff673d29);c.drawRoundRect(x-.65f,y-3,x+.65f,y+.9f,.6f,.6f,p);
            c.drawCircle(x,y+2.35f,.65f,p);
        }
        private void drawScenery(Canvas c){
            if(scenery==null)return;
            float maxW=RegionalPlotGeometry.SCENERY_RIGHT-RegionalPlotGeometry.SCENERY_LEFT;
            float maxH=RegionalPlotGeometry.SCENERY_BOTTOM-RegionalPlotGeometry.SCENERY_TOP;
            float scale=Math.min(maxW/scenery.getWidth(),maxH/scenery.getHeight());
            float w=scenery.getWidth()*scale,h=scenery.getHeight()*scale;
            float left=(RegionalPlotGeometry.SCENERY_LEFT+RegionalPlotGeometry.SCENERY_RIGHT-w)*.5f;
            float bottom=RegionalPlotGeometry.SCENERY_BOTTOM;
            sceneryBounds.set(left,bottom-h,left+w,bottom);
            p.setColor(0xffffffff);p.setFilterBitmap(true);
            c.drawBitmap(scenery,null,sceneryBounds,p);
        }
        private void drawStreetscape(Canvas c){
            for(int i=0;i<streetscape.length;i++){
                Bitmap bitmap=streetscape[i];
                if(bitmap==null)continue;
                HyderabadPreviewArt.Prop prop=HyderabadPreviewArt.PROPS[i];
                p.setColor(0x354c442f);
                c.drawOval(prop.x-prop.shadowW,prop.y-prop.shadowH,prop.x+prop.shadowW,prop.y+prop.shadowH,p);
                sourceBounds.set(prop.l,prop.t,prop.r,prop.b);
                spriteBounds.set(prop.left(),prop.top(),prop.right(),prop.bottom());
                p.setColor(0xffffffff);p.setFilterBitmap(true);
                c.drawBitmap(bitmap,sourceBounds,spriteBounds,p);
            }
        }
        @Override protected void onMeasure(int width,int height){int w=MeasureSpec.getSize(width);setMeasuredDimension(w,Math.round(w*(float)RegionalPlotGeometry.HEIGHT/RegionalPlotGeometry.WIDTH));}
        @Override protected void onDraw(Canvas c){
            c.drawColor(city==CityTravelState.City.HYDERABAD?0xffe9ddaf:city==CityTravelState.City.BENGALURU?0xffc7dfbe:0xffefd4b3);
            float scale=RegionalPlotGeometry.scale(getWidth(),getHeight());
            if(scale==0)return;
            c.save();
            c.translate(RegionalPlotGeometry.left(getWidth(),scale),RegionalPlotGeometry.top(getHeight(),scale));
            c.scale(scale,scale);
            if(hyderabad){
                p.setColor(0xffffffff);p.setFilterBitmap(true);
                spriteBounds.set(0,0,RegionalPlotGeometry.WIDTH,RegionalPlotGeometry.HEIGHT);
                c.drawBitmap(terrain,null,spriteBounds,p);
                if(lakeshore!=null){
                    // Scenery-only tile, below the Old City layer, with no business footprint.
                    spriteBounds.set(116,203,197,256);
                    c.drawBitmap(lakeshore,null,spriteBounds,p);
                }
            }
            drawScenery(c);
            if(hyderabad)drawStreetscape(c);
            p.setTextAlign(Paint.Align.CENTER);p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);p.setTextSize(16);
            for(int i=0;i<RegionalPlotGeometry.COUNT;i++){
                float x=RegionalPlotGeometry.centerX(i),y=RegionalPlotGeometry.centerY(i);
                float a=RegionalPlotGeometry.HALF_WIDTH,b=RegionalPlotGeometry.HALF_HEIGHT;
                plot.reset();plot.moveTo(x,y-b);plot.lineTo(x+a,y);plot.lineTo(x,y+b);plot.lineTo(x-a,y);plot.close();
                if(!hyderabad){
                    p.setColor(i==selected?0xffb85d26:levels[i]>0?0xff377e52:0xff526653);c.drawPath(plot,p);
                    p.setColor(0xfffff8e1);c.drawText(Integer.toString(i+1),x,y+5,p);
                }else{
                    if(levels[i]>0){p.setColor(0x48486532);c.drawPath(plot,p);}
                    if(i==selected){
                        p.setStyle(Paint.Style.STROKE);p.setColor(0xfffce18c);p.setStrokeWidth(1.55f);
                        c.drawPath(plot,p);p.setStyle(Paint.Style.FILL);
                    }
                }
            }
            if(hyderabad)for(int i=0;i<RegionalPlotGeometry.COUNT;i++)drawBusiness(c,i);
            if(hyderabad)for(int i=0;i<RegionalPlotGeometry.COUNT;i++){
                float x=RegionalPlotGeometry.centerX(i)+25,y=RegionalPlotGeometry.centerY(i);
                if(locked[i]){
                    p.setColor(0xff8d4638);c.drawCircle(x,y,5.1f,p);
                    p.setColor(0xffffd0a0);c.drawRoundRect(x-2,y-1,x+2,y+2.1f,.6f,.6f,p);
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.8f);
                    c.drawArc(x-1.3f,y-3.5f,x+1.3f,y+.2f,180,180,false,p);p.setStyle(Paint.Style.FILL);
                }else if(empty[i])warning(c,x,y);
                else if(building[i]){
                    p.setColor(0xff725338);c.drawCircle(x,y,4.5f,p);
                    p.setColor(0xfff8ca82);c.drawCircle(x,y,2.4f,p);
                }
            }
            c.restore();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN)return true;
            if(e.getActionMasked()!=MotionEvent.ACTION_UP||getWidth()==0||getHeight()==0)return false;
            int plot=RegionalPlotGeometry.hit(e.getX(),e.getY(),getWidth(),getHeight());
            if(plot>=0){performClick();openPlot(plot);}
            return true;
        }
        @Override public boolean performClick(){return super.performClick();}
    }
}

