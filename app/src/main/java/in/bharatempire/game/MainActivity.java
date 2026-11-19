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
    static final double[] COST=GameContent.BUSINESS_COST,RATE=GameContent.BUSINESS_RATE,BASE=GameContent.STOCK_BASE,PROPERTY_COST=GameContent.PROPERTY_COST,PROPERTY_RENT=GameContent.PROPERTY_RENT;
    static final int[] LEVEL_REQ=GameContent.BUSINESS_LEVEL;
    final int SAFFRON=FigmaDarkTheme.PRIMARY;
    final int BG=FigmaDarkTheme.BASE, PANEL=FigmaDarkTheme.SURFACE, PANEL2=FigmaDarkTheme.RAISED, GOLD=FigmaDarkTheme.PRIMARY_TEXT, WHITE=FigmaDarkTheme.TEXT, MUTED=FigmaDarkTheme.SECONDARY_TEXT, GREEN=FigmaDarkTheme.GAIN, RED=FigmaDarkTheme.LOSS;
    final Handler handler=new Handler(Looper.getMainLooper()); final Random random=new Random();
    SharedPreferences prefs; SaveStore saveStore; long lastDiskSave; boolean saveFailureShown;
    double cash=1000,xp=0,tapValue=10;
    final Simulation simulation=new Simulation();
    String marketNews="24/7 fictional market. All companies and news are simulated.";
    int businessFilter=-1;
    final TextView[] quoteViews=new TextView[STOCKS.length],returnViews=new TextView[STOCKS.length];
    TextView portfolioView,newsView;MarketChartView marketChart;
    int tapLevel=0,selectedTab=0;
    int rewardMask=0;
    int dailyClaimDay=-1;
    boolean hasBeenPaused=false;
    double[] history=new double[32];
    int[] owned=new int[NAMES.length],shares=new int[STOCKS.length],properties=new int[PROPERTIES.length];
    double[] prices=BASE.clone();
    long lastSaved,lastMarket,lastTick;
    LinearLayout root,content,header,nav;
    ScrollView scroll;
    TextView moneyView,incomeView,levelView;
    boolean recoveryBlocked=false;
    double awayEarned;long awaySeconds;boolean awayDismissed=true;
    TextView homeNetWorth,homeCash,homeIncome,homeDelta;
    boolean running=false;
    final Runnable tick=new Runnable(){public void run(){if(!running)return;long now=System.currentTimeMillis();settle();lastSaved=now;if(now-lastMarket>=15000){marketMove();lastMarket=now;}if(now-lastDiskSave>=15000)save();updateHeader();handler.postDelayed(this,1000);}};

    @Override public void onCreate(Bundle b){super.onCreate(b);FigmaUi.init(this);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);prefs=getSharedPreferences("empire_save_v1",MODE_PRIVATE);saveStore=new SaveStore(this);try{load();}catch(SaveStore.RecoveryRequiredException error){recoveryBlocked=true;new android.app.AlertDialog.Builder(this).setTitle("Save recovery required").setMessage(error.getMessage()+" Close the game and keep its app data for recovery.").setCancelable(false).setPositiveButton("Close",(dialog,which)->finish()).show();return;}sanitize();long now=System.currentTimeMillis();awaySeconds=Math.max(0,(now-lastSaved)/1000);double offline=advance(Math.max(0,Math.min(28800,(now-lastSaved)/1000.0)),true);awayEarned=offline;awayDismissed=false;lastSaved=now;buildShell();showTab(0);if(offline>=1)toast("Welcome back! Offline earnings: "+money(offline));}
    @Override protected void onResume(){super.onResume();if(recoveryBlocked)return;if(!running){long now=System.currentTimeMillis();if(hasBeenPaused){awaySeconds=Math.max(0,(now-lastSaved)/1000);double earned=advance(Math.max(0,Math.min(28800,(now-lastSaved)/1000.0)),true);awayEarned=earned;awayDismissed=false;if(earned>=1)toast("Offline earnings: "+money(earned));}hasBeenPaused=false;lastSaved=now;lastTick=android.os.SystemClock.elapsedRealtime();running=true;save();updateHeader();handler.postDelayed(tick,1000);}}
    @Override protected void onPause(){if(recoveryBlocked){super.onPause();return;}settle();running=false;handler.removeCallbacks(tick);lastSaved=System.currentTimeMillis();hasBeenPaused=true;save();super.onPause();}
    void settle(){long now=android.os.SystemClock.elapsedRealtime();if(running)advance(Math.max(0,(now-lastTick)/1000.0),false);lastTick=now;if(running)lastSaved=System.currentTimeMillis();}
    double grossRevenue(){double n=0;for(int i=0;i<owned.length;i++)n+=simulation.businessGross(i,RATE[i],owned[i]);for(int i=0;i<properties.length;i++)n+=Simulation.Property.rent(PROPERTY_RENT[i],properties[i],simulation.propertyUpgrades[i]);return n;}
    double operatingExpenses(){double n=0;for(int i=0;i<owned.length;i++)n+=simulation.businessCosts(i,RATE[i],owned[i]);for(int i=0;i<properties.length;i++)n+=Simulation.Property.maintenance(Simulation.Property.rent(PROPERTY_RENT[i],properties[i],simulation.propertyUpgrades[i]));return n;}
    double income(){return (grossRevenue()-operatingExpenses())*(1+.01*simulation.prestige);}
    double advance(double seconds,boolean offline){seconds=Math.max(0,Math.min(28800,seconds));double factor=offline?.5:1;double earned=income()*seconds*factor;cash=Simulation.safe(cash+earned);simulation.revenueEarned=Simulation.safe(simulation.revenueEarned+grossRevenue()*seconds*factor);simulation.expensesPaid=Simulation.safe(simulation.expensesPaid+operatingExpenses()*seconds*factor);simulation.accrue(seconds);double div=0;for(int i=0;i<shares.length;i++)div+=Simulation.Market.dividend(prices[i],shares[i],seconds)*factor;simulation.dividends=Simulation.safe(simulation.dividends+div);cash=Simulation.safe(cash+div);if(simulation.debt>0&&simulation.loanSeconds<=0)cash-=simulation.repay(simulation.debt,cash);return earned+div;}
    double assets(){double n=simulation.savings-simulation.debt;for(int i=0;i<owned.length;i++)n+=Simulation.Business.saleValue(COST[i],owned[i],simulation.upgrades[i]);for(int i=0;i<shares.length;i++)n+=shares[i]*prices[i];for(int i=0;i<properties.length;i++)n+=properties[i]*Simulation.Property.sale(PROPERTY_COST[i],simulation.propertyUpgrades[i]);return n;}
    double stockValue(){double v=0;for(int i=0;i<shares.length;i++)v+=shares[i]*prices[i];return v;}
    int level(){return 1+(int)Math.min(1000000,Math.floor(Math.sqrt(xp/100)));}
    void earnXp(double n){xp=Economy.balance(xp+n,0);}
    String money(double n){return FinanceDisplay.money(n);}
    String rate(double perSecond){return FinanceDisplay.perMinute(perSecond);}
    void load(){java.util.Map<String,String> state=saveStore.load(prefs.getAll(),System.currentTimeMillis());
        cash=Double.longBitsToDouble(Long.parseLong(state.get("cash")));xp=Double.longBitsToDouble(Long.parseLong(state.get("xp")));
        tapLevel=Integer.parseInt(state.get("tapLevel"));rewardMask=Integer.parseInt(state.get("rewardMask"));dailyClaimDay=Integer.parseInt(state.get("dailyClaimDay"));
        simulation.load(state);for(int i=0;i<history.length;i++)history[i]=Simulation.bits(state,"h"+i);
        lastSaved=Long.parseLong(state.get("saved"));lastMarket=Long.parseLong(state.get("market"));
        for(int i=0;i<owned.length;i++)owned[i]=Integer.parseInt(state.get("b"+i));
        for(int i=0;i<properties.length;i++)properties[i]=Integer.parseInt(state.get("r"+i));
        for(int i=0;i<shares.length;i++){shares[i]=Integer.parseInt(state.get("s"+i));prices[i]=Double.longBitsToDouble(Long.parseLong(state.get("p"+i)));}
    }
    void sanitize(){cash=Economy.balance(cash,1000);xp=Economy.balance(xp,0);tapLevel=Economy.count(tapLevel,200);tapValue=10+tapLevel*10;for(int i=0;i<owned.length;i++)owned[i]=Economy.count(owned[i],1000000);for(int i=0;i<properties.length;i++)properties[i]=Economy.count(properties[i],1000000);for(int i=0;i<shares.length;i++){shares[i]=Economy.count(shares[i],1000000);prices[i]=Economy.stock(prices[i],BASE[i]);}}
    java.util.Map<String,Object> snapshot(){java.util.Map<String,Object> state=new java.util.HashMap<>();
        state.put("cash",Double.doubleToRawLongBits(cash));state.put("xp",Double.doubleToRawLongBits(xp));state.put("tapLevel",tapLevel);state.put("rewardMask",rewardMask);state.put("dailyClaimDay",dailyClaimDay);state.put("saved",lastSaved);state.put("market",lastMarket);
        for(int i=0;i<owned.length;i++)state.put("b"+i,owned[i]);for(int i=0;i<properties.length;i++)state.put("r"+i,properties[i]);for(int i=0;i<shares.length;i++){state.put("s"+i,shares[i]);state.put("p"+i,Double.doubleToRawLongBits(prices[i]));}simulation.save(state);for(int i=0;i<history.length;i++)state.put("h"+i,Double.doubleToRawLongBits(history[i]));return state;
    }
    void save(){sanitize();if(saveStore.save(snapshot(),System.currentTimeMillis())){lastDiskSave=System.currentTimeMillis();saveFailureShown=false;}else if(!saveFailureShown){saveFailureShown=true;toast("Progress could not be saved. Check free storage.");}}
    void marketMove(){marketNews=new String[]{"Fictional news: technology hiring strengthens.","Fictional news: monsoon optimism supports retail.","Fictional news: logistics costs rise.","Fictional news: energy demand improves."}[random.nextInt(4)];for(int k=0;k<history.length-1;k++)history[k]=history[k+1];for(int i=0;i<prices.length;i++){prices[i]=Simulation.Market.nextPrice(prices[i],BASE[i],random.nextDouble(),0);}history[history.length-1]=prices[0];if(selectedTab==2)refreshQuotes();}
    void industryFilter(){String[] labels=new String[GameContent.INDUSTRIES.length+2];labels[0]="All industries";labels[1]="Owned businesses";System.arraycopy(GameContent.INDUSTRIES,0,labels,2,GameContent.INDUSTRIES.length);new android.app.AlertDialog.Builder(this).setTitle("Choose an industry").setItems(labels,(dialog,which)->{businessFilter=which-1;showTab(1);}).setNegativeButton("Close",null).show();}
    void refreshQuotes(){if(marketChart!=null)marketChart.invalidate();if(newsView!=null)newsView.setText(marketNews);if(portfolioView!=null)portfolioView.setText("Portfolio value: "+money(stockValue()));for(int i=0;i<STOCKS.length;i++){if(quoteViews[i]!=null)quoteViews[i].setText(SYMBOLS[i]+" • "+Simulation.Market.SECTORS[i]+" • "+money(prices[i]));if(returnViews[i]!=null)returnViews[i].setText("Unrealized return "+money(shares[i]*prices[i]-simulation.basis[i]));}}
    void tradeStock(int j,boolean buy){final double quote=prices[j];confirm((buy?"Buy ":"Sell ")+STOCKS[j]+"?",money(quote)+" for one fictional share",()->{if(prices[j]!=quote){toast("Price moved. Please review a new quote.");return;}if(buy){if(shares[j]>=1000000)return;if(!spend(quote))return;shares[j]++;simulation.basis[j]=Simulation.safe(simulation.basis[j]+quote);}else{if(shares[j]<=0){toast("No shares owned");return;}settle();double unit=simulation.basis[j]/shares[j];shares[j]--;simulation.basis[j]=Math.max(0,simulation.basis[j]-unit);simulation.realized=Simulation.safe(simulation.realized+quote);cash=Simulation.safe(cash+quote);}earnXp(buy?5:2);complete(2);});}
    void complete(int tab){save();showTab(tab);}
    void businessActions(int j){String[] labels={"Upgrade • "+money(Simulation.Business.upgradeCost(COST[j],simulation.upgrades[j])),"Recruit employee • "+money(Simulation.Workforce.recruitCost(COST[j],simulation.staff[j])),"Train team • "+money(Simulation.Workforce.trainingCost(COST[j],simulation.training[j])),"Hire manager • "+money(COST[j]*.8),"Automation • "+money(Economy.price(COST[j],1.8,simulation.automation[j])),"Sell one • "+money(Simulation.Business.saleValue(COST[j],1,simulation.upgrades[j]))};new android.app.AlertDialog.Builder(this).setTitle(NAMES[j]+" • team "+simulation.staff[j]+" • training "+simulation.training[j]).setItems(labels,(dialog,which)->{if(owned[j]<=0)return;switch(which){case 0:if(simulation.upgrades[j]>=20)return;if(!spend(Simulation.Business.upgradeCost(COST[j],simulation.upgrades[j])))return;simulation.upgrades[j]++;break;case 1:if(simulation.staff[j]>=Math.min(20,owned[j]*5))return;if(!spend(Simulation.Workforce.recruitCost(COST[j],simulation.staff[j])))return;simulation.staff[j]++;break;case 2:if(simulation.staff[j]==0||simulation.training[j]>=10)return;if(!spend(Simulation.Workforce.trainingCost(COST[j],simulation.training[j])))return;simulation.training[j]++;break;case 3:if(simulation.managers[j]>0)return;if(!spend(COST[j]*.8))return;simulation.managers[j]=1;break;case 4:if(simulation.automation[j]>=5)return;if(!spend(Economy.price(COST[j],1.8,simulation.automation[j])))return;simulation.automation[j]++;break;case 5:confirm("Sell one "+NAMES[j]+"?","Sale returns "+money(Simulation.Business.saleValue(COST[j],1,simulation.upgrades[j]))+". Selling the last unit closes its team.",()->{settle();owned[j]--;cash=Simulation.safe(cash+Simulation.Business.saleValue(COST[j],1,simulation.upgrades[j]));if(owned[j]==0){simulation.staff[j]=0;simulation.training[j]=0;simulation.managers[j]=0;simulation.automation[j]=0;simulation.upgrades[j]=0;}complete(1);});return;}earnXp(20);complete(1);}).setNegativeButton("Close",null).show();}
    void propertyActions(int j){new android.app.AlertDialog.Builder(this).setTitle(PROPERTIES[j]).setItems(new String[]{"Upgrade • "+money(Simulation.Property.upgradeCost(PROPERTY_COST[j],simulation.propertyUpgrades[j])),"Sell one • "+money(Simulation.Property.sale(PROPERTY_COST[j],simulation.propertyUpgrades[j]))},(dialog,which)->{if(properties[j]<=0)return;if(which==0){if(simulation.propertyUpgrades[j]>=10)return;if(!spend(Simulation.Property.upgradeCost(PROPERTY_COST[j],simulation.propertyUpgrades[j])))return;simulation.propertyUpgrades[j]++;complete(3);}else confirm("Sell property?","Return "+money(Simulation.Property.sale(PROPERTY_COST[j],simulation.propertyUpgrades[j])),()->{settle();properties[j]--;cash=Simulation.safe(cash+Simulation.Property.sale(PROPERTY_COST[j],simulation.propertyUpgrades[j]));if(properties[j]==0)simulation.propertyUpgrades[j]=0;complete(3);});}).setNegativeButton("Close",null).show();}
    void banking(){settle();double credit=Simulation.Bank.credit(Math.max(0,assets()),level());String statement="Fictional game bank • Savings 1% / game day • Loan 3% / game day\nSavings "+money(simulation.savings)+" • Debt "+money(simulation.debt)+"\nCredit limit "+money(credit)+" • Loan due in "+String.format(Locale.US,"%.1f",simulation.loanSeconds/3600)+"h\nNet operating income "+rate(income())+" • Dividends "+money(simulation.dividends)+"\nGross receipts "+money(simulation.revenueEarned)+" • Operating expenses "+money(simulation.expensesPaid)+"\nLoan interest accrued "+money(simulation.interestPaid)+" • Net worth "+money(cash+assets());new android.app.AlertDialog.Builder(this).setTitle("Bharat Bank • Simulation").setItems(new String[]{"View financial statement","Deposit ₹1,000","Withdraw ₹1,000","Borrow ₹5,000 • due in 24h","Repay up to ₹1,000","Repay entire balance"},(dialog,which)->{settle();boolean ok=true;switch(which){case 0:new android.app.AlertDialog.Builder(this).setTitle("Financial statement").setMessage(statement).setPositiveButton("Close",null).show();return;case 1:ok=simulation.deposit(1000,cash);if(ok)cash-=1000;break;case 2:ok=simulation.withdraw(1000);if(ok)cash+=1000;break;case 3:ok=simulation.borrow(5000,Math.max(0,assets()),level());if(ok)cash+=5000;break;case 4:cash-=simulation.repay(1000,cash);break;case 5:cash-=simulation.repay(simulation.debt,cash);break;}if(!ok)toast("Transaction unavailable: check funds, credit or existing debt.");complete(4);}).setNegativeButton("Close",null).show();}
    void missions(){int day=utcDay();if(simulation.missionDay<day){simulation.missionDay=day;simulation.missionMask=0;}int employees=0;for(int n:simulation.staff)employees+=n;boolean[] met={totalOwned()>=5,employees>=3,simulation.savings>=1000};String[] names={"Own five businesses","Recruit three employees","Save ₹1,000 in the bank"};for(int i=0;i<3;i++){final int j=i;LinearLayout c=card();line(c,"DAILY MISSION • "+names[i],WHITE);if((simulation.missionMask&(1<<i))!=0)line(c,"Reward collected",GREEN);else if(met[i])button(c,"CLAIM MISSION • ₹500",()->{if((simulation.missionMask&(1<<j))!=0)return;simulation.missionMask|=1<<j;cash=Simulation.safe(cash+500);earnXp(50);complete(4);});else line(c,"In progress • Reward ₹500",MUTED);add(content,c,10);}}
    int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+0.5f);}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    GradientDrawable gradient(int top,int bottom,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{top,bottom});d.setCornerRadius(dp(radius));return d;}
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(bold?FigmaUi.bold():FigmaUi.medium());return t;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    void add(LinearLayout p,View v,int bottom){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(bottom);p.addView(v,lp);}
    void spacer(LinearLayout p,int h){View v=new View(this);p.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    LinearLayout card(){LinearLayout c=vertical();c.setPadding(dp(18),dp(17),dp(18),dp(17));GradientDrawable background=gradient(PANEL,PANEL,20);background.setStroke(dp(1),FigmaDarkTheme.BORDER);c.setBackground(background);return c;}
    void button(LinearLayout parent,String label,Runnable action){buttonColor(parent,label,FigmaDarkTheme.PRIMARY,BG,action);}
    void buttonColor(LinearLayout parent,String label,int background,int foreground,Runnable action){TextView b=text(label,14,foreground,true);b.setFocusable(true);b.setClickable(true);b.setMinHeight(dp(48));b.setGravity(Gravity.CENTER);b.setPadding(dp(10),dp(15),dp(10),dp(15));b.setBackground(shape(background,13));b.setOnClickListener(v->{b.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);b.animate().scaleX(.96f).scaleY(.96f).setDuration(80).withEndAction(()->b.animate().scaleX(1).scaleY(1).setDuration(100).start()).start();action.run();});add(parent,b,0);}
    void buildShell(){root=vertical();root.setBackgroundColor(BG);setContentView(root);root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;});root.requestApplyInsets();boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(16),dp(landscape?4:10),dp(16),dp(landscape?4:10));header.setBackgroundColor(BG);if(!landscape)root.addView(header);
        TextView avatar=FigmaUi.style(text("BE",13,FigmaUi.SECONDARY_TEXT,true),FigmaUi.Style.LABEL_M);avatar.setGravity(Gravity.CENTER);GradientDrawable ring=new GradientDrawable();ring.setShape(GradientDrawable.OVAL);ring.setColor(FigmaUi.SECONDARY_SOFT);ring.setStroke(dp(2),SAFFRON);avatar.setBackground(ring);avatar.setContentDescription("Open Empire");avatar.setOnClickListener(v->showTab(4));int av=dp(landscape?34:40);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(av,av);ap.rightMargin=dp(10);header.addView(avatar,ap);
        LinearLayout left=vertical();header.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        moneyView=FigmaUi.style(text("",16,WHITE,true),FigmaUi.Style.NUMBER_M);moneyView.setSingleLine(true);if(android.os.Build.VERSION.SDK_INT>=26)moneyView.setAutoSizeTextTypeUniformWithConfiguration(10,16,1,android.util.TypedValue.COMPLEX_UNIT_SP);add(left,moneyView,2);
        levelView=FigmaUi.style(text("",11,GOLD,true),FigmaUi.Style.LABEL_S);levelView.setSingleLine(true);levelView.setEllipsize(android.text.TextUtils.TruncateAt.END);add(left,levelView,0);
        LinearLayout chip=new LinearLayout(this);chip.setGravity(Gravity.CENTER_VERTICAL);chip.setPadding(dp(10),dp(7),dp(12),dp(7));GradientDrawable chipBg=shape(PANEL2,999);chipBg.setStroke(dp(1),FigmaDarkTheme.BORDER);chip.setBackground(chipBg);
        chip.addView(new FigmaUi.Icon(this,"bolt",GREEN),new LinearLayout.LayoutParams(dp(16),dp(16)));
        incomeView=FigmaUi.style(text("",13,GREEN,true),FigmaUi.Style.NUMBER_S);incomeView.setSingleLine(true);incomeView.setMaxWidth(dp(170));incomeView.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-2,-2);ip.leftMargin=dp(5);chip.addView(incomeView,ip);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,-2);cp.leftMargin=dp(8);header.addView(chip,cp);
        updateHeader();scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));content=vertical();content.setPadding(dp(16),dp(landscape?6:13),dp(16),dp(landscape?12:30));if(landscape){LinearLayout body=vertical();body.addView(header);body.addView(content);scroll.addView(body);}else scroll.addView(content);View navRule=new View(this);navRule.setBackgroundColor(FigmaDarkTheme.BORDER);root.addView(navRule,new LinearLayout.LayoutParams(-1,1));nav=new LinearLayout(this);nav.setPadding(dp(4),0,dp(4),0);nav.setBackgroundColor(PANEL);root.addView(nav);}
    void drawNav(){nav.removeAllViews();boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;String[] icons={"home","briefcase","chart","building","crown"};String[] tabs={"Home","Businesses","Markets","Properties","Empire"};
        for(int i=0;i<tabs.length;i++){final int idx=i;boolean on=selectedTab==i;LinearLayout cell=vertical();cell.setGravity(Gravity.CENTER);cell.setPadding(dp(1),dp(landscape?3:8),dp(1),dp(landscape?3:8));cell.setMinimumHeight(dp(landscape?48:64));
            android.widget.FrameLayout pill=new android.widget.FrameLayout(this);if(on)pill.setBackground(shape(FigmaUi.PRIMARY_SOFT,16));pill.addView(new FigmaUi.Icon(this,icons[i],on?SAFFRON:FigmaUi.TERTIARY_TEXT),new android.widget.FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));
            LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(56),dp(landscape?26:32));pp.gravity=Gravity.CENTER_HORIZONTAL;pp.bottomMargin=dp(landscape?2:4);cell.addView(pill,pp);
            TextView label=FigmaUi.style(text(tabs[i],11,on?GOLD:FigmaUi.TERTIARY_TEXT,true),FigmaUi.Style.LABEL_S);label.setLetterSpacing(0);label.setSingleLine(true);label.setGravity(Gravity.CENTER);FigmaUi.fitWidth(label,6);cell.addView(label,new LinearLayout.LayoutParams(-1,-2));
            nav.addView(cell,new LinearLayout.LayoutParams(0,-2,1));cell.setFocusable(true);cell.setContentDescription(tabs[i]+(on?", selected":""));cell.setOnClickListener(v->showTab(idx));}}
    void updateHeader(){if(moneyView==null)return;moneyView.setText(money(cash));incomeView.setText("Net "+rate(income()));levelView.setText("LV "+level()+" · "+FigmaUi.levelTitle(level()).toUpperCase(Locale.US));refreshHome();}
    void refreshHome(){if(selectedTab!=0||homeNetWorth==null)return;double worth=cash+assets();homeNetWorth.setText(money(worth));homeCash.setText(money(cash));homeIncome.setText(rate(income()));homeDelta.setText(deltaText(worth));}
    void showTab(int tab){selectedTab=tab;homeNetWorth=null;if(content==null)return;content.removeAllViews();drawNav();if(tab==0)home();else if(tab==1)business();else if(tab==2)stocks();else if(tab==3)realEstate();else profile();updateHeader();scroll.scrollTo(0,0);if(android.os.Build.VERSION.SDK_INT<26 || android.animation.ValueAnimator.areAnimatorsEnabled()){content.setAlpha(.65f);content.animate().alpha(1f).setDuration(180).start();}}
    void heading(String title,String subtitle){boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;add(content,text(title,landscape?18:25,WHITE,true),landscape?3:5);add(content,text(subtitle,landscape?11:13,MUTED,false),landscape?8:18);}
    void line(LinearLayout c,String s,int color){add(c,text(s,13,color,false),9);}
    void hero(){LinearLayout c=vertical();c.setPadding(dp(18),dp(16),dp(18),dp(16));c.setBackground(shape(PANEL,20));add(c,text("YOUR BUSINESS PORTFOLIO",12,SAFFRON,true),8);
        View skyline=new SkylineView();skyline.setContentDescription("Original Mumbai skyline illustration");c.addView(skyline,new LinearLayout.LayoutParams(-1,dp(88)));add(c,text("Mumbai • Growing across Bharat",14,MUTED,false),12);LinearLayout stats=new LinearLayout(this);c.addView(stats);stat(stats,"NET WORTH",money(cash+assets()));stat(stats,"BUSINESSES",""+totalOwned());add(content,c,16);}
    void stat(LinearLayout row,String name,String value){LinearLayout l=vertical();l.setPadding(dp(10),dp(12),dp(8),dp(10));l.setBackground(shape(Color.rgb(17,33,58),12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(3),0,dp(3),0);row.addView(l,p);add(l,text(name,10,MUTED,true),7);add(l,text(value,17,WHITE,true),0);}
    void home(){wealthHero();awayCard();quickActions();if(dailyClaimDay<utcDay())dailyReward();levelCard();topEarners();hustle();}
    /** Figma 6:94 Wealth hero, bound to live state. Rank chip shows the wealth tier (online leaderboard not implemented). */
    void wealthHero(){double worth=cash+assets();android.widget.FrameLayout frame=new android.widget.FrameLayout(this);GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff173634,0xff111d20});bg.setCornerRadius(dp(24));bg.setStroke(dp(1),0xccf0a23b);frame.setBackground(bg);frame.setClipToOutline(true);
        frame.addView(new FigmaUi.Jaali(this),new android.widget.FrameLayout.LayoutParams(-1,-1));LinearLayout c=vertical();c.setPadding(dp(20),dp(20),dp(20),dp(20));frame.addView(c,new android.widget.FrameLayout.LayoutParams(-1,-2));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);c.addView(row);row.addView(FigmaUi.style(text("NET WORTH",11,MUTED,true),FigmaUi.Style.LABEL_S),new LinearLayout.LayoutParams(0,-2,1));row.addView(chip("trophy",GOLD,wealthRank(worth),WHITE,0xb30b1416));
        homeNetWorth=FigmaUi.style(text(money(worth),36,WHITE,true),FigmaUi.Style.NUMBER_XL);homeNetWorth.setSingleLine(true);if(android.os.Build.VERSION.SDK_INT>=26)homeNetWorth.setAutoSizeTextTypeUniformWithConfiguration(16,36,1,android.util.TypedValue.COMPLEX_UNIT_SP);LinearLayout.LayoutParams nw=new LinearLayout.LayoutParams(-1,dp(44));nw.topMargin=dp(14);c.addView(homeNetWorth,nw);
        homeDelta=FigmaUi.style(text(deltaText(worth),12,GREEN,true),FigmaUi.Style.LABEL_M);homeDelta.setLetterSpacing(0);homeDelta.setPadding(dp(6),dp(2),dp(6),dp(2));homeDelta.setBackground(shape(FigmaUi.GAIN_SOFT,6));LinearLayout dr=new LinearLayout(this);dr.addView(homeDelta);LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(-2,-2);dl.topMargin=dp(4);c.addView(dr,dl);
        LinearLayout minis=new LinearLayout(this);LinearLayout.LayoutParams ml=new LinearLayout.LayoutParams(-1,-2);ml.topMargin=dp(16);c.addView(minis,ml);homeCash=FigmaUi.style(text(money(cash),16,WHITE,true),FigmaUi.Style.NUMBER_M);homeIncome=FigmaUi.style(text(rate(income()),16,GREEN,true),FigmaUi.Style.NUMBER_M);
        minis.addView(mini("wallet",SAFFRON,FigmaUi.PRIMARY_SOFT,"CASH",homeCash),new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams second=new LinearLayout.LayoutParams(0,-2,1);second.leftMargin=dp(12);minis.addView(mini("bolt",GREEN,FigmaUi.GAIN_SOFT,"INCOME",homeIncome),second);
        double businessValue=0;for(int i=0;i<owned.length;i++)businessValue+=Simulation.Business.saleValue(COST[i],owned[i],simulation.upgrades[i]);double propertyValue=0;for(int i=0;i<properties.length;i++)propertyValue+=properties[i]*Simulation.Property.sale(PROPERTY_COST[i],simulation.propertyUpgrades[i]);
        double[] parts={businessValue,propertyValue,stockValue(),Math.max(0,cash+simulation.savings)};int[] colors={SAFFRON,FigmaUi.SECONDARY,FigmaUi.MARKET,MUTED};String[] names={"Businesses","Properties","Stocks","Cash"};int[] pct=FigmaUi.percentages(parts);
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(8));bl.topMargin=dp(16);c.addView(new FigmaUi.SegmentBar(this,parts,colors),bl);
        LinearLayout legend=vertical();LinearLayout.LayoutParams ll=new LinearLayout.LayoutParams(-1,-2);ll.topMargin=dp(8);c.addView(legend,ll);LinearLayout lr=null;StringBuilder spoken=new StringBuilder("Portfolio: ");
        for(int i=0;i<parts.length;i++){if(i%3==0){lr=new LinearLayout(this);legend.addView(lr);}TextView item=FigmaUi.style(text("●  "+names[i]+" "+pct[i]+"%",12,MUTED,false),FigmaUi.Style.BODY_S);item.setPadding(0,dp(2),dp(14),dp(2));android.text.SpannableString dot=new android.text.SpannableString(item.getText());dot.setSpan(new android.text.style.ForegroundColorSpan(colors[i]),0,1,0);item.setText(dot);lr.addView(item);spoken.append(names[i]).append(' ').append(pct[i]).append("%, ");}
        legend.setContentDescription(spoken.toString());add(content,frame,16);}
    String wealthRank(double worth){double[] goals={10000,100000,1000000,10000000,100000000};String[] ranks={"Street Hustler","Local Entrepreneur","City Tycoon","Crorepati","Empire Legend"};int index=0;while(index<goals.length-1&&worth>=goals[index])index++;return ranks[index];}
    String deltaText(double worth){double perHour=income()*3600;String arrow=perHour<0?"▼ ":"▲ ";if(worth<=0||!Economy.finite(perHour))return arrow+money(perHour)+"/hr";double pct=Math.abs(perHour)/worth*100;String p=pct>=999?">999":String.format(Locale.US,pct<10?"%.1f":"%.0f",pct);return arrow+p+"%  ·  "+(perHour<0?"":"+")+money(perHour)+"/hr";}
    LinearLayout chip(String icon,int iconColor,String label,int textColor,int background){LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(8),dp(4),dp(10),dp(4));c.setBackground(shape(background,999));c.addView(new FigmaUi.Icon(this,icon,iconColor),new LinearLayout.LayoutParams(dp(14),dp(14)));TextView t=FigmaUi.style(text(label,11,textColor,true),FigmaUi.Style.LABEL_S);t.setLetterSpacing(0);t.setSingleLine(true);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.leftMargin=dp(5);c.addView(t,lp);return c;}
    android.widget.FrameLayout iconTile(String icon,int tint,int soft,int size,int iconSize,int radius){android.widget.FrameLayout f=new android.widget.FrameLayout(this);f.setBackground(shape(soft,radius));f.addView(new FigmaUi.Icon(this,icon,tint),new android.widget.FrameLayout.LayoutParams(dp(iconSize),dp(iconSize),Gravity.CENTER));f.setMinimumWidth(dp(size));f.setMinimumHeight(dp(size));return f;}
    LinearLayout mini(String icon,int tint,int soft,String label,TextView value){LinearLayout m=new LinearLayout(this);m.setGravity(Gravity.CENTER_VERTICAL);m.setPadding(dp(10),dp(10),dp(8),dp(10));m.setBackground(shape(0x990b1416,12));LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(dp(32),dp(32));tl.rightMargin=dp(10);m.addView(iconTile(icon,tint,soft,32,18,9),tl);LinearLayout col=vertical();m.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text(label,11,MUTED,true),FigmaUi.Style.LABEL_S),3);value.setSingleLine(true);FigmaUi.fitWidth(value,10);add(col,value,0);m.setContentDescription(label);return m;}
    /** Figma 6:192. Offline income is credited automatically at the current 50%/8h rule; this card reports it. */
    void awayCard(){if(awayDismissed||awayEarned<1)return;LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(14),dp(13),dp(13),dp(13));GradientDrawable bg=shape(FigmaUi.PRIMARY_SOFT,16);bg.setStroke(dp(1),SAFFRON);c.setBackground(bg);
        android.widget.FrameLayout coin=iconTile("coin",FigmaUi.ON_ACCENT,SAFFRON,40,22,20);LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(dp(40),dp(40));cl.rightMargin=dp(12);c.addView(coin,cl);
        LinearLayout col=vertical();c.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text("While you were away · "+FigmaUi.duration(awaySeconds),12,MUTED,false),FigmaUi.Style.BODY_S),3);TextView amount=FigmaUi.style(text(money(awayEarned)+" added",17,GOLD,true),FigmaUi.Style.TITLE_M);amount.setSingleLine(true);FigmaUi.fitWidth(amount,11);add(col,amount,1);add(col,FigmaUi.style(text("Offline rate 50%, up to 8 hours",11,FigmaUi.TERTIARY_TEXT,false),FigmaUi.Style.BODY_S),0);
        TextView ok=FigmaUi.style(text("Got it",13,FigmaUi.ON_ACCENT,true),FigmaUi.Style.LABEL_M);ok.setGravity(Gravity.CENTER);ok.setBackground(shape(SAFFRON,12));ok.setMinHeight(dp(44));ok.setPadding(dp(16),0,dp(16),0);ok.setOnClickListener(v->{awayDismissed=true;showTab(0);});LinearLayout.LayoutParams ol=new LinearLayout.LayoutParams(-2,dp(44));ol.leftMargin=dp(8);c.addView(ok,ol);add(content,c,16);}
    int claimableMissions(){int day=utcDay();int mask=simulation.missionDay<day?0:simulation.missionMask;int employees=0;for(int n:simulation.staff)employees+=n;boolean[] met={totalOwned()>=5,employees>=3,simulation.savings>=1000};int n=0;for(int i=0;i<met.length;i++)if(met[i]&&(mask&(1<<i))==0)n++;return n;}
    /** Figma 6:202 Quick actions. */
    void quickActions(){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.TOP);int daily=dailyClaimDay<utcDay()?1:0;
        quickAction(row,"gift",FigmaUi.LUXURY,FigmaUi.LUXURY_SOFT,"Daily reward",daily,()->{if(dailyClaimDay<utcDay())claimDaily();else toast("Come back tomorrow for your next reward.");});
        quickAction(row,"target",FigmaUi.SECONDARY_TEXT,FigmaUi.SECONDARY_SOFT,"Missions",claimableMissions(),()->showTab(4));
        quickAction(row,"bank",FigmaUi.MARKET,FigmaUi.MARKET_SOFT,"Bank",0,()->banking());
        quickAction(row,"users",SAFFRON,FigmaUi.PRIMARY_SOFT,"Hire",0,()->showTab(1));add(content,row,16);}
    void quickAction(LinearLayout row,String icon,int tint,int soft,String label,int badge,Runnable action){LinearLayout cell=vertical();cell.setGravity(Gravity.CENTER_HORIZONTAL);android.widget.FrameLayout holder=new android.widget.FrameLayout(this);android.widget.FrameLayout tile=iconTile(icon,tint,soft,56,26,16);android.widget.FrameLayout.LayoutParams tp=new android.widget.FrameLayout.LayoutParams(dp(56),dp(56),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);holder.addView(tile,tp);
        if(badge>0){TextView b=FigmaUi.style(text(""+badge,11,Color.WHITE,true),FigmaUi.Style.LABEL_S);b.setLetterSpacing(0);b.setGravity(Gravity.CENTER);GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);dot.setColor(0xffe5484d);dot.setStroke(dp(2),BG);b.setBackground(dot);android.widget.FrameLayout.LayoutParams bp=new android.widget.FrameLayout.LayoutParams(dp(20),dp(20),Gravity.TOP|Gravity.CENTER_HORIZONTAL);bp.leftMargin=dp(42);holder.addView(b,bp);}
        cell.addView(holder,new LinearLayout.LayoutParams(-1,dp(62)));TextView t=FigmaUi.style(text(label,12,WHITE,false),FigmaUi.Style.BODY_S);t.setGravity(Gravity.CENTER);t.setSingleLine(true);FigmaUi.fitWidth(t,9);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(6);cell.addView(t,lp);
        cell.setFocusable(true);cell.setClickable(true);cell.setContentDescription(label+(badge>0?", "+badge+" available":""));cell.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);action.run();});row.addView(cell,new LinearLayout.LayoutParams(0,-2,1));}
    /** Figma 6:231 Empire level card. Level titles are presentation labels; city unlocks follow existing net-worth rules. */
    void levelCard(){int lv=level();LinearLayout c=card();LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);c.addView(row);LinearLayout col=vertical();row.addView(col,new LinearLayout.LayoutParams(0,-2,1));
        add(col,FigmaUi.style(text("LV "+lv+" · "+FigmaUi.levelTitle(lv).toUpperCase(Locale.US),11,GOLD,true),FigmaUi.Style.LABEL_S),4);int ti=FigmaUi.titleIndex(lv);String next=ti<FigmaUi.LEVEL_TITLES.length-1?FigmaUi.LEVEL_TITLES[ti+1]:"Level "+(lv+1);add(col,FigmaUi.style(text("Next: "+next,17,WHITE,true),FigmaUi.Style.TITLE_M),0);
        int city=Math.max(simulation.city,Simulation.Progression.cityFor(cash+assets()));String cityLabel=city<Simulation.Progression.CITIES.length-1?"Next city · "+Simulation.Progression.CITIES[city+1]:"All cities unlocked";row.addView(chip("pin",FigmaUi.SECONDARY_TEXT,cityLabel,MUTED,BG));
        double start=100.0*(lv-1)*(lv-1),end=100.0*lv*lv,f=end>start?Math.max(0,Math.min(1,(xp-start)/(end-start))):1;LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,dp(8));bl.topMargin=dp(14);c.addView(new FigmaUi.SegmentBar(this,new double[]{f,Math.max(0,1-f)},new int[]{SAFFRON,PANEL2}),bl);
        LinearLayout foot=new LinearLayout(this);LinearLayout.LayoutParams fl=new LinearLayout.LayoutParams(-1,-2);fl.topMargin=dp(10);c.addView(foot,fl);java.text.NumberFormat nf=java.text.NumberFormat.getIntegerInstance(new Locale("en","IN"));String progress=lv>=1000000?"Maximum level":nf.format(Math.floor(Math.min(xp,end)))+" / "+nf.format(end)+" XP";foot.addView(FigmaUi.style(text(progress,12,MUTED,false),FigmaUi.Style.BODY_S),new LinearLayout.LayoutParams(0,-2,1));foot.addView(FigmaUi.style(text((int)Math.floor(f*100)+"%",12,GOLD,true),FigmaUi.Style.NUMBER_S));
        c.setContentDescription("Level "+lv+", "+(int)Math.floor(f*100)+" percent to next level");add(content,c,20);}
    /** Figma 6:246/6:253 Top earners: owned businesses ranked by live net income. */
    void topEarners(){LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);head.addView(FigmaUi.style(text("Top earners",17,WHITE,true),FigmaUi.Style.TITLE_M),new LinearLayout.LayoutParams(0,-2,1));TextView all=FigmaUi.style(text("All businesses  ›",13,GOLD,true),FigmaUi.Style.LABEL_M);all.setMinHeight(dp(44));all.setGravity(Gravity.CENTER_VERTICAL);all.setOnClickListener(v->showTab(1));head.addView(all);add(content,head,8);
        Integer[] order=new Integer[owned.length];for(int i=0;i<order.length;i++)order[i]=i;double[] net=new double[owned.length];for(int i=0;i<owned.length;i++)net[i]=owned[i]>0?simulation.businessGross(i,RATE[i],owned[i])-simulation.businessCosts(i,RATE[i],owned[i]):Double.NEGATIVE_INFINITY;java.util.Arrays.sort(order,(a,b)->Double.compare(net[b],net[a]));int shown=0;
        for(int n=0;n<order.length&&shown<3;n++){int i=order[n];if(owned[i]<=0)continue;shown++;LinearLayout c=card();LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);c.addView(r);TextView icon=text(ICONS[i],22,WHITE,false);icon.setGravity(Gravity.CENTER);icon.setBackground(shape(PANEL2,12));LinearLayout.LayoutParams il=new LinearLayout.LayoutParams(dp(48),dp(48));il.rightMargin=dp(12);r.addView(icon,il);
            LinearLayout col=vertical();r.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text(NAMES[i],15,WHITE,true),FigmaUi.Style.TITLE_S),3);add(col,FigmaUi.style(text(owned[i]+" owned · Upgrade "+simulation.upgrades[i]+" · Staff "+simulation.staff[i],12,MUTED,false),FigmaUi.Style.BODY_S),0);
            LinearLayout right=vertical();right.setGravity(Gravity.END);r.addView(right);TextView v=FigmaUi.style(text(rate(net[i]),13,net[i]<0?RED:GREEN,true),FigmaUi.Style.NUMBER_S);v.setGravity(Gravity.END);add(right,v,2);TextView lab=FigmaUi.style(text("net income",11,FigmaUi.TERTIARY_TEXT,false),FigmaUi.Style.BODY_S);lab.setGravity(Gravity.END);add(right,lab,0);
            c.setOnClickListener(x->businessActions(i));c.setContentDescription(NAMES[i]+", "+owned[i]+" owned, net "+rate(net[i]));add(content,c,10);}
        if(shown==0){LinearLayout c=card();add(c,FigmaUi.style(text("No businesses yet",15,WHITE,true),FigmaUi.Style.TITLE_S),4);add(c,FigmaUi.style(text("Open a chai stall or startup to start earning passive income.",12,MUTED,false),FigmaUi.Style.BODY_S),12);button(c,"BROWSE BUSINESSES",()->showTab(1));add(content,c,10);}
        spacer(content,8);}
    void hustle(){LinearLayout c=card();add(c,FigmaUi.style(text("THE HUSTLE",11,GOLD,true),FigmaUi.Style.LABEL_S),6);add(c,FigmaUi.style(text("Every empire starts with one move.",17,WHITE,true),FigmaUi.Style.TITLE_M),8);line(c,"Earn "+money(tapValue)+" per tap and unlock bigger opportunities.",MUTED);button(c,"✦  TAP TO EARN  "+money(tapValue),()->{cash+=tapValue;moneyView.animate().cancel();moneyView.setScaleX(1.04f);moneyView.setScaleY(1.04f);moneyView.animate().scaleX(1).scaleY(1).setDuration(180).start();earnXp(2);updateHeader();save();});add(content,c,13);LinearLayout up=card();add(up,text("🚀  Upgrade your hustle",18,WHITE,true),8);double cost=Economy.price(250,1.8,tapLevel);line(up,"Tap income  "+money(tapValue)+"  →  "+money(tapValue+10),MUTED);buttonColor(up,"UPGRADE  •  "+money(cost),PANEL2,GOLD,()->{if(tapLevel>=200){toast("Hustle fully upgraded");return;}if(!spend(cost))return;tapLevel++;tapValue+=10;earnXp(30);save();showTab(0);});add(content,up,18);}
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
    boolean spend(double n){settle();if(!Economy.canSpend(cash,n)){toast("Not enough cash — keep building!");return false;}cash-=n;return true;}
    void business(){heading("Businesses","Revenue, people and growth");LinearLayout filter=card();buttonColor(filter,"FILTER • "+(businessFilter<0?"ALL INDUSTRIES":businessFilter==0?"OWNED BUSINESSES":GameContent.INDUSTRIES[businessFilter-1]),PANEL2,GOLD,()->industryFilter());add(content,filter,12);for(int i=0;i<NAMES.length;i++){final int j=i;if(businessFilter==0&&owned[i]==0)continue;if(businessFilter>0&&GameContent.BUSINESS_INDUSTRY[i]!=businessFilter-1)continue;LinearLayout c=card();c.addView(new BusinessBanner(i),new LinearLayout.LayoutParams(-1,dp(75)));add(c,text(ICONS[i]+"  "+NAMES[i],19,WHITE,true),10);line(c,"Base revenue "+rate(RATE[i])+" per unit",MUTED);line(c,"Owned "+owned[i]+"  •  Upgrade "+simulation.upgrades[i]+"/20",MUTED);line(c,"Revenue "+rate(simulation.businessGross(i,RATE[i],owned[i])),GREEN);line(c,"Costs & payroll "+rate(simulation.businessCosts(i,RATE[i],owned[i])),MUTED);double price=Economy.price(COST[i],1.16,owned[i]);if(level()<LEVEL_REQ[i]){line(c,"🔒  Unlock at level "+LEVEL_REQ[i],GOLD);}else button(c,"BUY BUSINESS  •  "+money(price),()->{if(owned[j]>=1000000){toast("Maximum businesses reached");return;}if(!spend(price))return;owned[j]++;earnXp(40+LEVEL_REQ[j]*10);save();showTab(1);});if(owned[i]>0){spacer(c,8);buttonColor(c,"MANAGE • "+simulation.staff[i]+" EMPLOYEES",PANEL2,GOLD,()->businessActions(j));}add(content,c,12);}}
    void stocks(){heading("Markets","BSX • 24/7 fictional market");newsView=text(marketNews,13,MUTED,false);add(content,newsView,12);LinearLayout chartCard=card();add(chartCard,text("MARKET PULSE  •  BTEC",12,GOLD,true),9);marketChart=new MarketChartView();marketChart.setContentDescription("Interactive simulated Bharat Tech price chart; drag to inspect history");chartCard.addView(marketChart,new LinearLayout.LayoutParams(-1,dp(135)));add(chartCard,text("Illustrative live simulation • not actual NSE data",11,MUTED,false),0);add(content,chartCard,14);LinearLayout info=card();line(info,"◉  Simulated market — no real money or securities.",GOLD);portfolioView=text("Portfolio value: "+money(stockValue()),13,WHITE,false);add(info,portfolioView,9);add(content,info,14);for(int i=0;i<STOCKS.length;i++){final int j=i;LinearLayout c=card();add(c,text("📊  "+STOCKS[i],18,WHITE,true),4);quoteViews[i]=text(SYMBOLS[i]+" • "+Simulation.Market.SECTORS[i]+" • "+money(prices[i]),13,GREEN,false);add(c,quoteViews[i],9);returnViews[i]=text("Unrealized return "+money(shares[i]*prices[i]-simulation.basis[i]),13,MUTED,false);add(c,returnViews[i],9);buttonColor(c,simulation.watch[i]==1?"★ WATCHING":"☆ ADD TO WATCHLIST",PANEL2,GOLD,()->{simulation.watch[j]=1-simulation.watch[j];save();showTab(2);});spacer(c,8);line(c,"Shares owned: "+shares[i],MUTED);LinearLayout actions=new LinearLayout(this);LinearLayout buy=vertical(),sell=vertical();LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,-2,1);a.setMargins(0,0,dp(5),0);actions.addView(buy,a);LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(0,-2,1);b.setMargins(dp(5),0,0,0);actions.addView(sell,b);button(buy,"BUY 1",()->tradeStock(j,true));buttonColor(sell,"SELL 1",PANEL2,WHITE,()->tradeStock(j,false));add(c,actions,0);add(content,c,12);}}
    void realEstate(){heading("Properties","Residential and commercial investments");for(int i=0;i<PROPERTIES.length;i++){final int j=i;LinearLayout c=card();add(c,text(PROPERTY_ICONS[i]+"  "+PROPERTIES[i],19,WHITE,true),10);line(c,"Base rent "+rate(PROPERTY_RENT[i])+" per unit",MUTED);line(c,(i<2?"Residential":"Commercial")+" • Owned "+properties[i]+" • Upgrade "+simulation.propertyUpgrades[i]+"/10",MUTED);line(c,"Net rent "+rate(simulation.propertyNet(i,PROPERTY_RENT[i],properties[i]))+" • includes 8% maintenance",GREEN);double cost=Economy.price(PROPERTY_COST[i],1.22,properties[i]);button(c,"BUY PROPERTY  •  "+money(cost),()->confirm("Buy "+PROPERTIES[j]+"?",money(cost)+" • recurring rent "+rate(PROPERTY_RENT[j]),()->{if(properties[j]>=1000000){toast("Maximum properties reached");return;}if(!spend(cost))return;properties[j]++;earnXp(70+j*35);save();showTab(3);}));if(properties[i]>0){spacer(c,8);buttonColor(c,"MANAGE PROPERTY",PANEL2,GOLD,()->propertyActions(j));}add(content,c,12);}}
    void profile(){heading("Your empire","Statements, milestones and regional growth");LinearLayout bank=card();line(bank,"Savings "+money(simulation.savings)+" • Debt "+money(simulation.debt),WHITE);button(bank,"BANKING & STATEMENTS",()->banking());add(content,bank,12);missions();LinearLayout c=card();add(c,text("🏆  LEVEL "+level(),27,GOLD,true),12);line(c,"Experience: "+String.format(Locale.US,"%.0f",xp)+" XP",WHITE);line(c,"Next level at: "+((long)level()*level()*100)+" XP",MUTED);line(c,"Cash: "+money(cash),WHITE);line(c,"Businesses owned: "+totalOwned(),WHITE);line(c,"Properties owned: "+totalProperties(),WHITE);line(c,"Investment value: "+money(stockValue()),WHITE);line(c,"Passive income: "+rate(income()),GREEN);line(c,"Total net worth: "+money(cash+assets()),GOLD);line(c,"Dividend income: "+money(simulation.dividends),GREEN);int unlocked=Simulation.Progression.cityFor(cash+assets());simulation.city=Math.max(simulation.city,unlocked);line(c,"Region: "+Simulation.Progression.CITIES[simulation.city]+" • Prestige "+simulation.prestige,GOLD);if(cash+assets()>=1000000000.0*(simulation.prestige+1)&&simulation.prestige<100)button(c,"CLAIM PRESTIGE MILESTONE",()->{simulation.prestige++;earnXp(1000);save();showTab(4);});add(content,c,16);LinearLayout about=card();add(about,text("✦  HOW IT WORKS",16,GOLD,true),9);line(about,"Businesses and property generate passive income.",MUTED);line(about,"Offline earnings: 50% of income for up to 8 hours.",MUTED);line(about,"Progress automatically saves on this device.",MUTED);line(about,"Stock prices are simulated and may rise or fall.",MUTED);add(content,about,14);achievements();}
    void achievements(){
        String[] names={"First Entrepreneur","Local Business Owner","Rising Investor","Property Baron","Crorepati"};
        String[] desc={"Open your first business","Own five businesses","Own ten stock shares","Buy your first property","Reach ₹1 crore net worth"};
        double[] prizes={500,2500,5000,15000,100000};
        boolean[] met={totalOwned()>=1,totalOwned()>=5,totalShares()>=10,totalProperties()>=1,cash+assets()>=10000000};
        add(content,text("🏆  MILESTONE REWARDS",18,GOLD,true),12);
        for(int i=0;i<names.length;i++){
            final int j=i;LinearLayout c=card();add(c,text((met[i]?"✦  ":"◇  ")+names[i],17,WHITE,true),6);
            line(c,desc[i],MUTED);line(c,"Reward: "+money(prizes[i]),GOLD);
            if((rewardMask&(1<<i))!=0)line(c,"✓ Claimed",GREEN);
            else if(met[i])button(c,"CLAIM REWARD",()->{if((rewardMask&(1<<j))!=0)return;rewardMask|=1<<j;cash+=prizes[j];earnXp(75);save();showTab(4);toast("Reward claimed: "+money(prizes[j]));});
            else line(c,"Locked — keep growing",MUTED);
            add(content,c,10);
        }
    }
    int utcDay(){return (int)(System.currentTimeMillis()/86400000L);}
    void claimDaily(){if(dailyClaimDay>=utcDay())return;dailyClaimDay=utcDay();cash+=1000;earnXp(20);save();showTab(0);toast("Daily reward claimed!");}
    /** Daily reward banner in the Home collect-card style (Figma 6:192 pattern); hidden once claimed. */
    void dailyReward(){if(dailyClaimDay>=utcDay())return;LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(14),dp(13),dp(13),dp(13));GradientDrawable bg=shape(FigmaUi.LUXURY_SOFT,16);bg.setStroke(dp(1),FigmaUi.LUXURY);c.setBackground(bg);
        LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(dp(40),dp(40));tl.rightMargin=dp(12);c.addView(iconTile("gift",FigmaUi.ON_ACCENT,FigmaUi.LUXURY,40,22,20),tl);
        LinearLayout col=vertical();c.addView(col,new LinearLayout.LayoutParams(0,-2,1));add(col,FigmaUi.style(text("Daily reward ready",12,MUTED,false),FigmaUi.Style.BODY_S),3);TextView amount=FigmaUi.style(text("₹1,000 + 20 XP",17,WHITE,true),FigmaUi.Style.TITLE_M);amount.setSingleLine(true);FigmaUi.fitWidth(amount,11);add(col,amount,0);
        TextView claim=FigmaUi.style(text("CLAIM ₹1,000",13,FigmaUi.ON_ACCENT,true),FigmaUi.Style.LABEL_M);claim.setGravity(Gravity.CENTER);claim.setBackground(shape(SAFFRON,12));claim.setPadding(dp(14),0,dp(14),0);claim.setFocusable(true);claim.setClickable(true);claim.setOnClickListener(v->claimDaily());LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-2,dp(44));cl.leftMargin=dp(8);c.addView(claim,cl);add(content,c,16);}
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
    @Override public void onBackPressed(){if(selectedTab!=0)showTab(0);else super.onBackPressed();}
    void confirm(String title,String description,Runnable action){new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(description).setNegativeButton("Cancel",null).setPositiveButton("Confirm",(dialog,which)->action.run()).show();}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}