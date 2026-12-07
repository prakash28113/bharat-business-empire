package in.bharatempire.game;

import android.content.SharedPreferences;
import android.graphics.Canvas;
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
    private int active;
    private long storedAt;
    private TextView headline;
    private int previousLevel,previousTarget;
    MumbaiDistrictScreen(MainActivity app){this.app=app;}
    private SharedPreferences prefs(){return app.getSharedPreferences("mumbai_phase2_preview",0);}
    private void load(){
        if(loaded)return;
        loaded=true;
        if(prefs().contains(MumbaiDistrict.RECORD))district=MumbaiDistrict.read(prefs().getString(MumbaiDistrict.RECORD,""));
        else{
            MumbaiVadaPav old=MumbaiVadaPav.read(prefs().getString(MumbaiVadaPav.ID,""));
            if(old!=null)district=MumbaiDistrict.fromPilot(old);
        }
    }
    private boolean store(long now){
        if(district==null)return false;
        boolean ok=prefs().edit().putString(MumbaiDistrict.RECORD,district.serialize()).commit();
        if(ok)storedAt=now;
        return ok;
    }
    void resume(long now){load();if(district!=null){district.advance(now,true);store(now);}}
    void pause(long now){if(district!=null){district.advance(now,false);store(now);}}
    void tick(long now){
        if(district==null)return;
        district.advance(now,false);
        if(now-storedAt>=15_000)store(now);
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
        load();
        if(district!=null)return false;
        app.add(app.content,app.text("QA district data is not recognized. Nothing was overwritten.",14,app.MUTED,false),12);return true;
    }
    void map(){
        app.add(app.content,app.backTitle("Mumbai Expansion","Back to Menu"),10);
        if(invalid())return;
        LinearLayout info=app.card();
        app.add(info,app.gameText("17 reserved business plots",19,app.WHITE,true),8);
        app.add(info,app.text("QA district. The original city, its plots and money are unchanged. Select a plot or business below.",13,app.MUTED,false),8);
        app.add(info,app.gameText("QA wallet: "+money(district.wallet()),18,app.GOLD,true),7);
        app.add(info,app.text("Funding "+money(district.funds)+" • Sales "+money(district.earned)+" • Spent "+money(district.spent),13,app.MUTED,false),8);
        app.button(info,"District accounts (QA)",()->app.openEmpire(15));
        app.button(info,"Add sandbox test funds",()->change(7,0));
        app.add(app.content,info,10);
        app.add(app.content,new Board(),10);
        long now=System.currentTimeMillis();
        for(int i=0;i<entries.length;i++){
            final int n=i;
            MumbaiDistrict.Shop s=district.shops[i];
            LinearLayout tile=app.card();tile.setMinimumHeight(app.dp(58));
            String t=entries[i].title;
            app.add(tile,app.gameText((i+1)+". "+t,15,app.WHITE,true),3);
            app.add(tile,app.text((s.level>0?"Level "+s.level+" · ":"")+status(i,now),12,app.MUTED,false),0);
            tile.setContentDescription(t+". Open expansion plot.");
            tile.setFocusable(true);tile.setOnClickListener(v->open(n));
            app.add(app.content,tile,7);
        }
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
        if(i<3)app.add(c,new MumbaiVadaScreen.PlotArt(app,s.art(),s.target!=0,i,entries[i].title),8);
        else app.add(c,app.text(entries[i].sector+" · Level "+s.level+" of 10 · building art pending",13,app.MUTED,false),8);
        headline=app.gameText(status(i,System.currentTimeMillis()),15,app.WHITE,true);app.add(c,headline,8);
        app.add(c,app.text("QA wallet: "+money(district.wallet())+"    Stock: "+BusinessStatus.remainingTime(s.stock),13,app.MUTED,false),8);
        if(s.level==10)app.add(c,app.gameText("Prestige ★",18,app.GOLD,true),8);
        if(!s.licence&&district.eligible(i))
            app.button(c,i==0?"Approve starter license":"Buy license · "+money(district.licence(i)),()->change(0,0));
        if(s.licence&&s.target==0&&s.level<10)
            app.button(c,(s.level==0?"Build":"Upgrade to level "+(s.level+1))+" · "+money(district.quote(i)),()->change(1,0));
        if(s.target!=0)app.button(c,"Finish timer (QA only)",()->change(6,0));
        if(s.level>0){
            app.button(c,"Restock · "+money(district.restockQuote(i)),()->change(2,0));
            app.button(c,s.closed?"Reopen":"Close temporarily",()->change(3,0));
            app.button(c,s.licenseHold?"Clear license hold (QA)":"Simulate license hold (QA)",()->change(10,0));
            if(s.tax>0){app.add(c,app.text("Sample tax bill: "+money(s.tax)+(s.taxSuspended(System.currentTimeMillis())?" · overdue":" · within grace"),13,app.MUTED,false),5);app.button(c,"Pay sample tax bill",()->change(12,0));}
            else app.button(c,"Issue sample tax bill (QA)",()->change(11,0));
            app.add(c,app.gameText("Staff · "+s.count()+" / "+district.capacity(i),15,app.WHITE,true),6);
            for(int j=0;j<district.capacity(i);j++){
                final int role=j;int l=s.staff[j];
                if(l<10)app.button(c,(l==0?"Hire ":"Train ") + role(i,j)+(l>0?" Lv "+(l+1):"")+" · "+money(district.staffQuote(i,j)),()->change(4,role));
                else app.add(c,app.text(role(i,j)+" · Level 10",13,app.MUTED,false),5);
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
        app.add(c,app.text("Test terms only: borrow "+money(MumbaiDistrict.TEST_LOAN)+", repay "+money(MumbaiDistrict.TEST_LOAN_DUE)+". Maximum three simultaneous test loans.",13,app.MUTED,false),10);
        app.button(c,"Take sample loan (QA)",()->change(8,0));
        for(int n=0;n<district.loans.length;n++)if(district.loans[n]>0){final int loan=n;app.button(c,"Repay loan "+(n+1)+" · "+money(district.loans[n]),()->change(9,loan));}
        app.add(app.content,c,12);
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
    private void change(int action,int arg){
        if(district==null)return;
        long now=System.currentTimeMillis();
        district.advance(now,false);
        String before=district.serialize();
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
            default:changed=false;
        }
        if(!changed){app.toast("Not available or not enough QA funds.");return;}
        if(!store(now)){district=MumbaiDistrict.read(before);app.toast("The district change could not be saved.");return;}
        app.showTab(4);
    }

    private final class Board extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();
        Board(){super(app);setContentDescription("Seventeen numbered expansion plots. Accessible list follows.");}
        @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);setMeasuredDimension(width,width*390/350);}
        float x(int i){return 63+(i%3)*110+(i/3%2)*10;}
        float y(int i){return 40+(i/3)*62;}
        void diamond(Canvas c,float x,float y,int color){path.reset();path.moveTo(x,y-24);path.lineTo(x+47,y);path.lineTo(x,y+24);path.lineTo(x-47,y);path.close();paint.setColor(color);c.drawPath(path,paint);}
        @Override protected void onDraw(Canvas c){
            float scale=getWidth()/350f;c.save();c.scale(scale,scale);
            paint.setColor(0xffded3b8);c.drawRoundRect(0,0,350,390,14,14,paint);
            for(int i=0;i<entries.length;i++){
                MumbaiDistrict.Shop s=district.shops[i];float x=x(i),y=y(i);
                diamond(c,x,y+4,0xffac865c);diamond(c,x,y,s.level>0?0xff32856a:s.target>0?0xffb77e37:0xff6c8b4b);
                paint.setColor(0xffffffff);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(15);
                c.drawText((i+1)+(s.level>0?" · "+s.level:""),x,y+5,paint);
            }c.restore();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN)return true;
            if(e.getActionMasked()!=MotionEvent.ACTION_UP)return super.onTouchEvent(e);
            float s=getWidth()/350f;
            for(int i=0;i<entries.length;i++)if(Math.abs(e.getX()/s-x(i))/47+Math.abs(e.getY()/s-y(i))/24<=1f){performClick();open(i);return true;}
            return true;
        }
        @Override public boolean performClick(){return super.performClick();}
    }
}
