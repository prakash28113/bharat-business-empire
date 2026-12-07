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

    /** Visual QA inset using the exact Mumbai plate; not an assigned live city plot. */
    static final class PlotArt extends View {
        private static final int WIDTH = 512, HEIGHT = 421;
        private static Bitmap districtPlate;
        private final float groundX,groundY;
        private final android.graphics.Rect clip;
        private static final float PIN_X = 240f, PIN_Y = 486f, SCALE = .48f;
        private final int stage;
        private final boolean busy;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF dest = new RectF();
        private final Bitmap plot, building;
        private final MumbaiSpriteRenderer render;
        PlotArt(MainActivity context,int stage,boolean busy){this(context,stage,busy,0,"Vada Pav");}
        PlotArt(MainActivity context,int stage,boolean busy,int shop,String name){
            super(context);this.stage=stage;this.busy=busy;
            if(districtPlate==null){
                int districtMap=getResources().getIdentifier("mumbai_district_overview","drawable",context.getPackageName());
                districtPlate=BitmapFactory.decodeResource(getResources(),districtMap==0?R.drawable.city_map_mumbai:districtMap);
            }
            plot=districtPlate;
            float px=MumbaiDistrictLayout.x(shop),py=MumbaiDistrictLayout.y(shop);
            int x=Math.max(0,Math.min(MumbaiDistrictLayout.WIDTH-WIDTH,Math.round(px-256)));
            int y=Math.max(0,Math.min(MumbaiDistrictLayout.HEIGHT-HEIGHT,Math.round(py-288)));
            groundX=px-x;groundY=py-y;
            float bx=plot.getWidth()/(float)MumbaiDistrictLayout.WIDTH,by=plot.getHeight()/(float)MumbaiDistrictLayout.HEIGHT;
            clip=new android.graphics.Rect(Math.round(x*bx),Math.round(y*by),Math.round((x+WIDTH)*bx),Math.round((y+HEIGHT)*by));
            int res=MumbaiDistrictArt.resource(context,shop,stage);
            building=res!=0?BitmapFactory.decodeResource(getResources(),res):null;
            render=building!=null?new MumbaiSpriteRenderer(MumbaiSpriteProjection.of(shop,stage)):null;
            setContentDescription(stage==0?"Reserved "+name+" expansion plot preview":name+" painted stage "+stage+" on a Mumbai plot preview");
        }
        @Override protected void onMeasure(int w,int h){
            int width=MeasureSpec.getSize(w);setMeasuredDimension(width,Math.round(width*(float)HEIGHT/WIDTH));
        }
        @Override protected void onDraw(Canvas c){
            c.save();
            float scale=Math.min(getWidth()/(float)WIDTH,getHeight()/(float)HEIGHT);
            c.translate((getWidth()-WIDTH*scale)*.5f,(getHeight()-HEIGHT*scale)*.5f);
            c.scale(scale,scale);dest.set(0,0,WIDTH,HEIGHT);
            if(plot!=null)c.drawBitmap(plot,clip,dest,p);
            if(building!=null){
                float x=groundX-PIN_X*SCALE,y=groundY-PIN_Y*SCALE;
                dest.set(x,y,x+building.getWidth()*SCALE,y+building.getHeight()*SCALE);
                render.draw(c,building,dest,p);
            }
            if(busy&&stage==0){
                p.setColor(0xffffd786);
                c.drawRoundRect(groundX-30,groundY-6,groundX+30,groundY+6,5,5,p);
                p.setColor(0xffa75c29);
                for(int i=0;i<4;i++)c.drawRect(groundX-24+i*15,groundY-5,groundX-18+i*15,groundY+5,p);
                p.setColor(0xffffffff);
            }
            c.restore();
        }
    }
}
