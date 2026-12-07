package in.bharatempire.game;

import android.content.SharedPreferences;
import android.graphics.*;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Dedicated QA district card. Never mutates the city lot array, legacy wallet, or entitlements. */
final class MumbaiVadaScreen {
    private final MainActivity app;
    private MumbaiVadaPav stall;
    private long writtenAt;
    private boolean loaded;
    private TextView status;
    private int visibleLevel,visibleTarget;
    private boolean visibleSelling;

    MumbaiVadaScreen(MainActivity app){this.app=app;}
    private SharedPreferences prefs(){return app.getSharedPreferences("mumbai_phase2_preview",0);}
    private void load(){if(loaded)return;loaded=true;stall=MumbaiVadaPav.read(prefs().getString(MumbaiVadaPav.ID,""));}
    private boolean store(long now){
        if(stall==null||!stall.active())return true;
        boolean ok=prefs().edit().putString(MumbaiVadaPav.ID,stall.serialize()).commit();
        if(ok)writtenAt=now;
        return ok;
    }

    void resume(long now){
        load();
        if(stall!=null&&stall.active()){stall.advance(now,Simulation.OFFLINE_EFFICIENCY);store(now);}
    }
    void pause(long now){if(stall!=null&&stall.active()){stall.advance(now,1);store(now);}}
    void tick(long now){
        if(stall==null||!stall.active())return;
        stall.advance(now,1);
        if(now-writtenAt>=15_000)store(now);
        if(app.selectedTab==4&&app.empireView==14&&status!=null){
            if(visibleLevel!=stall.level||visibleTarget!=stall.target||visibleSelling!=stall.selling()){
                app.showTab(4);
            }else status.setText(summary(now));
        }
    }

    private String summary(long now){
        String state=stall.target!=0
            ? (stall.level==0?"Building":"Upgrading to level "+stall.target)+" · "+BusinessStatus.remainingTime(Math.max(0,stall.due-now))
            : stall.level==0?"Reserved plot · Ready to build":stall.closed?"Closed · Sales paused":stall.selling()?"Open · "+app.money(stall.rate())+" per minute":"Out of supplies · Sales paused";
        return state+"\nQA wallet: "+app.money(stall.wallet)+(stall.level>0?"   ·   Stock: "+BusinessStatus.remainingTime(Math.round(stall.stock*1000)):"");
    }

    void render(){
        load();
        app.add(app.content,app.backTitle("Vada Pav Stall","Back to Menu"),10);
        app.button(app.content,"Back to Mumbai catalogue",()->app.openEmpire(13));
        LinearLayout c=app.card();
        app.add(c,app.gameText("Mumbai expansion plot 01",16,app.WHITE,true),6);
        app.add(c,app.text("QA preview · Separate wallet and save. Prices are for testing only.",13,app.MUTED,false),10);
        if(stall==null){app.add(c,app.text("Preview save not recognized. No data was overwritten.",13,app.MUTED,false),0);app.add(app.content,c,12);return;}
        long now=System.currentTimeMillis();stall.advance(now,1);
        visibleLevel=stall.level;visibleTarget=stall.target;visibleSelling=stall.selling();
        app.add(c,new PlotArt(app,stall.level==0?0:stall.artLevel(),stall.target!=0),8);
        status=app.gameText(summary(now),14,app.WHITE,false);
        app.add(c,status,8);
        if(stall.level>0){
            app.add(c,app.gameText("Level "+stall.level+" / 10"+(stall.prestige()?"  ·  Prestige ★":""),17,app.GOLD,true),8);
            app.add(c,app.text("Inputs: pav, potatoes, oil and chutney. The stall sells automatically while it has supplies.",13,app.MUTED,false),10);
        }
        if(stall.target==0&&stall.level<10){
            String next=stall.level==0?"Build stall":MumbaiCatalogue.timedUpgrade(stall.level)?"Start level "+(stall.level+1):"Upgrade to level "+(stall.level+1);
            app.button(c,next+" · "+app.money(stall.nextPrice()),()->change(0));
        }
        if(stall.level>0){
            if(stall.stock<MumbaiVadaPav.STOCK_MAX)app.button(c,"Restock · "+app.money(MumbaiVadaPav.RESTOCK_COST),()->change(1));
            else if(stall.selling())app.button(c,"Restock · "+app.money(MumbaiVadaPav.RESTOCK_COST),()->change(1));
            app.button(c,stall.closed?"Reopen stall":"Close stall",()->change(2));
        }
        app.add(app.content,c,12);
    }

