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

/** Schematic QA plots; not final environment art. Real sandbox business actions use the same stable IDs. */
final class RegionalDistrictPreview {
    private final MainActivity app;
    private final CityTravelFileStore store;
    private final int selected;
    RegionalDistrictPreview(MainActivity app,int selected){
        this.app=app;this.selected=Math.max(0,Math.min(RegionalPlotGeometry.COUNT-1,selected));
        store=new CityTravelFileStore(app.getFilesDir(),CityTravelPreview.CONNECTED);
    }
    private String money(long v){return app.money(v/100.0);}
    private static String name(CityTravelState.City c){
        switch(c){case HYDERABAD:return "Hyderabad";case BENGALURU:return "Bengaluru";case DELHI:return "Delhi";default:return "Mumbai";}
    }
    void show(){
        CityTravelFileStore.Snapshot snap=store.snapshot();
        if(snap==null||snap.state.active==CityTravelState.City.MUMBAI){app.button(app.content,"Back to travel lab",()->app.openEmpire(18));return;}
        CityTravelState live=snap.state.tick(System.currentTimeMillis());
        RegionalDistrict d=snap.regions.get(live.active);
        if(d==null)d=new RegionalDistrict(live.active,live.account(live.active).activeMillis);
        d.advance(live.account(live.active).activeMillis);
        app.add(app.content,app.backTitle(name(live.active)+" district","Back to travel lab",true),8);
        app.add(app.content,app.text(live.active==CityTravelState.City.HYDERABAD
            ?"QA only · Hyderabad landmark art preview · provisional prices"
            :"QA only · schematic plots · provisional prices",13,app.MUTED,true),7);
        app.add(app.content,new PlotBoard(d),12);
        LinearLayout card=app.card();
        TextView wallet=app.gameText("",18,app.GOLD,true), status=app.text("",14,app.MUTED,false);
        app.add(card,wallet,6);
        app.add(card,app.gameText(d.catalogue[selected].title,20,app.WHITE,true),5);
        app.add(card,status,8);
        TextView action=app.pillButton("Construction",app.SAFFRON,app.WHITE,()->mutate(0));
        TextView restock=app.pillButton("Restock",app.SAFFRON,app.WHITE,()->mutate(1));
        app.add(card,action,7);app.add(card,restock,7);
        app.button(card,"Add QA funds",()->mutate(2));
        app.add(app.content,card,8);
        // Re-read whenever this UI is live, so expired construction and stock labels update without navigation.
        RegionalDistrict starter=d;
        Runnable refresh=()->{
            CityTravelFileStore.Snapshot s=store.snapshot();
            if(s==null||s.state.active!=starter.city)return;
            RegionalDistrict q=s.regions.get(starter.city);if(q==null)q=starter;
            q.advance(s.state.tick(System.currentTimeMillis()).account(starter.city).activeMillis);
            RegionalDistrict.Shop shop=q.shops[selected];
            wallet.setText("District cash "+money(q.cash));
            String text=shop.target>0?"Building level "+shop.target+" · "+Math.max(0,(shop.due-q.clock+999)/1000)+"s"
                :shop.level==0?(q.eligible(selected)?"Ready to build":"Requires previous shop at level 5")
                :"Level "+shop.level+" / 10 · "+(shop.level==10?"Prestige · ":"")+(shop.stock==0?"Out of supplies":(shop.stock/1000)+"s stock");
            status.setText(text);
            action.setText((shop.level==0?"Build · ":"Upgrade · ")+money(q.quote(selected)));
            action.setVisibility(shop.target==0&&shop.level<10&&q.eligible(selected)?View.VISIBLE:View.GONE);
            restock.setText("Restock · "+money(q.restockCost(selected)));
            restock.setVisibility(shop.level>0&&shop.stock<RegionalDistrict.STOCK?View.VISIBLE:View.GONE);
        };
        refresh.run();app.liveTickers.add(refresh);
        for(int i=0;i<d.shops.length;i++){
            int plot=i;
            app.button(app.content,(i+1)+". "+d.catalogue[i].title,()->openPlot(plot));
        }
    }
    private void openPlot(int i){app.regionalPlot=i;app.openEmpire(19);}
    private void mutate(int action){
        CityTravelFileStore.Snapshot s=store.snapshot();
        if(s==null||s.state.active==CityTravelState.City.MUMBAI)return;
        CityTravelState live=s.state.tick(System.currentTimeMillis());
        RegionalDistrict d=s.regions.get(live.active);
        if(d==null)d=new RegionalDistrict(live.active,live.account(live.active).activeMillis);
        d.advance(live.account(live.active).activeMillis);
        boolean ok=action==0?d.buy(selected):action==1?d.restock(selected):d.addQaFunds();
        if(!ok||!store.commitDistrict(s,d,live))app.toast("No district change was saved.");
        app.openEmpire(19);
    }
    private final class PlotBoard extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path plot=new Path();
        private final RectF sceneryBounds=new RectF();
        private final Bitmap scenery;
        private final RegionalDistrict data;
        PlotBoard(RegionalDistrict d){
            super(app);data=d;
            scenery=loadScenery(d.city);
            setContentDescription(name(d.city)+" district. 17 numbered plots. A list follows.");
        }
        private Bitmap loadScenery(CityTravelState.City city){
            if(!BuildConfig.MUMBAI_PHASE3_BUILD||city!=CityTravelState.City.HYDERABAD)return null;
            try(java.io.InputStream in=app.getAssets().open("phase3/hyderabad_old_city.webp")){
                return BitmapFactory.decodeStream(in);
            }catch(java.io.IOException e){return null;}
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
        @Override protected void onMeasure(int width,int height){int w=MeasureSpec.getSize(width);setMeasuredDimension(w,Math.round(w*(float)RegionalPlotGeometry.HEIGHT/RegionalPlotGeometry.WIDTH));}
        @Override protected void onDraw(Canvas c){
            c.drawColor(data.city==CityTravelState.City.HYDERABAD?0xffe9ddaf:data.city==CityTravelState.City.BENGALURU?0xffc7dfbe:0xffefd4b3);
            float scale=RegionalPlotGeometry.scale(getWidth(),getHeight());
            if(scale==0)return;
            c.save();
            c.translate(RegionalPlotGeometry.left(getWidth(),scale),RegionalPlotGeometry.top(getHeight(),scale));
            c.scale(scale,scale);
            drawScenery(c);
            p.setTextAlign(Paint.Align.CENTER);p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);p.setTextSize(16);
            for(int i=0;i<RegionalPlotGeometry.COUNT;i++){
                float x=RegionalPlotGeometry.centerX(i),y=RegionalPlotGeometry.centerY(i);
                float a=RegionalPlotGeometry.HALF_WIDTH,b=RegionalPlotGeometry.HALF_HEIGHT;
                plot.reset();plot.moveTo(x,y-b);plot.lineTo(x+a,y);plot.lineTo(x,y+b);plot.lineTo(x-a,y);plot.close();
                p.setColor(i==selected?0xffb85d26:data.shops[i].level>0?0xff377e52:0xff526653);c.drawPath(plot,p);
                p.setColor(0xfffff8e1);c.drawText(Integer.toString(i+1),x,y+5,p);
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

