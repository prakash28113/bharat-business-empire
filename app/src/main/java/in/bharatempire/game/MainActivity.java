package in.bharatempire.game;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Path;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.*;
import java.util.Locale;
import java.util.Random;

/** Original offline-first tycoon game. All stock prices and businesses are fictional. */
public class MainActivity extends Activity {
    static final String[] NAMES=GameContent.BUSINESS_NAMES,ICONS=GameContent.BUSINESS_ICONS,STOCKS=GameContent.STOCK_NAMES,SYMBOLS=GameContent.STOCK_SYMBOLS,PROPERTIES=GameContent.PROPERTY_NAMES,PROPERTY_ICONS=GameContent.PROPERTY_ICONS;
    static final double[] RESALE=GameContent.BUSINESS_RESALE,COST=GameContent.BUSINESS_COST,RATE=GameContent.BUSINESS_RATE,BASE=GameContent.STOCK_BASE,PROPERTY_COST=GameContent.PROPERTY_COST,PROPERTY_RENT=GameContent.PROPERTY_RENT;
    /** Simple model: businesses unlock with money only (level is a badge). Tier order still drives XP. */
    static final int[] LEVEL_REQ=new int[GameContent.BUSINESS_LEVEL.length];
    int SAFFRON=FigmaDarkTheme.PRIMARY;
    int BG=FigmaDarkTheme.BASE, PANEL=FigmaDarkTheme.SURFACE, PANEL2=FigmaDarkTheme.RAISED, GOLD=FigmaDarkTheme.PRIMARY_TEXT, WHITE=FigmaDarkTheme.TEXT, MUTED=FigmaDarkTheme.SECONDARY_TEXT, GREEN=FigmaDarkTheme.GAIN, RED=FigmaDarkTheme.LOSS;
    final Handler handler=new Handler(Looper.getMainLooper()); final Random random=new Random();
    private static final int INTRADAY_FILTER=6;
    // Debug review only. The live Alpha and release builds are unchanged.
    private static final boolean INTRADAY_REVIEW=BuildConfig.DEBUG&&BuildConfig.INTRADAY_QA_BUILD;
    private static final boolean INTRADAY_ALPHA=BuildConfig.INTRADAY_ALPHA_BUILD;
    private static final boolean INTRADAY_ENABLED=INTRADAY_REVIEW||INTRADAY_ALPHA;
    private IntradayMarket.Ledger intraday=new IntradayMarket.Ledger(BASE.length);
    private TextView intradayClock;
    private long intradayTestWall=0,intradayTestSlot=-1,intradayTestPrevious=-1;
    private int intradayTestFundingVersion;
    private TextView intradayBuyingPower, intradayAmountError, intradayEntryBadge, intradayEntrySub;
    private LinearLayout intradayReminderBar;
    private TextView intradayReminderCopy;
    private long intradayReminderSlot=-1;
    private static final String INTRADAY_REMINDER_DISMISSED="intraday_reminder_dismissed_slot";
    private Market24 intradayTestMarket;
    private int intradaySelectedStock;
    private TextView intradayQuoteLabel,intradayPositionLabel,intradayBuy,intradaySell;
    private android.widget.EditText intradayAmount;
    private IntradayChart intradayChart;
    private long intradayChartSlot=-1,intradayChartTick=-1;
    private int intradayChartStock=-1;
    private Market24 intradayChartReplay;
    private double[] intradayChartPoints=new double[0];
    SharedPreferences prefs; SaveStore saveStore; long lastDiskSave; boolean saveFailureShown;
    double cash=1000,xp=0,tapValue=10;
    final Simulation simulation=new Simulation();
    final BusinessSupplies supplies=new BusinessSupplies();
    private final MumbaiDistrictScreen vadaTrial=new MumbaiDistrictScreen(this);
    double[] suppliedShares;
    final boolean[] managedOptIn=new boolean[NAMES.length];
    final long[] managerProfitDay=new long[NAMES.length];
    final double[] managerDailyProfit=new double[NAMES.length];
    double[] managedStockCosts;
    private ManagerProfit.Offer[] managerOfflineOffers;
    private boolean settlingSales, saveAfterSales;
    private final java.util.ArrayList<Runnable> settlementRows=new java.util.ArrayList<>();
    boolean managedSuppliesEnabled(){return supplyTrial();}
    boolean hasPermanentManager(int j){return ent(SupplyManager.productId(j));}
    private void savedSalesRows(){
        if(settlementRows.isEmpty())return;
        java.util.List<Runnable> copy=new java.util.ArrayList<>(settlementRows);
        settlementRows.clear();
        for(Runnable row:copy)row.run();
    }
    // Store variants use the packaged decision only; launcher overrides are for isolated QA.
    private long chaiRecoveryDue;
    boolean supplyTrial(){
        return BusinessSupplies.enabled(BuildConfig.SUPPLY_TRIAL_BUILD, BuildConfig.GATE_TEST_BUILD,
            BuildConfig.GATE_TEST_BUILD && getIntent()!=null && getIntent().getBooleanExtra("supplyTrial",false));
    }
    double supplyShare(int j,double otherwise){
        if(!supplyTrial())return otherwise;
        if(suppliedShares!=null)return suppliedShares[j];
        supplies.activate(j,owned[j]);
        return supplies.available(j,owned[j])>0 && !taxSuspended(j)?otherwise:0;
    }
    void prepareSupplies(double seconds,boolean offline,long endAt){
        if(!supplyTrial()||seconds<=0)return;
        suppliedShares=new double[owned.length];
        managedStockCosts=settlingSales?new double[owned.length]:null;
        for(int j=0;j<owned.length;j++){
            supplies.activate(j,owned[j]);
            double open=offline?activeShare(j):(taxSuspended(j)?0:1);
            double work=seconds*open;
            boolean permanent=managedSuppliesEnabled()&&hasPermanentManager(j);
            if(settlingSales&&work>0&&owned[j]>0&&managedSuppliesEnabled()&&(permanent||managedOptIn[j])){
                long start=endAt-(long)(seconds*1000);
                if(start>0&&endAt>=lastSaved){
                    SupplyManager.Plan plan=SupplyManager.plan(supplies,j,owned[j],supplies.credits(j),cash,true,work);
                    // A refill and the corresponding capital, sale and salary share persist with one watermark.
                    if(plan.suppliesSpent>0){cash=plan.cash;ledger("Manager bought supplies: "+NAMES[j]);}
                    if(plan.needsAtomicSave())saveAfterSales=true;
                    double cost=supplies.useManagedBalance(j,plan.stockCredits,plan.suppliesSpent,plan.lastRefillCost,plan.lastBatchSize);
                    if(!permanent)managedStockCosts[j]=cost;
                    suppliedShares[j]=plan.activeSeconds/seconds;
                    continue;
                }
            }
            suppliedShares[j]=supplies.consume(j,owned[j],work)/seconds;
        }
    }
    private static final ShellLanguage.Key[] SUPPLY_INPUT_COPY={
        ShellLanguage.Key.SUPPLY_INPUT_0, ShellLanguage.Key.SUPPLY_INPUT_1, ShellLanguage.Key.SUPPLY_INPUT_2, ShellLanguage.Key.SUPPLY_INPUT_3,
        ShellLanguage.Key.SUPPLY_INPUT_4, ShellLanguage.Key.SUPPLY_INPUT_5, ShellLanguage.Key.SUPPLY_INPUT_6, ShellLanguage.Key.SUPPLY_INPUT_7,
        ShellLanguage.Key.SUPPLY_INPUT_8, ShellLanguage.Key.SUPPLY_INPUT_9, ShellLanguage.Key.SUPPLY_INPUT_10, ShellLanguage.Key.SUPPLY_INPUT_11
    };
    String supplyInputs(int j){return shell(SUPPLY_INPUT_COPY[j]);}
    boolean buySupplies(int j,double quoted){
        return buySupplies(j,quoted,Double.NaN);
    }
    boolean buySupplies(int j,double quoted,double quotedCredits){
        if(!supplyTrial()||owned[j]<=0)return false;
        settle();
        double credits=Double.isNaN(quotedCredits)?supplies.refillCredits(j,owned[j])
            :supplies.quotedRefillCredits(j,owned[j],quotedCredits);
        double cost=supplies.refillPrice(j,credits);
        if(credits<=0){toast(shell(ShellLanguage.Key.SUPPLY_FULL));return false;}
        if(!Double.isFinite(quoted)||cost>quoted){toast(shell(ShellLanguage.Key.SUPPLY_REQUOTED));return false;}
        if(!Economy.canSpend(cash,cost)){toast(shell(ShellLanguage.Key.SUPPLY_SHORT));return false;}
        double remainingCash=Simulation.safe(cash-cost);
        long now=System.currentTimeMillis();
        if(cloudRestoring||!supplies.persistRefill(snapshot(),j,credits,remainingCash,state->saveStore.save(state,now))){
            toast(shell(ShellLanguage.Key.SUPPLY_SAVE_FAILED));return false;
        }
        cash=remainingCash;supplies.refill(j,credits);ledger("Supplies: "+NAMES[j]);
        lastDiskSave=now;recordClock(lastSaved);saveFailureShown=false;cloudUpload(false);updateHeader();
        return true;
    }
    /** Whole minutes of sales left, rounded up; the popup says "About X min". */
    String supplyMinutes(double seconds){
        if(seconds<=0)return shell(ShellLanguage.Key.SUPPLY_ZERO);
        long m=(long)Math.ceil(seconds/60);
        return m<=1?shell(ShellLanguage.Key.SUPPLY_UNDER_MIN):shellFormat(ShellLanguage.Key.SUPPLY_LEFT,m);
    }
    void supplyPopup(int j){
        if(!supplyTrial()||owned[j]<=0)return;
        settle();
        supplies.activate(j,owned[j]);
        android.app.Dialog popup=new android.app.Dialog(this);
        popup.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout sheet=vertical();
        sheet.setPadding(dp(18),dp(16),dp(18),dp(18));
        sheet.setBackground(shape(PANEL,20));
        // 1. Name, art, level and units.
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(buildingTile(j,64),new LinearLayout.LayoutParams(dp(64),dp(64)));
        LinearLayout names=vertical();
        names.addView(text(NAMES[j],22,WHITE,true));
        names.addView(text(shellFormat(ShellLanguage.Key.SUPPLY_UNITS,simulation.upgrades[j],owned[j]),14,MUTED,false));
        LinearLayout.LayoutParams nl=new LinearLayout.LayoutParams(0,-2,1);nl.leftMargin=dp(12);head.addView(names,nl);
        add(sheet,head,10);
        // 2. Net sales per minute and 3. status.
        TextView earnings=text("",16,GREEN,true),status=text("",14,WHITE,true);
        add(sheet,earnings,6);add(sheet,status,10);
        // 4. Stock bar and time left.
        LinearLayout bar=new LinearLayout(this);bar.setBackground(shape(PANEL2,6));
        View fill=new View(this);bar.addView(fill,new LinearLayout.LayoutParams(0,dp(10),0));
        View gap=new View(this);bar.addView(gap,new LinearLayout.LayoutParams(0,dp(10),1));
        add(sheet,bar,6);
        TextView left=text("",15,WHITE,true);add(sheet,left,8);
        // 5. What the bundle holds.
        add(sheet,text(supplyInputs(j),14,MUTED,false),12);
        // 6. One primary action, with the new stock time shown before buying.
        TextView after=text("",13,MUTED,false),short_=text("",14,RED,true);
        add(sheet,after,6);add(sheet,short_,6);
        final double[] shownCost={0},shownCredits={0};
        final Runnable[] refresh={null};
        TextView refill=gameButton(shell(ShellLanguage.Key.SUPPLY_REFILL),true,()->{
            if(shownCost[0]<=0)toast(shell(ShellLanguage.Key.SUPPLY_FULL));
            else if(buySupplies(j,shownCost[0],shownCredits[0]))toast(shell(ShellLanguage.Key.SUPPLY_FILLED));
            refresh[0].run();
        });
        add(sheet,refill,8);
        TextView earn=pillButton(shell(ShellLanguage.Key.SUPPLY_HUSTLE),PANEL2,WHITE,()->{
            popup.dismiss();
            if(j==0&&starterAction()==StarterSales.Action.STOCK_ORDER)runChaiRecovery();
            else showStarterHustles();
        });
        add(sheet,earn,8);
        if(managedSuppliesEnabled()){
            TextView manager=managerButton(shell(managerAction(j)),IvoryEnamel.Role.SECONDARY,
                ()->{popup.dismiss();managerSheet(j);});
            add(sheet,manager,8);
        }
        LinearLayout minor=new LinearLayout(this);
        TextView details=pillButton(shell(ShellLanguage.Key.SUPPLY_DETAIL),PANEL2,WHITE,()->{popup.dismiss();openBusinessDetails(j);});
        TextView close=pillButton(shell(ShellLanguage.Key.SUPPLY_CLOSE),PANEL2,WHITE,popup::dismiss);
        LinearLayout.LayoutParams ml=new LinearLayout.LayoutParams(0,-2,1);ml.rightMargin=dp(6);minor.addView(details,ml);
        LinearLayout.LayoutParams mr=new LinearLayout.LayoutParams(0,-2,1);mr.leftMargin=dp(6);minor.addView(close,mr);
        add(sheet,minor,0);
        refresh[0]=new Runnable(){public void run(){
            handler.removeCallbacks(this);
            if(!popup.isShowing())return;
            double remaining=supplies.available(j,owned[j]);
            double credits=supplies.refillCredits(j,owned[j]);
            double cost=supplies.refillPrice(j,credits);shownCredits[0]=credits;shownCost[0]=cost;
            boolean closed=taxSuspended(j),selling=remaining>0&&!closed;
            double perSecond=selling?businessNet(j)*prestigeBonus()*Boost.factor(simulation.boostSeconds):0;
            earnings.setText(shellFormat(ShellLanguage.Key.SUPPLY_NET,rate(Math.max(0,perSecond))));
            status.setText(closed?shell(ShellLanguage.Key.SUPPLY_CLOSED):selling?shell(ShellLanguage.Key.SUPPLY_SELLING):shell(ShellLanguage.Key.SUPPLY_EMPTY));
            status.setTextColor(closed||!selling?RED:GREEN);
            float frac=(float)Math.max(0,Math.min(1,remaining/BusinessSupplies.MAX_SECONDS));
            ((LinearLayout.LayoutParams)fill.getLayoutParams()).weight=frac;((LinearLayout.LayoutParams)gap.getLayoutParams()).weight=1-frac;
            fill.setBackground(shape(selling?GREEN:RED,6));bar.requestLayout();
            left.setText(supplyMinutes(remaining));
            after.setText(cost>0?shellFormat(ShellLanguage.Key.SUPPLY_AFTER,Math.round(BusinessSupplies.MAX_SECONDS/60.0)):shell(ShellLanguage.Key.SUPPLY_FULL));
            boolean afford=cost>0&&Economy.canSpend(cash,cost);
            refill.setText(cost>0?shellFormat(ShellLanguage.Key.SUPPLY_REFILL_COST,money(cost)):shell(ShellLanguage.Key.SUPPLY_FULL));
            refill.setContentDescription(refill.getText());
            styleEnamel(refill,afford?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.UNAVAILABLE);
            boolean needMore=cost>0&&!afford;
            short_.setText(needMore?shellFormat(ShellLanguage.Key.SUPPLY_NEED,money(Math.max(0,cost-cash))):"");short_.setVisibility(needMore?View.VISIBLE:View.GONE);
            boolean stockOrder=j==0&&needMore&&starterAction()==StarterSales.Action.STOCK_ORDER;
            earn.setText(stockOrder?chaiRecoveryLabel(System.currentTimeMillis()):shell(ShellLanguage.Key.SUPPLY_HUSTLE));
            earn.setContentDescription(earn.getText());
            earn.setVisibility(needMore?View.VISIBLE:View.GONE);
            updateHeader();
            handler.postDelayed(this,1000);
        }};
        popup.setOnDismissListener(v->handler.removeCallbacks(refresh[0]));
        showEnamelSheet(popup,sheet,false);
        refresh[0].run();
        supplyPopupShown=popup;
    }
    private ShellLanguage.Key managerAction(int j){
        return hasPermanentManager(j)?ShellLanguage.Key.MGR_ACTIVE:managedOptIn[j]?ShellLanguage.Key.MGR_MANAGE:ShellLanguage.Key.MGR_HIRE_AUTO;
    }
    private TextView managerButton(String label,IvoryEnamel.Role role,Runnable action){
        TextView button=gameText(label,14,WHITE,true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(14),dp(10),dp(14),dp(10));
        button.setMinHeight(dp(52));
        styleEnamel(button,role);
        button.setContentDescription(label);
        button.setFocusable(true);
        button.setOnClickListener(v->{buzz(v);action.run();});
        pressBounce(button);
        return button;
    }
    private void managedBusinessCard(int j){
        LinearLayout card=card();card.setTag("managedAutoRefill");
        add(card,gameText(shell(ShellLanguage.Key.MGR_SETTINGS),17,WHITE,true),6);
        add(card,text(shell(ShellLanguage.Key.MGR_EXPLAIN),13,MUTED,false),8);
        add(card,managerButton(shell(managerAction(j)),IvoryEnamel.Role.SECONDARY,()->managerSheet(j)),0);
        add(content,card,12);
    }
    void managerSheet(int j){
        if(!managedSuppliesEnabled()||owned[j]<=0||isFinishing()||(managerPopupShown!=null&&managerPopupShown.isShowing()))return;
        final boolean permanent=hasPermanentManager(j),active=managedOptIn[j];
        android.app.Dialog dialog=new android.app.Dialog(this);dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout body=card();
        add(body,gameText(shellFormat(ShellLanguage.Key.MGR_TITLE,NAMES[j]),24,WHITE,true),8);
        add(body,text(shell(ShellLanguage.Key.MGR_EXPLAIN),15,WHITE,false),10);
        if(permanent)add(body,text(shell(ShellLanguage.Key.MGR_NO_SALARY),15,GREEN,true),10);
        else{
            String status=shell(active?ShellLanguage.Key.MGR_SHIFT_DUE:ShellLanguage.Key.MGR_OFF);
            add(body,text(status,14,MUTED,false),8);
            add(body,text(shell(ShellLanguage.Key.MGR_SALARY),14,WHITE,false),10);
            add(body,managerButton(shell(active?ShellLanguage.Key.MGR_PAUSE:ShellLanguage.Key.MGR_HIRE),IvoryEnamel.Role.PRIMARY,()->{
                if(changeManager(j,!active)){dialog.dismiss();supplyPopup(j);}
            }),8);
        }
        if(!permanent&&BuildConfig.MANAGER_CHECKOUT_BUILD)add(body,managerButton(shell(ShellLanguage.Key.MGR_STORE_LINK),IvoryEnamel.Role.SECONDARY,()->{dialog.dismiss();openEmpire(8);}),8);
        add(body,managerButton(shell(ShellLanguage.Key.MGR_BACK),IvoryEnamel.Role.SECONDARY,()->{dialog.dismiss();supplyPopup(j);}),0);
        managerPopupShown=dialog;
        dialog.setOnDismissListener(v->{if(managerPopupShown==dialog)managerPopupShown=null;});
        showEnamelSheet(dialog,body,false);
    }
    boolean changeManager(int j,boolean on){
        if(!managedSuppliesEnabled()||owned[j]<=0||hasPermanentManager(j)||cloudRestoring)return false;
        settle();
        if(saveAfterSales){toast(shell(ShellLanguage.Key.SUPPLY_SAVE_FAILED));return false;}
        java.util.Map<String,Object> next=snapshot();next.put("smOn"+j,on?1:0);
        long now=System.currentTimeMillis();
        if(!saveStore.save(next,now)){toast(shell(ShellLanguage.Key.SUPPLY_SAVE_FAILED));return false;}
        managedOptIn[j]=on;
        lastDiskSave=now;recordClock(lastSaved);savedSalesRows();cloudUpload(false);
        toast(shell(on?ShellLanguage.Key.MGR_HIRED:ShellLanguage.Key.MGR_PAUSED));
        return true;
    }
    android.app.Dialog supplyPopupShown,managerPopupShown;
    void refreshSupplyCards(){showTab(selectedTab);}
    void supplyCard(int j){
        if(!supplyTrial()||owned[j]<=0)return;
        supplies.activate(j,owned[j]);
        LinearLayout c=card();
        TextView stock=text("",15,WHITE,true);
        add(c,stock,8);add(c,text(supplyInputs(j),13,MUTED,false),8);
        TextView buy=gameButton(shell(ShellLanguage.Key.SUPPLY_REFILL),true,()->{
            supplyPopup(j);
        });
        add(c,buy,5);
        Runnable refresh=()->{
            double seconds=supplies.available(j,owned[j]);
            double price=supplies.refillPrice(j,supplies.refillCredits(j,owned[j]));
            stock.setText(seconds>0?shellFormat(ShellLanguage.Key.SUPPLY_REMAINING,FigmaUi.duration(Math.max(1,(long)Math.ceil(seconds))))
                :shell(ShellLanguage.Key.SUPPLY_EMPTY_DETAIL));
            buy.setText(price>0?shellFormat(ShellLanguage.Key.SUPPLY_REFILL_COST,money(price)):shell(ShellLanguage.Key.SUPPLY_FULL));
            buy.setContentDescription(buy.getText());
        };
        refresh.run();liveTickers.add(refresh);add(content,c,12);
    }
    String marketNews="24/7 fictional market. All companies and news are simulated.";
    int businessFilter=-1;
    final TextView[] quoteViews=new TextView[STOCKS.length],returnViews=new TextView[STOCKS.length];
    TextView portfolioView,newsView;MarketChartView marketChart;
    int tapLevel=0,selectedTab=0;
    int rewardMask=0;
    int dailyClaimDay=-1,dailyStreak;
    boolean hasBeenPaused=false;
    double[] history=new double[32];
    int[] owned=new int[NAMES.length],shares=new int[STOCKS.length],properties=new int[PROPERTIES.length];
    double[] prices=BASE.clone();
    long lastSaved,lastMarket,lastTick;
    LinearLayout root,content,header,nav;
    ScrollView scroll;
    TextView moneyView,incomeView,levelView,boostTimer;
    private final AwayBonus awayBonus=new AwayBonus();
    /** Bank ledger state: the balance the ledger has recorded so far, income waiting to be written as one row, and the screen filter. */
    double ledgerMark,pendingFlow;long pendingSince;int ledgerFilter,ledgerLimit=30;
    boolean recoveryBlocked=false;
    boolean cloudReconciled,cloudBusy,cloudRestoring;long cloudLastUpload;
    byte[] cloudExpected;
    private String retainedMumbaiCheckpoint;
    private boolean pendingMumbaiChoice, reviewingMumbaiCopies;
    private CloudConflictChoice pendingCloudChoice;
    private boolean chosenProviderCopy;
    double awayEarned,awayBusinesses,awayRent,awayDividends,awaySaleBonus;long awaySeconds;boolean awayDismissed=true;
    int detailBusiness=-1,detailTab=0,buyMode=1,businessSort=0,stockDetail=-1,marketRange=0,marketFilter=0,stockRange=0;boolean stockCandles=false,propertyUpgradeView=false;int propertyDetail=-1,propertyFilter=0,empireView=0,luxuryCategory=0,luxuryFilter=0;String stockQuery="";Market24 market;FigmaUi.LineChart indexChart;FigmaUi.EmpireSkyline empireSkyline;View hustleButton;TextView indexValue,indexChange,stockPrice,orderQty;String businessQuery="";LinearLayout actionBar;
    TextView homeNetWorth,homeCash,homeIncome,homeDelta;
    boolean running=false;
    final Runnable tick=new Runnable(){public void run(){if(!running)return;long now=System.currentTimeMillis();settle();if(INTRADAY_ENABLED){settleIntraday(now);refreshIntradayReminder(now);if(selectedTab==2){if(marketFilter==INTRADAY_FILTER)refreshIntraday(now);else refreshIntradayEntry(now);}}finishBuilds(now);if(BuildConfig.MUMBAI_PHASE2_BUILD&&!reviewingMumbaiCopies)vadaTrial.tick(now);lastSaved=now;if(now-lastMarket>=15000){marketMove();lastMarket=now;}if(now-lastDiskSave>=15000)save();updateHeader();handler.postDelayed(this,1000);}};

    @Override public void onCreate(Bundle b){super.onCreate(b);applyTheme();FigmaUi.init(this);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);if(!FigmaDarkTheme.dark)lightSystemBars();prefs=getSharedPreferences("empire_save_v1",MODE_PRIVATE);registerBack();Sfx.enabled=playerPrefs().getBoolean("sound",true);Sfx.init(this);Ads.init(this);CloudSave.init(this);if(playerPrefs().getLong("firstSeen",0)==0)playerPrefs().edit().putLong("firstSeen",System.currentTimeMillis()).apply();Music.init(this,playerPrefs().getBoolean("music",false),playerPrefs().getBoolean("ambience",false));saveStore=new SaveStore(this);try{load();syncMarket(System.currentTimeMillis());}catch(SaveStore.RecoveryRequiredException error){recoveryBlocked=true;new android.app.AlertDialog.Builder(this).setTitle("Save recovery required").setMessage(error.getMessage()+" Close the game and keep its app data for recovery.").setCancelable(false).setPositiveButton("Close",(dialog,which)->finish()).show();return;}sanitize();Store.init(this,storeListener);ledgerStart();long now=System.currentTimeMillis();double offline=settleAwayOffer(guardedAway(now),now);lastSaved=now;buildShell();showTab(0);if(b==null)intro();if(offline>=1)toast("Welcome back! Offline earnings: "+money(offline));}
    @Override protected void onResume(){super.onResume();Reminders.cancel(this);Music.onResume();applyGraphics();if(recoveryBlocked)return;if(!running){long now=System.currentTimeMillis();if(BuildConfig.MUMBAI_PHASE2_BUILD&&!reviewingMumbaiCopies)vadaTrial.resume(now);if(hasBeenPaused){double earned=settleAwayOffer(guardedAway(now),now);Store.restore();marketMove();if(earned>=1)toast("Offline earnings: "+money(earned));}hasBeenPaused=false;lastSaved=now;lastTick=android.os.SystemClock.elapsedRealtime();running=true;save();updateHeader();handler.postDelayed(tick,1000);cloudReconciled=false;cloudReconcile(false);}}
    @Override protected void onPause(){firstRunIntro.close();Music.onPause();if(recoveryBlocked){super.onPause();return;}if(BuildConfig.MUMBAI_PHASE2_BUILD&&!reviewingMumbaiCopies)vadaTrial.pause(System.currentTimeMillis());settle();flushFlow(null);running=false;handler.removeCallbacks(tick);lastSaved=System.currentTimeMillis();hasBeenPaused=true;save();cloudUpload(true);if(playerPrefs().getBoolean("reminders",true)&&totalOwned()>0)Reminders.scheduleAll(this,ReminderPlan.plan(System.currentTimeMillis(),offlineCap()*1000L,owned,NAMES,simulation.tax,java.util.TimeZone.getDefault(),loanDueTimes()));super.onPause();}
    void settle(){
        long wall=System.currentTimeMillis(),elapsed=android.os.SystemClock.elapsedRealtime();
        simulation.progress.tickTasks(wall);
        if(running){
            settlingSales=true;
            try{advance(Math.max(0,(elapsed-lastTick)/1000.0),false,wall);lastSaved=wall;}
            finally{settlingSales=false;}
        }
        lastTick=elapsed;
        if(saveAfterSales)save();
    }
    double grossRevenue(){double n=0;for(int i=0;i<owned.length;i++)n+=simulation.businessGross(i,RATE[i],owned[i])*supplyShare(i,taxSuspended(i)?0:1);for(int i=0;i<properties.length;i++)n+=simulation.propertyGross(i,PROPERTY_RENT[i],properties[i]);return n;}
    double operatingExpenses(){double n=0;for(int i=0;i<owned.length;i++)n+=simulation.businessCosts(i,RATE[i],owned[i])*supplyShare(i,1);for(int i=0;i<properties.length;i++)n+=Simulation.Property.maintenance(simulation.propertyGross(i,PROPERTY_RENT[i],properties[i]));return n;}
    /** Net income per second: operations × prestige × luxury reputation, minus luxury upkeep. */
    double income(){return (grossRevenue()-operatingExpenses())*prestigeBonus()*Boost.factor(simulation.boostSeconds)-Luxury.upkeepPerSecond(simulation.luxury);}
    double offlineBusinessEfficiency(int business){
        return supplyTrial()?BusinessSupplies.OFFLINE_AUTOMATIC:Simulation.offlineEfficiency(simulation.managers[business]>0);
    }
    /** Per-second businesses, rent, gross, expenses and optional bonus on stocked sales. */
    double[] offlineRates(){
        double multiplier=prestigeBonus(), business=0,rent=0,gross=0,expenses=0,stockedNet=0;
        for(int i=0;i<owned.length;i++){
            if(owned[i]<=0)continue;
            double fraction=offlineBusinessEfficiency(i);
            double gi=simulation.businessGross(i,RATE[i],owned[i])*supplyShare(i,activeShare(i));
            double ci=simulation.businessCosts(i,RATE[i],owned[i])*supplyShare(i,1);
            double net=gi-ci;
            business+=net*fraction;gross+=gi*fraction;expenses+=ci*fraction;
            stockedNet+=net;
        }
        double invest=Simulation.OFFLINE_EFFICIENCY;
        for(int i=0;i<properties.length;i++){
            if(properties[i]<=0)continue;
            double gi=simulation.propertyGross(i,PROPERTY_RENT[i],properties[i]), ci=Simulation.Property.maintenance(gi);
            rent+=(gi-ci)*invest;gross+=gi*invest;expenses+=ci*invest;
        }
        return new double[]{business*multiplier-Luxury.upkeepPerSecond(simulation.luxury)*invest,rent*multiplier,
            gross,expenses,supplyTrial()?BusinessSupplies.offlineBonus(stockedNet*multiplier):0};
    }
    double advance(double seconds,boolean offline){return advance(seconds,offline,System.currentTimeMillis());}
    private double managerShare(double seconds,boolean offline,long endAt){
        if(managedStockCosts==null||seconds<=0)return 0;
        long day=ManagerProfit.day(endAt-1);
        double salary=0;
        double multiplier=prestigeBonus()*(offline?1:Boost.factor(simulation.boostSeconds));
        for(int j=0;j<owned.length;j++){
            if(!managedOptIn[j]||hasPermanentManager(j)||owned[j]<=0||suppliedShares[j]<=0)continue;
            if(managerProfitDay[j]>day)continue; // a backward clock cannot reopen a settled day
            if(managerProfitDay[j]!=day){managerProfitDay[j]=day;managerDailyProfit[j]=0;}
            double before=ManagerProfit.cut(managerDailyProfit[j]);
            double operatingNet=(simulation.businessGross(j,RATE[j],owned[j])-simulation.businessCosts(j,RATE[j],owned[j]))
                *suppliedShares[j]*seconds*multiplier;
            double profit=ManagerProfit.clean(managerDailyProfit[j]+operatingNet*(offline?offlineBusinessEfficiency(j):1)-managedStockCosts[j]);
            salary+=ManagerProfit.cut(profit)-before;
            managerDailyProfit[j]=profit;
            if(offline){
                double extra=BusinessSupplies.offlineBonus(operatingNet);
                double pendingSalary;
                if(managerOfflineOffers!=null){
                    if(managerOfflineOffers[j]==null)managerOfflineOffers[j]=new ManagerProfit.Offer();
                    pendingSalary=managerOfflineOffers[j].withhold(day,profit,extra,false);
                }else pendingSalary=ManagerProfit.cut(profit+extra)-ManagerProfit.cut(profit);
                awaySaleBonus-=pendingSalary;
            }
        }
        return salary;
    }
    double advance(double seconds,boolean offline,long endAt){
        seconds=Math.max(0,Math.min(offlineCap(),seconds));
        long sinceMidnight=Math.floorMod(endAt,ManagerProfit.DAY_MS);
        if(settlingSales&&supplyTrial()&&sinceMidnight>0&&seconds>sinceMidnight/1000.0){
            long midnight=endAt-sinceMidnight;
            double first=advanceSalesSlice(seconds-sinceMidnight/1000.0,offline,midnight);
            double b=awayBusinesses,r=awayRent,d=awayDividends,extra=awaySaleBonus;
            double second=advanceSalesSlice(sinceMidnight/1000.0,offline,endAt);
            if(offline){awayBusinesses+=b;awayRent+=r;awayDividends+=d;awaySaleBonus+=extra;}
            return first+second;
        }
        return advanceSalesSlice(seconds,offline,endAt);
    }
    private double advanceSalesSlice(double seconds,boolean offline,long endAt){long taxNow=endAt;if(offline){offlineEnd=taxNow;offlineStart=taxNow-(long)(seconds*1000);}prepareSupplies(seconds,offline,endAt);double factor=offline?Simulation.OFFLINE_EFFICIENCY:1;double[] off=offline?offlineRates():null;double earned=offline?(off[0]+off[1])*seconds:income()*seconds;if(offline){awayBusinesses=off[0]*seconds;awayRent=off[1]*seconds;awaySaleBonus=off[4]*seconds;}double salary=managerShare(seconds,offline,endAt);earned-=salary;if(offline)awayBusinesses-=salary;
        // Positive operating earnings accrue a trading allowance, not a second wallet.
        // Store packs and loan proceeds never increase that allowance.
        if(INTRADAY_ENABLED)intraday=intraday.limit(cash).earn(Math.max(0,earned));
        cash=Simulation.safe(cash+earned);
        if(INTRADAY_ENABLED)intraday=intraday.limit(cash);
        if(earned>0)simulation.runEarned=Simulation.safe(simulation.runEarned+earned);simulation.revenueEarned=Simulation.safe(simulation.revenueEarned+(offline?off[2]:grossRevenue())*seconds);simulation.expensesPaid=Simulation.safe(simulation.expensesPaid+(offline?off[3]:operatingExpenses())*seconds);simulation.accrue(seconds);double div=0;for(int i=0;i<shares.length;i++)div+=Simulation.Market.dividend(prices[i],shares[i],seconds)*factor;if(offline)awayDividends=div;simulation.runEarned=Simulation.safe(simulation.runEarned+Math.max(0,div));simulation.dividends=Simulation.safe(simulation.dividends+div);cash=Simulation.safe(cash+div);int lateBefore=simulation.loanLate;double taken=simulation.garnish(Math.max(0,earned+div));ledgerFlow(earned+div,offline);if(taken>0){cash=Simulation.safe(Math.max(0,cash-taken));ledger('P',"Bank collected on overdue loan");}if(lateBefore==0&&simulation.loanLate==1&&!offline)toast("Loan overdue: 5% late fee, credit score −60, and the bank now takes half your income");if(lateBefore==1&&simulation.debt<=0)toast("Loan cleared by the bank");simulation.boostSeconds=Boost.consume(simulation.boostSeconds,seconds);accrueTaxes(seconds,offline,taxNow);suppliedShares=null;managedStockCosts=null;offlineStart=offlineEnd=0;return earned+div;}
    double assets(){double n=simulation.savings-simulation.debt;for(int i=0;i<owned.length;i++)n+=Simulation.Business.saleValue(RESALE[i],owned[i],simulation.upgrades[i]);for(int i=0;i<shares.length;i++)n+=shares[i]*prices[i];for(int i=0;i<properties.length;i++)n+=properties[i]*Simulation.Property.sale(PROPERTY_COST[i],simulation.propertyUpgrades[i]);for(int i=0;i<Luxury.COUNT;i++)if(simulation.luxury[i]>0)n+=Luxury.saleValue(i);if(INTRADAY_ENABLED&&market!=null&&intraday.openSession>=0){
        long now=Math.min(intradayNow(System.currentTimeMillis()),intraday.openSession+IntradayMarket.DURATION);
        for(int i=0;i<intraday.held.length;i++)if(intraday.held[i]!=0)n+=IntradayMarket.payout(intraday.held[i],intraday.basis[i],IntradayMarket.sessionQuote(i,intraday.openSession,now,intradayQuoteMarket()::livePrice));
    }return n;}
    double stockValue(){double v=0;for(int i=0;i<shares.length;i++)v+=shares[i]*prices[i];return v;}
    int level(){return 1+(int)Math.min(1000000,Math.floor(Math.sqrt(xp/100)));}
    void earnXp(double n){xp=Economy.balance(xp+n,0);}
    String money(double n){return FinanceDisplay.money(n);}
    String rate(double perSecond){return FinanceDisplay.perMinute(perSecond);}
    private static long rawManagerBits(java.util.Map<String,String> state,String key){
        try{return Long.parseLong(state.get(key));}catch(RuntimeException invalid){return 0;}
    }
    void load(){java.util.Map<String,String> state=saveStore.load(prefs.getAll(),System.currentTimeMillis());
        retainedMumbaiCheckpoint=state.get(MumbaiProgressCapsule.KEY);
        pendingMumbaiChoice="1".equals(state.get(MumbaiProgressCapsule.APPLY_KEY));
        if(BuildConfig.MUMBAI_PHASE2_BUILD&&retainedMumbaiCheckpoint!=null){
            boolean loaded=pendingMumbaiChoice?MumbaiDistrictScreen.applySelectedCheckpoint(this,retainedMumbaiCheckpoint)
                    :MumbaiDistrictScreen.recoverEmptyDistrict(this,retainedMumbaiCheckpoint);
            if(!loaded)throw new SaveStore.RecoveryRequiredException("Could not restore Mumbai district safely. The backup is preserved.");
            pendingMumbaiChoice=false;
        }
        intraday=IntradayMarket.Ledger.decode(state.get("intradayV3"),BASE.length);
        intradayTestWall=Simulation.longOf(state,"intradayTestWall");
        intradayTestSlot=state.containsKey("intradayTestSlot")?Simulation.longOf(state,"intradayTestSlot"):-1;
        intradayTestPrevious=state.containsKey("intradayTestPrevious")?Simulation.longOf(state,"intradayTestPrevious"):-1;
        intradayTestFundingVersion=(int)Simulation.longOf(state,"intradayTestFunded");
        intradayTestMarket=null;
        cash=Double.longBitsToDouble(Long.parseLong(state.get("cash")));xp=Double.longBitsToDouble(Long.parseLong(state.get("xp")));
        tapLevel=Integer.parseInt(state.get("tapLevel"));rewardMask=Integer.parseInt(state.get("rewardMask"));dailyClaimDay=Integer.parseInt(state.get("dailyClaimDay"));dailyStreak=Integer.parseInt(state.get("dailyStreak"));
        simulation.load(state);supplies.load(state);
        // Legacy profiles stored these separately. Explicit zero in a newer save must not revive them.
        android.content.SharedPreferences legacyRewards=playerPrefs();
        licenceMask=state.containsKey("licences")?(int)Simulation.longOf(state,"licences")
            :legacyRewards.getInt("licences",0)&SaveCodec.LICENCE_MASK;
        if(state.containsKey("videoDay")){
            videoDay=(int)Simulation.longOf(state,"videoDay");
            videoCount=(int)Simulation.longOf(state,"videoCount");videoNextAt=Simulation.longOf(state,"videoNextAt");
        }else{
            videoDay=Math.max(-1,legacyRewards.getInt("videoDay",-1));
            videoCount=Math.max(0,Math.min(VIDEO_PER_DAY,legacyRewards.getInt("videoCount",0)));
            videoNextAt=Math.max(0,legacyRewards.getLong("videoNextAt",0));
        }
        for(int i=0;i<owned.length;i++){managedOptIn[i]="1".equals(state.get("smOn"+i));managerProfitDay[i]=Simulation.longOf(state,"smDay"+i);managerDailyProfit[i]=ManagerProfit.clean(Double.longBitsToDouble(rawManagerBits(state,"smProfit"+i)));}chaiRecoveryDue=Simulation.longOf(state,ChaiRecovery.DUE_KEY);for(int i=0;i<history.length;i++)history[i]=Simulation.bits(state,"h"+i);
        lastSaved=Long.parseLong(state.get("saved"));lastMarket=Long.parseLong(state.get("market"));packTokens=state.get("packTokens")==null?"":state.get("packTokens");
        if(INTRADAY_ALPHA&&(!state.containsKey("intradayV3")||intradayTestWall>0||intradayTestFundingVersion>0)){
            // Legacy tokens are opaque: a prior pack receipt may represent virtual cash.
            // Never convert an ambiguous balance or an isolated practice save into trading funds.
            boolean uncertain=intradayTestWall>0||intradayTestFundingVersion>0||
                !packTokens.isEmpty()||!legacyRewards.getString("packTokens","").isEmpty()||simulation.debt>0;
            intraday=IntradayMarket.alphaLedger(BASE.length,cash,uncertain);
        }
        for(int i=0;i<owned.length;i++)owned[i]=Integer.parseInt(state.get("b"+i));
        for(int i=0;i<properties.length;i++)properties[i]=Integer.parseInt(state.get("r"+i));
        for(int i=0;i<shares.length;i++){shares[i]=Integer.parseInt(state.get("s"+i));prices[i]=Double.longBitsToDouble(Long.parseLong(state.get("p"+i)));}
        simulation.progress.migrate(owned,simulation.building);simulation.syncLegacy(properties);applyGateTestMode();
    }
    void sanitize(){cash=Economy.balance(cash,1000);xp=Economy.balance(xp,0);tapLevel=Economy.count(tapLevel,200);tapValue=10+tapLevel*10;for(int i=0;i<owned.length;i++)owned[i]=Economy.count(owned[i],1000000);for(int i=0;i<properties.length;i++)properties[i]=Economy.count(properties[i],1000000);for(int i=0;i<shares.length;i++){shares[i]=Economy.count(shares[i],1000000);prices[i]=Economy.stock(prices[i],BASE[i]);}}
    java.util.Map<String,Object> snapshot(){simulation.syncLegacy(properties);java.util.Map<String,Object> state=new java.util.HashMap<>();
        String mumbai=retainedMumbaiCheckpoint;
        if(BuildConfig.MUMBAI_PHASE2_BUILD){
            String local=MumbaiDistrictScreen.committedProgress(this);
            if(MumbaiDistrict.read(local)!=null)mumbai=local;
        }
        if(mumbai!=null){
            state.put(MumbaiProgressCapsule.KEY,mumbai);
            if(pendingMumbaiChoice)state.put(MumbaiProgressCapsule.APPLY_KEY,"1");
        }
        state.put("cash",Double.doubleToRawLongBits(cash));state.put("xp",Double.doubleToRawLongBits(xp));state.put("tapLevel",tapLevel);state.put("rewardMask",rewardMask);state.put("dailyClaimDay",dailyClaimDay);state.put("dailyStreak",recordedDailyStreak());state.put("saved",lastSaved);state.put("market",lastMarket);state.put("packTokens",packTokens);
        if(INTRADAY_ENABLED||intraday.available>0||intraday.openSession>=0||intraday.lastClosed>=0)state.put("intradayV3",intraday.limit(cash).encode());
        if(INTRADAY_REVIEW) {
            state.put("intradayTestWall",intradayTestWall);
            state.put("intradayTestSlot",intradayTestSlot);
            state.put("intradayTestPrevious",intradayTestPrevious);
            state.put("intradayTestFunded",intradayTestFundingVersion);
        }
        state.put("licences",licenceMask);
        state.put("videoDay",videoDay);state.put("videoCount",videoCount);state.put("videoNextAt",videoNextAt);
        for(int i=0;i<owned.length;i++)state.put("b"+i,owned[i]);for(int i=0;i<properties.length;i++)state.put("r"+i,properties[i]);for(int i=0;i<shares.length;i++){state.put("s"+i,shares[i]);state.put("p"+i,Double.doubleToRawLongBits(prices[i]));}simulation.save(state);supplies.save(state);
        for(int i=0;i<owned.length;i++){
            state.put("smOn"+i,managedOptIn[i]?1:0);
            if(managerProfitDay[i]>0){
                state.put("smDay"+i,managerProfitDay[i]);
                state.put("smProfit"+i,Double.doubleToRawLongBits(managerDailyProfit[i]));
            }
        }if(chaiRecoveryDue>0)state.put(ChaiRecovery.DUE_KEY,chaiRecoveryDue);for(int i=0;i<history.length;i++)state.put("h"+i,Double.doubleToRawLongBits(history[i]));return state;
    }
    void save(){if(cloudRestoring)return;if(settlingSales){saveAfterSales=true;return;}sanitize();if(saveStore.save(snapshot(),System.currentTimeMillis())){lastDiskSave=System.currentTimeMillis();recordClock(lastSaved);saveFailureShown=false;saveAfterSales=false;savedSalesRows();cloudUpload(false);}else if(!saveFailureShown){saveFailureShown=true;toast("Progress could not be saved. Check free storage.");}}
    void marketMove(){long now=System.currentTimeMillis();syncMarket(now);for(int k=0;k<history.length-1;k++)history[k]=history[k+1];history[history.length-1]=prices[0];if(selectedTab==2)refreshQuotes();}
    void industryFilter(){String[] labels=new String[GameContent.INDUSTRIES.length+2];labels[0]="All industries";labels[1]="Owned businesses";System.arraycopy(GameContent.INDUSTRIES,0,labels,2,GameContent.INDUSTRIES.length);new android.app.AlertDialog.Builder(this).setTitle("Choose an industry").setItems(labels,(dialog,which)->{businessFilter=which-1;showTab(1);}).setNegativeButton("Close",null).show();}
    void refreshQuotes(){if(market==null)return;long now=System.currentTimeMillis();if(stockDetail>=0){if(stockPrice!=null)stockPrice.setText(money(prices[stockDetail]));return;}if(indexValue!=null){double v=market.liveIndex(now);indexValue.setText(indexNumber(v));if(indexChart!=null&&indexChart.values.length>0){double c=v-indexChart.values[0];indexChange.setText(changeText(c,v,true));indexChange.setTextColor(c<0?RED:GREEN);}}if(portfolioRefresh!=null)portfolioRefresh.run();else if(portfolioView!=null)portfolioView.setText(money(stockValue()));for(int i=0;i<STOCKS.length;i++){if(quoteViews[i]!=null&&quoteViews[i].isAttachedToWindow())quoteViews[i].setText(money(prices[i]));if(returnViews[i]!=null&&returnViews[i].isAttachedToWindow()){double c=market.change24h(i,now);returnViews[i].setText(changeText(c,prices[i],false));returnViews[i].setTextColor(c<0?RED:GREEN);}}}
    void tradeStock(int j,boolean buy){final double quote=prices[j];confirm((buy?"Buy ":"Sell ")+STOCKS[j]+"?",money(quote)+" for one fictional share",()->{if(prices[j]!=quote){toast("Price moved. Please review a new quote.");return;}if(buy){if(shares[j]>=1000000)return;if(!spend(quote,"Bought "+STOCKS[j]))return;shares[j]++;simulation.basis[j]=Simulation.safe(simulation.basis[j]+quote);}else{if(shares[j]<=0){toast("No shares owned");return;}settle();double unit=simulation.basis[j]/shares[j];shares[j]--;simulation.basis[j]=Math.max(0,simulation.basis[j]-unit);simulation.realized=Simulation.safe(simulation.realized+quote);cash=Simulation.safe(cash+quote);ledger("Sold "+STOCKS[j]);}earnXp(buy?5:2);complete(2);});}
    void complete(int tab){save();showTab(tab);}
    void businessActions(int j){openBusiness(j);}
    void runBusinessAction(int j,int which){if(owned[j]<=0)return;if(taxSuspended(j)){closedToast(j);return;}switch(which){case 0:if(simulation.upgrades[j]>=Simulation.Business.MAX_LEVEL)return;if(!spend(Simulation.Business.upgradeCost(COST[j],simulation.upgrades[j],owned[j]),"Upgraded "+NAMES[j]))return;simulation.upgrades[j]++;break;case 1:case 2:return;case 3:if(managedSuppliesEnabled()){managerSheet(j);return;}if(simulation.managers[j]>0)return;if(!spend(COST[j]*.8))return;simulation.managers[j]=1;break;case 4:return;case 5:confirm("Sell one "+NAMES[j]+"?","Sale returns "+money(Simulation.Business.saleValue(RESALE[j],1,simulation.upgrades[j]))+". Selling the last unit resets its upgrades.",()->{settle();owned[j]--;if(owned[j]==0){managedOptIn[j]=false;managerProfitDay[j]=0;managerDailyProfit[j]=0;}cash=Simulation.safe(cash+Simulation.Business.saleValue(RESALE[j],1,simulation.upgrades[j]));ledger("Sold "+NAMES[j]);if(owned[j]==0){simulation.staff[j]=0;simulation.training[j]=0;simulation.managers[j]=0;simulation.automation[j]=0;simulation.upgrades[j]=0;}complete(1);});return;}earnXp(20);complete(1);}
    /** Quick property actions as a game sheet: upgrade or sell one. */
    void propertyActions(int j){if(properties[j]<=0)return;android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);LinearLayout sh=vertical();sh.setPadding(dp(20),dp(14),dp(20),dp(22));
        TextView t=FigmaUi.style(text(PROPERTIES[j],20,WHITE,true),FigmaUi.Style.TITLE_M);t.setGravity(Gravity.CENTER);add(sh,t,14);int lv=simulation.propertyUpgrades[j];boolean maxed=lv>=Simulation.Property.MAX_LEVEL;
        TextView up=pillButton(maxed?"Fully upgraded":"Upgrade • "+money(Simulation.Property.upgradeCost(PROPERTY_COST[j],lv)),maxed?PANEL2:SAFFRON,maxed?MUTED:FigmaUi.ON_ACCENT,()->{if(maxed)return;d.dismiss();upgradeProperty(j);});LinearLayout.LayoutParams ul=new LinearLayout.LayoutParams(-1,dp(52));ul.bottomMargin=dp(10);sh.addView(up,ul);
        TextView sell=pillButton("Sell one • "+money(Simulation.Property.sale(PROPERTY_COST[j],lv)),PANEL2,WHITE,()->{d.dismiss();sellProperty(j);});sh.addView(sell,new LinearLayout.LayoutParams(-1,dp(52)));
        TextView cancel=sheetDismiss("Cancel",d::dismiss);LinearLayout.LayoutParams xl=new LinearLayout.LayoutParams(-1,-2);xl.topMargin=dp(6);sh.addView(cancel,xl);
        showEnamelSheet(d,sh,false);}
    void banking(){openEmpire(7);}
    void missions(){int day=utcDay();if(simulation.missionDay<day){simulation.missionDay=day;simulation.missionMask=0;}int employees=0;for(int n:simulation.upgrades)employees=Math.max(employees,n);boolean[] met={totalOwned()>=5,employees>=3,cash>=10000};String[] names={"Own five businesses","Upgrade a shop to level 3","Have ₹10,000 in cash"};for(int i=0;i<3;i++){final int j=i;LinearLayout c=card();line(c,"DAILY MISSION • "+names[i],WHITE);if((simulation.missionMask&(1<<i))!=0)line(c,"Reward collected",GREEN);else if(met[i])button(c,"CLAIM MISSION • "+money(missionReward()),()->claimDailyMission(j,day,names[j]));else line(c,"In progress • Reward "+money(missionReward()),MUTED);add(content,c,10);}}
    int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+0.5f);}
    /** Corner tokens (board design system): chips 8, buttons 14, tiles 16, cards 20, sheets 28, pills 999. Every radius snaps to one of these. */
    static int corner(int r){if(r>=999||r<=4)return r;if(r<=10)return 8;if(r<=14)return 14;if(r<=18)return 16;if(r<=24)return 20;return 28;}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(corner(radius)));return d;}
    GradientDrawable gradient(int top,int bottom,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{top,bottom});d.setCornerRadius(dp(corner(radius)));return d;}
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(bold?FigmaUi.bold():FigmaUi.medium());return t;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    void add(LinearLayout p,View v,int bottom){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(bottom);p.addView(v,lp);}
    void spacer(LinearLayout p,int h){View v=new View(this);p.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    LinearLayout card(){LinearLayout c=vertical();c.setPadding(dp(18),dp(17),dp(18),dp(17));c.setBackground(shape(PANEL,20));return c;}
    private static final Object STACKED_ENAMEL_ACTION=new Object();
    void button(LinearLayout parent,String label,Runnable action){buttonColor(parent,label,FigmaDarkTheme.PRIMARY,BG,action);}
    void buttonColor(LinearLayout parent,String label,int background,int foreground,Runnable action){TextView b=text(label,14,foreground,true);b.setFocusable(true);b.setClickable(true);b.setMinHeight(dp(48));b.setGravity(Gravity.CENTER);b.setPadding(dp(10),dp(15),dp(10),dp(15));styleEnamel(b,enamelRole(background,foreground));b.setOnClickListener(v->{buzz(b);b.animate().scaleX(.96f).scaleY(.96f).setDuration(80).withEndAction(()->b.animate().scaleX(1).scaleY(1).setDuration(100).start()).start();action.run();});int count=parent.getChildCount();b.setTag(STACKED_ENAMEL_ACTION);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        if(count>0&&parent.getChildAt(count-1).getTag()==STACKED_ENAMEL_ACTION)lp.topMargin=dp(8);
        parent.addView(b,lp);}
    void buildShell(){root=vertical();root.setBackgroundColor(BG);setContentView(root);root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;});root.requestApplyInsets();boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(16),dp(4),dp(16),dp(4));header.setBackgroundColor(BG);if(!landscape)root.addView(header);
        final boolean dark=FigmaDarkTheme.dark;
        final int uiInk=dark?0xffffedd4:IvoryEnamel.COCOA, uiSoft=dark?0xffead1ab:IvoryEnamel.COCOA_SOFT;
        final int portraitSize=48;
        avatarView=gameText(initials(),20,uiInk,true);avatarView.setGravity(Gravity.CENTER);
        avatarRing=shape(dark?0xff584332:0xfff8dfaa,999);avatarRing.setShape(GradientDrawable.OVAL);
        avatarRing.setStroke(dp(1),dark?0xffbe965e:0xffcb9b58);
        applyAvatar(avatarView);
        avatarView.setContentDescription("Profile");avatarView.setFocusable(true);
        avatarView.setOnClickListener(v->{buzz(v);profileSheet();});
        header.addView(avatarView,new LinearLayout.LayoutParams(dp(portraitSize),dp(portraitSize)));
        View gap=new View(this);header.addView(gap,new LinearLayout.LayoutParams(dp(8),1));
        LinearLayout worth=new LinearLayout(this);worthTouchTarget=worth;worth.setMinimumHeight(dp(portraitSize));worth.setGravity(Gravity.CENTER_VERTICAL);
        worth.setPadding(dp(9),dp(3),dp(9),dp(3));
        GradientDrawable worthBg=gradient(dark?0xff59442f:0xfffff0be,dark?0xff382d23:0xfff6d48b,14);
        worthBg.setStroke(dp(1),dark?0xffb98a53:0xffc49140);worth.setBackground(worthBg);
        header.addView(worth,new LinearLayout.LayoutParams(0,-2,1));
        View worthIcon=new FigmaUi.Icon(this,"chart",uiSoft);
        worthIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int worthIconSize=28;
        LinearLayout.LayoutParams iconLp=new LinearLayout.LayoutParams(dp(worthIconSize),dp(worthIconSize));
        iconLp.setMarginEnd(dp(6));worth.addView(worthIcon,iconLp);
        LinearLayout value=vertical();value.setGravity(Gravity.CENTER_VERTICAL);
        worth.addView(value,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout worthRow=new LinearLayout(this);worthRow.setGravity(Gravity.CENTER_VERTICAL);
        add(value,worthRow,0);
        shellWorthLabel=text(shell(ShellLanguage.Key.NET_WORTH),10,uiSoft,true);
        shellWorthLabel.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
        shellWorthLabel.setIncludeFontPadding(false);shellWorthLabel.setSingleLine(true);
        shellWorthLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);FigmaUi.fitWidth(shellWorthLabel,9);
        LinearLayout.LayoutParams labelLp=new LinearLayout.LayoutParams(0,-2,4);
        labelLp.setMarginEnd(dp(5));worthRow.addView(shellWorthLabel,labelLp);
        moneyView=text("",18,uiInk,true);
        moneyView.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        moneyView.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);moneyView.setIncludeFontPadding(false);
        moneyView.setSingleLine(true);moneyView.setTextSize(18);
        worthRow.addView(moneyView,new LinearLayout.LayoutParams(0,-2,6));
        walletCashView=text("",11,uiSoft,true);walletCashView.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        walletCashView.setIncludeFontPadding(false);
        walletCashView.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);walletCashView.setSingleLine(true);
        walletCashView.setEllipsize(android.text.TextUtils.TruncateAt.END);FigmaUi.fitWidth(walletCashView,8);add(value,walletCashView,0);
        worth.setFocusable(true);worth.setOnClickListener(v->{buzz(v);netWorthSheet();});
        moneyView.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)fitMoney();});
        updateHeader();if(INTRADAY_ENABLED)attachIntradayReminder();scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));content=vertical();content.setPadding(dp(16),dp(landscape?6:13),dp(16),dp(landscape?12:30));if(landscape){LinearLayout body=vertical();body.addView(header);body.addView(content);scroll.addView(body);}else scroll.addView(content);actionBar=new LinearLayout(this);actionBar.setVisibility(View.GONE);root.addView(actionBar);root.setFocusableInTouchMode(true);root.requestFocus();View navRule=new View(this);navRule.setBackgroundColor(FigmaDarkTheme.BORDER);root.addView(navRule,new LinearLayout.LayoutParams(-1,1));nav=new LinearLayout(this);nav.setPadding(dp(4),0,dp(4),0);nav.setBackgroundColor(PANEL);root.addView(nav);}
    void drawNav(){nav.removeAllViews();boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;String[] icons={"business","empire","menu"};String[] tabs={shell(ShellLanguage.Key.BUSINESSES),shell(ShellLanguage.Key.MY_EMPIRE),shell(ShellLanguage.Key.MENU)};int[] ids={1,0,4};
        for(int k=0;k<tabs.length;k++){final int i=ids[k];final int idx=i;boolean on=selectedTab==i||(i==4&&(selectedTab==2||selectedTab==3));boolean locked=!tabUnlocked(i)&&!on;LinearLayout cell=vertical();if(locked)cell.setAlpha(.55f);cell.setGravity(Gravity.CENTER);cell.setPadding(dp(1),dp(4),dp(1),dp(4));cell.setMinimumHeight(dp(landscape?48:56));
            android.widget.FrameLayout pill=new android.widget.FrameLayout(this);if(on){GradientDrawable selected=shape(0xffe8f3cf,13);selected.setStroke(dp(1),0xffa0b67a);pill.setBackground(selected);}pill.addView(new FigmaUi.Icon(this,locked?"lock":icons[k],0xff573322),new android.widget.FrameLayout.LayoutParams(dp(landscape?24:32),dp(landscape?24:32),Gravity.CENTER));
            LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(56),dp(landscape?34:40));pp.gravity=Gravity.CENTER_HORIZONTAL;cell.addView(pill,pp);
            cell.setSelected(on);if(android.os.Build.VERSION.SDK_INT>=26)cell.setTooltipText(tabs[k]);
            nav.addView(cell,new LinearLayout.LayoutParams(0,-2,1));cell.setFocusable(true);cell.setContentDescription(tabs[k]+(on?", "+shell(ShellLanguage.Key.SELECTED):locked?", "+shell(ShellLanguage.Key.LOCKED):""));cell.setOnClickListener(v->{if(!tabUnlocked(idx)&&selectedTab!=idx){toast(unlockHint(idx));return;}if(idx==1)detailBusiness=-1;if(idx==2)stockDetail=-1;if(idx==3){propertyDetail=-1;propertyUpgradeView=false;}if(idx==4)empireView=0;showTab(idx);});}}
    /** Display only; existing unlock, credit and legacy save valuations remain unchanged. */
    double[] worthParts(long now){
        double businesses=0,holdings=0,property=0;
        for(int i=0;i<owned.length;i++)businesses+=Simulation.Business.saleValue(RESALE[i],owned[i],simulation.upgrades[i]);
        for(int i=0;i<shares.length;i++)holdings+=shares[i]*prices[i];
        for(int i=0;i<properties.length;i++)property+=properties[i]*Simulation.Property.sale(PROPERTY_COST[i],simulation.propertyUpgrades[i]);
        return new double[]{cash,simulation.savings,businesses,property,holdings,-simulation.debt,-simulation.tax.totalOwed(now)};
    }
    static double sumWorth(double[] values){double sum=0;for(double value:values)sum+=value;return sum;}
    double displayWorth(){return sumWorth(worthParts(System.currentTimeMillis()));}
    void profileSheet(){
        android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout sheet=vertical();sheet.setPadding(dp(20),dp(17),dp(20),dp(20));
        add(sheet,gameText("Your profile",24,WHITE,true),5);
        add(sheet,text(named()?companyName():"New player",15,MUTED,true),7);
        add(sheet,text("Choose your portrait",13,MUTED,false),4);
        add(sheet,avatarPicker(),14);
        button(sheet,"Done",d::dismiss);
        spacer(sheet,6);
        TextView edit=pillButton("Name & settings",PANEL2,WHITE,()->{d.dismiss();openEmpire(5);});
        edit.setMinimumHeight(dp(48));add(sheet,edit,0);
        showEnamelSheet(d,sheet,false);
    }
    android.app.Dialog netWorthSheet(){
        double[] parts=worthParts(System.currentTimeMillis());
        String[] labels={shell(ShellLanguage.Key.CASH),shell(ShellLanguage.Key.SAVINGS),shell(ShellLanguage.Key.BUSINESSES),shell(ShellLanguage.Key.REAL_ESTATE),shell(ShellLanguage.Key.STOCKS),shell(ShellLanguage.Key.LOANS_DUE),shell(ShellLanguage.Key.TAX_DUE)};
        android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout sheet=vertical();sheet.setPadding(dp(20),dp(19),dp(20),dp(22));
        add(sheet,gameText(shell(ShellLanguage.Key.NET_WORTH_DETAIL),25,WHITE,true),4);
        TextView total=gameText(money(sumWorth(parts)),27,WHITE,true);add(sheet,total,10);
        LinearLayout rows=vertical();rows.setBackground(shape(PANEL2,14));rows.setPadding(dp(12),dp(9),dp(12),dp(9));
        // Cash is spendable, not an estimate. Keep its full amount in the breakdown as
        // well as the headline, while asset and debt totals can stay abbreviated.
        breakdownRow(rows,labels[0],FinanceDisplay.wallet(parts[0]),WHITE,true);
        for(int i=1;i<labels.length;i++)breakdownRow(rows,labels[i],money(parts[i]),parts[i]<0?RED:WHITE);
        add(sheet,rows,9);
        add(sheet,text("What you own minus what you owe. Luxuries and unused powers are not counted.",12,MUTED,false),12);
        button(sheet,"Done",d::dismiss);showEnamelSheet(d,sheet,false);return d;
    }
    void updateHeader(){
        if(moneyView==null)return;
        levelUpCheck();checkChapter();
        String amount=money(displayWorth());
        String wallet=shellFormat(ShellLanguage.Key.AVAILABLE_TO_USE,FinanceDisplay.walletHeadline(cash));
        if(walletCashView!=null&&!wallet.contentEquals(walletCashView.getText()))walletCashView.setText(wallet);
        if(!amount.contentEquals(moneyView.getText())){
            moneyView.setText(amount);fitMoney();
        }
        String worthLabel=shell(ShellLanguage.Key.NET_WORTH_DETAIL)+" "+amount;
        String worthDescription=worthLabel+". "+shellFormat(ShellLanguage.Key.AVAILABLE_TO_USE,FinanceDisplay.wallet(cash))+". "+shell(ShellLanguage.Key.OPEN_WORTH_DETAIL);
        if(worthTouchTarget!=null&&!worthDescription.contentEquals(worthTouchTarget.getContentDescription()==null?"":worthTouchTarget.getContentDescription()))
            worthTouchTarget.setContentDescription(worthDescription);
        if(fullMoney!=null){fullMoney.setText(worthLabel+"\n"+wallet);fullMoney.setContentDescription(worthDescription);}
        if(selectedTab==0&&cityView!=null){
            cityView.setHeadquartersStage(headquartersStage(empireTier(cash+assets())));
            cityView.refreshSupplyWarnings();
        }
        if(avatarView!=null&&avatarId()<0)avatarView.setText(initials());
        if(selectedTab==0||(selectedTab==4&&empireView==12))for(Runnable r:new java.util.ArrayList<>(hustleTickers))r.run();
        for(Runnable r:new java.util.ArrayList<>(liveTickers))r.run();
        refreshHome();if(portfolioRefresh!=null)portfolioRefresh.run();
    }
    View worthTouchTarget;TextView avatarView,walletCashView;GradientDrawable avatarRing;int avatarStrokeW=2,avatarStrokeColor=0xfff28c18;
    /** Shows the chosen face (clipped to a circle, no letters on top) or the company initials when no face is picked. */
    void applyAvatar(TextView v){int id=avatarId();v.setOutlineProvider(new android.view.ViewOutlineProvider(){@Override public void getOutline(View view,android.graphics.Outline o){o.setOval(0,0,view.getWidth(),view.getHeight());}});v.setClipToOutline(true);
        if(id>=0){v.setText("");GradientDrawable edge=new GradientDrawable();edge.setShape(GradientDrawable.OVAL);edge.setColor(0);edge.setStroke(dp(avatarStrokeW),avatarStrokeColor);v.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{avatarArt(id),edge}));}else{v.setText(initials());if(avatarRing!=null)v.setBackground(avatarRing);}}
    /** Small screens or large system fonts: keep the income chip compact so the balance has room. */
    boolean narrowHeader(){android.content.res.Configuration c=getResources().getConfiguration();return c.screenWidthDp<360||c.fontScale>1.15f;}
    /** Fit the amount to its own column, not the whole row occupied by two labels. */
    void fitMoney(){TextView v=moneyView;if(v==null)return;int avail=v.getWidth()-v.getPaddingLeft()-v.getPaddingRight();
        if(avail<=0)return;float sd=getResources().getDisplayMetrics().scaledDensity,size=18*sd,floor=9*sd;
        android.graphics.Paint p=new android.graphics.Paint(v.getPaint());String t=v.getText().toString();
        p.setTextSize(size);while(size>floor&&p.measureText(t)>avail-dp(2)){size=Math.max(floor,size-.5f*sd);p.setTextSize(size);}
        if(Math.abs(v.getTextSize()-size)>.5f)v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,size);
    }
    /** Company initials for the header avatar, e.g. "Sharma Traders" → "ST". */
    String initials(){StringBuilder b=new StringBuilder();for(String w:companyName().trim().split("\\s+"))if(!w.isEmpty()&&b.length()<2)b.append(Character.toUpperCase(w.charAt(0)));return b.length()==0?"BE":b.toString();}
    void refreshHome(){if(selectedTab!=0||homeNetWorth==null)return;double worth=displayWorth();homeNetWorth.setText(money(worth));homeCash.setText(money(cash));homeIncome.setText(rate(income()));homeDelta.setText(deltaText(worth));if(boostTimer!=null)boostTimer.setText(boostLabel());}
    int lastPageTab=-1;String lastPageKey="";
    /** Same page redrawn (a tap, filter or purchase) keeps the scroll position; a different page starts at the top. */
    String pageKey(int tab){return tab+","+detailBusiness+","+stockDetail+","+propertyDetail+","+propertyUpgradeView+","+empireView+","+luxuryCategory;}
    Runnable portfolioRefresh;
    void showTab(int tab){portfolioRefresh=null;if(fullMapLayer!=null)exitFullMap(false);final int keepY=scroll!=null&&tab==lastPageTab?scroll.getScrollY():0;selectedTab=tab;if(tab==0)handler.post(this::maybeAskReminders);if(tab==2)featureTip("market","Welcome to the Market","How do I invest in shares?");if(tab==3)featureTip("property","Properties","Should I buy properties?");homeNetWorth=null;if(tab!=1)detailBusiness=-1;if(tab!=2)stockDetail=-1;if(tab!=3){propertyDetail=-1;propertyUpgradeView=false;}if(tab!=4)empireView=0;if(actionBar!=null){actionBar.removeAllViews();actionBar.setVisibility(View.GONE);}if(content==null)return;content.removeAllViews();liveTickers.clear();drawNav();if(header!=null)header.setVisibility(View.VISIBLE);if(nav!=null)nav.setVisibility(View.VISIBLE);if(tab==0)home();else if(tab==1)business();else if(tab==2)stocks();else if(tab==3)realEstate();else profile();updateHeader();{String key=pageKey(tab);final boolean same=key.equals(lastPageKey)&&keepY>0;lastPageKey=key;lastPageTab=tab;if(same){scroll.scrollTo(0,keepY);scroll.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){public boolean onPreDraw(){scroll.getViewTreeObserver().removeOnPreDrawListener(this);scroll.scrollTo(0,keepY);return true;}});}else scroll.scrollTo(0,0);}if(android.os.Build.VERSION.SDK_INT<26 || android.animation.ValueAnimator.areAnimatorsEnabled()){content.setAlpha(.65f);content.animate().alpha(1f).setDuration(180).start();}}
    void heading(String title,String subtitle){boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;add(content,text(title,landscape?18:25,WHITE,true),landscape?3:5);add(content,text(subtitle,landscape?11:13,MUTED,false),landscape?8:18);}
    void line(LinearLayout c,String s,int color){add(c,text(s,13,color,false),9);}
    void hero(){LinearLayout c=vertical();c.setPadding(dp(18),dp(16),dp(18),dp(16));c.setBackground(shape(PANEL,20));add(c,text("YOUR BUSINESS PORTFOLIO",12,SAFFRON,true),8);
        View skyline=new SkylineView();skyline.setContentDescription("Original Mumbai skyline illustration");c.addView(skyline,new LinearLayout.LayoutParams(-1,dp(88)));add(c,text("Mumbai • Growing across Bharat",14,MUTED,false),12);LinearLayout stats=new LinearLayout(this);c.addView(stats);stat(stats,"NET WORTH",money(cash+assets()));stat(stats,"BUSINESSES",""+totalOwned());add(content,c,16);}
    void stat(LinearLayout row,String name,String value){LinearLayout l=vertical();l.setPadding(dp(10),dp(12),dp(8),dp(10));l.setBackground(shape(Color.rgb(17,33,58),12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(3),0,dp(3),0);row.addView(l,p);add(l,text(name,10,MUTED,true),7);add(l,text(value,17,WHITE,true),0);}
    static final String HOME_OBJECTIVE_TAG = "home-city-objective";
    void home(){
        if(!named()){welcomePage();return;}
        cityCard();
        if(preKirana()&&!tutorialActive()){
            int before=content.getChildCount();
            if(starterSupplyGoal())add(content,kiranaSupplyGoal(false),10);else goalCard();
            if(content.getChildCount()>before)content.getChildAt(before).setTag(HOME_OBJECTIVE_TAG);
        }
        homeDock();
        if(preKirana()&&!starterSupplyGoal())supplyCard(0);
        awayCard();
        fitCityInHomeViewport();
    }

    /** Fit the full-bleed map and its next action to the real scroll viewport after insets,
        header, navigation and enlarged text are laid out. Do not infer usable height from screenHeightDp. */
    private void fitCityInHomeViewport(){
        if(getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE)return;
        final ScrollView pane=scroll;
        final CityView map=cityView;
        final View goal=content.findViewWithTag(HOME_OBJECTIVE_TAG);
        final View next=goal!=null?goal:content.findViewWithTag("firstSessionHustles");
        if(map==null||next==null)return;
        pane.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){
                if(pane.getViewTreeObserver().isAlive())pane.getViewTreeObserver().removeOnPreDrawListener(this);
                if(scroll!=pane||selectedTab!=0||cityView!=map||fullMapLayer!=null||!map.isAttachedToWindow())return true;
                int visible=pane.getHeight()-pane.getPaddingTop()-pane.getPaddingBottom();
                int outside=next.getBottom()-map.getHeight();
                int wanted=Math.min(map.getHeight(),Math.max(dp(156),visible-outside-dp(8)));
                if(wanted>=map.getHeight())return true;
                android.view.ViewGroup.LayoutParams layout=map.getLayoutParams();
                layout.height=wanted;map.setLayoutParams(layout);
                return false;
            }
        });
    }
    // ---- Onboarding, goals and progressive unlocks (plan v3 phase 1) ----
    android.content.SharedPreferences playerPrefs(){return getSharedPreferences("bbe_profile",MODE_PRIVATE);}
    String companyName(){String n=playerPrefs().getString("company","");return n.isEmpty()?"Bharat Holdings":n;}
    boolean named(){return !playerPrefs().getString("company","").isEmpty()||totalOwned()>0||simulation.prestige>0||xp>500;}
    int typesOwned(){int n=0;for(int o:owned)if(o>0)n++;return n;}
    boolean anyShares(){for(int s:shares)if(s>0)return true;return false;}
    /** Tabs unlock in order; existing ownership and legacy progress keep them open. */
    boolean tabUnlocked(int tab){double worth=cash+assets();if(simulation.prestige>0)return true;switch(tab){case 2:return typesOwned()>=2||anyShares();case 3:return worth>=1e5||totalProperties()>0;case 4:return true;default:return true;}}
    String unlockHint(int tab){return tab==2?"Own 2 different businesses to unlock the Market":tab==3?"Reach ₹1 lakh net worth to unlock Buildings":tab==4?"Reach ₹10 lakh net worth to unlock Empire":"";}
    /** Wall-clock offline seconds, guarded against clock changes: backward jumps give 0 and, within one boot, forward jumps are capped by the monotonic clock. */
    double guardedAway(long now){double wall=(now-lastSaved)/1000.0;if(wall<=0)return 0;android.content.SharedPreferences p=getSharedPreferences("bbe_clock",MODE_PRIVATE);long savedElapsed=p.getLong("elapsed",-1),savedWall=p.getLong("wall",-1),elapsed=android.os.SystemClock.elapsedRealtime();if(savedElapsed>=0&&savedWall==lastSaved&&elapsed>=savedElapsed)wall=Math.min(wall,(elapsed-savedElapsed)/1000.0);return Math.max(0,wall);}
    void recordClock(long wall){getSharedPreferences("bbe_clock",MODE_PRIVATE).edit().putLong("wall",wall).putLong("elapsed",android.os.SystemClock.elapsedRealtime()).apply();}
    /** Home coach card: always one clear next goal. */
    /** First-run welcome page (full screen, no header or tabs): Munim-ji greets the player, who names the company and picks a face. */
    void welcomePage(){if(header!=null)header.setVisibility(View.GONE);if(nav!=null)nav.setVisibility(View.GONE);
        LinearLayout page=vertical();page.setGravity(Gravity.CENTER_HORIZONTAL);page.setPadding(dp(4),dp(10),dp(4),dp(12));page.setMinimumHeight(getResources().getDisplayMetrics().heightPixels-dp(60));
        android.widget.FrameLayout hero=new android.widget.FrameLayout(this);hero.setBackground(gradient(0xffffd36b,0xfff28c18,20));hero.setClipToOutline(true);
        
        android.widget.ImageView munim=new android.widget.ImageView(this);munim.setImageResource(CityArt.MUNIM_CHEER);munim.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);munim.setContentDescription("Munim-ji waves hello");final float screenDp=getResources().getDisplayMetrics().heightPixels/getResources().getDisplayMetrics().density;final boolean compactWelcome=screenDp<700||narrowHeader();final int heroDp=compactWelcome?104:(int)Math.max(120,Math.min(220,screenDp*.22f));hero.addView(munim,new android.widget.FrameLayout.LayoutParams(-1,dp(heroDp-30),Gravity.CENTER));
        page.addView(hero,new LinearLayout.LayoutParams(-1,dp(heroDp)));
        TextView hi=text("Namaste, Seth!",compactWelcome?26:30,WHITE,true);hi.setTypeface(FigmaUi.bold());hi.setGravity(Gravity.CENTER);LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(-1,-2);hl.topMargin=dp(compactWelcome?8:18);page.addView(hi,hl);
        TextView sub=FigmaUi.style(text("I'm Munim-ji, your accountant. Let's open your first shop in the gully and grow it into an empire.",15,MUTED,false),FigmaUi.Style.BODY_S);sub.setTextSize(compactWelcome?14:15);sub.setGravity(Gravity.CENTER);sub.setLineSpacing(dp(2),1f);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.setMargins(dp(12),dp(4),dp(12),dp(compactWelcome?8:18));page.addView(sub,sl);
        LinearLayout c=card();c.setPadding(dp(18),dp(18),dp(18),dp(18));
        add(c,FigmaUi.style(text("Name your company",17,WHITE,true),FigmaUi.Style.TITLE_M),10);
        android.widget.EditText in=new android.widget.EditText(this);in.setSingleLine(true);in.setHint("Sharma Traders");in.setHintTextColor(FigmaUi.TERTIARY_TEXT);in.setTextColor(WHITE);in.setTypeface(FigmaUi.bold());in.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});in.setBackground(shape(FigmaUi.TINT,14));in.setPadding(dp(14),dp(13),dp(14),dp(13));in.setContentDescription("Company name");in.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);c.addView(in,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams fl=new LinearLayout.LayoutParams(-1,-2);fl.topMargin=dp(16);c.addView(FigmaUi.style(text("Pick your face",13,MUTED,true),FigmaUi.Style.LABEL_M),fl);c.addView(avatarPicker(),new LinearLayout.LayoutParams(-1,-2));
        TextView go=pillButton("START MY EMPIRE",SAFFRON,FigmaUi.ON_ACCENT,()->{String n=in.getText().toString().trim();if(n.isEmpty())n="Sharma Traders";playerPrefs().edit().putString("company",n).apply();showTab(0);toast(n+" is open for business!");});styleEnamel(go,IvoryEnamel.Role.PRIMARY);LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-1,dp(52));gl.topMargin=dp(12);c.addView(go,gl);
        page.addView(c,new LinearLayout.LayoutParams(-1,-2));
        TextView note=FigmaUi.style(text("Your progress is saved on this phone. No account needed.",12,MUTED,false),FigmaUi.Style.BODY_S);note.setGravity(Gravity.CENTER);LinearLayout.LayoutParams nl=new LinearLayout.LayoutParams(-1,-2);nl.topMargin=dp(14);page.addView(note,nl);
        LinearLayout links=new LinearLayout(this);links.setGravity(Gravity.CENTER);for(int k=1;k<=2;k++){final int kk=k;TextView l=text(INFO_TITLES[k],12,SAFFRON,true);l.setPadding(dp(10),dp(12),dp(10),dp(12));l.setOnClickListener(v->infoPage(kk));links.addView(l);}page.addView(links,new LinearLayout.LayoutParams(-1,-2));
        add(content,page,0);}
    void goalCard(){double worth=cash+assets();if(!named()){LinearLayout c=vertical();c.setPadding(dp(16),dp(16),dp(16),dp(16));GradientDrawable bg=shape(FigmaUi.PRIMARY_SOFT,18);bg.setStroke(dp(1),SAFFRON);c.setBackground(bg);add(c,FigmaUi.style(text("WELCOME, FOUNDER",11,GOLD,true),FigmaUi.Style.LABEL_S),4);add(c,FigmaUi.style(text("Name your company",17,WHITE,true),FigmaUi.Style.TITLE_M),10);android.widget.EditText in=new android.widget.EditText(this);in.setSingleLine(true);in.setHint("Sharma Traders");in.setHintTextColor(FigmaUi.TERTIARY_TEXT);in.setTextColor(WHITE);in.setTypeface(FigmaUi.bold());in.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});in.setBackground(shape(FigmaUi.TINT,12));in.setPadding(dp(14),dp(12),dp(14),dp(12));in.setContentDescription("Company name");c.addView(in,new LinearLayout.LayoutParams(-1,-2));add(c,FigmaUi.style(text("Pick your face",13,MUTED,true),FigmaUi.Style.LABEL_M),0);c.addView(avatarPicker(),new LinearLayout.LayoutParams(-1,-2));TextView go=pillButton("START MY EMPIRE",SAFFRON,FigmaUi.ON_ACCENT,()->{String n=in.getText().toString().trim();if(n.isEmpty())n="Sharma Traders";playerPrefs().edit().putString("company",n).apply();showTab(0);toast(n+" is open for business!");});styleEnamel(go,IvoryEnamel.Role.PRIMARY);LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-1,dp(50));gl.topMargin=dp(12);c.addView(go,gl);add(content,c,14);return;}
        if(preKirana()){add(content,firstSessionCard(false),14);return;}
        String title,sub,action=null;Runnable run=null;double progress=-1;
        if(totalOwned()==0){double price=Economy.price(COST[0],1.16,0);title="Earn "+money(price)+" for your first "+NAMES[0];sub="Tap the hustle below, then buy it in Businesses.";progress=Math.min(1,cash/price);if(cash>=price){action="BUY "+NAMES[0].toUpperCase(Locale.US);run=()->buyUnits(0,1,price);}}
        else if(typesOwned()<2){title="Open a second kind of business";sub="It unlocks the Bharat Market — with a gift.";action="BROWSE BUSINESSES";run=()->showTab(1);}
        else if(!playerPrefs().getBoolean("shareGift",false)){title="Markets unlocked! Claim 10 free shares";sub="Watch "+SYMBOLS[0]+" move live, 24/7.";action="CLAIM 10 SHARES";run=()->{if(playerPrefs().getBoolean("shareGift",false))return;playerPrefs().edit().putBoolean("shareGift",true).apply();shares[0]=Math.min(1000000,shares[0]+10);save();openStock(0);toast("10 "+SYMBOLS[0]+" shares added to your portfolio");};}
        else if(!tabUnlocked(3)){title="Reach ₹1 lakh net worth";sub="Unlocks Properties and the Bank.";progress=Math.min(1,worth/1e5);}
        else if(!tabUnlocked(4)){title="Reach ₹10 lakh net worth";sub="Unlocks Luxury: status items that raise your income.";progress=Math.min(1,worth/1e6);}
        else return;
        LinearLayout c=vertical();c.setPadding(dp(16),dp(14),dp(14),dp(14));GradientDrawable bg=shape(PANEL,18);bg.setStroke(dp(1),SAFFRON);c.setBackground(bg);LinearLayout h=new LinearLayout(this);h.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(36),dp(36));il.rightMargin=dp(12);h.addView(iconTile("target",SAFFRON,FigmaUi.PRIMARY_SOFT,36,20,10),il);LinearLayout hc=vertical();h.addView(hc,new LinearLayout.LayoutParams(0,-2,1));add(hc,FigmaUi.style(text("NEXT GOAL",11,GOLD,true),FigmaUi.Style.LABEL_S),2);add(hc,FigmaUi.style(text(title,15,WHITE,true),FigmaUi.Style.TITLE_S),2);add(hc,FigmaUi.style(text(sub,12,MUTED,false),FigmaUi.Style.BODY_S),0);c.addView(h);
        if(progress>=0){LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(-1,dp(6));pl.topMargin=dp(12);c.addView(new FigmaUi.SegmentBar(this,new double[]{progress,1-progress},new int[]{SAFFRON,PANEL2}),pl);}
        if(action!=null){TextView b=pillButton(action,SAFFRON,FigmaUi.ON_ACCENT,run);styleEnamel(b,IvoryEnamel.Role.PRIMARY);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(48));bl.topMargin=dp(12);c.addView(b,bl);}add(content,c,14);}
    static final double[] CHAPTER_AT=Simulation.Progression.AT;
    /** Advances the city chapter when net worth crosses the next mark; called every tick. */
    void checkChapter(){if(!CityTravelPreview.ENABLED){revealStage();return;}int c=Math.max(simulation.city,Simulation.Progression.cityFor(cash+assets()));if(c>simulation.city){simulation.city=c;save();}revealStage();}
    /** Progressive reveal: how much of the game is open. 0 shops, 1 +Market, 2 +Properties and Bank, 3 +Luxury. Latched in prefs so nothing ever closes again. */
    int revealStage(){double worth=cash+assets();int lux=0;for(int o:simulation.luxury)lux+=o;int st=0;if(typesOwned()>=2||anyShares())st=1;if(worth>=1e5||totalProperties()>0)st=2;if(worth>=1e6||lux>0)st=3;android.content.SharedPreferences sp=playerPrefs();int old=sp.getInt("reveal",0);if(st<=old)return Math.min(old,3);sp.edit().putInt("reveal",st).apply();if(named()&&!(old==0&&st>=2)){String[] msg={"","Stocks unlocked. Go to Menu → Stocks.","Bank and Real Estate unlocked. Find them in Menu.","Luxuries unlocked. Go to Menu → Luxuries."};toast(msg[st]);}return st;}
    /** Cities as chapters: a non-blocking celebration with a one-time city bonus (10% of the chapter's net-worth mark). */
    void chapterCard(){if(!CityTravelPreview.ENABLED)return;int next=simulation.chapterClaimed+1;if(next>simulation.city||next<1||next>=Simulation.Progression.CITIES.length)return;double bonus=CHAPTER_AT[next]*.05;String cityName=Simulation.Progression.CITIES[next];LinearLayout c=vertical();GradientDrawable bg=shape(G_CREAM,18);c.setBackground(bg);c.setClipToOutline(true);android.widget.ImageView sky=new android.widget.ImageView(this);sky.setImageResource(CityArt.isNight(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))?CityArt.SKY_NIGHT:CityArt.SKY_DAY);sky.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);sky.setContentDescription(cityName+" skyline");c.addView(sky,new LinearLayout.LayoutParams(-1,dp(104)));
        LinearLayout b=vertical();b.setPadding(dp(16),dp(12),dp(16),dp(16));c.addView(b);add(b,gameText("NEW CHAPTER UNLOCKED",13,GOLD,false),4);add(b,gameText("Chapter "+(next+1)+": "+cityName,30,G_INK,true),6);TextView body=gameText("Your empire reached "+money(CHAPTER_AT[next])+" net worth. The city welcomes you with a bonus.",15,MUTED,false);add(b,body,12);
        TextView go=pillButton("COLLECT CITY BONUS · "+money(bonus),SAFFRON,FigmaUi.ON_ACCENT,()->{if(simulation.chapterClaimed+1!=next||next>simulation.city)return;simulation.chapterClaimed=next;cash=Simulation.safe(cash+bonus);ledger("City bonus");earnXp(200*next);floatText(moneyView,"+"+money(bonus),GREEN);save();showTab(0);rewardReveal("NEW CITY UNLOCKED","Welcome to "+cityName+"!",bonus,"+"+(200*next)+" XP · new chapter",CityArt.SKY_DAY);});styleEnamel(go,IvoryEnamel.Role.PRIMARY);FigmaUi.fitWidth(go,10);b.addView(go,new LinearLayout.LayoutParams(-1,dp(54)));add(content,c,14);}
    String boostLabel(){double s=simulation.boostSeconds;return s>0?"2× income · "+FigmaUi.duration((long)Math.ceil(s))+" left":"Double your income for 30 min";}
    /** Rewarded boost card: watch an ad for 30 min of 2× online income (max 4 h, 6 per day). */
    void boostCard(){boostTimer=null;if(totalOwned()<1)return;int day=utcDay();boolean active=simulation.boostSeconds>0,can=Boost.canGrant(simulation.boostSeconds,simulation.boostDay,simulation.boostCount,day);int used=Boost.usedToday(simulation.boostDay,simulation.boostCount,day);
        LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(14),dp(13),dp(13),dp(13));GradientDrawable bg=shape(active?FigmaUi.GAIN_SOFT:PANEL,16);bg.setStroke(dp(1),active?GREEN:FigmaUi.SECONDARY);c.setBackground(bg);
        LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(40),dp(40));il.rightMargin=dp(12);c.addView(iconTile("bolt",active?GREEN:SAFFRON,FigmaUi.TINT,40,22,12),il);LinearLayout col=vertical();c.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        add(col,FigmaUi.style(text(active?"BOOST ACTIVE":"INCOME BOOST",10,active?GREEN:GOLD,true),FigmaUi.Style.LABEL_S),2);boostTimer=FigmaUi.style(text(boostLabel(),14,WHITE,true),FigmaUi.Style.TITLE_S);boostTimer.setSingleLine(true);FigmaUi.fitWidth(boostTimer,10);add(col,boostTimer,1);add(col,FigmaUi.style(text(used+" of "+Boost.PER_DAY+" boosts used today",11,MUTED,false),FigmaUi.Style.BODY_S),0);
        TextView go=pillButton(can?(active?"+30 MIN":"▶ 2× 30 MIN"):"MAXED",can?SAFFRON:PANEL2,can?FigmaUi.ON_ACCENT:MUTED,()->watchBoost());go.setContentDescription("Watch an ad to boost income");LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-2,dp(44));gl.leftMargin=dp(8);c.addView(go,gl);add(content,c,14);}
    void watchBoost(){if(!Boost.canGrant(simulation.boostSeconds,simulation.boostDay,simulation.boostCount,utcDay())){toast(simulation.boostSeconds+Boost.STEP_SECONDS>Boost.CAP_SECONDS?"Boost is at the 4 h maximum":"All "+Boost.PER_DAY+" boosts used today. Back tomorrow!");return;}
        if(!adReady()){toast("No ad available right now. Try again in a minute.");return;}
        showAd(new Ads.Reward(){public void granted(){settle();int day=utcDay();if(!Boost.canGrant(simulation.boostSeconds,simulation.boostDay,simulation.boostCount,day))return;simulation.boostCount=Boost.usedToday(simulation.boostDay,simulation.boostCount,day)+1;simulation.boostDay=day;simulation.boostSeconds=Boost.grant(simulation.boostSeconds);Sfx.play(Sfx.FANFARE);save();showTab(selectedTab);toast("2× income for "+FigmaUi.duration((long)simulation.boostSeconds));}
            public void unavailable(){toast("No ad available right now. Try again in a minute.");}});}
    /** A brief foreground switch (including an ad) should not replace a visible return summary. */
    double settleAwayOffer(double seconds){return settleAwayOffer(seconds,System.currentTimeMillis());}
    double settleAwayOffer(double seconds,long now){
        double businesses=awayBusinesses,rent=awayRent,dividends=awayDividends;
        double earned;
        settlingSales=true;
        try{earned=advanceAway(seconds,now);lastSaved=now;}
        finally{settlingSales=false;}
        if(saveAfterSales)save();
        double extra=supplyTrial()?awaySaleBonus:earned;
        if(earned>=1||extra>=1||(awayEarned<1&&awayBonus.unclaimed()<1)){
            awaySeconds=(long)seconds;awayEarned=earned;awayDismissed=false;
            awayBonus.present(extra);
        }else{
            awayBusinesses=businesses;awayRent=rent;awayDividends=dividends;
        }
        return earned;
    }
    /** An earned optional reward is saved before appearing in the wallet. */
    void doubleAway(){
        AwayBonus.Claim earned=awayBonus.earnedClaim();
        if(earned!=null){saveAwayClaim(earned);return;}
        if(!awayBonus.available())return;
        if(!adReady()){toast("No ad available right now. Try again in a minute.");return;}
        AwayBonus.Claim claim=awayBonus.begin();
        if(claim==null)return;
        showAd(new Ads.Reward(){
            public void granted(){if(awayBonus.earn(claim))saveAwayClaim(claim);}
            public void dismissed(){if(awayBonus.cancel(claim)&&selectedTab==0)showTab(0);}
            public void unavailable(){
                if(awayBonus.cancel(claim)){
                    if(selectedTab==0)showTab(0);
                    toast("No ad available right now. Try again in a minute.");
                }
            }
        });
    }
    private void saveAwayClaim(AwayBonus.Claim claim){
        if(claim!=awayBonus.earnedClaim()||claim==null)return;
        boolean current=awayBonus.isCurrent(claim);
        double extra=claim.amount,cashAfter=Simulation.safe(cash+extra),runAfter=Simulation.safe(simulation.runEarned+extra);
        long now=System.currentTimeMillis();
        if(cloudRestoring||settlingSales||!awayBonus.persist(claim,snapshot(),cashAfter,runAfter,state->saveStore.save(state,now))){
            toast(shell(ShellLanguage.Key.AWAY_RETRY_FAILED));
            if(selectedTab==0)showTab(0);
            return;
        }
        cash=cashAfter;simulation.runEarned=runAfter;
        lastDiskSave=now;recordClock(lastSaved);saveFailureShown=false;saveAfterSales=false;
        savedSalesRows();ledger(supplyTrial()?"Offline business bonus":"Doubled away earnings");cloudUpload(false);
        if(current)awayEarned=Simulation.safe(awayEarned+extra);
        showTab(0);floatText(moneyView,"+"+money(extra),GREEN);toast("Bonus! +"+money(extra));
    }
    private static final String SHELL_LANGUAGE_PREF="revamp_display_language";
    private TextView shellWorthLabel;
    android.app.AlertDialog shellLanguagePicker;
    private ShellLanguage.Language shellLanguage(){return ShellLanguage.Language.parse(playerPrefs().getString(SHELL_LANGUAGE_PREF,"en"));}
    String shell(ShellLanguage.Key key){return key.in(shellLanguage());}
    String shellFormat(ShellLanguage.Key key,Object... args){return key.format(shellLanguage(),args);}
    void shellLanguageDialog(){
        if(shellLanguagePicker!=null&&shellLanguagePicker.isShowing())return;
        ShellLanguage.Language[] languages=ShellLanguage.Language.values();
        CharSequence[] labels=new CharSequence[languages.length];
        for(int i=0;i<labels.length;i++)labels[i]=languages[i].label;
        int selected=ShellLanguage.Language.parse(playerPrefs().getString(SHELL_LANGUAGE_PREF,"en")).ordinal();
        android.app.AlertDialog picker=new android.app.AlertDialog.Builder(this).setTitle(shell(ShellLanguage.Key.LANGUAGE))
            .setSingleChoiceItems(labels,selected,(dialog,which)->{
                if(which!=selected&&playerPrefs().edit().putString(SHELL_LANGUAGE_PREF,languages[which].id).commit()){
                    if(shellWorthLabel!=null)shellWorthLabel.setText(shell(ShellLanguage.Key.NET_WORTH));
                    showTab(4);
                }
                dialog.dismiss();
            }).setNegativeButton(shell(ShellLanguage.Key.CANCEL),null).create();
        picker.setOnDismissListener(dialog->{if(shellLanguagePicker==picker)shellLanguagePicker=null;});
        shellLanguagePicker=picker;picker.show();
    }
    void settingsScreen(){add(content,backTitle(shell(ShellLanguage.Key.SETTINGS),shell(ShellLanguage.Key.BACK)),12);
        cloudCard();
        LinearLayout language=card();
        button(language,shell(ShellLanguage.Key.LANGUAGE)+" · "+ShellLanguage.Language.parse(playerPrefs().getString(SHELL_LANGUAGE_PREF,"en")).label,this::shellLanguageDialog);
        add(language,text(shell(ShellLanguage.Key.LANGUAGE_SCOPE),12,MUTED,false),9);
        add(content,language,12);
        LinearLayout c=card();add(c,FigmaUi.style(text(shell(ShellLanguage.Key.GAME),11,GOLD,true),FigmaUi.Style.LABEL_S),6);toggleRow(c,shell(ShellLanguage.Key.SFX),shell(ShellLanguage.Key.SFX_SUB),"sound");toggleRow(c,shell(ShellLanguage.Key.MUSIC),shell(ShellLanguage.Key.MUSIC_SUB),"music",false);toggleRow(c,shell(ShellLanguage.Key.AMBIENCE),shell(ShellLanguage.Key.AMBIENCE_SUB),"ambience",false);toggleRow(c,shell(ShellLanguage.Key.HAPTICS),shell(ShellLanguage.Key.HAPTICS_SUB),"haptics");toggleRow(c,shell(ShellLanguage.Key.REMINDERS),shell(ShellLanguage.Key.REMINDERS_SUB),"reminders",true);if(playerPrefs().getBoolean("reminders",true)){if(!Reminders.allowed(this)){line(c,"Notifications are switched off for this game on your phone, so no reminder can arrive.",RED);TextView on=pillButton("TURN ON NOTIFICATIONS",SAFFRON,FigmaUi.ON_ACCENT,this::openNotificationSettings);LinearLayout.LayoutParams ol=new LinearLayout.LayoutParams(-1,dp(46));ol.topMargin=dp(6);c.addView(on,ol);}TextView test=pillButton("SEND A TEST REMINDER",PANEL2,WHITE,()->{if(Reminders.allowed(this))Reminders.test(this);else{askNotifications();toast("Allow notifications first");}});LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-1,dp(46));tl.topMargin=dp(6);c.addView(test,tl);}toggleRow(c,shell(ShellLanguage.Key.POWER),shell(ShellLanguage.Key.POWER_SUB),"lowPower",false);toggleRow(c,shell(ShellLanguage.Key.MOTION),shell(ShellLanguage.Key.MOTION_SUB),"reduceMotion",false);add(content,c,12);
        LinearLayout ap=card();add(ap,FigmaUi.style(text(shell(ShellLanguage.Key.APPEARANCE),11,GOLD,true),FigmaUi.Style.LABEL_S),8);LinearLayout seg=new LinearLayout(this);String[] modes={shell(ShellLanguage.Key.SYSTEM),shell(ShellLanguage.Key.LIGHT),shell(ShellLanguage.Key.DARK)};int cur=themeChoice();for(int m=0;m<3;m++){final int v=m;TextView o=pillButton(modes[m],m==cur?SAFFRON:PANEL2,m==cur?FigmaUi.ON_ACCENT:WHITE,()->chooseAppearance(v));o.setContentDescription(modes[m]+" theme"+(m==cur?", selected":""));LinearLayout.LayoutParams ol=new LinearLayout.LayoutParams(0,dp(46),1);if(m>0)ol.leftMargin=dp(8);seg.addView(o,ol);}ap.addView(seg);add(content,ap,12);
        LinearLayout n=card();add(n,FigmaUi.style(text("COMPANY NAME",11,GOLD,true),FigmaUi.Style.LABEL_S),8);android.widget.EditText field=new android.widget.EditText(this);field.setSingleLine(true);field.setText(companyName());field.setTextColor(WHITE);field.setTextSize(16);field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(28)});field.setBackground(shape(FigmaUi.TINT,12));field.setPadding(dp(14),dp(12),dp(14),dp(12));n.addView(avatarPicker(),new LinearLayout.LayoutParams(-1,-2));n.addView(field,new LinearLayout.LayoutParams(-1,-2));
        TextView save=pillButton("SAVE NAME",SAFFRON,FigmaUi.ON_ACCENT,()->{String v=field.getText().toString().trim();if(v.isEmpty()){toast("Enter a name");return;}playerPrefs().edit().putString("company",v).apply();toast("Renamed to "+v);showTab(4);});styleEnamel(save,IvoryEnamel.Role.PRIMARY);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,dp(46));sl.topMargin=dp(10);n.addView(save,sl);add(content,n,12);
        LinearLayout a=card();add(a,FigmaUi.style(text(shell(ShellLanguage.Key.ABOUT),11,GOLD,true),FigmaUi.Style.LABEL_S),6);breakdownRow(a,"Version",BuildConfig.VERSION_NAME,WHITE);breakdownRow(a,"Ads","Optional rewarded ads"+(Ads.TEST_MODE?" (test)":""),MUTED);line(a,"Your progress is saved on this phone. Android may back it up or transfer it depending on your device settings. In the store build, Google Play Games can also back up progress. Companies, stocks and prices are fictional. Rewarded ads are optional.",MUTED);add(content,a,12);LinearLayout h=card();add(h,FigmaUi.style(text(shell(ShellLanguage.Key.HELP),11,GOLD,true),FigmaUi.Style.LABEL_S),6);for(int i=0;i<INFO_TITLES.length;i++){final int k=i;TextView r=FigmaUi.style(text(INFO_TITLES[i]+"  ›",15,WHITE,true),FigmaUi.Style.TITLE_S);r.setGravity(Gravity.CENTER_VERTICAL);r.setMinHeight(dp(52));r.setClickable(true);r.setOnClickListener(v->infoPage(k));h.addView(r,new LinearLayout.LayoutParams(-1,-2));}if(Ads.privacyOptionsRequired()){TextView r=FigmaUi.style(text("Ad privacy choices  ›",15,WHITE,true),FigmaUi.Style.TITLE_S);r.setGravity(Gravity.CENTER_VERTICAL);r.setMinHeight(dp(52));r.setClickable(true);r.setOnClickListener(v->Ads.showPrivacyOptions(this));h.addView(r,new LinearLayout.LayoutParams(-1,-2));}add(content,h,12);
        LinearLayout ng=card();add(ng,FigmaUi.style(text("START OVER",11,RED,true),FigmaUi.Style.LABEL_S),6);line(ng,"Begin a fresh empire from the first hustle. Your purchases (Seth Pass, Remove Ads, packs) and settings are kept.",MUTED);TextView reset=pillButton("START A NEW GAME",PANEL2,RED,this::confirmNewGame);LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(-1,dp(48));rl.topMargin=dp(10);ng.addView(reset,rl);add(content,ng,12);}
    /** Two confirmations, then the save files are removed (purchases and settings stay) and the game restarts at the intro. */
    void confirmNewGame(){new android.app.AlertDialog.Builder(this).setTitle("Start a new game?").setMessage("Your businesses, money, stocks, properties and progress on this phone will be erased. Purchases and settings are kept.").setNegativeButton("Keep playing",null).setPositiveButton("Continue",(d,w)->new android.app.AlertDialog.Builder(this).setTitle("Are you sure?").setMessage("This cannot be undone.").setNegativeButton("Cancel",null).setPositiveButton("Erase and start over",(d2,w2)->startNewGame()).show()).show();}
    static final String[] PROGRESS_PREFS={"company","avatar","tutStep","streak","streakDay","firstSeen","licences","reveal"};
    // ---- Cloud save (Google Play Games saved games; store build only) ----
    java.text.DateFormat cloudDate(){return java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT);}
    private String localizedCloudSummary(java.util.Map<String,String> state){
        return String.format(java.util.Locale.ROOT,shell(ShellLanguage.Key.CLOUD_SUMMARY),
            CloudMerge.businesses(state),CloudMerge.prestige(state),cloudDate().format(new java.util.Date(CloudMerge.saved(state))));
    }
    /** Review the cloud revision before any uploads; a different device's progress is never silently replaced. */
    void cloudReconcile(boolean manual){
        if(!CloudSave.available()||cloudBackupPaused()||cloudBusy||cloudRestoring||reviewingMumbaiCopies||recoveryBlocked)return;
        cloudReconciled=false;chosenProviderCopy=false;cloudBusy=true;
        CloudSave.check(this,new CloudSave.Result<Boolean>(){
            public void ok(Boolean signed){if(!signed){cloudBusy=false;if(manual)toast(shell(ShellLanguage.Key.CLOUD_LOGIN_FIRST));return;}cloudDownload(manual);}
            public void fail(String why){cloudBusy=false;if(manual)toast(shell(ShellLanguage.Key.CLOUD_REACH_FAILED));}
        });
    }
    void cloudDownload(boolean manual){
        CloudSave.download(this,new CloudSave.Result<byte[]>(){
            public void ok(byte[] bytes){
                try{
                    long now=System.currentTimeMillis();
                    java.util.Map<String,String> local=SaveCodec.normalize(snapshot(),now);
                    java.util.Map<String,String> cloud=bytes==null?null:SaveCodec.decode(bytes,now);
                    cloudBusy=false;cloudExpected=bytes;
                    switch(chosenProviderCopy?CloudMerge.afterChoosingCloudVersion(local,cloud):CloudMerge.decide(local,cloud,cloudSyncedRev())){
                        case UPLOAD:
                            if(cloud!=null){rewardMask=CloudMerge.mergedRewardMask(local,cloud);save();}
                            cloudReconciled=true;cloudLastUpload=0;cloudUpload(true);break;
                        case SAME:cloudReconciled=true;if(cloud!=null&&CloudMerge.rev(cloud)!=0)setCloudSyncedRev(CloudMerge.rev(cloud));if(manual)toast(shell(ShellLanguage.Key.CLOUD_READY));break;
                        default:if(cloud!=null)cloudAskRestore(local,cloud);else if(manual)toast(shell(ShellLanguage.Key.CLOUD_READ_FAILED));
                    }
                }catch(java.io.IOException|RuntimeException e){
                    // A cloud save from a newer game version or a damaged one is left untouched: nothing is uploaded over it.
                    cloudBusy=false;if(manual)toast(shell(ShellLanguage.Key.CLOUD_READ_SAFE));
                }
            }
            public void fail(String why){cloudBusy=false;if(manual&&!"cancelled".equals(why))toast(shell(ShellLanguage.Key.CLOUD_READ_FAILED));}
        },this::cloudAskVersion);
    }
    void cloudAskVersion(CloudConflictChoice choice){
        if(isFinishing()||isDestroyed()){choice.cancel();return;}
        try{
            long now=System.currentTimeMillis();
            java.util.Map<String,String> first=SaveCodec.decode(choice.bytes(0),now),second=SaveCodec.decode(choice.bytes(1),now);
            boolean[] allowed={CloudMerge.preservesReceipts(first,second)&&MumbaiProgressCapsule.doesNotOmitDistrict(first,second),
                CloudMerge.preservesReceipts(second,first)&&MumbaiProgressCapsule.doesNotOmitDistrict(second,first)};
            if(!allowed[0]&&!allowed[1]){choice.cancel();toast(shell(ShellLanguage.Key.RECEIPTS_CONFLICT));return;}
            String prefix=shell(ShellLanguage.Key.CLOUD_BRANCH);
            String[] options={String.format(java.util.Locale.ROOT,prefix,1)+": "+localizedCloudSummary(first)+" · "+money(CloudMerge.cash(first))+mumbaiCloudSummary(first),
                String.format(java.util.Locale.ROOT,prefix,2)+": "+localizedCloudSummary(second)+" · "+money(CloudMerge.cash(second))+mumbaiCloudSummary(second)};
            for(int i=0;i<options.length;i++)if(!allowed[i])options[i]+=" · "+shell(ShellLanguage.Key.RECEIPTS_BLOCKED);
            int[] selected={-1};
            android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
                .setTitle(shell(ShellLanguage.Key.CLOUD_PICK))
                .setSingleChoiceItems(options,-1,(d,i)->{selected[0]=i;((android.app.AlertDialog)d).getButton(-1).setEnabled(allowed[i]);})
                .setNegativeButton(shell(ShellLanguage.Key.NOT_NOW),null)
                .setPositiveButton(shell(ShellLanguage.Key.CLOUD_KEEP_ONE),(d,i)->{
                    if(selected[0]<0||!allowed[selected[0]])return;
                    java.util.Map<String,String> unselected=selected[0]==0?second:first;
                    if(!MumbaiDistrictScreen.keepViewedCheckpoint(this,unselected.get(MumbaiProgressCapsule.KEY),true)){
                        choice.cancel();toast(shell(ShellLanguage.Key.CLOUD_RESTORE_FAILED));return;
                    }
                    chosenProviderCopy=true;choice.select(selected[0]);
                })
                .create();
            // Closing the dialog without choosing leaves both cloud copies untouched.
            pendingCloudChoice=choice;
            dialog.setOnDismissListener(d->{if(pendingCloudChoice==choice)pendingCloudChoice=null;choice.cancel();});
            dialog.show();dialog.getButton(-1).setEnabled(false);
        }catch(java.io.IOException|RuntimeException error){
            if(pendingCloudChoice==choice)pendingCloudChoice=null;
            choice.cancel();toast(shell(ShellLanguage.Key.CLOUD_UNREADABLE_COPIES));
        }
    }
    void cloudAskRestore(java.util.Map<String,String> local,java.util.Map<String,String> cloud){
        if(isFinishing()||isDestroyed())return;
        boolean distinct=!MumbaiProgressCapsule.compatibleDistrictCopies(local,cloud);
        MumbaiProgressCapsule.RestoreChoice districtChoice=distinct?new MumbaiProgressCapsule.RestoreChoice(local,cloud):null;
        reviewingMumbaiCopies=distinct;
        boolean keepCloud=CloudMerge.preservesReceipts(cloud,local),keepLocal=CloudMerge.preservesReceipts(local,cloud)
                &&MumbaiProgressCapsule.doesNotOmitDistrict(local,cloud);
        android.app.AlertDialog restoreDialog=new android.app.AlertDialog.Builder(this,android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(shell(ShellLanguage.Key.CLOUD_USE_QUESTION))
            .setMessage(shell(ShellLanguage.Key.CLOUD_COPY)+":\n"+localizedCloudSummary(cloud)+mumbaiCloudSummary(cloud)
                +"\n\n"+shell(ShellLanguage.Key.CLOUD_PHONE_COPY)+":\n"+localizedCloudSummary(local)+mumbaiCloudSummary(local)
                +"\n\n"+shell(ShellLanguage.Key.CLOUD_RESTORE_IMPACT)
                +(distinct?"\n\nThe selected copy also replaces the other Mumbai district. This phone keeps its previous district as a backup.":"")
                +((keepCloud&&keepLocal)?"":"\n\n"+shell(ShellLanguage.Key.RECEIPTS_BLOCKED)))
            .setCancelable(false)
            .setPositiveButton(shell(ShellLanguage.Key.CLOUD_USE),(dialog,which)->cloudRestore(cloud,districtChoice))
            .setNegativeButton(shell(ShellLanguage.Key.CLOUD_KEEP_PHONE),(dialog,which)->{
                if(distinct&&!MumbaiDistrictScreen.keepViewedCheckpoint(this,cloud.get(MumbaiProgressCapsule.KEY),false)){
                    toast(shell(ShellLanguage.Key.CLOUD_RESTORE_FAILED));return;
                }
                cloudReconciled=true;cloudLastUpload=0;cloudUpload(true);
            })
            .setNeutralButton(shell(ShellLanguage.Key.NOT_NOW),(dialog,which)->{}).show();
        restoreDialog.setOnDismissListener(d->reviewingMumbaiCopies=false);
        restoreDialog.getButton(-1).setEnabled(keepCloud);
        restoreDialog.getButton(-2).setEnabled(keepLocal);
    }
    private String mumbaiCloudSummary(java.util.Map<String,String> save){
        MumbaiDistrict d=MumbaiDistrict.read(save.get(MumbaiProgressCapsule.KEY));if(d==null)return "";
        int built=0,managers=0;for(MumbaiDistrict.Shop shop:d.shops){if(shop.level>0)built++;if(shop.salariedManager)managers++;}
        return "\nMumbai district: "+built+" / 17 businesses · "+money(d.wallet()/100d)+" cash · "+managers+" managers";
    }
    void cloudRestore(java.util.Map<String,String> cloud){cloudRestore(cloud,null);}
    void cloudRestore(java.util.Map<String,String> cloud,MumbaiProgressCapsule.RestoreChoice choice){
        long now=System.currentTimeMillis();
        // Billing may deliver while the dialog is on-screen: compare this phone again before replacing it.
        java.util.Map<String,String> local=SaveCodec.normalize(snapshot(),now);
        if(!CloudMerge.preservesReceipts(cloud,local)){toast(shell(ShellLanguage.Key.RECEIPTS_CONFLICT));return;}
        if(!MumbaiProgressCapsule.compatibleDistrictCopies(local,cloud)&&(choice==null||!choice.matches(local,cloud))){
            toast("Mumbai progress has changed. Neither copy was overwritten.");return;
        }
        if(!saveStore.save(CloudMerge.restored(local,cloud,choice),now)){toast(shell(ShellLanguage.Key.CLOUD_RESTORE_FAILED));return;}setCloudSyncedRev(CloudMerge.rev(cloud));
        // The new save is on disk; stop this screen writing its old state over it, then reload from disk.
        cloudRestoring=true;recreate();
    }
    /** Uploads this phone's save. Never runs before the launch comparison, so a new phone cannot overwrite a cloud save. */
    void cloudUpload(boolean force){
        if(!CloudSave.available()||!CloudSave.signedIn()||cloudBackupPaused()||!cloudReconciled||cloudBusy||cloudRestoring||recoveryBlocked)return;
        long now=System.currentTimeMillis();
        if(!force&&now-cloudLastUpload<300000L)return;
        try{
            java.util.Map<String,String> mine=SaveCodec.normalize(snapshot(),now);
            if(cloudExpected!=null){
                java.util.Map<String,String> previous=SaveCodec.decode(cloudExpected,now);
                boolean keepsDistrict=MumbaiProgressCapsule.doesNotOmitDistrict(mine,previous);
                if(!CloudMerge.preservesReceipts(mine,previous)||!keepsDistrict){
                    cloudReconciled=false;
                    if(force)toast(keepsDistrict?shell(ShellLanguage.Key.RECEIPTS_CONFLICT)
                            :"The cloud backup has Mumbai progress this phone does not have. Nothing was replaced.");
                    return;
                }
            }
            mine.remove(MumbaiProgressCapsule.APPLY_KEY); // local-only restore instruction
            mine.put("rev",Long.toString(now));
            byte[] data=SaveCodec.encode(mine,now);
            cloudLastUpload=now;cloudBusy=true;final long stamp=now;
            CloudSave.upload(this,cloudExpected,data,CloudMerge.summary(mine,cloudDate()),CloudMerge.progressValue(mine),new CloudSave.Result<Boolean>(){
                public void ok(Boolean v){cloudBusy=false;cloudExpected=data;setCloudSyncedRev(stamp);if(force)toast(shell(ShellLanguage.Key.CLOUD_UPDATED));}
                public void fail(String why){cloudBusy=false;cloudReconciled=false;
                    if(CloudMerge.CHANGED.equals(why)){cloudReconcile(true);}
                    else if(force)toast(shell(ShellLanguage.Key.CLOUD_UPDATE_FAILED));
                }
            });
        }catch(java.io.IOException|RuntimeException e){cloudBusy=false;cloudReconciled=false;}
    }
    long cloudSyncedRev(){return getSharedPreferences("bbe_cloud",MODE_PRIVATE).getLong("syncedRev",0);}
    void setCloudSyncedRev(long r){if(r>0)getSharedPreferences("bbe_cloud",MODE_PRIVATE).edit().putLong("syncedRev",r).commit();}
    void cloudSignIn(){
        CloudSave.signIn(this,new CloudSave.Result<Boolean>(){
            public void ok(Boolean signed){if(signed){cloudReconciled=false;cloudReconcile(true);}else toast(shell(ShellLanguage.Key.CLOUD_LOGIN_CANCEL));if(selectedTab==4&&empireView==5)showTab(4);}
            public void fail(String why){toast(shell(ShellLanguage.Key.CLOUD_LOGIN_FAILED));}
        });
    }
    boolean cloudBackupPaused(){return playerPrefs().getBoolean("cloud_backup_paused",false);}
    boolean setCloudBackupPaused(boolean paused){
        // Forget acknowledged remote state before this device can sync again.
        if(!getSharedPreferences("bbe_cloud",MODE_PRIVATE).edit().remove("syncedRev").commit())return false;
        if(!playerPrefs().edit().putBoolean("cloud_backup_paused",paused).commit())return false;
        cloudReconciled=false;cloudExpected=null;cloudLastUpload=0;
        return true;
    }
    void refreshCloudSettings(){if(!isFinishing()&&!isDestroyed()&&selectedTab==4&&empireView==5)showTab(4);}
    void toggleCloudBackup(){
        if(cloudBusy||cloudRestoring){toast(shell(ShellLanguage.Key.BACKUP_WAIT));return;}
        boolean pause=!cloudBackupPaused();
        if(!setCloudBackupPaused(pause)){toast(shell(ShellLanguage.Key.BACKUP_SETTING_FAILED));return;}
        refreshCloudSettings();
        if(!pause)cloudReconcile(true);
    }
    void inspectCloudBackupRemoval(){
        if(!CloudSave.available()||!CloudSave.signedIn()||isFinishing()||isDestroyed())return;
        if(cloudBusy||cloudRestoring){toast(shell(ShellLanguage.Key.BACKUP_WAIT));return;}
        cloudBusy=true;
        CloudSave.inspectBackup(this,new CloudSave.Result<CloudBackupTarget>(){
            public void ok(CloudBackupTarget target){
                if(isFinishing()||isDestroyed()){cloudBusy=false;return;}
                if(target==null){cloudBusy=false;toast(shell(ShellLanguage.Key.BACKUP_NOT_FOUND));return;}
                boolean[] deleting={false};
                android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(MainActivity.this)
                    .setTitle(shell(ShellLanguage.Key.BACKUP_DELETE_QUESTION))
                    .setMessage(String.format(java.util.Locale.ROOT,shell(ShellLanguage.Key.BACKUP_DATE),
                        cloudDate().format(new java.util.Date(target.modifiedAt)))+"\n\n"+shell(ShellLanguage.Key.BACKUP_DELETE_DETAILS))
                    .setNegativeButton(shell(ShellLanguage.Key.CANCEL),null)
                    .setPositiveButton(shell(ShellLanguage.Key.BACKUP_DELETE_CONFIRM),(d,w)->{
                        if(isFinishing()||isDestroyed())return;
                        if(!setCloudBackupPaused(true)){toast(shell(ShellLanguage.Key.BACKUP_PAUSE_FAILED));return;}
                        deleting[0]=true;
                        CloudSave.removeReviewedBackup(MainActivity.this,target,new CloudSave.Result<Boolean>(){
                            public void ok(Boolean deleted){cloudBusy=false;refreshCloudSettings();
                                if(Boolean.TRUE.equals(deleted))toast(shell(ShellLanguage.Key.BACKUP_DELETED));
                                else toast(shell(ShellLanguage.Key.BACKUP_NOT_CONFIRMED));}
                            public void fail(String why){cloudBusy=false;refreshCloudSettings();toast(shell(ShellLanguage.Key.BACKUP_NOT_CONFIRMED));}
                        });
                    }).create();
                dialog.setOnDismissListener(d->{if(!deleting[0])cloudBusy=false;});
                dialog.show();
            }
            public void fail(String why){cloudBusy=false;toast(shell(ShellLanguage.Key.BACKUP_LOOKUP_FAILED));}
        });
    }
    void cloudCard(){
        LinearLayout c=card();add(c,FigmaUi.style(text(shell(ShellLanguage.Key.CLOUD_HEADING),11,GOLD,true),FigmaUi.Style.LABEL_S),6);
        if(!CloudSave.available()){
            line(c,shell(ShellLanguage.Key.CLOUD_REVIEW_LOCAL),MUTED);add(content,c,12);return;
        }
        boolean in=CloudSave.signedIn(),paused=cloudBackupPaused();
        line(c,paused?shell(ShellLanguage.Key.BACKUP_PAUSED)
            :in?shell(ShellLanguage.Key.BACKUP_SIGNED_IN)
            :shell(ShellLanguage.Key.BACKUP_SIGN_IN_HINT),in&&!paused?GREEN:MUTED);
        if(!in)button(c,shell(ShellLanguage.Key.BACKUP_SIGN_IN),this::cloudSignIn);
        else if(!paused)button(c,shell(ShellLanguage.Key.BACKUP_SYNC),()->cloudReconcile(true));
        button(c,paused?shell(ShellLanguage.Key.BACKUP_RESUME):shell(ShellLanguage.Key.BACKUP_PAUSE),this::toggleCloudBackup);
        if(in)button(c,shell(ShellLanguage.Key.BACKUP_DELETE),this::inspectCloudBackupRemoval);
        add(content,c,12);
    }
    void startNewGame(){recoveryBlocked=true;running=false;handler.removeCallbacks(tick);Reminders.cancel(this);saveStore.wipe();prefs.edit().clear().commit();android.content.SharedPreferences.Editor e=playerPrefs().edit();for(String k:PROGRESS_PREFS)e.remove(k);e.commit();android.content.Intent i=new android.content.Intent(this,MainActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();}
    void toggleRow(LinearLayout parent,String title,String sub,String key){toggleRow(parent,title,sub,key,true);}
    void toggleRow(LinearLayout parent,String title,String sub,String key,boolean def){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(56));LinearLayout col=vertical();row.addView(col,new LinearLayout.LayoutParams(0,-2,1));TextView t=FigmaUi.style(text(title,15,WHITE,true),FigmaUi.Style.TITLE_S);add(col,t,2);add(col,FigmaUi.style(text(sub,12,MUTED,false),FigmaUi.Style.BODY_S),0);
        android.widget.Switch sw=new android.widget.Switch(this);sw.setChecked(playerPrefs().getBoolean(key,def));sw.setContentDescription(title);int[][] st={{android.R.attr.state_checked},{}};sw.setThumbTintList(new android.content.res.ColorStateList(st,new int[]{SAFFRON,0xffb8b2a6}));sw.setTrackTintList(new android.content.res.ColorStateList(st,new int[]{0x99f0a23a,0x40888888}));sw.setOnCheckedChangeListener((b,on)->{playerPrefs().edit().putBoolean(key,on).apply();if(key.equals("sound")){Sfx.enabled=on;if(on)Sfx.play(Sfx.COIN);}if(key.equals("lowPower"))applyGraphics();if(key.equals("reminders")&&on)askNotifications();if(key.equals("music")||key.equals("ambience"))Music.set(this,playerPrefs().getBoolean("music",false),playerPrefs().getBoolean("ambience",false));});row.addView(sw);t.setOnClickListener(v->sw.toggle());row.setOnClickListener(v->sw.toggle());parent.addView(row,new LinearLayout.LayoutParams(-1,-2));}
    /** Visible empire: a street that grows with every business you own. */
    int G_INK=FigmaDarkTheme.TEXT,G_CREAM=FigmaDarkTheme.SURFACE,G_SAFFRON=FigmaDarkTheme.PRIMARY,G_TEAL=FigmaUi.SECONDARY;
    CityView cityView;TextView munimLine;String munimShownTip="";long munimShownAt;static final long MUNIM_TIP_MS=6000;
    /** Living City: the Home hero. Plots for all 12 businesses, growth-stage art, coin bubbles, Munim-ji and quick boosts. */
    android.widget.FrameLayout fullMapLayer;android.widget.FrameLayout mapWorthPocket;TextView fullMoney;android.widget.ImageView fullBtn;
    void mapSizeIcon(){if(fullBtn==null)return;boolean full=fullMapLayer!=null;fullBtn.clearColorFilter();fullBtn.setImageDrawable(new MumbaiGlyph(full?"map_collapse":"map_expand",G_INK,false));fullBtn.setContentDescription(full?"Leave full screen":"Show the map full screen");}
    /** Full-screen map: the city card is lifted out of the page into a layer that covers the screen; the system bars hide too. */
    @SuppressWarnings("deprecation") void enterFullMap(){
        if(fullMapLayer!=null||cityView==null||root==null||!(cityView.getParent() instanceof android.widget.FrameLayout))return;
        android.widget.FrameLayout f=(android.widget.FrameLayout)cityView.getParent();
        if(f.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)f.getParent()).removeView(f);
        fullMapLayer=new android.widget.FrameLayout(this);fullMapLayer.setBackgroundColor(0xff000000);
        android.widget.FrameLayout.LayoutParams mapLp=new android.widget.FrameLayout.LayoutParams(-1,-1);
        cityView.setLayoutParams(mapLp);cityView.setFill(true);
        fullMapLayer.addView(f,new android.widget.FrameLayout.LayoutParams(-1,-1));
        if(mapWorthPocket!=null){
            fullMoney=gameText("",15,G_INK,true);fullMoney.setFocusable(true);
            fullMoney.setOnClickListener(v->netWorthSheet());fullMoney.setGravity(Gravity.CENTER);
            fullMoney.setPadding(dp(8),dp(4),dp(8),dp(4));fullMoney.setBackground(gamePanel(18));
            fullMoney.setMaxLines(2);fullMoney.setTextSize(12);FigmaUi.fitWidth(fullMoney,8);
            updateHeader();
            mapWorthPocket.addView(fullMoney,new android.widget.FrameLayout.LayoutParams(-1,dp(48),Gravity.CENTER));
        }
        mapSizeIcon();
        addContentView(fullMapLayer,new android.view.ViewGroup.LayoutParams(-1,-1));root.setVisibility(View.GONE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }
    @SuppressWarnings("deprecation") void exitFullMap(boolean rebuild){
        if(fullMapLayer==null)return;
        if(fullMapLayer.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)fullMapLayer.getParent()).removeView(fullMapLayer);
        fullMapLayer=null;fullMoney=null;mapWorthPocket=null;fullBtn=null;root.setVisibility(View.VISIBLE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);if(!FigmaDarkTheme.dark)lightSystemBars();
        if(rebuild)showTab(0);
    }
    /** The home map card is this much taller than the painted map's own proportions; the town is scaled up to fill it. */
    static final float CITY_TALL=1.25f;
    void cityCard(){android.widget.FrameLayout f=new android.widget.FrameLayout(this);boolean edge=false;GradientDrawable bg=shape(0xffe6cfa6,20);f.setBackground(bg);f.setClipToOutline(true);
        cityView=new CityView(this);cityView.host=cityHost;cityView.focusFirst=preKirana();int[] crowd=new int[owned.length];for(int k=0;k<crowd.length;k++)crowd[k]=Math.min(6,simulation.upgrades[k]/3);cityView.setStaff(crowd);cityView.set(owned,cityBuildable(),cityClosed(),false);boolean[] cons=new boolean[CityView.LOTS];for(int j=0;j<cons.length&&j<owned.length;j++)cons[j]=building(j);cityView.setConstruction(cons);syncPlots();cityView.festival=tutorialActive()?-1:festivalNow();cityView.neighbourhood=neighbourhoodLevel();neighbourhoodCelebrate();{int tl=tutorialActive()?tutorialLot():-1;boolean placed=tl>=0&&tl<plotOf.length&&plotOf[tl]>=0;cityView.highlightLot=placed?tl:-1;cityView.highlightPlot=tl>=0&&!placed?cityView.freePlot():-1;}for(int j=0;j<CityView.LOTS;j++){if(freshClosed[j]){freshClosed[j]=false;cityView.markClosed(j);}if(freshReopened[j]){freshReopened[j]=false;final int b=j;cityView.post(()->cityView.markReopened(b));}}
        cityView.setHeadquartersStage(headquartersStage(empireTier(cash+assets())));
        cityView.setHeadquartersLabel(shell(ShellLanguage.Key.HEADQUARTERS));
        int types=typesOwned();cityView.setContentDescription("Mumbai city: "+types+" of "+NAMES.length+" businesses built. Tap a building to open it, or an empty plot to build.");
        cityView.setFill(true);int cardW=getResources().getDisplayMetrics().widthPixels-dp(32);
        boolean guide=tutorialActive();
        int mapHeight=Math.round(cardW*CityView.ASPECT*CITY_TALL);
        final android.content.res.Configuration config=getResources().getConfiguration();
        final boolean stockGoal=starterSupplyGoal();
        if((guide||stockGoal)&&config.orientation!=android.content.res.Configuration.ORIENTATION_LANDSCAPE){
            // The stock objective is still visible when players skip the tutorial or rejoin an old save.
            int budget=(stockGoal?402:312)+Math.round((stockGoal?112:84)*Math.max(0,config.fontScale-1f));
            mapHeight=dp(Math.max(stockGoal?140:168,Math.min(600,config.screenHeightDp-budget)));
        }else if(config.orientation!=android.content.res.Configuration.ORIENTATION_LANDSCAPE){
            mapHeight=Math.min(mapHeight,dp(Math.max(165,config.screenHeightDp-352)));
        }
        android.widget.FrameLayout.LayoutParams mapLp=new android.widget.FrameLayout.LayoutParams(-1,mapHeight);
        f.addView(cityView,mapLp);
        // Draw continuous map art beneath the controls; only the controls themselves take taps.
        LinearLayout tools=new LinearLayout(this);tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.setPadding(dp(9),0,dp(9),0);
        View helper=advisor(f,munimTip());
        int helperWidth=helper==null?0:52;
        if(helper!=null)tools.addView(helper,new LinearLayout.LayoutParams(dp(helperWidth),dp(52)));
        mapWorthPocket=new android.widget.FrameLayout(this);
        LinearLayout.LayoutParams middle=new LinearLayout.LayoutParams(0,dp(52),1);
        middle.setMarginStart(dp(8));middle.setMarginEnd(dp(8));tools.addView(mapWorthPocket,middle);
        TextView city=gameText(shell(ShellLanguage.Key.CITY_MUMBAI)+" ▾",13,G_INK,true);city.setGravity(Gravity.CENTER);city.setBackground(IvoryEnamel.inset(this,false));
        city.setContentDescription(shellFormat(ShellLanguage.Key.OPEN_CITIES,shell(ShellLanguage.Key.CITY_MUMBAI)));
        city.setFocusable(true);if(android.os.Build.VERSION.SDK_INT>=26)city.setTooltipText(shell(ShellLanguage.Key.YOUR_CITIES));
        city.setOnClickListener(v->{buzz(v);citySelectionSheet();});
        city.setMinWidth(0);city.setEllipsize(android.text.TextUtils.TruncateAt.END);FigmaUi.fitWidth(city,9);
        tools.addView(city,new LinearLayout.LayoutParams(dp(96),dp(48)));
        android.widget.FrameLayout.LayoutParams toolLp=new android.widget.FrameLayout.LayoutParams(-1,dp(52),Gravity.TOP);
        toolLp.topMargin=dp(8);f.addView(tools,toolLp);
        cityView.refreshSupplyWarnings();
        // One enlarge button (pinch still zooms): bottom-right of the city; it shows the collapse icon while the map is full screen.
        LinearLayout zc=vertical();zc.setGravity(Gravity.END);fullBtn=new android.widget.ImageView(this);mapSizeIcon();fullBtn.setFocusable(true);fullBtn.setBackground(shape(G_CREAM,22));fullBtn.setAlpha(.9f);fullBtn.setPadding(dp(9),dp(9),dp(9),dp(9));fullBtn.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);fullBtn.setOnClickListener(v->{buzz(v);if(fullMapLayer==null)enterFullMap();else exitFullMap(true);});zc.addView(fullBtn,new LinearLayout.LayoutParams(dp(CityView.MAP_RESIZE_SIZE),dp(CityView.MAP_RESIZE_SIZE)));
        android.widget.FrameLayout.LayoutParams zlp=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.END);zlp.setMargins(0,0,dp(CityView.MAP_RESIZE_MARGIN),dp(CityView.MAP_RESIZE_MARGIN));f.addView(zc,zlp);
        if(edge){LinearLayout.LayoutParams flp=new LinearLayout.LayoutParams(-1,-2);flp.leftMargin=-dp(16);flp.rightMargin=-dp(16);flp.topMargin=-dp(13);flp.bottomMargin=dp(10);content.addView(f,flp);}else add(content,f,guide?9:16);
        if(guide){
            View objective=tutorialStep()==0?chaiMission():starterSupplyGoal()?kiranaSupplyGoal(true):firstSessionCard(true);
            objective.setTag(HOME_OBJECTIVE_TAG);
            add(content,objective,10);
        }
        // Celebrate buildings that reached a new look since the city was last seen.
        int[] seen=cityStages();boolean changed=false;int opening=0;for(int j=0;j<owned.length&&j<CityView.LOTS;j++)if(seen[j]==0&&CityArt.stage(owned[j])>0)opening++;final boolean single=opening==1;for(int j=0;j<owned.length&&j<CityView.LOTS;j++){int st=CityArt.stage(owned[j]);if(st>seen[j]){final int b=j,old=seen[j];seen[j]=st;changed=true;cityView.post(()->{if(old==0){if(single)cityView.grandOpening(b);else cityView.markBuilt(b);Sfx.play(Sfx.FANFARE);toast("Your "+NAMES[b]+" is open for business!");}else{cityView.celebrate(b);Sfx.play(Sfx.FANFARE);toast(CityArt.STAGE_NAMES[b][Math.max(0,old-1)]+" grew into a "+CityArt.stageName(b,owned[b])+"!");}});}else if(st<seen[j]){seen[j]=st;changed=true;}}
        if(changed)playerPrefs().edit().putString("cityStages",joinInts(seen)).apply();}
    int[] cityStages(){int[] out=new int[CityView.LOTS];String v=playerPrefs().getString("cityStages",null);if(v==null){for(int j=0;j<out.length&&j<owned.length;j++)out[j]=CityArt.stage(owned[j]);playerPrefs().edit().putString("cityStages",joinInts(out)).apply();return out;}String[] p=v.split(",");for(int j=0;j<out.length&&j<p.length;j++)try{out[j]=Math.max(0,Math.min(4,Integer.parseInt(p[j].trim())));}catch(NumberFormatException ignored){}return out;}
    static String joinInts(int[] a){StringBuilder b=new StringBuilder();for(int i=0;i<a.length;i++){if(i>0)b.append(',');b.append(a[i]);}return b.toString();}
    boolean[] cityBuildable(){boolean[] b=new boolean[CityView.LOTS];for(int j=0;j<b.length&&j<owned.length;j++)b[j]=owned[j]==0&&!building(j)&&licensed(j)&&level()>=LEVEL_REQ[j]&&cash>=COST[j];return b;}
    double bubbleValue(int j){if(supplyTrial())return 0;return Math.max(1,Math.max(0,businessNet(j))*prestigeBonus()*Boost.factor(simulation.boostSeconds)*15);}
    final CityView.Host cityHost=new CityView.Host(){
        public void lotTapped(int j){if(j>=owned.length)return;buzz(root);if(building(j)){constructionSheet(j);return;}if(owned[j]==0&&!licensed(j)){licenceSheet(j);return;}if(owned[j]>0&&taxSuspended(j)&&!supplyTrial()){showTab(4);openEmpire(6);}else if(owned[j]>0)openBusiness(j);else if(level()<LEVEL_REQ[j])toast(NAMES[j]+" unlocks at level "+LEVEL_REQ[j]);else buySheet(j);}
        public void bubbleCollected(int j){if(supplyTrial()||j>=owned.length||owned[j]<=0||taxSuspended(j))return;playerPrefs().edit().putBoolean("tutCoin",true).apply();double v=bubbleValue(j);cash=Simulation.safe(cash+v);ledgerFlow(v,false);simulation.runEarned=Simulation.safe(simulation.runEarned+v);floatText(moneyView,"+"+money(v),GREEN);buzz(root);updateHeader();save();}
        public double bubbleValue(int j){return j<owned.length?MainActivity.this.bubbleValue(j):0;}
        public boolean supplyWarning(int j){
            return supplyTrial()&&j>=0&&j<owned.length&&owned[j]>0
                &&!building(j)&&!taxSuspended(j)&&supplies.available(j,owned[j])<=0;
        }
        public String lotLabel(int j){if(j>=owned.length||owned[j]>0)return null;if(building(j))return FigmaUi.duration(Math.max(1,Construction.remainingMs(simulation.building[j],simulation.buildUntil[j],System.currentTimeMillis())/1000+1));return null;}
        public String plotLabel(){int j=nextToBuild();if(j<0)return null;if(level()<LEVEL_REQ[j])return "Lv "+LEVEL_REQ[j];if(!licensed(j))return "Licence "+licenceRep()+"/"+Construction.licenceNeed(j);return "Build "+money(COST[j]);}
        public void plotTapped(int p){if(cityView==null||!cityView.plotFree(p))return;buzz(root);pendingPlot=p;pickBusinessFor(p);}
        public void headquartersTapped(){
            final double worth=cash+assets();final int tier=empireTier(worth);
            buzz(root);hqSheet(headquartersStage(tier),tier,worth);
        }
        public String money(double v){return MainActivity.this.money(v);}
        public String personTapped(){return tipFromPerson();}};
    // ---- Ask Munim-ji: offline helper + one-time tips the first time a feature is opened ----
    interface QSend{void send(String q);}
    MunimBrain.Facts munimFacts(){MunimBrain.Facts f=new MunimBrain.Facts();long now=System.currentTimeMillis();f.cash=cash;f.savings=simulation.savings;f.debt=simulation.debt;f.level=level();f.typesOwned=typesOwned();f.totalTypes=owned.length;f.city=cityName();f.stockedSales=supplyTrial();f.adFree=adFree();f.offlineHours=offlineCap()/3600;f.cloudAvailable=CloudSave.available();f.cloudSignedIn=CloudSave.signedIn();f.cloudPaused=cloudBackupPaused();
        for(int j=0;j<owned.length;j++){if(owned[j]<=0)continue;if(simulation.managers[j]>0)f.managers++;int st=simulation.tax.status(j,now);if(taxSuspended(j))f.taxClosed++;else if(st==Tax.OVERDUE)f.taxOverdue++;else if(st==Tax.DUE)f.taxDue++;}
        int nj=nextToBuild();if(nj>=0){f.nextName=NAMES[nj];f.nextCost=COST[nj];f.canAffordNext=cash>=COST[nj]&&level()>=LEVEL_REQ[nj]&&licensed(nj);}
        f.boostActive=simulation.boostSeconds>0;f.worth=cash+assets();f.stage=revealStage();return f;}
    void runMunimAction(String a){if(a==null)return;try{if(a.startsWith("tab:"))showTab(Integer.parseInt(a.substring(4)));else if(a.startsWith("empire:"))openEmpire(Integer.parseInt(a.substring(7)));}catch(NumberFormatException e){}}
    /** One-time Munim-ji tip the first time Market, Properties, Luxury, Tax or Bank opens (never during the tutorial). */
    void featureTip(String key,String title,String question){if(tutorialActive()||preKirana()||typesOwned()==0||playerPrefs().getBoolean("tip_"+key,false))return;playerPrefs().edit().putBoolean("tip_"+key,true).apply();
        final MunimBrain.Answer a=MunimBrain.ask(question,munimFacts(),v->money(v));handler.post(()->{if(isFinishing())return;android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            LinearLayout s=vertical();s.setPadding(dp(20),dp(12),dp(20),dp(20));
            LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);head.addView(munimPortrait(56),new LinearLayout.LayoutParams(dp(56),dp(56)));TextView t=FigmaUi.style(text(title,19,WHITE,true),FigmaUi.Style.TITLE_M);t.setTextSize(19);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(0,-2,1);tl.leftMargin=dp(12);head.addView(t,tl);s.addView(head);
            TextView body=FigmaUi.style(text(a.text,15,WHITE,false),FigmaUi.Style.BODY_S);body.setTextSize(15);body.setLineSpacing(0,1.1f);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2);bl.topMargin=dp(14);s.addView(body,bl);
            LinearLayout row=new LinearLayout(this);TextView got=pillButton("Got it",SAFFRON,FigmaUi.ON_ACCENT,()->d.dismiss());TextView ask=pillButton("Ask Munim-ji",PANEL2,GOLD,()->{d.dismiss();askMunim();});LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(0,dp(48),1);row.addView(ask,gl);LinearLayout.LayoutParams gl2=new LinearLayout.LayoutParams(0,dp(48),1);gl2.leftMargin=dp(10);row.addView(got,gl2);LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(-1,-2);rl.topMargin=dp(18);s.addView(row,rl);
            showEnamelSheet(d,s,false);});}
    /** The chat sheet: question chips, a typed question box, and Munim-ji's answers with a shortcut button. */
    void askMunim(){final android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout s=vertical();s.setPadding(dp(16),dp(12),dp(16),dp(12));
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);head.addView(munimPortrait(48),new LinearLayout.LayoutParams(dp(48),dp(48)));LinearLayout hc=vertical();hc.addView(FigmaUi.style(text("Ask Munim-ji",18,WHITE,true),FigmaUi.Style.TITLE_M));hc.addView(FigmaUi.style(text("Your accountant · works offline",12,MUTED,false),FigmaUi.Style.BODY_S));LinearLayout.LayoutParams hcl=new LinearLayout.LayoutParams(0,-2,1);hcl.leftMargin=dp(10);head.addView(hc,hcl);
        TextView close=FigmaUi.style(text("Close",14,GOLD,true),FigmaUi.Style.TITLE_S);close.setMinHeight(dp(48));close.setGravity(Gravity.CENTER);close.setOnClickListener(v->d.dismiss());head.addView(close);s.addView(head);
        final LinearLayout chat=vertical();final android.widget.ScrollView sv=new android.widget.ScrollView(this);sv.addView(chat);LinearLayout.LayoutParams svl=new LinearLayout.LayoutParams(-1,dp(300));svl.topMargin=dp(8);s.addView(sv,svl);
        final QSend[] send=new QSend[1];final MunimBrain.Session ses=new MunimBrain.Session();
        send[0]=q->{String qq=q==null?"":q.trim();if(qq.isEmpty())return;TextView me=FigmaUi.style(text(qq,14,FigmaUi.ON_ACCENT,false),FigmaUi.Style.BODY_S);me.setTextSize(14);me.setPadding(dp(12),dp(8),dp(12),dp(8));me.setBackground(shape(SAFFRON,16));LinearLayout.LayoutParams ml=new LinearLayout.LayoutParams(-2,-2);ml.gravity=Gravity.END;ml.topMargin=dp(8);ml.leftMargin=dp(48);chat.addView(me,ml);
            final MunimBrain.Answer a=MunimBrain.ask(qq,munimFacts(),v->money(v),ses);LinearLayout box=vertical();box.setPadding(dp(12),dp(8),dp(12),dp(10));box.setBackground(shape(PANEL2,16));TextView at=FigmaUi.style(text(a.text,14,WHITE,false),FigmaUi.Style.BODY_S);at.setTextSize(14);at.setLineSpacing(0,1.1f);box.addView(at);
            if(a.action!=null){TextView go=pillButton(a.actionLabel==null?"Open":a.actionLabel,SAFFRON,FigmaUi.ON_ACCENT,()->{d.dismiss();runMunimAction(a.action);});LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-2,dp(40));gl.topMargin=dp(8);box.addView(go,gl);}
            {final String sent=qq;boolean missed=a.topic.isEmpty()&&a.suggestions.length>0;TextView fb=FigmaUi.style(text(missed?"I did not understand? Send this question to the developer ›":"Wrong answer? Tell the developer ›",12,GOLD,true),FigmaUi.Style.LABEL_S);fb.setMinHeight(dp(44));fb.setGravity(Gravity.CENTER_VERTICAL);fb.setOnClickListener(v->{try{android.content.Intent it=new android.content.Intent(android.content.Intent.ACTION_SEND);it.setType("text/plain");it.putExtra(android.content.Intent.EXTRA_SUBJECT,"Gully Tycoon: Munim-ji question");it.putExtra(android.content.Intent.EXTRA_TEXT,"Munim-ji could not answer this well:\n\n"+sent+"\n\n(Game "+BuildConfig.VERSION_NAME+")");startActivity(android.content.Intent.createChooser(it,"Send this question"));}catch(Exception e){toast("No app to send with");}});box.addView(fb);}
            LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2);bl.topMargin=dp(8);bl.rightMargin=dp(24);chat.addView(box,bl);
            if(a.suggestions.length>0){android.widget.HorizontalScrollView sh=new android.widget.HorizontalScrollView(this);sh.setHorizontalScrollBarEnabled(false);LinearLayout sr=new LinearLayout(this);for(final String sg:a.suggestions){TextView c=FigmaUi.style(text(sg,12,GOLD,true),FigmaUi.Style.LABEL_M);c.setGravity(Gravity.CENTER);c.setPadding(dp(12),0,dp(12),0);c.setBackground(shape(PANEL2,18));c.setOnClickListener(v->send[0].send(sg));LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-2,dp(36));cl.rightMargin=dp(6);sr.addView(c,cl);}sh.addView(sr);LinearLayout.LayoutParams shl=new LinearLayout.LayoutParams(-1,-2);shl.topMargin=dp(6);chat.addView(sh,shl);}
            sv.post(()->sv.fullScroll(View.FOCUS_DOWN));};
        // Opening line
        TextView hi=FigmaUi.style(text("Namaste, Seth! Ask me anything about your empire — tap a question or type your own, in English or Hinglish.",14,WHITE,false),FigmaUi.Style.BODY_S);hi.setTextSize(14);hi.setPadding(dp(12),dp(8),dp(12),dp(10));hi.setBackground(shape(PANEL2,16));LinearLayout.LayoutParams hil=new LinearLayout.LayoutParams(-1,-2);hil.topMargin=dp(4);hil.rightMargin=dp(24);chat.addView(hi,hil);
        android.widget.HorizontalScrollView hs=new android.widget.HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);LinearLayout chips=new LinearLayout(this);for(final String c:MunimBrain.CHIPS){TextView ch=FigmaUi.style(text(c,13,GOLD,true),FigmaUi.Style.LABEL_M);ch.setGravity(Gravity.CENTER);ch.setMinHeight(dp(40));ch.setPadding(dp(14),0,dp(14),0);ch.setBackground(shape(PANEL2,20));ch.setOnClickListener(v->send[0].send(c));LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-2,dp(40));cl.rightMargin=dp(8);chips.addView(ch,cl);}hs.addView(chips);LinearLayout.LayoutParams hsl=new LinearLayout.LayoutParams(-1,-2);hsl.topMargin=dp(8);s.addView(hs,hsl);
        LinearLayout inputRow=new LinearLayout(this);inputRow.setGravity(Gravity.CENTER_VERTICAL);final android.widget.EditText in=new android.widget.EditText(this);in.setHint("Type your question…");in.setHintTextColor(MUTED);in.setTextColor(WHITE);in.setTextSize(15);in.setSingleLine(true);in.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);in.setBackground(shape(PANEL2,22));in.setPadding(dp(16),0,dp(16),0);in.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(120)});in.setContentDescription("Type your question for Munim-ji");
        final Runnable submit=()->{String q=in.getText().toString();in.setText("");send[0].send(q);};
        in.setOnEditorActionListener((v,a,e)->{submit.run();return true;});
        inputRow.addView(in,new LinearLayout.LayoutParams(0,dp(48),1));TextView sendBtn=pillButton("Send",SAFFRON,FigmaUi.ON_ACCENT,submit);LinearLayout.LayoutParams sbl=new LinearLayout.LayoutParams(dp(72),dp(48));sbl.leftMargin=dp(8);inputRow.addView(sendBtn,sbl);LinearLayout.LayoutParams irl=new LinearLayout.LayoutParams(-1,-2);irl.topMargin=dp(10);s.addView(inputRow,irl);
        showEnamelSheet(d,s,false);}
    // ---- Wide map: which business stands on which plot (saved in the player profile) ----
    int[] plotOf;int pendingPlot=-1;
    /** First business, in game order, that is neither built nor under construction (-1 when all are placed). */
    int nextToBuild(){for(int j=0;j<owned.length&&j<CityView.LOTS;j++)if(owned[j]==0&&!building(j))return j;return -1;}
    void syncPlots(){if(cityView==null)return;if(plotOf==null){plotOf=new int[CityView.LOTS];java.util.Arrays.fill(plotOf,-1);String sv=playerPrefs().getString("plotOf","");if(!sv.isEmpty()){String[] a=sv.split(",");for(int k=0;k<a.length&&k<plotOf.length;k++)try{plotOf[k]=Integer.parseInt(a[k].trim());}catch(Exception e){}}}
        int[] previous=plotOf.clone();
        boolean[] active=new boolean[plotOf.length];
        for(int j=0;j<active.length;j++)active[j]=j<owned.length&&(owned[j]>0||building(j));
        pendingPlot=CityView.assignBusinessPlots(plotOf,active,pendingPlot);
        if(!java.util.Arrays.equals(previous,plotOf))playerPrefs().edit().putString("plotOf",joinInts(plotOf)).apply();
        cityView.setPlots(plotOf);}
    /** Tap on an empty plot: pick what to build there (straight to the purchase sheet when only one choice exists). */
    void pickBusinessFor(int plot){java.util.List<Integer> opts=new java.util.ArrayList<>();for(int j=0;j<owned.length&&j<CityView.LOTS;j++)if(owned[j]==0&&!building(j))opts.add(j);
        if(opts.isEmpty()){toast("Every business is built. Upgrade them to earn more!");return;}
        if(tutorialActive()){int t=tutorialLot();if(t>=0&&opts.contains(t)){startBuild(t);return;}}
        if(opts.size()==1){startBuild(opts.get(0));return;}
        android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout s=vertical();s.setPadding(dp(20),dp(10),dp(20),dp(20));
        View handle=new View(this);handle.setBackground(shape(FigmaDarkTheme.dark?0xff9c7658:0xffbf9260,3));LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(dp(36),dp(4));hl.bottomMargin=dp(14);hl.gravity=Gravity.CENTER_HORIZONTAL;s.addView(handle,hl);
        TextView t=FigmaUi.style(text("What will you build here?",20,WHITE,true),FigmaUi.Style.TITLE_M);sheetTitle(t,22);s.addView(t,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout list=vertical();
        for(final int j:opts){boolean locked=level()<LEVEL_REQ[j]||!licensed(j);LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(10),dp(8),dp(12),dp(8));row.setBackground(shape(PANEL2,16));row.setMinimumHeight(dp(56));
            row.addView(industryTile(j,40,20),new LinearLayout.LayoutParams(dp(40),dp(40)));
            LinearLayout col=vertical();col.addView(FigmaUi.style(text(NAMES[j],15,locked?MUTED:WHITE,true),FigmaUi.Style.TITLE_S));col.addView(FigmaUi.style(text(GameContent.INDUSTRIES[industryOf(j)],12,MUTED,false),FigmaUi.Style.BODY_S));LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(0,-2,1);cl.leftMargin=dp(12);row.addView(col,cl);
            String tag=level()<LEVEL_REQ[j]?"Lv "+LEVEL_REQ[j]:!licensed(j)?"Licence":money(COST[j]);row.addView(FigmaUi.style(text(tag,14,locked?MUTED:GOLD,true),FigmaUi.Style.NUMBER_M));
            row.setOnClickListener(v->{d.dismiss();startBuild(j);});LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(-1,-2);rl.topMargin=dp(8);list.addView(row,rl);}
        LinearLayout.LayoutParams svl=new LinearLayout.LayoutParams(-1,-2);svl.topMargin=dp(12);s.addView(list,svl);
        TextView cancel=FigmaUi.style(text("Cancel",15,GOLD,true),FigmaUi.Style.TITLE_S);cancel.setGravity(Gravity.CENTER);cancel.setMinHeight(dp(48));cancel.setOnClickListener(v->{d.dismiss();pendingPlot=-1;});s.addView(cancel,new LinearLayout.LayoutParams(-1,-2));
        showEnamelSheet(d,s,false);}
    /** Same rules as tapping an unbuilt business in the old city: licence, level, then the purchase sheet. */
    void startBuild(int j){if(!licensed(j)){licenceSheet(j);return;}if(!simulation.progress.canBuild(j,progressFacts())){gateBlocked(j);toast(NAMES[j]+" needs more of your empire first. See the Empire roadmap.");return;}if(level()<LEVEL_REQ[j]){toast(NAMES[j]+" unlocks at level "+LEVEL_REQ[j]);return;}buySheet(j);}
    // ---- Taxes (approved rules in Tax) ----
    long offlineStart,offlineEnd;boolean payAllInFlight;final boolean[] wasSuspended=new boolean[GameContent.BUSINESS_NAMES.length],freshClosed=new boolean[GameContent.BUSINESS_NAMES.length],freshReopened=new boolean[GameContent.BUSINESS_NAMES.length];
    boolean taxSuspended(int j){return j<owned.length&&owned[j]>0&&simulation.tax.suspended(j,System.currentTimeMillis());}
    double activeShare(int i){if(offlineEnd>offlineStart)return simulation.tax.activeFraction(i,offlineStart,offlineEnd);return taxSuspended(i)?0:1;}
    boolean[] cityClosed(){boolean[] c=new boolean[CityView.LOTS];for(int j=0;j<c.length&&j<owned.length;j++)c[j]=taxSuspended(j);return c;}
    int worstTaxStatus(long now){int w=Tax.NONE;for(int j=0;j<owned.length;j++)if(owned[j]>0)w=Math.max(w,simulation.tax.status(j,now));return w;}
    void closedToast(int j){toast(NAMES[j]+" is closed until its taxes are paid");}
    /** Accrues taxable profit (positive net only, at the rate actually earned) and issues due bills; announces new bills and closures. */
    boolean taxInit;
    void accrueTaxes(double seconds,boolean offline,long now){if(!taxInit){taxInit=true;for(int i=0;i<owned.length&&i<wasSuspended.length;i++)wasSuspended[i]=owned[i]>0&&simulation.tax.suspended(i,now);}double bonus=prestigeBonus();for(int i=0;i<owned.length;i++){if(owned[i]<=0)continue;double net=(simulation.businessGross(i,RATE[i],owned[i])*supplyShare(i,offline?activeShare(i):(taxSuspended(i)?0:1))-simulation.businessCosts(i,RATE[i],owned[i])*supplyShare(i,1))*bonus;net*=offline?offlineBusinessEfficiency(i):Boost.factor(simulation.boostSeconds);simulation.tax.accrue(i,net,seconds);}
        boolean[] billed=simulation.tax.issue(owned,now);if(isPremium()&&playerPrefs().getBoolean("taxAutopay",true))autoPayTaxes(now,billed);int n=0;double amt=0;for(int i=0;i<billed.length;i++)if(billed[i]){n++;amt+=simulation.tax.owed(i,now);}if(n>0){Sfx.play(Sfx.TAX);toast("Tax bill"+(n>1?"s":"")+": "+money(amt)+" due within 72 hours");}
        boolean changed=false;for(int i=0;i<owned.length&&i<wasSuspended.length;i++){boolean s=owned[i]>0&&simulation.tax.suspended(i,now);if(s&&!wasSuspended[i]){freshClosed[i]=true;changed=true;Sfx.play(Sfx.CLOSE);toast(NAMES[i]+" closed: tax unpaid for 72 h past its deadline");}wasSuspended[i]=s;}
        if(changed&&selectedTab==0&&cityView!=null){cityView.set(owned,cityBuildable(),cityClosed(),cityView.night);syncPlots();for(int i=0;i<freshClosed.length;i++)if(freshClosed[i]){freshClosed[i]=false;cityView.markClosed(i);}}}
    /** Pays one business's full tax (original + late fee + interest). No ad needed. */
    /** Seth Pass (monthly). Mirrors Google Play: set by a purchase, refreshed from Play on every start. */
    boolean isPremium(){return playerPrefs().getBoolean("premium",false);}
    /** Premium auto-pay: settles every bill the wallet can cover, oldest business first; leaves the rest for the player. */
    private static final ShellLanguage.Key[] TAX_CATEGORY_COPY={ShellLanguage.Key.TAX_SMALL,ShellLanguage.Key.TAX_MEDIUM,
        ShellLanguage.Key.TAX_LARGE,ShellLanguage.Key.TAX_CORPORATE};
    String taxCategoryCopy(int category){return shell(TAX_CATEGORY_COPY[category]);}
    void autoPayTaxes(long now,boolean[] billed){double paidAll=0;int n=0;for(int j=0;j<owned.length;j++){double owe=simulation.tax.owed(j,now);if(owe<=0||cash+1e-9<owe)continue;simulation.taxOnTime+=simulation.tax.onTimeBills(j,now);boolean wasClosed=simulation.tax.suspended(j,now);double paid=simulation.tax.settle(j,now);cash=Simulation.safe(Math.max(0,cash-paid));ledger("Tax and bills");simulation.taxPaid=Simulation.safe(simulation.taxPaid+paid);logTax(NAMES[j],paid,now);wasSuspended[j]=false;if(wasClosed)freshReopened[j]=true;if(billed!=null&&j<billed.length)billed[j]=false;paidAll+=paid;n++;}
        if(n>0){toast(shellFormat(ShellLanguage.Key.TAX_AUTOPAID,money(paidAll)));save();}}
    boolean payTax(int j){settle();long now=System.currentTimeMillis();double owe=simulation.tax.owed(j,now);if(owe<=0)return false;if(cash+1e-9<owe){toast(shellFormat(ShellLanguage.Key.TAX_NEED,money(owe)));return false;}simulation.taxOnTime+=simulation.tax.onTimeBills(j,now);boolean wasClosed=simulation.tax.suspended(j,now);double paid=simulation.tax.settle(j,now);cash=Simulation.safe(Math.max(0,cash-paid));ledger("Tax and bills");simulation.taxPaid=Simulation.safe(simulation.taxPaid+paid);logTax(NAMES[j],paid,now);wasSuspended[j]=false;if(wasClosed&&owned[j]>0){freshReopened[j]=true;Sfx.play(Sfx.RESTORE);toast(shellFormat(ShellLanguage.Key.TAX_BUSINESS_OPEN,NAMES[j]));}else Sfx.play(Sfx.BUY);save();return true;}
    /** Pays one bill in full (partial payment of a business's tax). The business reopens only if no remaining bill is more than 72 h overdue. */
    boolean payBill(int j,int k){settle();long now=System.currentTimeMillis();double owe=simulation.tax.billOwed(j,k,now);if(owe<=0)return false;if(cash+1e-9<owe){toast(shellFormat(ShellLanguage.Key.TAX_NEED_BILL,money(owe)));return false;}if(simulation.tax.billStatus(j,k,now)==Tax.DUE)simulation.taxOnTime++;boolean wasClosed=simulation.tax.suspended(j,now);double paid=simulation.tax.settleBill(j,k,now);cash=Simulation.safe(Math.max(0,cash-paid));ledger("Tax and bills");simulation.taxPaid=Simulation.safe(simulation.taxPaid+paid);logTax(NAMES[j],paid,now);boolean still=simulation.tax.suspended(j,now);wasSuspended[j]=still;if(wasClosed&&!still&&owned[j]>0){freshReopened[j]=true;Sfx.play(Sfx.RESTORE);toast(shellFormat(ShellLanguage.Key.TAX_BUSINESS_OPEN,NAMES[j]));}else{Sfx.play(Sfx.BUY);if(still)toast(shellFormat(ShellLanguage.Key.TAX_STILL_CLOSED,NAMES[j]));}save();return true;}
    String billLine(int j,int k,long now){long issued=simulation.tax.issuedAt[j][k];int st=simulation.tax.billStatus(j,k,now);String date=new java.text.SimpleDateFormat("d MMM",Locale.US).format(new java.util.Date(issued));double fee=simulation.tax.billFee(j,k,now),in=simulation.tax.billInterest(j,k,now);String due=st==Tax.DUE?shellFormat(ShellLanguage.Key.TAX_BILL_IN,FigmaUi.duration(Math.max(0,(Tax.dueAt(issued)-now)/1000))):st==Tax.SUSPENDED?shell(ShellLanguage.Key.TAX_LATE_LONG):shellFormat(ShellLanguage.Key.TAX_LATE_TIME,FigmaUi.duration(Math.max(0,Tax.overdueBy(issued,now)/1000)));return shellFormat(ShellLanguage.Key.TAX_BILL_LINE,date,due,money(simulation.tax.principal[j][k]))+(fee>0?shellFormat(ShellLanguage.Key.TAX_FEE_PART,money(fee)):"")+(in>0?shellFormat(ShellLanguage.Key.TAX_INTEREST_PART,money(in)):"");}
    /** Pay All: one completed rewarded ad, then the full outstanding amount, re-checked after the reward. */
    void payAllTaxes(){if(payAllInFlight)return;settle();long now=System.currentTimeMillis();double total=simulation.tax.totalOwed(now);if(total<=0){toast(shell(ShellLanguage.Key.TAX_NONE));return;}if(cash+1e-9<total){toast(shellFormat(ShellLanguage.Key.TAX_NEED_ALL,money(total)));return;}if(!adReady()){toast(shell(ShellLanguage.Key.TAX_NO_AD));return;}payAllInFlight=true;
        showAd(new Ads.Reward(){public void granted(){try{if(!payAllInFlight)return;settle();long n2=System.currentTimeMillis();double t2=simulation.tax.totalOwed(n2);if(t2<=0)return;if(cash+1e-9<t2){toast(shellFormat(ShellLanguage.Key.TAX_NO_CASH,money(t2)));return;}int reopened=0;double paid=0;for(int j=0;j<owned.length;j++){if(simulation.tax.owed(j,n2)<=0)continue;simulation.taxOnTime+=simulation.tax.onTimeBills(j,n2);boolean wasClosed=simulation.tax.suspended(j,n2);double p=simulation.tax.settle(j,n2);paid+=p;logTax(NAMES[j],p,n2);wasSuspended[j]=false;if(wasClosed&&owned[j]>0){freshReopened[j]=true;reopened++;}}cash=Simulation.safe(Math.max(0,cash-paid));ledger("Tax and bills");simulation.taxPaid=Simulation.safe(simulation.taxPaid+paid);Sfx.play(reopened>0?Sfx.RESTORE:Sfx.BUY);save();toast(shellFormat(ShellLanguage.Key.TAX_PAID_ALL,money(paid))+(reopened>0?" · "+shellFormat(ShellLanguage.Key.TAX_REOPENED,reopened):""));showTab(selectedTab);}finally{payAllInFlight=false;}}
            public void dismissed(){payAllInFlight=false;}
            public void unavailable(){payAllInFlight=false;toast(shell(ShellLanguage.Key.TAX_NO_AD));}});}
    void logTax(String name,double amount,long now){if(settlingSales){queueSalesRow(()->logTax(name,amount,now));return;}String prev=playerPrefs().getString("taxLog","");String entry=now+"|"+name.replace("|"," ").replace(";"," ")+"|"+Double.doubleToRawLongBits(amount);String[] parts=prev.isEmpty()?new String[0]:prev.split(";");StringBuilder b=new StringBuilder(entry);for(int i=0;i<parts.length&&i<19;i++)b.append(';').append(parts[i]);playerPrefs().edit().putString("taxLog",b.toString()).apply();}
    String taxStatusLine(int j,long now){int st=simulation.tax.status(j,now);double owe=simulation.tax.owed(j,now);switch(st){case Tax.DUE:return shellFormat(ShellLanguage.Key.TAX_DUE_TIME,money(owe),FigmaUi.duration(Math.max(0,(simulation.tax.firstDue(j)-now)/1000)));case Tax.OVERDUE:return shellFormat(ShellLanguage.Key.TAX_OVER_PENALTY,money(owe));case Tax.SUSPENDED:return shellFormat(ShellLanguage.Key.TAX_REOPEN_FEE,money(owe));default:return shellFormat(ShellLanguage.Key.TAX_NEXT,FigmaUi.duration(Math.max(0,(simulation.tax.next[j]-now)/1000)))+(simulation.tax.next[j]<=0?"":" · ~"+money(simulation.tax.accrued[j]*Tax.rate(j)));}}
    /** Tax strip on the business detail screen when a bill is open. */
    void taxStrip(int j){long now=System.currentTimeMillis();int st=simulation.tax.status(j,now);if(st==Tax.NONE)return;LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(14),dp(10),dp(10),dp(10));r.setBackground(shape(st==Tax.DUE?FigmaUi.PRIMARY_SOFT:FigmaUi.LOSS_SOFT,14));LinearLayout c=vertical();r.addView(c,new LinearLayout.LayoutParams(0,-2,1));add(c,FigmaUi.style(text(st==Tax.SUSPENDED?"CLOSED · UNPAID TAX":st==Tax.OVERDUE?"TAX OVERDUE":"TAX BILL",11,st==Tax.DUE?GOLD:RED,true),FigmaUi.Style.LABEL_S),2);add(c,FigmaUi.style(text(taxStatusLine(j,now),13,WHITE,true),FigmaUi.Style.TITLE_S),0);TextView pay=pillButton(shellFormat(ShellLanguage.Key.TAX_PAY_SINGLE,money(simulation.tax.owed(j,now))),SAFFRON,FigmaUi.ON_ACCENT,()->{if(payTax(j))showTab(selectedTab);});r.addView(pay);add(content,r,12);}
    /** Taxes screen: total owed, Pay All (ad), rates, per-business bills and recent payments. */
    void taxAutopayCard(){boolean premium=isPremium();LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(14),dp(12),dp(12),dp(12));GradientDrawable bg=shape(PANEL,18);bg.setStroke(dp(1),premium?SAFFRON:FigmaDarkTheme.BORDER);r.setBackground(bg);
        LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(40),dp(40));il.rightMargin=dp(12);r.addView(iconTile(premium?"bolt":"lock",SAFFRON,FigmaUi.PRIMARY_SOFT,40,20,14),il);LinearLayout c=vertical();r.addView(c,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout tr=new LinearLayout(this);tr.setGravity(Gravity.CENTER_VERTICAL);tr.addView(FigmaUi.style(text(shell(ShellLanguage.Key.TAX_AUTOPAY),15,WHITE,true),FigmaUi.Style.TITLE_S));TextView badge=FigmaUi.style(text(shell(ShellLanguage.Key.TAX_PREMIUM),9,FigmaUi.ON_ACCENT,true),FigmaUi.Style.LABEL_S);badge.setPadding(dp(6),dp(2),dp(6),dp(2));badge.setBackground(shape(SAFFRON,999));LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-2,-2);bl.leftMargin=dp(8);tr.addView(badge,bl);c.addView(tr);
        add(c,FigmaUi.style(text(shell(ShellLanguage.Key.TAX_AUTOPAY_HELP),12,MUTED,false),FigmaUi.Style.BODY_S),0);
        if(premium){android.widget.Switch sw=new android.widget.Switch(this);sw.setChecked(playerPrefs().getBoolean("taxAutopay",true));sw.setContentDescription(shell(ShellLanguage.Key.TAX_AUTOPAY));sw.setOnCheckedChangeListener((b,on)->{playerPrefs().edit().putBoolean("taxAutopay",on).apply();if(on){autoPayTaxes(System.currentTimeMillis(),null);showTab(4);}});r.addView(sw);}
        else{TextView go=pillButton(shell(ShellLanguage.Key.TAX_UNLOCK),SAFFRON,FigmaUi.ON_ACCENT,()->{android.widget.FrameLayout pt=iconTile("bolt",SAFFRON,FigmaUi.PRIMARY_SOFT,72,34,20);pt.setLayoutParams(new LinearLayout.LayoutParams(dp(72),dp(72)));confirmSheet(pt,shell(ShellLanguage.Key.PASS_AUTOPAY),shell(ShellLanguage.Key.PASS_AUTOPAY_DETAILS),new String[]{shell(ShellLanguage.Key.TAX_AUTOPAY),shell(ShellLanguage.Key.PASS_OFFLINE_SHORT),shell(ShellLanguage.Key.PASS_HUSTLE_SLOTS)},new String[]{"✓","12 h","4"},new int[]{GREEN,GREEN,GREEN},shell(ShellLanguage.Key.SEE_PASS),true,SAFFRON,()->openEmpire(8));});go.setMinWidth(dp(76));r.addView(go,new LinearLayout.LayoutParams(-2,dp(44)));}
        add(content,r,12);}
    void taxCenter(){add(content,backTitle(shell(ShellLanguage.Key.TAXES),shell(ShellLanguage.Key.BACK)),12);taxAutopayCard();long now=System.currentTimeMillis();double total=simulation.tax.totalOwed(now);int bills=0,over=0,closed=0;for(int j=0;j<owned.length;j++){int st=simulation.tax.status(j,now);if(st>Tax.NONE)bills+=simulation.tax.count(j);if(st==Tax.OVERDUE)over++;if(st==Tax.SUSPENDED)closed++;}
        LinearLayout sum=vertical();sum.setPadding(dp(18),dp(16),dp(18),dp(16));sum.setBackground(shape(total>0?(closed>0||over>0?FigmaUi.LOSS_SOFT:FigmaUi.PRIMARY_SOFT):FigmaUi.GAIN_SOFT,18));add(sum,FigmaUi.style(text(shell(ShellLanguage.Key.TAX_TOTAL),11,MUTED,true),FigmaUi.Style.LABEL_S),4);TextView big=FigmaUi.style(text(money(total),36,closed>0?RED:WHITE,true),FigmaUi.Style.NUMBER_XL);add(sum,big,4);
        add(sum,FigmaUi.style(text(total<=0?shell(ShellLanguage.Key.TAX_CLEAR):(bills==1?shell(ShellLanguage.Key.TAX_ONE_BILL):shellFormat(ShellLanguage.Key.TAX_TOTAL_ROW,bills))+(over>0?" · "+shellFormat(ShellLanguage.Key.TAX_OVER_COUNT,over):"")+(closed>0?" · "+shellFormat(ShellLanguage.Key.TAX_CLOSED_COUNT,closed):""),13,MUTED,false),FigmaUi.Style.BODY_S),total>0?12:0);
        if(total>0){TextView all=pillButton(shellFormat(adFree()?ShellLanguage.Key.TAX_PAY_ALL:ShellLanguage.Key.TAX_PAY_AD,money(total)),SAFFRON,FigmaUi.ON_ACCENT,()->payAllTaxes());all.setMinHeight(dp(50));sum.addView(all,new LinearLayout.LayoutParams(-1,dp(50)));add(sum,FigmaUi.style(text(shell(ShellLanguage.Key.TAX_FREE_EACH),12,MUTED,false),FigmaUi.Style.BODY_S),0);((LinearLayout.LayoutParams)sum.getChildAt(sum.getChildCount()-1).getLayoutParams()).topMargin=dp(8);}
        add(content,sum,14);
        LinearLayout rates=card();add(rates,FigmaUi.style(text(shell(ShellLanguage.Key.TAX_HOW),11,MUTED,true),FigmaUi.Style.LABEL_S),8);LinearLayout chips=new LinearLayout(this);for(int k=0;k<4;k++){LinearLayout t=vertical();t.setGravity(Gravity.CENTER_HORIZONTAL);t.setPadding(dp(4),dp(8),dp(4),dp(8));t.setBackground(shape(PANEL2,12));add(t,FigmaUi.style(text((int)Math.round(Tax.RATE[k]*100)+"%",20,WHITE,true),FigmaUi.Style.NUMBER_M),0);add(t,FigmaUi.style(text(taxCategoryCopy(k),11,MUTED,true),FigmaUi.Style.LABEL_S),0);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(k>0)lp.leftMargin=dp(6);chips.addView(t,lp);}rates.addView(chips);
        add(rates,FigmaUi.style(text(shell(ShellLanguage.Key.TAX_RULES),12,MUTED,false),FigmaUi.Style.BODY_S),0);((LinearLayout.LayoutParams)rates.getChildAt(rates.getChildCount()-1).getLayoutParams()).topMargin=dp(10);add(content,rates,14);
        add(content,FigmaUi.style(text(shell(ShellLanguage.Key.TAX_YOUR_BUSINESSES),17,WHITE,true),FigmaUi.Style.TITLE_M),10);boolean any=false;
        for(int j=0;j<owned.length;j++){if(owned[j]<=0&&simulation.tax.count(j)==0)continue;any=true;final int b=j;int st=simulation.tax.status(j,now);LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(12),dp(12),dp(12));row.setBackground(shape(PANEL,16));LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(dp(48),dp(48));tl.rightMargin=dp(12);android.widget.FrameLayout tile=buildingTile(j,48);if(st==Tax.SUSPENDED)tile.setAlpha(.5f);row.addView(tile,tl);LinearLayout col=vertical();row.addView(col,new LinearLayout.LayoutParams(0,-2,1));
            add(col,FigmaUi.style(text(NAMES[j],15,WHITE,true),FigmaUi.Style.TITLE_S),2);add(col,FigmaUi.style(text(taxCategoryCopy(Tax.category(j))+" · "+(int)Math.round(Tax.rate(j)*100)+"%",11,MUTED,true),FigmaUi.Style.LABEL_S),2);add(col,FigmaUi.style(text(taxStatusLine(j,now),13,st>=Tax.OVERDUE?RED:st==Tax.DUE?GOLD:MUTED,true),FigmaUi.Style.BODY_S),0);
            if(st>Tax.NONE){TextView pay=pillButton(shellFormat(simulation.tax.count(j)>1?ShellLanguage.Key.TAX_PAY_ALL:ShellLanguage.Key.TAX_PAY_SINGLE,money(simulation.tax.owed(j,now))),st>=Tax.OVERDUE?SAFFRON:PANEL2,st>=Tax.OVERDUE?FigmaUi.ON_ACCENT:WHITE,()->{if(payTax(b))showTab(4);});LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(-2,dp(48));pl.setMarginStart(dp(8));row.addView(pay,pl);}
            if(simulation.tax.count(j)>1){LinearLayout wrap=vertical();wrap.setBackground(shape(PANEL,16));wrap.addView(row);for(int k=0;k<simulation.tax.count(j);k++){final int bill=k;int bs=simulation.tax.billStatus(j,k,now);LinearLayout br=new LinearLayout(this);br.setGravity(Gravity.CENTER_VERTICAL);br.setPadding(dp(72),dp(2),dp(12),dp(10));TextView bt=FigmaUi.style(text(billLine(j,k,now),12,bs>=Tax.OVERDUE?RED:MUTED,false),FigmaUi.Style.BODY_S);br.addView(bt,new LinearLayout.LayoutParams(0,-2,1));TextView bp=pillButton(shellFormat(ShellLanguage.Key.TAX_PAY_SINGLE,money(simulation.tax.billOwed(j,k,now))),PANEL2,WHITE,()->{if(payBill(b,bill))showTab(4);});bp.setMinWidth(dp(72));LinearLayout.LayoutParams bpl=new LinearLayout.LayoutParams(-2,dp(48));bpl.setMarginStart(dp(8));br.addView(bp,bpl);wrap.addView(br);}row.setBackground(null);add(content,wrap,8);}else add(content,row,8);}
        if(!any)add(content,FigmaUi.style(text(shell(ShellLanguage.Key.TAX_FIRST_BUSINESS),13,MUTED,false),FigmaUi.Style.BODY_S),8);
        String log=playerPrefs().getString("taxLog","");if(!log.isEmpty()){add(content,FigmaUi.style(text(shell(ShellLanguage.Key.TAX_RECENT),17,WHITE,true),FigmaUi.Style.TITLE_M),8);((LinearLayout.LayoutParams)content.getChildAt(content.getChildCount()-1).getLayoutParams()).topMargin=dp(10);LinearLayout lc=card();String[] e=log.split(";");for(int i=0;i<e.length&&i<5;i++){String[] p=e[i].split("\\|");if(p.length<3)continue;try{breakdownRow(lc,p[1]+" · "+new java.text.SimpleDateFormat("d MMM, h:mm a",Locale.US).format(new java.util.Date(Long.parseLong(p[0]))),money(Double.longBitsToDouble(Long.parseLong(p[2]))),WHITE);}catch(RuntimeException ignored){}}add(content,lc,16);}}
    android.app.Dialog rewardDialog;
    /** Reward reveal: sunburst, coin and confetti shower, the card springs in and the amount counts up. Skipped (toast only) when animations are off. */
    void rewardReveal(String kicker,String title,double amount,String extra,int art){Sfx.play(Sfx.FANFARE);buzz(root);if(!CityView.animations||isFinishing()){toast(title+": +"+money(amount));return;}if(rewardDialog!=null&&rewardDialog.isShowing())rewardDialog.dismiss();
        android.app.Dialog d=new android.app.Dialog(this,android.R.style.Theme_Translucent_NoTitleBar);android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.setBackgroundColor(0xc82a1b11);f.addView(new RewardBurst(this),new android.widget.FrameLayout.LayoutParams(-1,-1));
        LinearLayout card=vertical();card.setGravity(Gravity.CENTER_HORIZONTAL);card.setPadding(dp(22),dp(18),dp(22),dp(20));card.setBackground(shape(PANEL,26));
        android.widget.ImageView img=new android.widget.ImageView(this);img.setImageResource(art);boolean sky=art==CityArt.SKY_DAY||art==CityArt.SKY_NIGHT;img.setScaleType(sky?android.widget.ImageView.ScaleType.CENTER_CROP:android.widget.ImageView.ScaleType.FIT_CENTER);img.setContentDescription(sky?"New city skyline":"Munim-ji celebrating");if(sky)img.setClipToOutline(true);if(sky)img.setBackground(shape(PANEL2,16));card.addView(img,new LinearLayout.LayoutParams(sky?-1:dp(110),dp(sky?120:140)));
        TextView k=FigmaUi.style(text(kicker,12,GOLD,true),FigmaUi.Style.LABEL_S);k.setGravity(Gravity.CENTER);LinearLayout.LayoutParams kl=new LinearLayout.LayoutParams(-2,-2);kl.topMargin=dp(12);card.addView(k,kl);
        TextView tt=FigmaUi.style(text(title,22,WHITE,true),FigmaUi.Style.TITLE_M);tt.setTextSize(22);tt.setGravity(Gravity.CENTER);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-2,-2);tl.topMargin=dp(4);card.addView(tt,tl);
        TextView amt=FigmaUi.style(text("+"+money(0),46,GREEN,true),FigmaUi.Style.NUMBER_XL);amt.setTextSize(46);amt.setGravity(Gravity.CENTER);amt.setSingleLine(true);LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(-2,-2);al.topMargin=dp(6);card.addView(amt,al);
        TextView ex=FigmaUi.style(text(extra,13,MUTED,true),FigmaUi.Style.LABEL_M);ex.setGravity(Gravity.CENTER);card.addView(ex);
        TextView go=pillButton("Collect",SAFFRON,FigmaUi.ON_ACCENT,()->{d.dismiss();});go.setMinHeight(dp(50));LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-1,dp(50));gl.topMargin=dp(16);card.addView(go,gl);
        android.widget.FrameLayout.LayoutParams cl=new android.widget.FrameLayout.LayoutParams(dp(300),-2,Gravity.CENTER);f.addView(card,cl);d.setContentView(f);d.setCancelable(true);d.show();rewardDialog=d;
        card.setScaleX(.55f);card.setScaleY(.55f);card.setAlpha(0f);card.animate().scaleX(1).scaleY(1).alpha(1).setDuration(480).setInterpolator(new android.view.animation.OvershootInterpolator(1.7f)).start();
        android.animation.ValueAnimator va=android.animation.ValueAnimator.ofFloat(0f,1f);va.setDuration(1100);va.setStartDelay(250);va.setInterpolator(new android.view.animation.DecelerateInterpolator());va.addUpdateListener(a->amt.setText("+"+money(Math.round(amount*(float)a.getAnimatedValue()))));va.start();}
    double lastTradePl;
    /** Trade history (kept on the device): time|stock|B/S|qty|price bits|realised P/L bits, newest first, 60 max. */
    void logTrade(int j,boolean buy,int qty,double price,double pl){String prev=playerPrefs().getString("tradeLog","");String e=System.currentTimeMillis()+"|"+j+"|"+(buy?"B":"S")+"|"+qty+"|"+Double.doubleToRawLongBits(price)+"|"+Double.doubleToRawLongBits(pl);String[] p=prev.isEmpty()?new String[0]:prev.split(";");StringBuilder b=new StringBuilder(e);for(int k=0;k<p.length&&k<59;k++)b.append(';').append(p[k]);playerPrefs().edit().putString("tradeLog",b.toString()).apply();}
    /** Trades for one stock (stock >= 0) or all stocks, newest first. */
    void tradeHistory(int stock,int max){String log=playerPrefs().getString("tradeLog","");java.util.List<String[]> rows=new java.util.ArrayList<>();if(!log.isEmpty())for(String e:log.split(";")){String[] p=e.split("\\|");if(p.length<6)continue;try{if(stock>=0&&Integer.parseInt(p[1])!=stock)continue;rows.add(p);}catch(RuntimeException ignored){}if(rows.size()>=max)break;}
        if(stock>=0&&rows.isEmpty())return;LinearLayout c=card();add(c,FigmaUi.style(text(stock>=0?"Your trades":"Transaction history",15,WHITE,true),FigmaUi.Style.TITLE_S),8);
        if(rows.isEmpty())add(c,FigmaUi.style(text("No trades yet. Buy a stock and it will show here.",13,MUTED,false),FigmaUi.Style.BODY_S),0);
        double net=0;for(String[] p:rows){try{int j=Integer.parseInt(p[1]);boolean buy=p[2].equals("B");int qty=Integer.parseInt(p[3]);double price=Double.longBitsToDouble(Long.parseLong(p[4])),pl=Double.longBitsToDouble(Long.parseLong(p[5]));net+=buy?0:pl;
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(8),0,dp(8));TextView tag=FigmaUi.style(text(buy?"BUY":"SELL",11,buy?GREEN:RED,true),FigmaUi.Style.LABEL_S);tag.setGravity(Gravity.CENTER);tag.setBackground(shape(buy?FigmaUi.GAIN_SOFT:FigmaUi.LOSS_SOFT,8));LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(dp(46),dp(26));tl.rightMargin=dp(10);row.addView(tag,tl);
            LinearLayout col=vertical();row.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text(SYMBOLS[j]+" · "+qty+" × "+money(price),14,WHITE,true),FigmaUi.Style.TITLE_S),1);add(col,FigmaUi.style(text(new java.text.SimpleDateFormat("d MMM, h:mm a",Locale.US).format(new java.util.Date(Long.parseLong(p[0]))),11,MUTED,false),FigmaUi.Style.BODY_S),0);
            LinearLayout rc=vertical();rc.setGravity(Gravity.END);row.addView(rc);TextView tot=FigmaUi.style(text((buy?"−":"+")+money(price*qty),14,WHITE,true),FigmaUi.Style.NUMBER_S);tot.setGravity(Gravity.END);rc.addView(tot);if(!buy){TextView plv=FigmaUi.style(text((pl<0?"":"+")+money(pl)+(pl<0?" loss":" profit"),11,pl<0?RED:GREEN,true),FigmaUi.Style.LABEL_S);plv.setGravity(Gravity.END);rc.addView(plv);}c.addView(row);}catch(RuntimeException ignored){}}
        if(stock<0&&!rows.isEmpty()){breakdownRow(c,"Net profit or loss on these sales",(net<0?"":"+")+money(net),net<0?RED:GREEN);}add(content,c,12);}
    /** Scrolling price ticker across the top of Markets. */
    void marketTicker(long now){android.text.SpannableStringBuilder b=new android.text.SpannableStringBuilder();for(int i=0;i<STOCKS.length;i++){double ch=market.change24h(i,now),pct=prices[i]>0?ch*100/(prices[i]-ch):0;int st=b.length();b.append(SYMBOLS[i]).append(" ").append(money(prices[i])).append(" ");int cs=b.length();b.append(pct<0?"▼ ":"▲ ").append(String.format(Locale.US,"%.1f%%",Math.abs(pct)));b.setSpan(new android.text.style.ForegroundColorSpan(pct<0?RED:GREEN),cs,b.length(),0);b.setSpan(new android.text.style.ForegroundColorSpan(WHITE),st,cs,0);b.append("      ");}
        TextView t=FigmaUi.style(text("",13,WHITE,true),FigmaUi.Style.NUMBER_S);t.setText(b);t.setSingleLine(true);t.setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);t.setMarqueeRepeatLimit(-1);t.setHorizontallyScrolling(true);t.setSelected(CityView.animations);t.setPadding(dp(12),dp(8),dp(12),dp(8));t.setBackground(shape(PANEL,12));t.setContentDescription("Live price ticker");add(content,t,12);}
    /** Rally / crash banner: bold colour block, pulsing arrow and time left. */
    void marketEventBanner(long[] event,long now){boolean rally=event[0]==Market24.EVENT_RALLY;long ends=(event[2]+Market24.EVENT_STEPS)*Market24.STEP;LinearLayout ev=new LinearLayout(this);ev.setGravity(Gravity.CENTER_VERTICAL);ev.setPadding(dp(10),dp(8),dp(10),dp(8));ev.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));
        FigmaUi.Icon arrow=new FigmaUi.Icon(this,rally?"arrowup":"arrowdown",rally?GREEN:RED);LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(dp(24),dp(24));al.rightMargin=dp(8);ev.addView(arrow,al);
        LinearLayout ec=vertical();ev.addView(ec,new LinearLayout.LayoutParams(0,-2,1));TextView headline=gameText(rally?STOCKS[(int)event[1]]+" is rising":"Most stocks are falling",14,WHITE,true);add(ec,headline,2);
        add(ec,text("Ends in "+FigmaUi.duration(Math.max(0,(ends-now)/1000)),12,MUTED,false),0);
        ev.setContentDescription((rally?"Market rally: ":"Market crash: ")+"ends in "+FigmaUi.duration(Math.max(0,(ends-now)/1000)));add(content,ev,14);
        if(CityView.animations){android.animation.ObjectAnimator pulse=android.animation.ObjectAnimator.ofFloat(arrow,"translationY",0,rally?-dp(5):dp(5));pulse.setDuration(520);pulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);pulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);pulse.start();ev.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View v){}public void onViewDetachedFromWindow(View v){pulse.cancel();}});}}
    /** Munim-ji's line for Home and the action his bubble takes: {text, action}. */
    String[] munimTip(){long tn=System.currentTimeMillis();for(int j=0;j<owned.length;j++)if(owned[j]>0&&simulation.tax.suspended(j,tn))return new String[]{"Seth! Your "+NAMES[j]+" is closed for unpaid tax. Pay "+money(simulation.tax.owed(j,tn))+" to reopen it.","tax"};
        for(int j=0;j<owned.length;j++)if(owned[j]>0&&simulation.tax.status(j,tn)==Tax.OVERDUE)return new String[]{"Tax on "+NAMES[j]+" is overdue. Pay "+money(simulation.tax.owed(j,tn))+" now, before interest grows.","tax"};
        for(int j=0;j<owned.length;j++)if(owned[j]>0&&simulation.tax.status(j,tn)==Tax.DUE&&simulation.tax.firstDue(j)-tn<Tax.DAY)return new String[]{NAMES[j]+"'s tax bill of "+money(simulation.tax.owed(j,tn))+" is due in "+FigmaUi.duration(Math.max(0,(simulation.tax.firstDue(j)-tn)/1000))+".","tax"};
        if(totalOwned()==0)return new String[]{"Namaste, Seth! Every empire starts with one cup of chai. Tap the glowing plot to open your first "+CityArt.STAGE_NAMES[0][0]+".","build:0"};
        for(int j=0;j<owned.length&&j<CityView.LOTS;j++)if(owned[j]==0&&!building(j)&&licensed(j)&&level()>=LEVEL_REQ[j]&&cash>=COST[j])return new String[]{"Seth, a "+NAMES[j]+" plot is ready. Tap it to build — more income, more customers!","build:"+j};
        int best=-1,gap=Integer.MAX_VALUE;for(int j=0;j<owned.length&&j<CityView.LOTS;j++){int at=CityArt.nextStageAt(owned[j]);if(owned[j]>0&&at>0&&at-owned[j]<gap){gap=at-owned[j];best=j;}}
        if(best>=0&&gap<=5)return new String[]{"Only "+gap+" more unit"+(gap==1?"":"s")+" and your "+CityArt.stageName(best,owned[best])+" becomes a "+CityArt.STAGE_NAMES[best][CityArt.stage(owned[best])]+"!","open:"+best};
        if(simulation.boostSeconds<=0&&totalOwned()>0)return new String[]{"Tap the coin bubbles over your shops for a quick bonus. Want double income? Try a boost.","boost"};
        return new String[]{"Your "+typesOwned()+" businesses are running well. Keep building, Seth!","tab:1"};}
    void munimAction(String a){if(a.equals("tax")){showTab(4);openEmpire(6);return;}if(a.startsWith("build:")){int j=Integer.parseInt(a.substring(6));if(j<owned.length&&level()>=LEVEL_REQ[j])buySheet(j);}else if(a.startsWith("open:"))openBusiness(Integer.parseInt(a.substring(5)));else if(a.equals("boost"))watchBoost();else showTab(1);}
    // Game-style building blocks (cream panel, ink outline, press-down shadow).
    TextView gameText(String s,float size,int color,boolean heavy){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(heavy?FigmaUi.gameHeavy():FigmaUi.gameBold());t.setIncludeFontPadding(false);return t;}
    /** Chunky game button: coloured face with a darker inner bottom edge and an ink outline + drop. */
    android.graphics.drawable.Drawable gameButtonBg(int face,int shade){return IvoryEnamel.button(this,enamelRole(face,shade),FigmaDarkTheme.dark);}
    /** Flat fill with an ink outline and a small drop, for secondary buttons and chips. */
    android.graphics.drawable.Drawable outlined(int fill,int radius){GradientDrawable face=shape(fill,radius);if((Color.red(fill)*299+Color.green(fill)*587+Color.blue(fill)*114)/1000>215)face.setStroke(dp(1),FigmaDarkTheme.BORDER);return face;}
    android.graphics.drawable.Drawable gamePanel(int radius){return shape(G_CREAM,radius);}
    View gameRoundButton(String icon,int fill,int iconColor,String label,Runnable action){LinearLayout b=vertical();b.setGravity(Gravity.CENTER_HORIZONTAL);View circle=new FigmaUi.Icon(this,icon,iconColor);android.widget.FrameLayout holder=new android.widget.FrameLayout(this);GradientDrawable c=new GradientDrawable();c.setShape(GradientDrawable.OVAL);c.setColor(fill);holder.setBackground(c);holder.addView(circle,new android.widget.FrameLayout.LayoutParams(dp(28),dp(28),Gravity.CENTER));b.addView(holder,new LinearLayout.LayoutParams(dp(54),dp(54)));TextView t=gameText(label,12,G_INK,true);t.setPadding(dp(7),dp(2),dp(7),dp(2));t.setBackground(shape(G_CREAM,8));LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-2,-2);tl.topMargin=dp(3);b.addView(t,tl);b.setContentDescription(label);b.setClickable(true);b.setOnClickListener(v->{buzz(v);action.run();});t.setOnClickListener(v->{buzz(v);action.run();});b.setMinimumWidth(dp(56));pressBounce(b);return b;}
    /** Floating feedback text that rises from a view and fades. */

    // ===== Game feel: coins fly to the balance, level-up banner =====
    /** Small gold coins arc from the anchor to the money at the top left, then the balance pulses. */
    void coinFly(View anchor,int n){
        if(anchor==null||!anchor.isAttachedToWindow()||moneyView==null||!moneyView.isAttachedToWindow())return;
        if(CityView.lowPower)n=Math.min(n,2);
        final android.view.ViewGroup decor=(android.view.ViewGroup)getWindow().getDecorView();int[] a=new int[2],m=new int[2],dl=new int[2];anchor.getLocationInWindow(a);moneyView.getLocationInWindow(m);decor.getLocationInWindow(dl);
        final float sx=a[0]-dl[0]+anchor.getWidth()/2f,sy=a[1]-dl[1]+anchor.getHeight()/2f,tx=m[0]-dl[0]+dp(14),ty=m[1]-dl[1]+moneyView.getHeight()/2f;final int size=dp(18);
        for(int i=0;i<n;i++){
            final float jx=(float)((Math.random()-.5)*dp(60)),jy=-dp(20+(int)(Math.random()*30));
            final View coin=new View(this);GradientDrawable g=new GradientDrawable();g.setShape(GradientDrawable.OVAL);g.setColor(0xfff7c948);g.setStroke(dp(2),0xffe0950a);coin.setBackground(g);coin.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            decor.addView(coin,new android.widget.FrameLayout.LayoutParams(size,size));coin.setX(sx-size/2f+jx);coin.setY(sy-size/2f+jy);coin.setScaleX(.4f);coin.setScaleY(.4f);
            final boolean last=i==n-1;
            coin.animate().setStartDelay(i*70L).setDuration(520).setInterpolator(new android.view.animation.AccelerateInterpolator(1.2f)).x(tx-size/2f).y(ty-size/2f).scaleX(1f).scaleY(1f).withEndAction(()->{decor.removeView(coin);if(last)pulseMoney();}).start();
        }
    }
    void pulseMoney(){if(moneyView==null)return;moneyView.animate().cancel();moneyView.setScaleX(1f);moneyView.setScaleY(1f);moneyView.setPivotX(0);moneyView.animate().scaleX(1.12f).scaleY(1.12f).setDuration(110).withEndAction(()->moneyView.animate().scaleX(1f).scaleY(1f).setDuration(160).start()).start();}
    int lastLevelSeen;
    /** Called from updateHeader: when the level goes up, show a banner with a pop and a fanfare. */
    void levelUpCheck(){int lv=level();if(lastLevelSeen==0){lastLevelSeen=lv;return;}if(lv<=lastLevelSeen){lastLevelSeen=lv;return;}lastLevelSeen=lv;if(BuildConfig.GATE_TEST_BUILD)return;
        final android.view.ViewGroup decor=(android.view.ViewGroup)getWindow().getDecorView();LinearLayout b=new LinearLayout(this);b.setOrientation(LinearLayout.VERTICAL);b.setGravity(Gravity.CENTER);b.setPadding(dp(28),dp(14),dp(28),dp(14));GradientDrawable bg=shape(0xee1d1a3a,22);bg.setStroke(dp(3),0xfff7c948);b.setBackground(bg);b.setElevation(dp(12));
        b.addView(FigmaUi.style(text("LEVEL UP!",13,0xfff7c948,true),FigmaUi.Style.LABEL_M));b.addView(FigmaUi.style(text("Level "+lv,30,0xffffffff,true),FigmaUi.Style.NUMBER_M));b.addView(FigmaUi.style(text(FigmaUi.levelTitle(lv),13,0xffd9d6ee,false),FigmaUi.Style.BODY_S));
        android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.CENTER_HORIZONTAL|Gravity.TOP);lp.topMargin=dp(120);b.setLayoutParams(lp);b.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);decor.addView(b);
        Sfx.play(Sfx.FANFARE);buzz(b);b.setScaleX(.3f);b.setScaleY(.3f);b.setAlpha(0);b.animate().alpha(1).scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).withEndAction(()->b.animate().setStartDelay(1500).alpha(0).translationYBy(-dp(30)).setDuration(450).withEndAction(()->decor.removeView(b)).start()).start();}
    void floatText(View anchor,String label,int color){Sfx.play(Sfx.COIN);if(anchor==null||!anchor.isAttachedToWindow())return;coinFly(anchor,3);android.view.ViewGroup decor=(android.view.ViewGroup)getWindow().getDecorView();int[] a=new int[2],dl=new int[2];anchor.getLocationInWindow(a);decor.getLocationInWindow(dl);TextView t=FigmaUi.style(text(label,16,color,true),FigmaUi.Style.NUMBER_M);t.setShadowLayer(dp(3),0,dp(1),FigmaUi.TEXT_SHADOW);t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(-2,-2);t.setLayoutParams(lp);decor.addView(t);t.measure(0,0);float jitter=(float)((Math.random()-.5)*dp(40));t.setX(a[0]-dl[0]+anchor.getWidth()/2f-t.getMeasuredWidth()/2f+jitter);t.setY(a[1]-dl[1]+anchor.getHeight()/3f);t.animate().translationYBy(-dp(70)).alpha(0).setDuration(800).withEndAction(()->decor.removeView(t)).start();}
    /** Figma 6:94 Wealth hero, bound to live state. Rank chip shows the wealth tier (online leaderboard not implemented). */
    void wealthHero(){double worth=cash+assets();android.widget.FrameLayout frame=new android.widget.FrameLayout(this);GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{FigmaUi.PRIMARY_SOFT,FigmaUi.PRIMARY_SOFT});bg.setCornerRadius(dp(20));frame.setBackground(bg);frame.setClipToOutline(true);
        frame.addView(new FigmaUi.Jaali(this),new android.widget.FrameLayout.LayoutParams(-1,-1));LinearLayout c=vertical();c.setPadding(dp(20),dp(20),dp(20),dp(20));frame.addView(c,new android.widget.FrameLayout.LayoutParams(-1,-2));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);c.addView(row);row.addView(FigmaUi.style(text("NET WORTH",11,MUTED,true),FigmaUi.Style.LABEL_S),new LinearLayout.LayoutParams(0,-2,1));row.addView(chip("trophy",GOLD,wealthRank(worth),WHITE,FigmaUi.CHIP_BG));
        homeNetWorth=FigmaUi.style(text(money(worth),36,WHITE,true),FigmaUi.Style.NUMBER_XL);homeNetWorth.setSingleLine(true);if(android.os.Build.VERSION.SDK_INT>=26)homeNetWorth.setAutoSizeTextTypeUniformWithConfiguration(16,36,1,android.util.TypedValue.COMPLEX_UNIT_SP);LinearLayout.LayoutParams nw=new LinearLayout.LayoutParams(-1,dp(44));nw.topMargin=dp(14);c.addView(homeNetWorth,nw);
        homeDelta=FigmaUi.style(text(deltaText(worth),12,GREEN,true),FigmaUi.Style.LABEL_M);homeDelta.setLetterSpacing(0);homeDelta.setPadding(dp(6),dp(2),dp(6),dp(2));homeDelta.setBackground(shape(FigmaUi.GAIN_SOFT,6));LinearLayout dr=new LinearLayout(this);dr.addView(homeDelta);LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(-2,-2);dl.topMargin=dp(4);c.addView(dr,dl);
        LinearLayout minis=new LinearLayout(this);LinearLayout.LayoutParams ml=new LinearLayout.LayoutParams(-1,-2);ml.topMargin=dp(16);c.addView(minis,ml);homeCash=FigmaUi.style(text(money(cash),16,WHITE,true),FigmaUi.Style.NUMBER_M);homeIncome=FigmaUi.style(text(rate(income()),16,GREEN,true),FigmaUi.Style.NUMBER_M);
        minis.addView(mini("wallet",SAFFRON,FigmaUi.PRIMARY_SOFT,"CASH",homeCash),new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams second=new LinearLayout.LayoutParams(0,-2,1);second.leftMargin=dp(12);minis.addView(mini("bolt",GREEN,FigmaUi.GAIN_SOFT,"INCOME",homeIncome),second);
        double businessValue=0;for(int i=0;i<owned.length;i++)businessValue+=Simulation.Business.saleValue(RESALE[i],owned[i],simulation.upgrades[i]);double propertyValue=0;for(int i=0;i<properties.length;i++)propertyValue+=properties[i]*Simulation.Property.sale(PROPERTY_COST[i],simulation.propertyUpgrades[i]);
        double[] parts={businessValue,propertyValue,stockValue(),Math.max(0,cash+simulation.savings)};int[] colors={SAFFRON,FigmaUi.SECONDARY,FigmaUi.MARKET,MUTED};String[] names={"Businesses","Properties","Stocks","Cash"};int[] pct=FigmaUi.percentages(parts);
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(8));bl.topMargin=dp(16);c.addView(new FigmaUi.SegmentBar(this,parts,colors),bl);
        LinearLayout legend=vertical();LinearLayout.LayoutParams ll=new LinearLayout.LayoutParams(-1,-2);ll.topMargin=dp(8);c.addView(legend,ll);LinearLayout lr=null;StringBuilder spoken=new StringBuilder("Portfolio: ");
        for(int i=0;i<parts.length;i++){if(i%3==0){lr=new LinearLayout(this);legend.addView(lr);}TextView item=FigmaUi.style(text("●  "+names[i]+" "+pct[i]+"%",12,MUTED,false),FigmaUi.Style.BODY_S);item.setPadding(0,dp(2),dp(14),dp(2));android.text.SpannableString dot=new android.text.SpannableString(item.getText());dot.setSpan(new android.text.style.ForegroundColorSpan(colors[i]),0,1,0);item.setText(dot);lr.addView(item);spoken.append(names[i]).append(' ').append(pct[i]).append("%, ");}
        legend.setContentDescription(spoken.toString());add(content,frame,16);}
    String wealthRank(double worth){double[] goals={10000,100000,1000000,10000000,100000000};String[] ranks={"Street Hustler","Local Entrepreneur","City Tycoon","Crorepati","Empire Legend"};int index=0;while(index<goals.length-1&&worth>=goals[index])index++;return ranks[index];}
    String deltaText(double worth){double perHour=income()*3600;String arrow=perHour<0?"▼ ":"▲ ";if(worth<=0||!Economy.finite(perHour))return arrow+money(perHour)+"/hr";double pct=Math.abs(perHour)/worth*100;String p=pct>=999?">999":String.format(Locale.US,pct<10?"%.1f":"%.0f",pct);return arrow+p+"%  ·  "+(perHour<0?"":"+")+money(perHour)+"/hr";}
    LinearLayout chip(String icon,int iconColor,String label,int textColor,int background){LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(8),dp(4),dp(10),dp(4));c.setBackground(shape(background,999));c.addView(new FigmaUi.Icon(this,icon,iconColor),new LinearLayout.LayoutParams(dp(14),dp(14)));TextView t=FigmaUi.style(text(label,11,textColor,true),FigmaUi.Style.LABEL_S);t.setLetterSpacing(0);t.setSingleLine(true);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.leftMargin=dp(5);c.addView(t,lp);return c;}
    android.widget.FrameLayout iconTile(String icon,int tint,int soft,int size,int iconSize,int radius){android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.setBackground(shape(soft,radius));f.addView(new FigmaUi.Icon(this,icon,tint),new android.widget.FrameLayout.LayoutParams(dp(iconSize),dp(iconSize),Gravity.CENTER));f.setMinimumWidth(dp(size));f.setMinimumHeight(dp(size));return f;}
    LinearLayout mini(String icon,int tint,int soft,String label,TextView value){LinearLayout m=new LinearLayout(this);m.setGravity(Gravity.CENTER_VERTICAL);m.setPadding(dp(10),dp(10),dp(8),dp(10));m.setBackground(shape(FigmaUi.TINT,12));LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(dp(32),dp(32));tl.rightMargin=dp(10);m.addView(iconTile(icon,tint,soft,32,18,9),tl);LinearLayout col=vertical();m.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text(label,11,MUTED,true),FigmaUi.Style.LABEL_S),3);value.setSingleLine(true);FigmaUi.fitWidth(value,10);add(col,value,0);m.setContentDescription(label);return m;}
    /** Reports the automatic payout and any separate optional reward. */
    void awayCard(){AwayBonus.Claim retry=awayBonus.earnedClaim();if(retry==null&&(awayDismissed||(awayEarned<1&&awayBonus.unclaimed()<1)))return;LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(14),dp(13),dp(13),dp(13));GradientDrawable bg=shape(FigmaUi.PRIMARY_SOFT,16);bg.setStroke(dp(1),SAFFRON);c.setBackground(bg);
        android.widget.FrameLayout coin=iconTile("coin",FigmaUi.ON_ACCENT,SAFFRON,40,22,20);LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(dp(40),dp(40));cl.rightMargin=dp(12);c.addView(coin,cl);
        LinearLayout col=vertical();c.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text("While you were away · "+FigmaUi.duration(awaySeconds),12,MUTED,false),FigmaUi.Style.BODY_S),3);TextView amount=FigmaUi.style(text("✓ "+money(awayEarned)+" already in your balance",17,GOLD,true),FigmaUi.Style.TITLE_M);amount.setSingleLine(true);FigmaUi.fitWidth(amount,11);add(col,amount,1);StringBuilder parts=new StringBuilder();if(Math.abs(awayBusinesses)>=1)parts.append("Businesses ").append(money(awayBusinesses));if(Math.abs(awayRent)>=1)parts.append(parts.length()>0?" · ":"").append("Rent ").append(money(awayRent));if(awayDividends>=1)parts.append(parts.length()>0?" · ":"").append("Dividends ").append(money(awayDividends));if(parts.length()>0)add(col,FigmaUi.style(text(parts.toString(),11,MUTED,false),FigmaUi.Style.BODY_S),1);add(col,FigmaUi.style(text(supplyTrial()?shellFormat(ShellLanguage.Key.AWAY_STOCK_TERMS,offlineCap()/3600):"Offline rate 60% · 80% with a manager · up to 8 h",11,FigmaUi.TERTIARY_TEXT,false),FigmaUi.Style.BODY_S),0);if(retry!=null||awayBonus.available()&&adReady()){TextView dbl=pillButton(retry!=null?shellFormat(ShellLanguage.Key.AWAY_RETRY_SAVE,money(retry.amount)):shellFormat(adFree()?ShellLanguage.Key.AWAY_CLAIM:ShellLanguage.Key.AWAY_WATCH,money(awayBonus.unclaimed())),FigmaUi.PRIMARY_SOFT,SAFFRON,()->doubleAway());GradientDrawable db=shape(FigmaUi.TINT,12);db.setStroke(dp(1),SAFFRON);dbl.setBackground(db);if(retry!=null){dbl.setSingleLine(false);dbl.setMaxLines(2);dbl.setMinHeight(dp(48));}else FigmaUi.fitWidth(dbl,9);LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(-1,retry==null?dp(44):-2);dl.topMargin=dp(8);col.addView(dbl,dl);}
        if(retry==null){TextView ok=FigmaUi.style(text("OK",13,FigmaUi.ON_ACCENT,true),FigmaUi.Style.LABEL_M);ok.setGravity(Gravity.CENTER);styleEnamel(ok,IvoryEnamel.Role.PRIMARY);ok.setMinHeight(dp(48));ok.setPadding(dp(16),0,dp(16),dp(4));ok.setOnClickListener(v->{awayDismissed=true;showTab(0);});LinearLayout.LayoutParams ol=new LinearLayout.LayoutParams(-2,-2);ol.setMarginStart(dp(8));c.addView(ok,ol);}add(content,c,16);}
    int claimableMissions(){int day=utcDay();int mask=simulation.missionDay<day?0:simulation.missionMask;int employees=0;for(int n:simulation.upgrades)employees=Math.max(employees,n);boolean[] met={totalOwned()>=5,employees>=3,cash>=10000};int n=0;for(int i=0;i<met.length;i++)if(met[i]&&(mask&(1<<i))==0)n++;return n;}
    /** Figma 6:202 Quick actions. */
    void quickActions(){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.TOP);int renderedDay=utcDay(),daily=dailyClaimDay<renderedDay?1:0;
        quickAction(row,"gift",FigmaUi.LUXURY,FigmaUi.LUXURY_SOFT,"Daily reward",daily,()->{if(dailyClaimDay<utcDay())claimDaily(renderedDay);else toast("Come back tomorrow for your next reward.");});
        quickAction(row,"target",FigmaUi.SECONDARY_TEXT,FigmaUi.SECONDARY_SOFT,"Missions",claimableMissions(),()->showTab(4));
        quickAction(row,"bank",FigmaUi.MARKET,FigmaUi.MARKET_SOFT,"Bank",0,()->banking());
        quickAction(row,"users",SAFFRON,FigmaUi.PRIMARY_SOFT,"Hire",0,()->showTab(1));add(content,row,16);}
    void quickAction(LinearLayout row,String icon,int tint,int soft,String label,int badge,Runnable action){LinearLayout cell=vertical();cell.setGravity(Gravity.CENTER_HORIZONTAL);android.widget.FrameLayout holder=new android.widget.FrameLayout(this);android.widget.FrameLayout tile=iconTile(icon,tint,soft,56,26,16);android.widget.FrameLayout.LayoutParams tp=new android.widget.FrameLayout.LayoutParams(dp(56),dp(56),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);holder.addView(tile,tp);
        if(badge>0){TextView b=FigmaUi.style(text(""+badge,11,Color.WHITE,true),FigmaUi.Style.LABEL_S);b.setLetterSpacing(0);b.setGravity(Gravity.CENTER);GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);dot.setColor(0xffe5484d);dot.setStroke(dp(2),BG);b.setBackground(dot);android.widget.FrameLayout.LayoutParams bp=new android.widget.FrameLayout.LayoutParams(dp(20),dp(20),Gravity.TOP|Gravity.CENTER_HORIZONTAL);bp.leftMargin=dp(42);holder.addView(b,bp);}
        cell.addView(holder,new LinearLayout.LayoutParams(-1,dp(62)));TextView t=FigmaUi.style(text(label,12,WHITE,false),FigmaUi.Style.BODY_S);t.setGravity(Gravity.CENTER);t.setSingleLine(true);FigmaUi.fitWidth(t,9);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(6);cell.addView(t,lp);
        cell.setFocusable(true);cell.setClickable(true);cell.setContentDescription(label+(badge>0?", "+badge+" available":""));cell.setOnClickListener(v->{buzz(v);action.run();});row.addView(cell,new LinearLayout.LayoutParams(0,-2,1));}
    /** Figma 6:231 Empire level card. Level titles are presentation labels; city unlocks follow existing net-worth rules. */
    void levelCard(){int lv=level();LinearLayout c=card();LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);c.addView(row);LinearLayout col=vertical();row.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        add(col,FigmaUi.style(text("LV "+lv+" · "+FigmaUi.levelTitle(lv).toUpperCase(Locale.US),11,GOLD,true),FigmaUi.Style.LABEL_S),4);int ti=FigmaUi.titleIndex(lv);String next=ti<FigmaUi.LEVEL_TITLES.length-1?FigmaUi.LEVEL_TITLES[ti+1]:"Level "+(lv+1);add(col,FigmaUi.style(text("Next: "+next,17,WHITE,true),FigmaUi.Style.TITLE_M),0);
        double start=100.0*(lv-1)*(lv-1),end=100.0*lv*lv,f=end>start?Math.max(0,Math.min(1,(xp-start)/(end-start))):1;LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(8));bl.topMargin=dp(14);c.addView(new FigmaUi.SegmentBar(this,new double[]{f,Math.max(0,1-f)},new int[]{SAFFRON,PANEL2}),bl);
        LinearLayout foot=new LinearLayout(this);LinearLayout.LayoutParams fl=new LinearLayout.LayoutParams(-1,-2);fl.topMargin=dp(10);c.addView(foot,fl);java.text.NumberFormat nf=java.text.NumberFormat.getIntegerInstance(new Locale("en","IN"));String progress=lv>=1000000?"Maximum level":nf.format(Math.floor(Math.min(xp,end)))+" / "+nf.format(end)+" XP";foot.addView(FigmaUi.style(text(progress,12,MUTED,false),FigmaUi.Style.BODY_S),new LinearLayout.LayoutParams(0,-2,1));foot.addView(FigmaUi.style(text((int)Math.floor(f*100)+"%",12,GOLD,true),FigmaUi.Style.NUMBER_S));
        c.setContentDescription("Level "+lv+", "+(int)Math.floor(f*100)+" percent to next level");add(content,c,20);}
    /** Figma 6:246/6:253 Top earners: owned businesses ranked by live net income. */
    void topEarners(){LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);head.addView(FigmaUi.style(text("Top earners",17,WHITE,true),FigmaUi.Style.TITLE_M),new LinearLayout.LayoutParams(0,-2,1));TextView all=FigmaUi.style(text("All businesses  ›",13,GOLD,true),FigmaUi.Style.LABEL_M);all.setMinHeight(dp(44));all.setGravity(Gravity.CENTER_VERTICAL);all.setOnClickListener(v->showTab(1));head.addView(all);add(content,head,8);
        Integer[] order=new Integer[owned.length];for(int i=0;i<order.length;i++)order[i]=i;double[] net=new double[owned.length];for(int i=0;i<owned.length;i++)net[i]=owned[i]>0?simulation.businessGross(i,RATE[i],owned[i])-simulation.businessCosts(i,RATE[i],owned[i]):Double.NEGATIVE_INFINITY;java.util.Arrays.sort(order,(a,b)->Double.compare(net[b],net[a]));int shown=0;
        for(int n=0;n<order.length&&shown<3;n++){int i=order[n];if(owned[i]<=0)continue;shown++;LinearLayout c=card();LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);c.addView(r);TextView icon=text(ICONS[i],22,WHITE,false);icon.setGravity(Gravity.CENTER);icon.setBackground(shape(PANEL2,12));LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(48),dp(48));il.rightMargin=dp(12);r.addView(icon,il);
            LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text(NAMES[i],15,WHITE,true),FigmaUi.Style.TITLE_S),3);add(col,FigmaUi.style(text(owned[i]+" owned · Level "+simulation.upgrades[i],12,MUTED,false),FigmaUi.Style.BODY_S),0);
            LinearLayout right=vertical();right.setGravity(Gravity.END);r.addView(right);TextView v=FigmaUi.style(text(rate(net[i]),13,net[i]<0?RED:GREEN,true),FigmaUi.Style.NUMBER_S);v.setGravity(Gravity.END);add(right,v,2);TextView lab=FigmaUi.style(text("net income",11,FigmaUi.TERTIARY_TEXT,false),FigmaUi.Style.BODY_S);lab.setGravity(Gravity.END);add(right,lab,0);
            c.setOnClickListener(x->businessActions(i));c.setContentDescription(NAMES[i]+", "+owned[i]+" owned, net "+rate(net[i]));add(content,c,10);}
        if(shown==0){LinearLayout c=card();add(c,FigmaUi.style(text("No businesses yet",15,WHITE,true),FigmaUi.Style.TITLE_S),4);add(c,FigmaUi.style(text("Open a chai stall or startup to start earning passive income.",12,MUTED,false),FigmaUi.Style.BODY_S),12);button(c,"BROWSE BUSINESSES",()->showTab(1));add(content,c,10);}
        spacer(content,8);}
    void hustle(){LinearLayout c=card();add(c,FigmaUi.style(text("THE HUSTLE",11,GOLD,true),FigmaUi.Style.LABEL_S),6);add(c,FigmaUi.style(text("Every empire starts with one move.",17,WHITE,true),FigmaUi.Style.TITLE_M),8);line(c,"Earn "+money(tapValue)+" per tap and unlock bigger opportunities.",MUTED);button(c,"✦  TAP TO EARN  "+money(tapValue),()->{cash+=tapValue;ledgerFlow(tapValue,false);simulation.runEarned=Simulation.safe(simulation.runEarned+tapValue);floatText(hustleButton,"+"+money(tapValue),GREEN);moneyView.animate().cancel();moneyView.setScaleX(1.04f);moneyView.setScaleY(1.04f);moneyView.animate().scaleX(1).scaleY(1).setDuration(180).start();earnXp(2);updateHeader();save();});hustleButton=c.getChildAt(c.getChildCount()-1);add(content,c,13);LinearLayout up=card();add(up,text("🚀  Upgrade your hustle",18,WHITE,true),8);double cost=Economy.price(250,1.8,tapLevel);line(up,"Tap income  "+money(tapValue)+"  →  "+money(tapValue+10),MUTED);buttonColor(up,"UPGRADE  •  "+money(cost),PANEL2,GOLD,()->{if(tapLevel>=200){toast("Hustle fully upgraded");return;}if(!spend(cost,"Hustle upgrade"))return;tapLevel++;tapValue+=10;earnXp(30);save();showTab(0);});add(content,up,18);}
    // ---- Hustles: short orders and contracts tied to your shops ----
    final java.util.List<Runnable> hustleTickers=new java.util.ArrayList<>();
    /** Buttons whose state depends on cash; refreshed every tick so "can afford" is always current. */
    final java.util.List<Runnable> liveTickers=new java.util.ArrayList<>();
    void styleBuy(TextView b,boolean afford){styleEnamel(b,afford?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.UNAVAILABLE);b.setAlpha(1f);}
    void hustlesCard(){hustleTickers.clear();if(totalOwned()<1)return;long now=System.currentTimeMillis();Hustle h=simulation.hustle;h.slots=hustleSlots();h.beginner=owned[1]==0&&!building(1)&&h.done==0;double[] net=new double[owned.length];for(int i=0;i<owned.length;i++)net[i]=owned[i]>0&&!taxSuspended(i)?Math.max(0,businessNet(i)):0;h.refill(owned,net,now);
        LinearLayout c=card();c.setBackground(IvoryEnamel.sheet(this,FigmaDarkTheme.dark));c.setPadding(dp(15),dp(14),dp(15),dp(12));LinearLayout hd=new LinearLayout(this);hd.setGravity(Gravity.CENTER_VERTICAL);hd.addView(FigmaUi.style(text("HUSTLES",11,GOLD,true),FigmaUi.Style.LABEL_S),new LinearLayout.LayoutParams(0,-2,1));
        hd.addView(FigmaUi.style(text("Reputation "+h.reputation+(h.reputationBonus()>0?" · +"+Math.round(h.reputationBonus()*100)+"% pay":""),11,MUTED,true),FigmaUi.Style.LABEL_S));add(c,hd,4);
        add(c,FigmaUi.style(text("Take orders, come back, collect. Late pickups pay less.",12,MUTED,false),FigmaUi.Style.BODY_S),6);
        int shown=0;for(int k=0;k<Hustle.MAX_SLOTS;k++){if(!h.hasOffer(k)&&!h.active(k))continue;hustleRow(c,k,now);shown++;}
        if(shown==0)add(c,FigmaUi.style(text("New orders arrive as your shops earn.",12,MUTED,false),FigmaUi.Style.BODY_S),8);
        add(content,c,12);}
    void hustleRow(LinearLayout parent,final int k,long now){final Hustle h=simulation.hustle;final int b=h.biz[k];
        if(parent.getChildCount()>2){View rule=new View(this);rule.setBackgroundColor(FigmaDarkTheme.BORDER);parent.addView(rule,new LinearLayout.LayoutParams(-1,1));}
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(10),0,dp(10));LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(40),dp(40));il.rightMargin=dp(10);r.addView(industryTile(b,40,20),il);
        LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));TextView t=FigmaUi.style(text(Hustle.JOBS[b][h.job[k]],14,WHITE,true),FigmaUi.Style.TITLE_S);t.setMaxLines(2);add(col,t,2);
        final TextView sub=FigmaUi.style(text("",12,MUTED,false),FigmaUi.Style.BODY_S);add(col,sub,0);final FigmaUi.SegmentBar[] bar={null};
        if(h.active(k)){bar[0]=new FigmaUi.SegmentBar(this,new double[]{0,1},new int[]{SAFFRON,FigmaUi.TINT});LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(5));bl.topMargin=dp(6);col.addView(bar[0],bl);}
        boolean ready=h.ready(k,now);TextView btn;
        if(!h.active(k)){btn=pillButton("Start "+money(h.cost[k]),SAFFRON,FigmaUi.ON_ACCENT,()->startHustle(k));sub.setText(NAMES[b]+" · "+h.minutes[k]+" min · pays "+money(h.payout[k]*(1+h.reputationBonus())));
            TextView skip=FigmaUi.style(text("Skip",11,MUTED,true),FigmaUi.Style.LABEL_S);skip.setPadding(0,dp(4),0,0);skip.setOnClickListener(v->skipHustle(k));col.addView(skip);}
        else if(ready){btn=pillButton("Collect "+money(h.collectValue(k,now)),SAFFRON,FigmaUi.ON_ACCENT,()->collectHustle(k));sub.setText(h.late(k,now)?"Customer kept waiting · pays 70% now":"Done! Collect within "+FigmaUi.duration(Math.max(0,(h.endsAt(k)+h.graceMs(k)-now)/1000)));sub.setTextColor(h.late(k,now)?RED:GREEN);if(bar[0]!=null)bar[0].setVisibility(View.GONE);}
        else{btn=pillButton("Working…",PANEL2,MUTED,()->toast("Ready in "+BusinessStatus.remainingTime(h.remaining(k,System.currentTimeMillis()))));}
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-2,dp(48));bl.leftMargin=dp(8);r.addView(btn,bl);parent.addView(r);
        if(h.active(k)&&!ready){final boolean[] flipped={false};Runnable tick=()->{long tn=System.currentTimeMillis();if(!h.active(k))return;long rem=h.remaining(k,tn);sub.setText((rem>0?"Ready in "+BusinessStatus.remainingTime(rem):"Ready to collect")+" · pays "+money(h.payout[k]*(1+h.reputationBonus())));if(bar[0]!=null){double f=Math.max(0,Math.min(1,1-rem/(double)(h.minutes[k]*60_000L)));bar[0].values[0]=f;bar[0].values[1]=1-f;bar[0].invalidate();}if(rem==0&&!flipped[0]){flipped[0]=true;handler.post(()->{refreshHustleSurface();});}};tick.run();hustleTickers.add(tick);}}
    boolean showingHustles(){return selectedTab==0||(selectedTab==4&&empireView==12);}
    void refreshHustleSurface(){if(showingHustles())showTab(selectedTab);}
    /** Commit cash, progression and the exact revised order board before exposing the change. */
    private boolean commitHustle(Hustle next,double cashAfter,double earningsAfter,double xpAfter,long now){
        if(cloudRestoring||settlingSales){toast(shell(ShellLanguage.Key.HUSTLE_SAVE_FAILED));return false;}
        java.util.Map<String,Object> state=snapshot();
        next.write(state);
        state.put("cash",Double.doubleToRawLongBits(cashAfter));
        state.put("runEarned",Double.doubleToRawLongBits(earningsAfter));
        state.put("xp",Double.doubleToRawLongBits(xpAfter));
        if(!saveStore.save(state,now)){toast(shell(ShellLanguage.Key.HUSTLE_SAVE_FAILED));return false;}
        simulation.hustle.apply(next);cash=cashAfter;simulation.runEarned=earningsAfter;xp=xpAfter;
        lastDiskSave=now;recordClock(lastSaved);saveFailureShown=false;saveAfterSales=false;
        savedSalesRows();cloudUpload(false);
        return true;
    }
    void startHustle(int k){
        Hustle h=simulation.hustle;
        if(!h.hasOffer(k))return;
        if(taxSuspended(h.biz[k])){closedToast(h.biz[k]);return;}
        long now=System.currentTimeMillis();
        Hustle next=h.draft();
        double c=next.start(k,now,cash);
        if(c<0){toast("Need "+money(h.cost[k]-cash)+" more to start");return;}
        if(!commitHustle(next,Simulation.safe(cash-c),simulation.runEarned,xp,now))return;
        ledger("Started a hustle");Sfx.play(Sfx.BUY);refreshHustleSurface();toast("Started: "+Hustle.JOBS[h.biz[k]][h.job[k]]);
    }
    void skipHustle(int k){
        Hustle h=simulation.hustle;
        if(!h.hasOffer(k))return;
        Hustle next=h.draft();next.skip(k);
        if(commitHustle(next,cash,simulation.runEarned,xp,System.currentTimeMillis()))refreshHustleSurface();
    }
    void collectHustle(int k){
        Hustle h=simulation.hustle;
        long now=System.currentTimeMillis();
        if(!h.ready(k,now))return;
        int b=h.biz[k];
        String name=Hustle.JOBS[b][h.job[k]];
        Hustle next=h.draft();
        Hustle.Result r0=next.collect(k,now,simulation.upgrades[b],random.nextDouble());
        if(r0==null)return;
        Hustle.Result r=festivalNow()>=0?new Hustle.Result(Math.round(r0.paid*FESTIVAL_HUSTLE_BONUS),r0.outcome):r0;
        // Include Munim-ji's one-time bonus in the same atomic save as the first payout.
        boolean starter=next.claimStarterBonus(owned[1]>0||building(1),playerPrefs().getBoolean("seedGiven",false));
        double total=r.paid+(starter?SEED_MONEY:0);
        if(!commitHustle(next,Simulation.safe(cash+total),Simulation.safe(simulation.runEarned+total),Economy.balance(xp+15,0),now))return;
        ledger(starter?"Hustle payout + starting bonus":"Hustle payout");
        Sfx.play(r.outcome==2?Sfx.CLOSE:Sfx.COIN);refreshHustleSurface();floatText(moneyView,"+"+money(r.paid),GREEN);
        if(starter)rewardReveal("MUNIM-JI'S SEED MONEY","Open your Kirana Shop!",SEED_MONEY,"Your first hustle impressed the city",CityArt.MUNIM);
        toast(r.outcome==2?(random.nextBoolean()?"Rain spoiled part of the order":"The customer cancelled half")+": +"+money(r.paid):r.outcome==1?"Paid late: +"+money(r.paid):name+" done! +"+money(r.paid));
    }
    // ---- Watch a video for cash (replaces tap-to-earn, which paid far faster than shops) ----
    static final int VIDEO_PER_DAY=SaveCodec.VIDEO_DAILY_LIMIT;
    static final long VIDEO_COOLDOWN_MS=180_000L;
    static final double VIDEO_MIN=200,VIDEO_MINUTES=10;
    private int videoDay=-1,videoCount,licenceMask;
    private long videoNextAt;
    /** About ten minutes of current income, at least ₹200. */
    double videoReward(){return Math.max(VIDEO_MIN,Math.floor(Math.max(0,income())*60*VIDEO_MINUTES));}
    int videosUsedToday(){return videosUsedOn(utcDay());}
    private int videosUsedOn(int day){return videoDay==day?videoCount:0;}
    long videoWaitMs(){return Math.max(0,videoNextAt-System.currentTimeMillis());}
    void videoCard(){int used=videosUsedToday();boolean done=used>=VIDEO_PER_DAY;long wait=videoWaitMs();double reward=videoReward();
        LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(14),dp(13),dp(13),dp(13));GradientDrawable bg=shape(PANEL,16);bg.setStroke(dp(1),done?FigmaDarkTheme.BORDER:SAFFRON);c.setBackground(bg);
        LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(40),dp(40));il.rightMargin=dp(12);c.addView(iconTile("coin",SAFFRON,FigmaUi.PRIMARY_SOFT,40,22,12),il);LinearLayout col=vertical();c.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        add(col,FigmaUi.style(text("WATCH & EARN",10,GOLD,true),FigmaUi.Style.LABEL_S),2);add(col,FigmaUi.style(text(done?"All videos watched today":"Watch a short video for "+money(reward),14,WHITE,true),FigmaUi.Style.TITLE_S),1);
        add(col,FigmaUi.style(text(done?"Back tomorrow for "+VIDEO_PER_DAY+" more":wait>0?"Next video in "+FigmaUi.duration(wait/1000+1):(VIDEO_PER_DAY-used)+" of "+VIDEO_PER_DAY+" left today",11,MUTED,false),FigmaUi.Style.BODY_S),0);
        boolean can=!done&&wait==0;TextView go=pillButton(can?"▶ +"+money(reward):done?"Done":"Wait",can?SAFFRON:PANEL2,can?FigmaUi.ON_ACCENT:MUTED,()->watchVideo());go.setContentDescription("Watch a video to earn "+money(reward));LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-2,dp(44));gl.leftMargin=dp(8);c.addView(go,gl);add(content,c,12);
        if(!done&&wait>0)handler.postDelayed(()->{if(selectedTab==0)showTab(0);},wait+200);}
    void watchVideo(){if(videosUsedToday()>=VIDEO_PER_DAY){toast("All "+VIDEO_PER_DAY+" videos watched today. Back tomorrow!");return;}long wait=videoWaitMs();if(wait>0){toast("Next video in "+FigmaUi.duration(wait/1000+1));return;}
        if(!adReady()){toast("No video available right now. Try again in a minute.");return;}
        showAd(new Ads.Reward(){public void granted(){claimWatchAndEarn();}
            public void unavailable(){toast("No video available right now. Try again in a minute.");}});}
    boolean claimWatchAndEarn(){
        if(recoveryBlocked||cloudRestoring||settlingSales)return false;
        settle();
        long now=System.currentTimeMillis();
        int day=(int)(now/86_400_000L),used=videosUsedOn(day);
        if(used>=VIDEO_PER_DAY||videoNextAt>now)return false;
        double reward=videoReward(),nextCash=Simulation.safe(cash+reward);
        double nextRun=Simulation.safe(simulation.runEarned+reward),nextXp=Economy.balance(xp+10,0);
        long nextVideo=now+VIDEO_COOLDOWN_MS;
        java.util.Map<String,Object> staged=snapshot();
        staged.put("cash",Double.doubleToRawLongBits(nextCash));
        staged.put("runEarned",Double.doubleToRawLongBits(nextRun));
        staged.put("xp",Double.doubleToRawLongBits(nextXp));
        staged.put("videoDay",day);staged.put("videoCount",used+1);staged.put("videoNextAt",nextVideo);
        if(!saveStore.save(staged,now)){toast("Could not save the video reward. No daily use was deducted. Please try again.");return false;}
        cash=nextCash;simulation.runEarned=nextRun;xp=nextXp;
        videoDay=day;videoCount=used+1;videoNextAt=nextVideo;
        finishAtomicEconomyAction(now,"Bonus reward");
        Sfx.play(Sfx.COIN);showTab(selectedTab);floatText(moneyView,"+"+money(reward),GREEN);toast("+"+money(reward)+" for watching");
        return true;
    }
    // ---- Rewards scale with income so they help without replacing shops (22 Nov rebalance) ----
    double scaled(double minutes,double floor){return Math.max(floor,Math.round(Math.max(0,income())*60*minutes/10)*10.0);}
    double missionReward(){return scaled(10,200);}
    double dailyRewardAmount(int streak){return scaled(15,300)*STREAK_MULT[streak-1];}
    static final double[] STREAK_MULT={1,1.2,1.5,1.8,2.2,2.6,3.5};
    /** Day 1-7 of the login streak that the next (or today's) claim counts as; missing a day restarts at 1. */
    int streakDay(int today){return DailyLoginClaim.streakFor(today,dailyClaimDay,recordedDailyStreak());}
    int recordedDailyStreak(){
        if(dailyStreak>0)return dailyStreak;
        return DailyLoginClaim.legacyStreak(dailyClaimDay,
            playerPrefs().getLong("streakDay",-9),playerPrefs().getInt("streak",0));
    }
    void wealthJourney(){
        double worth=cash+assets();double[] goals={10000,100000,1000000,10000000,100000000};
        String[] ranks={"Street Hustler","Local Entrepreneur","City Tycoon","Crorepati","Empire Legend"};
        int index=0;while(index<goals.length-1 && worth>=goals[index])index++;
        double previous=index==0?0:goals[index-1];double fraction=Math.max(0,Math.min(1,(worth-previous)/(goals[index]-previous)));
        LinearLayout c=card();add(c,text("✦  YOUR EMPIRE JOURNEY",12,GOLD,true),9);
        add(c,text(ranks[index],20,WHITE,true),5);
        line(c,"Net worth "+money(worth)+"  /  "+money(goals[index]),MUTED);
        ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000);progress.setProgress((int)(fraction*1000));
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(GOLD));
        progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(PANEL2));
        LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(-1,dp(9));bar.topMargin=dp(9);c.addView(progress,bar);
        add(content,c,13);
    }
    void quick(String icon,String name,String description,int tab){LinearLayout c=card();LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);c.addView(r);TextView i=text(icon,27,GOLD,true);i.setPadding(0,0,dp(14),0);r.addView(i);LinearLayout labels=vertical();r.addView(labels,new LinearLayout.LayoutParams(0,-2,1));add(labels,text(name,17,WHITE,true),3);add(labels,text(description,12,MUTED,false),0);r.addView(text("›",28,GOLD,true));c.setOnClickListener(v->showTab(tab));add(content,c,10);}
    boolean spend(double n){return spend(n,"Purchase");}
    boolean spend(double n,String why){settle();if(!Economy.canSpend(cash,n)){toast("Not enough cash — keep building!");return false;}cash-=n;if(INTRADAY_ALPHA)intraday=intraday.limit(cash);ledger(why);return true;}
    // ---- Businesses (Figma 12:2 list, 15:224 detail, 15:349 buy sheet) ----
    int industryOf(int j){return GameContent.BUSINESS_INDUSTRY[j];}
    double businessNet(int j){return simulation.businessGross(j,RATE[j],owned[j])-simulation.businessCosts(j,RATE[j],owned[j]);}
    double unitNet(int j){if(owned[j]>0)return businessNet(j)/owned[j];int s=simulation.staff[j];simulation.staff[j]=0;double n=simulation.businessGross(j,RATE[j],1)-simulation.businessCosts(j,RATE[j],1);simulation.staff[j]=s;return n;}
    double upgradeGain(int j){int u=simulation.upgrades[j];double before=businessNet(j);simulation.upgrades[j]=u+1;double after=businessNet(j);simulation.upgrades[j]=u;return after-before;}
    int staffCap(int j){return Math.min(20,owned[j]*5);}
    String cityName(){if(!CityTravelPreview.ENABLED)return "Mumbai";int c=Math.max(0,Math.min(Simulation.Progression.CITIES.length-1,simulation.city));return Simulation.Progression.CITIES[c];}
    /** Units and total cost for the current ×1/×10/MAX selection. */
    double[] buyPlan(int j){int want=buyMode==0?100000:buyMode;double total=0;int n=0;while(n<want&&owned[j]+n<1000000){double next=Economy.price(COST[j],1.16,owned[j]+n);if(buyMode==0&&total+next>cash)break;total+=next;n++;}if(n==0)return new double[]{1,Economy.price(COST[j],1.16,owned[j])};return new double[]{n,total};}
    void buyUnits(int j,int n,double total){if(taxSuspended(j)){closedToast(j);return;}if(level()<LEVEL_REQ[j]){toast("Unlocks at level "+LEVEL_REQ[j]);return;}if(!licensed(j)){licenceSheet(j);return;}if(building(j)){constructionSheet(j);return;}if(owned[j]+n>1000000){toast("Maximum businesses reached");return;}if(!spend(total,"Bought "+NAMES[j]))return;final boolean firstOpen=owned[j]==0;floatText(moneyView,"−"+money(total),SAFFRON);if(owned[j]==0&&Construction.buildMs(j)>0){simulation.building[j]=n;simulation.buildUntil[j]=System.currentTimeMillis()+Construction.buildMs(j);toast("Construction started · "+NAMES[j]+" opens in "+FigmaUi.duration(Math.max(1,Construction.buildMs(j)/1000)));}else owned[j]+=n;earnXp((40+GameContent.BUSINESS_LEVEL[j]*10)*(double)n);save();Sfx.play(Sfx.BUY);showTab(selectedTab==0?0:1);if(firstOpen&&!tutorialActive())celebrateArt("NEW BUSINESS",NAMES[j],(Construction.buildMs(j)>0?"Construction started":"Now open")+" · +"+(int)((40+GameContent.BUSINESS_LEVEL[j]*10)*(double)n)+" XP",CityArt.SPRITES[Math.min(CityArt.SPRITES.length-1,j)][0]);}
    android.widget.FrameLayout industryTile(int j,int size,int icon){return buildingTile(j,size);}
    /** Illustration centred on a flat tint: property and luxury pictures. */
    android.widget.FrameLayout artBanner(int res,int tint,String description){android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.setBackgroundColor(tint);android.widget.ImageView iv=new android.widget.ImageView(this);iv.setImageResource(res);iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);iv.setContentDescription(description);f.addView(iv,new android.widget.FrameLayout.LayoutParams(-1,-1));f.setPadding(dp(12),dp(10),dp(12),dp(8));return f;}
    int luxurySoft(int kind){return kind==0?FigmaUi.PRIMARY_SOFT:kind==1?FigmaUi.GAIN_SOFT:kind==2?FigmaUi.SECONDARY_SOFT:FigmaUi.SKY_SOFT;}
    /** Business art at its current growth look (first look when not yet built), on a soft tile. */
    android.widget.FrameLayout buildingTile(int j,int size){int ind=industryOf(j);android.widget.FrameLayout f=new android.widget.FrameLayout(this);GradientDrawable bg=shape(FigmaUi.INDUSTRY_SOFT[ind],14);f.setBackground(bg);f.setClipToOutline(true);android.widget.ImageView iv=new android.widget.ImageView(this);int st=Math.max(1,CityArt.stage(owned[j]));iv.setImageResource(CityArt.SPRITES[Math.min(CityArt.SPRITES.length-1,j)][st-1]);iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);iv.setAdjustViewBounds(false);iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);if(owned[j]==0)iv.setAlpha(.55f);int pad=Math.max(2,size/14);f.addView(iv,new android.widget.FrameLayout.LayoutParams(-1,-1));f.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));f.setMinimumWidth(dp(size));f.setMinimumHeight(dp(size));return f;}
    TextView pillButton(String label,int bg,int fg,Runnable action){TextView b=FigmaUi.style(text(label,13,fg,true),FigmaUi.Style.NUMBER_S);b.setGravity(Gravity.CENTER);b.setSingleLine(true);b.setMinHeight(dp(48));b.setMinWidth(dp(88));b.setPadding(dp(14),0,dp(14),0);styleEnamel(b,enamelRole(bg,fg));FigmaUi.fitWidth(b,11);b.setFocusable(true);b.setClickable(true);b.setOnClickListener(v->{buzz(v);action.run();});pressBounce(b);return b;}
    /** Game feel: buttons squash when pressed and spring back, like a physical key. Touch is passed on, so taps still work. */
    void pressBounce(final View v){v.setOnTouchListener((x,e)->{if(!CityView.animations||reducedMotion())return false;int a=e.getActionMasked();if(a==android.view.MotionEvent.ACTION_DOWN)x.animate().scaleX(.93f).scaleY(.93f).setDuration(70).start();else if(a==android.view.MotionEvent.ACTION_UP||a==android.view.MotionEvent.ACTION_CANCEL)x.animate().scaleX(1f).scaleY(1f).setDuration(190).setInterpolator(new android.view.animation.OvershootInterpolator(3f)).start();return false;});}
    void business(){if(detailBusiness>=0&&detailBusiness<NAMES.length){businessDetail(detailBusiness);return;}
        if(supplyTrial()){businessDashboard();return;}
        LinearLayout title=new LinearLayout(this);title.setGravity(Gravity.CENTER_VERTICAL);title.addView(FigmaUi.style(text("Business",22,WHITE,true),FigmaUi.Style.TITLE_M),new LinearLayout.LayoutParams(0,-2,1));((TextView)title.getChildAt(0)).setTextSize(22);
        android.widget.FrameLayout search=iconTile("search",WHITE,PANEL2,44,20,22);search.setContentDescription("Search businesses");search.setClickable(true);search.setOnClickListener(v->businessSearch());title.addView(search,new LinearLayout.LayoutParams(dp(44),dp(44)));add(content,title,12);bizSegment(false);
        int ownedCount=0;double total=0;for(int i=0;i<owned.length;i++){ownedCount+=owned[i]>0?1:0;if(owned[i]>0)total+=businessNet(i);}
        LinearLayout sum=card();sum.setOrientation(LinearLayout.HORIZONTAL);sum.setGravity(Gravity.CENTER_VERTICAL);sum.setPadding(dp(16),dp(14),dp(12),dp(14));LinearLayout sc=vertical();sum.addView(sc,new LinearLayout.LayoutParams(0,-2,1));add(sc,FigmaUi.style(text(ownedCount+" OWNED · TOTAL INCOME",11,MUTED,true),FigmaUi.Style.LABEL_S),4);
        LinearLayout tr=new LinearLayout(this);tr.setGravity(Gravity.CENTER_VERTICAL);tr.addView(new FigmaUi.Icon(this,"bolt",GREEN),new LinearLayout.LayoutParams(dp(20),dp(20)));TextView tv=FigmaUi.style(text(rate(total),22,WHITE,true),FigmaUi.Style.NUMBER_M);tv.setTextSize(22);tv.setSingleLine(true);FigmaUi.fitWidth(tv,12);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(0,-2,1);tl.leftMargin=dp(6);tr.addView(tv,tl);sc.addView(tr);
        LinearLayout seg=new LinearLayout(this);seg.setPadding(dp(3),dp(3),dp(3),dp(3));seg.setBackground(shape(BG,12));String[] modes={"×1","×10","MAX"};int[] values={1,10,0};for(int m=0;m<3;m++){final int v=values[m];boolean on=buyMode==v;TextView o=FigmaUi.style(text(modes[m],13,on?FigmaUi.ON_ACCENT:MUTED,true),FigmaUi.Style.LABEL_M);o.setLetterSpacing(0);o.setGravity(Gravity.CENTER);o.setMinWidth(dp(44));o.setMinHeight(dp(48));styleEnamel(o,on?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.SECONDARY);o.setContentDescription("Buy quantity "+modes[m]+(on?", selected":""));o.setOnClickListener(x->{buyMode=v;showTab(1);});seg.addView(o);}sum.addView(seg);add(content,sum,14);
        android.widget.HorizontalScrollView hs=new android.widget.HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);hs.setHorizontalFadingEdgeEnabled(true);hs.setFadingEdgeLength(dp(28));LinearLayout chips=new LinearLayout(this);hs.addView(chips);
        if(!businessQuery.isEmpty())filterChip(chips,"“"+businessQuery+"”  ✕",true,()->{businessQuery="";showTab(1);});filterChip(chips,"All",businessFilter<0,()->{businessFilter=-1;showTab(1);});filterChip(chips,"Owned",businessFilter==0,()->{businessFilter=0;showTab(1);});for(int k=0;k<GameContent.INDUSTRIES.length;k++){final int f=k+1;filterChip(chips,GameContent.INDUSTRIES[k],businessFilter==f,()->{businessFilter=f;showTab(1);});}add(content,hs,18);
        java.util.List<Integer> mine=new java.util.ArrayList<>(),market=new java.util.ArrayList<>();for(int i=0;i<NAMES.length;i++){if(businessFilter>0&&industryOf(i)!=businessFilter-1)continue;if(!businessQuery.isEmpty()&&!NAMES[i].toLowerCase(Locale.US).contains(businessQuery.toLowerCase(Locale.US)))continue;if(owned[i]>0)mine.add(i);else if(businessFilter!=0)market.add(i);}
        String[] sorts={"Income","Value","Upgrades"};java.util.Collections.sort(mine,(a,b)->businessSort==1?Double.compare(Simulation.Business.saleValue(RESALE[b],owned[b],simulation.upgrades[b]),Simulation.Business.saleValue(RESALE[a],owned[a],simulation.upgrades[a])):businessSort==2?Integer.compare(simulation.upgrades[b],simulation.upgrades[a]):Double.compare(businessNet(b),businessNet(a)));
        sectionHeader("Your businesses","Sort: "+sorts[businessSort]+"  ›",()->{businessSort=(businessSort+1)%3;showTab(1);});
        if(mine.isEmpty()){LinearLayout e=card();add(e,FigmaUi.style(text(businessQuery.isEmpty()?"No businesses here yet":"No owned businesses match",15,WHITE,true),FigmaUi.Style.TITLE_S),4);add(e,FigmaUi.style(text("Buy one below to start earning every second — even offline.",12,MUTED,false),FigmaUi.Style.BODY_S),0);add(content,e,12);}
        bizGrid(mine);
        if(businessFilter!=0){sectionHeader("Available to buy",market.size()+" listed",null);if(market.isEmpty()){LinearLayout e=card();add(e,FigmaUi.style(text("Everything in this view is already yours.",13,MUTED,false),FigmaUi.Style.BODY_S),0);add(content,e,12);}bizGrid(market);}}
    BusinessStatus.State businessState(int i){
        boolean ownedNow=owned[i]>0;
        if(ownedNow)supplies.activate(i,owned[i]);
        return BusinessStatus.of(ownedNow,building(i),ownedNow&&taxSuspended(i),
            supplies.available(i,owned[i]),level()>=LEVEL_REQ[i]&&licensed(i));
    }
    double sellingNet(int i){
        return businessState(i)==BusinessStatus.State.SELLING?
                businessNet(i)*prestigeBonus()*Boost.factor(simulation.boostSeconds):0;
    }
    void businessDashboard(){
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(gameText("Businesses",26,WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
        android.widget.FrameLayout search=iconTile("search",WHITE,PANEL2,48,22,16);
        search.setContentDescription("Search businesses");search.setFocusable(true);
        search.setOnClickListener(v->{buzz(v);businessSearch();});
        top.addView(search,new LinearLayout.LayoutParams(dp(48),dp(48)));add(content,top,9);

        boolean dark=FigmaDarkTheme.dark;
        LinearLayout summary=vertical();summary.setPadding(dp(12),dp(8),dp(12),dp(9));
        GradientDrawable tone=gradient(dark?0xff34382c:0xfff2f5de,dark?0xff262a22:0xffe8efc7,17);
        tone.setStroke(dp(1),dark?0xff687b50:0xffb6c986);summary.setBackground(tone);
        LinearLayout cashLine=new LinearLayout(this);cashLine.setGravity(Gravity.CENTER_VERTICAL);
        TextView caption=text("NET SHOP SALES",10,dark?0xffdce9bd:0xff425a34,true);caption.setLetterSpacing(.07f);
        cashLine.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        TextView total=gameText("",20,dark?0xffe0efbc:0xff293d1e,true);
        total.setMaxWidth(dp(146));total.setSingleLine(true);FigmaUi.fitWidth(total,12);cashLine.addView(total);
        add(summary,cashLine,6);
        LinearLayout flags=new LinearLayout(this);flags.setGravity(Gravity.CENTER_VERTICAL);
        TextView[] totals=new TextView[3];
        for(int k=0;k<3;k++){
            TextView t=text("",11,dark?0xffe6efd4:0xff3f532e,true);
            t.setGravity(Gravity.CENTER);t.setMinHeight(dp(28));t.setBackground(shape(dark?0xff404b34:0xfff7fae8,10));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(k>0)lp.leftMargin=dp(4);
            flags.addView(t,lp);totals[k]=t;
        }
        add(summary,flags,0);add(content,summary,12);
        Runnable numbers=()->{
            int selling=0,attention=0,buildingCount=0;double rateNow=0;
            for(int j=0;j<NAMES.length;j++){
                switch(businessState(j)){
                    case SELLING:selling++;rateNow+=sellingNet(j);break;
                    case EMPTY:case TAX_CLOSED:attention++;break;
                    case BUILDING:buildingCount++;break;
                    default:break;
                }
            }
            setLabel(total,rate(rateNow));
            setLabel(totals[0],selling+" selling");setLabel(totals[1],attention+" paused");setLabel(totals[2],buildingCount+" building");
        };
        numbers.run();liveTickers.add(numbers);

        android.widget.HorizontalScrollView hs=new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);LinearLayout chips=new LinearLayout(this);hs.addView(chips);
        if(!businessQuery.isEmpty())filterChip(chips,"“"+businessQuery+"”  ✕",true,()->{businessQuery="";showTab(1);});
        filterChip(chips,"All",businessFilter<0,()->{businessFilter=-1;showTab(1);});
        filterChip(chips,"Yours",businessFilter==0,()->{businessFilter=0;showTab(1);});
        for(int k=0;k<GameContent.INDUSTRIES.length;k++){final int f=k+1;
            filterChip(chips,GameContent.INDUSTRIES[k],businessFilter==f,()->{businessFilter=f;showTab(1);});
        }
        add(content,hs,11);
        java.util.List<Integer> mine=new java.util.ArrayList<>(),works=new java.util.ArrayList<>(),offers=new java.util.ArrayList<>();
        for(int j=0;j<NAMES.length;j++){
            if(businessFilter>0&&industryOf(j)!=businessFilter-1)continue;
            if(!businessQuery.isEmpty()&&!NAMES[j].toLowerCase(Locale.ROOT).contains(businessQuery.toLowerCase(Locale.ROOT)))continue;
            if(building(j))works.add(j);else if(owned[j]>0)mine.add(j);else if(businessFilter!=0)offers.add(j);
        }
        String[] sort={"Status","Value","Upgrades"};
        java.util.Collections.sort(mine,(x,y)->businessSort==1?Double.compare(Simulation.Business.saleValue(RESALE[y],owned[y],simulation.upgrades[y]),Simulation.Business.saleValue(RESALE[x],owned[x],simulation.upgrades[x])):
                businessSort==2?Integer.compare(simulation.upgrades[y],simulation.upgrades[x]):
                Integer.compare(BusinessStatus.priority(businessState(x)),BusinessStatus.priority(businessState(y))));
        sectionHeader("Your businesses","Sort: "+sort[businessSort]+"  ›",()->{businessSort=(businessSort+1)%3;showTab(1);});
        for(int j:mine)managedShopCard(j);
        for(int j:works)managedShopCard(j);
        if(mine.isEmpty()&&works.isEmpty()){
            LinearLayout empty=card();add(empty,gameText(businessFilter==0?"Nothing open yet":"No matches in your businesses",15,WHITE,true),3);
            add(empty,text("New shops get starter supplies when construction finishes.",13,MUTED,false),0);add(content,empty,9);
        }
        if(!offers.isEmpty()){
            sectionHeader("Open a new business",offers.size()+" listed",null);
            for(int j:offers)marketCard(j);
        }else if(!businessQuery.isEmpty()&&mine.isEmpty()&&works.isEmpty()){
            button(content,"Clear search",()->{businessQuery="";showTab(1);});
        }
        // Real Estate has its own Menu tile. Purchase quantity stays within the Expand sheet.
    }
    static void setLabel(TextView v,String next){if(!next.contentEquals(v.getText()))v.setText(next);}
    void managedShopCard(int j){
        boolean dark=FigmaDarkTheme.dark;
        LinearLayout c=vertical();c.setPadding(dp(11),dp(10),dp(11),dp(11));
        GradientDrawable face=shape(dark?0xff372f27:0xfffff9e9,17);
        face.setStroke(dp(1),dark?0xff79634a:0xffdfc49a);c.setBackground(face);
        int ink=dark?0xffffecd2:IvoryEnamel.COCOA,soft=dark?0xffd9ba9a:IvoryEnamel.COCOA_SOFT;
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(buildingTile(j,53),new LinearLayout.LayoutParams(dp(53),dp(53)));
        LinearLayout col=vertical();LinearLayout.LayoutParams colLp=new LinearLayout.LayoutParams(0,-2,1);colLp.leftMargin=dp(10);row.addView(col,colLp);
        add(col,gameText(NAMES[j],17,ink,true),2);
        TextView badge=text("",11,soft,true);add(col,badge,2);
        TextView detail=text("",12,soft,false);add(col,detail,0);add(c,row,8);
        LinearLayout actions=new LinearLayout(this);
        TextView main=gameButton("Supplies",true,()->{
            switch(businessState(j)){
                case BUILDING:constructionSheet(j);break;
                case TAX_CLOSED:openEmpire(6);break;
                default:supplyPopup(j);break;
            }
        });
        main.setTextSize(14);main.setMinHeight(dp(48));actions.addView(main,new LinearLayout.LayoutParams(0,-2,1));
        TextView more=null;
        if(!building(j)){
            more=pillButton("Expand",PANEL2,WHITE,()->expandShopSheet(j));more.setMinHeight(dp(48));
            more.setContentDescription("Expand "+NAMES[j]);LinearLayout.LayoutParams moreLp=new LinearLayout.LayoutParams(0,-2,1);moreLp.leftMargin=dp(7);actions.addView(more,moreLp);
        }
        add(c,actions,0);add(content,c,10);
        final TextView expand=more;
        Runnable status=()->{
            String label,detailText,cta;int statusInk;
            switch(businessState(j)){
                case BUILDING:
                    label="Building";detailText=BusinessStatus.countdown(simulation.buildUntil[j]-System.currentTimeMillis());
                    cta="View construction";statusInk=dark?0xfff6d896:0xff755011;break;
                case TAX_CLOSED:
                    label="Closed for taxes";detailText="Sales paused";
                    cta="Review taxes";statusInk=dark?0xffffb791:0xff853821;break;
                case EMPTY:
                    label="Out of stock";detailText="Sales paused";
                    cta="Restock";statusInk=dark?0xffffca9b:0xff884418;break;
                default:
                    label="Selling";detailText=rate(sellingNet(j))+" • "+BusinessStatus.stockTime(supplies.available(j,owned[j]));
                    cta="Supplies";statusInk=dark?0xffa9d89f:0xff276534;break;
            }
            setLabel(badge,label);badge.setTextColor(statusInk);setLabel(detail,detailText);
            if(!cta.contentEquals(main.getText()))setLabel(main,cta);
            main.setContentDescription(cta+" — "+NAMES[j]);
            if(expand!=null)expand.setVisibility(taxSuspended(j)?View.GONE:View.VISIBLE);
        };
        status.run();liveTickers.add(status);
    }
    void expandShopSheet(int j){
        if(owned[j]<=0||building(j)||taxSuspended(j))return;
        android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout sheet=vertical();sheet.setPadding(dp(18),dp(16),dp(18),dp(20));
        add(sheet,gameText("Expand "+NAMES[j],22,WHITE,true),6);
        add(sheet,text("More units use the same stock faster.",13,MUTED,false),10);
        LinearLayout sizes=new LinearLayout(this);
        String[] labels={"×1","×10","Max"};int[] values={1,10,0};
        for(int k=0;k<3;k++){
            int qty=values[k];TextView size=pillButton(labels[k],buyMode==qty?SAFFRON:PANEL2,WHITE,()->{buyMode=qty;d.dismiss();expandShopSheet(j);});
            size.setMinWidth(0);size.setContentDescription("Buy quantity "+labels[k]+(buyMode==qty?", selected":""));sizes.addView(size,new LinearLayout.LayoutParams(0,-2,1));
        }
        add(sheet,sizes,10);
        double[] quote=buyPlan(j);int units=(int)quote[0];double cost=quote[1];boolean can=Economy.canSpend(cash,cost);
        add(sheet,text("Cash after expansion: "+money(cash-cost),13,can?MUTED:RED,true),10);
        add(sheet,gameButton(can?"Add "+units+" • "+money(cost):"Need "+money(cost-cash)+" more",can,()->{
            if(owned[j]<=0||building(j)||taxSuspended(j)||!Economy.canSpend(cash,cost))return;
            d.dismiss();buyUnits(j,units,cost);
        }),8);
        add(sheet,sheetDismiss("Cancel",d::dismiss),0);showEnamelSheet(d,sheet,false);
    }
    void filterChip(LinearLayout row,String label,boolean on,Runnable action){TextView c=FigmaUi.style(text(label,13,on?GOLD:WHITE,true),FigmaUi.Style.LABEL_M);c.setLetterSpacing(0);c.setGravity(Gravity.CENTER);c.setMinHeight(dp(40));c.setPadding(dp(16),0,dp(16),0);GradientDrawable bg=shape(on?FigmaUi.PRIMARY_SOFT:PANEL2,999);if(on)bg.setStroke(dp(1),SAFFRON);c.setBackground(bg);c.setContentDescription(label+(on?", selected":""));c.setOnClickListener(v->action.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(40));lp.rightMargin=dp(8);row.addView(c,lp);}
    void sectionHeader(String title,String action,Runnable click){LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);head.addView(FigmaUi.style(text(title,17,WHITE,true),FigmaUi.Style.TITLE_M),new LinearLayout.LayoutParams(0,-2,1));TextView a=FigmaUi.style(text(action,13,click==null?FigmaUi.TERTIARY_TEXT:GOLD,true),FigmaUi.Style.LABEL_M);a.setMinHeight(dp(44));a.setGravity(Gravity.CENTER_VERTICAL);if(click!=null)a.setOnClickListener(v->click.run());head.addView(a);add(content,head,6);}
    void ownedCard(int i){LinearLayout c=card();c.setPadding(dp(14),dp(14),dp(14),dp(14));LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);c.addView(r);LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(52),dp(52));il.rightMargin=dp(12);r.addView(industryTile(i,52,26),il);
        LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));LinearLayout nr=new LinearLayout(this);nr.setGravity(Gravity.CENTER_VERTICAL);TextView n=FigmaUi.style(text(NAMES[i],15,WHITE,true),FigmaUi.Style.TITLE_S);n.setSingleLine(true);n.setEllipsize(android.text.TextUtils.TruncateAt.END);nr.addView(n,new LinearLayout.LayoutParams(0,-2,1));TextView lv=FigmaUi.style(text("LV "+simulation.upgrades[i],10,GOLD,true),FigmaUi.Style.LABEL_S);lv.setPadding(dp(6),dp(2),dp(6),dp(2));lv.setBackground(shape(FigmaUi.PRIMARY_SOFT,999));LinearLayout.LayoutParams lvl=new LinearLayout.LayoutParams(-2,-2);lvl.leftMargin=dp(6);nr.addView(lv,lvl);add(col,nr,3);
        double net=businessNet(i);TextView sub=FigmaUi.style(text("×"+owned[i]+" · "+rate(net),13,net<0?RED:GREEN,true),FigmaUi.Style.NUMBER_S);sub.setSingleLine(true);add(col,sub,0);
        double[] plan=buyPlan(i);int n2=(int)plan[0];boolean afford=Economy.canSpend(cash,plan[1]);TextView buy=pillButton((buyMode==1?"Buy ":"×"+n2+" ")+money(Math.ceil(plan[1])),SAFFRON,FigmaUi.ON_ACCENT,()->{if(!Economy.canSpend(cash,plan[1])){toast("Need "+money(plan[1]-cash)+" more");return;}buyUnits(i,n2,plan[1]);});buy.setAlpha(afford?1f:.55f);buy.setContentDescription("Buy "+n2+" "+NAMES[i]+" for "+money(plan[1]));LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-2,dp(44));bl.leftMargin=dp(10);r.addView(buy,bl);
        c.setContentDescription(NAMES[i]+", "+owned[i]+" owned, net "+rate(net)+". Opens details.");c.setOnClickListener(v->openBusiness(i));add(content,c,12);}
    void marketCard(int i){boolean bld=building(i),noLic=!bld&&!licensed(i),locked=level()<LEVEL_REQ[i]||noLic;LinearLayout c=card();c.setPadding(dp(14),dp(14),dp(14),dp(14));LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);c.addView(r);android.widget.FrameLayout tile=industryTile(i,52,26);tile.setAlpha(locked?.5f:1f);LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(52),dp(52));il.rightMargin=dp(12);r.addView(tile,il);
        LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));TextView n=FigmaUi.style(text(NAMES[i],15,locked?MUTED:WHITE,true),FigmaUi.Style.TITLE_S);n.setSingleLine(true);n.setEllipsize(android.text.TextUtils.TruncateAt.END);add(col,n,2);TextView ms=FigmaUi.style(text(GameContent.INDUSTRIES[industryOf(i)]+" · "+(bld?"Under construction · "+FigmaUi.duration(Math.max(1,Construction.remainingMs(simulation.building[i],simulation.buildUntil[i],System.currentTimeMillis())/1000+1))+" left":noLic?"Licence: "+licenceRep()+" of "+Construction.licenceNeed(i)+" reputation":locked?"Unlocks at LV "+LEVEL_REQ[i]:"+"+rate(unitNet(i))+" per unit"),12,bld?GOLD:locked?FigmaUi.TERTIARY_TEXT:GREEN,false),FigmaUi.Style.BODY_S);ms.setSingleLine(true);ms.setEllipsize(android.text.TextUtils.TruncateAt.END);add(col,ms,0);
        double price=Economy.price(COST[i],1.16,0);View action;if(bld){TextView b=pillButton("Speed up",SAFFRON,FigmaUi.ON_ACCENT,()->constructionSheet(i));action=b;}else if(locked){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER);l.setPadding(dp(12),0,dp(12),0);l.setBackground(shape(PANEL2,12));l.addView(new FigmaUi.Icon(this,"lock",FigmaUi.TERTIARY_TEXT),new LinearLayout.LayoutParams(dp(14),dp(14)));TextView lt=FigmaUi.style(text(noLic?"Licence":"LV "+LEVEL_REQ[i],13,FigmaUi.TERTIARY_TEXT,true),FigmaUi.Style.NUMBER_S);LinearLayout.LayoutParams ll=new LinearLayout.LayoutParams(-2,-2);ll.leftMargin=dp(5);l.addView(lt,ll);l.setMinimumHeight(dp(44));l.setContentDescription(noLic?"Licence needed for "+NAMES[i]:"Locked until level "+LEVEL_REQ[i]);if(noLic){l.setClickable(true);l.setOnClickListener(v->licenceSheet(i));}action=l;}
        else{TextView b=pillButton("Buy "+money(price),SAFFRON,FigmaUi.ON_ACCENT,()->buySheet(i));b.setAlpha(Economy.canSpend(cash,price)?1f:.55f);action=b;}
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-2,dp(44));bl.leftMargin=dp(10);r.addView(action,bl);if(bld)c.setOnClickListener(v->constructionSheet(i));else if(noLic)c.setOnClickListener(v->licenceSheet(i));else if(!locked){c.setOnClickListener(v->buySheet(i));}add(content,c,12);}
    /** Figma 15:349 purchase confirmation bottom sheet. */
    void buySheet(int i){double price=Economy.price(COST[i],1.16,owned[i]);double perMin=unitNet(i);android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout s=vertical();s.setGravity(Gravity.CENTER_HORIZONTAL);s.setPadding(dp(20),dp(10),dp(20),dp(24));
        View handle=new View(this);handle.setBackground(shape(FigmaDarkTheme.dark?0xff9c7658:0xffbf9260,3));LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(dp(36),dp(4));hl.bottomMargin=dp(6);s.addView(handle,hl);
        TextView t=FigmaUi.style(text(owned[i]==0?"Open your "+NAMES[i]:"Expand "+NAMES[i],24,WHITE,true),FigmaUi.Style.TITLE_M);sheetTitle(t,24);LinearLayout.LayoutParams ttl=new LinearLayout.LayoutParams(-1,-2);ttl.topMargin=dp(14);s.addView(t,ttl);TextView st=FigmaUi.style(text(GameContent.INDUSTRIES[industryOf(i)]+" · "+cityName(),13,MUTED,false),FigmaUi.Style.BODY_S);st.setGravity(Gravity.CENTER);LinearLayout.LayoutParams stl=new LinearLayout.LayoutParams(-1,-2);stl.topMargin=dp(4);stl.bottomMargin=dp(12);s.addView(st,stl);
        int heroDp=getResources().getConfiguration().screenHeightDp<590?118:148;
        LinearLayout.LayoutParams heroLp=new LinearLayout.LayoutParams(-1,dp(heroDp));heroLp.bottomMargin=dp(12);s.addView(buySheetHero(i),heroLp);
        LinearLayout chips=new LinearLayout(this);chips.addView(statChip("INCOME",(perMin<0?"":"+")+rate(perMin),perMin<0?RED:GREEN),new LinearLayout.LayoutParams(0,-2,1));if(owned[i]==0){LinearLayout.LayoutParams c2=new LinearLayout.LayoutParams(0,-2,1);c2.leftMargin=dp(8);chips.addView(statChip("BUILD TIME",FigmaUi.duration(Construction.seconds(i)),GOLD),c2);}LinearLayout.LayoutParams c3=new LinearLayout.LayoutParams(0,-2,1);c3.leftMargin=dp(8);chips.addView(statChip("PAYS BACK",perMin>0?FigmaUi.duration((long)Math.min(9e15,price/perMin)):"Never",WHITE),c3);s.addView(chips,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout cashRow=new LinearLayout(this);cashRow.setGravity(Gravity.CENTER_VERTICAL);cashRow.setPadding(dp(16),dp(10),dp(16),dp(10));cashRow.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));cashRow.addView(FigmaUi.style(text("Cash after purchase",13,MUTED,false),FigmaUi.Style.BODY_S),new LinearLayout.LayoutParams(0,-2,1));TextView cv=FigmaUi.style(text(money(cash-price),16,cash>=price?WHITE:RED,true),FigmaUi.Style.NUMBER_M);cv.setTextSize(16);cashRow.addView(cv);LinearLayout.LayoutParams crl=new LinearLayout.LayoutParams(-1,-2);crl.topMargin=dp(10);s.addView(cashRow,crl);
        boolean afford=Economy.canSpend(cash,price);TextView confirm=pillButton(afford?(owned[i]==0?"Open for business · ":"Buy · ")+money(price):"Need "+money(price-cash)+" more",afford?SAFFRON:PANEL2,afford?FigmaUi.ON_ACCENT:MUTED,()->{if(!Economy.canSpend(cash,price)){toast("Not enough cash — keep building!");return;}d.dismiss();buyUnits(i,1,price);});LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-1,dp(54));cl.topMargin=dp(16);s.addView(confirm,cl);
        TextView cancel=sheetDismiss("Cancel",d::dismiss);LinearLayout.LayoutParams xl=new LinearLayout.LayoutParams(-1,-2);xl.topMargin=dp(8);s.addView(cancel,xl);
        showEnamelSheet(d,s,false);}
    /** Large isometric art for the purchase sheet; full strength even before the first purchase. */
    View buySheetHero(int j){android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));f.setClipToOutline(true);android.widget.ImageView iv=new android.widget.ImageView(this);iv.setImageResource(CityArt.SPRITES[Math.min(CityArt.SPRITES.length-1,j)][Math.max(1,CityArt.stage(owned[j]))-1]);iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);f.addView(iv,new android.widget.FrameLayout.LayoutParams(-1,-1));f.setPadding(dp(8),dp(8),dp(8),dp(8));TextView tag=FigmaUi.style(text(owned[j]==0?"NEW":"×"+owned[j]+" OWNED",11,FigmaUi.ON_ACCENT,true),FigmaUi.Style.LABEL_S);tag.setPadding(dp(10),dp(4),dp(10),dp(4));tag.setBackground(shape(SAFFRON,999));android.widget.FrameLayout.LayoutParams tl=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);tl.setMargins(dp(12),dp(12),0,0);f.addView(tag,tl);return f;}
    LinearLayout statChip(String label,String value,int color){LinearLayout c=vertical();c.setGravity(Gravity.CENTER);c.setPadding(dp(6),dp(10),dp(6),dp(10));c.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));TextView l=FigmaUi.style(text(label,10,MUTED,true),FigmaUi.Style.LABEL_S);l.setGravity(Gravity.CENTER);c.addView(l);TextView v=FigmaUi.style(text(value,15,color,true),FigmaUi.Style.NUMBER_M);v.setTextSize(15);v.setGravity(Gravity.CENTER);v.setSingleLine(true);FigmaUi.fitWidth(v,11);LinearLayout.LayoutParams vl=new LinearLayout.LayoutParams(-1,-2);vl.topMargin=dp(3);c.addView(v,vl);return c;}
    void sheetRow(LinearLayout table,String label,String value,int color){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setMinimumHeight(dp(34));r.addView(FigmaUi.style(text(label,14,MUTED,false),FigmaUi.Style.BODY_S),new LinearLayout.LayoutParams(0,-2,1));((TextView)r.getChildAt(0)).setTextSize(14);TextView v=FigmaUi.style(text(value,15,color,true),FigmaUi.Style.NUMBER_M);v.setTextSize(15);v.setGravity(Gravity.END);v.setMaxWidth(dp(180));v.setPadding(dp(8),dp(4),0,dp(4));r.addView(v,new LinearLayout.LayoutParams(-2,-2));table.addView(r);}
    void businessSearch(){android.widget.EditText input=new android.widget.EditText(this);input.setSingleLine(true);input.setHint("Business name");input.setText(businessQuery);input.setTextColor(Color.BLACK);new android.app.AlertDialog.Builder(this).setTitle("Search businesses").setView(input).setNegativeButton("Clear",(dlg,w)->{businessQuery="";showTab(1);}).setPositiveButton("Search",(dlg,w)->{businessQuery=input.getText().toString().trim();if(businessQuery.length()>40)businessQuery=businessQuery.substring(0,40);showTab(1);}).show();}
    void openBusiness(int j){if(supplyTrial()&&owned[j]>0){supplyPopup(j);return;}openBusinessDetails(j);}
    void openBusinessDetails(int j){detailBusiness=j;detailTab=0;showTab(1);}
    void closeBusiness(){detailBusiness=-1;showTab(1);}
    /** Figma 15:224 business detail with Overview / Upgrades / Staff / Analytics and a sticky action bar. */
    void businessDetail(int j){if(owned[j]<=0){detailBusiness=-1;business();return;}
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);android.widget.FrameLayout back=new android.widget.FrameLayout(this);back.addView(new FigmaUi.Icon(this,"back",WHITE),new android.widget.FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));back.setContentDescription("Back to businesses");back.setClickable(true);back.setOnClickListener(v->closeBusiness());top.addView(back,new LinearLayout.LayoutParams(dp(44),dp(44)));TextView name=FigmaUi.style(text(NAMES[j],22,WHITE,true),FigmaUi.Style.TITLE_M);name.setTextSize(22);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams nl=new LinearLayout.LayoutParams(0,-2,1);nl.leftMargin=dp(4);top.addView(name,nl);add(content,top,14);
        taxStrip(j);
        supplyCard(j);
        double net=businessNet(j);int lvNow=simulation.upgrades[j];boolean maxed=lvNow>=Simulation.Business.MAX_LEVEL;
        // Hero: art, level, income per minute.
        LinearLayout hero=vertical();hero.setGravity(Gravity.CENTER_HORIZONTAL);hero.setPadding(dp(18),dp(18),dp(18),dp(18));GradientDrawable hb=shape(FigmaUi.GAIN_SOFT,24);hb.setStroke(dp(1),FigmaUi.SECONDARY);hero.setBackground(hb);
        hero.addView(buildingTile(j,180),new LinearLayout.LayoutParams(dp(180),dp(180)));
        TextView lv=FigmaUi.style(text("LEVEL "+lvNow+" · ×"+owned[j]+" OWNED",11,FigmaUi.ON_ACCENT,true),FigmaUi.Style.LABEL_S);lv.setPadding(dp(10),dp(4),dp(10),dp(4));lv.setBackground(shape(SAFFRON,999));LinearLayout.LayoutParams lvl=new LinearLayout.LayoutParams(-2,-2);lvl.topMargin=dp(10);hero.addView(lv,lvl);
        TextView inc=FigmaUi.style(text(rate(net),30,net<0?RED:WHITE,true),FigmaUi.Style.NUMBER_XL);inc.setTextSize(30);inc.setSingleLine(true);inc.setGravity(Gravity.CENTER);FigmaUi.fitWidth(inc,14);LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(-1,-2);il.topMargin=dp(6);hero.addView(inc,il);
        if(supplyTrial())add(hero,text("Rate when stocked",12,MUTED,false),0);
        add(content,hero,12);
        detailExtras(j);
        if(managedSuppliesEnabled())managedBusinessCard(j);
        else{
            boolean hasManager=simulation.managers[j]>0;LinearLayout mgr=new LinearLayout(this);mgr.setGravity(Gravity.CENTER_VERTICAL);mgr.setPadding(dp(14),dp(12),dp(12),dp(12));GradientDrawable mb=shape(PANEL,18);mb.setStroke(dp(1),FigmaDarkTheme.BORDER);mgr.setBackground(mb);LinearLayout.LayoutParams avl=new LinearLayout.LayoutParams(dp(40),dp(40));avl.rightMargin=dp(12);mgr.addView(iconTile("users",FigmaUi.LUXURY,FigmaUi.LUXURY_SOFT,40,20,14),avl);LinearLayout mc=vertical();mgr.addView(mc,new LinearLayout.LayoutParams(0,-2,1));
            add(mc,FigmaUi.style(text("Manager",15,WHITE,true),FigmaUi.Style.TITLE_S),1);add(mc,FigmaUi.style(text(hasManager?"+15% income · 80% while you're away":"+15% income · keeps 80% while away",12,MUTED,false),FigmaUi.Style.BODY_S),0);
            if(hasManager){TextView act=FigmaUi.style(text("✓ Hired",12,GREEN,true),FigmaUi.Style.LABEL_M);act.setLetterSpacing(0);act.setPadding(dp(10),dp(6),dp(10),dp(6));act.setBackground(shape(FigmaUi.GAIN_SOFT,999));mgr.addView(act);}else mgr.addView(pillButton("Hire "+money(COST[j]*.8),SAFFRON,FigmaUi.ON_ACCENT,()->runBusinessAction(j,3)),new LinearLayout.LayoutParams(-2,dp(44)));
            add(content,mgr,12);
        }
        // Details are optional.
        boolean open=detailTab==9;TextView more=FigmaUi.style(text(open?"Hide details ▴":"Details ▾",13,GOLD,true),FigmaUi.Style.LABEL_M);more.setLetterSpacing(0);more.setGravity(Gravity.CENTER);more.setMinHeight(dp(44));more.setOnClickListener(v->{detailTab=open?0:9;showTab(1);});add(content,more,open?6:12);
        if(open){double nextPrice=Economy.price(COST[j],1.16,owned[j]);double per=unitNet(j);LinearLayout p=card();breakdownRow(p,"Income per unit",rate(per),per<0?RED:GREEN);breakdownRow(p,"Next unit price",money(nextPrice),WHITE);breakdownRow(p,"Next unit pays back in",per>0?FigmaUi.duration((long)Math.min(9e15,nextPrice/per)):"—",WHITE);breakdownRow(p,"Sell value per unit",money(Simulation.Business.saleValue(RESALE[j],1,lvNow)),WHITE);add(content,p,12);}
        actionBar.removeAllViews();actionBar.setVisibility(View.VISIBLE);actionBar.setPadding(dp(16),dp(12),dp(16),dp(10));actionBar.setBackgroundColor(PANEL);actionBar.setGravity(Gravity.CENTER_VERTICAL);
        TextView sellLink=FigmaUi.style(text("Sell one unit…",14,MUTED,true),FigmaUi.Style.LABEL_M);sellLink.setLetterSpacing(0);sellLink.setGravity(Gravity.CENTER);sellLink.setMinHeight(dp(48));sellLink.setContentDescription("Sell one unit of "+NAMES[j]+". Asks to confirm");sellLink.setOnClickListener(v->runBusinessAction(j,5));add(content,sellLink,8);
        LinearLayout up=vertical();up.setGravity(Gravity.CENTER_HORIZONTAL);LinearLayout.LayoutParams ul=new LinearLayout.LayoutParams(0,-2,1);actionBar.addView(up,ul);double cost=Simulation.Business.upgradeCost(COST[j],lvNow,owned[j]);
        TextView ub=pillButton(maxed?"Fully upgraded":"Upgrade · "+money(cost),maxed?PANEL2:SAFFRON,maxed?MUTED:FigmaUi.ON_ACCENT,()->{if(!maxed)runBusinessAction(j,0);});styleEnamel(ub,maxed?IvoryEnamel.Role.UNAVAILABLE:IvoryEnamel.Role.PRIMARY);ub.setAlpha(maxed||Economy.canSpend(cash,cost)?1f:.55f);FigmaUi.fitWidth(ub,10);up.addView(ub,new LinearLayout.LayoutParams(-1,dp(52)));TextView cap=FigmaUi.style(text(maxed?"Buy more units to grow further":"+"+rate(upgradeGain(j))+" after upgrade",11,GREEN,false),FigmaUi.Style.BODY_S);cap.setGravity(Gravity.CENTER);LinearLayout.LayoutParams capl=new LinearLayout.LayoutParams(-1,-2);capl.topMargin=dp(4);up.addView(cap,capl);}
    void statTile(LinearLayout row,String label,String value,int color,boolean second){LinearLayout t=vertical();t.setPadding(dp(12),dp(12),dp(12),dp(12));t.setBackground(shape(PANEL,14));add(t,FigmaUi.style(text(label,11,FigmaUi.TERTIARY_TEXT,true),FigmaUi.Style.LABEL_S),4);TextView v=FigmaUi.style(text(value,16,color,true),FigmaUi.Style.NUMBER_M);v.setSingleLine(true);FigmaUi.fitWidth(v,10);add(t,v,0);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(second)lp.leftMargin=dp(10);row.addView(t,lp);}
    void breakdownRow(LinearLayout parent,String label,String value,int color){breakdownRow(parent,label,value,color,false);}
    private void breakdownRow(LinearLayout parent,String label,String value,int color,boolean preciseCash){
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setMinimumHeight(dp(30));
        TextView name=FigmaUi.style(text(label,13,MUTED,false),FigmaUi.Style.BODY_S);name.setTextSize(13);
        r.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        TextView amount=FigmaUi.style(text(value,13,color,true),FigmaUi.Style.NUMBER_S);amount.setGravity(Gravity.END);
        if(preciseCash){
            amount.setSingleLine(false);amount.setEllipsize(null);
            LinearLayout.LayoutParams room=new LinearLayout.LayoutParams(0,-2,2.6f);
            room.setMarginStart(dp(6));r.addView(amount,room);
        }else r.addView(amount);
        parent.addView(r);
    }
    TextView actionRow(String title,String subtitle,String price,Runnable action){LinearLayout c=card();c.setOrientation(LinearLayout.HORIZONTAL);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(16),dp(14),dp(12),dp(14));LinearLayout col=vertical();c.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text(title,15,WHITE,true),FigmaUi.Style.TITLE_S),3);add(col,FigmaUi.style(text(subtitle,12,MUTED,false),FigmaUi.Style.BODY_S),0);
        TextView b=price==null?pillButton("MAX",PANEL2,FigmaUi.TERTIARY_TEXT,()->{}):pillButton(price,SAFFRON,FigmaUi.ON_ACCENT,action);if(price==null)b.setContentDescription(title+" complete");LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-2,dp(44));bl.leftMargin=dp(10);c.addView(b,bl);add(content,c,10);return b;}
    // ---- Markets (Figma 9:2 tab, 19:143 stock detail, 19:270 order sheet) on the deterministic 24/7 Market24 engine ----
    /** Simple market: today and this week only. */
    static final String[] RANGES={"1D","1W"};
    static final double[] SHARES_OUT_ORIGINAL={3.6e8,2.1e8,5.4e8,1.6e8,4.2e8,2.4e8,6.1e8,3.0e8};
    static double sharesOut(int i){return i<SHARES_OUT_ORIGINAL.length?SHARES_OUT_ORIGINAL[i]:1e8*(1.2+(i*37%50)/10.0);}
    /** Market start-up cache: the exact engine state from ~8 days back, so a launch replays one week instead of every step since 2026.
     *  Prices are identical either way (pure function of time); the cache only saves work. */
    void restoreMarket(long now){try{String c=getSharedPreferences("bbe_market",MODE_PRIVATE).getString("ckpt","");if(c.isEmpty())return;String[] p=c.split(";");if(p.length!=BASE.length+3||Integer.parseInt(p[0])!=BASE.length)return;long st=Long.parseLong(p[1]);if(st>Market24.stepAt(now))return;double[] xs=new double[BASE.length];for(int i=0;i<xs.length;i++)xs[i]=Double.longBitsToDouble(Long.parseLong(p[2+i]));market.restore(st,xs,Double.longBitsToDouble(Long.parseLong(p[2+BASE.length])));}catch(RuntimeException ignored){}}
    long savedCheckpoint=-1;
    void saveMarketCheckpoint(){long st=market.checkpointStep();if(st<0||st==savedCheckpoint)return;double[] xs=market.checkpointX();StringBuilder b=new StringBuilder().append(BASE.length).append(';').append(st);for(double v:xs)b.append(';').append(Double.doubleToRawLongBits(v));b.append(';').append(Double.doubleToRawLongBits(market.checkpointY()));getSharedPreferences("bbe_market",MODE_PRIVATE).edit().putString("ckpt",b.toString()).apply();savedCheckpoint=st;}
    void syncMarket(long now){if(market==null){market=new Market24(BASE);restoreMarket(now);}market.advanceTo(now);saveMarketCheckpoint();for(int i=0;i<prices.length;i++)prices[i]=market.livePrice(i,now);long[] e=market.eventNow(now);marketNews=e[0]==Market24.EVENT_RALLY?"Sector rally: "+GameContent.STOCK_SECTOR[(int)e[1]]+" shares are surging.":e[0]==Market24.EVENT_CRASH?"Market correction under way across BSX.":"Markets steady. All companies and news are simulated.";}
    double pct(double change,double now){double before=now-change;return before>0?change*100/before:0;}
    String changeText(double change,double now,boolean absolute){String arrow=change<0?"▼ ":"▲ ";String p=String.format(Locale.US,"%.2f%%",Math.abs(pct(change,now)));return arrow+(absolute?indexNumber(Math.abs(change))+" ("+p+")":p);}
    String indexNumber(double v){java.text.NumberFormat f=java.text.NumberFormat.getNumberInstance(new Locale("en","IN"));f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(2);return f.format(v);}
    String chartTime(double millis,int range){String pattern=range==0?"h:mm a":range<=2?"d MMM, h a":"d MMM yyyy";return new java.text.SimpleDateFormat(pattern,Locale.US).format(new java.util.Date((long)millis));}
    TextView changePill(double change,double now){TextView t=FigmaUi.style(text(changeText(change,now,false),12,change<0?RED:GREEN,true),FigmaUi.Style.LABEL_M);t.setLetterSpacing(0);t.setPadding(dp(6),dp(2),dp(6),dp(2));t.setBackground(shape(change<0?FigmaUi.LOSS_SOFT:FigmaUi.GAIN_SOFT,6));return t;}
    LinearLayout rangeBar(int selected,FigmaUi.Pick pick){
        LinearLayout seg=new LinearLayout(this);seg.setGravity(Gravity.CENTER_VERTICAL);
        for(int r=0;r<RANGES.length;r++){
            final int v=r;boolean on=selected==r;
            TextView o=marketAction(RANGES[r],on?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.SECONDARY,()->pick.pick(v));
            o.setSelected(on);o.setContentDescription("Range "+RANGES[r]+(on?", "+shell(ShellLanguage.Key.SELECTED):""));
            marketCell(seg,o,r>0);
        }
        return seg;
    }
    LinearLayout marketPanel(){
        LinearLayout panel=vertical();panel.setPadding(dp(14),dp(12),dp(14),dp(12));
        panel.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));
        return panel;
    }
    String holdingsChange(double change){return change==0?"No gain or loss":(change<0?"Loss ":"Gain ")+money(Math.abs(change));}
    void marketDisclosure(String label,Runnable area){
        TextView button=marketAction(label+"  +",IvoryEnamel.Role.SECONDARY,()->{});
        button.setContentDescription(label+", collapsed");button.setFocusable(true);
        int start=content.getChildCount();area.run();
        java.util.List<View> views=new java.util.ArrayList<>();
        for(int i=start;i<content.getChildCount();i++){View child=content.getChildAt(i);child.setVisibility(View.GONE);views.add(child);}
        LinearLayout.LayoutParams disclosureLp=new LinearLayout.LayoutParams(-1,-2);disclosureLp.bottomMargin=dp(10);content.addView(button,start,disclosureLp);
        button.setOnClickListener(v->{boolean open=!button.isSelected();button.setSelected(open);
            button.setText(label+(open?"  −":"  +"));button.setContentDescription(label+(open?", expanded":", collapsed"));
            for(View child:views)child.setVisibility(open?View.VISIBLE:View.GONE);
        });
    }
    /** Separate card for what is owned now, not historical proceeds. */
    void portfolioCard(int held){
        LinearLayout card=marketPanel();
        add(card,gameText("Your shares",16,WHITE,true),4);
        if(held==0){add(card,text("No shares yet. Pick a company to begin.",13,MUTED,false),0);add(content,card,10);return;}
        final TextView big=gameText("",27,WHITE,true);big.setSingleLine(true);FigmaUi.fitWidth(big,16);portfolioView=big;
        add(card,text("Current value",12,MUTED,false),2);add(card,big,5);
        final TextView gainLabel=gameText("",13,WHITE,true);add(card,gainLabel,5);
        if(marketFilter!=4){TextView owned=marketAction(shell(ShellLanguage.Key.MY_STOCKS),IvoryEnamel.Role.SECONDARY,()->{stockQuery="";marketFilter=4;showTab(2);});
            LinearLayout.LayoutParams ol=new LinearLayout.LayoutParams(-1,-2);ol.topMargin=dp(7);card.addView(owned,ol);}
        portfolioRefresh=()->{double b=0;for(int i=0;i<STOCKS.length;i++)if(shares[i]>0)b+=simulation.basis[i];
            double value=stockValue(),gain=value-b;big.setText(money(value));gainLabel.setText(holdingsChange(gain));gainLabel.setTextColor(gain<0?RED:gain>0?GREEN:MUTED);};
        portfolioRefresh.run();add(content,card,10);
    }
    TextView statBlock(LinearLayout row,String label,String value,int color){LinearLayout b=vertical();LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,-2,1);row.addView(b,l);b.addView(FigmaUi.style(text(label,10,MUTED,true),FigmaUi.Style.LABEL_S));TextView v=FigmaUi.style(text(value,16,color,true),FigmaUi.Style.NUMBER_M);v.setSingleLine(true);b.addView(v);return v;}
    String signed(double n){return (n<0?"-":"+")+money(Math.abs(n));}
    /** "+₹1.2k (3.4%)" style profit text; the percentage is shown when there is money invested. */
    String gainText(double gain,double invested){return signed(gain)+(invested>0?String.format(Locale.US," (%.1f%%)",gain*100/invested):"");}
    /** Two columns on tight screens, with a full-width last action rather than clipping localized text. */
    void marketTabs(String[] labels,int[] codes){
        android.content.res.Configuration cfg=getResources().getConfiguration();
        final int columns=cfg.screenWidthDp<370||cfg.fontScale>1.15f?2:3;
        for(int start=0;start<labels.length;start+=columns){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
            for(int f=start;f<Math.min(start+columns,labels.length);f++){
                final int filter=codes[f];boolean selected=marketFilter==filter;
                TextView b=marketAction(labels[f],selected?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.SECONDARY,
                    ()->{marketFilter=filter;showTab(2);});
                b.setSelected(selected);
                b.setContentDescription(labels[f]+(selected?", "+shell(ShellLanguage.Key.SELECTED):""));
                marketCell(row,b,f>start);
            }
            add(content,row,10);
        }
    }
    TextView marketAction(String label,IvoryEnamel.Role role,Runnable action){
        TextView b=text(label,13,WHITE,true);b.setGravity(Gravity.CENTER);b.setLetterSpacing(0);
        b.setMinHeight(dp(48));b.setSingleLine(false);b.setIncludeFontPadding(true);
        styleEnamel(b,role);b.setPadding(dp(7),dp(8),dp(7),dp(11));
        b.setFocusable(true);b.setOnClickListener(v->{buzz(v);action.run();});
        // Do not use overshoot on tightly grouped controls.
        return b;
    }
    void marketCell(LinearLayout row,View button,boolean afterFirst){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
        if(afterFirst)lp.setMarginStart(dp(10));
        row.addView(button,lp);
    }
    private boolean persistIntraday(IntradayMarket.Ledger next,double newCash,long now){
        if(saveStore==null||recoveryBlocked||cloudRestoring||settlingSales)return false;
        java.util.Map<String,Object> staged=snapshot();
        next=next.limit(newCash);staged.put("intradayV3",next.encode());staged.put("cash",Double.doubleToRawLongBits(newCash));
        if(!saveStore.save(staged,now))return false;
        intraday=next;cash=newCash;lastDiskSave=now;updateHeader();
        return true;
    }
    private boolean intradayTestActive(){return INTRADAY_REVIEW&&intradayTestWall>0&&intradayTestSlot>=0;}
    private long intradayNow(long now){
        return intradayTestActive()?IntradayMarket.practiceTime(now,intradayTestWall,intradayTestSlot):now;
    }
    private Market24 intradayQuoteMarket(){
        if(!intradayTestActive())return market;
        if(intradayTestMarket==null)intradayTestMarket=new Market24(BASE);
        return intradayTestMarket;
    }
    private void startIntradayTest(){
        if(!INTRADAY_REVIEW)return;
        long now=System.currentTimeMillis();
        settleIntraday(now);
        if(intradayTestActive()||intraday.openSession>=0){
            toast("Finish the current Intraday session first.");return;
        }
        intradayTestWall=now;
        intradayTestSlot=IntradayMarket.nextAt(Math.max(now,intraday.lastClosed));
        intradayTestPrevious=intraday.lastClosed;
        intradayTestMarket=null;
        if(!persistIntraday(intraday,cash,now)){
            intradayTestWall=0;intradayTestSlot=-1;intradayTestPrevious=-1;
            toast("Test session could not be saved.");return;
        }
        showTab(2);
    }
    private void settleIntraday(long now){settleIntraday(now,false);}
    private void settleIntraday(long now,boolean finishTest){
        long quoteNow=intradayNow(now);
        boolean practice=intradayTestActive();
        if(practice&&finishTest)quoteNow=intradayTestSlot+IntradayMarket.DURATION;
        boolean practiceEnded=practice&&quoteNow>=intradayTestSlot+IntradayMarket.DURATION;
        if(!practiceEnded&&(intraday.openSession<0||quoteNow<intraday.openSession+IntradayMarket.DURATION))return;
        if(practice&&practiceEnded&&intraday.openSession<0){
            commitIntradayTestClose(intraday,0,0,false,now);return;
        }
        // Market24 only advances. Recreate from seed to quote the exact old close (even if reopened days later).
        final long close=intraday.openSession+IntradayMarket.DURATION;
        Market24 historical=new Market24(BASE);
        historical.advanceTo(close);
        double[] quotes=new double[BASE.length];
        double payout=0,cost=0;
        boolean sold=false;
        for(int i=0;i<quotes.length;i++)if(intraday.held[i]!=0){
            quotes[i]=IntradayMarket.sessionQuote(i,close-IntradayMarket.DURATION,close,historical::livePrice);
            payout+=IntradayMarket.payout(intraday.held[i],intraday.basis[i],quotes[i]);cost+=intraday.basis[i];sold=true;
        }
        IntradayMarket.Ledger closed=intraday.settle(quoteNow,(stock,time)->quotes[stock]);
        if(closed!=intraday) {
            if(practiceEnded)commitIntradayTestClose(closed,payout,cost,sold,now);
            else if(persistIntraday(closed,Simulation.safe(cash+payout),now)&&sold)
                intradayResult(payout-cost,payout,"Session closed");
        }
    }
    private void commitIntradayTestClose(IntradayMarket.Ledger closed,double payout,double cost,boolean sold,long now){
        long wall=intradayTestWall,slot=intradayTestSlot,previous=intradayTestPrevious;
        intradayTestWall=0;intradayTestSlot=-1;intradayTestPrevious=-1;
        if(persistIntraday(closed.resetAfterPractice(previous),Simulation.safe(cash+payout),now)){
            intradayTestMarket=null;
            if(sold)intradayResult(payout-cost,payout,"Test session closed");
        }else{
            intradayTestWall=wall;intradayTestSlot=slot;intradayTestPrevious=previous;
        }
    }
    private void intradayResult(double pnl,double proceeds,String label){
        if(isFinishing())return;
        double value=Math.round(pnl*100)/100.0;
        String title=value>0?"Intraday profit":value<0?"Intraday loss":"Intraday break-even";
        int accent=value>0?GREEN:value<0?RED:GOLD;
        String signed=(value>0?"+":value<0?"−":"")+intradayCash(Math.abs(value));
        confirmSheet(intradayBadge(value>0?"↑":value<0?"↓":"=",accent),title,label,
            new String[]{"Realized P&L","Bank credit"},
            new String[]{signed,intradayCash(proceeds)},new int[]{accent,WHITE},
            "Done",true,SAFFRON,null);
    }
    private View intradayBadge(String glyph,int color){
        TextView badge=gameText(glyph,30,color,true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));
        badge.setLayoutParams(new LinearLayout.LayoutParams(dp(58),dp(58)));
        badge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return badge;
    }
    private void intradayInlineError(String message){
        if(intradayAmountError==null)return;
        intradayAmountError.setText(message==null?"":message);
        intradayAmountError.setVisibility(message==null?View.GONE:View.VISIBLE);
        if(message!=null)intradayAmountError.announceForAccessibility(message);
    }
    private void intradayStockSheet(){
        android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout sheet=vertical();sheet.setPadding(dp(16),dp(18),dp(16),dp(14));
        TextView title=gameText("Choose a stock",22,WHITE,true);sheetTitle(title,22);add(sheet,title,4);
        TextView sub=gameText("Bharat Exchange · fictional companies",12,MUTED,false);
        sub.setGravity(Gravity.CENTER);add(sheet,sub,12);
        android.widget.EditText query=new android.widget.EditText(this);
        query.setSingleLine(true);query.setTextSize(14);query.setTextColor(WHITE);query.setHintTextColor(MUTED);
        query.setHint("Search name or ticker");query.setContentDescription("Search fictional stocks");
        query.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));query.setPadding(dp(12),dp(8),dp(12),dp(8));
        add(sheet,query,8);
        android.widget.ListView list=new android.widget.ListView(this);
        list.setDivider(null);list.setClipToPadding(false);list.setPadding(0,0,0,dp(4));
        list.setNestedScrollingEnabled(true);list.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        int height=Math.max(dp(112),Math.min(dp(290),getResources().getDisplayMetrics().heightPixels/3));
        sheet.addView(list,new LinearLayout.LayoutParams(-1,height));
        TextView empty=gameText("No matching stocks",14,MUTED,false);empty.setGravity(Gravity.CENTER);
        empty.setVisibility(View.GONE);add(sheet,empty,6);list.setEmptyView(empty);
        java.util.ArrayList<Integer> matches=new java.util.ArrayList<>();
        android.widget.BaseAdapter rows=new android.widget.BaseAdapter(){
            public int getCount(){return matches.size();}
            public Object getItem(int position){return matches.get(position);}
            public long getItemId(int position){return matches.get(position);}
            public View getView(int position,View reusable,android.view.ViewGroup parent){
                int i=matches.get(position);boolean selected=i==intradaySelectedStock;
                LinearLayout row=new LinearLayout(MainActivity.this);row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(10),dp(5),dp(10),dp(5));row.setMinimumHeight(dp(48));
                row.setBackground(IvoryEnamel.inset(MainActivity.this,FigmaDarkTheme.dark));
                TextView name=gameText(STOCKS[i],14,WHITE,true);name.setMaxLines(2);
                row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
                TextView code=gameText(SYMBOLS[i]+(selected?"  ✓":""),12,selected?GREEN:MUTED,true);
                row.addView(code,new LinearLayout.LayoutParams(-2,-2));
                return row;
            }
        };
        list.setAdapter(rows);
        Runnable filter=()->{
            String needle=query.getText().toString().trim().toLowerCase(Locale.ROOT);matches.clear();
            for(int i=0;i<STOCKS.length;i++)if((STOCKS[i]+" "+SYMBOLS[i]).toLowerCase(Locale.ROOT).contains(needle))matches.add(i);
            rows.notifyDataSetChanged();
            if(needle.isEmpty())list.setSelection(Math.max(0,matches.indexOf(intradaySelectedStock)));
        };
        filter.run();
        query.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence x,int st,int c,int a){}
            public void onTextChanged(CharSequence x,int st,int before,int c){filter.run();}
            public void afterTextChanged(android.text.Editable x){}
        });
        list.setOnItemClickListener((parent,view,position,id)->{
            intradaySelectedStock=matches.get(position);dialog.dismiss();showTab(2);
        });
        add(sheet,marketAction("Cancel",IvoryEnamel.Role.SECONDARY,dialog::dismiss),0);
        sheet.setFocusableInTouchMode(true);sheet.requestFocus();
        showEnamelSheet(dialog,sheet,false);
    }
    private String intradayTime(long timestamp){
        java.text.SimpleDateFormat format=new java.text.SimpleDateFormat("h:mm a",Locale.US);
        format.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Kolkata"));
        return format.format(new java.util.Date(timestamp))+" IST";
    }
    private void refreshIntraday(long now){
        if(intradayClock==null||intradayClock.getParent()==null||intradayChart==null)return;
        long quoteNow=intradayNow(now);
        long start=IntradayMarket.startAt(quoteNow);
        boolean open=intraday.canTrade(quoteNow);
        long seconds=open?(start+IntradayMarket.DURATION-quoteNow+999)/1000:0;
        String status=open?String.format(Locale.US,"Closes in %d:%02d",seconds/60,seconds%60):
            (start>=0?"Previous session settling":"Closed · next at "+intradayTime(IntradayMarket.nextAt(now)));
        intradayClock.setText((intradayTestActive()?"Test only · ":"")+status);
        intradayClock.setTextColor(open&&seconds<=30?RED:GOLD);
        intradayBuyingPower.setText("Available for Intraday: "+intradayCash(intradayBuyingPower()));
        int ticker=intradaySelectedStock;
        final double quote=IntradayMarket.sessionQuote(ticker,start,quoteNow,intradayQuoteMarket()::livePrice);
        String swing=start>=0?String.format(Locale.US,"   %+.1f%% session move",
            IntradayMarket.moveBasisPoints(ticker,start,quoteNow)/100.0):"";
        intradayQuoteLabel.setText(SYMBOLS[ticker]+"  "+money(quote)+swing);
        double position=intraday.held[ticker], stake=intraday.basis[ticker];
        double pnl=position==0?0:IntradayMarket.payout(position,stake,quote)-stake;
        intradayPositionLabel.setText(position==0?"No open Intraday position":
            (position<0?"SHORT":"LONG")+"  •  Stake "+money(stake)+"  •  "+
            (pnl>=0?"+":"−")+money(Math.abs(pnl))+" unrealized");
        intradayPositionLabel.setTextColor(position==0?MUTED:pnl>=0?GREEN:RED);
        intradayBuy.setText(position<0?"Buy · Close Short":"Buy · Go Long");
        intradaySell.setText(position>0?"Sell · Close Long":"Sell · Go Short");
        renderIntradayChart(ticker,start,quoteNow,position==0?0:stake/Math.abs(position));
        setIntradayAction(intradayBuy,open&&(position<0||intradayBuyingPower()>=.01));
        setIntradayAction(intradaySell,open&&(position>0||intradayBuyingPower()>=.01));
    }
    private void renderIntradayChart(int stock,long slot,long quoteNow,double averageEntry) {
        long tick=slot<0?-1:Math.min(IntradayMarket.DURATION/IntradayMarket.QUOTE_TICK,Math.max(0,(quoteNow-slot)/IntradayMarket.QUOTE_TICK));
        if(slot==intradayChartSlot&&tick==intradayChartTick&&stock==intradayChartStock){intradayChart.update(intradayChartPoints,averageEntry);return;}
        if(slot<0||slot!=intradayChartSlot||stock!=intradayChartStock||tick<intradayChartTick){
            intradayChartReplay=null;intradayChartPoints=new double[0];
        }
        intradayChartSlot=slot;intradayChartTick=tick;intradayChartStock=stock;
        if(slot<0){intradayChart.update(new double[0],0);return;}
        // Separate incremental replay: never rewind or advance the regular Stocks engine.
        if(intradayChartReplay==null)intradayChartReplay=new Market24(BASE);
        int from=intradayChartPoints.length;
        double[] points=java.util.Arrays.copyOf(intradayChartPoints,(int)tick+1);
        for(int i=from;i<points.length;i++)points[i]=IntradayMarket.sessionQuote(stock,slot,slot+i*IntradayMarket.QUOTE_TICK,intradayChartReplay::livePrice);
        intradayChartPoints=points;
        intradayChart.update(points,averageEntry);
    }
    private final class IntradayChart extends View {
        private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        private double[] values=new double[0];
        private double averageEntry;
        IntradayChart(){super(MainActivity.this);setContentDescription("Intraday live price chart");}
        void update(double[] next,double entry){
            if(next==values&&entry==averageEntry)return;
            values=next;averageEntry=entry;
            if(next.length>0)setContentDescription("Intraday quote "+intradayCash(next[next.length-1])+", updates every five seconds");
            else setContentDescription("Intraday chart. Session closed.");
            invalidate();
        }
        private float priceY(double v,double low,double high,float top,float bottom) {
            return bottom-(float)((v-low)/(high-low))*(bottom-top);
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float left=dp(10), top=dp(32), bottom=getHeight()-dp(29);
            double last=values.length==0?0:values[values.length-1];
            ink.setTextSize(dp(10));
            float axis=Math.max(dp(52),ink.measureText(intradayCash(last))+dp(9));
            float right=getWidth()-axis;
            if(right<=left+dp(32)||bottom<=top)return;
            ink.setColor(Color.rgb(252,246,230));
            c.drawRoundRect(dp(1),dp(1),getWidth()-dp(1),getHeight()-dp(1),dp(11),dp(11),ink);
            ink.setColor(MUTED);ink.setTextSize(dp(11));
            c.drawText(values.length==0?"MARKET CLOSED":"LIVE · 5 SEC",left,dp(18),ink);
            if(values.length==0){
                c.drawText("Price movement appears when the session opens.",left,top+dp(18),ink);return;
            }
            int first=Math.max(0,values.length-25);
            double hi=values[first],lo=hi;
            for(int i=first;i<values.length;i++){hi=Math.max(hi,values[i]);lo=Math.min(lo,values[i]);}
            double pad=Math.max(.04,Math.max((hi-lo)*.18,values[first]*.012));hi+=pad;lo=Math.max(0,lo-pad);
            ink.setStrokeWidth(dp(1));ink.setTextSize(dp(10));
            for(int j=0;j<4;j++){
                float y=top+(bottom-top)*j/3f;
                ink.setColor(0x28795F4B);c.drawLine(left,y,right,y,ink);
                ink.setColor(MUTED);c.drawText(intradayCash(hi-(hi-lo)*j/3.0),right+dp(4),y+dp(3),ink);
            }
            for(int j=0;j<=4;j++){
                float x=left+(right-left)*j/4f;
                ink.setColor(0x14795F4B);c.drawLine(x,top,x,bottom,ink);
            }
            int steps=values.length-first-1;
            float step=(right-left)/Math.max(6,steps);
            if(averageEntry>lo&&averageEntry<hi){
                float yy=priceY(averageEntry,lo,hi,top,bottom);
                ink.setColor(GOLD);ink.setPathEffect(new android.graphics.DashPathEffect(new float[]{dp(4),dp(3)},0));
                c.drawLine(left,yy,right,yy,ink);ink.setPathEffect(null);
            }
            android.graphics.Path shadow=new android.graphics.Path();
            shadow.moveTo(left,bottom);
            for(int i=first;i<values.length;i++)shadow.lineTo(left+(i-first)*step,priceY(values[i],lo,hi,top,bottom));
            shadow.lineTo(left+steps*step,bottom);shadow.close();
            int mood=last>=values[first]?GREEN:RED;
            ink.setShader(new android.graphics.LinearGradient(0,top,0,bottom,(mood&0xffffff)|0x38000000,(mood&0xffffff)|0x03000000,android.graphics.Shader.TileMode.CLAMP));
            c.drawPath(shadow,ink);ink.setShader(null);
            ink.setStrokeWidth(dp(2));ink.setStrokeCap(Paint.Cap.ROUND);
            float py=priceY(values[first],lo,hi,top,bottom);
            for(int i=first+1;i<values.length;i++){
                float y=priceY(values[i],lo,hi,top,bottom);
                ink.setColor(values[i]>=values[i-1]?GREEN:RED);
                c.drawLine(left+(i-first-1)*step,py,left+(i-first)*step,y,ink);py=y;
            }
            float px=left+steps*step;
            int latest=steps==0||last>=values[values.length-2]?GREEN:RED;
            ink.setColor(Color.WHITE);c.drawCircle(px,py,dp(5),ink);
            ink.setColor(latest);c.drawCircle(px,py,dp(3.5f),ink);
            double change=steps==0?0:last-values[values.length-2];
            String tick=steps==0?"Waiting for first tick":(change>0?"+":change<0?"−":"")+intradayCash(Math.abs(change))+" last move";
            float tx=getWidth()-dp(10)-ink.measureText(tick);
            if(tx>=left+dp(77))c.drawText(tick,tx,dp(18),ink);
            ink.setColor(MUTED);
            c.drawText(first==0?"Session open":"Last 2 min",left,getHeight()-dp(10),ink);
            String now="Now";
            c.drawText(now,right-ink.measureText(now),getHeight()-dp(10),ink);
            if(averageEntry>lo&&averageEntry<hi){
                ink.setColor(GOLD);
                String label="— Entry";
                float x=(left+right-ink.measureText(label))/2;
                if(right-left>dp(136))c.drawText(label,x,getHeight()-dp(10),ink);
            }
        }
    }
    private String intradayCash(double amount) {
        java.text.DecimalFormat fmt=new java.text.DecimalFormat("#,##0.00",java.text.DecimalFormatSymbols.getInstance(Locale.US));
        fmt.setRoundingMode(java.math.RoundingMode.DOWN);
        return "₹"+fmt.format(amount);
    }
    private void setIntradayAction(TextView action,boolean enabled){action.setEnabled(enabled);action.setAlpha(enabled?1f:.45f);}
    private double intradayBuyingPower(){
        return INTRADAY_REVIEW?cash:intraday.limit(cash).available;
    }
    private IntradayMarket.Order placeIntradayOrder(int stock,double stake,boolean buy,long at,double quote){
        return INTRADAY_REVIEW?intraday.orderFromBank(cash,stock,stake,buy,at,quote):
            INTRADAY_ALPHA?intraday.limit(cash).order(stock,stake,buy,at,quote):null;
    }
    private void intradayOrder(int stock,boolean buy){
        long now=System.currentTimeMillis();settleIntraday(now);
        intradayInlineError(null);
        String entry=intradayAmount.getText().toString().trim();
        if(!entry.matches("[0-9]{1,16}(\\.[0-9]{1,2})?")){intradayInlineError("Enter an amount in game cash");return;}
        final double stake=Double.parseDouble(entry);
        if(stake<.01){intradayInlineError("Enter an amount above zero");return;}
        final long quoteAt=intradayNow(now);
        if(!intraday.canTrade(quoteAt)){toast("Intraday is closed.");refreshIntraday(now);return;}
        final long session=IntradayMarket.startAt(quoteAt),testRun=intradayTestWall;
        final double quote=IntradayMarket.sessionQuote(stock,session,quoteAt,intradayQuoteMarket()::livePrice);
        final double oldHeld=intraday.held[stock];
        final IntradayMarket.Order requested=placeIntradayOrder(stock,stake,buy,quoteAt,quote);
        if(requested==null){
            boolean closing=oldHeld!=0&&((oldHeld<0)==buy);
            double available=intradayBuyingPower();
            intradayInlineError(closing?"You can close up to "+intradayCash(intraday.basis[stock])+" of the original stake.":
                stake>available?"Available for Intraday: "+intradayCash(available)+". Enter an amount within your available trading cash.":"Order exceeds the size limit. Enter a smaller amount.");
            return;
        }
        String verb=requested.closed?(requested.shortSide?"Close short":"Sell long"):
            requested.shortSide?"Open short":"Buy long";
        String risk=!requested.closed?(requested.shortSide?"Price drops can profit. Price rises can cause a loss. ":"Price rises can profit. Price drops can cause a loss. ")+"Prices can jump sharply. You could lose the entire game-cash stake.":"Review the amount of your existing position to close.";
        ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(intradayAmount.getWindowToken(),0);
        confirmSheet(intradayBadge(requested.closed?"✓":"⚠",requested.closed?GREEN:GOLD),verb+" · "+STOCKS[stock],risk,
            new String[]{requested.closed?"Stake to close":"Bank debit","Quote per share"},
            new String[]{intradayCash(stake),intradayCash(quote)},new int[]{WHITE,WHITE},
            requested.closed?"Confirm close":"Confirm "+verb.toLowerCase(Locale.ROOT),true,SAFFRON,()->{
            long confirmed=System.currentTimeMillis();settleIntraday(confirmed);
            long tradeAt=intradayNow(confirmed);
            if(testRun!=intradayTestWall||IntradayMarket.startAt(tradeAt)!=session){toast("This trading session has closed.");return;}
            double live=IntradayMarket.sessionQuote(stock,session,tradeAt,intradayQuoteMarket()::livePrice);
            if(buy?live>quote:live<quote){toast("Quote moved against you. Review the new price.");refreshIntraday(confirmed);return;}
            if(oldHeld!=intraday.held[stock]){toast("Position changed. Review again.");return;}
            IntradayMarket.Order placed=placeIntradayOrder(stock,stake,buy,tradeAt,live);
            if(placed==null){toast("Trade not available at this amount.");return;}
            if(!persistIntraday(placed.ledger,Simulation.safe(cash+placed.cashDelta),confirmed))toast("Trade not saved. No cash or shares changed.");
            else if(placed.closed)intradayResult(placed.pnl,placed.cashDelta,STOCKS[stock]+" position closed");
            refreshIntraday(confirmed);
        });
    }
    private void showIntraday(long now){
        settleIntraday(now);
        indexValue=null;indexChange=null;indexChart=null;portfolioView=null;
        add(content,text("Intraday (Simulation)",24,WHITE,true),8);
        add(content,marketAction("Back to Stocks",IvoryEnamel.Role.SECONDARY,()->{marketFilter=0;showTab(2);}),10);
        LinearLayout info=marketPanel();
        add(info,text("Daily: 11:00–11:15 AM · 2:00–2:15 PM · 7:00–7:15 PM IST",14,WHITE,true),8);
        intradayClock=text("",16,GOLD,true);add(info,intradayClock,9);
        add(info,text("High volatility. Fictional prices can jump up or down within seconds. In-game Bank cash only. Only Intraday positions close at the session closing quote.",13,MUTED,false),10);
        add(content,info,10);
        if(INTRADAY_REVIEW){
            if(intradayTestActive()){
                add(content,marketAction("End Test & Settle",IvoryEnamel.Role.SECONDARY,()->{
                    settleIntraday(System.currentTimeMillis(),true);showTab(2);
                }),10);
            }else{
                add(content,marketAction("Test Now",IvoryEnamel.Role.PRIMARY,this::startIntradayTest),10);
            }
        }
        add(content,marketAction(STOCKS[intradaySelectedStock]+" ▾",IvoryEnamel.Role.SECONDARY,this::intradayStockSheet),8);
        LinearLayout ticket=marketPanel();
        intradayQuoteLabel=text("",18,WHITE,true);add(ticket,intradayQuoteLabel,6);
        intradayChart=new IntradayChart();
        intradayChartSlot=-2;intradayChartTick=-2;intradayChartStock=-1;
        ticket.addView(intradayChart,new LinearLayout.LayoutParams(-1,dp(172)));
        intradayPositionLabel=text("",14,WHITE,true);add(ticket,intradayPositionLabel,9);
        intradayBuyingPower=text("",14,WHITE,true);add(ticket,intradayBuyingPower,4);
        add(ticket,text(INTRADAY_ALPHA?
            "Uses eligible in-game Bank cash. Cash packs and loans do not fund trading.":
            "Uses your in-game Bank balance. No separate wallet.",12,MUTED,false),8);
        intradayAmount=new android.widget.EditText(this);
        intradayAmount.setSingleLine(true);intradayAmount.setHint("Enter amount in game cash");
        intradayAmount.setContentDescription("Order amount in game cash");
        intradayAmount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        intradayAmount.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(19)});
        intradayAmount.setTextColor(WHITE);intradayAmount.setHintTextColor(MUTED);
        add(ticket,intradayAmount,5);
        intradayAmountError=gameText("",12,RED,true);
        add(ticket,intradayAmountError,8);intradayInlineError(null);
        intradayAmount.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence x,int st,int c,int a){}
            public void onTextChanged(CharSequence x,int st,int before,int c){intradayInlineError(null);}
            public void afterTextChanged(android.text.Editable x){}
        });
        LinearLayout row=new LinearLayout(this);
        intradayBuy=marketAction("Buy",IvoryEnamel.Role.PRIMARY,()->intradayOrder(intradaySelectedStock,true));
        intradaySell=marketAction("Sell",IvoryEnamel.Role.SECONDARY,()->intradayOrder(intradaySelectedStock,false));
        marketCell(row,intradayBuy,false);marketCell(row,intradaySell,true);add(ticket,row,0);
        add(content,ticket,12);
        refreshIntraday(now);
    }
    private void attachIntradayReminder(){
        intradayReminderBar=new LinearLayout(this);
        intradayReminderBar.setGravity(Gravity.CENTER_VERTICAL);
        intradayReminderBar.setPadding(dp(8),dp(2),dp(5),dp(2));
        intradayReminderBar.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));
        intradayReminderBar.setVisibility(View.GONE);
        intradayReminderCopy=gameText("",13,WHITE,true);
        intradayReminderCopy.setGravity(Gravity.CENTER_VERTICAL);
        intradayReminderCopy.setPadding(dp(7),0,dp(4),0);
        intradayReminderCopy.setMinimumHeight(dp(48));
        intradayReminderCopy.setFocusable(true);
        intradayReminderCopy.setOnClickListener(v->{
            dismissIntradayReminder();stockDetail=-1;marketFilter=INTRADAY_FILTER;showTab(2);
        });
        intradayReminderBar.addView(intradayReminderCopy,new LinearLayout.LayoutParams(0,-2,1));
        TextView close=gameText("×",20,MUTED,true);close.setGravity(Gravity.CENTER);
        close.setContentDescription("Dismiss Intraday reminder");close.setFocusable(true);
        close.setOnClickListener(v->dismissIntradayReminder());
        intradayReminderBar.addView(close,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(-1,-2);
        bar.setMargins(dp(16),dp(3),dp(16),dp(3));root.addView(intradayReminderBar,bar);
        refreshIntradayReminder(System.currentTimeMillis());
    }
    private void dismissIntradayReminder(){
        if(intradayReminderSlot>=0)
            playerPrefs().edit().putLong(INTRADAY_REMINDER_DISMISSED,intradayReminderSlot).apply();
        intradayReminderSlot=-1;
        if(intradayReminderBar!=null)intradayReminderBar.setVisibility(View.GONE);
    }
    private void refreshIntradayReminder(long now){
        if(intradayReminderBar==null)return;
        long next=(intradayTestActive()||(selectedTab==2&&marketFilter==INTRADAY_FILTER))?-1:
            IntradayMarket.reminderSlot(now,playerPrefs().getLong(INTRADAY_REMINDER_DISMISSED,-1));
        if(next<0){
            if(intradayReminderBar.getVisibility()!=View.GONE)intradayReminderBar.setVisibility(View.GONE);
            intradayReminderSlot=-1;return;
        }
        long minutes=(next-now+IntradayMarket.MINUTE-1)/IntradayMarket.MINUTE;
        String label="Intraday starts in "+minutes+" min  ›";
        boolean appearing=intradayReminderSlot!=next||intradayReminderBar.getVisibility()!=View.VISIBLE;
        intradayReminderSlot=next;
        if(!label.contentEquals(intradayReminderCopy.getText()))intradayReminderCopy.setText(label);
        if(appearing){
            intradayReminderBar.setVisibility(View.VISIBLE);
            intradayReminderCopy.announceForAccessibility(label);
        }
    }
    /** One tactile entry tile, not a regular market filter. The illustration is decorative. */
    private View intradayEntryCard(long now){
        LinearLayout hero=new LinearLayout(this);
        hero.setGravity(Gravity.CENTER_VERTICAL);hero.setPadding(dp(15),dp(12),dp(13),dp(13));
        GradientDrawable green=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff143f3c,0xff0f312d,0xff102822});
        green.setCornerRadius(dp(21));green.setStroke(dp(2),0xffd8ad66);
        hero.setBackground(green);hero.setElevation(dp(3));hero.setClipToOutline(true);
        hero.setMinimumHeight(dp(88));hero.setClickable(true);hero.setFocusable(true);
        hero.setForeground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x38fff2c5),null,shape(Color.WHITE,21)));
        LinearLayout details=vertical();
        hero.addView(details,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout over=new LinearLayout(this);over.setGravity(Gravity.CENTER_VERTICAL);
        intradayEntryBadge=gameText("",10,0xff241f18,true);
        intradayEntryBadge.setPadding(dp(7),dp(3),dp(7),dp(4));
        over.addView(intradayEntryBadge,new LinearLayout.LayoutParams(-2,-2));
        details.addView(over,new LinearLayout.LayoutParams(-1,-2));
        TextView headline=gameText("Intraday",23,0xffffe4af,true);
        headline.setTypeface(FigmaUi.gameHeavy());headline.setIncludeFontPadding(false);
        add(details,headline,2);
        intradayEntrySub=gameText("",12,0xffc5dfd3,false);intradayEntrySub.setMaxLines(2);
        add(details,intradayEntrySub,0);
        View stamp=new View(this){
            private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){
                super.onDraw(c);
                float w=getWidth(),h=getHeight();
                p.setColor(0x246be9b6);c.drawRoundRect(0,0,w,h,dp(12),dp(12),p);
                p.setColor(0x4076b79d);p.setStrokeWidth(dp(1));
                for(int j=1;j<=3;j++)c.drawLine(w*.14f,h*j/4f,w*.86f,h*j/4f,p);
                float[] px={.15f,.32f,.50f,.66f,.84f};
                float[] py={.71f,.53f,.61f,.33f,.20f};
                p.setStrokeWidth(dp(2));p.setStrokeCap(Paint.Cap.ROUND);
                for(int j=1;j<px.length;j++){
                    p.setColor(py[j]<py[j-1]?0xff87e9b4:0xffffa582);
                    c.drawLine(w*px[j-1],h*py[j-1],w*px[j],h*py[j],p);
                }
                p.setColor(0x40fdcd76);c.drawCircle(w*.84f,h*.20f,dp(7),p);
                p.setColor(0xffffd486);c.drawCircle(w*.84f,h*.20f,dp(3),p);
            }
        };
        stamp.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(62),dp(49));
        sp.setMarginStart(dp(6));sp.setMarginEnd(dp(8));hero.addView(stamp,sp);
        TextView open=gameText("›",27,0xffffd486,true);open.setGravity(Gravity.CENTER);
        open.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        hero.addView(open,new LinearLayout.LayoutParams(dp(17),-1));
        details.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        hero.setOnClickListener(v->{buzz(v);stockDetail=-1;marketFilter=INTRADAY_FILTER;showTab(2);});
        refreshIntradayEntry(now);
        return hero;
    }
    private void refreshIntradayEntry(long now){
        if(intradayEntryBadge==null||intradayEntrySub==null||
            !(intradayEntryBadge.getParent() instanceof View over)||
            !(over.getParent() instanceof View details)||
            !(details.getParent() instanceof View hero))return;
        long at=intradayNow(now);
        boolean live=intraday.canTrade(at);
        String tag=live?(intradayTestActive()?"● TEST LIVE":"● MARKET LIVE"):"MARKET CLOSED";
        if(!tag.contentEquals(intradayEntryBadge.getText())){
            intradayEntryBadge.setText(tag);
            intradayEntryBadge.setBackground(shape(live?0xffa3e7b9:0xffeac78c,20));
            hero.setContentDescription("Open Intraday simulation, "+(live?"market live":"market closed"));
        }
        long slot=IntradayMarket.startAt(at);
        long left=live?(slot+IntradayMarket.DURATION-at+999)/1000:0;
        String detail=live?String.format(Locale.US,"Closes in %d:%02d · 5-sec moves",left/60,left%60):
            "Next at "+intradayTime(IntradayMarket.nextAt(now))+" · 15 min";
        if(!detail.contentEquals(intradayEntrySub.getText()))intradayEntrySub.setText(detail);
    }
    void stocks(){long now=System.currentTimeMillis();syncMarket(now);if(stockDetail>=0&&stockDetail<STOCKS.length){stockDetail(stockDetail);return;}
        if(INTRADAY_ENABLED&&marketFilter==INTRADAY_FILTER){showIntraday(now);return;}
        if(INTRADAY_ENABLED)add(content,intradayEntryCard(now),12);
        LinearLayout title=new LinearLayout(this);title.setGravity(Gravity.CENTER_VERTICAL);
        title.addView(gameText(shell(ShellLanguage.Key.MARKET_TITLE),24,WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
        android.widget.FrameLayout search=iconTile("search",WHITE,PANEL2,48,21,14);search.setContentDescription(shell(ShellLanguage.Key.FIND_COMPANY));search.setFocusable(true);search.setOnClickListener(v->stockSearch());title.addView(search,new LinearLayout.LayoutParams(dp(48),dp(48)));add(content,title,5);
        add(content,text(shell(ShellLanguage.Key.MARKET_FICTIONAL),13,MUTED,false),9);
        int n=STOCKS.length,held=0;for(int i=0;i<n;i++)if(shares[i]>0)held++;
        indexValue=null;indexChange=null;indexChart=null;portfolioView=null;
        if(marketFilter==0||(marketFilter==4&&held>0))portfolioCard(held);
        if(marketFilter==4&&(held>0||simulation.dividends>0||simulation.realized>0))marketDisclosure(shell(ShellLanguage.Key.SHARE_TOTALS),()->{
            LinearLayout totals=marketPanel();double paid=0;for(int i=0;i<n;i++)if(shares[i]>0)paid+=simulation.basis[i];
            breakdownRow(totals,shell(ShellLanguage.Key.SHARES_PAID),money(paid),WHITE);
            breakdownRow(totals,shell(ShellLanguage.Key.SHARES_SOLD_IN),money(simulation.realized),WHITE);
            breakdownRow(totals,shell(ShellLanguage.Key.DIVIDEND_RECEIVED),money(simulation.dividends),GREEN);add(content,totals,8);
        });
        marketTabs(new String[]{shell(ShellLanguage.Key.ALL_STOCKS),shell(ShellLanguage.Key.MY_STOCKS),shell(ShellLanguage.Key.TRADE_HISTORY)},new int[]{0,4,5});
        if(marketFilter!=4&&marketFilter!=5)marketTabs(new String[]{shell(ShellLanguage.Key.STOCK_RISING),shell(ShellLanguage.Key.STOCK_FALLING),shell(ShellLanguage.Key.WATCHLIST)},new int[]{1,2,3});
        if(!stockQuery.isEmpty()&&marketFilter!=5)add(content,marketAction(shellFormat(ShellLanguage.Key.CLEAR_SEARCH,stockQuery),IvoryEnamel.Role.SECONDARY,()->{stockQuery="";showTab(2);}),10);
        if(marketFilter==5){tradeHistory(-1,40);return;}
        long[] event=market.eventNow(now);if(event[0]!=Market24.EVENT_NONE)marketEventBanner(event,now);
        double[] change=new double[n];java.util.List<Integer> list=new java.util.ArrayList<>();for(int i=0;i<n;i++){change[i]=market.change24h(i,now);if(!stockQuery.isEmpty()&&!(STOCKS[i]+" "+SYMBOLS[i]).toLowerCase(Locale.US).contains(stockQuery.toLowerCase(Locale.US)))continue;if(marketFilter==1&&change[i]<=0||marketFilter==2&&change[i]>=0||marketFilter==3&&simulation.watch[i]!=1||marketFilter==4&&shares[i]<=0)continue;list.add(i);}
        java.util.Collections.sort(list,(a,b)->marketFilter==2?Double.compare(pct(change[a],prices[a]),pct(change[b],prices[b])):marketFilter==1?Double.compare(pct(change[b],prices[b]),pct(change[a],prices[a])):Double.compare(Math.abs(pct(change[b],prices[b])),Math.abs(pct(change[a],prices[a]))));
        if(list.isEmpty()){LinearLayout e=marketPanel();String message=!stockQuery.isEmpty()?shell(ShellLanguage.Key.NO_COMPANIES):marketFilter==3?shell(ShellLanguage.Key.STOCK_WATCH_PROMPT):marketFilter==4?shell(ShellLanguage.Key.NO_OWNED_SHARES):marketFilter==1?shell(ShellLanguage.Key.NO_RISING):shell(ShellLanguage.Key.NO_FALLING);add(e,text(message,14,MUTED,false),0);add(content,e,10);}
        else add(content,text(shell(ShellLanguage.Key.PRICE_DAILY),12,MUTED,false),5);
        for(int i:list)stockCard(i,change[i]);
    }
    void stockRow(int i,double change){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(12),dp(12),dp(14),dp(12));r.setBackground(shape(PANEL,16));TextView av=FigmaUi.style(text(SYMBOLS[i].substring(0,2),13,FigmaUi.MARKET,true),FigmaUi.Style.LABEL_M);av.setGravity(Gravity.CENTER);av.setBackground(shape(FigmaUi.MARKET_SOFT,10));LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(dp(40),dp(40));al.rightMargin=dp(12);r.addView(av,al);
        LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text(SYMBOLS[i]+(simulation.watch[i]==1?"  ★":""),15,WHITE,true),FigmaUi.Style.TITLE_S),2);TextView nm=FigmaUi.style(text(STOCKS[i]+(shares[i]>0?" · "+shares[i]+" held":""),12,FigmaUi.TERTIARY_TEXT,false),FigmaUi.Style.BODY_S);nm.setSingleLine(true);nm.setEllipsize(android.text.TextUtils.TruncateAt.END);add(col,nm,0);
        LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(dp(64),dp(28));sl.leftMargin=dp(6);sl.rightMargin=dp(10);r.addView(new FigmaUi.Sparkline(this,market.series(i,0,48)[0],change<0?RED:GREEN),sl);
        LinearLayout right=vertical();right.setGravity(Gravity.END);r.addView(right);quoteViews[i]=FigmaUi.style(text(money(prices[i]),15,WHITE,true),FigmaUi.Style.NUMBER_M);quoteViews[i].setTextSize(15);quoteViews[i].setGravity(Gravity.END);add(right,quoteViews[i],4);LinearLayout pr=new LinearLayout(this);pr.setGravity(Gravity.END);TextView pill=changePill(change,prices[i]);returnViews[i]=pill;pr.addView(pill);right.addView(pr);
        r.setContentDescription(STOCKS[i]+", "+money(prices[i])+", "+changeText(change,prices[i],false)+" today. Opens details.");r.setOnClickListener(v->openStock(i));add(content,r,10);}
    void stockSearch(){
        android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout form=vertical();form.setPadding(dp(16),dp(15),dp(16),dp(16));
        add(form,gameText(shell(ShellLanguage.Key.FIND_COMPANY),20,WHITE,true),10);
        android.widget.EditText input=new android.widget.EditText(this);input.setSingleLine(true);
        input.setHint(shell(ShellLanguage.Key.COMPANY_SEARCH_HINT));input.setHintTextColor(MUTED);
        input.setText(stockQuery);input.setTextColor(WHITE);input.setMinHeight(dp(48));
        input.setPadding(dp(12),dp(7),dp(12),dp(7));
        input.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        add(form,input,12);
        Runnable search=()->{stockQuery=input.getText().toString().trim();dialog.dismiss();showTab(2);};
        input.setOnEditorActionListener((v,id,event)->{
            if(id!=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH)return false;
            search.run();return true;
        });
        add(form,marketAction(shell(ShellLanguage.Key.SEARCH_ACTION),IvoryEnamel.Role.PRIMARY,search),8);
        add(form,marketAction(shell(ShellLanguage.Key.CLEAR_ACTION),IvoryEnamel.Role.SECONDARY,
            ()->{stockQuery="";dialog.dismiss();showTab(2);}),0);
        showEnamelSheet(dialog,form,false);
    }
    void openStock(int i){stockDetail=i;showTab(2);}
    void closeStock(){stockDetail=-1;showTab(2);}
    /** Quote, ownership and trading first. History and reference figures remain available on demand. */
    void stockDetail(int i){long now=System.currentTimeMillis();double price=prices[i],change=market.change24h(i,now);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);android.widget.FrameLayout back=new android.widget.FrameLayout(this);back.addView(new FigmaUi.Icon(this,"back",WHITE),new android.widget.FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));back.setContentDescription(shell(ShellLanguage.Key.BACK_MARKET));back.setClickable(true);back.setOnClickListener(v->closeStock());back.setFocusable(true);top.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));TextView sym=gameText(STOCKS[i],20,WHITE,true);LinearLayout.LayoutParams syl=new LinearLayout.LayoutParams(0,-2,1);syl.leftMargin=dp(4);top.addView(sym,syl);
        boolean watching=simulation.watch[i]==1;TextView star=text(watching?"★":"☆",22,watching?SAFFRON:MUTED,true);star.setGravity(Gravity.CENTER);GradientDrawable sb=new GradientDrawable();sb.setShape(GradientDrawable.OVAL);sb.setColor(PANEL2);star.setBackground(sb);star.setContentDescription(watching?shell(ShellLanguage.Key.UNWATCH_STOCK):shell(ShellLanguage.Key.WATCH_STOCK));star.setOnClickListener(v->{simulation.watch[i]=1-simulation.watch[i];save();showTab(2);});star.setFocusable(true);top.addView(star,new LinearLayout.LayoutParams(dp(48),dp(48)));add(content,top,10);
        LinearLayout quote=marketPanel();add(quote,text(GameContent.STOCK_SECTOR[i]+"  ·  "+SYMBOLS[i],13,MUTED,false),4);
        stockPrice=gameText(money(price),28,WHITE,true);stockPrice.setSingleLine(true);FigmaUi.fitWidth(stockPrice,16);add(quote,stockPrice,0);
        add(quote,text(shell(ShellLanguage.Key.PRICE_PER_SHARE),12,MUTED,false),5);
        TextView ch=changePill(change,price);ch.setText(ch.getText()+"  ·  "+shell(ShellLanguage.Key.PAST_24));final LinearLayout.LayoutParams chp=new LinearLayout.LayoutParams(-2,-2);quote.addView(ch,chp);add(content,quote,10);
        if(shares[i]>0){
            double avg=simulation.basis[i]/shares[i],value=shares[i]*price,pl=value-simulation.basis[i];
            LinearLayout pos=marketPanel();add(pos,gameText(shell(ShellLanguage.Key.YOUR_SHARES),16,WHITE,true),5);
            LinearLayout cols=new LinearLayout(this);pos.addView(cols,new LinearLayout.LayoutParams(-1,-2));
            positionCol(cols,shell(ShellLanguage.Key.SHARES_OWNED),""+shares[i]);positionCol(cols,shell(ShellLanguage.Key.AVG_SHARE),money(avg));positionCol(cols,shell(ShellLanguage.Key.WORTH_NOW),money(value));
            TextView gain=gameText(holdingsChange(pl),13,pl<0?RED:pl>0?GREEN:MUTED,true);gain.setPadding(0,dp(6),0,0);add(pos,gain,0);add(content,pos,10);
        }
        LinearLayout chart=marketPanel(),chartTitle=new LinearLayout(this);
        chartTitle.setGravity(Gravity.CENTER_VERTICAL);
        chartTitle.addView(gameText(shell(ShellLanguage.Key.PRICE_HISTORY),15,WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
        TextView style=marketAction(stockCandles?shell(ShellLanguage.Key.VIEW_LINE):shell(ShellLanguage.Key.VIEW_CANDLES),IvoryEnamel.Role.SECONDARY,()->{
            stockCandles=!stockCandles;
            showTab(2);
        });
        style.setContentDescription(stockCandles?"Show the line price chart":"Show the candlestick price chart");
        add(chart,chartTitle,8);add(chart,style,0);
        double[][] series=market.series(i,stockRange,400);LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-1,dp(170));gl.topMargin=dp(14);if(stockCandles){FigmaUi.CandleChart cc=new FigmaUi.CandleChart(this);cc.set(Market24.candles(series[0],24));cc.setContentDescription(SYMBOLS[i]+" candlestick chart, "+RANGES[stockRange]);chart.addView(cc,gl);}else{FigmaUi.LineChart lc=new FigmaUi.LineChart(this);final int rg=stockRange;lc.label=(value,time)->chartTime(time,rg)+"\n"+money(value);double first=series[0].length>0?series[0][0]:price;lc.set(Market24.downsample(series[0],toLongs(series[1]),160),price<first?RED:GREEN);lc.setContentDescription(SYMBOLS[i]+" price chart, "+RANGES[stockRange]+". Drag to inspect.");chart.addView(lc,gl);}
        LinearLayout.LayoutParams rbl=new LinearLayout.LayoutParams(-1,-2);rbl.topMargin=dp(12);chart.addView(rangeBar(stockRange,r->{stockRange=r;showTab(2);}),rbl);add(content,chart,14);
        marketDisclosure(shell(ShellLanguage.Key.STOCK_DETAILS),()->{double[] r24=market.range24h(i);LinearLayout ks=marketPanel();
            breakdownRow(ks,shell(ShellLanguage.Key.PRICE_AGO),money(price-change),WHITE);breakdownRow(ks,shell(ShellLanguage.Key.LOW_24),money(r24[0]),WHITE);breakdownRow(ks,shell(ShellLanguage.Key.HIGH_24),money(r24[1]),WHITE);
            breakdownRow(ks,shell(ShellLanguage.Key.COMPANY_VALUE),money(price*sharesOut(i)),WHITE);breakdownRow(ks,shell(ShellLanguage.Key.DAILY_DIVIDEND),shell(ShellLanguage.Key.DIVIDEND_05),GREEN);breakdownRow(ks,shell(ShellLanguage.Key.STARTING_SHARE),money(BASE[i]),WHITE);
            add(ks,text(shell(ShellLanguage.Key.STOCK_LOSS),12,MUTED,false),0);add(content,ks,8);
        });
        tradeHistory(i,5);
        actionBar.removeAllViews();actionBar.setVisibility(View.VISIBLE);actionBar.setPadding(dp(16),dp(10),dp(16),dp(10));actionBar.setBackgroundColor(PANEL);actionBar.setGravity(Gravity.CENTER_VERTICAL);
        TextView sell=marketAction(shell(ShellLanguage.Key.SELL_ACTION),shares[i]>0?IvoryEnamel.Role.SECONDARY:IvoryEnamel.Role.UNAVAILABLE,
            ()->{if(shares[i]<=0){toast(shellFormat(ShellLanguage.Key.NO_SYMBOL_OWNED,SYMBOLS[i]));return;}orderSheet(i,false);});
        if(shares[i]<=0)sell.setContentDescription(shell(ShellLanguage.Key.SELL_LOCKED));marketCell(actionBar,sell,false);
        TextView buy=marketAction(shell(ShellLanguage.Key.BUY_ACTION),IvoryEnamel.Role.PRIMARY,()->orderSheet(i,true));
        marketCell(actionBar,buy,true);
    }
    long[] toLongs(double[] v){long[] out=new long[v.length];for(int k=0;k<v.length;k++)out[k]=(long)v[k];return out;}
    void positionCol(LinearLayout row,String label,String value){LinearLayout c=vertical();add(c,FigmaUi.style(text(label,12,MUTED,false),FigmaUi.Style.BODY_S),3);TextView v=FigmaUi.style(text(value,15,WHITE,true),FigmaUi.Style.NUMBER_M);v.setTextSize(15);v.setSingleLine(true);FigmaUi.fitWidth(v,10);add(c,v,0);row.addView(c,new LinearLayout.LayoutParams(0,-2,1));}
    /** Figma 19:270 order sheet: Buy/Sell toggle, quantity stepper and presets, locked quote. */
    void orderSheet(int i,boolean startBuy){android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);LinearLayout s=vertical();s.setPadding(dp(20),dp(10),dp(20),dp(20));
        final boolean[] buy={startBuy};final int[] qty={startBuy?Math.max(1,Math.min(10,(int)Math.floor(cash/Math.max(.01,prices[i])))):Math.min(10,Math.max(1,shares[i]))};final double[] quote={prices[i]};
        Runnable[] render=new Runnable[1];render[0]=()->{s.removeAllViews();View handle=new View(this);handle.setBackground(shape(FigmaDarkTheme.dark?0xff9c7658:0xffbf9260,3));LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(dp(36),dp(4));hl.gravity=Gravity.CENTER_HORIZONTAL;hl.bottomMargin=dp(16);s.addView(handle,hl);
            LinearLayout side=new LinearLayout(this);side.setGravity(Gravity.CENTER_VERTICAL);
            for(int k=0;k<2;k++){
                final boolean b=k==0;boolean on=buy[0]==b;
                TextView option=marketAction(shell(b?ShellLanguage.Key.BUY_ACTION:ShellLanguage.Key.SELL_ACTION),
                    on?(b?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.DESTRUCTIVE):IvoryEnamel.Role.SECONDARY,
                    ()->{if(!b&&shares[i]<=0){toast(shellFormat(ShellLanguage.Key.NO_SYMBOL_OWNED,SYMBOLS[i]));return;}
                    buy[0]=b;qty[0]=Math.max(1,b?qty[0]:Math.min(qty[0],shares[i]));render[0].run();});
                option.setSelected(on);marketCell(side,option,k>0);
            }
            s.addView(side);
            long now=System.currentTimeMillis();double change=market.change24h(i,now);LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);LinearLayout hc=vertical();head.addView(hc,new LinearLayout.LayoutParams(0,-2,1));add(hc,FigmaUi.style(text(SYMBOLS[i],17,WHITE,true),FigmaUi.Style.TITLE_M),2);add(hc,FigmaUi.style(text(shellFormat(ShellLanguage.Key.MARKET_PRICE, money(quote[0])),12,MUTED,false),FigmaUi.Style.BODY_S),0);head.addView(FigmaUi.style(text(changeText(change,prices[i],false),13,change<0?RED:GREEN,true),FigmaUi.Style.NUMBER_S));LinearLayout.LayoutParams hdl=new LinearLayout.LayoutParams(-1,-2);hdl.topMargin=dp(16);s.addView(head,hdl);
            int maxQty=buy[0]?(int)Math.max(0,Math.min(1000000-shares[i],Math.floor(cash/Math.max(.01,quote[0])))):shares[i];
            LinearLayout q=vertical();q.setGravity(Gravity.CENTER_HORIZONTAL);q.setPadding(dp(14),dp(12),dp(14),dp(14));q.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));TextView ql=FigmaUi.style(text(shell(ShellLanguage.Key.TRADE_QUANTITY),11,MUTED,true),FigmaUi.Style.LABEL_S);ql.setGravity(Gravity.CENTER);q.addView(ql,new LinearLayout.LayoutParams(-1,-2));LinearLayout step=new LinearLayout(this);step.setGravity(Gravity.CENTER_VERTICAL);TextView minus=stepButton("−",()->{qty[0]=Math.max(1,qty[0]-1);render[0].run();});step.addView(minus,new LinearLayout.LayoutParams(dp(52),dp(52)));orderQty=FigmaUi.style(text(""+qty[0],34,WHITE,true),FigmaUi.Style.NUMBER_XL);orderQty.setTextSize(34);orderQty.setGravity(Gravity.CENTER);step.addView(orderQty,new LinearLayout.LayoutParams(0,-2,1));TextView plus=stepButton("+",()->{qty[0]=Math.min(Math.max(1,maxQty),qty[0]+1);render[0].run();});step.addView(plus,new LinearLayout.LayoutParams(dp(52),dp(52)));LinearLayout.LayoutParams stl=new LinearLayout.LayoutParams(-1,-2);stl.topMargin=dp(8);q.addView(step,stl);
            LinearLayout presets=new LinearLayout(this);presets.setGravity(Gravity.CENTER_VERTICAL);
            int[] values={1,10,-1};
            for(int k=0;k<values.length;k++){
                final int v=values[k];final int limit=Math.max(1,maxQty);
                final int preset=v>0?Math.min(v,limit):limit;
                boolean on=v>0?qty[0]==v:qty[0]==maxQty&&maxQty>0&&maxQty!=1&&maxQty!=10;
                TextView option=marketAction(v>0?Integer.toString(v):shell(ShellLanguage.Key.TRADE_MAX),
                    maxQty<=0||v>maxQty?IvoryEnamel.Role.UNAVAILABLE:on?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.SECONDARY,
                    ()->{if(maxQty<=0||v>maxQty)return;qty[0]=preset;render[0].run();});
                option.setSelected(on);option.setEnabled(maxQty>0&&v<=maxQty);marketCell(presets,option,k>0);
            }
            LinearLayout.LayoutParams prl=new LinearLayout.LayoutParams(-1,-2);prl.topMargin=dp(12);q.addView(presets,prl);
            LinearLayout.LayoutParams qll=new LinearLayout.LayoutParams(-1,-2);qll.topMargin=dp(16);s.addView(q,qll);
            double total=quote[0]*qty[0];LinearLayout sum=vertical();LinearLayout.LayoutParams sml=new LinearLayout.LayoutParams(-1,-2);sml.topMargin=dp(12);s.addView(sum,sml);breakdownRow(sum,qty[0]+" × "+money(quote[0]),money(total),WHITE);breakdownRow(sum,shell(ShellLanguage.Key.TRADE_FEE),"₹0",WHITE);double after=buy[0]?cash-total:cash+total;breakdownRow(sum,shell(ShellLanguage.Key.CASH_AFTER_ORDER),money(after),after<0?RED:WHITE);
            boolean valid=qty[0]>=1&&qty[0]<=maxQty;String label=valid?shellFormat(ShellLanguage.Key.TRADE_ORDER, shell(buy[0]?ShellLanguage.Key.BUY_ACTION:ShellLanguage.Key.SELL_ACTION), shellFormat(qty[0]==1?ShellLanguage.Key.SHARE_ONE:ShellLanguage.Key.SHARES_COUNT, qty[0]), money(total)):buy[0]?shellFormat(ShellLanguage.Key.TRADE_NEED_MORE, money(total-cash)):shellFormat(ShellLanguage.Key.TRADE_OWNED, shares[i]);
            TextView confirm=marketAction(label,valid?(buy[0]?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.DESTRUCTIVE):IvoryEnamel.Role.UNAVAILABLE,()->{if(!valid)return;if(prices[i]!=quote[0]){quote[0]=prices[i];toast(shellFormat(ShellLanguage.Key.QUOTE_MOVED, money(prices[i])));render[0].run();return;}if(executeTrade(i,buy[0],qty[0],quote[0]))d.dismiss();});LinearLayout.LayoutParams cfl=new LinearLayout.LayoutParams(-1,-2);cfl.topMargin=dp(14);confirm.setEnabled(valid);s.addView(confirm,cfl);
            TextView foot=FigmaUi.style(text(shell(ShellLanguage.Key.MARKET_SIMULATED),11,FigmaUi.TERTIARY_TEXT,false),FigmaUi.Style.BODY_S);foot.setGravity(Gravity.CENTER);LinearLayout.LayoutParams fl=new LinearLayout.LayoutParams(-1,-2);fl.topMargin=dp(12);s.addView(foot,fl);};
        render[0].run();showEnamelSheet(d,s,false);}
    TextView stepButton(String label,Runnable action){TextView b=text(label,24,WHITE,true);b.setGravity(Gravity.CENTER);styleEnamel(b,IvoryEnamel.Role.SECONDARY);b.setContentDescription(label.equals("+")?"Increase quantity":"Decrease quantity");b.setOnClickListener(v->action.run());return b;}
    /** Executes a simulated order at a locked quote. Returns true when it changed state. */
    boolean executeTrade(int j,boolean buy,int qty,double quote){if(qty<=0)return false;if(buy){if(shares[j]+qty>1000000){toast(shell(ShellLanguage.Key.MAX_SHARES));return false;}double total=quote*qty;if(!spend(total,"Bought "+qty+" "+STOCKS[j]))return false;shares[j]+=qty;simulation.progress.onShareBought(j,qty);simulation.basis[j]=Simulation.safe(simulation.basis[j]+total);}else{if(shares[j]<qty){toast(shell(ShellLanguage.Key.NOT_ENOUGH_SHARES));return false;}settle();double unit=simulation.basis[j]/shares[j];shares[j]-=qty;simulation.basis[j]=Math.max(0,simulation.basis[j]-unit*qty);double total=quote*qty;simulation.realized=Simulation.safe(simulation.realized+total);cash=Simulation.safe(cash+total);ledger("Sold "+qty+" "+STOCKS[j]);lastTradePl=total-unit*qty;}logTrade(j,buy,qty,quote,buy?0:lastTradePl);earnXp(buy?5:2);complete(2);Sfx.play(Sfx.BUY);tradeFx(j,buy,qty,quote*qty,buy?0:lastTradePl);return true;}
    // ---- Properties (Figma 10:2 tab, 26:215 detail, 26:428 upgrades, 26:299 sell) ----
    static final String[] PROPERTY_AREA={"Koregaon Park, Pune","Gachibowli, Hyderabad","Whitefield, Bengaluru","Connaught Place, Delhi","Bandra West, Mumbai","ECR, Chennai","Alipore, Kolkata","Civil Lines, Jaipur"};
    static final String[] PROPERTY_SIZE={"1RK · 420 sq ft","2BHK · 1,050 sq ft","Grade A · 12,000 sq ft","Retail · 40,000 sq ft","Tower · 2.1 lakh sq ft","Villa · 9,500 sq ft","Bungalow · 22,000 sq ft","Hotel · 80 rooms"};
    static final String[] RES_UPGRADES={"Modern interiors","Gym & terrace garden","Pool & concierge"};
    static final String[] COM_UPGRADES={"Fibre & smart access","Food court & EV charging","Sky lounge & valet"};
    static final String[] PROPERTY_TIERS={"Basic","Premium","Luxury","Iconic"};
    boolean residential(int j){return j<2;}
    double prestigeBonus(){return shopMultiplier()*Prestige.multiplier(simulation.founderShares)*Luxury.multiplier(simulation.luxury);}
    double effUnits(int j,int n){return Simulation.Property.effectiveCount(simulation.tierRent,j,n,simulation.legacyUnits[j]);}
    /** Net rent of the NEXT unit bought (new units use the tier factor once the B 1.10 flag is on). */
    double propertyNetUnit(int j,int level){double g=Simulation.Property.rent(PROPERTY_RENT[j],simulation.tierRent?Simulation.Property.unitFactor(j):1,level);return (g-Simulation.Property.maintenance(g))*prestigeBonus();}
    double propertyNetTotal(int j){return simulation.propertyNet(j,PROPERTY_RENT[j],properties[j])*prestigeBonus();}
    double propertyPrice(int j){return Economy.price(PROPERTY_COST[j],1.22,properties[j]);}
    String paybackText(double price,double perSecond){return perSecond>0?FigmaUi.duration((long)Math.min(9e15,price/perSecond)):"—";}
    String propertyPayback(int j){return paybackText(propertyPrice(j),propertyNetUnit(j,simulation.propertyUpgrades[j]));}
    String tierName(int level){return PROPERTY_TIERS[Math.max(0,Math.min(PROPERTY_TIERS.length-1,level))];}
    String[] upgradeNames(int j){return residential(j)?RES_UPGRADES:COM_UPGRADES;}
    TextView tagPill(String label,int fg,int bg){TextView t=FigmaUi.style(text(label,11,fg,true),FigmaUi.Style.LABEL_S);t.setPadding(dp(8),dp(4),dp(8),dp(4));t.setBackground(shape(bg,6));return t;}
    android.widget.FrameLayout skylineHeader(int j,int height,String tag){android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.addView(artBanner(CityArt.PROPERTIES[Math.min(CityArt.PROPERTIES.length-1,j)],residential(j)?FigmaUi.GAIN_SOFT:FigmaUi.SECONDARY_SOFT,PROPERTIES[j]),new android.widget.FrameLayout.LayoutParams(-1,dp(height)));if(tag!=null){TextView t=tagPill(tag,WHITE,FigmaUi.CHIP_BG);android.widget.FrameLayout.LayoutParams tl=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);tl.setMargins(dp(12),dp(12),0,0);f.addView(t,tl);}return f;}
    /** Shops | Buildings switch at the top of the Business tab (properties moved here from their own tab). */
    void bizSegment(boolean buildings){LinearLayout seg=new LinearLayout(this);seg.setPadding(dp(4),dp(4),dp(4),dp(4));seg.setBackground(shape(PANEL2,14));String[] labels={"Shops","Buildings"};
        for(int k=0;k<2;k++){final boolean b=k==1;boolean on=b==buildings;boolean locked=b&&!tabUnlocked(3);TextView t=FigmaUi.style(text((locked?"🔒 ":"")+labels[k],14,on?FigmaUi.ON_ACCENT:WHITE,true),FigmaUi.Style.TITLE_S);t.setGravity(Gravity.CENTER);boolean ls=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;t.setMinHeight(dp(ls?34:40));styleEnamel(t,on?IvoryEnamel.Role.PRIMARY:locked?IvoryEnamel.Role.UNAVAILABLE:IvoryEnamel.Role.SECONDARY);t.setMinHeight(dp(48));t.setContentDescription(labels[k]+(on?", selected":locked?", locked":""));
            t.setOnClickListener(v->{if(b==buildings)return;if(locked){toast(unlockHint(3));return;}if(b){propertyDetail=-1;propertyUpgradeView=false;showTab(3);}else{detailBusiness=-1;showTab(1);}});seg.addView(t,new LinearLayout.LayoutParams(0,-2,1));}
        add(content,seg,14);}
    void realEstate(){if(propertyDetail>=0&&propertyDetail<PROPERTIES.length){if(propertyUpgradeView)propertyUpgrades(propertyDetail);else propertyDetail(propertyDetail);return;}
        TextView title=FigmaUi.style(text(shell(ShellLanguage.Key.REAL_ESTATE),22,WHITE,true),FigmaUi.Style.TITLE_M);title.setTextSize(22);title.setMinHeight(dp(44));title.setGravity(Gravity.CENTER_VERTICAL);if(getResources().getConfiguration().orientation!=android.content.res.Configuration.ORIENTATION_LANDSCAPE)add(content,title,12);bizSegment(true);
        int units=0;double rent=0,value=0;for(int i=0;i<PROPERTIES.length;i++){units+=properties[i];rent+=propertyNetTotal(i);value+=properties[i]*Simulation.Property.sale(PROPERTY_COST[i],simulation.propertyUpgrades[i]);}
        android.widget.FrameLayout hero=new android.widget.FrameLayout(this);GradientDrawable hb=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{FigmaUi.GAIN_SOFT,FigmaUi.GAIN_SOFT});hb.setCornerRadius(dp(20));hero.setBackground(hb);hero.setClipToOutline(true);android.widget.ImageView deco=new android.widget.ImageView(this);deco.setImageResource(CityArt.PROPERTIES[4]);deco.setScaleType(android.widget.ImageView.ScaleType.FIT_END);deco.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);android.widget.FrameLayout.LayoutParams dlp=new android.widget.FrameLayout.LayoutParams(dp(78),dp(112),Gravity.TOP|Gravity.END);dlp.setMargins(0,dp(10),dp(12),0);hero.addView(deco,dlp);
        LinearLayout hc=vertical();hc.setPadding(dp(18),dp(18),dp(18),dp(16));hero.addView(hc,new android.widget.FrameLayout.LayoutParams(-1,-2));add(hc,FigmaUi.style(text("RENTAL INCOME",11,MUTED,true),FigmaUi.Style.LABEL_S),6);TextView rv=FigmaUi.style(text(rate(rent),32,WHITE,true),FigmaUi.Style.NUMBER_XL);rv.setTextSize(32);rv.setSingleLine(true);FigmaUi.fitWidth(rv,14);add(hc,rv,14);
        LinearLayout minis=new LinearLayout(this);statTileDark(minis,"OWNED",""+units,false);statTileDark(minis,"PAYBACK",paybackText(value,rent),true);statTileDark(minis,"VALUE",money(value),true);hc.addView(minis);add(hc,FigmaUi.style(text("Rent accrues every second · 60% while you're away",11,MUTED,false),FigmaUi.Style.BODY_S),0);((LinearLayout.LayoutParams)hc.getChildAt(hc.getChildCount()-1).getLayoutParams()).topMargin=dp(12);add(content,hero,14);
        android.widget.HorizontalScrollView hs=new android.widget.HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);hs.setHorizontalFadingEdgeEnabled(true);hs.setFadingEdgeLength(dp(28));LinearLayout chips=new LinearLayout(this);hs.addView(chips);int ownedTypes=0;for(int n:properties)if(n>0)ownedTypes++;String[] labels={"Marketplace","Owned · "+ownedTypes,"Residential","Commercial"};for(int f=0;f<labels.length;f++){final int v=f;filterChip(chips,labels[f],propertyFilter==f,()->{propertyFilter=v;showTab(3);});}add(content,hs,18);
        sectionHeader(propertyFilter==1?"Your properties":"Featured listings",PROPERTIES.length+" cities",null);int shown=0;
        for(int i=0;i<PROPERTIES.length;i++){if(propertyFilter==1&&properties[i]==0||propertyFilter==2&&!residential(i)||propertyFilter==3&&residential(i))continue;shown++;propertyCard(i);}
        if(shown==0){LinearLayout e=card();add(e,FigmaUi.style(text("No properties yet",15,WHITE,true),FigmaUi.Style.TITLE_S),4);add(e,FigmaUi.style(text("Buy a studio in Pune to start earning rent.",12,MUTED,false),FigmaUi.Style.BODY_S),0);add(content,e,12);}}
    void statTileDark(LinearLayout row,String label,String value,boolean gap){LinearLayout t=vertical();t.setPadding(dp(10),dp(10),dp(10),dp(10));t.setBackground(shape(FigmaUi.TINT,12));TextView lbl=FigmaUi.style(text(label,11,MUTED,true),FigmaUi.Style.LABEL_S);lbl.setSingleLine(true);FigmaUi.fitWidth(lbl,7);add(t,lbl,4);TextView v=FigmaUi.style(text(value,15,WHITE,true),FigmaUi.Style.NUMBER_M);v.setTextSize(15);v.setSingleLine(true);FigmaUi.fitWidth(v,9);add(t,v,0);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(gap)lp.leftMargin=dp(8);row.addView(t,lp);}
    void propertyCard(int i){LinearLayout c=vertical();GradientDrawable bg=shape(PANEL,20);bg.setStroke(dp(1),FigmaDarkTheme.BORDER);c.setBackground(bg);c.setClipToOutline(true);android.widget.FrameLayout head=skylineHeader(i,118,residential(i)?"RESIDENTIAL":"COMMERCIAL");if(properties[i]>0){TextView own=tagPill("×"+properties[i]+" owned",FigmaUi.ON_ACCENT,SAFFRON);android.widget.FrameLayout.LayoutParams ol=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);ol.setMargins(0,dp(12),dp(12),0);head.addView(own,ol);}c.addView(head);
        LinearLayout body=vertical();body.setPadding(dp(16),dp(14),dp(16),dp(16));c.addView(body);add(body,FigmaUi.style(text(PROPERTIES[i],16,WHITE,true),FigmaUi.Style.TITLE_S),3);LinearLayout loc=new LinearLayout(this);loc.setGravity(Gravity.CENTER_VERTICAL);loc.addView(new FigmaUi.Icon(this,"pin",MUTED),new LinearLayout.LayoutParams(dp(14),dp(14)));TextView lt=FigmaUi.style(text(PROPERTY_AREA[i],12,MUTED,false),FigmaUi.Style.BODY_S);LinearLayout.LayoutParams ll=new LinearLayout.LayoutParams(-2,-2);ll.leftMargin=dp(4);loc.addView(lt,ll);add(body,loc,12);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);LinearLayout r1=vertical();add(r1,FigmaUi.style(text("RENT / UNIT",11,FigmaUi.TERTIARY_TEXT,true),FigmaUi.Style.LABEL_S),3);add(r1,FigmaUi.style(text(rate(propertyNetUnit(i,simulation.propertyUpgrades[i])),15,GREEN,true),FigmaUi.Style.NUMBER_M),0);row.addView(r1,new LinearLayout.LayoutParams(0,-2,1.2f));LinearLayout r2=vertical();add(r2,FigmaUi.style(text("PAYBACK",11,FigmaUi.TERTIARY_TEXT,true),FigmaUi.Style.LABEL_S),3);add(r2,FigmaUi.style(text(propertyPayback(i),15,WHITE,true),FigmaUi.Style.NUMBER_M),0);row.addView(r2,new LinearLayout.LayoutParams(0,-2,1));
        double price=propertyPrice(i);body.addView(row);
        TextView buy=gameButton("Buy "+money(price),true,()->propertyBuySheet(i));
        LinearLayout.LayoutParams buyLp=new LinearLayout.LayoutParams(-1,-2);buyLp.topMargin=dp(8);body.addView(buy,buyLp);
        c.setContentDescription(PROPERTIES[i]+", "+PROPERTY_AREA[i]+", "+properties[i]+" owned. Opens details.");c.setOnClickListener(v->openProperty(i));add(content,c,14);}
    void openProperty(int j){propertyDetail=j;propertyUpgradeView=false;showTab(3);}
    void closeProperty(){if(propertyUpgradeView){propertyUpgradeView=false;}else propertyDetail=-1;showTab(3);}
    LinearLayout backTitle(String title,String description){return backTitle(title,description,false);}
    LinearLayout backTitle(String title,String description,boolean wrap){LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);android.widget.FrameLayout back=new android.widget.FrameLayout(this);back.addView(new FigmaUi.Icon(this,"back",WHITE),new android.widget.FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));back.setContentDescription(description);back.setClickable(true);back.setOnClickListener(v->onBackPressed());top.addView(back,new LinearLayout.LayoutParams(dp(44),dp(44)));TextView t=FigmaUi.style(text(title,22,WHITE,true),FigmaUi.Style.TITLE_M);t.setTextSize(22);t.setSingleLine(!wrap);if(wrap)t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(0,-2,1);tl.leftMargin=dp(4);top.addView(t,tl);return top;}
    /** Figma 26:215 property detail. */
    void propertyDetail(int j){add(content,backTitle(PROPERTIES[j],"Back to properties"),12);android.widget.FrameLayout art=skylineHeader(j,200,properties[j]>0?"OWNED × "+properties[j]:null);GradientDrawable ab=shape(PANEL,20);art.setBackground(ab);art.setClipToOutline(true);if(properties[j]>0)rentRain(art,j);add(content,art,14);
        LinearLayout tags=new LinearLayout(this);tags.setGravity(Gravity.CENTER_VERTICAL);tags.addView(tagPill(residential(j)?"RESIDENTIAL":"COMMERCIAL",FigmaUi.SECONDARY_TEXT,FigmaUi.SECONDARY_SOFT));TextView size=tagPill(PROPERTY_SIZE[j],MUTED,PANEL2);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-2,-2);sl.leftMargin=dp(8);tags.addView(size,sl);add(content,tags,8);LinearLayout loc=new LinearLayout(this);loc.setGravity(Gravity.CENTER_VERTICAL);loc.setPadding(dp(8),dp(4),dp(10),dp(4));loc.setBackground(shape(PANEL2,6));loc.addView(new FigmaUi.Icon(this,"pin",MUTED),new LinearLayout.LayoutParams(dp(13),dp(13)));TextView lt=FigmaUi.style(text(PROPERTY_AREA[j],11,MUTED,true),FigmaUi.Style.LABEL_S);LinearLayout.LayoutParams ll=new LinearLayout.LayoutParams(-2,-2);ll.leftMargin=dp(4);loc.addView(lt,ll);LinearLayout lr=new LinearLayout(this);lr.addView(loc);add(content,lr,14);
        int lv=simulation.propertyUpgrades[j];boolean owns=properties[j]>0;LinearLayout g1=new LinearLayout(this),g2=new LinearLayout(this);statTile(g1,owns?"RENT (×"+properties[j]+")":"RENT / UNIT",rate(owns?propertyNetTotal(j):propertyNetUnit(j,lv)),GREEN,false);statTile(g1,"NEXT UNIT PAYS BACK",propertyPayback(j),WHITE,true);add(content,g1,10);statTile(g2,"OWNED",properties[j]+(properties[j]==1?" unit":" units"),WHITE,false);statTile(g2,"VALUE",money(Math.max(1,properties[j])*Simulation.Property.sale(PROPERTY_COST[j],lv)),WHITE,true);add(content,g2,12);
        LinearLayout perk=new LinearLayout(this);perk.setGravity(Gravity.CENTER_VERTICAL);perk.setPadding(dp(14),dp(12),dp(14),dp(12));perk.setBackground(shape(FigmaUi.SECONDARY_SOFT,14));perk.addView(new FigmaUi.Icon(this,"pin",FigmaUi.SECONDARY_TEXT),new LinearLayout.LayoutParams(dp(18),dp(18)));TextView pt=FigmaUi.style(text(tierName(lv)+" · "+lv+"/"+Simulation.Property.MAX_LEVEL+" upgrades · +"+Math.round(lv*200/3.0)+"% rent",12,WHITE,false),FigmaUi.Style.BODY_S);LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(0,-2,1);pl.leftMargin=dp(10);perk.addView(pt,pl);add(content,perk,14);
        double gross=Simulation.Property.rent(PROPERTY_RENT[j],owns?effUnits(j,properties[j]):(simulation.tierRent?Simulation.Property.unitFactor(j):1),lv),maint=Simulation.Property.maintenance(gross);LinearLayout b=card();add(b,FigmaUi.style(text(owns?"Rent breakdown":"Rent breakdown · per unit",15,WHITE,true),FigmaUi.Style.TITLE_S),10);breakdownRow(b,"Gross rent",rate(gross),WHITE);breakdownRow(b,"Maintenance (8%)","−"+rate(maint),SAFFRON);if(simulation.founderShares>0)breakdownRow(b,"Founder Shares bonus","+"+(simulation.founderShares*2)+"%",GOLD);breakdownRow(b,"Net rent",rate((gross-maint)*prestigeBonus()),GREEN);breakdownRow(b,"While you're away (60%)",rate((gross-maint)*prestigeBonus()*Simulation.OFFLINE_EFFICIENCY),MUTED);add(content,b,14);
        add(content,FigmaUi.style(text("Amenities",17,WHITE,true),FigmaUi.Style.TITLE_M),8);android.widget.HorizontalScrollView hs=new android.widget.HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);hs.setHorizontalFadingEdgeEnabled(true);hs.setFadingEdgeLength(dp(28));LinearLayout am=new LinearLayout(this);hs.addView(am);String[] names=upgradeNames(j);String[] base=residential(j)?new String[]{"24×7 security","Parking","Lift"}:new String[]{"24×7 security","Parking","Power grid"};for(String a:base)amenity(am,a,false);for(int k=0;k<lv;k++)amenity(am,names[k],true);add(content,hs,14);
        if(owns)agreementCard(j);
        if(owns){LinearLayout up=card();up.setOrientation(LinearLayout.HORIZONTAL);up.setGravity(Gravity.CENTER_VERTICAL);LinearLayout uc=vertical();up.addView(uc,new LinearLayout.LayoutParams(0,-2,1));add(uc,FigmaUi.style(text("Upgrades",15,WHITE,true),FigmaUi.Style.TITLE_S),3);add(uc,FigmaUi.style(text(lv>=Simulation.Property.MAX_LEVEL?"All upgrades installed":"Next: "+names[lv]+" · +"+rate(upgradeRentGain(j)),12,MUTED,false),FigmaUi.Style.BODY_S),0);{LinearLayout.LayoutParams upl=new LinearLayout.LayoutParams(-1,dp(6));upl.topMargin=dp(8);double fu=lv/(double)Simulation.Property.MAX_LEVEL;uc.addView(new FigmaUi.SegmentBar(this,new double[]{fu,1-fu},new int[]{GREEN,PANEL2}),upl);add(uc,FigmaUi.style(text(lv+" of "+Simulation.Property.MAX_LEVEL+" installed",11,MUTED,false),FigmaUi.Style.BODY_S),4);}up.setOrientation(LinearLayout.VERTICAL);uc.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));TextView manage=pillButton("Manage upgrades",PANEL2,GOLD,()->{propertyUpgradeView=true;showTab(3);});LinearLayout.LayoutParams ml=new LinearLayout.LayoutParams(-1,-2);ml.topMargin=dp(8);up.addView(manage,ml);add(content,up,12);}
        actionBar.removeAllViews();actionBar.setVisibility(View.VISIBLE);actionBar.setPadding(dp(16),dp(12),dp(16),dp(12));actionBar.setBackgroundColor(PANEL);actionBar.setGravity(Gravity.CENTER_VERTICAL);TextView sell=pillButton("Sell",PANEL2,owns?WHITE:FigmaUi.TERTIARY_TEXT,()->{if(properties[j]<=0){toast("You don't own this property yet");return;}propertySellSheet(j);});styleEnamel(sell,owns?IvoryEnamel.Role.SECONDARY:IvoryEnamel.Role.UNAVAILABLE);
        sell.setMinWidth(0);actionBar.addView(sell,new LinearLayout.LayoutParams(0,-2,1));double price=propertyPrice(j);TextView buy=gameButton("Buy · "+money(price),true,()->propertyBuySheet(j));FigmaUi.fitWidth(buy,10);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(0,-2,1.6f);bl.leftMargin=dp(12);actionBar.addView(buy,bl);}
    void amenity(LinearLayout row,String label,boolean upgraded){TextView c=FigmaUi.style(text((upgraded?"✓ ":"")+label,13,upgraded?GREEN:WHITE,true),FigmaUi.Style.LABEL_M);c.setLetterSpacing(0);c.setGravity(Gravity.CENTER);c.setMinHeight(dp(38));c.setPadding(dp(14),0,dp(14),0);c.setBackground(shape(upgraded?FigmaUi.GAIN_SOFT:PANEL2,999));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(38));lp.rightMargin=dp(8);row.addView(c,lp);}
    double upgradeRentGain(int j){int lv=simulation.propertyUpgrades[j];double n=properties[j]>0?effUnits(j,properties[j]):1;double now=Simulation.Property.rent(PROPERTY_RENT[j],n,lv),next=Simulation.Property.rent(PROPERTY_RENT[j],n,lv+1);return (next-now)*.92*prestigeBonus();}
    /** Figma 26:428 property upgrades: the 0–10 upgrade track as named upgrades in tiers. */
    void propertyUpgrades(int j){add(content,backTitle("Upgrade property","Back to property"),14);int lv=simulation.propertyUpgrades[j];String[] names=upgradeNames(j);
        LinearLayout hero=vertical();hero.setPadding(dp(18),dp(18),dp(18),dp(16));GradientDrawable hb=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{FigmaUi.GAIN_SOFT,FigmaUi.GAIN_SOFT});hb.setCornerRadius(dp(20));hero.setBackground(hb);LinearLayout hr=new LinearLayout(this);hr.setGravity(Gravity.CENTER_VERTICAL);LinearLayout hc=vertical();hr.addView(hc,new LinearLayout.LayoutParams(0,-2,1));add(hc,FigmaUi.style(text(PROPERTIES[j].toUpperCase(Locale.US),11,MUTED,true),FigmaUi.Style.LABEL_S),4);TextView tn=FigmaUi.style(text(tierName(lv),20,WHITE,true),FigmaUi.Style.TITLE_M);tn.setTextSize(20);add(hc,tn,0);if(lv<Simulation.Property.MAX_LEVEL)hr.addView(tagPill("Next: "+tierName(lv+1),GOLD,FigmaUi.PRIMARY_SOFT));hero.addView(hr);
        LinearLayout pr=new LinearLayout(this);LinearLayout.LayoutParams prl=new LinearLayout.LayoutParams(-1,-2);prl.topMargin=dp(14);hero.addView(pr,prl);pr.addView(FigmaUi.style(text("Upgrades installed",12,MUTED,false),FigmaUi.Style.BODY_S),new LinearLayout.LayoutParams(0,-2,1));pr.addView(FigmaUi.style(text(lv+" / "+Simulation.Property.MAX_LEVEL,12,WHITE,true),FigmaUi.Style.NUMBER_S));LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(8));bl.topMargin=dp(6);hero.addView(new FigmaUi.SegmentBar(this,new double[]{lv,Simulation.Property.MAX_LEVEL-lv},new int[]{SAFFRON,FigmaUi.TINT}),bl);
        LinearLayout minis=new LinearLayout(this);LinearLayout.LayoutParams mil=new LinearLayout.LayoutParams(-1,-2);mil.topMargin=dp(14);hero.addView(minis,mil);double n=properties[j]>0?effUnits(j,properties[j]):1;double nowRent=Simulation.Property.rent(PROPERTY_RENT[j],n,lv)*.92*prestigeBonus(),allRent=Simulation.Property.rent(PROPERTY_RENT[j],n,Simulation.Property.MAX_LEVEL)*.92*prestigeBonus();statTileDark(minis,"RENT NOW",rate(nowRent),false);statTileDark(minis,"ALL UPGRADES",rate(allRent),true);add(content,hero,18);
        add(content,FigmaUi.style(text("Available upgrades",17,WHITE,true),FigmaUi.Style.TITLE_M),10);double perStep=Simulation.Property.rent(PROPERTY_RENT[j],n,1)-Simulation.Property.rent(PROPERTY_RENT[j],n,0);
        for(int k=0;k<Simulation.Property.MAX_LEVEL;k++){boolean installed=k<lv,next=k==lv,locked=k>lv;LinearLayout c=card();c.setPadding(dp(14),dp(14),dp(12),dp(14));c.setAlpha(locked?.70f:1f);LinearLayout item=new LinearLayout(this);item.setGravity(Gravity.CENTER_VERTICAL);c.addView(item);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(dp(40),dp(40));tl.rightMargin=dp(12);item.addView(iconTile(installed?"check":locked?"lock":residential(j)?"home":"building",installed?GREEN:locked?FigmaUi.TERTIARY_TEXT:FigmaUi.SECONDARY_TEXT,installed?FigmaUi.GAIN_SOFT:FigmaUi.SECONDARY_SOFT,40,20,12),tl);
            LinearLayout col=vertical();item.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text(names[k],15,WHITE,true),FigmaUi.Style.TITLE_S),3);add(col,FigmaUi.style(text(locked?"Needs "+names[k-1]+" · +"+rate(perStep*.92*prestigeBonus()):"+"+rate(perStep*.92*prestigeBonus())+(k%2==1?" · reaches "+tierName(k+1):""),12,MUTED,false),FigmaUi.Style.BODY_S),installed?4:0);if(installed){LinearLayout ir=new LinearLayout(this);ir.addView(tagPill("Installed",GREEN,FigmaUi.GAIN_SOFT));col.addView(ir);}
            if(next){double cost=Simulation.Property.upgradeCost(PROPERTY_COST[j],lv);TextView b=gameButton("Install · "+money(cost),true,()->upgradeProperty(j));b.setContentDescription("Install "+names[k]+" for "+money(cost));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(8);c.addView(b,bp);}else if(locked){TextView b=pillButton("Locked",PANEL2,FigmaUi.TERTIARY_TEXT,()->toast("Install "+names[lv]+" first"));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(8);c.addView(b,bp);}
            add(content,c,10);}}
    void upgradeProperty(int j){if(properties[j]<=0){toast("Buy this property first");return;}if(simulation.propertyUpgrades[j]>=Simulation.Property.MAX_LEVEL)return;double rentBefore=propertyNetTotal(j);if(!spend(Simulation.Property.upgradeCost(PROPERTY_COST[j],simulation.propertyUpgrades[j]),"Upgraded "+GameContent.PROPERTY_NAMES[j]))return;simulation.propertyUpgrades[j]++;earnXp(30+j*15);complete(3);double gain=propertyNetTotal(j)-rentBefore;if(gain>0)toast("Upgrade installed  ·  rent +"+rate(gain));}
    void buyProperty(int j,double cost){if(properties[j]>=1000000){toast("Maximum properties reached");return;}if(!spend(cost,"Bought "+GameContent.PROPERTY_NAMES[j]))return;properties[j]++;simulation.syncLegacy(properties);earnXp(70+j*35);save();showTab(3);}
    void sellProperty(int j){if(properties[j]<=0)return;settle();double sale=Simulation.Property.sale(PROPERTY_COST[j],simulation.propertyUpgrades[j]);properties[j]--;cash=Simulation.safe(cash+sale);ledger("Sold "+GameContent.PROPERTY_NAMES[j]);if(properties[j]==0){simulation.propertyUpgrades[j]=0;propertyUpgradeView=false;}complete(3);}
    /** Bottom confirmation sheet shared by property buy (15:349 pattern) and sell (26:299). */
    android.app.Dialog confirmSheet(View tile,String title,String subtitle,String[] labels,String[] values,int[] colors,String confirm,boolean enabled,int confirmColor,Runnable action){android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);LinearLayout s=vertical();s.setGravity(Gravity.CENTER_HORIZONTAL);s.setPadding(dp(20),dp(10),dp(20),dp(24));
        View handle=new View(this);handle.setBackground(shape(FigmaDarkTheme.dark?0xff9c7658:0xffbf9260,3));LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(dp(36),dp(4));hl.bottomMargin=dp(18);s.addView(handle,hl);s.addView(tile);TextView t=FigmaUi.style(text(title,20,WHITE,true),FigmaUi.Style.TITLE_M);sheetTitle(t,22);LinearLayout.LayoutParams ttl=new LinearLayout.LayoutParams(-1,-2);ttl.topMargin=dp(16);s.addView(t,ttl);TextView st=FigmaUi.style(text(subtitle,13,MUTED,false),FigmaUi.Style.BODY_S);st.setGravity(Gravity.CENTER);LinearLayout.LayoutParams stl=new LinearLayout.LayoutParams(-1,-2);stl.topMargin=dp(4);stl.bottomMargin=dp(18);s.addView(st,stl);
        LinearLayout table=vertical();table.setPadding(dp(16),dp(8),dp(16),dp(8));table.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));for(int k=0;k<labels.length;k++){if(labels[k]==null){View rule=new View(this);rule.setBackgroundColor(FigmaDarkTheme.BORDER);LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(-1,1);rl.topMargin=dp(4);rl.bottomMargin=dp(4);table.addView(rule,rl);continue;}sheetRow(table,labels[k],values[k],colors[k]);}if(labels.length>0)s.addView(table,new LinearLayout.LayoutParams(-1,-2));
        TextView ok=pillButton(confirm,enabled?confirmColor:PANEL2,enabled?FigmaUi.ON_ACCENT:MUTED,()->{if(!enabled)return;d.dismiss();if(action!=null)action.run();});if(enabled&&confirmColor==SAFFRON){ok.setBackground(gameFace(true));ok.setPadding(dp(14),0,dp(14),dp(4));}LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-1,dp(58));cl.topMargin=dp(20);s.addView(ok,cl);if(action!=null){TextView cancel=sheetDismiss("Cancel",d::dismiss);LinearLayout.LayoutParams xl=new LinearLayout.LayoutParams(-1,-2);xl.topMargin=dp(8);s.addView(cancel,xl);}
        showEnamelSheet(d,s,false);return d;}
    View propertyTile(int j){android.widget.FrameLayout f=iconTile(residential(j)?"home":"building",residential(j)?FigmaUi.SECONDARY_TEXT:FigmaUi.MARKET,residential(j)?FigmaUi.SECONDARY_SOFT:FigmaUi.MARKET_SOFT,72,34,20);f.setLayoutParams(new LinearLayout.LayoutParams(dp(72),dp(72)));return f;}
    android.app.Dialog propertyBuySheet(int j){double price=propertyPrice(j),rentUnit=propertyNetUnit(j,simulation.propertyUpgrades[j]);boolean afford=Economy.canSpend(cash,price);return confirmSheet(propertyTile(j),"Buy "+PROPERTIES[j]+"?",(residential(j)?"Residential":"Commercial")+" · "+PROPERTY_AREA[j],new String[]{"Price","Rent","Pays back in",null,"Cash after purchase"},new String[]{money(price),"+"+rate(rentUnit),rentUnit>0?FigmaUi.duration((long)Math.min(9e15,price/rentUnit)):"—","",money(cash-price)},new int[]{WHITE,GREEN,WHITE,0,cash>=price?WHITE:RED},afford?"Confirm purchase · "+money(price):"Need "+money(price-cash)+" more",afford,SAFFRON,()->buyProperty(j,price));}
    /** Figma 26:299 sell confirmation. */
    android.app.Dialog propertySellSheet(int j){if(properties[j]<=0){toast("You do not own this property");return null;}double sale=Simulation.Property.sale(PROPERTY_COST[j],simulation.propertyUpgrades[j]),lost=propertyNetUnit(j,simulation.propertyUpgrades[j])*(simulation.tierRent&&properties[j]<=simulation.legacyUnits[j]?1/Simulation.Property.unitFactor(j):1);boolean last=properties[j]==1;return confirmSheet(propertyTile(j),"Sell one "+PROPERTIES[j]+"?",last?"Selling your last unit resets its upgrades":"You keep "+(properties[j]-1)+" more",new String[]{"Sale value","Rent you give up",null,"Cash after sale"},new String[]{money(sale),"−"+rate(lost),"",money(cash+sale)},new int[]{WHITE,RED,0,WHITE},"Confirm sale · "+money(sale),true,RED,()->sellProperty(j));}
    // ---- Empire (Figma 11:2 hub) and Luxury (34:183 showroom, 34:319/34:444/34:571 categories) ----
    static final String[] EMPIRE_TIERS={"Startup","Venture","Company","Group","Conglomerate","Empire","Dynasty"};
    static final double[] EMPIRE_TIER_AT={0,1e6,1e8,1e9,1e10,1e11,1e12};
    void openEmpire(int view){empireView=!CityTravelPreview.ENABLED&&(view==18||view==19)?0:view;showTab(4);}
    int totalStaff(){int n=0;for(int s:simulation.staff)n+=s;return n;}
    int regionalPortfolioCategory=-1;
    int regionalPlot;
    boolean settleMumbaiForTravel(long wall){return vadaTrial.settleForDeparture(wall);}
    void profile(){if(CityTravelPreview.ENABLED&&BuildConfig.MUMBAI_PHASE3_BUILD&&empireView==19){new RegionalDistrictPreview(this,regionalPlot).show();return;}if(CityTravelPreview.ENABLED&&BuildConfig.MUMBAI_PHASE3_BUILD&&empireView==18){new CityTravelPreview(this).show();return;}if(empireView==1)featureTip("luxury","Luxury","What is luxury for?");if(empireView==6)featureTip("tax","Taxes","How do taxes work?");if(empireView==7)featureTip("bank","Bharat Bank","How does the bank work?");if(empireView==1){luxuryHub();return;}if(empireView==2){luxuryCategory(luxuryCategory);return;}if(empireView==3){add(content,backTitle("Missions & awards","Back to empire"),12);missionsBento();return;}if(empireView==7){bankScreen();return;}if(empireView==8){shopScreen();return;}if(empireView==9){licenceScreen();return;}if(empireView==10){roadmapScreen();return;}if(empireView==11){empireHQ();return;}if(empireView==12){activityMenu();return;}if(empireView==17&&BuildConfig.MUMBAI_PHASE2_BUILD){vadaTrial.missions();return;}if(empireView==16&&BuildConfig.MUMBAI_PHASE2_BUILD){vadaTrial.investments();return;}if(empireView==15&&BuildConfig.MUMBAI_PHASE2_BUILD){vadaTrial.accounts();return;}if(empireView==14&&BuildConfig.MUMBAI_PHASE2_BUILD){vadaTrial.detail();return;}if(empireView==13&&BuildConfig.MUMBAI_PHASE2_BUILD){vadaTrial.map();return;}if(empireView==13&&(supplyTrial()||BuildConfig.MUMBAI_PHASE2_BUILD)){mumbaiCatalogueScreen();return;}if(empireView==4){empireStatement();return;}if(empireView==5){settingsScreen();return;}if(empireView==6){taxCenter();return;}
        revampMenu();}
    void revampMenu(){
        heading(shell(ShellLanguage.Key.MENU),shell(ShellLanguage.Key.MENU_SUB));
        String[] names={shell(ShellLanguage.Key.BANK),shell(ShellLanguage.Key.STOCKS),shell(ShellLanguage.Key.REAL_ESTATE),shell(ShellLanguage.Key.LUXURIES),shell(ShellLanguage.Key.MISSIONS),shell(ShellLanguage.Key.STORE),shell(ShellLanguage.Key.LICENCES),shell(ShellLanguage.Key.TAXES),shell(ShellLanguage.Key.SETTINGS)};
        String[] icons={"bank","chart","home","gem","mission","shop","license","tax","gear"};
        int stage=revealStage();boolean operating=typesOwned()>=1;
        String[] locked={stage>=2?null:shell(ShellLanguage.Key.ONE_LAKH),tabUnlocked(2)?null:unlockHint(2),
                tabUnlocked(3)?null:unlockHint(3),stage>=3?null:shell(ShellLanguage.Key.TEN_LAKH),
                operating?null:shell(ShellLanguage.Key.OPEN_FIRST),null,operating?null:shell(ShellLanguage.Key.OPEN_FIRST),
                operating||simulation.tax.totalOwed(System.currentTimeMillis())>0?null:shell(ShellLanguage.Key.OPEN_FIRST),null};
        Runnable[] routes={()->banking(),()->{stockDetail=-1;showTab(2);},()->{propertyDetail=-1;propertyUpgradeView=false;showTab(3);},
                ()->openEmpire(1),()->openEmpire(3),()->openEmpire(8),()->openEmpire(9),()->openEmpire(6),()->openEmpire(5)};
        for(int row=0;row<3;row++){
            LinearLayout strip=new LinearLayout(this);
            for(int col=0;col<3;col++){
                final int i=row*3+col;
                if(i>=names.length)break;
                LinearLayout tile=vertical();tile.setGravity(Gravity.CENTER);
                tile.setPadding(dp(4),dp(9),dp(4),dp(9));tile.setMinimumHeight(dp(100));
                GradientDrawable bg=shape(PANEL,16);bg.setStroke(dp(1),FigmaDarkTheme.BORDER);tile.setBackground(bg);
                FigmaUi.Icon menuArt=new FigmaUi.Icon(this,icons[i],0xff573322);
                if(locked[i]!=null)menuArt.setAlpha(.62f);
                tile.addView(menuArt,new LinearLayout.LayoutParams(dp(37),dp(37)));
                TextView label=gameText(names[i],13,WHITE,true);label.setGravity(Gravity.CENTER);label.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE); // Compile-time int; no new API call.
                label.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);tile.addView(label,new LinearLayout.LayoutParams(-1,-2));
                String reason=locked[i];
                if(reason!=null){TextView state=text(shell(ShellLanguage.Key.LOCKED),11,MUTED,false);state.setGravity(Gravity.CENTER);tile.addView(state);}
                tile.setContentDescription(names[i]+(reason==null?"":". "+reason));
                tile.setFocusable(true);tile.setOnClickListener(v->{buzz(v);if(reason!=null)toast(reason);else routes[i].run();});
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);if(col>0)lp.leftMargin=dp(7);strip.addView(tile,lp);
            }
            add(content,strip,8);
        }
        spacer(content,5);
        if(supplyTrial()||BuildConfig.MUMBAI_PHASE2_BUILD)button(content,"Mumbai expansion preview",()->openEmpire(13));
        if(CityTravelPreview.ENABLED&&BuildConfig.MUMBAI_PHASE3_BUILD){spacer(content,8);button(content,BuildConfig.OWNER_HYDERABAD_REVIEW_BUILD?"Hyderabad preview":"Four-city travel lab",()->openEmpire(18));}
        if(operating)button(content,"Hustles & extras",()->openEmpire(12));
        spacer(content,7);button(content,"Headquarters",()->openEmpire(11));
    }
    void mumbaiCatalogueScreen(){
        add(content,backTitle("Mumbai expansion","Back to Menu"),10);
        LinearLayout intro=card();intro.setBackground(IvoryEnamel.sheet(this,FigmaDarkTheme.dark));
        add(intro,gameText(BuildConfig.MUMBAI_PHASE2_BUILD?"Mumbai business roster":"17 upcoming businesses",19,WHITE,true),5);
        add(intro,text(BuildConfig.MUMBAI_PHASE2_BUILD?"Try Vada Pav Stall. The other 16 are catalogue previews.":"Preview only. Your current shops and plots are unchanged.",13,MUTED,false),0);
        add(content,intro,14);
        sectionHeader("Business catalogue","Mumbai",null);
        for(MumbaiCatalogue.Entry entry:MumbaiCatalogue.entries()){
            LinearLayout row=card();row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(68));
            row.addView(iconTile(entry.icon,SAFFRON,PANEL2,42,24,12),new LinearLayout.LayoutParams(dp(42),dp(42)));
            LinearLayout labels=vertical();LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(10);
            row.addView(labels,lp);add(labels,gameText(entry.title,16,WHITE,true),2);
            boolean playable=false;
            add(labels,text(playable?"Food · Playable QA preview":entry.sector,12,MUTED,false),0);
            row.addView(text("›",24,GOLD,true),new LinearLayout.LayoutParams(dp(22),-2));
            row.setFocusable(true);row.setContentDescription(entry.title+". "+entry.sector+(playable?". Open playable preview.":". View expansion preview."));
            row.setOnClickListener(v->{if(playable)openEmpire(14);else mumbaiCatalogueDetail(entry);});
            add(content,row,8);
        }
    }
    void mumbaiCatalogueDetail(MumbaiCatalogue.Entry entry){
        actionSheet(iconTile(entry.icon,SAFFRON,PANEL2,72,37,15),entry.title,
            entry.sector+" · Mumbai preview · Not yet available to open",
            new String[]{"Business levels","Building looks","Timed upgrades","Prestige badge"},
            new String[]{""+MumbaiCatalogue.LEVEL_CAP,"1 / 5 / 10","4 → 5 and 9 → 10","Level 10 · no reset"},
            new int[]{WHITE,WHITE,GOLD,GREEN},new String[0],new boolean[0],new Runnable[0]);
    }
    void activityMenu(){
        add(content,backTitle("Hustles & extras","Back to Menu"),12);
        hustleTickers.clear();
        if(totalOwned()<1){
            LinearLayout locked=card();add(locked,text("Open your first business to unlock Hustles.",15,WHITE,true),10);
            add(locked,gameButton("Go to my city",true,()->showTab(0)),0);add(content,locked,12);
        }else hustlesCard();
        if(!preKirana()){
            videoCard();boostCard();
            if(dailyClaimDay<utcDay())dailyReward();
        }
    }
    /** The public city picker is descriptive only: no travel, unlocks or state writes. */
    void citySelectionSheet(){
        android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout body=vertical();body.setPadding(dp(20),dp(19),dp(20),dp(22));
        add(body,gameText(shell(ShellLanguage.Key.YOUR_CITIES),24,WHITE,true),12);
        breakdownRow(body,shell(ShellLanguage.Key.CITY_MUMBAI),shell(ShellLanguage.Key.CURRENT_CITY),GREEN,true);
        for(ShellLanguage.Key name:new ShellLanguage.Key[]{ShellLanguage.Key.CITY_HYDERABAD,
                ShellLanguage.Key.CITY_BENGALURU,ShellLanguage.Key.CITY_DELHI})
            breakdownRow(body,shell(name),shell(ShellLanguage.Key.COMING_SOON),MUTED,true);
        spacer(body,12);
        button(body,shell(ShellLanguage.Key.BACK),d::dismiss);showEnamelSheet(d,body,false);
    }
    int totalManagers(){int n=0;for(int m:simulation.managers)n+=m>0?1:0;return n;}
    void empireStat(LinearLayout row,String value,String label,boolean gap){LinearLayout t=vertical();t.setGravity(Gravity.CENTER_HORIZONTAL);t.setPadding(dp(4),dp(10),dp(4),dp(10));t.setBackground(shape(FigmaUi.TINT,12));TextView v=FigmaUi.style(text(value,16,WHITE,true),FigmaUi.Style.NUMBER_M);v.setGravity(Gravity.CENTER);v.setSingleLine(true);FigmaUi.fitWidth(v,10);t.addView(v,new LinearLayout.LayoutParams(-1,-2));TextView l=FigmaUi.style(text(label,9,MUTED,true),FigmaUi.Style.LABEL_S);l.setTextSize(9);l.setLetterSpacing(.04f);l.setGravity(Gravity.CENTER);l.setSingleLine(true);FigmaUi.fitWidth(l,7);LinearLayout.LayoutParams ll=new LinearLayout.LayoutParams(-1,-2);ll.topMargin=dp(3);t.addView(l,ll);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(gap)lp.leftMargin=dp(6);row.addView(t,lp);}
    void empireTile(LinearLayout row,String icon,int tint,int soft,String title,String sub,boolean dot,boolean muted,Runnable action){LinearLayout t=vertical();t.setPadding(dp(14),dp(14),dp(14),dp(14));GradientDrawable bg=shape(PANEL,18);bg.setStroke(dp(1),FigmaDarkTheme.BORDER);t.setBackground(bg);t.setMinimumHeight(dp(116));LinearLayout head=new LinearLayout(this);head.addView(iconTile(icon,tint,soft,40,22,12),new LinearLayout.LayoutParams(dp(40),dp(40)));head.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));if(dot){View d=new View(this);GradientDrawable dd=new GradientDrawable();dd.setShape(GradientDrawable.OVAL);dd.setColor(0xfff27a66);d.setBackground(dd);head.addView(d,new LinearLayout.LayoutParams(dp(8),dp(8)));}t.addView(head);
        TextView tt=FigmaUi.style(text(title,15,muted?MUTED:WHITE,true),FigmaUi.Style.TITLE_S);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-1,-2);tl.topMargin=dp(14);t.addView(tt,tl);TextView ss=FigmaUi.style(text(sub,12,MUTED,false),FigmaUi.Style.BODY_S);ss.setMaxLines(2);ss.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.topMargin=dp(3);t.addView(ss,sl);
        t.setContentDescription(title+", "+sub);View.OnClickListener go=v->{buzz(v);action.run();};t.setOnClickListener(go);tt.setOnClickListener(go);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(row.getChildCount()>0)lp.leftMargin=dp(10);row.addView(t,lp);}
    void empireStatement(){add(content,backTitle("Empire statement","Back to empire"),12);double worth=cash+assets();LinearLayout c=card();add(c,FigmaUi.style(text("Level "+level(),20,GOLD,true),FigmaUi.Style.TITLE_M),10);breakdownRow(c,"Experience",String.format(Locale.US,"%,.0f XP",xp),WHITE);breakdownRow(c,"Next level at",String.format(Locale.US,"%,d XP",(long)level()*level()*100),MUTED);breakdownRow(c,"Cash",money(cash),WHITE);breakdownRow(c,"Businesses owned",""+totalOwned(),WHITE);breakdownRow(c,"Properties owned",""+totalProperties(),WHITE);breakdownRow(c,"Investment value",money(stockValue()),WHITE);breakdownRow(c,"Luxury assets",money(luxuryValue()),FigmaUi.LUXURY);breakdownRow(c,"Passive income",rate(income()),GREEN);breakdownRow(c,"Dividend income",money(simulation.dividends),GREEN);breakdownRow(c,"Total net worth",money(worth),GOLD);add(content,c,14);
        LinearLayout about=card();add(about,FigmaUi.style(text("How it works",15,WHITE,true),FigmaUi.Style.TITLE_S),8);for(String l:new String[]{supplyTrial()?shell(ShellLanguage.Key.STOCK_OPERATIONS):"Businesses and property generate passive income every second.",supplyTrial()?shellFormat(ShellLanguage.Key.AWAY_STOCK_TERMS,offlineCap()/3600):"Offline: 60% of income (80% for managed businesses) for up to 8 hours.","Luxury raises reputation: +1% business and rent income per 400 Luxury Score (max +25%).","Progress saves automatically on this device. Stock prices and companies are simulated."})add(about,FigmaUi.style(text("•  "+l,12,MUTED,false),FigmaUi.Style.BODY_S),6);add(content,about,14);}
    double luxuryValue(){double v=0;for(int i=0;i<Luxury.COUNT;i++)if(simulation.luxury[i]>0)v+=Luxury.saleValue(i);return v;}
    /** Figma 34:183 luxury showroom hub. */
    void luxuryHub(){add(content,backTitle("Luxury","Back to empire"),12);int score=Luxury.score(simulation.luxury);double rep=Luxury.reputationPct(score);double gain=(grossRevenue()-operatingExpenses())*Prestige.multiplier(simulation.founderShares)*rep/100,upkeep=Luxury.upkeepPerSecond(simulation.luxury);
        LinearLayout sc=vertical();sc.setPadding(dp(18),dp(18),dp(18),dp(16));GradientDrawable sb=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{FigmaUi.PRIMARY_SOFT,FigmaUi.PRIMARY_SOFT});sb.setCornerRadius(dp(20));sc.setBackground(sb);LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.addView(FigmaUi.style(text("LUXURY SCORE",11,MUTED,true),FigmaUi.Style.LABEL_S),new LinearLayout.LayoutParams(0,-2,1));r.addView(tagPill("+"+String.format(Locale.US,"%.1f%%",rep)+" reputation",FigmaUi.LUXURY,FigmaUi.CHIP_BG));sc.addView(r);
        TextView sv=FigmaUi.style(text(String.format(Locale.US,"%,d",score),34,WHITE,true),FigmaUi.Style.NUMBER_XL);sv.setTextSize(34);LinearLayout.LayoutParams svl=new LinearLayout.LayoutParams(-2,-2);svl.topMargin=dp(6);sc.addView(sv,svl);add(sc,FigmaUi.style(text("Every luxury item adds a permanent income boost: +1% per 400 Luxury Score (max +25%). No running costs.",12,MUTED,false),FigmaUi.Style.BODY_S),10);
        LinearLayout fx=new LinearLayout(this);statTileDark(fx,"REPUTATION","+"+rate(gain),false);statTileDark(fx,"BOOST","+"+String.format(Locale.US,"%.1f%%",rep),true);sc.addView(fx);add(content,sc,16);
        double worth=cash+assets();LinearLayout row=null;for(int k=0;k<Luxury.CATEGORY.length;k++){if(k%2==0){row=new LinearLayout(this);add(content,row,10);}final int cat=k;int first=k*3;boolean open=Luxury.categoryUnlocked(k,worth);int n=Luxury.ownedIn(simulation.luxury,k);
            LinearLayout t=vertical();GradientDrawable tb=shape(PANEL,18);tb.setStroke(dp(1),FigmaDarkTheme.BORDER);t.setBackground(tb);t.setClipToOutline(true);t.addView(artBanner(CityArt.LUXURY[first],luxurySoft(k),Luxury.CATEGORY[k]),new LinearLayout.LayoutParams(-1,dp(96)));LinearLayout tc=vertical();tc.setPadding(dp(12),dp(10),dp(12),dp(12));t.addView(tc);add(tc,FigmaUi.style(text(Luxury.CATEGORY[k],15,WHITE,true),FigmaUi.Style.TITLE_S),2);String sub=!open?("🔒 "+money(Luxury.CATEGORY_NET_WORTH[k])+" net worth"):n==0?"None yet":n+" owned";TextView stx=FigmaUi.style(text(sub,12,MUTED,false),FigmaUi.Style.BODY_S);stx.setSingleLine(true);stx.setEllipsize(android.text.TextUtils.TruncateAt.END);add(tc,stx,0);
            t.setContentDescription(Luxury.CATEGORY[k]+", "+sub);t.setOnClickListener(v->{luxuryCategory=cat;luxuryFilter=0;openEmpire(2);});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(k%2==1)lp.leftMargin=dp(10);row.addView(t,lp);}
        int pick=-1;int week=(int)(System.currentTimeMillis()/604800000L);for(int k=0;k<Luxury.COUNT;k++){int i=(week+k)%Luxury.COUNT;if(simulation.luxury[i]==0&&Luxury.categoryUnlocked(Luxury.KIND[i],worth)){pick=i;break;}}
        if(pick>=0){final int i=pick;add(content,FigmaUi.style(text("Featured this week",17,WHITE,true),FigmaUi.Style.TITLE_M),10);LinearLayout f=vertical();GradientDrawable fb=shape(PANEL,20);fb.setStroke(dp(1),FigmaUi.LUXURY);f.setBackground(fb);f.setClipToOutline(true);f.addView(artBanner(CityArt.LUXURY[i],luxurySoft(Luxury.KIND[i]),Luxury.NAME[i]),new LinearLayout.LayoutParams(-1,dp(150)));LinearLayout fc=vertical();fc.setPadding(dp(16),dp(14),dp(16),dp(16));f.addView(fc);LinearLayout nr=new LinearLayout(this);nr.setGravity(Gravity.CENTER_VERTICAL);TextView fn=FigmaUi.style(text(Luxury.NAME[i],17,WHITE,true),FigmaUi.Style.TITLE_M);fn.setSingleLine(true);fn.setEllipsize(android.text.TextUtils.TruncateAt.END);nr.addView(fn,new LinearLayout.LayoutParams(0,-2,1));nr.addView(tagPill("Fictional",FigmaUi.SECONDARY_TEXT,FigmaUi.SECONDARY_SOFT));fc.addView(nr);
            LinearLayout fs=new LinearLayout(this);LinearLayout.LayoutParams fsl=new LinearLayout.LayoutParams(-1,-2);fsl.topMargin=dp(12);fc.addView(fs,fsl);statTile(fs,"PRESTIGE","+"+Luxury.SCORE[i],FigmaUi.LUXURY,false);statTile(fs,"PRICE",money(Luxury.PRICE[i]),WHITE,true);TextView view=pillButton("View in showroom",PANEL2,WHITE,()->{luxuryCategory=Luxury.KIND[i];luxuryFilter=0;openEmpire(2);});styleEnamel(view,IvoryEnamel.Role.SECONDARY);LinearLayout.LayoutParams vl=new LinearLayout.LayoutParams(-1,dp(48));vl.topMargin=dp(12);fc.addView(view,vl);add(content,f,12);}}
    /** Figma 34:319 (cars) pattern, reused for mansions 34:444 and jets & yachts 34:571. */
    void luxuryCategory(int kind){add(content,backTitle(Luxury.CATEGORY[kind],"Back to luxury"),12);double worth=cash+assets();int n=Luxury.ownedIn(simulation.luxury,kind);android.widget.HorizontalScrollView hs=new android.widget.HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);hs.setHorizontalFadingEdgeEnabled(true);hs.setFadingEdgeLength(dp(28));LinearLayout chips=new LinearLayout(this);hs.addView(chips);filterChip(chips,"Showroom",luxuryFilter==0,()->{luxuryFilter=0;showTab(4);});filterChip(chips,"Owned · "+n,luxuryFilter==1,()->{luxuryFilter=1;showTab(4);});add(content,hs,14);
        if(!Luxury.categoryUnlocked(kind,worth)){LinearLayout l=card();add(l,FigmaUi.style(text("🔒  "+Luxury.CATEGORY[kind]+" locked",15,WHITE,true),FigmaUi.Style.TITLE_S),4);add(l,FigmaUi.style(text("Reach "+money(Luxury.CATEGORY_NET_WORTH[kind])+" net worth to shop here.",12,MUTED,false),FigmaUi.Style.BODY_S),0);add(content,l,12);}
        int shown=0;for(int i=0;i<Luxury.COUNT;i++){if(Luxury.KIND[i]!=kind||luxuryFilter==1&&simulation.luxury[i]==0)continue;shown++;luxuryCard(i,worth);}
        if(shown==0){LinearLayout e=card();add(e,FigmaUi.style(text("Nothing owned here yet",15,WHITE,true),FigmaUi.Style.TITLE_S),0);add(content,e,12);}}
    void luxuryCard(int i,double worth){boolean owns=simulation.luxury[i]>0;String block=Luxury.blocker(i,simulation.luxury,worth,cash);boolean locked=!owns&&block!=null&&block.startsWith("Unlocks");LinearLayout c=vertical();GradientDrawable bg=shape(PANEL,20);bg.setStroke(dp(1),owns?GREEN:FigmaDarkTheme.BORDER);c.setBackground(bg);c.setClipToOutline(true);View art=artBanner(CityArt.LUXURY[i],luxurySoft(Luxury.KIND[i]),Luxury.NAME[i]);art.setAlpha(locked?.55f:1f);c.addView(art,new LinearLayout.LayoutParams(-1,dp(130)));
        LinearLayout b=vertical();b.setPadding(dp(16),dp(14),dp(16),dp(16));c.addView(b);LinearLayout nr=new LinearLayout(this);nr.setGravity(Gravity.CENTER_VERTICAL);TextView nm=FigmaUi.style(text(Luxury.NAME[i],17,WHITE,true),FigmaUi.Style.TITLE_M);nm.setSingleLine(true);nm.setEllipsize(android.text.TextUtils.TruncateAt.END);nr.addView(nm,new LinearLayout.LayoutParams(0,-2,1));if(owns)nr.addView(tagPill("✓ Owned",GREEN,FigmaUi.GAIN_SOFT));else if(locked)nr.addView(tagPill("🔒 Locked",MUTED,PANEL2));b.addView(nr);add(b,FigmaUi.style(text(Luxury.SUBTITLE[i],12,MUTED,false),FigmaUi.Style.BODY_S),12);
        LinearLayout stats=new LinearLayout(this);luxStat(stats,Luxury.STAT_LABEL[i],Luxury.STAT[i],WHITE,false);luxStat(stats,"PRESTIGE","+"+Luxury.SCORE[i],FigmaUi.LUXURY,true);luxStat(stats,"BOOST","+"+String.format(Locale.US,"%.2f%%",Luxury.SCORE[i]/400.0),GREEN,true);add(b,stats,12);
        TextView action;if(owns)action=pillButton("Sell · "+money(Luxury.saleValue(i)),PANEL2,WHITE,()->luxurySellSheet(i));else if(block==null)action=pillButton("Buy · "+money(Luxury.PRICE[i]),SAFFRON,FigmaUi.ON_ACCENT,()->luxuryBuySheet(i));else action=pillButton(locked?block:"Buy · "+money(Luxury.PRICE[i]),PANEL2,FigmaUi.TERTIARY_TEXT,()->toast(block));styleEnamel(action,owns?IvoryEnamel.Role.SECONDARY:block!=null?IvoryEnamel.Role.UNAVAILABLE:IvoryEnamel.Role.PRIMARY);FigmaUi.fitWidth(action,10);b.addView(action,new LinearLayout.LayoutParams(-1,dp(50)));
        if(!owns&&block!=null&&block.startsWith("Need")){double inc=income();String eta=inc>0?" · about "+FigmaUi.duration((long)Math.min(9e15,(Luxury.PRICE[i]-cash)/inc))+" at current income":"";add(b,FigmaUi.style(text(block+eta,12,RED,false),FigmaUi.Style.BODY_S),0);((LinearLayout.LayoutParams)b.getChildAt(b.getChildCount()-1).getLayoutParams()).topMargin=dp(8);}
        c.setContentDescription(Luxury.NAME[i]+(owns?", owned":block!=null?", "+block:", "+money(Luxury.PRICE[i])));add(content,c,14);}
    void luxStat(LinearLayout row,String label,String value,int color,boolean gap){LinearLayout t=vertical();t.setPadding(dp(10),dp(10),dp(10),dp(10));t.setBackground(shape(PANEL2,12));add(t,FigmaUi.style(text(label,10,FigmaUi.TERTIARY_TEXT,true),FigmaUi.Style.LABEL_S),3);TextView v=FigmaUi.style(text(value,14,color,true),FigmaUi.Style.NUMBER_S);v.setTextSize(14);v.setSingleLine(true);FigmaUi.fitWidth(v,9);add(t,v,0);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(gap)lp.leftMargin=dp(8);row.addView(t,lp);}
    View luxuryTile(int i){android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.setBackground(shape(PANEL2,20));f.setClipToOutline(true);f.addView(artBanner(CityArt.LUXURY[i],luxurySoft(Luxury.KIND[i]),Luxury.NAME[i]),new android.widget.FrameLayout.LayoutParams(-1,-1));f.setLayoutParams(new LinearLayout.LayoutParams(dp(200),dp(96)));return f;}
    void luxuryBuySheet(int i){double price=Luxury.PRICE[i];int[] after=simulation.luxury.clone();after[i]=1;double base=(grossRevenue()-operatingExpenses())*Prestige.multiplier(simulation.founderShares);double delta=(base*Luxury.multiplier(after)-Luxury.upkeepPerSecond(after))-(base*Luxury.multiplier(simulation.luxury)-Luxury.upkeepPerSecond(simulation.luxury));boolean afford=Economy.canSpend(cash,price);
        confirmSheet(luxuryTile(i),"Buy "+Luxury.NAME[i]+"?",Luxury.SUBTITLE[i],new String[]{"Price","Luxury Score","Income boost","Extra income now",null,"Cash after purchase"},new String[]{money(price),"+"+Luxury.SCORE[i],"+"+String.format(Locale.US,"%.2f%%",Luxury.SCORE[i]/400.0),"+"+rate(Math.max(0,delta)),"",money(cash-price)},new int[]{WHITE,FigmaUi.LUXURY,WHITE,delta<0?RED:GREEN,0,cash>=price?WHITE:RED},afford?"Confirm purchase · "+money(price):"Need "+money(price-cash)+" more",afford,SAFFRON,()->buyLuxury(i));}
    void luxurySellSheet(int i){if(simulation.luxury[i]<=0){toast("You do not own this");return;}confirmSheet(luxuryTile(i),"Sell "+Luxury.NAME[i]+"?","Luxury sells back at 70% of its price",new String[]{"Sale value","Luxury Score",null,"Cash after sale"},new String[]{money(Luxury.saleValue(i)),"−"+Luxury.SCORE[i],"",money(cash+Luxury.saleValue(i))},new int[]{WHITE,RED,0,WHITE},"Confirm sale · "+money(Luxury.saleValue(i)),true,RED,()->sellLuxury(i));}
    void buyLuxury(int i){if(simulation.luxury[i]>0)return;String block=Luxury.blocker(i,simulation.luxury,cash+assets(),cash);if(block!=null){toast(block);return;}if(!spend(Luxury.PRICE[i],"Bought "+Luxury.NAME[i]))return;simulation.luxury[i]=1;earnXp(Luxury.SCORE[i]/2.0);save();showTab(4);toast(Luxury.NAME[i]+" added to your collection");}
    void sellLuxury(int i){if(simulation.luxury[i]==0)return;settle();simulation.luxury[i]=0;cash=Simulation.safe(cash+Luxury.saleValue(i));ledger("Sold "+Luxury.NAME[i]);complete(4);}
    void achievements(){
        String[] names={"First Entrepreneur","Local Business Owner","Rising Investor","Property Baron","Crorepati"};
        String[] desc={"Open your first business","Own five businesses","Own 25 stock shares","Buy your first property","Reach ₹1 crore net worth"};
        double[] have=milestoneValues();
        boolean[] met=new boolean[MilestoneClaim.COUNT];
        for(int i=0;i<met.length;i++)met[i]=have[i]>=MilestoneClaim.goal(i);
        add(content,text("🏆  MILESTONE REWARDS",18,GOLD,true),12);
        for(int i=0;i<names.length;i++){
            final int j=i;LinearLayout c=card();add(c,text((met[i]?"✦  ":"◇  ")+names[i],17,WHITE,true),6);
            line(c,desc[i],MUTED);line(c,"Reward: "+money(MilestoneClaim.reward(i)),GOLD);
            if((rewardMask&(1<<i))!=0)line(c,"✓ Claimed",GREEN);
            else if(met[i])button(c,"CLAIM REWARD",()->claimMilestone(j,names[j]));
            else line(c,"Locked — keep growing",MUTED);
            add(content,c,10);
        }
    }
    int utcDay(){return (int)(System.currentTimeMillis()/86400000L);}
    boolean claimDaily(int renderedDay){
        long now=System.currentTimeMillis();
        int today=(int)(now/86400000L);
        if(renderedDay!=today){showTab(selectedTab);return false;}
        if(dailyClaimDay>=today)return false;
        if(cloudRestoring||settlingSales){toast(shell(ShellLanguage.Key.LOGIN_REWARD_SAVE_FAILED));return false;}
        int sd=streakDay(today);
        double amt=dailyRewardAmount(sd),nextCash=Simulation.safe(cash+amt),nextXp=Economy.balance(xp+20,0);
        java.util.Map<String,Object> staged=snapshot();
        staged.put("cash",Double.doubleToRawLongBits(nextCash));
        staged.put("xp",Double.doubleToRawLongBits(nextXp));
        staged.put("dailyClaimDay",today);
        staged.put("dailyStreak",sd);
        if(!saveStore.save(staged,now)){toast(shell(ShellLanguage.Key.LOGIN_REWARD_SAVE_FAILED));return false;}
        dailyClaimDay=today;dailyStreak=sd;cash=nextCash;xp=nextXp;
        lastDiskSave=now;recordClock(lastSaved);saveFailureShown=false;saveAfterSales=false;
        savedSalesRows();ledger("Daily reward");cloudUpload(false);
        floatText(moneyView,"+"+money(amt),GREEN);showTab(selectedTab);
        rewardReveal("DAY "+sd+" REWARD",sd==7?"Streak complete! Tomorrow starts a new week":"Come back tomorrow: day "+(sd+1)+" pays "+STREAK_MULT[sd]+"×",amt,"+20 XP",CityArt.MUNIM_CHEER);
        return true;
    }
    /** Daily reward banner in the Home collect-card style (Figma 6:192 pattern); hidden once claimed. */
    void dailyReward(){int renderedDay=utcDay();if(dailyClaimDay>=renderedDay)return;int streak=streakDay(renderedDay);LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(14),dp(13),dp(13),dp(13));GradientDrawable bg=shape(FigmaUi.LUXURY_SOFT,16);bg.setStroke(dp(1),FigmaUi.LUXURY);c.setBackground(bg);
        LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(dp(40),dp(40));tl.rightMargin=dp(12);c.addView(iconTile("gift",FigmaUi.ON_ACCENT,FigmaUi.LUXURY,40,22,20),tl);
        LinearLayout col=vertical();c.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text("Day "+streak+" of 7 · login streak",12,MUTED,false),FigmaUi.Style.BODY_S),3);TextView amount=FigmaUi.style(text(money(dailyRewardAmount(streak))+" + 20 XP",17,WHITE,true),FigmaUi.Style.TITLE_M);amount.setSingleLine(true);FigmaUi.fitWidth(amount,11);add(col,amount,4);col.addView(streakDots(streak),new LinearLayout.LayoutParams(-2,dp(10)));
        TextView claim=FigmaUi.style(text("CLAIM "+money(dailyRewardAmount(streak)),13,FigmaUi.ON_ACCENT,true),FigmaUi.Style.LABEL_M);claim.setGravity(Gravity.CENTER);styleEnamel(claim,IvoryEnamel.Role.PRIMARY);claim.setMinHeight(dp(48));claim.setPadding(dp(14),0,dp(14),dp(4));claim.setFocusable(true);claim.setClickable(true);claim.setOnClickListener(v->claimDaily(renderedDay));LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-2,-2);cl.setMarginStart(dp(8));c.addView(claim,cl);add(content,c,16);}
    class MarketChartView extends View {
        final Paint p=new Paint(3); int selected=-1;
        @Override public boolean onTouchEvent(android.view.MotionEvent event){if(event.getAction()==android.view.MotionEvent.ACTION_DOWN || event.getAction()==android.view.MotionEvent.ACTION_MOVE){selected=Math.max(0,Math.min(history.length-1,Math.round(event.getX()/Math.max(1,getWidth())*(history.length-1))));getParent().requestDisallowInterceptTouchEvent(true);invalidate();return true;}if(event.getAction()==android.view.MotionEvent.ACTION_UP){performClick();return true;}return true;}
        @Override public boolean performClick(){super.performClick();return true;}
        MarketChartView(){super(MainActivity.this);setContentDescription("Bharat Tech price history. Drag to inspect simulated prices.");setFocusable(true);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();
            p.setColor(0xff203653);p.setStrokeWidth(dp(1));for(int i=1;i<4;i++)c.drawLine(0,h*i/4,w,h*i/4,p);
            double min=Double.MAX_VALUE,max=-Double.MAX_VALUE;for(double v:history){min=Math.min(min,v);max=Math.max(max,v);}double range=Math.max(1,max-min);
            Path path=new Path();for(int i=0;i<history.length;i++){float x=w*i/(history.length-1f);float y=(float)(h*.82-(history[i]-min)/range*h*.62);if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(3));p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setColor(GREEN);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);if(selected>=0){float x=w*selected/(history.length-1f);p.setColor(GOLD);c.drawLine(x,0,x,h,p);p.setTextSize(dp(12));c.drawText(money(history[selected]),Math.min(x,Math.max(0,w-dp(120))),dp(18),p);}
        }
    }
    class BusinessBanner extends View {
        final Paint p=new Paint(3);final int index;
        BusinessBanner(int i){super(MainActivity.this);index=i;}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();
            p.setShader(new LinearGradient(0,0,w,h,new int[]{0xff294b78,0xff12243e},null,Shader.TileMode.CLAMP));c.drawRoundRect(new RectF(0,0,w,h),dp(12),dp(12),p);p.setShader(null);
            p.setColor(0x33ffd078);c.drawCircle(w*.78f,h*.4f,h*.34f,p);
            if(index>=5){
                p.setColor(0xff173453);
                for(int k=0;k<4;k++){float x=w*(.07f+k*.10f);float top=h*(.18f+(k%2)*.15f);c.drawRect(x,top,x+w*.08f,h*.88f,p);p.setColor(GOLD);c.drawRect(x,top,x+w*.08f,top+dp(2),p);p.setColor(0xff173453);}
                p.setColor(SAFFRON);p.setTextSize(dp(11));p.setTypeface(Typeface.DEFAULT_BOLD);c.drawText(index==8?"CLEAN ENERGY":"ENTERPRISE DISTRICT",w*.51f,h*.53f,p);return;
            }
            p.setColor(0xffe0aa58);float bx=w*.13f,by=h*.29f,bw=w*.34f; c.drawRect(bx,by,bx+bw,h*.88f,p);
            p.setColor(0xfff7d898);Path roof=new Path();roof.moveTo(bx-dp(9),by);roof.lineTo(bx+bw/2,h*.09f);roof.lineTo(bx+bw+dp(9),by);roof.close();c.drawPath(roof,p);
            p.setColor(index%2==0?SAFFRON:GOLD);for(int k=0;k<6;k++)c.drawRect(bx+k*bw/6,by,bx+(k+1)*bw/6,by+dp(7),p);
            p.setColor(0xff1a3555);for(int k=0;k<3;k++)c.drawRoundRect(new RectF(bx+dp(10)+k*bw/3,by+dp(9),bx+dp(25)+k*bw/3,h*.72f),dp(2),dp(2),p);
            p.setColor(GOLD);p.setTextSize(dp(11));p.setTypeface(Typeface.DEFAULT_BOLD);c.drawText("BHARAT • "+(index<3?"LOCAL":index<7?"GROWTH":"EMPIRE"),w*.53f,h*.53f,p);
        }
    }
    int totalShares(){int n=0;for(int x:shares)n+=x;return n;}
    /** Animated original skyline: layered parallax, golden sunset, glass towers and traffic. */
    class SkylineView extends View {
        final Paint paint=new Paint(3);
        final long started=android.os.SystemClock.uptimeMillis();
        SkylineView(){super(MainActivity.this);setContentDescription("Animated Indian city skyline at sunset");}
        void rect(Canvas c,int color,float l,float t,float r,float b){paint.setShader(null);paint.setColor(color);paint.setStyle(Paint.Style.FILL);c.drawRect(l,t,r,b,paint);}
        android.graphics.Bitmap backdrop;
        void drawBackdrop(Canvas c){
            paint.setShader(new LinearGradient(0,0,0,170,new int[]{0xff101d3e,0xff593e62,0xffe8a66b},null,Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(0,0,360,170),18,18,paint);paint.setShader(null);
            paint.setColor(0x33ffdc9a);c.drawCircle(275,52,43,paint);
            paint.setColor(0x66ffdca0);c.drawCircle(275,52,31,paint);
            paint.setColor(0xffffd99b);c.drawCircle(275,52,21,paint);
            for(int i=0;i<28;i++){float x=(i*67+17)%360;float y=(i*31+11)%95;
                paint.setColor((i%3==0)?0x88fff4cf:0x44d8e9ff);c.drawCircle(x,y,0.7f+(i%3)*0.35f,paint);}
            int[] farX={0,29,56,85,118,148,181,211,241,275,304,332};
            int[] farH={58,78,65,94,70,83,56,102,73,87,61,74};
            for(int i=0;i<farX.length;i++)rect(c,0xff293754,farX[i],170-farH[i],farX[i]+33,170);
            int[] nearX={4,40,82,122,163,205,248,292,330};
            int[] nearH={74,103,86,133,98,117,151,92,111};
            for(int i=0;i<nearX.length;i++){
                float x=nearX[i],top=170-nearH[i],bw=i==6?42:34;
                rect(c,(i%2==0)?0xff122947:0xff183354,x,top,x+bw,170);
                rect(c,0xffcc9a62,x,top,x+bw,top+2);
                for(float yy=top+9;yy<165;yy+=12)for(float xx=x+6;xx<x+bw-4;xx+=9){
                    int k=(int)(xx+yy+i*7);rect(c,(k%4==0)?0xffffce77:0xff49657e,xx,yy,xx+3,yy+5);}
            }
            // Mumbai-inspired landmark silhouette and illuminated bridge.
            paint.setColor(0xffffc877);paint.setStrokeWidth(2.2f);paint.setStyle(Paint.Style.STROKE);
            Path bridge=new Path();bridge.moveTo(0,151);bridge.cubicTo(90,131,180,153,360,139);c.drawPath(bridge,paint);
            paint.setStrokeWidth(1);for(int x=10;x<360;x+=17)c.drawLine(x,151,x,163,paint);
            paint.setStyle(Paint.Style.FILL);
            rect(c,0xff0b1a31,0,164,360,170);
        }
        @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();if(backdrop!=null){backdrop.recycle();backdrop=null;}}
        @Override protected void onDraw(Canvas actual){super.onDraw(actual);
            float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
            if(backdrop==null){backdrop=android.graphics.Bitmap.createBitmap(360,170,android.graphics.Bitmap.Config.ARGB_8888);drawBackdrop(new Canvas(backdrop));}
            Canvas c=actual;c.save();c.scale(w/360f,h/170f);paint.setShader(null);paint.setFilterBitmap(true);paint.setStyle(Paint.Style.FILL);c.drawBitmap(backdrop,0,0,paint);
            float phase=(android.os.SystemClock.uptimeMillis()-started)/1000f;
            for(int i=0;i<7;i++){
                float x=((phase*22+i*71)%410)-25;
                paint.setColor(i%2==0?0xffffd47c:0xfff08b80);
                c.drawRoundRect(new RectF(x,159+i%3,x+9,161+i%3),1,1,paint);
            }
            c.restore();
            if(isAttachedToWindow()&&getWindowVisibility()==View.VISIBLE && (android.os.Build.VERSION.SDK_INT<26 || android.animation.ValueAnimator.areAnimatorsEnabled()))postInvalidateDelayed(65);
        }
    }
    int totalOwned(){int n=0;for(int x:owned)n+=x;return n;}
    int totalProperties(){int n=0;for(int x:properties)n+=x;return n;}
    /** In-game back: closes detail screens, then returns to Home. False when already at the root. */
    boolean handleBack(){if(firstRunIntro.close())return true;if(fullMapLayer!=null)exitFullMap(true);else if(selectedTab==1&&detailBusiness>=0)closeBusiness();else if(selectedTab==2&&marketFilter==INTRADAY_FILTER){marketFilter=0;showTab(2);}else if(selectedTab==2&&stockDetail>=0)closeStock();else if(selectedTab==3&&propertyDetail>=0)closeProperty();else if(selectedTab==4&&empireView!=0){empireView=empireView==2?1:empireView==16?15:empireView==19?18:(empireView==14||empireView==15||empireView==17)?13:0;showTab(4);}else if(selectedTab==2||selectedTab==3)openEmpire(0);else if(selectedTab!=0)showTab(0);else return false;return true;}
    @Override public void onBackPressed(){if(!handleBack())super.onBackPressed();}
    /** Android 13+ (and required on Android 16 with targetSdk 36): predictive back callback instead of onBackPressed. */
    void registerBack(){if(android.os.Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,()->{if(!handleBack())moveTaskToBack(true);});}
    /** Battery saver graphics: the user's choice, or automatically when the phone's power saver is on. */
    void applyGraphics(){boolean saver=false;try{android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);saver=pm!=null&&pm.isPowerSaveMode();}catch(RuntimeException ignored){}CityView.lowPower=playerPrefs().getBoolean("lowPower",false)||saver;}
    /** Appearance: 0 = follow the system, 1 = light, 2 = dark. Chosen before any view is built. */
    int themeChoice(){return playerPrefs().getInt("theme",1);}
    void applyTheme(){int t=themeChoice();boolean dark=t==2||(t==0&&(getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES);FigmaDarkTheme.apply(dark);
        SAFFRON=FigmaDarkTheme.PRIMARY;BG=FigmaDarkTheme.BASE;PANEL=FigmaDarkTheme.SURFACE;PANEL2=FigmaDarkTheme.RAISED;GOLD=FigmaDarkTheme.PRIMARY_TEXT;WHITE=FigmaDarkTheme.TEXT;MUTED=FigmaDarkTheme.SECONDARY_TEXT;GREEN=FigmaDarkTheme.GAIN;RED=FigmaDarkTheme.LOSS;
        G_INK=FigmaDarkTheme.TEXT;G_CREAM=FigmaDarkTheme.SURFACE;G_SAFFRON=FigmaDarkTheme.PRIMARY;G_TEAL=FigmaUi.SECONDARY;}
    void chooseAppearance(int choice){if(choice==themeChoice())return;playerPrefs().edit().putInt("theme",choice).commit();save();recreate();}
    /** Dark status / navigation bar icons over the light game theme. */
    @SuppressWarnings("deprecation") void lightSystemBars(){getWindow().getDecorView();if(android.os.Build.VERSION.SDK_INT>=30){android.view.WindowInsetsController c=getWindow().getDecorView().getWindowInsetsController();if(c!=null)c.setSystemBarsAppearance(android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);}else{int f=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;if(android.os.Build.VERSION.SDK_INT>=26)f|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;getWindow().getDecorView().setSystemUiVisibility(getWindow().getDecorView().getSystemUiVisibility()|f);}}
    void buzz(View v){if(playerPrefs().getBoolean("haptics",true))v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);}
    @Override protected void onDestroy(){firstRunIntro.close();awayBonus.clear();if(managerPopupShown!=null)managerPopupShown.dismiss();if(shellLanguagePicker!=null)shellLanguagePicker.dismiss();if(pendingCloudChoice!=null){pendingCloudChoice.cancel();pendingCloudChoice=null;}super.onDestroy();if(isFinishing())Sfx.release();}
    /** Game-styled confirmation (replaces the grey system dialog). */
    void confirm(String title,String description,Runnable action){android.widget.FrameLayout tile=iconTile("check",SAFFRON,FigmaUi.PRIMARY_SOFT,64,30,20);tile.setLayoutParams(new LinearLayout.LayoutParams(dp(64),dp(64)));confirmSheet(tile,title,description,new String[0],new String[0],new int[0],"Confirm",true,SAFFRON,action);}
    /** In-game message strip just above the bottom bar (system toasts covered buttons and sheets). */
    TextView messageStrip;String toastNow,munimSeenTip="";final java.util.ArrayDeque<String> toastQueue=new java.util.ArrayDeque<>();final Runnable hideMessage=()->{if(messageStrip!=null)messageStrip.animate().alpha(0f).translationY(dp(8)).setDuration(200).withEndAction(()->{if(messageStrip!=null)messageStrip.setVisibility(View.GONE);toastNow=null;String next=toastQueue.poll();if(next!=null)handler.postDelayed(()->toast(next),120);}).start();};
    void toast(String s){if(s==null||s.isEmpty())return;android.view.ViewGroup host=findViewById(android.R.id.content);if(host==null||nav==null){if(!isFinishing())handler.postDelayed(()->{if(nav!=null)toast(s);},400);return;}
        if(s.equals(toastNow)||toastQueue.contains(s))return;if(toastNow!=null&&messageStrip!=null&&messageStrip.getVisibility()==View.VISIBLE){if(toastQueue.size()<3)toastQueue.add(s);return;}toastNow=s;
        if(messageStrip==null||messageStrip.getParent()!=host){messageStrip=FigmaUi.style(text("",13,Color.WHITE,true),FigmaUi.Style.BODY_S);messageStrip.setPadding(dp(16),dp(10),dp(16),dp(10));messageStrip.setGravity(Gravity.CENTER);messageStrip.setMaxLines(2);messageStrip.setBackground(shape(0xf01e2240,14));messageStrip.setElevation(dp(6));android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);host.addView(messageStrip,lp);}
        android.widget.FrameLayout.LayoutParams lp=(android.widget.FrameLayout.LayoutParams)messageStrip.getLayoutParams();lp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;lp.topMargin=0;lp.bottomMargin=root.getPaddingBottom()+(nav!=null&&nav.getHeight()>0?nav.getHeight():dp(64))+dp(12);lp.height=-2;messageStrip.setMinHeight(dp(40));messageStrip.setTextSize(14);messageStrip.setBackground(shape(0xf21e2240,999));lp.leftMargin=dp(24);lp.rightMargin=dp(24);messageStrip.setLayoutParams(lp);
        messageStrip.setText(s);messageStrip.setContentDescription(s);messageStrip.setVisibility(View.VISIBLE);messageStrip.setAlpha(0f);messageStrip.setTranslationY(dp(8));messageStrip.animate().alpha(1f).translationY(0).setDuration(180).start();messageStrip.announceForAccessibility(s);handler.removeCallbacks(hideMessage);handler.postDelayed(hideMessage,2600);}

    // ===== Bharat Bank: full bank-app style screen (Empire › Banking, empireView 7) =====
    static final int BANK_DEPOSIT=0,BANK_WITHDRAW=1,BANK_BORROW=2,BANK_REPAY=3;
    static final int BANK_INK=0xff1e2240;

    /** Debit card tier follows net worth, in step with the chapter milestones. */
    static final String[] CARD_NAME={"Classic","Silver","Gold","Platinum","Black","Diamond"};
    static final double[] CARD_AT={0,1e6,1e8,1e10,1e12,1e14};
    static final int[] CARD_TOP={0xff137a7f,0xff7d8796,0xffb8862b,0xff7a849b,0xff2b2b2b,0xff5b3cc4};
    static final int[] CARD_BOTTOM={0xff07393d,0xff3b4350,0xff6b450c,0xff2a2f40,0xff050505,0xff120f3a};
    static final int[] CARD_ACCENT={0xff8ff0e4,0xffffffff,0xfffff1c4,0xffe6ebf5,0xffd4af37,0xffb9f2ff};
    static final int[] CARD_GLOW={0x3329d3c2,0x33ffffff,0x40fff1c4,0x33c9d3ea,0x33d4af37,0x40b9f2ff};
    static final int[] CARD_SOFT={0xffc6ece8,0xfff2f4f7,0xfffff6dc,0xffd9dfeb,0xffbfb8a0,0xffd7d0ff};
    static int cardTier(double worth){int t=0;for(int i=0;i<CARD_AT.length;i++)if(worth>=CARD_AT[i])t=i;return t;}
    void bankScreen(){
        settle();flushFlow(null);ledger("Other changes");double credit=simulation.creditLimit(Math.max(0,assets()),level());
        add(content,backTitle(shell(ShellLanguage.Key.BHARAT_BANK),shell(ShellLanguage.Key.BACK)),12);

        // Debit-card style balance card
        android.widget.FrameLayout cardFrame=new android.widget.FrameLayout(this);
        int tier=cardTier(cash+assets());cardFrame.setBackground(gradient(CARD_TOP[tier],CARD_BOTTOM[tier],20));cardFrame.setContentDescription(CARD_NAME[tier]+" card");cardFrame.setClipToOutline(true);
        View glow=new View(this);GradientDrawable g=new GradientDrawable();g.setShape(GradientDrawable.OVAL);g.setColor(CARD_GLOW[tier]);glow.setBackground(g);
        android.widget.FrameLayout.LayoutParams gl=new android.widget.FrameLayout.LayoutParams(dp(220),dp(220),Gravity.TOP|Gravity.END);gl.topMargin=-dp(90);gl.rightMargin=-dp(70);cardFrame.addView(glow,gl);
        View glow2=new View(this);GradientDrawable g2=new GradientDrawable();g2.setShape(GradientDrawable.OVAL);g2.setColor(0x1affffff);glow2.setBackground(g2);
        android.widget.FrameLayout.LayoutParams gl2=new android.widget.FrameLayout.LayoutParams(dp(160),dp(160),Gravity.BOTTOM|Gravity.START);gl2.bottomMargin=-dp(80);gl2.leftMargin=-dp(40);cardFrame.addView(glow2,gl2);
        LinearLayout c=vertical();c.setPadding(dp(20),dp(18),dp(20),dp(18));cardFrame.addView(c,new android.widget.FrameLayout.LayoutParams(-1,-2));
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand=FigmaUi.style(text(shell(ShellLanguage.Key.BHARAT_WORDMARK),13,CARD_ACCENT[tier],true),FigmaUi.Style.LABEL_M);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));TextView tierTag=FigmaUi.style(text(CARD_NAME[tier].toUpperCase(Locale.US),11,CARD_ACCENT[tier],true),FigmaUi.Style.LABEL_S);tierTag.setLetterSpacing(.18f);LinearLayout.LayoutParams ttl=new LinearLayout.LayoutParams(-2,-2);ttl.rightMargin=dp(10);top.addView(tierTag,ttl);
        View chip=new View(this);GradientDrawable chipBg=shape(tier>=4?0xffd4af37:tier==1||tier==3?0xffd7dbe2:0xffd9a441,6);chip.setBackground(chipBg);top.addView(chip,new LinearLayout.LayoutParams(dp(34),dp(26)));
        add(c,top,18);
        add(c,FigmaUi.style(text(shell(ShellLanguage.Key.BANK_BALANCE),13,CARD_SOFT[tier],false),FigmaUi.Style.BODY_S),2);
        TextView bal=FigmaUi.style(text(money(cash),34,Color.WHITE,true),FigmaUi.Style.NUMBER_XL);bal.setTextSize(34);FigmaUi.fitWidth(bal,18);add(c,bal,8);
        TextView earn=FigmaUi.style(text(shell(ShellLanguage.Key.BANK_EARNS),12,tier==1||tier==2?0xffffffff:0xff3dd68c,true),FigmaUi.Style.LABEL_M);earn.setLetterSpacing(0);add(c,earn,18);
        LinearLayout foot=new LinearLayout(this);foot.setGravity(Gravity.BOTTOM);
        LinearLayout holder=vertical();foot.addView(holder,new LinearLayout.LayoutParams(0,-2,1));
        add(holder,FigmaUi.style(text(shell(ShellLanguage.Key.ACCOUNT_HOLDER),10,CARD_SOFT[tier],true),FigmaUi.Style.LABEL_S),2);
        add(holder,FigmaUi.style(text(companyName().toUpperCase(Locale.US),14,Color.WHITE,true),FigmaUi.Style.TITLE_S),0);
        TextView num=FigmaUi.style(text("•••• 2026",14,CARD_SOFT[tier],true),FigmaUi.Style.NUMBER_S);foot.addView(num);
        c.addView(foot);
        add(content,cardFrame,6);
        if(tier<CARD_AT.length-1)add(content,FigmaUi.style(text("Your card upgrades with your net worth · "+CARD_NAME[tier+1]+" card at "+money(CARD_AT[tier+1]),12,MUTED,false),FigmaUi.Style.BODY_S),14);else add(content,FigmaUi.style(text("Top card unlocked: the bank rolls out the red carpet",12,MUTED,false),FigmaUi.Style.BODY_S),14);

        // Credit score
        {int sc=simulation.creditScore;LinearLayout cs=vertical();cs.setPadding(dp(16),dp(14),dp(16),dp(14));GradientDrawable csb=shape(PANEL,18);csb.setStroke(dp(1),FigmaDarkTheme.BORDER);cs.setBackground(csb);
         LinearLayout ch=new LinearLayout(this);ch.setGravity(Gravity.CENTER_VERTICAL);ch.addView(FigmaUi.style(text(shell(ShellLanguage.Key.CREDIT_SCORE),11,GOLD,true),FigmaUi.Style.LABEL_S),new LinearLayout.LayoutParams(0,-2,1));int scCol=sc>=700?GREEN:sc>=600?GOLD:RED;ch.addView(FigmaUi.style(text(sc+" · "+Simulation.Bank.scoreLabel(sc),15,scCol,true),FigmaUi.Style.NUMBER_S));add(cs,ch,8);
         double f=(sc-Simulation.Bank.SCORE_MIN)/(double)(Simulation.Bank.SCORE_MAX-Simulation.Bank.SCORE_MIN);LinearLayout.LayoutParams sbl=new LinearLayout.LayoutParams(-1,dp(6));sbl.bottomMargin=dp(8);cs.addView(new FigmaUi.SegmentBar(this,new double[]{f,1-f},new int[]{scCol,FigmaUi.TINT}),sbl);
         add(cs,FigmaUi.style(text("Borrow up to "+Math.round(Simulation.Bank.creditShare(sc)*100)+"% of what you own. Repay on time: +"+Simulation.Bank.SCORE_ON_TIME+". Late: −"+Simulation.Bank.SCORE_LATE+".",12,MUTED,false),FigmaUi.Style.BODY_S),0);add(content,cs,14);}
        // Quick actions
        LinearLayout actions=new LinearLayout(this);
        bankAction(actions,"bank",shell(ShellLanguage.Key.BORROW),FigmaUi.MARKET_SOFT,FigmaUi.MARKET,()->bankSheet(BANK_BORROW,-1));
        bankAction(actions,"wallet",shell(ShellLanguage.Key.REPAY),FigmaUi.LOSS_SOFT,RED,()->bankSheet(BANK_REPAY,-1));
        add(content,actions,16);

        // Loans: up to three, each with its own balance and due time
        LinearLayout lh=new LinearLayout(this);lh.setGravity(Gravity.CENTER_VERTICAL);
        lh.addView(FigmaUi.style(text(shell(ShellLanguage.Key.YOUR_LOANS),17,WHITE,true),FigmaUi.Style.TITLE_M),new LinearLayout.LayoutParams(0,-2,1));
        lh.addView(FigmaUi.style(text(shellFormat(ShellLanguage.Key.LOAN_USED,simulation.loanCount(),Simulation.MAX_LOANS),12,MUTED,true),FigmaUi.Style.LABEL_M));add(content,lh,8);
        for(int k=0;k<Simulation.MAX_LOANS;k++){
            if(!(simulation.loanAmt[k]>0))continue;final int kk=k;boolean late=simulation.loanOver[k]==1;
            LinearLayout l=vertical();l.setPadding(dp(18),dp(16),dp(18),dp(16));GradientDrawable lb=shape(PANEL,20);lb.setStroke(dp(1),late?RED:FigmaDarkTheme.BORDER);l.setBackground(lb);
            LinearLayout h=new LinearLayout(this);h.setGravity(Gravity.CENTER_VERTICAL);h.addView(FigmaUi.style(text(shellFormat(ShellLanguage.Key.LOAN_INDEX,k+1),11,late?RED:GOLD,true),FigmaUi.Style.LABEL_S),new LinearLayout.LayoutParams(0,-2,1));
            double left=simulation.loanTime[k];String due=late?shell(ShellLanguage.Key.LOAN_OVERDUE):left<=0?shell(ShellLanguage.Key.DUE_NOW):shellFormat(ShellLanguage.Key.DUE_IN,FigmaUi.duration((long)left));h.addView(FigmaUi.style(text(due,12,late||left<=3600?RED:MUTED,true),FigmaUi.Style.LABEL_M));add(l,h,6);
            TextView owed=FigmaUi.style(text(money(simulation.loanAmt[k]),28,WHITE,true),FigmaUi.Style.NUMBER_M);owed.setTextSize(28);FigmaUi.fitWidth(owed,16);add(l,owed,2);
            add(l,FigmaUi.style(text(late?shellFormat(ShellLanguage.Key.LOAN_LATE_FEE):shellFormat(ShellLanguage.Key.LOAN_NORMAL_FEE),12,late?RED:MUTED,false),FigmaUi.Style.BODY_S),10);
            double used=late?1:1-Math.max(0,Math.min(1,left/Simulation.Bank.TERM_SECONDS));LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(6));bl.bottomMargin=dp(14);l.addView(new FigmaUi.SegmentBar(this,new double[]{used,1-used},new int[]{RED,FigmaUi.TINT}),bl);
            TextView rp=pillButton(shell(ShellLanguage.Key.PAY_BACK),SAFFRON,FigmaUi.ON_ACCENT,()->bankSheet(BANK_REPAY,kk));l.addView(rp,new LinearLayout.LayoutParams(-1,dp(48)));
            add(content,l,10);
        }
        if(simulation.loanCount()<Simulation.MAX_LOANS){
            double room=simulation.creditLeft(Math.max(0,assets()),level());
            LinearLayout o=new LinearLayout(this);o.setGravity(Gravity.CENTER_VERTICAL);o.setPadding(dp(16),dp(16),dp(16),dp(16));GradientDrawable ob=shape(FigmaUi.PRIMARY_SOFT,20);ob.setStroke(dp(1),SAFFRON);o.setBackground(ob);
            android.widget.FrameLayout ic=iconTile("bolt",SAFFRON,PANEL,52,26,16);LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(52),dp(52));il.rightMargin=dp(14);o.addView(ic,il);
            LinearLayout oc=vertical();o.addView(oc,new LinearLayout.LayoutParams(0,-2,1));
            add(oc,FigmaUi.style(text(simulation.loanCount()==0?"PRE-APPROVED LOAN":"ANOTHER LOAN",11,GOLD,true),FigmaUi.Style.LABEL_S),2);
            add(oc,FigmaUi.style(text(room>=1000?"Up to "+money(room):"Grow assets to borrow more",17,WHITE,true),FigmaUi.Style.TITLE_S),2);
            add(oc,FigmaUi.style(text("Total debt stays under half your assets · 3% a day · pay back any time",12,MUTED,false),FigmaUi.Style.BODY_S),0);
            TextView go=pillButton(shell(ShellLanguage.Key.GET_LOAN),SAFFRON,FigmaUi.ON_ACCENT,()->bankSheet(BANK_BORROW,-1));go.setMinWidth(dp(84));o.addView(go);
            add(content,o,14);
        }

        // Balances bento
        LinearLayout duo=new LinearLayout(this);
        bankStat(duo,"chart","Net worth",money(cash+assets()),false);
        bankStat(duo,"bolt",shell(ShellLanguage.Key.CREDIT_LEFT),money(simulation.creditLeft(Math.max(0,assets()),level())),true);
        add(content,duo,8);
        LinearLayout duo2=new LinearLayout(this);
        bankStat(duo2,"arrowdown","Total earned",money(ledgerTotal("ledgerIn")),false);
        bankStat(duo2,"arrowup","Total spent",money(ledgerTotal("ledgerOut")),true);
        add(content,duo2,18);

        // Transactions: every change to the balance
        add(content,FigmaUi.style(text(shell(ShellLanguage.Key.YOUR_TX),17,WHITE,true),FigmaUi.Style.TITLE_M),8);
        LinearLayout fr=new LinearLayout(this);String[] fn={"All","Income","Spending","Loans"};
        for(int k=0;k<fn.length;k++){final int kk=k;boolean on=ledgerFilter==k;TextView cv=FigmaUi.style(text(fn[k],12,on?FigmaUi.ON_ACCENT:WHITE,true),FigmaUi.Style.LABEL_M);cv.setLetterSpacing(0);cv.setGravity(Gravity.CENTER);cv.setMinHeight(dp(48));styleEnamel(cv,on?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.SECONDARY);cv.setClickable(true);cv.setContentDescription(fn[k]+" transactions");cv.setOnClickListener(x->{buzz(x);ledgerFilter=kk;ledgerLimit=30;showTab(selectedTab);});LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(0,-2,1);if(k>0)cl.leftMargin=dp(6);fr.addView(cv,cl);}
        add(content,fr,10);
        LinearLayout tx=vertical();tx.setPadding(dp(14),dp(6),dp(14),dp(6));tx.setBackground(shape(PANEL,18));
        String log=playerPrefs().getString("ledger","");int shown=0;boolean more=false;
        if(!log.isEmpty())for(String e:log.split("\n")){String[] p=e.split("\\|",5);if(p.length<5)continue;try{char ty=p[1].charAt(0);double am=Double.parseDouble(p[2]);if(!ledgerMatches(ty))continue;if(shown>=ledgerLimit){more=true;break;}ledgerRow(tx,Long.parseLong(p[0]),ty,am,Double.parseDouble(p[3]),p[4]);shown++;}catch(RuntimeException ignored){}}
        if(shown==0){TextView none=FigmaUi.style(text("Nothing here yet. Everything you earn and spend is recorded in this list.",13,MUTED,false),FigmaUi.Style.BODY_S);none.setPadding(0,dp(12),0,dp(12));tx.addView(none);}
        add(content,tx,more?10:18);
        if(more){TextView mb=pillButton("Show more",PANEL,WHITE,()->{ledgerLimit+=30;showTab(selectedTab);});add(content,mb,18);}

        // Statement
        LinearLayout st=card();add(st,FigmaUi.style(text(shell(ShellLanguage.Key.FIN_STATEMENT),15,WHITE,true),FigmaUi.Style.TITLE_S),10);
        breakdownRow(st,"Net operating income",rate(income()),WHITE);
        breakdownRow(st,"Gross receipts",money(simulation.revenueEarned),WHITE);
        breakdownRow(st,"Operating expenses",money(simulation.expensesPaid),RED);
        breakdownRow(st,"Dividends",money(simulation.dividends),GREEN);
        breakdownRow(st,"Loan interest accrued",money(simulation.interestPaid),RED);
        breakdownRow(st,"Net worth",money(cash+assets()),GOLD);
        add(content,st,8);
        TextView fine=FigmaUi.style(text(shell(ShellLanguage.Key.FICTIONAL_BANK),11,MUTED,false),FigmaUi.Style.BODY_S);fine.setGravity(Gravity.CENTER);add(content,fine,12);
    }

    void bankAction(LinearLayout row,String icon,String label,int soft,int tint,Runnable action){
        LinearLayout b=vertical();b.setGravity(Gravity.CENTER_HORIZONTAL);b.setPadding(0,dp(12),0,dp(10));GradientDrawable bg=shape(PANEL,18);bg.setStroke(dp(1),FigmaDarkTheme.BORDER);b.setBackground(bg);
        android.widget.FrameLayout circle=new android.widget.FrameLayout(this);GradientDrawable cg=new GradientDrawable();cg.setShape(GradientDrawable.OVAL);cg.setColor(soft);circle.setBackground(cg);
        circle.addView(new FigmaUi.Icon(this,icon,tint),new android.widget.FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));b.addView(circle,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView t=FigmaUi.style(text(label,12,WHITE,true),FigmaUi.Style.LABEL_M);t.setLetterSpacing(0);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-2,-2);tl.topMargin=dp(6);b.addView(t,tl);
        b.setContentDescription(label);b.setClickable(true);b.setFocusable(true);b.setOnClickListener(v->{buzz(v);action.run();});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(row.getChildCount()>0)lp.leftMargin=dp(8);row.addView(b,lp);
    }

    void bankStat(LinearLayout row,String icon,String label,String value,boolean gap){
        LinearLayout t=vertical();t.setPadding(dp(14),dp(12),dp(14),dp(12));GradientDrawable bg=shape(PANEL,18);bg.setStroke(dp(1),FigmaDarkTheme.BORDER);t.setBackground(bg);
        LinearLayout h=new LinearLayout(this);h.setGravity(Gravity.CENTER_VERTICAL);h.addView(new FigmaUi.Icon(this,icon,MUTED),new LinearLayout.LayoutParams(dp(16),dp(16)));
        TextView l=FigmaUi.style(text(label,12,MUTED,false),FigmaUi.Style.BODY_S);LinearLayout.LayoutParams ll=new LinearLayout.LayoutParams(-2,-2);ll.leftMargin=dp(6);h.addView(l,ll);add(t,h,6);
        TextView v=FigmaUi.style(text(value,17,WHITE,true),FigmaUi.Style.NUMBER_S);v.setTextSize(17);FigmaUi.fitWidth(v,11);add(t,v,0);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(gap)lp.leftMargin=dp(8);row.addView(t,lp);
    }

    boolean ledgerMatches(char type){return ledgerFilter==0||(ledgerFilter==1&&type=='I')||(ledgerFilter==2&&type=='S')||(ledgerFilter==3&&(type=='L'||type=='P'));}
    void ledgerRow(LinearLayout parent,long at,char type,double amount,double balance,String label){
        boolean in=amount>0;String icon=type=='L'?"bank":type=='P'?"wallet":in?"arrowdown":"arrowup";int tint=type=='L'?FigmaUi.MARKET:type=='P'?RED:in?GREEN:GOLD;int soft=type=='L'?FigmaUi.MARKET_SOFT:type=='P'?FigmaUi.LOSS_SOFT:in?FigmaUi.GAIN_SOFT:FigmaUi.PRIMARY_SOFT;
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(0,dp(10),0,dp(10));
        android.widget.FrameLayout ic=new android.widget.FrameLayout(this);GradientDrawable cg=new GradientDrawable();cg.setShape(GradientDrawable.OVAL);cg.setColor(soft);ic.setBackground(cg);ic.addView(new FigmaUi.Icon(this,icon,tint),new android.widget.FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));
        LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(40),dp(40));il.rightMargin=dp(12);r.addView(ic,il);
        LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        add(col,FigmaUi.style(text(label,14,WHITE,true),FigmaUi.Style.TITLE_S),2);
        add(col,FigmaUi.style(text(new java.text.SimpleDateFormat("d MMM, h:mm a",Locale.US).format(new java.util.Date(at))+" · balance "+money(balance),11,MUTED,false),FigmaUi.Style.BODY_S),0);
        TextView a=FigmaUi.style(text((in?"+ ":"− ")+money(Math.abs(amount)),14,in?GREEN:RED,true),FigmaUi.Style.NUMBER_S);LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(-2,-2);al.leftMargin=dp(8);r.addView(a,al);
        if(parent.getChildCount()>0){View rule=new View(this);rule.setBackgroundColor(FigmaDarkTheme.BORDER);parent.addView(rule,new LinearLayout.LayoutParams(-1,1));}
        parent.addView(r);
    }

    // ===== Bank ledger: every change to the balance, newest first =====
    static final int LEDGER_MAX=200;
    /** Start the ledger at the loaded balance. Old saves had a separate savings pot: it moves into the balance. */
    void ledgerStart(){ledgerMark=cash;pendingFlow=0;double sv=simulation.takeSavings();if(sv>0){cash=Simulation.safe(cash+sv);ledger("Savings moved into your bank balance");}}
    /** Income, rent, dividends and running costs as the game runs. They are merged into one row a minute so the list stays readable; time away is its own row. */
    void ledgerFlow(double amount,boolean away){
        if(amount==0||Double.isNaN(amount)||Double.isInfinite(amount))return;
        if(away){flushFlow(null);ledgerMark=Simulation.safe(ledgerMark+amount);addRow(amount>0?'I':'S',amount,ledgerMark,amount>0?"Earned while you were away":"Costs while you were away");return;}
        if(pendingFlow==0)pendingSince=System.currentTimeMillis();
        ledgerMark=Simulation.safe(ledgerMark+amount);pendingFlow+=amount;
        if(System.currentTimeMillis()-pendingSince>=60000)flushFlow(null);
    }
    void flushFlow(String label){if(pendingFlow==0)return;double a=pendingFlow;pendingFlow=0;addRow(a>0?'I':'S',a,ledgerMark,label!=null?label:a>0?"Business, rent and dividend income":"Running costs");}
    /** Record whatever changed the balance since the last entry under one label. Type L is a loan received, P a loan payment. */
    void ledger(char type,String label){flushFlow(null);double d=Simulation.safe(cash)-ledgerMark;if(!(Math.abs(d)>=.005))return;ledgerMark=Simulation.safe(cash);addRow(type=='X'?(d>0?'I':'S'):type,d,ledgerMark,label);}
    void ledger(String label){ledger('X',label);}
    void addRow(char type,double amount,double balance,String label){
        if(!(Math.abs(amount)>=.005))return;
        if(settlingSales){queueSalesRow(()->addRow(type,amount,balance,label));return;}
        android.content.SharedPreferences p=playerPrefs();String log=p.getString("ledger","");
        StringBuilder b=new StringBuilder().append(System.currentTimeMillis()).append('|').append(type).append('|').append(amount).append('|').append(balance).append('|').append(label.replace('|',' ').replace('\n',' '));
        int n=1;if(!log.isEmpty())for(String e:log.split("\n")){if(++n>LEDGER_MAX)break;b.append('\n').append(e);}
        double in=ledgerTotal("ledgerIn"),out=ledgerTotal("ledgerOut");if(amount>0&&type!='L')in+=amount;else if(amount<0&&type!='P')out-=amount;
        p.edit().putString("ledger",b.toString()).putString("ledgerIn",Double.toString(in)).putString("ledgerOut",Double.toString(out)).apply();
    }
    void queueSalesRow(Runnable row){
        if(settlementRows.size()>=LEDGER_MAX)settlementRows.remove(0);
        settlementRows.add(row);
    }
    double ledgerTotal(String key){try{return Double.parseDouble(playerPrefs().getString(key,"0"));}catch(RuntimeException e){return 0;}}

    /** Bottom sheet with ₹ presets, a live preview and one confirm button. */
    void bankSheet(int kind){bankSheet(kind,-1);}
    /** loan is the loan to pay back (0 to 2), or -1 for the overdue and soonest-due loans first. */
    android.app.Dialog bankSheet(int kind,int loan){
        settle();flushFlow(null);final boolean borrow=kind==BANK_BORROW;double room=simulation.creditLeft(Math.max(0,assets()),level());
        if(borrow&&simulation.loanCount()>=Simulation.MAX_LOANS){toast(shell(ShellLanguage.Key.LOAN_LIMIT) );return null;}
        if(!borrow&&simulation.debt<=0){toast(shell(ShellLanguage.Key.NO_LOAN) );return null;}
        final boolean one=loan>=0&&loan<Simulation.MAX_LOANS;final double owedNow=one?simulation.loanAmt[loan]:simulation.debt;
        if(!borrow&&owedNow<=0){toast(shell(ShellLanguage.Key.ALREADY_PAID) );return null;}
        final double max=borrow?room:Math.min(owedNow,cash);
        final String verb=borrow?shell(ShellLanguage.Key.BORROW):shell(ShellLanguage.Key.REPAY);
        String title=borrow?shell(ShellLanguage.Key.TAKE_LOAN):one?shellFormat(ShellLanguage.Key.REPAY_INDEX,loan+1):shell(ShellLanguage.Key.REPAY_LOANS);
        String sub=borrow?shellFormat(ShellLanguage.Key.BORROW_TERMS,money(room)):shellFormat(ShellLanguage.Key.REPAY_TERMS,money(owedNow),money(cash));
        double[] presets=borrow?new double[]{5000,25000,100000}:new double[]{1000,10000,100000};
        // Open on an amount the player can actually use: the first preset within the limit, else the limit itself.
        double start=Math.floor(Math.max(0,max)*100)/100;for(double pv:presets)if(pv<=max+1e-6){start=pv;break;}
        final double[] amount={start>0?start:presets[0]};
        android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout s=vertical();s.setGravity(Gravity.CENTER_HORIZONTAL);s.setPadding(dp(20),dp(10),dp(20),dp(22));
        View handle=new View(this);handle.setBackground(shape(FigmaDarkTheme.dark?0xff9c7658:0xffbf9260,3));LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(dp(36),dp(4));hl.bottomMargin=dp(16);s.addView(handle,hl);
        TextView t=FigmaUi.style(text(title,20,WHITE,true),FigmaUi.Style.TITLE_M);sheetTitle(t,22);s.addView(t,new LinearLayout.LayoutParams(-1,-2));
        TextView st=FigmaUi.style(text(sub,13,MUTED,false),FigmaUi.Style.BODY_S);st.setGravity(Gravity.CENTER);LinearLayout.LayoutParams stl=new LinearLayout.LayoutParams(-1,-2);stl.topMargin=dp(4);stl.bottomMargin=dp(18);s.addView(st,stl);
        final TextView big=FigmaUi.style(text(money(amount[0]),40,WHITE,true),FigmaUi.Style.NUMBER_XL);big.setTextSize(40);big.setGravity(Gravity.CENTER);s.addView(big,new LinearLayout.LayoutParams(-1,-2));
        final TextView after=FigmaUi.style(text("",13,MUTED,false),FigmaUi.Style.BODY_S);after.setGravity(Gravity.CENTER);LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(-1,-2);al.topMargin=dp(4);al.bottomMargin=dp(16);s.addView(after,al);
        LinearLayout chips=new LinearLayout(this);s.addView(chips,new LinearLayout.LayoutParams(-1,-2));
        final java.util.List<TextView> chipViews=new java.util.ArrayList<>();
        final TextView confirm=pillButton(verb,SAFFRON,FigmaUi.ON_ACCENT,()->{});
        final Runnable refresh=()->{double a=amount[0];boolean ok=a>0&&a<=max+1e-6;big.setText(money(a));
            String preview=borrow?shellFormat(ShellLanguage.Key.REPAY_PREVIEW,money(a*(1+Simulation.Bank.LOAN_DAILY))):shellFormat(ShellLanguage.Key.OWED_AFTER,money(Math.max(0,owedNow-a)));
            after.setText(ok?preview:(max<=0?(borrow?shell(ShellLanguage.Key.NO_CREDIT):shell(ShellLanguage.Key.NO_REPAY_CASH)):shellFormat(ShellLanguage.Key.MAX_AVAILABLE,money(max))));after.setTextColor(ok?MUTED:RED);
            confirm.setText(verb+" "+money(a));confirm.setEnabled(ok);
            for(TextView cv:chipViews){boolean sel=cv.getTag()!=null&&Math.abs((Double)cv.getTag()-a)<0.005;styleEnamel(cv,sel?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.SECONDARY);cv.setAlpha(cv.getTag()!=null&&(Double)cv.getTag()>max+1e-6?.4f:1f);}};
        java.util.List<Double> values=new java.util.ArrayList<>();java.util.List<String> labels=new java.util.ArrayList<>();
        for(double p:presets){values.add(p);labels.add(money(p));}
        values.add(Math.floor(Math.max(0,max)*100)/100);labels.add(shellFormat(!borrow&&max>=owedNow-1e-6?ShellLanguage.Key.LOAN_FULL:borrow?ShellLanguage.Key.LOAN_MAX:ShellLanguage.Key.LOAN_ALL,money(Math.max(0,max))));
        for(int k=0;k<values.size();k++){final double v=values.get(k);TextView cv=FigmaUi.style(text(labels.get(k),12,WHITE,true),FigmaUi.Style.LABEL_M);cv.setLetterSpacing(0);cv.setGravity(Gravity.CENTER);cv.setSingleLine(true);cv.setMinHeight(dp(40));cv.setPadding(dp(6),0,dp(6),0);cv.setTag(v);FigmaUi.fitWidth(cv,9);
            cv.setClickable(true);cv.setOnClickListener(x->{buzz(x);amount[0]=v;refresh.run();});LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(0,-2,k==values.size()-1?1.4f:1f);if(k>0)cl.leftMargin=dp(6);chips.addView(cv,cl);chipViews.add(cv);}
        confirm.setOnClickListener(v->{if(!v.isEnabled())return;buzz(v);if(bankDo(kind,amount[0],loan))d.dismiss();});
        LinearLayout.LayoutParams cfl=new LinearLayout.LayoutParams(-1,dp(52));cfl.topMargin=dp(18);s.addView(confirm,cfl);
        TextView cancel=sheetDismiss(shell(ShellLanguage.Key.CANCEL),d::dismiss);LinearLayout.LayoutParams xl=new LinearLayout.LayoutParams(-1,-2);xl.topMargin=dp(6);s.addView(cancel,xl);
        refresh.run();
        showEnamelSheet(d,s,false);return d;
    }

    boolean bankDo(int kind,double amount){return bankDo(kind,amount,-1);}
    boolean bankDo(int kind,double amount,int loan){
        settle();flushFlow(null);boolean ok;double moved=amount;
        if(kind==BANK_BORROW){int slot=-1;for(int k=0;k<Simulation.MAX_LOANS&&slot<0;k++)if(!(simulation.loanAmt[k]>0))slot=k;ok=simulation.borrow(amount,Math.max(0,assets()),level());if(ok){if(INTRADAY_ENABLED)intraday=intraday.limit(cash);cash=Simulation.safe(cash+amount);ledger('L',"Loan "+(slot+1)+" received");}}
        else{boolean one=loan>=0&&loan<Simulation.MAX_LOANS;double owe=one?simulation.loanAmt[loan]:simulation.debt;if(amount>=owe*.995-.01)amount=owe;/* 'Full' means the whole loan, including interest that ticked while the sheet was open */moved=one?simulation.repayLoan(loan,amount,cash):simulation.repay(amount,cash);cash=Simulation.safe(cash-moved);ok=moved>0;if(ok)ledger('P',one?"Loan "+(loan+1)+" repayment":"Loan repayment");}
        if(!ok){toast(shell(ShellLanguage.Key.TX_UNAVAILABLE));return false;}
        Sfx.play(Sfx.COIN);if(kind==BANK_REPAY&&simulation.debt<=0)toast(shell(ShellLanguage.Key.LOANS_REPAID));
        complete(4);return true;
    }

    boolean dailyMissionMet(int index){
        if(index==0)return totalOwned()>=5;
        if(index==1){for(int n:simulation.upgrades)if(n>=3)return true;return false;}
        return index==2&&cash>=10000;
    }
    /** Stage reward and day's claim bit; never acknowledge a claim not written to disk. */
    boolean claimDailyMission(int index,int renderedDay,String title){
        long now=System.currentTimeMillis();
        int today=(int)(now/86400000L);
        int nextMask=DailyMissionClaim.nextMask(index,renderedDay,today,simulation.missionDay,simulation.missionMask,dailyMissionMet(index));
        if(nextMask<0){
            if(renderedDay!=today&&selectedTab==4&&empireView==3)showTab(4);
            return false;
        }
        if(cloudRestoring||settlingSales){toast(shell(ShellLanguage.Key.MISSION_SAVE_FAILED));return false;}
        double reward=missionReward(),nextCash=Simulation.safe(cash+reward),nextXp=Economy.balance(xp+50,0);
        java.util.Map<String,Object> staged=snapshot();
        staged.put("cash",Double.doubleToRawLongBits(nextCash));staged.put("xp",Double.doubleToRawLongBits(nextXp));
        staged.put("missionDay",today);staged.put("missionMask",nextMask);
        if(!saveStore.save(staged,now)){toast(shell(ShellLanguage.Key.MISSION_SAVE_FAILED));return false;}
        simulation.missionDay=today;simulation.missionMask=nextMask;cash=nextCash;xp=nextXp;
        lastDiskSave=now;recordClock(lastSaved);saveFailureShown=false;saveAfterSales=false;
        savedSalesRows();ledger("Daily mission reward");cloudUpload(false);
        if(selectedTab==4&&empireView==3)showTab(4);
        rewardReveal("DAILY MISSION COMPLETE",title,reward,"+50 XP",CityArt.MUNIM_CHEER);
        return true;
    }

    private double[] milestoneValues(){
        int businesses=totalOwned();
        return new double[]{businesses,businesses,totalShares(),totalProperties(),cash+assets()};
    }
    /** The award marker and its money/XP must reach disk before success can be displayed. */
    boolean claimMilestone(int index,String title){
        if(index<0||index>=MilestoneClaim.COUNT)return false;
        int nextMask=MilestoneClaim.nextMask(index,rewardMask,milestoneValues()[index]);
        if(nextMask<0)return false;
        if(cloudRestoring||settlingSales){toast(shell(ShellLanguage.Key.MILESTONE_SAVE_FAILED));return false;}
        long now=System.currentTimeMillis();
        double reward=MilestoneClaim.reward(index);
        double nextCash=Simulation.safe(cash+reward),nextXp=Economy.balance(xp+MilestoneClaim.XP,0);
        java.util.Map<String,Object> staged=snapshot();
        staged.put("cash",Double.doubleToRawLongBits(nextCash));
        staged.put("xp",Double.doubleToRawLongBits(nextXp));
        staged.put("rewardMask",nextMask);
        if(!saveStore.save(staged,now)){toast(shell(ShellLanguage.Key.MILESTONE_SAVE_FAILED));return false;}
        rewardMask=nextMask;cash=nextCash;xp=nextXp;
        lastDiskSave=now;recordClock(lastSaved);saveFailureShown=false;saveAfterSales=false;
        savedSalesRows();ledger("Milestone reward");cloudUpload(false);
        if(selectedTab==4)showTab(4);
        rewardReveal("MILESTONE UNLOCKED",title,reward,"+"+MilestoneClaim.XP+" XP",CityArt.MUNIM_CHEER);
        return true;
    }

    // ===== Missions & awards: bento grid (empireView 3) =====
    void missionsBento(){
        int day=utcDay();if(simulation.missionDay<day){simulation.missionDay=day;simulation.missionMask=0;}
        int employees=0;for(int n:simulation.upgrades)employees=Math.max(employees,n);
        final String[] names={"Own five businesses","Upgrade a shop to level 3","Have ₹10,000 in cash"};
        double[] have={totalOwned(),employees,cash},need={5,3,10000};
        String[] icons={"store","trend","bank"};String[] units={"businesses","levels",""};
        int done=0,ready=0;for(int i=0;i<3;i++){if((simulation.missionMask&(1<<i))!=0)done++;else if(have[i]>=need[i])ready++;}
        long left=Math.max(0,(long)(day+1)*86400L-System.currentTimeMillis()/1000);

        // Hero tile
        LinearLayout hero=new LinearLayout(this);hero.setGravity(Gravity.CENTER_VERTICAL);hero.setPadding(dp(18),dp(16),dp(18),dp(16));GradientDrawable hb=shape(FigmaUi.PRIMARY_SOFT,22);hb.setStroke(dp(1),SAFFRON);hero.setBackground(hb);
        LinearLayout hc=vertical();hero.addView(hc,new LinearLayout.LayoutParams(0,-2,1));
        add(hc,FigmaUi.style(text("TODAY",11,GOLD,true),FigmaUi.Style.LABEL_S),4);
        TextView ht=FigmaUi.style(text(done==3?"All missions done!":done+" of 3 missions done",20,WHITE,true),FigmaUi.Style.TITLE_M);ht.setTextSize(20);add(hc,ht,4);
        add(hc,FigmaUi.style(text((ready>0?ready+" ready to claim · ":"")+"New missions in "+FigmaUi.duration(left),12,MUTED,false),FigmaUi.Style.BODY_S),0);
        final float frac=done/3f;View ring=new View(this){final android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(android.graphics.Canvas c){float w=getWidth(),h=getHeight(),sw=dp(7),rr=Math.min(w,h)/2-sw;android.graphics.RectF o=new android.graphics.RectF(w/2-rr,h/2-rr,w/2+rr,h/2+rr);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(sw);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setColor(FigmaUi.TINT);c.drawArc(o,0,360,false,p);p.setColor(SAFFRON);if(frac>0)c.drawArc(o,-90,360*frac,false,p);
                p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(WHITE);p.setTypeface(FigmaUi.bold());p.setTextSize(dp(17));p.setTextAlign(android.graphics.Paint.Align.CENTER);c.drawText((int)(frac*3+.01)+"/3",w/2,h/2+dp(6),p);}};
        ring.setContentDescription(done+" of 3 missions done");hero.addView(ring,new LinearLayout.LayoutParams(dp(72),dp(72)));
        add(content,hero,10);

        // Missions: one tall tile + two stacked tiles
        LinearLayout grid=new LinearLayout(this);
        View big=missionTile(0,names,have,need,icons,units,true,day);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(0,-1,1);grid.addView(big,bl);
        LinearLayout stack=vertical();LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(0,-2,1);sl.leftMargin=dp(10);grid.addView(stack,sl);
        add(stack,missionTile(1,names,have,need,icons,units,false,day),10);add(stack,missionTile(2,names,have,need,icons,units,false,day),0);
        add(content,grid,20);

        // Milestones
        String[] mNames={"First Entrepreneur","Local Business Owner","Rising Investor","Property Baron","Crorepati"};
        String[] mDesc={"Open your first business","Own five businesses","Own 25 stock shares","Buy your first property","Reach ₹1 crore net worth"};
        String[] mIcons={"store","building","trend","home","crown"};
        double[] mHave=milestoneValues();double worth=mHave[4];
        double[] mNeed=new double[MilestoneClaim.COUNT];
        for(int i=0;i<mNeed.length;i++)mNeed[i]=MilestoneClaim.goal(i);
        int claimed=0;for(int i=0;i<5;i++)if((rewardMask&(1<<i))!=0)claimed++;
        LinearLayout mh=new LinearLayout(this);mh.setGravity(Gravity.CENTER_VERTICAL);mh.addView(FigmaUi.style(text("Milestones",17,WHITE,true),FigmaUi.Style.TITLE_M),new LinearLayout.LayoutParams(0,-2,1));
        mh.addView(FigmaUi.style(text(claimed+" of 5 claimed",12,MUTED,true),FigmaUi.Style.LABEL_M));add(content,mh,10);
        java.util.List<Integer> claimable=new java.util.ArrayList<>(),rest=new java.util.ArrayList<>();
        for(int i=0;i<4;i++){boolean got=(rewardMask&(1<<i))!=0;if(!got&&mHave[i]>=mNeed[i])claimable.add(i);else rest.add(i);}
        boolean bigReady=(rewardMask&(1<<4))==0&&mHave[4]>=mNeed[4];if(bigReady)claimable.add(4);
        for(int i:claimable)add(content,milestoneTile(i,mNames,mDesc,mIcons,mHave,mNeed,true),10);
        for(int k=0;k<rest.size();k+=2){LinearLayout row=new LinearLayout(this);row.addView(milestoneTile(rest.get(k),mNames,mDesc,mIcons,mHave,mNeed,false),new LinearLayout.LayoutParams(0,-1,1));
            if(k+1<rest.size()){LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(0,-1,1);rl.leftMargin=dp(10);row.addView(milestoneTile(rest.get(k+1),mNames,mDesc,mIcons,mHave,mNeed,false),rl);}
            else{LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(0,-1,1);rl.leftMargin=dp(10);row.addView(new View(this),rl);}
            add(content,row,10);}
        if(!bigReady)add(content,crorepatiTile(MilestoneClaim.reward(4),worth,(rewardMask&(1<<4))!=0),12);
    }

    View missionTile(int i,String[] names,double[] have,double[] need,String[] icons,String[] units,boolean tall,int renderedDay){
        final int j=i;boolean got=(simulation.missionMask&(1<<i))!=0,ready=!got&&have[i]>=need[i];
        LinearLayout t=vertical();t.setPadding(dp(14),dp(14),dp(14),dp(14));GradientDrawable bg=shape(ready?FigmaUi.PRIMARY_SOFT:PANEL,20);bg.setStroke(dp(1),ready?SAFFRON:FigmaDarkTheme.BORDER);t.setBackground(bg);
        LinearLayout h=new LinearLayout(this);h.setGravity(Gravity.CENTER_VERTICAL);h.addView(iconTile(got?"check":icons[i],got?GREEN:ready?SAFFRON:GOLD,got?FigmaUi.GAIN_SOFT:ready?PANEL:FigmaUi.PRIMARY_SOFT,tall?44:36,tall?22:18,12),new LinearLayout.LayoutParams(dp(tall?44:36),dp(tall?44:36)));
        View sp=new View(this);h.addView(sp,new LinearLayout.LayoutParams(0,1,1));
        TextView rw=FigmaUi.style(text(money(missionReward()),12,got?MUTED:GOLD,true),FigmaUi.Style.NUMBER_S);h.addView(rw);add(t,h,tall?14:10);
        TextView nm=FigmaUi.style(text(names[i],tall?17:14,WHITE,true),FigmaUi.Style.TITLE_S);nm.setTextSize(tall?17:14);add(t,nm,6);
        double f=Math.max(0,Math.min(1,have[i]/need[i]));String prog=i==2?money(Math.min(have[i],need[i]))+" / "+money(need[i]):(int)Math.min(have[i],need[i])+" / "+(int)need[i]+" "+units[i];
        if(tall){TextView pct=FigmaUi.style(text((int)Math.round(f*100)+"%",32,got?GREEN:WHITE,true),FigmaUi.Style.NUMBER_M);pct.setTextSize(32);add(t,pct,2);}
        add(t,FigmaUi.style(text(got?"Collected · +50 XP":prog,12,MUTED,false),FigmaUi.Style.BODY_S),8);
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(6));bl.bottomMargin=dp(ready||tall?12:0);t.addView(new FigmaUi.SegmentBar(this,new double[]{got?1:f,got?0:1-f},new int[]{got?GREEN:SAFFRON,FigmaUi.TINT}),bl);
        if(tall&&!ready){View fill=new View(this);t.addView(fill,new LinearLayout.LayoutParams(-1,0,1));add(t,FigmaUi.style(text(got?"Come back tomorrow for new missions":"Reward "+money(missionReward())+" · +50 XP",12,got?MUTED:GOLD,true),FigmaUi.Style.LABEL_M),0);}
        if(ready){if(tall){View fill=new View(this);t.addView(fill,new LinearLayout.LayoutParams(-1,0,1));}
            TextView claim=pillButton("CLAIM "+money(missionReward()),SAFFRON,FigmaUi.ON_ACCENT,()->claimDailyMission(j,renderedDay,names[j]));
            claim.setMinWidth(0);t.addView(claim,new LinearLayout.LayoutParams(-1,dp(44)));}
        t.setContentDescription(names[i]+(got?", collected":ready?", ready to claim":", in progress"));
        return t;
    }

    View milestoneTile(int i,String[] names,String[] desc,String[] icons,double[] have,double[] need,boolean wide){
        final int j=i;boolean got=(rewardMask&(1<<i))!=0,ready=!got&&have[i]>=need[i];
        LinearLayout t=vertical();t.setPadding(dp(14),dp(14),dp(14),dp(14));GradientDrawable bg=shape(ready?FigmaUi.PRIMARY_SOFT:PANEL,20);bg.setStroke(dp(1),ready?SAFFRON:FigmaDarkTheme.BORDER);t.setBackground(bg);
        t.setContentDescription(names[i]+(got?", claimed":ready?", ready to claim":", in progress"));
        LinearLayout h=new LinearLayout(this);h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(iconTile(got?"check":ready?"trophy":icons[i],got?GREEN:ready?SAFFRON:MUTED,got?FigmaUi.GAIN_SOFT:ready?PANEL:PANEL2,36,18,12),new LinearLayout.LayoutParams(dp(36),dp(36)));
        if(wide){LinearLayout hc=vertical();LinearLayout.LayoutParams hcl=new LinearLayout.LayoutParams(0,-2,1);hcl.leftMargin=dp(12);h.addView(hc,hcl);add(hc,FigmaUi.style(text("MILESTONE UNLOCKED",10,GOLD,true),FigmaUi.Style.LABEL_S),2);add(hc,FigmaUi.style(text(names[i],16,WHITE,true),FigmaUi.Style.TITLE_S),0);
            h.addView(FigmaUi.style(text(money(MilestoneClaim.reward(i)),18,GOLD,true),FigmaUi.Style.NUMBER_S));add(t,h,12);
            TextView claim=pillButton("CLAIM REWARD · "+money(MilestoneClaim.reward(i)),SAFFRON,FigmaUi.ON_ACCENT,()->claimMilestone(j,names[j]));
            t.addView(claim,new LinearLayout.LayoutParams(-1,dp(46)));return t;}
        View sp=new View(this);h.addView(sp,new LinearLayout.LayoutParams(0,1,1));h.addView(FigmaUi.style(text(got?"Claimed":money(MilestoneClaim.reward(i)),12,got?GREEN:GOLD,true),FigmaUi.Style.NUMBER_S));add(t,h,12);
        add(t,FigmaUi.style(text(names[i],14,got?MUTED:WHITE,true),FigmaUi.Style.TITLE_S),2);
        TextView ds=FigmaUi.style(text(desc[i],12,MUTED,false),FigmaUi.Style.BODY_S);add(t,ds,10);
        View fill=new View(this);t.addView(fill,new LinearLayout.LayoutParams(-1,0,1));
        double f=got?1:Math.max(0,Math.min(1,have[i]/need[i]));t.addView(new FigmaUi.SegmentBar(this,new double[]{f,1-f},new int[]{got?GREEN:SAFFRON,FigmaUi.TINT}),new LinearLayout.LayoutParams(-1,dp(5)));
        TextView pr=FigmaUi.style(text(got?"Done":(int)Math.min(have[i],need[i])+" / "+(int)need[i],11,MUTED,true),FigmaUi.Style.LABEL_S);LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(-2,-2);pl.topMargin=dp(5);t.addView(pr,pl);
        return t;
    }

    View crorepatiTile(double prize,double worth,boolean got){
        android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.setBackground(shape(BANK_INK,22));f.setClipToOutline(true);
        View glow=new View(this);GradientDrawable g=new GradientDrawable();g.setShape(GradientDrawable.OVAL);g.setColor(0x33f29f05);glow.setBackground(g);android.widget.FrameLayout.LayoutParams gl=new android.widget.FrameLayout.LayoutParams(dp(180),dp(180),Gravity.END|Gravity.CENTER_VERTICAL);gl.rightMargin=-dp(60);f.addView(glow,gl);
        LinearLayout t=vertical();t.setPadding(dp(18),dp(16),dp(18),dp(16));f.addView(t,new android.widget.FrameLayout.LayoutParams(-1,-2));
        LinearLayout h=new LinearLayout(this);h.setGravity(Gravity.CENTER_VERTICAL);h.addView(new FigmaUi.Icon(this,"crown",0xfff5b947),new LinearLayout.LayoutParams(dp(26),dp(26)));
        LinearLayout hc=vertical();LinearLayout.LayoutParams hcl=new LinearLayout.LayoutParams(0,-2,1);hcl.leftMargin=dp(10);h.addView(hc,hcl);
        add(hc,FigmaUi.style(text("THE BIG GOAL",10,0xfff5b947,true),FigmaUi.Style.LABEL_S),2);add(hc,FigmaUi.style(text("Crorepati",20,Color.WHITE,true),FigmaUi.Style.TITLE_M),0);
        h.addView(FigmaUi.style(text(got?"Claimed":money(prize),16,got?0xff3dd68c:0xfff5b947,true),FigmaUi.Style.NUMBER_S));add(t,h,12);
        double fr=got?1:Math.max(0,Math.min(1,worth/10000000));add(t,FigmaUi.style(text(got?"You made it — ₹1 crore net worth":"Net worth "+money(worth)+" of ₹1 crore",12,0xffc9cbe0,false),FigmaUi.Style.BODY_S),8);
        t.addView(new FigmaUi.SegmentBar(this,new double[]{fr,1-fr},new int[]{0xfff5b947,0x33ffffff}),new LinearLayout.LayoutParams(-1,dp(8)));
        return f;
    }


    /** Home: the one-time Starter Pack, shown in the first 3 days only. */
    void starterCard(){if(!starterOffer()||totalOwned()<1)return;long first=playerPrefs().getLong("firstSeen",System.currentTimeMillis());long left=Math.max(0,first+Shop.STARTER_WINDOW_MS-System.currentTimeMillis());
        LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(14),dp(13),dp(13),dp(13));GradientDrawable bg=shape(FigmaUi.PRIMARY_SOFT,16);bg.setStroke(dp(1),SAFFRON);c.setBackground(bg);
        LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(40),dp(40));il.rightMargin=dp(12);c.addView(iconTile("gift",SAFFRON,FigmaUi.TINT,40,22,12),il);LinearLayout col=vertical();c.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        add(col,FigmaUi.style(text("STARTER PACK · ENDS IN "+FigmaUi.duration(left/1000+1).toUpperCase(Locale.US),10,GOLD,true),FigmaUi.Style.LABEL_S),2);add(col,FigmaUi.style(text("2× income for 24 h + a 4th hustle slot",14,WHITE,true),FigmaUi.Style.TITLE_S),1);add(col,FigmaUi.style(text("One time only, plus a gold avatar frame",11,MUTED,false),FigmaUi.Style.BODY_S),0);
        TextView go=pillButton(priceOf(Shop.STARTER),SAFFRON,FigmaUi.ON_ACCENT,()->buyPack(Shop.STARTER));go.setContentDescription("Buy the Starter Pack for "+priceOf(Shop.STARTER));LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-2,dp(44));gl.leftMargin=dp(8);c.addView(go,gl);c.setOnClickListener(v->openEmpire(8));add(content,c,12);}

    // ===== Game-first redesign (v0.9): Home dock + city HUD, illustrated business catalog, Empire headquarters =====
    /** Home panel under the dock: 0 hustles, 1 earn (video, boost, starter). */
    int homePanel=0;
    static final int[] IND_COLOR={0xffff8a3d,0xff19a7a0,0xffe2475a,0xff3d7bff,0xff8a5cf6,0xff4f46e5,0xff22a35a,0xffd99a1e,0xff10b981,0xff0ea5e9};
    static int shade(int c,float f){return Color.rgb(Math.min(255,(int)(Color.red(c)*f)),Math.min(255,(int)(Color.green(c)*f)),Math.min(255,(int)(Color.blue(c)*f)));}
    static int tint(int c,float t){return Color.rgb((int)(Color.red(c)+(255-Color.red(c))*t),(int)(Color.green(c)+(255-Color.green(c))*t),(int)(Color.blue(c)+(255-Color.blue(c))*t));}
    GradientDrawable gradient(int top,int bottom,float radius){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});g.setCornerRadius(radius);return g;}
    /** Press feedback that never delays the action (the screen may rebuild right after). */
    void pressPop(View v){if(!CityView.animations)return;v.setScaleX(.94f);v.setScaleY(.94f);v.animate().scaleX(1f).scaleY(1f).setDuration(160).start();}
    View badge(String label){TextView b=gameText(label,11,Color.WHITE,true);b.setGravity(Gravity.CENTER);b.setMinWidth(dp(20));b.setPadding(dp(5),dp(2),dp(5),dp(2));GradientDrawable g=shape(0xffe5383b,999);g.setStroke(dp(2),Color.WHITE);b.setBackground(g);b.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return b;}
    int readyHustles(){long now=System.currentTimeMillis();int n=0;for(int k=0;k<Hustle.MAX_SLOTS;k++)if(simulation.hustle.ready(k,now))n++;return n;}

    /** City HUD: next-city progress ribbon over the bottom of the city. */
    void cityHud(android.widget.FrameLayout f){if(!CityTravelPreview.ENABLED)return;double worth=cash+assets();int city=Math.max(simulation.city,Simulation.Progression.cityFor(worth));if(city>=Simulation.Progression.CITIES.length-1)return;double from=CHAPTER_AT[city],to=CHAPTER_AT[Math.min(CHAPTER_AT.length-1,city+1)];double frac=Math.max(0,Math.min(1,(worth-from)/Math.max(1,to-from)));
        LinearLayout pill=vertical();pill.setPadding(dp(12),dp(8),dp(12),dp(9));pill.setBackground(gamePanel(14));pill.setAlpha(.95f);LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.addView(new FigmaUi.Icon(this,"pin",G_SAFFRON),new LinearLayout.LayoutParams(dp(16),dp(16)));TextView t=gameText("Next city: "+Simulation.Progression.CITIES[city+1]+" · "+Math.round(frac*100)+"%",12,G_INK,true);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-2,-2);tl.leftMargin=dp(5);row.addView(t,tl);pill.addView(row);
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(dp(150),dp(6));bl.topMargin=dp(6);pill.addView(new FigmaUi.SegmentBar(this,new double[]{frac,1-frac},new int[]{G_SAFFRON,0x33000000}),bl);pill.setContentDescription("Next city "+Simulation.Progression.CITIES[city+1]+", "+Math.round(frac*100)+" percent. Opens Empire");pill.setClickable(true);pill.setOnClickListener(v->{buzz(v);showTab(4);});
        android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START);lp.setMargins(dp(10),0,0,dp(12));f.addView(pill,lp);}

    /** Home dock: four big game buttons; Hustles and Earn open their panel right below. */
    void homeDock(){hustleTickers.clear();
        LinearLayout dock=new LinearLayout(this);dock.setTag("firstSessionHustles");dock.setGravity(Gravity.CENTER);dock.setPadding(dp(4),dp(10),dp(4),dp(8));GradientDrawable db=shape(PANEL,20);db.setStroke(dp(1),FigmaDarkTheme.BORDER);dock.setBackground(db);
        int vids=videosUsedToday()<VIDEO_PER_DAY&&videoWaitMs()==0?1:0;
        dockButton(dock,"ic_hustles",ShellLanguage.Key.HOME_HUSTLES,readyHustles(),false,
            ()->{if(preKirana()&&totalOwned()>0)showStarterHustles();else openEmpire(12);});
        if(!preKirana())dockButton(dock,"ic_earn",ShellLanguage.Key.HOME_EARN,vids+(starterOffer()?1:0),homePanel==1,()->{homePanel=1;showTab(0);});
        dockButton(dock,"ic_missions",ShellLanguage.Key.MISSIONS,claimableMissions(),false,()->openEmpire(3));
        if(!preKirana())dockButton(dock,"ic_shop",ShellLanguage.Key.HOME_SHOP,starterOffer()?1:0,false,()->openEmpire(8));
        add(content,dock,10);
        if(preKirana())homePanel=0;
        if(!preKirana())festivalBanner();
        if(homePanel==1){if(!tutorialActive())starterCard();videoCard();boostCard();}else if(preKirana())hustlesCard();}
    View dockButton(LinearLayout dock,String icon,ShellLanguage.Key key,int count,boolean on,Runnable action){
        String label=shell(key);
        LinearLayout b=vertical();b.setGravity(Gravity.CENTER_HORIZONTAL);b.setMinimumHeight(dp(48));
        android.widget.FrameLayout holder=new android.widget.FrameLayout(this);
        holder.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        holder.addView(art(icon),new android.widget.FrameLayout.LayoutParams(dp(52),dp(52),Gravity.CENTER));
        if(count>0){android.widget.FrameLayout.LayoutParams bl=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);holder.addView(badge(count>9?"9+":""+count),bl);}
        b.addView(holder,new LinearLayout.LayoutParams(dp(56),dp(56)));
        TextView t=gameText(label,13,on?G_INK:MUTED,true);
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        t.setPadding(dp(3),dp(3),dp(3),dp(4));t.setSingleLine(false);
        t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if(on)t.setBackground(shape(FigmaUi.PRIMARY_SOFT,8));
        LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-1,-2);tl.topMargin=dp(2);
        t.setGravity(Gravity.CENTER);b.addView(t,tl);
        b.setContentDescription(label+(count>0?", "+shellFormat(ShellLanguage.Key.HOME_BADGE,Integer.toString(count)):"")+(on?", "+shell(ShellLanguage.Key.SELECTED):""));
        b.setClickable(true);b.setFocusable(true);
        b.setOnClickListener(v->{buzz(v);pressPop(v);action.run();});
        dock.addView(b,new LinearLayout.LayoutParams(0,-2,1));return b;
    }

    // ---- Businesses: illustrated catalog ----
    void bizGrid(java.util.List<Integer> items){for(int k=0;k<items.size();k+=2){LinearLayout row=new LinearLayout(this);row.setBaselineAligned(false);for(int m=0;m<2;m++){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);if(m==1)lp.leftMargin=dp(12);if(k+m<items.size())row.addView(bizCard(items.get(k+m)),lp);else row.addView(new View(this),lp);}add(content,row,12);}}
    View bizCard(int i){boolean own=owned[i]>0,bld=building(i),noLic=!own&&!bld&&!licensed(i);int st=Math.max(1,CityArt.stage(owned[i]));int col=IND_COLOR[industryOf(i)%IND_COLOR.length];
        LinearLayout c=vertical();GradientDrawable bg=shape(PANEL,20);bg.setStroke(dp(1),FigmaDarkTheme.BORDER);c.setBackground(bg);c.setClipToOutline(true);
        android.widget.FrameLayout art=new android.widget.FrameLayout(this);GradientDrawable ab=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{tint(col,noLic?.75f:.55f),tint(col,noLic?.6f:.2f)});art.setBackground(ab);
        View ground=new View(this);GradientDrawable gd=new GradientDrawable();gd.setShape(GradientDrawable.OVAL);gd.setColor(0x33000000);ground.setBackground(gd);android.widget.FrameLayout.LayoutParams gl=new android.widget.FrameLayout.LayoutParams(dp(110),dp(18),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);gl.bottomMargin=dp(8);art.addView(ground,gl);
        android.widget.ImageView iv=new android.widget.ImageView(this);iv.setImageResource(CityArt.SPRITES[Math.min(CityArt.SPRITES.length-1,i)][st-1]);iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if(noLic||bld){android.graphics.ColorMatrix cm=new android.graphics.ColorMatrix();cm.setSaturation(noLic?0f:.35f);iv.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));iv.setAlpha(noLic?.6f:.85f);}
        android.widget.FrameLayout.LayoutParams il=new android.widget.FrameLayout.LayoutParams(-1,-1);il.setMargins(dp(10),dp(14),dp(10),dp(4));art.addView(iv,il);
        String rib=own?"×"+owned[i]+" OWNED":bld?"BUILDING":noLic?"LICENCE":"NEW";int ribC=own?0xff16a34a:bld?0xff0ea5e9:noLic?0xff6b7280:0xfff59e0b;TextView r=gameText(rib,11,Color.WHITE,true);r.setPadding(dp(8),dp(4),dp(8),dp(4));r.setBackground(shape(ribC,999));android.widget.FrameLayout.LayoutParams rl=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);rl.setMargins(dp(8),dp(8),0,0);art.addView(r,rl);
        if(own&&simulation.upgrades[i]>0){TextView lv=gameText("★ LV "+simulation.upgrades[i],11,0xff5b3a00,true);lv.setPadding(dp(7),dp(4),dp(7),dp(4));lv.setBackground(shape(0xffffd66b,999));android.widget.FrameLayout.LayoutParams ll=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);ll.setMargins(0,dp(8),dp(8),0);art.addView(lv,ll);}
        if(bld){long left=Construction.remainingMs(simulation.building[i],simulation.buildUntil[i],System.currentTimeMillis());LinearLayout ov=new LinearLayout(this);ov.setGravity(Gravity.CENTER_VERTICAL);ov.setPadding(dp(8),dp(4),dp(10),dp(4));ov.setBackground(shape(0xcc0b1b33,999));ov.addView(new FigmaUi.Icon(this,"crane",0xffffd66b),new LinearLayout.LayoutParams(dp(16),dp(16)));TextView tt=gameText(FigmaUi.duration(left/1000+1),12,Color.WHITE,true);LinearLayout.LayoutParams ttl=new LinearLayout.LayoutParams(-2,-2);ttl.leftMargin=dp(4);ov.addView(tt,ttl);android.widget.FrameLayout.LayoutParams ol=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);ol.bottomMargin=dp(10);art.addView(ov,ol);}
        if(noLic){android.widget.FrameLayout lk=iconTile("lock",Color.WHITE,0x99000000,40,20,20);android.widget.FrameLayout.LayoutParams kl=new android.widget.FrameLayout.LayoutParams(dp(40),dp(40),Gravity.CENTER);art.addView(lk,kl);}
        c.addView(art,new LinearLayout.LayoutParams(-1,dp(168)));
        LinearLayout body=vertical();body.setPadding(dp(12),dp(10),dp(12),dp(12));c.addView(body,new LinearLayout.LayoutParams(-1,-2));
        TextView n=gameText(NAMES[i],15,WHITE,true);n.setSingleLine(true);n.setEllipsize(android.text.TextUtils.TruncateAt.END);add(body,n,3);
        double net=businessNet(i);String info=own?rate(net):bld?"Opens soon":noLic?(licenceEligible(i)?"Licence ready to apply":"Licence "+licenceRep()+"/"+Construction.licenceNeed(i)):"+"+rate(unitNet(i))+" each";TextView inf=FigmaUi.style(text(info,13,own?(net<0?RED:GREEN):bld?GOLD:noLic?MUTED:GREEN,true),FigmaUi.Style.NUMBER_S);inf.setSingleLine(true);FigmaUi.fitWidth(inf,10);add(body,inf,1);
        if(!own)bizProgress(body,i,own,bld,noLic);else{View gap=new View(this);body.addView(gap,new LinearLayout.LayoutParams(1,dp(8)));}
        View action;if(own){double[] plan=buyPlan(i);int n2=(int)plan[0];TextView b=pillButton((buyMode==1?"+1 unit · ":"×"+n2+" units · ")+money(Math.ceil(plan[1])),SAFFRON,FigmaUi.ON_ACCENT,()->{double[] p=buyPlan(i);int k=(int)p[0];if(!Economy.canSpend(cash,p[1])){toast("Need "+money(p[1]-cash)+" more");return;}buyUnits(i,k,p[1]);});b.setContentDescription("Buy "+n2+" more "+NAMES[i]+" for "+money(plan[1]));
            final String[] last={""};Runnable upd=()->{double[] p=buyPlan(i);int k=(int)p[0];String label=(buyMode==1?"+1 unit · ":"×"+k+" units · ")+money(Math.ceil(p[1]));if(!label.equals(last[0])){last[0]=label;b.setText(label);b.setContentDescription("Buy "+k+" more "+NAMES[i]+" for "+money(p[1]));}styleBuy(b,Economy.canSpend(cash,p[1]));};upd.run();liveTickers.add(upd);action=b;}
        else if(bld)action=pillButton("Speed up",0xff0ea5e9,Color.WHITE,()->constructionSheet(i));
        else if(noLic)action=pillButton(licenceEligible(i)?"Apply for licence":"How to unlock",licenceEligible(i)?SAFFRON:PANEL2,licenceEligible(i)?FigmaUi.ON_ACCENT:WHITE,()->licenceSheet(i));
        else{double price=Economy.price(COST[i],1.16,0);TextView b=pillButton("Buy first · "+money(price),SAFFRON,FigmaUi.ON_ACCENT,()->buySheet(i));b.setAlpha(Economy.canSpend(cash,price)?1f:.55f);b.setContentDescription("Buy your first "+NAMES[i]+" for "+money(price));action=b;}
        if(action instanceof TextView)((TextView)action).setSingleLine(true);if(action instanceof TextView)FigmaUi.fitWidth((TextView)action,10);body.addView(action,new LinearLayout.LayoutParams(-1,dp(48)));
        if(false&&own&&simulation.upgrades[i]<Simulation.Business.MAX_LEVEL){double uc=Simulation.Business.upgradeCost(COST[i],simulation.upgrades[i],owned[i]);TextView up=pillButton("Upgrade · "+money(uc),0xff0ea5e9,Color.WHITE,()->{runBusinessAction(i,0);pressPop(c);showTab(1);});up.setSingleLine(true);FigmaUi.fitWidth(up,10);up.setAlpha(Economy.canSpend(cash,uc)?1f:.55f);up.setContentDescription("Upgrade "+NAMES[i]+" to level "+(simulation.upgrades[i]+1)+" for "+money(uc)+": +25% income");LinearLayout.LayoutParams ul=new LinearLayout.LayoutParams(-1,dp(40));ul.topMargin=dp(8);body.addView(up,ul);}
        c.setContentDescription(NAMES[i]+", "+rib.toLowerCase(Locale.US)+", "+info);c.setOnClickListener(v->{buzz(v);if(own)openBusiness(i);else if(bld)constructionSheet(i);else if(noLic)licenceSheet(i);else buySheet(i);});return c;}

    // ---- Empire headquarters ----
    private static int empireTier(double worth){
        int tier=0;while(tier<EMPIRE_TIER_AT.length-1&&worth>=EMPIRE_TIER_AT[tier+1])tier++;
        return tier;
    }
    private static int headquartersStage(int tier){
        return Math.round(tier*(CityArt.HQ.length-1)/(float)(EMPIRE_TIERS.length-1));
    }
    void empireHQ(){LinearLayout titleRow=new LinearLayout(this);titleRow.setGravity(Gravity.CENTER_VERTICAL);TextView title=gameText("Empire",24,WHITE,true);title.setMinHeight(dp(44));title.setGravity(Gravity.CENTER_VERTICAL);titleRow.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        android.widget.FrameLayout gear=iconTile("gear",WHITE,PANEL2,44,22,22);gear.setContentDescription("Settings");gear.setClickable(true);gear.setOnClickListener(v->openEmpire(5));titleRow.addView(gear,new LinearLayout.LayoutParams(dp(44),dp(44)));add(content,titleRow,12);
        double worth=cash+assets();if(CityTravelPreview.ENABLED)simulation.city=Math.max(simulation.city,Simulation.Progression.cityFor(worth));int tier=empireTier(worth);
        // Match the HQ sprite on the map.
        final int hqStage=headquartersStage(tier);
        hqCelebrate(hqStage,tier);
        final int tierF=tier;final double worthF=worth;
        final boolean dark=FigmaDarkTheme.dark;
        final int cocoa=dark?0xffffebce:0xff4c2f1d, soft=dark?0xffddc3a2:0xff78543b;
        final int cream=dark?0xff31261c:0xfffff8e7, inset=dark?0xff423125:0xfff4e3c5;
        final int rim=dark?0xff664832:0xffdfbf8a,goldFill=dark?0xff5b431e:0xfff3d38d;
        LinearLayout hqCard=vertical();
        hqCard.setPadding(dp(12),dp(12),dp(12),dp(12));
        GradientDrawable hqFrame=shape(cream,20);hqFrame.setStroke(dp(1),rim);hqCard.setBackground(hqFrame);
        TextView section=gameText("MUMBAI HEADQUARTERS",11,soft,true);section.setLetterSpacing(.08f);
        section.setGravity(Gravity.CENTER);add(hqCard,section,3);
        TextView company=gameText(companyName(),24,cocoa,true);company.setGravity(Gravity.CENTER);company.setMaxLines(2);
        company.setEllipsize(android.text.TextUtils.TruncateAt.END);add(hqCard,company,8);
        String tierName=EMPIRE_TIERS[tier]+" · Tier "+(tier+1)+"/"+EMPIRE_TIERS.length;
        int prestige=Math.min(5,simulation.prestige);
        TextView badge=gameText(tierName+(prestige>0?"  ·  ★ "+prestige:""),12,cocoa,true);
        badge.setGravity(Gravity.CENTER);badge.setPadding(dp(12),dp(5),dp(12),dp(6));
        badge.setBackground(shape(goldFill,999));
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-2,-2);bl.gravity=Gravity.CENTER_HORIZONTAL;bl.bottomMargin=dp(12);
        hqCard.addView(badge,bl);
        MumbaiHeadquartersScene scene=new MumbaiHeadquartersScene(this,CityArt.HQ[hqStage]);
        scene.setBackground(shape(inset,14));scene.setClipToOutline(true);
        scene.setOnClickListener(v->{buzz(v);hqSheet(hqStage,tierF,worthF);});
        hqCard.addView(scene,new LinearLayout.LayoutParams(-1,dp(176)));

        double nextAt=tier<EMPIRE_TIER_AT.length-1?EMPIRE_TIER_AT[tier+1]:EMPIRE_TIER_AT[tier];
        double frac=tier<EMPIRE_TIER_AT.length-1?Math.max(0,Math.min(1,(worth-EMPIRE_TIER_AT[tier])/(nextAt-EMPIRE_TIER_AT[tier]))):1;
        LinearLayout prog=vertical();prog.setPadding(dp(12),dp(10),dp(12),dp(11));prog.setBackground(shape(inset,12));
        String nextTitle=tier<EMPIRE_TIER_AT.length-1?"Next HQ: "+EMPIRE_TIERS[tier+1]:"Top tier reached";
        add(prog,gameText(nextTitle,14,cocoa,true),2);
        TextView goal=gameText(tier<EMPIRE_TIER_AT.length-1?money(worth)+" / "+money(nextAt):money(worth),12,soft,true);
        goal.setSingleLine(true);FigmaUi.fitWidth(goal,10);add(prog,goal,0);
        LinearLayout.LayoutParams pbl=new LinearLayout.LayoutParams(-1,dp(8));pbl.topMargin=dp(6);
        prog.addView(new FigmaUi.SegmentBar(this,new double[]{frac,1-frac},
                new int[]{dark?0xff87c054:0xff3a7c45,dark?0xff654834:0xffe5c99c}),pbl);
        LinearLayout.LayoutParams progressParams=new LinearLayout.LayoutParams(-1,-2);progressParams.topMargin=dp(10);hqCard.addView(prog,progressParams);
        TextView more=pillButton("View headquarters",SAFFRON,FigmaUi.ON_ACCENT,()->hqSheet(hqStage,tierF,worthF));
        more.setContentDescription("View headquarters, "+tierName);
        LinearLayout.LayoutParams moreParams=new LinearLayout.LayoutParams(-1,dp(49));moreParams.topMargin=dp(9);
        hqCard.addView(more,moreParams);add(content,hqCard,14);

        // Trophy shelf.
        int types=0;for(int n:owned)if(n>0)types++;int lux=0;for(int o:simulation.luxury)lux+=o;LinearLayout shelf=new LinearLayout(this),shelf2=new LinearLayout(this);
        final int stg=revealStage();trophy(shelf,"ic_hustles",0,types+"/"+NAMES.length,"Businesses");if(stg>=2)trophy(shelf,"ic_bank",0,""+totalProperties(),"Properties");add(content,shelf,stg>=3?10:14);if(stg>=3)trophy(shelf2,"ic_luxury",0,""+lux,"Luxuries");if(simulation.founderShares>0)trophy(shelf2,"ic_pass",0,""+simulation.founderShares,"Founder Shares");if(shelf2.getChildCount()>0)add(content,shelf2,14);
        // Destinations.
        int ready=claimableMissions();long tn=System.currentTimeMillis();double owedAll=simulation.tax.totalOwed(tn);boolean overdue=worstTaxStatus(tn)>=Tax.OVERDUE;int rep=licenceRep();double limit=simulation.creditLimit(Math.max(0,assets()),level());
        LinearLayout g1=new LinearLayout(this),g2=new LinearLayout(this),g3=new LinearLayout(this);
        boolean shops=typesOwned()>=1;if(shops)destTile(g1,"ic_missions",0xff22c55e,0xff15803d,"Missions",ready>0?ready+" ready to claim":"Daily missions & awards",ready,()->openEmpire(3));
        View tax=!shops?null:destTile(g1,"ic_taxes",owedAll>0?0xffef4444:0xff14b8a6,owedAll>0?0xffb91c1c:0xff0f766e,"Taxes",owedAll>0?money(owedAll)+" due · pay now":"All clear",owedAll>0?1:0,()->openEmpire(6));
        if(tax!=null&&owedAll>0&&overdue&&CityView.animations){android.animation.ObjectAnimator pulse=android.animation.ObjectAnimator.ofPropertyValuesHolder(tax,android.animation.PropertyValuesHolder.ofFloat("scaleX",1f,1.04f),android.animation.PropertyValuesHolder.ofFloat("scaleY",1f,1.04f));pulse.setDuration(600);pulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);pulse.setRepeatCount(5);pulse.start();}
        if(g1.getChildCount()>0)add(content,padRow(g1),12);
        if(stg>=2)destTile(g2,"ic_bank",0xff3b82f6,0xff1d4ed8,"Bank",simulation.debt>0?"Loan "+money(simulation.debt):limit>=1000?"Loan up to "+money(limit):"Own shops to unlock loans",simulation.debt>0?1:0,()->banking());
        if(stg>=3)destTile(g2,"ic_luxury",0xffa855f7,0xff6d28d9,"Luxury",lux==0?"+income forever":lux+" owned · +"+String.format(Locale.US,"%.1f%%",Luxury.reputationPct(Luxury.score(simulation.luxury))),0,()->openEmpire(1));if(g2.getChildCount()>0)add(content,padRow(g2),12);
        int nextLic=-1;for(int k=0;k<owned.length;k++)if(owned[k]==0&&!building(k)&&!licensed(k)){nextLic=k;break;}
        destTile(g3,"ic_shop",0xfff472b6,0xffdb2777,"Shop",isPremium()?"Seth Pass active":starterOffer()?"Starter Pack · "+priceOf(Shop.STARTER):"Packs & Seth Pass",starterOffer()?1:0,()->openEmpire(8));
        if(shops)destTile(g3,"ic_licences",0xfffbbf24,0xffd97706,"Licences",rep+" reputation"+(nextLic>=0?" · next "+Construction.licenceNeed(nextLic):" · all granted"),0,()->openEmpire(9));add(content,padRow(g3),12);String nextUnlock=stg<1?"Own 2 kinds of business to open the Market":stg<2?"Next: Properties and the Bank open at ₹1 lakh net worth":stg<3?"Next: Luxury opens at ₹10 lakh net worth":"";if(!nextUnlock.isEmpty()){TextView nu=FigmaUi.style(text(nextUnlock,13,MUTED,false),FigmaUi.Style.BODY_S);nu.setGravity(Gravity.CENTER);add(content,nu,16);}
        if(stg<2)return;TextView stmt=FigmaUi.style(text("Empire statement  ›",14,GOLD,true),FigmaUi.Style.TITLE_S);stmt.setGravity(Gravity.CENTER);stmt.setMinHeight(dp(48));stmt.setOnClickListener(v->openEmpire(4));add(content,stmt,8);
        TextView roadmapLink=FigmaUi.style(text("Empire roadmap (preview)  ›",14,GOLD,true),FigmaUi.Style.TITLE_S);roadmapLink.setGravity(Gravity.CENTER);roadmapLink.setMinimumHeight(dp(48));roadmapLink.setOnClickListener(v->openEmpire(10));add(content,roadmapLink,4);}
    void trophy(LinearLayout shelf,String icon,int color,String value,String label){LinearLayout t=new LinearLayout(this);t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setMinimumHeight(dp(80));GradientDrawable tb=shape(PANEL,16);tb.setStroke(dp(1),FigmaDarkTheme.BORDER);t.setBackground(tb);t.addView(art(icon),new LinearLayout.LayoutParams(dp(52),dp(52)));LinearLayout tc=vertical();LinearLayout.LayoutParams tcl=new LinearLayout.LayoutParams(0,-2,1);tcl.leftMargin=dp(10);t.addView(tc,tcl);
        TextView v=gameText(value,20,WHITE,true);tc.addView(v);TextView l=FigmaUi.style(text(label,13,MUTED,false),FigmaUi.Style.BODY_S);l.setSingleLine(true);FigmaUi.fitWidth(l,10);tc.addView(l);t.setContentDescription(value+" "+label);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(shelf.getChildCount()>0)lp.leftMargin=dp(10);shelf.addView(t,lp);}
    /** A row with one tile keeps it half-width instead of stretching. */
    LinearLayout padRow(LinearLayout row){if(row.getChildCount()==1)row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));return row;}
    View destTile(LinearLayout row,String icon,int top,int bottom,String title,String sub,int count,Runnable action){android.widget.FrameLayout f=new android.widget.FrameLayout(this);GradientDrawable g=shape(PANEL,20);g.setStroke(dp(1),FigmaDarkTheme.BORDER);f.setBackground(g);f.setClipToOutline(true);View strip=new View(this);strip.setBackgroundColor(top);f.addView(strip,new android.widget.FrameLayout.LayoutParams(-1,dp(5),Gravity.TOP));
        
        LinearLayout t=vertical();t.setPadding(dp(14),dp(14),dp(14),dp(14));t.addView(art(icon),new LinearLayout.LayoutParams(dp(60),dp(60)));
        TextView tt=gameText(title,18,WHITE,true);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-1,-2);tl.topMargin=dp(10);t.addView(tt,tl);TextView ss=FigmaUi.style(text(sub,13,MUTED,false),FigmaUi.Style.BODY_S);ss.setMaxLines(2);ss.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.topMargin=dp(3);t.addView(ss,sl);f.addView(t,new android.widget.FrameLayout.LayoutParams(-1,-2));
        if(count>0){android.widget.FrameLayout.LayoutParams dl=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);dl.setMargins(0,dp(12),dp(12),0);f.addView(badge(count>9?"9+":"!"),dl);}
        f.setMinimumHeight(dp(150));f.setContentDescription(title+", "+sub);View.OnClickListener go=v->{buzz(v);pressPop(f);action.run();};f.setOnClickListener(go);tt.setOnClickListener(go);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(row.getChildCount()>0)lp.leftMargin=dp(12);row.addView(f,lp);return f;}


    // ===== v0.9 polish: celebrations, festivals, market art, trade feedback, card progress =====
    static final double FESTIVAL_HUSTLE_BONUS=1.25,SEED_MONEY=3000;
    /** Tutorial: Munim-ji gives a one-time ₹2,500 after a new player's first hustle, so the Kirana Shop is a few minutes away. */
    long lastTipAt;
    /** Tapping people in the city: a small tip (15 s of income, at least ₹10) at most once every 45 s. */
    String tipFromPerson(){long now=System.currentTimeMillis();if(now-lastTipAt<45_000||totalOwned()<1)return null;lastTipAt=now;double v=Math.max(10,Math.round(Math.max(0,income())*15));cash=Simulation.safe(cash+v);ledgerFlow(v,false);simulation.runEarned=Simulation.safe(simulation.runEarned+v);updateHeader();Sfx.play(Sfx.COIN);return "+"+money(v);}

    /** Full-screen celebration with artwork (HQ upgrade, new city, grand milestones). Skipped in tests (animations off). */
    void celebrateArt(String kicker,String title,String sub,int art){Sfx.play(Sfx.FANFARE);if(!CityView.animations||isFinishing()||reducedMotion()){toast(kicker.charAt(0)+kicker.substring(1).toLowerCase(Locale.US)+": "+title);return;}if(rewardDialog!=null&&rewardDialog.isShowing())rewardDialog.dismiss();
        android.app.Dialog d=new android.app.Dialog(this,android.R.style.Theme_Translucent_NoTitleBar);android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.setBackgroundColor(0xc82a1b11);f.addView(new RewardBurst(this),new android.widget.FrameLayout.LayoutParams(-1,-1));
        LinearLayout card=vertical();card.setGravity(Gravity.CENTER_HORIZONTAL);card.setPadding(dp(20),dp(18),dp(20),dp(20));card.setBackground(shape(PANEL,26));
        android.widget.ImageView img=new android.widget.ImageView(this);img.setImageResource(art);boolean sky=art==CityArt.SKY_DAY||art==CityArt.SKY_NIGHT;img.setScaleType(sky?android.widget.ImageView.ScaleType.CENTER_CROP:android.widget.ImageView.ScaleType.FIT_CENTER);img.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);if(sky){img.setClipToOutline(true);img.setBackground(shape(PANEL2,16));}card.addView(img,new LinearLayout.LayoutParams(-1,dp(sky?130:210)));
        TextView k=gameText(kicker,13,GOLD,true);k.setGravity(Gravity.CENTER);LinearLayout.LayoutParams kl=new LinearLayout.LayoutParams(-2,-2);kl.topMargin=dp(12);card.addView(k,kl);TextView tt=gameText(title,26,WHITE,true);tt.setGravity(Gravity.CENTER);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-2,-2);tl.topMargin=dp(4);card.addView(tt,tl);
        TextView ss=FigmaUi.style(text(sub,13,MUTED,false),FigmaUi.Style.BODY_S);ss.setGravity(Gravity.CENTER);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-2,-2);sl.topMargin=dp(6);card.addView(ss,sl);
        TextView go=pillButton("Shabaash!",SAFFRON,FigmaUi.ON_ACCENT,d::dismiss);LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-1,dp(50));gl.topMargin=dp(16);card.addView(go,gl);
        android.widget.FrameLayout.LayoutParams cl=new android.widget.FrameLayout.LayoutParams(dp(310),-2,Gravity.CENTER);f.addView(card,cl);d.setContentView(f);d.setCancelable(true);d.show();rewardDialog=d;
        card.setScaleX(.5f);card.setScaleY(.5f);card.setAlpha(0f);card.animate().scaleX(1).scaleY(1).alpha(1).setDuration(520).setInterpolator(new android.view.animation.OvershootInterpolator(1.8f)).start();img.setTranslationY(dp(30));img.animate().translationY(0).setStartDelay(200).setDuration(600).setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start();}
    /** Headquarters upgrade: celebrate once per new stage (old saves start at their current stage). */
    void hqCelebrate(int stage,int tier){int seen=playerPrefs().getInt("hqStageSeen",-1);if(seen<0){playerPrefs().edit().putInt("hqStageSeen",stage).apply();return;}if(stage<=seen)return;playerPrefs().edit().putInt("hqStageSeen",stage).apply();String[] names={"Shophouse office","Glass office","Corporate tower","Grand headquarters","Mega HQ campus"};final int st=stage;handler.post(()->celebrateArt("HEADQUARTERS UPGRADED",names[st],"Your empire reached the "+EMPIRE_TIERS[tier]+" tier",CityArt.HQ[st]));}

    /** Home: festival season ribbon with its event (hustles pay more). */
    void festivalBanner(){int f=festivalNow();if(f<0)return;LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(8),dp(4),dp(14),dp(4));c.setMinimumHeight(dp(48));c.setBackground(gradient(0xffff9f43,0xffe8407a,16));
        android.widget.ImageView im=new android.widget.ImageView(this);im.setImageResource(CityArt.FEST_STALL);im.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);im.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);c.addView(im,new LinearLayout.LayoutParams(dp(40),dp(40)));
        LinearLayout col=vertical();LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(0,-2,1);cl.leftMargin=dp(10);c.addView(col,cl);TextView t=gameText(Shop.FESTIVAL_NAMES[f]+" · hustles pay +"+Math.round((FESTIVAL_HUSTLE_BONUS-1)*100)+"%",15,Color.WHITE,true);t.setShadowLayer(dp(2),0,dp(1),0x55000000);col.addView(t);
        c.setContentDescription(Shop.FESTIVAL_NAMES[f]+" festival: hustles pay 25 percent more");c.setClickable(true);c.setOnClickListener(v->{homePanel=0;showTab(0);});add(content,c,10);}

    // ---- Market art ----
    int sectorOf(int i){return CityArt.sectorIndex(GameContent.STOCK_SECTOR[i]);}
    android.widget.FrameLayout companyArt(int i,int size){int sec=sectorOf(i);int col=CityArt.SECTOR_COLOR[sec];android.widget.FrameLayout f=new android.widget.FrameLayout(this);GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{tint(col,.7f),tint(col,.35f)});g.setCornerRadius(dp(corner(Math.round(size/4f))));f.setBackground(g);f.setClipToOutline(true);
        android.widget.ImageView iv=new android.widget.ImageView(this);iv.setImageResource(CityArt.SECTOR_ART[sec]);iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);android.widget.FrameLayout.LayoutParams il=new android.widget.FrameLayout.LayoutParams(-1,-1);int m=dp(Math.max(2,size/12));il.setMargins(m,m,m,m);f.addView(iv,il);
        TextView sym=gameText(SYMBOLS[i],size>=80?11:9,Color.WHITE,true);sym.setPadding(dp(5),dp(1),dp(5),dp(2));sym.setBackground(shape(shade(col,.7f),6));android.widget.FrameLayout.LayoutParams sl=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);sl.bottomMargin=dp(3);f.addView(sym,sl);return f;}
    void marketBanner(){android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.setBackground(shape(0xff0e1a33,20));f.setClipToOutline(true);
        // Illustrated trading hall (bull, ticker boards, marigolds) with a scrim on the left so the text stays readable.
        android.widget.ImageView ex=new android.widget.ImageView(this){@Override protected void onMeasure(int w,int h){setMeasuredDimension(MeasureSpec.getSize(w),MeasureSpec.getMode(h)==MeasureSpec.EXACTLY?MeasureSpec.getSize(h):0);}};ex.setImageResource(R.drawable.market_banner);ex.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);ex.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);f.addView(ex,new android.widget.FrameLayout.LayoutParams(-1,-1));
        View scrim=new View(this);GradientDrawable sg=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xf00b1530,0xb30b1530,0x000b1530});scrim.setBackground(sg);f.addView(scrim,new android.widget.FrameLayout.LayoutParams(-1,-1));
        LinearLayout col=vertical();col.setPadding(dp(16),dp(16),dp(110),dp(16));TextView live=FigmaUi.style(text("● LIVE · BHARAT 50",10,0xff7dffb0,true),FigmaUi.Style.LABEL_S);live.setLetterSpacing(.12f);LinearLayout.LayoutParams lvl=new LinearLayout.LayoutParams(-2,-2);lvl.bottomMargin=dp(4);col.addView(live,lvl);TextView t=gameText("Bharat Stock Exchange",20,Color.WHITE,true);col.addView(t);TextView s2=FigmaUi.style(text(STOCKS.length+" fictional companies · open 24/7",12,Color.WHITE,false),FigmaUi.Style.BODY_S);s2.setTextColor(0xccffffff);LinearLayout.LayoutParams s2l=new LinearLayout.LayoutParams(-2,-2);s2l.topMargin=dp(3);col.addView(s2,s2l);
        int held=0;double basis=0;double[] parts=new double[6];int[] cols=new int[6];java.util.List<Integer> hold=new java.util.ArrayList<>();for(int i=0;i<STOCKS.length;i++)if(shares[i]>0){held++;basis+=simulation.basis[i];hold.add(i);}
        java.util.Collections.sort(hold,(a,b)->Double.compare(shares[b]*prices[b],shares[a]*prices[a]));double value=stockValue();
        LinearLayout pr=new LinearLayout(this);pr.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams prl=new LinearLayout.LayoutParams(-2,-2);prl.topMargin=dp(12);
        if(held>0){double rest=value;for(int k=0;k<Math.min(5,hold.size());k++){int i=hold.get(k);parts[k]=shares[i]*prices[i];cols[k]=CityArt.SECTOR_COLOR[sectorOf(i)];rest-=parts[k];}parts[5]=Math.max(0,rest);cols[5]=0x66ffffff;
            FigmaUi.Donut dn=new FigmaUi.Donut(this,parts,cols);dn.setContentDescription("Portfolio by holding");pr.addView(dn,new LinearLayout.LayoutParams(dp(54),dp(54)));LinearLayout pc=vertical();LinearLayout.LayoutParams pcl=new LinearLayout.LayoutParams(-2,-2);pcl.leftMargin=dp(10);pr.addView(pc,pcl);
            TextView pv=gameText(money(value),18,Color.WHITE,true);pc.addView(pv);double gain=value-basis;TextView pg=gameText((gain>=0?"▲ +":"▼ −")+money(Math.abs(gain))+" · "+held+" stocks",12,gain>=0?0xff7dffb0:0xffff9b9b,true);pc.addView(pg);}
        else{TextView hint=gameText("Buy your first share and watch it grow ▸",13,0xffffd66b,true);pr.addView(hint);}
        col.addView(pr,prl);f.addView(col,new android.widget.FrameLayout.LayoutParams(-1,-2));f.setMinimumHeight(dp(130));add(content,f,14);}
    void stockCard(int i,double change){
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(8),dp(7),dp(9),dp(7));r.setMinimumHeight(dp(62));
        GradientDrawable bg=shape(PANEL,14);bg.setStroke(dp(1),FigmaDarkTheme.BORDER);r.setBackground(bg);
        LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(dp(45),dp(45));al.rightMargin=dp(8);r.addView(companyArt(i,45),al);
        LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));TextView nm=gameText(STOCKS[i]+(simulation.watch[i]==1?" ★":""),14,WHITE,true);nm.setMaxLines(2);nm.setEllipsize(android.text.TextUtils.TruncateAt.END);add(col,nm,2);
        add(col,text(shares[i]>0?shares[i]+(shares[i]==1?" share owned":" shares owned"):GameContent.STOCK_SECTOR[i],12,MUTED,false),0);
        LinearLayout right=vertical();right.setPadding(dp(4),0,0,0);right.setGravity(Gravity.END);r.addView(right,new LinearLayout.LayoutParams(-2,-2));
        quoteViews[i]=gameText(money(prices[i]),15,WHITE,true);quoteViews[i].setGravity(Gravity.END);add(right,quoteViews[i],3);
        TextView pill=changePill(change,prices[i]);returnViews[i]=pill;right.addView(pill);
        r.setContentDescription(STOCKS[i]+", "+money(prices[i])+" per share, "+changeText(change,prices[i],false)+" in 24 hours. Opens details.");r.setFocusable(true);r.setOnClickListener(v->{buzz(v);openStock(i);});add(content,r,6);
    }
    void stockHero(int i){int sec=sectorOf(i);int col=CityArt.SECTOR_COLOR[sec];android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.setBackground(gradient(tint(col,.55f),tint(col,.15f),20));f.setClipToOutline(true);
        android.widget.ImageView iv=new android.widget.ImageView(this);iv.setImageResource(CityArt.SECTOR_ART[sec]);iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);iv.setContentDescription(GameContent.STOCK_SECTOR[i]+" company headquarters");f.addView(iv,new android.widget.FrameLayout.LayoutParams(dp(170),dp(150),Gravity.CENTER));
        TextView tag=gameText(GameContent.STOCK_SECTOR[i].toUpperCase(Locale.US),11,Color.WHITE,true);tag.setPadding(dp(9),dp(4),dp(9),dp(4));tag.setBackground(shape(shade(col,.75f),999));android.widget.FrameLayout.LayoutParams tl=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);tl.setMargins(dp(12),dp(12),0,0);f.addView(tag,tl);
        if(shares[i]>0){TextView own=gameText("YOU OWN "+shares[i],11,0xff5b3a00,true);own.setPadding(dp(9),dp(4),dp(9),dp(4));own.setBackground(shape(0xffffd66b,999));android.widget.FrameLayout.LayoutParams ol=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);ol.setMargins(0,dp(12),dp(12),0);f.addView(own,ol);}
        add(content,f,12);f.getLayoutParams().height=dp(170);}
    /** Trade feedback: a stamped receipt over the screen, coins for buys, green/red P&L for sells. */
    void tradeFx(int j,boolean buy,int qty,double total,double pl){if(!CityView.animations||isFinishing())return;if(reducedMotion()){toast((buy?"Bought ":"Sold ")+qty+" "+SYMBOLS[j]+" · "+money(total)+(buy?"":(pl>=0?" · profit ":" · loss ")+money(Math.abs(pl))));return;}android.view.ViewGroup decor=(android.view.ViewGroup)getWindow().getDecorView();
        LinearLayout stamp=vertical();stamp.setGravity(Gravity.CENTER_HORIZONTAL);stamp.setPadding(dp(22),dp(14),dp(22),dp(14));GradientDrawable sb=shape(buy?0xff16a34a:(pl>=0?0xff0ea5e9:0xffdc2626),20);sb.setStroke(dp(3),Color.WHITE);stamp.setBackground(sb);
        stamp.addView(gameText((buy?"BOUGHT ×":"SOLD ×")+qty,24,Color.WHITE,true));stamp.addView(gameText(SYMBOLS[j]+" · "+money(total),14,0xf2ffffff,true));if(!buy){TextView p=gameText((pl>=0?"Profit +":"Loss −")+money(Math.abs(pl)),16,pl>=0?0xffd9ffe6:0xffffe0e0,true);LinearLayout.LayoutParams pll=new LinearLayout.LayoutParams(-2,-2);pll.topMargin=dp(4);stamp.addView(p,pll);}
        stamp.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.CENTER);decor.addView(stamp,lp);stamp.setRotation(-8);stamp.setScaleX(2.2f);stamp.setScaleY(2.2f);stamp.setAlpha(0f);
        stamp.animate().scaleX(1).scaleY(1).alpha(1).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).withEndAction(()->stamp.animate().alpha(0).translationY(-dp(40)).setStartDelay(750).setDuration(350).withEndAction(()->decor.removeView(stamp)).start()).start();
        buzz(root);for(int k=0;k<(buy?5:(pl>0?7:0));k++){final int kk=k;handler.postDelayed(()->floatText(moneyView,buy?"🪙":"+",buy?GOLD:GREEN),80L*kk);}}

    // ---- Business card progress (what you're working toward) ----
    void bizProgress(LinearLayout body,int i,boolean own,boolean bld,boolean noLic){double frac;String left,right2;int color;
        if(own){int next=CityArt.nextStageAt(owned[i]);int prev=0;for(int at:CityArt.STAGE_AT)if(owned[i]>=at)prev=at;if(next<=0||next<=prev){frac=1;left="Final look";right2="★";}else{frac=(owned[i]-prev)/(double)(next-prev);left="New look at "+next;right2=owned[i]+"/"+next;}color=0xff22c55e;}
        else if(bld){long total=Construction.buildMs(i),rem=Construction.remainingMs(simulation.building[i],simulation.buildUntil[i],System.currentTimeMillis());frac=total>0?1-rem/(double)total:1;left="Building";right2=FigmaUi.duration(rem/1000+1);color=0xff0ea5e9;}
        else if(noLic){int need=Construction.licenceNeed(i),have=licenceRep();frac=Math.min(1,have/(double)Math.max(1,need));left="Reputation";right2=have+"/"+need;color=0xfff59e0b;}
        else{double price=Economy.price(COST[i],1.16,0);frac=Math.min(1,Math.max(0,cash/price));left=frac>=1?"Ready to open!":"Saving up";right2=Math.round(frac*100)+"%";color=frac>=1?0xff22c55e:0xfff59e0b;}
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);TextView l=FigmaUi.style(text(left,11,MUTED,true),FigmaUi.Style.LABEL_S);l.setLetterSpacing(0);row.addView(l,new LinearLayout.LayoutParams(0,-2,1));row.addView(FigmaUi.style(text(right2,11,MUTED,true),FigmaUi.Style.LABEL_S));body.addView(row);
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(7));bl.topMargin=dp(4);bl.bottomMargin=dp(10);body.addView(new FigmaUi.SegmentBar(this,new double[]{frac,1-frac},new int[]{color,0x22888888}),bl);}


    // ===== v0.9 UX polish: guided tutorial, detail extras, HQ hub, neighbourhood growth, reduced motion =====
    static final String[] TUT_TITLES={"Build your Chai Stall","Your stall is being built","Open a Kirana Shop"};
    boolean tutorialActive(){return tutorialStep()<TUT_TITLES.length;}
    /** Tutorial step from saved progress, advanced by real game state (never repeats a finished step). Existing players skip it. */
    int tutorialStep(){android.content.SharedPreferences p=playerPrefs();int saved=p.getInt("tutStep",-1);
        if(saved<0){saved=xp<100&&totalOwned()==0&&!building(0)?0:99;p.edit().putInt("tutStep",saved).apply();}
        if(saved>=99)return 99;int st=Math.min(saved,2);
        if(owned[1]>0||building(1))st=99;else{if(st<1&&(building(0)||owned[0]>0))st=1;if(st<2&&owned[0]>0)st=2;}
        if(st!=saved){p.edit().putInt("tutStep",st).apply();final int done=st;handler.post(()->toast(done>=99?"Kirana is on its way. The city is yours, Seth!":"✓ Done! Next: "+TUT_TITLES[Math.min(TUT_TITLES.length-1,done)]));}
        return st;}
    double chaiPrice(){return Economy.price(COST[0],1.16,0);}
    double kiranaPrice(){return Economy.price(COST[1],1.16,0);}
    int tutorialLot(){int st=tutorialStep();return st==0?0:st==2&&cash>=kiranaPrice()?1:-1;}
    /** True until the first Kirana is built: Shop, Boost, Gift and festival prompts wait until then. */
    /** Test hook: lets older device checks see the Shop, Boost and Gift prompts without owning a Kirana. */
    static boolean firstSessionGateOff=false;
    boolean preKirana(){return !firstSessionGateOff&&owned[1]==0&&!building(1)&&simulation.prestige==0&&simulation.founderShares==0;}
    void pulse(View v){if(!CityView.animations||reducedMotion())return;android.animation.ObjectAnimator a=android.animation.ObjectAnimator.ofPropertyValuesHolder(v,android.animation.PropertyValuesHolder.ofFloat("scaleX",1f,1.12f),android.animation.PropertyValuesHolder.ofFloat("scaleY",1f,1.12f));a.setDuration(520);a.setRepeatMode(android.animation.ValueAnimator.REVERSE);a.setRepeatCount(9);a.start();}
    /** Business detail: upgrade looks, buy another unit, and the money picture. */
    void detailExtras(int j){long now=System.currentTimeMillis();
        LinearLayout strip=card();add(strip,FigmaUi.style(text("UPGRADE LOOKS",11,GOLD,true),FigmaUi.Style.LABEL_S),8);LinearLayout row=new LinearLayout(this);int stNow=CityArt.stage(owned[j]);
        for(int s2=0;s2<4;s2++){LinearLayout cell=vertical();cell.setGravity(Gravity.CENTER_HORIZONTAL);boolean got=stNow>s2;android.widget.ImageView iv=new android.widget.ImageView(this);iv.setImageResource(CityArt.SPRITES[Math.min(CityArt.SPRITES.length-1,j)][s2]);iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);if(!got){android.graphics.ColorMatrix cm=new android.graphics.ColorMatrix();cm.setSaturation(0);iv.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));iv.setAlpha(.5f);}
            GradientDrawable cb=shape(stNow==s2+1?FigmaUi.PRIMARY_SOFT:PANEL2,12);if(stNow==s2+1)cb.setStroke(dp(2),SAFFRON);cell.setBackground(cb);cell.setPadding(dp(4),dp(6),dp(4),dp(6));cell.addView(iv,new LinearLayout.LayoutParams(dp(56),dp(56)));
            TextView nm=FigmaUi.style(text(CityArt.STAGE_NAMES[j][s2],11,got?WHITE:MUTED,true),FigmaUi.Style.LABEL_S);nm.setLetterSpacing(0);nm.setGravity(Gravity.CENTER);nm.setMaxLines(2);cell.addView(nm);TextView at=FigmaUi.style(text(got?"✓ owned":CityArt.STAGE_AT[s2]+" units",11,got?GREEN:MUTED,false),FigmaUi.Style.BODY_S);at.setGravity(Gravity.CENTER);cell.addView(at);
            cell.setContentDescription(CityArt.STAGE_NAMES[j][s2]+(got?", unlocked":", unlocks at "+CityArt.STAGE_AT[s2]+" units"));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);if(s2>0)cp.leftMargin=dp(6);row.addView(cell,cp);}
        strip.addView(row);add(content,strip,12);
        double price=Economy.price(COST[j],1.16,owned[j]);TextView buyOne=actionRow("Buy another unit","Adds "+rate(unitNet(j))+" · you own "+owned[j],"+1 unit · "+money(price),()->{if(!Economy.canSpend(cash,price)){toast("Need "+money(price-cash)+" more");return;}buyUnits(j,1,price);});Runnable upd1=()->styleBuy(buyOne,Economy.canSpend(cash,price));upd1.run();liveTickers.add(upd1);
        double gross=simulation.businessGross(j,RATE[j],owned[j]),costs=simulation.businessCosts(j,RATE[j],owned[j]),net=gross-costs;int next=CityArt.nextStageAt(owned[j]);
        LinearLayout fin=card();add(fin,FigmaUi.style(text("MONEY PICTURE",11,GOLD,true),FigmaUi.Style.LABEL_S),6);breakdownRow(fin,"Revenue",rate(gross),WHITE);breakdownRow(fin,"Running costs",rate(costs),RED);breakdownRow(fin,"Net profit",rate(net),net<0?RED:GREEN);breakdownRow(fin,"Tax ("+Math.round(Tax.rate(j)*100)+"% of profit)",taxStatusLine(j,now),MUTED);breakdownRow(fin,"Business value",money(Simulation.Business.saleValue(RESALE[j],owned[j],simulation.upgrades[j])),WHITE);breakdownRow(fin,"Next milestone",next>0?"New look at "+next+" units":"Final look reached",GOLD);add(content,fin,12);}

    /** Headquarters hub: current stage, next stage preview, requirement and progress. */
    void hqSheet(int stage,int tier,double worth){String[] names={"Shophouse office","Glass office","Corporate tower","Grand headquarters","Mega HQ campus"};int last=CityArt.HQ.length-1;
        int needTier=-1;for(int t=tier+1;t<EMPIRE_TIERS.length;t++)if(Math.round(t*last/(float)(EMPIRE_TIERS.length-1))>stage){needTier=t;break;}
        android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);LinearLayout s2=vertical();s2.setGravity(Gravity.CENTER_HORIZONTAL);s2.setPadding(dp(20),dp(14),dp(20),dp(22));
        s2.addView(gameText("YOUR HEADQUARTERS",12,GOLD,true));LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);LinearLayout.LayoutParams rwl=new LinearLayout.LayoutParams(-1,-2);rwl.topMargin=dp(10);s2.addView(row,rwl);
        for(int k=0;k<2;k++){int st=k==0?stage:Math.min(last,stage+1);if(k==1&&stage>=last)break;LinearLayout c=vertical();c.setGravity(Gravity.CENTER_HORIZONTAL);android.widget.ImageView iv=new android.widget.ImageView(this);iv.setImageResource(CityArt.HQ[st]);iv.setScaleType(android.widget.ImageView.ScaleType.FIT_END);if(k==1){android.graphics.ColorMatrix cm=new android.graphics.ColorMatrix();cm.setSaturation(.25f);iv.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));}c.addView(iv,new LinearLayout.LayoutParams(dp(130),dp(150)));
            c.addView(gameText(k==0?"NOW":"NEXT",11,k==0?GREEN:MUTED,true));TextView nm=gameText(names[st],14,WHITE,true);nm.setGravity(Gravity.CENTER);c.addView(nm);row.addView(c,new LinearLayout.LayoutParams(0,-2,1));if(k==0&&stage<last){TextView ar=gameText("›",30,GOLD,true);row.addView(ar);}}
        LinearLayout table=vertical();table.setPadding(dp(16),dp(8),dp(16),dp(8));table.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));
        if(needTier>0){double req=EMPIRE_TIER_AT[needTier];sheetRow(table,"Needs",money(req)+" net worth",WHITE);sheetRow(table,"You have",money(worth),GOLD);sheetRow(table,"Reward","New HQ look + celebration",GREEN);}else sheetRow(table,"Stage","Top headquarters reached",GREEN);
        if(simulation.founderShares>0||simulation.prestige>0)sheetRow(table,"Prestige",simulation.prestige+" · "+simulation.founderShares+" Founder Shares (+"+Math.round(simulation.founderShares*Prestige.BONUS_PER_SHARE*100)+"% income)",WHITE);LinearLayout.LayoutParams tbl=new LinearLayout.LayoutParams(-1,-2);tbl.topMargin=dp(14);s2.addView(table,tbl);
        if(needTier>0){double frac=Math.max(0,Math.min(1,worth/EMPIRE_TIER_AT[needTier]));LinearLayout.LayoutParams pb=new LinearLayout.LayoutParams(-1,dp(10));pb.topMargin=dp(12);s2.addView(new FigmaUi.SegmentBar(this,new double[]{frac,1-frac},new int[]{SAFFRON,0x33888888}),pb);TextView pc=FigmaUi.style(text(Math.round(frac*100)+"% of the way",12,MUTED,true),FigmaUi.Style.LABEL_S);pc.setLetterSpacing(0);LinearLayout.LayoutParams pcl=new LinearLayout.LayoutParams(-2,-2);pcl.topMargin=dp(4);s2.addView(pc,pcl);}
        TextView ok=FigmaUi.style(text("Close",15,GOLD,true),FigmaUi.Style.TITLE_S);ok.setGravity(Gravity.CENTER);ok.setMinHeight(dp(48));ok.setOnClickListener(v->d.dismiss());LinearLayout.LayoutParams ol=new LinearLayout.LayoutParams(-1,-2);ol.topMargin=dp(12);s2.addView(ok,ol);
        showEnamelSheet(d,s2,false);}
    void cityInfo(int k){if(!CityTravelPreview.ENABLED)return;double worth=cash+assets();int city=Math.max(simulation.city,Simulation.Progression.cityFor(worth));boolean un=k<=city;double need=CHAPTER_AT[Math.min(CHAPTER_AT.length-1,k)];
        actionSheet(iconTile(un?"check":"lock",un?Color.WHITE:MUTED,un?G_SAFFRON:PANEL2,72,34,36),Simulation.Progression.CITIES[k],un?(k==city?"Your current city":"Unlocked"):"Unlocks at "+money(need)+" net worth",
            un?new String[]{"Net worth"}:new String[]{"Needs","You have","Progress"},un?new String[]{money(worth)}:new String[]{money(need),money(worth),Math.round(Math.min(1,worth/need)*100)+"%"},un?new int[]{GOLD}:new int[]{WHITE,GOLD,GREEN},new String[0],new boolean[0],new Runnable[0]);}

    int avatarId(){return playerPrefs().getInt("avatar",0);}
    android.graphics.drawable.Drawable avatarArt(int i){int id=getResources().getIdentifier("avatar"+Math.max(0,Math.min(7,i)),"drawable",getPackageName());android.graphics.drawable.Drawable d=getDrawable(id);return d;}
    /** Eight illustrated founders; tap one to wear it in the header. */
    View avatarPicker(){android.widget.HorizontalScrollView hs=new android.widget.HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);LinearLayout row=new LinearLayout(this);row.setPadding(0,dp(8),0,dp(4));hs.addView(row);int cur=avatarId();for(int i=0;i<8;i++){final int k=i;android.widget.ImageView iv=new android.widget.ImageView(this);iv.setImageDrawable(avatarArt(i));iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);GradientDrawable o=new GradientDrawable();o.setShape(GradientDrawable.OVAL);o.setColor(FigmaUi.SECONDARY_SOFT);o.setStroke(dp(k==cur?3:1),k==cur?SAFFRON:0x33000000);iv.setBackground(o);iv.setPadding(dp(3),dp(3),dp(3),dp(3));iv.setClipToOutline(true);iv.setContentDescription("Avatar "+(i+1)+(k==cur?", selected":""));iv.setOnClickListener(v->{playerPrefs().edit().putInt("avatar",k).apply();for(int j=0;j<row.getChildCount();j++){GradientDrawable g=(GradientDrawable)row.getChildAt(j).getBackground();g.setStroke(dp(j==k?3:1),j==k?SAFFRON:0x33000000);}pulse(v);if(avatarView!=null)applyAvatar(avatarView);});LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(dp(52),dp(52));l.rightMargin=dp(10);row.addView(iv,l);}return hs;}
    View streakDots(int day){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);for(int i=1;i<=7;i++){View d=new View(this);GradientDrawable g=new GradientDrawable();g.setShape(GradientDrawable.OVAL);boolean done=i<day,now=i==day;g.setColor(done?GREEN:now?SAFFRON:0x22000000);d.setBackground(g);int sz=dp(i==7?10:8);LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(sz,sz);l.rightMargin=dp(5);r.addView(d,l);}r.setContentDescription("Login streak day "+day+" of 7");return r;}
    /** Reminders are off until the player asks for them, so offer them once (after a second business, never in QA test builds). */
    /** When each open, not yet late loan falls due (epoch ms). */
    long[] loanDueTimes(){int n=0;for(int k=0;k<Simulation.MAX_LOANS;k++)if(simulation.loanAmt[k]>0&&simulation.loanOver[k]==0&&simulation.loanTime[k]>0)n++;if(n==0)return null;long[] t=new long[n];int i=0;for(int k=0;k<Simulation.MAX_LOANS;k++)if(simulation.loanAmt[k]>0&&simulation.loanOver[k]==0&&simulation.loanTime[k]>0)t[i++]=System.currentTimeMillis()+(long)(simulation.loanTime[k]*1000);return t;}
    /** Reminders are on by default. Everyone who owns a shop is asked once (again in 1.0.5 for those who said "Not now") so the phone's notification permission is granted. */
    void maybeAskReminders(){if(BuildConfig.GATE_TEST_BUILD||isFinishing()||isDestroyed()||totalOwned()<1||playerPrefs().getBoolean("remindersAsked2",false)||Reminders.allowed(this)||!playerPrefs().getBoolean("reminders",true))return;playerPrefs().edit().putBoolean("remindersAsked2",true).apply();
        new android.app.AlertDialog.Builder(this,android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Allow reminders, Seth?").setMessage("Munim-ji will tell you when your tijori is full, your daily gift is ready, a tax bill or loan is due, or a festival starts. A few messages a day at most, and none at night. You can change this any time in Settings.").setPositiveButton("Yes, remind me",(d,w)->{playerPrefs().edit().putBoolean("reminders",true).apply();askNotifications();}).setNegativeButton("Not now",(d,w)->playerPrefs().edit().putBoolean("reminders",false).apply()).show();}
    void openNotificationSettings(){try{startActivity(new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));}catch(RuntimeException e){toast("Open Settings, Apps, Gully Tycoon, Notifications");}}
    void askNotifications(){if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},41);}
    static final String[] INFO_TITLES={"How to play","Privacy policy","Terms of use","Credits"};
    static final String[] INFO_BODY={
        "1. Tap a hustle to earn your first rupees.\n2. Open a business on an empty lot. Shops build for a short while, then earn on their own.\n3. Upgrade shops and hire a manager so they keep earning while you are away (up to the tijori limit).\n4. Pay your GST and income tax on time; a good record raises your reputation.\n5. Higher reputation unlocks licences for bigger businesses, new cities and the stock market.\n6. Grow your net worth to move up from Chai Tapri to Crorepati and beyond.",
        "Gully Tycoon is a single-player game. The game keeps progress and local profile settings on your device. Android may back up or transfer that app data depending on your device settings. In the store build, if you are signed in to Google Play Games, the game can save a copy of your progress in Play Games so it can be restored on another phone.\n\nReminders are created locally. Optional rewarded ads in the store build are served by Google AdMob; your ad privacy choices are available in Settings where applicable. Purchases are handled by Google Play. The game receives purchase records to deliver items, not payment card details.\n\nStart a new game resets local progress and keeps purchases and settings. Resetting does not erase Google Play Games backups or purchases. You can remove the Play Games backup for the signed-in player in Settings in the store build. Android copies and your Google account are separate. Uninstalling does not delete copies already backed up.",
        "Gully Tycoon is a game. All companies, stocks, prices and taxes in it are fictional and are not financial, investment or tax advice. In-game money has no real value and cannot be exchanged for real money.\n\nPurchases are processed by Google Play under its terms; the Seth Pass renews monthly until you cancel it in Google Play. Packs are delivered once per purchase.\n\nWe may update or rebalance the game to keep it fair and fun.",
        "Gully Tycoon\nDesign and direction: Prakash\nBuilt with Claude\nIllustrations: generated and hand-edited for this game\nFont and icons: see the store listing\n\nGully se Empire tak!"};
    void infoPage(int k){android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);LinearLayout box=vertical();box.setPadding(dp(20),dp(20),dp(20),dp(16));box.setBackground(IvoryEnamel.sheet(this,FigmaDarkTheme.dark));add(box,FigmaUi.style(text(INFO_TITLES[k],20,WHITE,true),FigmaUi.Style.TITLE_M),12);android.widget.ScrollView sv=new android.widget.ScrollView(this);TextView body=FigmaUi.style(text(INFO_BODY[k],14,WHITE,false),FigmaUi.Style.BODY_S);body.setTextSize(14);body.setLineSpacing(dp(3),1f);sv.addView(body);box.addView(sv,new LinearLayout.LayoutParams(-1,0,1));TextView ok=pillButton("CLOSE",SAFFRON,FigmaUi.ON_ACCENT,d::dismiss);LinearLayout.LayoutParams ol=new LinearLayout.LayoutParams(-1,dp(48));ol.topMargin=dp(14);box.addView(ok,ol);d.setContentView(box);if(d.getWindow()!=null){d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));d.getWindow().setLayout(Math.min(getResources().getDisplayMetrics().widthPixels-dp(32),dp(440)),(int)(getResources().getDisplayMetrics().heightPixels*0.72f));}d.show();}
    // The native intro owns only its overlay, not the onboarding navigation.
    static boolean introOn=true;
    final FirstRunIntro firstRunIntro=new FirstRunIntro(this);
    void intro(){firstRunIntro.show();}
    boolean reducedMotion(){try{if(android.provider.Settings.Global.getFloat(getContentResolver(),android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f)return true;}catch(RuntimeException ignored){}return playerPrefs().getBoolean("reduceMotion",false);}

    static final String[] NBH_NAMES={"Empty lots","First shop open","Busy street","Kirana corner","Growing market","Thriving bazaar"};
    /** Neighbourhood level from real progress; each level adds trees, lamps and benches to the city park. */
    int neighbourhoodLevel(){int types=typesOwned();double perMin=Math.max(0,income())*60;return (types>=1?1:0)+(types>=3?1:0)+(owned[1]>0?1:0)+(perMin>=1000?1:0)+(perMin>=10000?1:0);}
    void neighbourhoodCelebrate(){int lv=neighbourhoodLevel();int seen=playerPrefs().getInt("nbhSeen",-1);if(seen<0||lv<=seen){if(seen<0||lv<seen)playerPrefs().edit().putInt("nbhSeen",lv).apply();return;}playerPrefs().edit().putInt("nbhSeen",lv).apply();if(lv<=1||tutorialActive())return;final int l=lv;handler.postDelayed(()->celebrateArt("NEIGHBOURHOOD UPGRADED",NBH_NAMES[l],"New trees, lamps and benches appear around your shops",CityArt.TREE_NEEM),900);}


    // ===== v0.9 board review: illustrated icons, Munim-ji portrait, bottom tutorial bubble, store redesign =====
    android.widget.ImageView offerArt(String product){
        android.widget.ImageView iv=new android.widget.ImageView(this);
        iv.setImageDrawable(PlayfulMumbaiIcons.drawable(this,PlayfulMumbaiIcons.product(product)));
        iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return iv;
    }
    android.widget.ImageView art(String name){android.widget.ImageView iv=new android.widget.ImageView(this);android.graphics.drawable.Drawable painted=PlayfulMumbaiIcons.painted(this,name);if(painted!=null)iv.setImageDrawable(painted);else iv.setImageResource(CityArt.icon(name));iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return iv;}
    /** Round head-and-shoulders portrait of Munim-ji. */
    /** Munim-ji's face for the next portrait: munim_head (happy), munim_think (a tip), munim_worried (a warning). */
    String munimMood="munim_head";
    android.widget.FrameLayout munimPortrait(int size){android.widget.FrameLayout f=new android.widget.FrameLayout(this);GradientDrawable c=new GradientDrawable();c.setShape(GradientDrawable.OVAL);c.setColor(0xfffff3d6);c.setStroke(dp(2),G_SAFFRON);f.setBackground(c);f.setClipToOutline(true);android.widget.ImageView iv=new android.widget.ImageView(this);iv.setImageResource(CityArt.icon(munimMood));iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);android.widget.FrameLayout.LayoutParams il=new android.widget.FrameLayout.LayoutParams(-1,-1);il.topMargin=dp(Math.max(2,size/12));f.addView(iv,il);return f;}
    android.widget.FrameLayout cityFrame;View adviceBubble;
    /** Munim-ji lives in a 48 dp portrait button (top-left, inside the map); a dot means he has a tip. */
    View advisor(android.widget.FrameLayout f,String[] tip){cityFrame=f;if(tutorialActive())return null;
        munimMood=tipMood(tip);android.widget.FrameLayout b=munimPortrait(48);munimMood="munim_head";
        b.setClickable(true);b.setFocusable(true);b.setContentDescription("Ask Munim-ji");
        b.setOnClickListener(v->{buzz(v);askMunim();});
        boolean important=tip[1].equals("tax")||tip[1].startsWith("build:");
        android.widget.FrameLayout wrap=new android.widget.FrameLayout(this);
        wrap.addView(b,new android.widget.FrameLayout.LayoutParams(dp(48),dp(48),Gravity.CENTER));
        if(important){
            View dot=new View(this);dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            GradientDrawable dg=new GradientDrawable();dg.setShape(GradientDrawable.OVAL);dg.setColor(0xffe5383b);dg.setStroke(dp(2),Color.WHITE);dot.setBackground(dg);
            wrap.addView(dot,new android.widget.FrameLayout.LayoutParams(dp(14),dp(14),Gravity.TOP|Gravity.END));
        }
        return wrap;
    }
    String tipMood(String[] tip){return tip[1].equals("tax")||tip[0].contains("closed")||tip[0].contains("overdue")?"munim_worried":"munim_think";}
    void showAdvice(String[] tip){if(cityFrame==null)return;if(adviceBubble!=null&&adviceBubble.getParent()!=null)((android.view.ViewGroup)adviceBubble.getParent()).removeView(adviceBubble);
        munimMood=tipMood(tip);View card=speechBubble(null,tip[0],null,false,()->{munimAction(tip[1]);});munimMood="munim_head";adviceBubble=card;android.widget.FrameLayout.LayoutParams lp=new android.widget.FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);lp.setMargins(dp(12),0,dp(72),dp(12));cityFrame.addView(card,lp);card.setAlpha(0f);card.animate().alpha(1f).setDuration(reducedMotion()?0:180).start();final View c=card;handler.postDelayed(()->{if(c.getParent()!=null)c.animate().alpha(0f).setDuration(200).withEndAction(()->{if(c.getParent()!=null)((android.view.ViewGroup)c.getParent()).removeView(c);}).start();},6000);}
    /** Speech bubble: round Munim-ji portrait, optional step dots, title, one line, optional Skip. Tapping the bubble does its action. */
    View speechBubble(String title,String line,int[] dots,boolean skip,Runnable action){LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(10),dp(10),dp(8),dp(10));GradientDrawable bg=shape(Color.WHITE,16);bg.setStroke(dp(2),G_SAFFRON);card.setBackground(bg);card.setElevation(dp(6));
        card.addView(munimPortrait(56),new LinearLayout.LayoutParams(dp(56),dp(56)));LinearLayout col=vertical();LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(0,-2,1);cl.leftMargin=dp(10);card.addView(col,cl);
        if(dots!=null){LinearLayout dr=new LinearLayout(this);for(int k=0;k<dots[1];k++){View d=new View(this);GradientDrawable dg=new GradientDrawable();dg.setShape(GradientDrawable.OVAL);dg.setColor(k<=dots[0]?G_SAFFRON:0xffe8dfcf);d.setBackground(dg);LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(dp(k==dots[0]?10:7),dp(k==dots[0]?10:7));dl.rightMargin=dp(5);dl.gravity=Gravity.CENTER_VERTICAL;dr.addView(d,dl);}col.addView(dr);}
        if(title!=null){TextView t=gameText(title,17,0xff1e2240,true);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-2,-2);tl.topMargin=dp(dots!=null?5:0);col.addView(t,tl);}
        TextView sv=FigmaUi.style(text(line,14,0xff4b4f6b,false),FigmaUi.Style.BODY_S);sv.setTextColor(0xff4b4f6b);sv.setMaxLines(3);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-2,-2);sl.topMargin=dp(2);col.addView(sv,sl);
        if(skip){TextView sk=FigmaUi.style(text("Skip",14,0xff8a8068,true),FigmaUi.Style.LABEL_M);sk.setLetterSpacing(0);sk.setGravity(Gravity.CENTER);sk.setMinWidth(dp(48));sk.setMinHeight(dp(48));sk.setContentDescription("Skip the tutorial");sk.setOnClickListener(v->{playerPrefs().edit().putInt("tutStep",99).apply();toast("Tutorial skipped");showTab(0);});card.addView(sk);}
        if(action!=null){card.setClickable(true);card.setOnClickListener(v->{buzz(v);action.run();});}
        card.setContentDescription((title!=null?title+". ":"")+line);return card;}
    boolean starterSupplyGoal(){return supplyTrial()&&preKirana()&&owned[0]>0;}
    ChaiRecovery.State chaiRecoveryState(long now){
        boolean activeHustle=false;
        for(int k=0;k<Hustle.MAX_SLOTS;k++)if(simulation.hustle.active(k)){activeHustle=true;break;}
        return ChaiRecovery.state(starterSupplyGoal(),cash,supplies.available(0,owned[0]),
            taxSuspended(0),activeHustle,chaiRecoveryDue,now);
    }
    String chaiRecoveryLabel(long now){
        switch(chaiRecoveryState(now)){
            case AVAILABLE:return "Start supply order · Free";
            case IN_PROGRESS:return "Delivery in "+BusinessStatus.remainingTime(chaiRecoveryDue-now);
            case READY:return "Collect Chai supplies";
            default:return "Go to Hustles";
        }
    }
    void runChaiRecovery(){
        settle();
        final long now=System.currentTimeMillis();
        final ChaiRecovery.State action=chaiRecoveryState(now);
        if(action==ChaiRecovery.State.IN_PROGRESS){toast(chaiRecoveryLabel(now));return;}
        if(action==ChaiRecovery.State.HIDDEN){showTab(0);return;}
        if(cloudRestoring||!ChaiRecovery.persist(snapshot(),action,now,state->saveStore.save(state,now))){
            toast("Could not save this order. Please try again.");return;
        }
        if(action==ChaiRecovery.State.AVAILABLE){
            chaiRecoveryDue=ChaiRecovery.newDeadline(now);
            toast("Supply order started. No cash or ads needed.");
        }else{
            chaiRecoveryDue=0;
            supplies.refill(0,ChaiRecovery.STOCK_CREDITS);
            toast("Chai supplies delivered. Sales resumed.");
        }
        lastDiskSave=now;recordClock(lastSaved);saveFailureShown=false;cloudUpload(false);showTab(0);
    }
    StarterSales.Action starterAction(){
        return StarterSales.next(cash,kiranaPrice(),supplies.available(0,owned[0]),
            supplies.refillPrice(0,supplies.refillCredits(0,owned[0])),taxSuspended(0),chaiRecoveryState(System.currentTimeMillis()));
    }
    void showStarterHustles(){
        if(!preKirana()||totalOwned()<1){openEmpire(12);return;}
        homePanel=0;
        if(selectedTab!=0||content.findViewWithTag("firstSessionHustles")==null||hustleTickers.isEmpty())showTab(0);
        scroll.post(()->{
            if(selectedTab!=0)return;
            View to=content.findViewWithTag("firstSessionHustles");
            if(to!=null){scroll.smoothScrollTo(0,Math.max(0,to.getTop()-dp(6)));}
        });
    }
    /** Live stock, progress and one next action. These are display-only checks; purchases still
     * go through the normal economy, licence, durable save and construction paths. */
    View kiranaSupplyGoal(boolean showSkip){
        boolean dark=FigmaDarkTheme.dark;
        int ink=dark?0xffffedd2:IvoryEnamel.COCOA,soft=dark?0xffd9b991:IvoryEnamel.COCOA_SOFT;
        LinearLayout panel=vertical();panel.setPadding(dp(12),dp(6),dp(12),dp(10));
        GradientDrawable face=gradient(dark?0xff43372c:0xfffffbef,dark?0xff2e2823:0xffffedcf,18);
        face.setStroke(dp(1),dark?0xff856a4b:0xffd8af75);panel.setBackground(face);panel.setElevation(dp(2));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout title=vertical();row.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView tag=text("NEXT BUSINESS",9,soft,true);tag.setLetterSpacing(.08f);add(title,tag,1);
        add(title,gameText("Open your Kirana Shop",17,ink,true),0);
        if(showSkip){
            TextView skip=text("Skip",13,soft,true);skip.setGravity(Gravity.CENTER);skip.setMinWidth(dp(48));skip.setMinHeight(dp(48));
            skip.setContentDescription("Skip the tutorial");skip.setFocusable(true);
            skip.setOnClickListener(v->{playerPrefs().edit().putInt("tutStep",99).apply();showTab(0);});row.addView(skip);
        }
        add(panel,row,3);
        TextView remaining=gameText("",13,ink,true);add(panel,remaining,4);
        FigmaUi.SegmentBar progress=new FigmaUi.SegmentBar(this,new double[]{0,1},new int[]{0xff579945,0xffe4c99e});
        progress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        panel.addView(progress,new LinearLayout.LayoutParams(-1,dp(5)));spacer(panel,3);
        TextView stock=text("",13,soft,true);stock.setMinHeight(dp(46));stock.setGravity(Gravity.CENTER_VERTICAL);
        stock.setFocusable(true);stock.setOnClickListener(v->{buzz(v);supplyPopup(0);});add(panel,stock,1);
        TextView go=gameButton("Go to Hustles",true,()->{
            switch(starterAction()){
                case OPEN_KIRANA:buyUnits(1,1,kiranaPrice());break;
                case RESTOCK:supplyPopup(0);break;
                case STOCK_ORDER:runChaiRecovery();break;
                case TAXES:openEmpire(6);break;
                default:showStarterHustles();break;
            }
        });
        add(panel,go,0);
        Runnable refresh=()->{
            if(!starterSupplyGoal())return;
            final StarterSales.Action action=starterAction();
            final double price=kiranaPrice(),left=supplies.available(0,owned[0]);
            final boolean tax=taxSuspended(0), ready=Economy.canSpend(cash,price);
            final String state=tax?"Chai Stall closed · Taxes due":left<=0?"Chai Stall out of stock · Sales paused":
                    "Chai selling · "+(left<60?"Under 1 min":Math.round(Math.ceil(left/60))+" min")+" of stock";
            stock.setText(state+"  ›");stock.setContentDescription(state+". View supplies.");
            stock.setTextColor(tax||left<=0?(dark?0xfff6b78c:0xff8b431d):soft);
            remaining.setText(action==StarterSales.Action.STOCK_ORDER?"A free delivery will get Chai selling again":ready?"You have enough cash":money(Math.ceil(Math.max(0,price-cash)))+" more to open Kirana");
            final double part=Math.max(0,Math.min(1,cash/price));
            progress.values[0]=part;progress.values[1]=1-part;progress.invalidate();
            String cta;
            switch(action){
                case OPEN_KIRANA:cta="Open Kirana • "+money(price);break;
                case RESTOCK:cta="Review Chai Supplies";break;
                case STOCK_ORDER:cta=chaiRecoveryLabel(System.currentTimeMillis());break;
                case TAXES:cta="Review taxes";break;
                default:cta="Go to Hustles";break;
            }
            go.setText(cta);go.setContentDescription(cta);
        };
        refresh.run();liveTickers.add(refresh);return panel;
    }
    /** Dock the first objective below the map. The plot stays visible and tappable. */
    View chaiMission(){
        boolean dark=FigmaDarkTheme.dark;
        int ink=dark?0xffffedd2:IvoryEnamel.COCOA, soft=dark?0xffd9b991:IvoryEnamel.COCOA_SOFT;
        LinearLayout panel=vertical();panel.setPadding(dp(12),dp(7),dp(12),dp(10));
        GradientDrawable face=gradient(dark?0xff43372c:0xfffffbef,dark?0xff2e2823:0xffffedcf,18);
        face.setStroke(dp(1),dark?0xff856a4b:0xffd8af75);panel.setBackground(face);panel.setElevation(dp(2));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.FrameLayout emblem=new android.widget.FrameLayout(this);
        emblem.setBackground(shape(dark?0xff684c2f:0xfff6dfb6,13));
        emblem.addView(art("business"),new android.widget.FrameLayout.LayoutParams(dp(42),dp(42),Gravity.CENTER));
        row.addView(emblem,new LinearLayout.LayoutParams(dp(50),dp(50)));
        LinearLayout copy=vertical();LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.leftMargin=dp(10);
        TextView kicker=text("FIRST BUSINESS",9,soft,true);kicker.setLetterSpacing(.08f);add(copy,kicker,1);
        add(copy,gameText("Build your Chai Stall",17,ink,true),0);row.addView(copy,cp);
        TextView skip=text("Skip",13,soft,true);skip.setGravity(Gravity.CENTER);skip.setMinimumWidth(dp(48));skip.setMinimumHeight(dp(48));
        skip.setContentDescription("Skip the tutorial");skip.setFocusable(true);
        skip.setOnClickListener(v->{playerPrefs().edit().putInt("tutStep",99).apply();showTab(0);});
        row.addView(skip,new LinearLayout.LayoutParams(-2,-2));add(panel,row,7);
        final double price=chaiPrice();
        TextView build=gameButton("Build Chai Stall • "+money(price),cash>=price,()->buyUnits(0,1,price));
        build.setContentDescription("Build Chai Stall for "+money(price));add(panel,build,0);
        return panel;
    }
    static int blend(int a,int b,float t){return Color.rgb((int)(Color.red(a)+(Color.red(b)-Color.red(a))*t),(int)(Color.green(a)+(Color.green(b)-Color.green(a))*t),(int)(Color.blue(a)+(Color.blue(b)-Color.blue(a))*t));}
    private IvoryEnamel.Role enamelRole(int fill,int ink){
        if(fill==SAFFRON || fill==G_SAFFRON || fill==GREEN)return IvoryEnamel.Role.PRIMARY;
        if(fill==RED)return IvoryEnamel.Role.DESTRUCTIVE;
        if(fill==PANEL2 && ink==MUTED)return IvoryEnamel.Role.UNAVAILABLE;
        return IvoryEnamel.Role.SECONDARY;
    }

    private void styleEnamel(TextView button,IvoryEnamel.Role role){
        // Some buy buttons update with the existing live income ticker. Don't replace the
        // drawable while a finger is down or allocate it every time the cash number updates.
        if(button.getBackground() instanceof IvoryEnamel.ButtonFace
                && ((IvoryEnamel.ButtonFace)button.getBackground()).role==role)return;
        int side=Math.max(dp(10),button.getPaddingLeft());
        int top=button.getPaddingTop();
        int bottom=Math.max(dp(4),button.getPaddingBottom());
        button.setBackground(IvoryEnamel.button(this,role,FigmaDarkTheme.dark));
        button.setTextColor(IvoryEnamel.label(role,FigmaDarkTheme.dark));
        button.setPadding(side,top,side,bottom);
    }

    private android.graphics.drawable.Drawable gameFace(boolean enabled){
        return IvoryEnamel.button(this,enabled?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.UNAVAILABLE,FigmaDarkTheme.dark);
    }

    /** One game panel shell shared by non-system Android dialogs. The window respects phone
     * insets and caps content height rather than hiding actions below the fold. */
    private void showEnamelSheet(android.app.Dialog dialog,View body,boolean centered){
        int left=body.getPaddingLeft(), top=body.getPaddingTop();
        int right=body.getPaddingRight(), bottom=body.getPaddingBottom();
        body.setBackground(IvoryEnamel.sheet(this,FigmaDarkTheme.dark));
        body.setPadding(left,top,right,bottom);
        ScrollView viewport=new ScrollView(this){
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                int usable=Math.max(0,getResources().getDisplayMetrics().heightPixels-dp(32));
                int cap=Math.round(usable*(centered?.85f:.91f));
                int parent=View.MeasureSpec.getSize(heightSpec);
                if(View.MeasureSpec.getMode(heightSpec)!=View.MeasureSpec.UNSPECIFIED)cap=Math.min(cap,parent);
                super.onMeasure(widthSpec,View.MeasureSpec.makeMeasureSpec(cap,View.MeasureSpec.AT_MOST));
            }
        };
        viewport.setVerticalScrollBarEnabled(false);
        viewport.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        viewport.addView(body,new android.widget.FrameLayout.LayoutParams(-1,-2));
        dialog.setContentView(viewport);
        android.view.Window window=dialog.getWindow();
        if(window!=null){
            window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            window.setGravity(centered?Gravity.CENTER:Gravity.BOTTOM);
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(.66f);
            window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            android.view.WindowManager.LayoutParams lp=window.getAttributes();
            lp.y=centered?0:dp(10); window.setAttributes(lp);
        }
        dialog.show();
        if(window!=null)window.setLayout(Math.min(getResources().getDisplayMetrics().widthPixels-dp(24),dp(480)),-2);
    }

    private void sheetTitle(TextView title,int size){
        title.setTypeface(FigmaUi.gameHeavy());
        title.setTextSize(size);
        title.setGravity(Gravity.CENTER);
        title.setLineSpacing(dp(2),1f);
        if(android.os.Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
    }

    private TextView sheetDismiss(String label,Runnable action){
        TextView button=pillButton(label,PANEL2,WHITE,action);
        button.setMinHeight(dp(48));
        button.setTextSize(14);
        return button;
    }
    TextView gameButton(String label,boolean enabled,Runnable action){TextView b=gameText(label,16,enabled?FigmaUi.ON_ACCENT:0xff6f6a60,true);b.setGravity(Gravity.CENTER);b.setSingleLine(true);b.setMinHeight(dp(52));b.setPadding(dp(14),0,dp(14),dp(4));styleEnamel(b,enabled?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.UNAVAILABLE);b.setClickable(true);b.setFocusable(true);FigmaUi.fitWidth(b,12);b.setContentDescription(label);
        if(enabled){b.setOnClickListener(v->{buzz(v);action.run();});pressBounce(b);}else b.setOnClickListener(v->toast(label));return b;}
    Hustle freshHustles(long now){Hustle h=simulation.hustle;h.slots=hustleSlots();h.beginner=owned[1]==0&&!building(1)&&h.done==0;double[] net=new double[owned.length];for(int i=0;i<owned.length;i++)net[i]=owned[i]>0&&!taxSuspended(i)?Math.max(0,businessNet(i)):0;h.refill(owned,net,now);return h;}
    /** Chai Stall → Kirana: one clear action per phase; the same card shows on the map and (after Skip) below it. */
    View firstSessionCard(boolean overMap){final long now=System.currentTimeMillis();final double chaiP=chaiPrice(),kP=kiranaPrice();
        final int ink=overMap?IvoryEnamel.COCOA:WHITE,soft=overMap?IvoryEnamel.COCOA_SOFT:MUTED;
        LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(8),dp(6),dp(10),dp(10));card.setBackground(IvoryEnamel.sheet(this,!overMap&&FigmaDarkTheme.dark));card.setElevation(dp(overMap?4:1));
        android.widget.ImageView mu=new android.widget.ImageView(this);mu.setImageResource(CityArt.MUNIM);mu.setAdjustViewBounds(true);mu.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);card.addView(mu,new LinearLayout.LayoutParams(dp(30),dp(50)));
        LinearLayout col=vertical();LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(0,-2,1);cl.leftMargin=dp(8);card.addView(col,cl);
        int phase=owned[0]==0&&!building(0)?0:owned[0]==0?1:2;
        String title,line=null;
        if(phase==0){title="Build your Chai Stall";line="Tap the glowing plot or the button.";}
        else if(phase==1){title="Your Chai Stall is opening";line="Opens in "+FigmaUi.duration(Math.max(1,Construction.remainingMs(simulation.building[0],simulation.buildUntil[0],now)/1000+1))+(supplyTrial()?". Starter stock is included.":". It will earn on its own.");}
        else{title="Chai Stall earns "+money(Math.max(0,businessNet(0))*60)+" a minute";line=null;}
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);col.addView(head);
        TextView tt=gameText(title,16,ink,true);tt.setMaxLines(2);head.addView(tt,new LinearLayout.LayoutParams(0,-2,1));
        if(overMap){TextView skip=FigmaUi.style(text("Skip",13,soft,true),FigmaUi.Style.LABEL_M);skip.setGravity(Gravity.CENTER);skip.setMinWidth(dp(48));skip.setMinHeight(dp(36));skip.setContentDescription("Skip the tutorial");skip.setOnClickListener(v->{playerPrefs().edit().putInt("tutStep",99).apply();showTab(0);});head.addView(skip);}
        final TextView sv=FigmaUi.style(text(line==null?"":line,13,soft,false),FigmaUi.Style.BODY_S);sv.setTextColor(soft);if(line!=null)col.addView(sv);
        String desc=(overMap?"Tutorial step ":"Next goal. Step ")+(phase+1)+" of 3. "+title+". "+(line==null?"":line);final Runnable[] cardAct={null};
        if(phase==0){cardAct[0]=cash>=chaiP?()->buyUnits(0,1,chaiP):null;TextView go=gameButton("Build Chai Stall • "+money(chaiP),cash>=chaiP,()->buyUnits(0,1,chaiP));LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-1,-2);gl.topMargin=dp(4);col.addView(go,gl);if(overMap)pulse(go);}
        if(phase==2){
            if(cash>=kP){cardAct[0]=()->buyUnits(1,1,kP);TextView go=gameButton("Open Kirana • "+money(kP),true,()->buyUnits(1,1,kP));LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(-1,-2);gl.topMargin=dp(6);col.addView(go,gl);if(overMap)pulse(go);desc+=" Open Kirana "+money(kP);}
            else{final TextView gap=gameText(money(Math.ceil(kP-cash))+" more to open Kirana",15,G_SAFFRON,true);gap.setContentDescription("Short by "+money(Math.ceil(kP-cash))+" to open Kirana");LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-2,-2);gp.topMargin=dp(2);col.addView(gap,gp);desc+=" "+money(kP-cash)+" more to open Kirana.";
                final Hustle h=freshHustles(now);int ready=-1,run=-1,offer=-1;for(int k=0;k<Hustle.MAX_SLOTS;k++){if(h.ready(k,now)){if(ready<0)ready=k;}else if(h.active(k)){if(run<0)run=k;}else if(h.hasOffer(k)&&offer<0&&!taxSuspended(h.biz[k]))offer=k;}
                final int kr=ready,ko=offer;final boolean running=run>=0;
                if(kr>=0){TextView b=gameButton("Collect "+money(h.collectValue(kr,now)),true,()->collectHustle(kr));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(6);col.addView(b,bp);}
                else if(ko>=0){TextView b=gameButton("Start hustle • pays "+money(h.payout[ko]*(1+h.reputationBonus())),cash>=h.cost[ko],()->startHustle(ko));b.setContentDescription("Start a "+h.minutes[ko]+" minute hustle: "+Hustle.JOBS[h.biz[ko]][h.job[ko]]+", pays "+money(h.payout[ko]*(1+h.reputationBonus())));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.topMargin=dp(6);col.addView(b,bp);}
                else if(running){TextView hl=FigmaUi.style(text("Hustle running. Collect it when ready.",12,soft,false),FigmaUi.Style.BODY_S);hl.setTextColor(soft);col.addView(hl);}
                final String sig=kr+","+ko+","+running;
                liveTickers.add(()->{if(cash>=kP){handler.post(()->{if(preKirana())showTab(0);});return;}gap.setText(money(Math.ceil(kP-cash))+" more to open Kirana");long tn=System.currentTimeMillis();Hustle hh=simulation.hustle;int r2=-1,o2=-1;boolean ru=false;for(int k=0;k<Hustle.MAX_SLOTS;k++){if(hh.ready(k,tn)){if(r2<0)r2=k;}else if(hh.active(k))ru=true;else if(hh.hasOffer(k)&&o2<0&&!taxSuspended(hh.biz[k]))o2=k;}if(!(r2+","+o2+","+ru).equals(sig))handler.post(()->{if(preKirana())showTab(0);});});}
        }
        card.setContentDescription(desc);return card;}

    // ---- Store (board review): hero offer, Seth Pass, Boosts grid, Tijori grid; one-line benefits ----
    void shopScreen(){add(content,backTitle(shell(ShellLanguage.Key.STORE),shell(ShellLanguage.Key.BACK_MENU)),12);int fest=festivalNow();double ips=Math.max(0,income());
        if(Store.FAKE){TextView n=FigmaUi.style(text(shell(ShellLanguage.Key.STORE_TEST),12,GOLD,true),FigmaUi.Style.LABEL_S);n.setLetterSpacing(0);add(content,n,8);}
        boolean starter=starterOffer()&&!ent(Shop.STARTER);
        if(starter){long first=playerPrefs().getLong("firstSeen",System.currentTimeMillis());long left=Math.max(0,first+Shop.STARTER_WINDOW_MS-System.currentTimeMillis());heroOffer(Shop.STARTER,shell(ShellLanguage.Key.STARTER_PACK),shellFormat(ShellLanguage.Key.TIMER_LEFT,FigmaUi.duration(left/1000+1)),new String[]{shell(ShellLanguage.Key.STARTER_INCOME),shell(ShellLanguage.Key.STARTER_HUSTLE),shell(ShellLanguage.Key.GOLD_FRAME)},null,0xff4c2a9a,0xff2a1a5e);}
        heroOffer(Shop.PASS,shell(ShellLanguage.Key.SETH_PASS),isPremium()?shell(ShellLanguage.Key.OFFER_ACTIVE):shell(ShellLanguage.Key.POPULAR),new String[]{shell(ShellLanguage.Key.AUTO_TAX),shell(ShellLanguage.Key.OFFLINE_12),shell(ShellLanguage.Key.ADLESS_REWARDS)},shell(ShellLanguage.Key.PASS_MONTH),0xff7a3e0a,0xff4a2508);
        if(fest>=0)heroOffer(Shop.FESTIVAL,shellFormat(ShellLanguage.Key.FEST_BUNDLE,Shop.FESTIVAL_NAMES[fest]),shell(ShellLanguage.Key.FEST_ONLY),new String[]{shellFormat(ShellLanguage.Key.CASH_NOW,money(Shop.cash(Shop.FESTIVAL_H,Shop.FESTIVAL_MIN,ips))),shell(ShellLanguage.Key.FEST_FRAME)},null,0xffc2410c,0xff9a3412);
        sectionHeader(shell(ShellLanguage.Key.BOOSTS),"",null);LinearLayout r1=new LinearLayout(this);r1.setBaselineAligned(false);shopTile(r1,Shop.INCOME_X2,shell(ShellLanguage.Key.INCOME_X2),shell(ShellLanguage.Key.FOREVER),null,64);shopTile(r1,Shop.REMOVE_ADS,shell(ShellLanguage.Key.NO_ADS),isPremium()?shell(ShellLanguage.Key.IN_PASS):shell(ShellLanguage.Key.SKIP_VIDEO),null,64);add(content,r1,10);
        LinearLayout r2=new LinearLayout(this);r2.setBaselineAligned(false);shopTile(r2,Shop.SKIPS,shell(ShellLanguage.Key.SKIP_PACK),shellFormat(ShellLanguage.Key.YOU_HAVE,simulation.skips),null,64);View pad=new View(this);LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(0,1,1);pl.leftMargin=dp(10);r2.addView(pad,pl);add(content,r2,14);
        sectionHeader(shell(ShellLanguage.Key.TIJORI_CASH),"",null);LinearLayout r3=new LinearLayout(this);r3.setBaselineAligned(false);
        shopTile(r3,Shop.TIJORI_S,"+"+money(Shop.cash(Shop.TIJORI_S_H,Shop.TIJORI_S_MIN,ips)),shell(ShellLanguage.Key.INCOME_4H),null,52);shopTile(r3,Shop.TIJORI_M,"+"+money(Shop.cash(Shop.TIJORI_M_H,Shop.TIJORI_M_MIN,ips)),shell(ShellLanguage.Key.INCOME_1D),shell(ShellLanguage.Key.BEST_VALUE),62);shopTile(r3,Shop.TIJORI_L,"+"+money(Shop.cash(Shop.TIJORI_L_H,Shop.TIJORI_L_MIN,ips)),shell(ShellLanguage.Key.INCOME_4D),null,72);add(content,r3,16);
        if(BuildConfig.MANAGER_CHECKOUT_BUILD && managedSuppliesEnabled()) permanentManagersCard();
        TextView restore=FigmaUi.style(text(shell(ShellLanguage.Key.RESTORE_IAP),15,GOLD,true),FigmaUi.Style.TITLE_S);restore.setGravity(Gravity.CENTER);restore.setMinHeight(dp(48));restore.setOnClickListener(v->{Store.restore();toast(shell(ShellLanguage.Key.CHECK_IAP));});add(content,restore,4);
        add(content,FigmaUi.style(text(shell(ShellLanguage.Key.STORE_RULES),12,FigmaUi.TERTIARY_TEXT,false),FigmaUi.Style.BODY_S),16);}
    void permanentManagersCard(){
        LinearLayout card=card();add(card,gameText(shell(ShellLanguage.Key.MGR_STORE),20,WHITE,true),8);
        add(card,text(shell(ShellLanguage.Key.MGR_TERMS),14,MUTED,false),10);
        boolean any=false;
        for(int j=0;j<owned.length;j++){
            final int business=j;
            boolean active=hasPermanentManager(j);
            if(owned[j]<=0&&!active)continue;
            any=true;
            String id=SupplyManager.productId(j),price=Store.managerPrice(id);
            add(card,text(NAMES[j],15,WHITE,true),4);
            String label=active?shell(ShellLanguage.Key.OWNED_MARK):price==null?shell(ShellLanguage.Key.MGR_UNAVAILABLE):shellFormat(ShellLanguage.Key.MGR_BUY,price);
            TextView go=managerButton(label,!active&&price!=null?IvoryEnamel.Role.PRIMARY:IvoryEnamel.Role.UNAVAILABLE,()->{
                if(active||price==null){toast(label);return;}
                String quote=Store.managerPrice(id);
                if(quote==null||!quote.equals(price)||owned[business]<=0||hasPermanentManager(business)){
                    toast(shell(ShellLanguage.Key.MGR_REVIEW_OFFER));return;
                }
                Store.buyManager(this,id,quote);
            });
            add(card,go,8);
        }
        if(!any)add(card,text(shell(ShellLanguage.Key.MGR_EMPTY_STORE),14,MUTED,false),0);
        add(content,card,12);
    }
    View priceButton(String id){boolean own=packOwned(id);String label=own?(id.equals(Shop.PASS)?shell(ShellLanguage.Key.ACTIVE_MARK):shell(ShellLanguage.Key.OWNED_MARK)):priceOf(id).replace("/month","");TextView b=pillButton(label,own?PANEL2:SAFFRON,own?GREEN:FigmaUi.ON_ACCENT,()->buyPack(id));b.setMinWidth(dp(96));b.setContentDescription((own?shellFormat(ShellLanguage.Key.OWN_A11Y,Shop.NAME[Shop.index(id)],label):shellFormat(ShellLanguage.Key.BUY_A11Y,Shop.NAME[Shop.index(id)],label)));return b;}
    void heroOffer(String id,String title,String tag,String[] chips,String foot,int top,int bottom){LinearLayout c=vertical();c.setPadding(dp(16),dp(16),dp(16),dp(16));c.setBackground(gradient(top,bottom,20));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);c.addView(row);row.addView(offerArt(id),new LinearLayout.LayoutParams(dp(104),dp(104)));LinearLayout col=vertical();LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(0,-2,1);cl.leftMargin=dp(14);row.addView(col,cl);
        TextView tg=gameText(tag,11,0xff3b2414,true);tg.setPadding(dp(8),dp(3),dp(8),dp(4));tg.setBackground(shape(0xffffd66b,8));col.addView(tg,new LinearLayout.LayoutParams(-2,-2));TextView t=gameText(title,22,Color.WHITE,true);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-2,-2);tl.topMargin=dp(6);col.addView(t,tl);
        for(String ch:chips){TextView cv=FigmaUi.style(text("✓  "+ch,14,Color.WHITE,true),FigmaUi.Style.BODY_S);cv.setTextColor(0xf2ffffff);LinearLayout.LayoutParams vl=new LinearLayout.LayoutParams(-2,-2);vl.topMargin=dp(3);col.addView(cv,vl);}
        View b=priceButton(id);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(52));bl.topMargin=dp(14);c.addView(b,bl);
        if(foot!=null){TextView fv=FigmaUi.style(text(foot,12,Color.WHITE,false),FigmaUi.Style.BODY_S);fv.setTextColor(0xccffffff);fv.setGravity(Gravity.CENTER);LinearLayout.LayoutParams fl=new LinearLayout.LayoutParams(-1,-2);fl.topMargin=dp(8);c.addView(fv,fl);}
        c.setContentDescription(title+". "+String.join(", ",chips));add(content,c,12);}
    void shopTile(LinearLayout row,String id,String title,String line,String badge,int artDp){android.widget.FrameLayout f=new android.widget.FrameLayout(this);GradientDrawable g=shape(PANEL,20);g.setStroke(dp(badge!=null?2:1),badge!=null?0xff16a34a:FigmaDarkTheme.BORDER);f.setBackground(g);
        LinearLayout c=vertical();c.setGravity(Gravity.CENTER_HORIZONTAL);c.setPadding(dp(10),dp(14),dp(10),dp(12));android.widget.FrameLayout artBox=new android.widget.FrameLayout(this);artBox.addView(offerArt(id),new android.widget.FrameLayout.LayoutParams(dp(artDp),dp(artDp),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));c.addView(artBox,new LinearLayout.LayoutParams(-1,dp(76)));
        TextView t=gameText(title,16,WHITE,true);t.setGravity(Gravity.CENTER);t.setSingleLine(true);FigmaUi.fitWidth(t,11);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-1,-2);tl.topMargin=dp(6);c.addView(t,tl);TextView l=FigmaUi.style(text(line,12,MUTED,false),FigmaUi.Style.BODY_S);l.setGravity(Gravity.CENTER);l.setSingleLine(true);FigmaUi.fitWidth(l,10);c.addView(l,new LinearLayout.LayoutParams(-1,-2));
        View b=priceButton(id);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(44));bl.topMargin=dp(10);c.addView(b,bl);f.addView(c,new android.widget.FrameLayout.LayoutParams(-1,-2));
        if(badge!=null){TextView bd=gameText(badge,11,Color.WHITE,true);bd.setPadding(dp(8),dp(3),dp(8),dp(4));bd.setBackground(shape(0xff16a34a,8));android.widget.FrameLayout.LayoutParams bdl=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);bdl.topMargin=dp(6);f.addView(bd,bdl);}
        f.setContentDescription(Shop.NAME[Shop.index(id)]+": "+title+", "+line);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(row.getChildCount()>0)lp.leftMargin=dp(10);row.addView(f,lp);}

    // ===== v0.9 long game: construction timers, licences, shop =====
    boolean building(int j){return j>=0&&j<owned.length&&simulation.building[j]>0;}
    int licenceRep(){return Construction.reputation(simulation.hustle.done,simulation.taxOnTime);}
    boolean licensed(int j){if(!Construction.licensed(j,owned[j],simulation.building[j],licenceRep()))return false;return !Construction.licencesOn||owned[j]>0||simulation.building[j]>0||Construction.licenceNeed(j)<=0||licenceGranted(j);}
    /** Licences are applied for: reputation makes you eligible, then you pay a one-time fee (10% of the first shop's price). */
    boolean licenceGranted(int j){return j>=0&&j<owned.length&&(licenceMask&(1<<j))!=0;}
    boolean licenceEligible(int j){return !licensed(j)&&licenceRep()>=Construction.licenceNeed(j);}
    double licenceFee(int j){return Math.ceil(COST[j]*.1);}
    void applyLicence(int j){
        if(j<0||j>=owned.length||recoveryBlocked||cloudRestoring||settlingSales||licensed(j))return;
        if(!licenceEligible(j)){licenceSheet(j);return;}
        settle();
        if(licensed(j))return;
        if(!licenceEligible(j)){licenceSheet(j);return;}
        double fee=licenceFee(j);
        if(!Economy.canSpend(cash,fee)){toast("Need "+money(fee-cash)+" more for the licence fee");return;}
        double nextCash=Simulation.safe(cash-fee);
        int nextMask=licenceMask|(1<<j);
        java.util.Map<String,Object> staged=snapshot();
        staged.put("cash",Double.doubleToRawLongBits(nextCash));staged.put("licences",nextMask);
        long now=System.currentTimeMillis();
        if(!saveStore.save(staged,now)){toast("Could not save this licence. No cash was charged. Please try again.");return;}
        cash=nextCash;licenceMask=nextMask;
        finishAtomicEconomyAction(now,"Licence fee");
        Sfx.play(Sfx.FANFARE);toast(NAMES[j]+" licence granted! You can build it now.");showTab(selectedTab);
    }
    private void finishAtomicEconomyAction(long now,String ledgerLabel){
        lastDiskSave=now;recordClock(lastSaved);saveFailureShown=false;saveAfterSales=false;
        savedSalesRows();ledger(ledgerLabel);cloudUpload(false);
    }
    int offlineCap(){return isPremium()?Shop.PASS_OFFLINE_CAP_SECONDS:Simulation.OFFLINE_CAP_SECONDS;}
    boolean ent(String id){return playerPrefs().getBoolean("ent_"+id,false);}
    /** Remove Ads or the Seth Pass: every video reward is granted without watching. */
    boolean adFree(){return ent(Shop.REMOVE_ADS)||isPremium();}
    boolean adReady(){return adFree()||Ads.ready();}
    void showAd(Ads.Reward r){if(adFree()){r.granted();return;}Ads.show(this,r);}
    double shopMultiplier(){return (ent(Shop.INCOME_X2)?2:1)*(System.currentTimeMillis()<simulation.shopBoostUntil?2:1);}
    int hustleSlots(){return Hustle.SLOTS+(ent(Shop.STARTER)||isPremium()?1:0);}
    boolean starterOffer(){long first=playerPrefs().getLong("firstSeen",0);return !ent(Shop.STARTER)&&(first==0||System.currentTimeMillis()-first<Shop.STARTER_WINDOW_MS);}
    int festivalNow(){java.util.Calendar c=java.util.Calendar.getInstance();return Shop.festival(c.get(java.util.Calendar.MONTH)+1,c.get(java.util.Calendar.DAY_OF_MONTH));}

    /** Offline time is settled in pieces so a business that finished building while you were away earns from the moment it opened. */
    double advanceAway(double away){return advanceAway(away,System.currentTimeMillis());}
    double advanceAway(double away,long now){double s=Math.min(offlineCap(),Math.max(0,away));long t=now-(long)(s*1000);double total=0,ab=0,ar=0,ad=0,extra=0;
        managerOfflineOffers=supplyTrial()?new ManagerProfit.Offer[owned.length]:null;
        for(int guard=0;guard<=owned.length;guard++){int next=-1;long at=Long.MAX_VALUE;for(int j=0;j<owned.length;j++)if(simulation.building[j]>0&&simulation.buildUntil[j]<at){at=simulation.buildUntil[j];next=j;}
            if(next<0||at>now)break;if(at>t){total+=advance((at-t)/1000.0,true,at);ab+=awayBusinesses;ar+=awayRent;ad+=awayDividends;extra+=awaySaleBonus;t=at;}completeBuild(next);}
        if(now>t){total+=advance((now-t)/1000.0,true,now);ab+=awayBusinesses;ar+=awayRent;ad+=awayDividends;extra+=awaySaleBonus;}
        managerOfflineOffers=null;awayBusinesses=ab;awayRent=ar;awayDividends=ad;awaySaleBonus=Math.max(0,extra);return total;}
    void finishBuilds(long now){boolean any=false;for(int j=0;j<owned.length;j++)if(simulation.building[j]>0&&now>=simulation.buildUntil[j]){completeBuild(j);any=true;}if(any){save();if(selectedTab==0||selectedTab==1)showTab(selectedTab);}}
    void completeBuild(int j){if(simulation.building[j]<=0)return;owned[j]=Math.min(1000000,owned[j]+simulation.building[j]);simulation.building[j]=0;simulation.buildUntil[j]=0;}
    void speedUpBuild(int j,boolean skip){if(!building(j))return;long now=System.currentTimeMillis();
        if(skip){if(simulation.skips<=0){openEmpire(8);return;}settle();simulation.skips--;simulation.buildUntil[j]=now;finishBuilds(now);save();toast(NAMES[j]+" finished with a skip");return;}
        if(!adReady()){toast("No video available right now. Try again in a minute.");return;}
        showAd(new Ads.Reward(){public void granted(){if(!building(j))return;long n=System.currentTimeMillis();settle();simulation.buildUntil[j]=Construction.afterVideo(simulation.buildUntil[j],j,n);finishBuilds(n);save();if(building(j)){toast(FigmaUi.duration(Construction.speedUpMs(j)/1000)+" faster");showTab(selectedTab);}}
            public void unavailable(){toast("No video available right now. Try again in a minute.");}});}

    /** Bottom sheet with a table and up to three stacked actions. */
    void actionSheet(View tile,String title,String sub,String[] labels,String[] values,int[] colors,String[] buttons,boolean[] primary,Runnable[] actions){android.app.Dialog d=new android.app.Dialog(this);d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout s=vertical();s.setGravity(Gravity.CENTER_HORIZONTAL);s.setPadding(dp(20),dp(10),dp(20),dp(24));
        View handle=new View(this);handle.setBackground(shape(FigmaDarkTheme.dark?0xff9c7658:0xffbf9260,3));LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(dp(36),dp(4));hl.bottomMargin=dp(18);s.addView(handle,hl);s.addView(tile,new LinearLayout.LayoutParams(dp(72),dp(72)));
        TextView t=FigmaUi.style(text(title,20,WHITE,true),FigmaUi.Style.TITLE_M);sheetTitle(t,22);LinearLayout.LayoutParams ttl=new LinearLayout.LayoutParams(-1,-2);ttl.topMargin=dp(16);s.addView(t,ttl);TextView st=FigmaUi.style(text(sub,13,MUTED,false),FigmaUi.Style.BODY_S);st.setGravity(Gravity.CENTER);LinearLayout.LayoutParams stl=new LinearLayout.LayoutParams(-1,-2);stl.topMargin=dp(4);stl.bottomMargin=dp(16);s.addView(st,stl);
        if(labels.length>0){LinearLayout table=vertical();table.setPadding(dp(16),dp(8),dp(16),dp(8));table.setBackground(IvoryEnamel.inset(this,FigmaDarkTheme.dark));for(int k=0;k<labels.length;k++)sheetRow(table,labels[k],values[k],colors[k]);s.addView(table,new LinearLayout.LayoutParams(-1,-2));}
        for(int k=0;k<buttons.length;k++){final Runnable a=actions[k];TextView b=pillButton(buttons[k],primary[k]?SAFFRON:PANEL2,primary[k]?FigmaUi.ON_ACCENT:WHITE,()->{d.dismiss();if(a!=null)a.run();});LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(52));bl.topMargin=dp(k==0?20:10);s.addView(b,bl);}
        TextView cancel=sheetDismiss("Close",d::dismiss);LinearLayout.LayoutParams xl=new LinearLayout.LayoutParams(-1,-2);xl.topMargin=dp(8);s.addView(cancel,xl);
        showEnamelSheet(d,s,false);}

    void constructionSheet(int j){if(!building(j)){if(owned[j]>0)openBusiness(j);return;}long now=System.currentTimeMillis();long left=Construction.remainingMs(simulation.building[j],simulation.buildUntil[j],now);
        android.widget.FrameLayout tile=iconTile("crane",SAFFRON,FigmaUi.PRIMARY_SOFT,72,34,20);boolean free=adFree();
        actionSheet(tile,NAMES[j]+" is being built",supplyTrial()?BusinessStatus.countdown(left)+" · opens with starter stock":"Opens in "+FigmaUi.duration(left/1000+1)+" · then it earns every second",
            new String[]{"Total build time","Time left","Each video","Your skips"},new String[]{FigmaUi.duration(Construction.seconds(j)),BusinessStatus.remainingTime(left),"−"+FigmaUi.duration(Construction.speedUpMs(j)/1000),""+simulation.skips},new int[]{WHITE,GOLD,GREEN,WHITE},
            new String[]{(free?"⚡ Speed up −":"▶ Watch video −")+FigmaUi.duration(Construction.speedUpMs(j)/1000),simulation.skips>0?"Finish now · use 1 skip":"Get skips · "+priceOf(Shop.SKIPS)},new boolean[]{true,false},
            new Runnable[]{()->speedUpBuild(j,false),()->{if(simulation.skips>0)speedUpBuild(j,true);else openEmpire(8);}});}

    void licenceSheet(int j){int have=licenceRep(),need=Construction.licenceNeed(j);android.widget.FrameLayout tile=iconTile("doc",GOLD,FigmaUi.PRIMARY_SOFT,72,34,20);
        if(licenceEligible(j)){double fee=licenceFee(j);actionSheet(tile,"Apply for a "+NAMES[j]+" licence","Your reputation is good enough. Pay the one-time fee and the licence is yours.",
            new String[]{"Reputation needed","You have","Licence fee"},new String[]{""+need,""+have,money(fee)},new int[]{WHITE,GREEN,GOLD},
            new String[]{"APPLY · "+money(fee)},new boolean[]{true},new Runnable[]{()->applyLicence(j)});return;}
        actionSheet(tile,NAMES[j]+" needs a licence","Build a good name in the city to get it: "+(need-have)+" more reputation",
            new String[]{"Reputation needed","You have","Finish a hustle","Pay a tax bill on time"},new String[]{""+need,""+have,"+1","+2"},new int[]{WHITE,have>=need?GREEN:GOLD,GREEN,GREEN},
            new String[]{"Go to hustles"},new boolean[]{true},new Runnable[]{()->showTab(0)});}

    void licenceScreen(){add(content,backTitle("Licences","Back to empire"),12);int have=licenceRep();
        LinearLayout c=card();add(c,FigmaUi.style(text("YOUR REPUTATION",11,GOLD,true),FigmaUi.Style.LABEL_S),4);TextView big=FigmaUi.style(text(have+" points",28,WHITE,true),FigmaUi.Style.NUMBER_M);big.setTextSize(28);add(c,big,6);
        add(c,FigmaUi.style(text(simulation.hustle.done+" hustles finished (+1 each) · "+simulation.taxOnTime+" tax bills paid on time (+2 each)",12,MUTED,false),FigmaUi.Style.BODY_S),0);add(content,c,14);
        sectionHeader("Business licences","",null);
        for(int j=0;j<NAMES.length;j++){int need=Construction.licenceNeed(j);if(need<=0)continue;boolean ok=licensed(j);LinearLayout r=card();r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(14),dp(12),dp(14),dp(12));
            LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(44),dp(44));il.rightMargin=dp(12);r.addView(industryTile(j,44,22),il);LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text(NAMES[j],15,WHITE,true),FigmaUi.Style.TITLE_S),2);
            boolean elig=licenceEligible(j);add(col,FigmaUi.style(text(ok?"Licence granted":elig?"Ready to apply · fee "+money(licenceFee(j)):(need-have)+" more reputation · needs "+need,12,ok?GREEN:elig?GOLD:MUTED,false),FigmaUi.Style.BODY_S),0);if(elig){final int lj=j;TextView ap=pillButton("APPLY",SAFFRON,FigmaUi.ON_ACCENT,()->applyLicence(lj));LinearLayout.LayoutParams apl=new LinearLayout.LayoutParams(-2,dp(40));apl.rightMargin=dp(8);r.addView(ap,apl);}
            r.addView(new FigmaUi.Icon(this,ok?"check":"lock",ok?GREEN:FigmaUi.TERTIARY_TEXT),new LinearLayout.LayoutParams(dp(20),dp(20)));r.setContentDescription(NAMES[j]+(ok?" licence granted":" licence needs "+need+" reputation"));add(content,r,10);}}

    // ---- Empire roadmap: planning view. The "planned" requirements are NOT enforced; only cash, licence and build time apply today. ----
    /** Gate test mode: exists only in the QA build (BuildConfig.GATE_TEST_BUILD). Production can never turn gates on. */
    void applyGateTestMode(){simulation.progress.enforce=BuildConfig.GATE_TEST_BUILD&&playerPrefs().getBoolean("dev_gates",false);simulation.milestones=BuildConfig.GATE_TEST_BUILD&&playerPrefs().getBoolean("dev_milestones",false);}
    void gateBlocked(int j){if(!BuildConfig.GATE_TEST_BUILD)return;android.content.SharedPreferences sp=playerPrefs();String k="gt_block_"+j;android.content.SharedPreferences.Editor e=sp.edit().putInt(k,sp.getInt(k,0)+1);if(sp.getLong("gt_first_"+j,0)==0)e.putLong("gt_first_"+j,System.currentTimeMillis());e.apply();}
    void gateTestCard(){if(!BuildConfig.GATE_TEST_BUILD)return;final android.content.SharedPreferences sp=playerPrefs();boolean on=simulation.progress.enforce;LinearLayout c=card();add(c,tagPill("TEST BUILD ONLY",GOLD,FigmaUi.PRIMARY_SOFT),8);
        add(c,FigmaUi.style(text("Gate test mode: "+(on?"ON":"OFF"),15,WHITE,true),FigmaUi.Style.TITLE_S),3);add(c,FigmaUi.style(text("Turns on the new progression gates for testing. Not available in the Play Store build.",12,MUTED,false),FigmaUi.Style.BODY_S),8);
        StringBuilder sb=new StringBuilder();int total=0;for(int j=0;j<NAMES.length;j++){int n=sp.getInt("gt_block_"+j,0);if(n>0){total+=n;sb.append(sb.length()>0?"  ·  ":"").append(NAMES[j]).append(" ").append(n);}}
        add(c,FigmaUi.style(text(total==0?"No locked-business taps yet":"Locked-business taps: "+total+"  ("+sb+")",12,GOLD,false),FigmaUi.Style.BODY_S),8);
        LinearLayout row=new LinearLayout(this);row.addView(pillButton(on?"Turn off":"Turn on",SAFFRON,FigmaUi.ON_ACCENT,()->{sp.edit().putBoolean("dev_gates",!simulation.progress.enforce).apply();applyGateTestMode();showTab(4);}),new LinearLayout.LayoutParams(-2,dp(40)));row.addView(new View(this),new LinearLayout.LayoutParams(dp(8),1));row.addView(pillButton(simulation.milestones?"Milestones x2: ON":"Milestones x2: OFF",PANEL2,WHITE,()->{sp.edit().putBoolean("dev_milestones",!simulation.milestones).apply();applyGateTestMode();showTab(4);}),new LinearLayout.LayoutParams(-2,dp(40)));row.addView(new View(this),new LinearLayout.LayoutParams(dp(8),1));row.addView(pillButton("Reset counts",PANEL2,WHITE,()->{android.content.SharedPreferences.Editor e=sp.edit();for(int j=0;j<NAMES.length;j++)e.remove("gt_block_"+j).remove("gt_first_"+j);e.apply();showTab(4);}),new LinearLayout.LayoutParams(-2,dp(40)));add(c,row,0);add(content,c,12);}
    Progress.Facts progressFacts(){double[] hold=new double[shares.length];for(int i=0;i<shares.length;i++)hold[i]=shares[i]*prices[i];return new Progress.Facts(owned.clone(),simulation.hustle.done,totalProperties(),cash+assets(),hold);}
    void tickMissions(){if(simulation.progress.tickTasks(System.currentTimeMillis())>0)simulation.progress.refresh(progressFacts());}
    void startMission(int id){tickMissions();if(simulation.progress.startTask(id,owned,System.currentTimeMillis())){toast(Progress.TASKS[id].name+" started");save();showTab(4);}else toast("This mission cannot start yet");}
    void claimMission(int id){int xp=simulation.progress.claimMissionReward(id);if(xp>0){earnXp(xp);save();showTab(4);Progress.Task t=Progress.TASKS[id];celebrateArt("MISSION COMPLETE",t.name,"+"+xp+" XP",CityArt.SPRITES[t.forBusiness][0]);}}
    void signAgreement(int j){if(simulation.progress.activateAgreement(j,properties[j],System.currentTimeMillis())){simulation.progress.refresh(progressFacts());toast("Rental agreement signed");save();showTab(3);}}
    void collectFirstRent(){if(simulation.progress.claimFirstRent(System.currentTimeMillis())){simulation.progress.refresh(progressFacts());save();showTab(3);celebrateArt("ACHIEVEMENT","First rent collected","Your tenant record is complete",CityArt.PROPERTIES[0]);}else toast("Your first rent is not ready yet");}
    /** Rental agreement card on an owned property: free, changes no rent, only records the milestone for the Empire roadmap. */
    static final String[] TENANTS={"Sharma family","Reddy & Co.","Iyer Textiles","Kapoor Studio","Mehta Traders","Nair household","Singh Logistics","Gupta Clinic"};
    void agreementCard(int j){Progress p=simulation.progress;long now=System.currentTimeMillis();boolean signed=(p.agreementMask>>j&1)!=0,first=p.rentClaimed!=0;
        boolean ready=signed&&!first&&p.agreementAt>0&&now>=p.agreementAt+Progress.FIRST_RENT_DELAY_MS;
        LinearLayout c=card();c.setPadding(dp(16),dp(14),dp(16),dp(14));LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout col=vertical();head.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        add(col,FigmaUi.style(text("Rental agreement",15,WHITE,true),FigmaUi.Style.TITLE_S),3);
        String sub=!signed?"Sign once to start your tenant record. Free, and your rent does not change.":first?"Lease active":ready?"Your first rent is ready to collect":p.agreementAt>0?"First rent ready in "+FigmaUi.duration(Math.max(1,(p.agreementAt+Progress.FIRST_RENT_DELAY_MS-now)/1000)):"Signed";
        add(col,FigmaUi.style(text(sub,12,signed?GREEN:MUTED,false),FigmaUi.Style.BODY_S),0);
        if(!signed)head.addView(pillButton("Sign",SAFFRON,FigmaUi.ON_ACCENT,()->signAgreement(j)),new LinearLayout.LayoutParams(-2,dp(40)));
        else if(ready)head.addView(pillButton("Collect",SAFFRON,FigmaUi.ON_ACCENT,()->collectFirstRent()),new LinearLayout.LayoutParams(-2,dp(40)));
        else if(first)head.addView(tagPill("FIRST RENT ✓",GREEN,FigmaUi.GAIN_SOFT));
        c.addView(head,new LinearLayout.LayoutParams(-1,-2));
        if(signed){LinearLayout t1=new LinearLayout(this);LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-1,-2);tl.topMargin=dp(12);c.addView(t1,tl);
            LinearLayout who=vertical();t1.addView(who,new LinearLayout.LayoutParams(0,-2,1));add(who,FigmaUi.style(text("TENANT",10,FigmaUi.TERTIARY_TEXT,true),FigmaUi.Style.LABEL_S),2);add(who,FigmaUi.style(text(TENANTS[j%TENANTS.length],14,WHITE,true),FigmaUi.Style.TITLE_S),0);
            LinearLayout rent=vertical();t1.addView(rent,new LinearLayout.LayoutParams(0,-2,1));add(rent,FigmaUi.style(text("MONTHLY RENT",10,FigmaUi.TERTIARY_TEXT,true),FigmaUi.Style.LABEL_S),2);add(rent,FigmaUi.style(text(rate(propertyNetTotal(j)),14,GREEN,true),FigmaUi.Style.TITLE_S),0);
            if(!first&&p.agreementAt>0){double fr=Math.max(0,Math.min(1,(now-p.agreementAt)/(double)Progress.FIRST_RENT_DELAY_MS));LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(-1,dp(6));pl.topMargin=dp(12);c.addView(new FigmaUi.SegmentBar(this,new double[]{fr,1-fr},new int[]{ready?GREEN:SAFFRON,PANEL2}),pl);}}
        if(signed){TextView act=text("●  "+TENANTS[j%TENANTS.length]+(first?" is paying on time. Rent arrives every minute.":" moved in. First rent is on its way."),12,GREEN,false);LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(-2,-2);al.topMargin=dp(10);c.addView(act,al);}
        c.setContentDescription("Rental agreement. "+sub);add(content,c,10);}
    /** A few rupee coins drifting up over the property art while it earns. Off when animations are off or reduced motion is on. */
    void rentRain(android.widget.FrameLayout art,int j){TextView chip=tagPill("+"+rate(propertyNetTotal(j)),GREEN,FigmaUi.GAIN_SOFT);android.widget.FrameLayout.LayoutParams cl=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.END);cl.setMargins(0,0,dp(12),dp(12));art.addView(chip,cl);
        if(!CityView.animations||reducedMotion())return;final TextView[] coins=new TextView[3];final android.animation.ValueAnimator[] va=new android.animation.ValueAnimator[1];
        for(int k=0;k<3;k++){TextView cn=gameText("₹",16,GOLD,true);cn.setAlpha(0);android.widget.FrameLayout.LayoutParams l=new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.START);l.setMargins(dp(60+k*70),0,0,dp(16));art.addView(cn,l);coins[k]=cn;}
        va[0]=android.animation.ValueAnimator.ofFloat(0,1);va[0].setDuration(3000);va[0].setRepeatCount(android.animation.ValueAnimator.INFINITE);va[0].addUpdateListener(a->{float f=(float)a.getAnimatedValue();for(int k=0;k<3;k++){float q=(f+k/3f)%1f;coins[k].setTranslationY(-dp(90)*q);coins[k].setAlpha(q<.15f?q/.15f:1-(q-.15f)/.85f);}});
        art.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){public void onViewAttachedToWindow(View v){if(!va[0].isStarted())va[0].start();}public void onViewDetachedFromWindow(View v){va[0].cancel();}});if(art.isAttachedToWindow())va[0].start();}
    void missionRow(Progress.Task t,long now){Progress p=simulation.progress;final int id=t.id;LinearLayout r=card();r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(12),dp(12),dp(14),dp(12));
        LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(54),dp(54));il.rightMargin=dp(12);r.addView(industryTile(t.forBusiness,54,26),il);
        LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text(t.name,14,WHITE,true),FigmaUi.Style.TITLE_S),2);
        String sub;int color=MUTED;TextView act=null;double frac=-1;boolean done=p.taskDone(id),claimed=done&&p.rewardClaimed(id);
        if(done){if(claimed){sub="Completed  ·  +"+Progress.MISSION_XP+" XP collected";color=GREEN;frac=1;}else{sub="Completed  ·  +"+Progress.MISSION_XP+" XP ready";color=GREEN;frac=1;act=pillButton("Claim",SAFFRON,FigmaUi.ON_ACCENT,()->claimMission(id));}}
        else if(p.taskStart[id]>0){long left=p.taskRemainingMs(id,now);sub=FigmaUi.duration(left/1000+1)+" left";color=GOLD;frac=1-left/(double)(t.minutes*60000L);}
        else if(p.canStartTask(id,owned,now)){sub=t.minutes+" min  ·  +"+Progress.MISSION_XP+" XP  ·  helps open "+NAMES[t.forBusiness];act=pillButton("Start",SAFFRON,FigmaUi.ON_ACCENT,()->startMission(id));frac=0;}
        else{StringBuilder need=new StringBuilder();for(int i=0;i<NAMES.length;i++)if((t.needOwned>>i&1)!=0&&owned[i]<=0)need.append(need.length()>0?", ":"").append(NAMES[i]);sub=need.length()>0?"Open "+need+" first":"Two missions are already running";}
        add(col,FigmaUi.style(text(sub,12,color,false),FigmaUi.Style.BODY_S),0);
        if(frac>=0){LinearLayout.LayoutParams pl=new LinearLayout.LayoutParams(-1,dp(6));pl.topMargin=dp(8);double fr=Math.max(0,Math.min(1,frac));col.addView(new FigmaUi.SegmentBar(this,new double[]{fr,1-fr},new int[]{done?GREEN:SAFFRON,PANEL2}),pl);}
        if(act!=null){LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(-2,dp(40));al.leftMargin=dp(10);r.addView(act,al);}
        r.setContentDescription(t.name+". "+sub);add(content,r,8);}
    android.graphics.Bitmap roadArt(int j){try{android.graphics.BitmapFactory.Options o=new android.graphics.BitmapFactory.Options();o.inSampleSize=2;return android.graphics.BitmapFactory.decodeResource(getResources(),CityArt.SPRITES[j][0],o);}catch(Throwable e){return null;}}
    int[] roadmapPrev=null;
    /** Roadmap prices stay short: lakh crore instead of a long run of digits. */
    String roadPrice(double p){if(p>=1e12){double v=p/1e12;return "₹"+(v>=10?String.format(Locale.US,"%.0f",v):String.format(Locale.US,"%.1f",v))+" lakh cr";}return money(p);}
    /** One line that answers "what do I do next?" for the roadmap header. */
    String nextGoal(Progress.Facts f,int[] outBiz){for(int j=0;j<NAMES.length;j++){if(owned[j]>0||building(j))continue;double price=Economy.price(COST[j],1.16,0);outBiz[0]=j;if(cash>=price&&licensed(j)&&simulation.progress.canBuild(j,f))return "Ready now: open "+NAMES[j];if(cash>=price&&licensed(j)){for(Progress.Req q:simulation.progress.requirements(j,f))if(!q.met)return NAMES[j]+": "+q.label;}if(!licensed(j)&&Construction.licenceNeed(j)>0)return "Next: "+NAMES[j]+" needs "+Construction.licenceNeed(j)+" reputation";return "Next goal: "+NAMES[j]+"  ·  "+roadPrice(price)+"  ·  "+(int)Math.min(99,100*cash/price)+"% saved";}outBiz[0]=-1;return "Every business is open. Keep growing.";}
    void roadmapScreen(){tickMissions();long now=System.currentTimeMillis();final Progress.Facts f=progressFacts();final boolean strict=simulation.progress.enforce;add(content,backTitle("Empire roadmap","Back to empire"),12);
        int have=0;for(int j=0;j<NAMES.length;j++)if(owned[j]>0)have++;
        LinearLayout intro=card();add(intro,FigmaUi.style(text("Your business empire",20,WHITE,true),FigmaUi.Style.TITLE_S),4);
        add(intro,FigmaUi.style(text(have+" of "+NAMES.length+" businesses open  ·  tap any building for details",13,MUTED,false),FigmaUi.Style.BODY_S),8);
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(8));double fr=have/(double)NAMES.length;intro.addView(new FigmaUi.SegmentBar(this,new double[]{fr,1-fr},new int[]{SAFFRON,PANEL2}),bl);
        {final int[] gb={-1};String goal=nextGoal(f,gb);TextView gt=text(goal,13,GOLD,true);gt.setPadding(0,dp(10),0,0);if(gb[0]>=0){final int gj=gb[0];gt.setOnClickListener(v->businessSheet(gj,f));}add(intro,gt,4);}
        if(!strict)add(intro,FigmaUi.style(text("Gold lines show how one business feeds the next. Only cash, a licence and build time decide what you can open today.",12,MUTED,false),FigmaUi.Style.BODY_S),10);add(content,intro,12);
        final RoadmapView rv=new RoadmapView(this);rv.ink=WHITE;rv.muted=MUTED;rv.gold=GOLD;rv.green=GREEN;rv.panel=PANEL;rv.line=0xff3b4064;rv.soft=0x22ffffff;
        int[] now2=new int[NAMES.length];
        for(int j=0;j<NAMES.length;j++){double price=Economy.price(COST[j],1.16,0);boolean owns=owned[j]>0;boolean ready=!owns&&cash>=price&&licensed(j)&&simulation.progress.canBuild(j,f);
            rv.state[j]=owns?RoadmapView.OWNED:ready?RoadmapView.READY:RoadmapView.FUTURE;now2[j]=rv.state[j];rv.progress[j]=owns?1f:(float)Math.max(0,Math.min(1,cash/price));rv.label[j]=NAMES[j].replace("Business ","");
            rv.note[j]=owns?"Owned  ·  "+owned[j]:ready?"Ready to open":building(j)?"Building…":(cash>=price&&licensed(j))?"One step to go":!licensed(j)&&Construction.licenceNeed(j)>0?"Needs licence":roadPrice(price);rv.art[j]=roadArt(j);
            if(roadmapPrev!=null&&roadmapPrev.length==now2.length&&roadmapPrev[j]!=now2[j]&&now2[j]!=RoadmapView.FUTURE)rv.burst[j]=true;}
        roadmapPrev=now2;rv.describe();rv.listener=new RoadmapView.Listener(){public void onNode(int j){businessSheet(j,f);}};
        LinearLayout treeCard=card();treeCard.setPadding(dp(4),dp(8),dp(4),dp(8));treeCard.addView(rv,new LinearLayout.LayoutParams(-1,-2));add(content,treeCard,10);
        LinearLayout key=card();key.setOrientation(LinearLayout.HORIZONTAL);key.setGravity(Gravity.CENTER);key.addView(tagPill("OWNED",GREEN,FigmaUi.GAIN_SOFT));key.addView(new View(this),new LinearLayout.LayoutParams(dp(8),1));key.addView(tagPill("READY TO OPEN",GREEN,FigmaUi.GAIN_SOFT));key.addView(new View(this),new LinearLayout.LayoutParams(dp(8),1));key.addView(tagPill("COMING UP",MUTED,FigmaUi.PRIMARY_SOFT));add(content,key,10);
        gateTestCard();
        sectionHeader("Missions","+"+Progress.MISSION_XP+" XP each",null);
        for(Progress.Task t:Progress.TASKS)missionRow(t,now);}
    /** Where the player should go to do a requirement: Home (hustles), Business, Market (shares), Property, or the Empire tab (missions). */
    int nextStepTab(String label){String s=label.toLowerCase();if(s.contains("share")||s.contains("compan")||s.contains("hold "))return 2;if(s.contains("hustle"))return 0;if(s.contains("propert")||s.contains("agreement")||s.contains("rent"))return 3;if(s.startsWith("own "))return 1;return 4;}
    void businessSheet(int j,Progress.Facts f){final boolean strict=simulation.progress.enforce;boolean have=owned[j]>0;android.app.Dialog d=new android.app.Dialog(this,android.R.style.Theme_Translucent_NoTitleBar);
        LinearLayout c=vertical();c.setPadding(dp(18),dp(16),dp(18),dp(18));android.widget.ImageView img=new android.widget.ImageView(this);img.setImageResource(CityArt.SPRITES[j][0]);img.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);img.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);c.addView(img,new LinearLayout.LayoutParams(-1,dp(150)));
        TextView tt=gameText(NAMES[j],22,WHITE,true);sheetTitle(tt,23);add(c,tt,4);
        if(have){TextView s=gameText("Open  ·  "+owned[j]+" owned",13,GREEN,true);s.setGravity(Gravity.CENTER);add(c,s,6);}
        else{double price=Economy.price(COST[j],1.16,0);int need=Construction.licenceNeed(j),rep=licenceRep();
            add(c,FigmaUi.style(text(strict?"REQUIRED TO OPEN":"TO OPEN TODAY",10,FigmaUi.TERTIARY_TEXT,true),FigmaUi.Style.LABEL_S),6);
            line(c,(cash>=price?"✓ ":"○ ")+"Cash  ·  "+money(price),cash>=price?GREEN:MUTED);
            if(need>0)line(c,(licensed(j)?"✓ Licence  ·  granted":"○ Licence  ·  "+need+" reputation (you have "+rep+"), one-time fee "+money(licenceFee(j))),licensed(j)?GREEN:MUTED);
            line(c,"•  Build time  ·  "+FigmaUi.duration(Construction.seconds(j)),MUTED);
            java.util.List<Progress.Req> reqs=simulation.progress.requirements(j,f);
            if(!reqs.isEmpty()){add(c,FigmaUi.style(text(strict?"ALSO REQUIRED":"PLANNED FOR LATER, NOT REQUIRED YET",10,FigmaUi.TERTIARY_TEXT,true),FigmaUi.Style.LABEL_S),8);for(Progress.Req q:reqs)line(c,(q.met?"✓ ":"○ ")+q.label+(q.progress.isEmpty()||q.progress.equals("done")?"":"  ·  "+q.progress),q.met?GREEN:MUTED);}}
        if(!have&&strict){for(Progress.Req q:simulation.progress.requirements(j,f))if(!q.met){final int dest=nextStepTab(q.label);final String lbl=q.label;add(c,pillButton("Next step: "+lbl+"  ›",SAFFRON,FigmaUi.ON_ACCENT,()->{d.dismiss();showTab(dest);}),10);break;}}
        final int jj=j;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);if(!have)row.addView(pillButton("Build",SAFFRON,FigmaUi.ON_ACCENT,()->{d.dismiss();startBuild(jj);showTab(4);}),new LinearLayout.LayoutParams(-2,dp(44)));row.addView(new View(this),new LinearLayout.LayoutParams(dp(10),1));row.addView(pillButton("Close",PANEL2,WHITE,d::dismiss),new LinearLayout.LayoutParams(-2,dp(44)));add(c,row,14);
        d.setCanceledOnTouchOutside(true);showEnamelSheet(d,c,true);}

    // ---- Shop ----
    String priceOf(String id){String p=Store.price(id);int i=Shop.index(id);return p!=null?p:i>=0?Shop.FALLBACK_PRICE[i]:"";}
    boolean packOwned(String id){return id.equals(Shop.PASS)?isPremium():Shop.type(id)==Shop.ONE_TIME&&ent(id);}
    void buyPack(String id){if(packOwned(id)){toast(shell(ShellLanguage.Key.ALREADY_OWNED));return;}buzz(root);Store.buy(this,id);}
    final Store.Listener storeListener=new Store.Listener(){
        public void granted(String id,String token){
            int business=SupplyManager.productBusiness(id);
            if(business<0){grantPack(id,token);return;}
            if(recoveryBlocked||saveStore==null||!PurchaseTokens.valid(token))return;
            boolean already=hasPermanentManager(business);
            if(!already&&!playerPrefs().edit().putBoolean("ent_"+id,true).commit()){
                toast(shell(ShellLanguage.Key.MGR_SAVE_FAILED));return;
            }
            Store.confirmManagerGranted(id,token);
            if(!already)toast(shellFormat(ShellLanguage.Key.MGR_UNLOCKED,NAMES[business]));
            if(selectedTab==4&&empireView==8)showTab(4);
        }
        public void managersOwned(java.util.Set<String> ids){
            if(recoveryBlocked)return;
            android.content.SharedPreferences.Editor e=playerPrefs().edit();
            boolean changed=false;
            for(int j=0;j<owned.length;j++){
                String id=SupplyManager.productId(j);boolean ownedByPlay=ids.contains(id);
                if(hasPermanentManager(j)!=ownedByPlay){
                    // New grants take the durable, acknowledge-after-save route above.
                    if(!ownedByPlay){e.remove("ent_"+id);changed=true;}
                }
            }
            if(changed){e.commit();if(selectedTab==4&&empireView==8)showTab(4);}
        }
        public void owned(java.util.Set<String> ids){android.content.SharedPreferences.Editor e=playerPrefs().edit();for(String id:Shop.IDS)if(Shop.type(id)==Shop.ONE_TIME&&ids.contains(id))e.putBoolean("ent_"+id,true);if(!Store.FAKE||ids.contains(Shop.PASS))e.putBoolean("premium",ids.contains(Shop.PASS));e.apply();if(selectedTab==4&&empireView==8)showTab(4);}
        public void message(String text){toast(text);}};
    /** Play purchase tokens already granted. They are written inside the save file, in the same atomic write as the reward they paid for. */
    String packTokens="";
    boolean tokenSeen(String t){return PurchaseTokens.seen(packTokens,t)||PurchaseTokens.seen(playerPrefs().getString("packTokens",""),t);}
    void grantPack(String id,String token){
        if(Shop.index(id)<0||(token!=null&&!PurchaseTokens.valid(token)))return;
        if(tokenSeen(token)){Store.confirmGranted(token);return;}
        settle();long now=System.currentTimeMillis();double ips=Math.max(0,income());int i=Shop.index(id);String name=i>=0?Shop.NAME[i]:"Pack";double gain=0;
        final double cash0=cash,run0=simulation.runEarned;final int skips0=simulation.skips;final long boost0=simulation.shopBoostUntil;final String tokens0=packTokens;
        android.content.SharedPreferences.Editor e=playerPrefs().edit();
        switch(id){
            case Shop.STARTER:e.putBoolean("ent_"+id,true);simulation.shopBoostUntil=Math.max(now,simulation.shopBoostUntil)+Shop.STARTER_BOOST_MS;break;
            case Shop.PASS:e.putBoolean("premium",true);break;
            case Shop.REMOVE_ADS:case Shop.INCOME_X2:e.putBoolean("ent_"+id,true);break;
            case Shop.TIJORI_S:gain=Shop.cash(Shop.TIJORI_S_H,Shop.TIJORI_S_MIN,ips);break;
            case Shop.TIJORI_M:gain=Shop.cash(Shop.TIJORI_M_H,Shop.TIJORI_M_MIN,ips);break;
            case Shop.TIJORI_L:gain=Shop.cash(Shop.TIJORI_L_H,Shop.TIJORI_L_MIN,ips);break;
            case Shop.FESTIVAL:gain=Shop.cash(Shop.FESTIVAL_H,Shop.FESTIVAL_MIN,ips);e.putBoolean("ent_festive_frame",true);break;
            case Shop.SKIPS:simulation.skips+=Shop.SKIPS_PER_PACK;break;
            default:return;}
        if(gain>0){if(INTRADAY_ENABLED)intraday=intraday.limit(cash);cash=Simulation.safe(cash+gain);simulation.runEarned=Simulation.safe(simulation.runEarned+gain);}
        if(token!=null)packTokens=PurchaseTokens.append(packTokens,token);
        // One atomic write holds the reward and its purchase record. If it fails, undo the in-memory reward and do NOT confirm, so Play delivers it again.
        sanitize();boolean saved=!cloudRestoring&&saveStore.save(snapshot(),System.currentTimeMillis());
        if(!saved){cash=cash0;simulation.runEarned=run0;simulation.skips=skips0;simulation.shopBoostUntil=boost0;packTokens=tokens0;toast(shell(ShellLanguage.Key.BACK_SAVE_FAILED));return;}
        e.commit();lastDiskSave=System.currentTimeMillis();recordClock(lastSaved);if(gain>0)ledger("Reward");cloudUpload(false);if(token!=null)Store.confirmGranted(token);Sfx.play(Sfx.FANFARE);buildShell();showTab(selectedTab);
        if(gain>0)rewardReveal("PURCHASE COMPLETE",name,gain,"Thank you, Seth!",CityArt.MUNIM_CHEER);else toast(name+" unlocked. Thank you, Seth!");}

    void shopScreenOld(){add(content,backTitle("Store","Back to Menu"),12);int fest=festivalNow();double ips=Math.max(0,income());
        if(Store.FAKE){LinearLayout n=card();add(n,FigmaUi.style(text("TEST STORE · purchases are free in this build",11,GOLD,true),FigmaUi.Style.LABEL_S),0);add(content,n,10);}
        for(String id:Shop.IDS){if(id.equals(Shop.STARTER)&&!starterOffer()&&!ent(Shop.STARTER))continue;if(id.equals(Shop.FESTIVAL)&&fest<0)continue;shopCard(id,fest,ips);}
        TextView restore=FigmaUi.style(text("Restore purchases",14,GOLD,true),FigmaUi.Style.TITLE_S);restore.setGravity(Gravity.CENTER);restore.setMinHeight(dp(48));restore.setOnClickListener(v->{Store.restore();toast("Checking your purchases…");});add(content,restore,4);
        add(content,FigmaUi.style(text("Prices include taxes. The Seth Pass renews every month until you cancel it in Google Play. Packs never affect other players: Gully Tycoon is single-player.",11,FigmaUi.TERTIARY_TEXT,false),FigmaUi.Style.BODY_S),16);}
    void shopCard(String id,int fest,double ips){int i=Shop.index(id);boolean owned1=packOwned(id),hero=id.equals(Shop.STARTER)||id.equals(Shop.PASS)||id.equals(Shop.FESTIVAL);
        LinearLayout c=card();c.setPadding(dp(14),dp(14),dp(14),dp(14));if(hero){GradientDrawable bg=shape(FigmaUi.PRIMARY_SOFT,18);bg.setStroke(dp(1),SAFFRON);c.setBackground(bg);}
        LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);c.addView(r);LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(48),dp(48));il.rightMargin=dp(12);r.addView(offerArt(id),il);
        LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));String title=id.equals(Shop.FESTIVAL)&&fest>=0?Shop.FESTIVAL_NAMES[fest]+" Bundle":Shop.NAME[i];add(col,FigmaUi.style(text(title,15,WHITE,true),FigmaUi.Style.TITLE_S),2);
        String desc=Shop.DESC[i];if(id.equals(Shop.TIJORI_S))desc="+"+money(Shop.cash(Shop.TIJORI_S_H,Shop.TIJORI_S_MIN,ips))+" now · 4 hours of income";else if(id.equals(Shop.TIJORI_M))desc="+"+money(Shop.cash(Shop.TIJORI_M_H,Shop.TIJORI_M_MIN,ips))+" now · 1 day of income";else if(id.equals(Shop.TIJORI_L))desc="+"+money(Shop.cash(Shop.TIJORI_L_H,Shop.TIJORI_L_MIN,ips))+" now · 4 days of income";else if(id.equals(Shop.SKIPS))desc=desc+" You have "+simulation.skips+".";
        TextView dv=FigmaUi.style(text(desc,12,MUTED,false),FigmaUi.Style.BODY_S);add(col,dv,0);
        String label=owned1?(id.equals(Shop.PASS)?"Active":"Owned"):priceOf(id);TextView b=pillButton(label,owned1?PANEL2:SAFFRON,owned1?GREEN:FigmaUi.ON_ACCENT,()->buyPack(id));b.setContentDescription((owned1?"Owned ":"Buy ")+Shop.NAME[i]+" "+label);LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-2,dp(44));bl.leftMargin=dp(10);r.addView(b,bl);
        add(content,c,10);}
}

