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
    boolean running=false;
    final Runnable tick=new Runnable(){public void run(){if(!running)return;long now=System.currentTimeMillis();settle();lastSaved=now;if(now-lastMarket>=15000){marketMove();lastMarket=now;}if(now-lastDiskSave>=15000)save();updateHeader();handler.postDelayed(this,1000);}};

    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);prefs=getSharedPreferences("empire_save_v1",MODE_PRIVATE);saveStore=new SaveStore(this);try{load();}catch(SaveStore.RecoveryRequiredException error){recoveryBlocked=true;new android.app.AlertDialog.Builder(this).setTitle("Save recovery required").setMessage(error.getMessage()+" Close the game and keep its app data for recovery.").setCancelable(false).setPositiveButton("Close",(dialog,which)->finish()).show();return;}sanitize();long now=System.currentTimeMillis();double offline=advance(Math.max(0,Math.min(28800,(now-lastSaved)/1000.0)),true);lastSaved=now;buildShell();showTab(0);if(offline>=1)toast("Welcome back! Offline earnings: "+money(offline));}
    @Override protected void onResume(){super.onResume();if(recoveryBlocked)return;if(!running){long now=System.currentTimeMillis();if(hasBeenPaused){double earned=advance(Math.max(0,Math.min(28800,(now-lastSaved)/1000.0)),true);if(earned>=1)toast("Offline earnings: "+money(earned));}hasBeenPaused=false;lastSaved=now;lastTick=android.os.SystemClock.elapsedRealtime();running=true;save();updateHeader();handler.postDelayed(tick,1000);}}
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
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));else t.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));return t;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    void add(LinearLayout p,View v,int bottom){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(bottom);p.addView(v,lp);}
    void spacer(LinearLayout p,int h){View v=new View(this);p.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    LinearLayout card(){LinearLayout c=vertical();c.setPadding(dp(18),dp(17),dp(18),dp(17));GradientDrawable background=gradient(PANEL,PANEL,20);background.setStroke(dp(1),FigmaDarkTheme.BORDER);c.setBackground(background);return c;}
    void button(LinearLayout parent,String label,Runnable action){buttonColor(parent,label,FigmaDarkTheme.PRIMARY,BG,action);}
    void buttonColor(LinearLayout parent,String label,int background,int foreground,Runnable action){TextView b=text(label,14,foreground,true);b.setFocusable(true);b.setClickable(true);b.setMinHeight(dp(48));b.setGravity(Gravity.CENTER);b.setPadding(dp(10),dp(15),dp(10),dp(15));b.setBackground(shape(background,13));b.setOnClickListener(v->{b.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);b.animate().scaleX(.96f).scaleY(.96f).setDuration(80).withEndAction(()->b.animate().scaleX(1).scaleY(1).setDuration(100).start()).start();action.run();});add(parent,b,0);}
    void buildShell(){root=vertical();root.setBackgroundColor(BG);setContentView(root);root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;});root.requestApplyInsets();header=vertical();boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;header.setPadding(dp(20),dp(landscape?6:19),dp(20),dp(landscape?5:13));header.setBackgroundColor(BG);root.addView(header);LinearLayout stats=new LinearLayout(this);stats.setGravity(Gravity.CENTER_VERTICAL);header.addView(stats);LinearLayout left=vertical();stats.addView(left,new LinearLayout.LayoutParams(0,-2,1));if(!landscape)add(left,text("YOUR CASH BALANCE",10,MUTED,true),5);moneyView=text("",landscape?22:28,WHITE,true);moneyView.setSingleLine(true);if(android.os.Build.VERSION.SDK_INT>=26)moneyView.setAutoSizeTextTypeUniformWithConfiguration(12,landscape?22:28,1,android.util.TypedValue.COMPLEX_UNIT_SP);add(left,moneyView,3);incomeView=text("",12,GREEN,true);add(left,incomeView,0);LinearLayout right=vertical();right.setPadding(dp(12),dp(9),dp(12),dp(9));right.setBackground(shape(PANEL2,13));stats.addView(right);levelView=text("",12,GOLD,true);add(right,levelView,0);updateHeader();scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));content=vertical();content.setPadding(dp(16),dp(landscape?6:13),dp(16),dp(landscape?12:30));scroll.addView(content);nav=new LinearLayout(this);nav.setPadding(dp(7),dp(4),dp(7),dp(4));nav.setBackground(shape(PANEL,20));root.addView(nav);}
    void drawNav(){nav.removeAllViews();boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;String[] icons={"⌂","▦","↗","▥","★"};String[] tabs={"Home","Businesses","Markets","Properties","Empire"};for(int i=0;i<tabs.length;i++){final int idx=i;LinearLayout cell=vertical();cell.setGravity(Gravity.CENTER);cell.setPadding(dp(2),dp(3),dp(2),dp(3));cell.setMinimumHeight(dp(56));if(selectedTab==i)cell.setBackground(shape(PANEL2,14));TextView icon=text(icons[i],landscape?18:23,selectedTab==i?GOLD:MUTED,true);icon.setGravity(Gravity.CENTER);add(cell,icon,2);TextView label=text(tabs[i],10,selectedTab==i?GOLD:MUTED,true);label.setSingleLine(false);label.setMaxLines(landscape?1:2);label.setMinLines(landscape?1:2);if(android.os.Build.VERSION.SDK_INT>=26)label.setAutoSizeTextTypeUniformWithConfiguration(8,10,1,android.util.TypedValue.COMPLEX_UNIT_SP);if(android.os.Build.VERSION.SDK_INT>=29)label.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE);label.setGravity(Gravity.CENTER);add(cell,label,0);nav.addView(cell,new LinearLayout.LayoutParams(0,-2,1));cell.setFocusable(true);cell.setContentDescription(tabs[i]);cell.setOnClickListener(v->showTab(idx));}}
    void updateHeader(){if(moneyView==null)return;moneyView.setText(money(cash));incomeView.setText("Net "+rate(income()));levelView.setText("LVL "+level()+"  ✦");}
    void showTab(int tab){selectedTab=tab;if(content==null)return;content.removeAllViews();drawNav();if(tab==0)home();else if(tab==1)business();else if(tab==2)stocks();else if(tab==3)realEstate();else profile();updateHeader();scroll.scrollTo(0,0);if(android.os.Build.VERSION.SDK_INT<26 || android.animation.ValueAnimator.areAnimatorsEnabled()){content.setAlpha(.65f);content.animate().alpha(1f).setDuration(180).start();}}
    void heading(String title,String subtitle){boolean landscape=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;add(content,text(title,landscape?18:25,WHITE,true),landscape?3:5);add(content,text(subtitle,landscape?11:13,MUTED,false),landscape?8:18);}
    void line(LinearLayout c,String s,int color){add(c,text(s,13,color,false),9);}
    void hero(){LinearLayout c=vertical();c.setPadding(dp(18),dp(16),dp(18),dp(16));c.setBackground(shape(PANEL,20));add(c,text("YOUR BUSINESS PORTFOLIO",12,SAFFRON,true),8);
        View skyline=new SkylineView();skyline.setContentDescription("Original Mumbai skyline illustration");c.addView(skyline,new LinearLayout.LayoutParams(-1,dp(88)));add(c,text("Mumbai • Growing across Bharat",14,MUTED,false),12);LinearLayout stats=new LinearLayout(this);c.addView(stats);stat(stats,"NET WORTH",money(cash+assets()));stat(stats,"BUSINESSES",""+totalOwned());add(content,c,16);}
    void stat(LinearLayout row,String name,String value){LinearLayout l=vertical();l.setPadding(dp(10),dp(12),dp(8),dp(10));l.setBackground(shape(Color.rgb(17,33,58),12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(3),0,dp(3),0);row.addView(l,p);add(l,text(name,10,MUTED,true),7);add(l,text(value,17,WHITE,true),0);}
    void home(){hero();wealthJourney();dailyReward();LinearLayout c=card();add(c,text("⚡  THE HUSTLE",12,GOLD,true),8);add(c,text("Every empire starts with one move.",17,WHITE,true),8);line(c,"Earn "+money(tapValue)+" per tap and unlock bigger opportunities.",MUTED);button(c,"✦  TAP TO EARN  "+money(tapValue),()->{cash+=tapValue;moneyView.animate().cancel();moneyView.setScaleX(1.04f);moneyView.setScaleY(1.04f);moneyView.animate().scaleX(1).scaleY(1).setDuration(180).start();earnXp(2);updateHeader();save();});add(content,c,13);LinearLayout up=card();add(up,text("🚀  Upgrade your hustle",18,WHITE,true),8);double cost=Economy.price(250,1.8,tapLevel);line(up,"Tap income  "+money(tapValue)+"  →  "+money(tapValue+10),MUTED);buttonColor(up,"UPGRADE  •  "+money(cost),PANEL2,GOLD,()->{if(tapLevel>=200){toast("Hustle fully upgraded");return;}if(!spend(cost))return;tapLevel++;tapValue+=10;earnXp(30);save();showTab(0);});add(content,up,18);add(content,text("EXPLORE YOUR EMPIRE",13,GOLD,true),12);quick("☕","Indian Businesses","Open shops, startups and factories",1);quick("📈","Dalal Street","Trade fictional Indian stocks",2);quick("🏙️","Real Estate","Own property in Indian cities",3);quick("🏆","Milestone Rewards","Claim rewards as your empire grows",4);}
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
    void dailyReward(){
        LinearLayout c=card();add(c,text("🎁  DAILY ENTREPRENEUR BONUS",16,GOLD,true),8);
        boolean claimed=dailyClaimDay>=utcDay();
        line(c,claimed?"Come back tomorrow for your next reward.":"Claim ₹1,000 to grow your empire today.",MUTED);
        if(claimed)line(c,"✓ Today's bonus claimed",GREEN);
        else button(c,"CLAIM ₹1,000",()->{if(dailyClaimDay>=utcDay())return;dailyClaimDay=utcDay();cash+=1000;earnXp(20);save();showTab(0);toast("Daily reward claimed!");});
        add(content,c,13);
    }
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