    private void change(int action){
        if(stall==null)return;
        long now=System.currentTimeMillis();
        stall.advance(now,1);
        String before=stall.serialize();
        boolean changed=action==0?stall.buyNext(now):action==1?stall.restock():stall.toggleClosure();
        if(!changed){app.toast(action==1&&stall.stock>=MumbaiVadaPav.STOCK_MAX?"Supplies are already full":"Not available yet");return;}
        if(!store(now)){stall=MumbaiVadaPav.read(before);app.toast("Could not save the trial change");return;}
        app.showTab(4);
    }

    /** Original test-stage art: a common plot and ground origin, three business silhouettes. */
    private static final class PlotArt extends View {
        private final int stage;
        private final boolean busy;
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path=new Path();
        PlotArt(MainActivity context,int stage,boolean busy){
            super(context);this.stage=stage;this.busy=busy;
            setContentDescription(stage==0?"Reserved Vada Pav expansion plot":"Vada Pav stage "+stage);
        }
        @Override protected void onMeasure(int w,int h){int width=MeasureSpec.getSize(w);setMeasuredDimension(width,Math.round(width*.51f));}
        void shape(Canvas c,int color,float... xy){p.setColor(color);path.reset();path.moveTo(xy[0],xy[1]);for(int k=2;k<xy.length;k+=2)path.lineTo(xy[k],xy[k+1]);path.close();c.drawPath(path,p);}
        @Override protected void onDraw(Canvas c){
            c.save();float s=Math.min(getWidth()/320f,getHeight()/164f);c.translate((getWidth()-320*s)/2f,0);c.scale(s,s);
            p.setColor(0xfff8e8c8);c.drawRoundRect(0,0,320,164,16,16,p);
            shape(c,0xffc89d66,160,61,278,111,160,161,42,111);
            shape(c,0xff87b859,160,58,272,108,160,156,48,108);
            if(stage==0){if(busy){for(int k=0;k<5;k++)shape(c,0xffbb722e,87+k*28,112+k*2,95+k*28,108+k*2,102+k*28,112+k*2,94+k*28,116+k*2);}c.restore();return;}
            float w=stage==10?78:stage==5?66:53,h=stage==10?63:stage==5?48:36, lean=w*.44f;
            float x=160,y=107,front=y+lean,back=y-lean;
            shape(c,0xff4e7650,x-w+9,y+6,x,back+6,x+w+10,y+7,x,front+8);
            shape(c,0xfff8c567,x-w,y,x,front,x,front-h,x-w,y-h);
            shape(c,0xffca6b43,x,front,x+w,y,x+w,y-h,x,front-h);
            shape(c,0xff984b31,x-w,y-h,x,back-h,x+w,y-h,x,front-h);
            shape(c,stage==10?0xffbf623b:0xffe98142,x-w-4,y-h-5,x,back-h-5,x+w+4,y-h-5,x,front-h-4);
            shape(c,0xff664131,x-w+9,y-9,x-9,front-11,x-9,front-h+8,x-w+9,y-h+9);
            shape(c,0xffec9634,x-w+5,y-7,x-7,front-9,x-7,front-5,x-w+5,y-3);
            shape(c,0xff26664a,x-w+4,y-h-1,x-6,front-h-3,x-6,front-h+5,x-w+4,y-h+7);
            shape(c,0xff85beb1,x+12,front-14,x+w-12,y-12,x+w-12,y-h+12,x+12,front-h+13);
            p.setColor(0xffffd26a);c.drawCircle(x-w*.52f,y+lean*.47f-13,3.5f,p);
            if(stage>=5){shape(c,0xffffebb2,x-w-2,y-h-9,x,front-h-10,x,front-h-5,x-w-2,y-h-4);}
            if(stage==10){p.setColor(0xffe8bf45);c.drawCircle(160,back-h-1,7,p);}
            c.restore();
        }
    }
}
