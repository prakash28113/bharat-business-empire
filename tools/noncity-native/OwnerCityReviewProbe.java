package in.bharatempire.game;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.TextView;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicReference;
import static in.bharatempire.game.CityTravelState.City.*;

public final class OwnerCityReviewProbe extends Instrumentation {
    private MainActivity a;
    private int checks;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    interface Step{void run() throws Exception;}
    private void ui(Step step) throws Throwable {
        AtomicReference<Throwable> problem=new AtomicReference<>();
        runOnMainSync(()->{try{step.run();}catch(Throwable t){problem.set(t);}});
        if(problem.get()!=null)throw problem.get();
        waitForIdleSync();
    }
    private void ok(boolean x,String message){if(!x)throw new AssertionError(message);checks++;}
    private View find(View v,String label,boolean description){
        CharSequence value=description?v.getContentDescription():(v instanceof TextView?((TextView)v).getText():null);
        if(value!=null&&value.toString().startsWith(label))return v;
        if(v instanceof ViewGroup){
            ViewGroup p=(ViewGroup)v;
            for(int i=0;i<p.getChildCount();i++){View child=find(p.getChildAt(i),label,description);if(child!=null)return child;}
        }
        return null;
    }
    private void click(String label){
        View v=find(a.content,label,false);
        ok(v!=null&&v.performClick(),"visible "+label);
    }
    private void fullVisible(View view,String label){
        Rect visible=new Rect();
        ok(view!=null&&view.getGlobalVisibleRect(visible)&&visible.width()==view.getWidth()&&visible.height()==view.getHeight(),label);
    }
    private void frameCoversMap(){
        View frame=(View)a.cityView.getParent();
        ok(a.cityView.getTop()==0&&a.cityView.getBottom()==frame.getHeight(),"continuous city art to both vertical edges");
        ok(a.cityView.getLeft()==0&&a.cityView.getRight()==frame.getWidth(),"continuous city art to both horizontal edges");
    }
    private void poke(View target,View dispatchRoot){
        ok(target!=null&&target.getWidth()>0&&target.getHeight()>0,"touch target measured");
        int[] bas=new int[2], pos=new int[2]; dispatchRoot.getLocationOnScreen(bas);target.getLocationOnScreen(pos);
        long time=SystemClock.uptimeMillis();
        float x=pos[0]-bas[0]+target.getWidth()/2f,y=pos[1]-bas[1]+target.getHeight()/2f;
        MotionEvent down=MotionEvent.obtain(time,time,MotionEvent.ACTION_DOWN,x,y,0);
        MotionEvent up=MotionEvent.obtain(time,time+16,MotionEvent.ACTION_UP,x,y,0);
        try{ok(dispatchRoot.dispatchTouchEvent(down)&&dispatchRoot.dispatchTouchEvent(up),"map dispatch handles control without hitting a plot");}
        finally {down.recycle();up.recycle();}
    }
    private void capture(View view,String filename) throws Exception{
        Bitmap b=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(b));
        try(java.io.OutputStream out=getTargetContext().openFileOutput(filename,0)){ok(b.compress(Bitmap.CompressFormat.PNG,100,out),"native "+filename);}
        b.recycle();
    }
    private void artEdgeColors(){
        View frame=(View)a.cityView.getParent();
        Bitmap b=Bitmap.createBitmap(frame.getWidth(),frame.getHeight(),Bitmap.Config.ARGB_8888);
        frame.draw(new Canvas(b));
        for(int y:new int[]{a.dp(4),frame.getHeight()-a.dp(5)}){
            HashSet<Integer> palette=new HashSet<>();
            for(int x=frame.getWidth()/5;x<frame.getWidth()*3/5;x+=3)palette.add(b.getPixel(x,y));
            ok(palette.size()>12,"no flat cream band at edge y="+y+" ("+palette.size()+" colors)");
        }
        b.recycle();
    }
    @Override public void onStart(){
        Bundle out=new Bundle();
        try{
            Context c=getTargetContext();
            ok(c.getPackageName().equals("in.gullytycoon.game.qa.ownerreview23")&&BuildConfig.OWNER_HYDERABAD_REVIEW_BUILD&&CityTravelPreview.CONNECTED&&Store.FAKE&&!CloudSave.available(),"private QA package with simulated Play");
            ok(c.checkSelfPermission(android.Manifest.permission.INTERNET)!=android.content.pm.PackageManager.PERMISSION_GRANTED,"no Internet permission");
            ok(!new java.io.File(c.getFilesDir(),"empire_v2.save").exists(),"fresh test profile");
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Map Review QA").putInt("tutStep",0).putInt("nbhSeen",10).commit();
            MainActivity.introOn=false; CityView.animations=false;
            a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{a.running=false;a.showTab(0);});
            ui(()->{
                ok(a.preKirana()&&a.owned[0]==0,"fresh Mumbai start");
                frameCoversMap();artEdgeColors();
                fullVisible(find(a.content,"Build Chai Stall for",true),"Chai starter action is fully visible without scrolling");
                fullVisible(a.fullBtn,"expand action fully visible above navigation");
                ok(a.fullBtn.getWidth()>=a.dp(48)&&a.fullBtn.getHeight()>=a.dp(48),"expand has at least 48dp target");
                capture(a.getWindow().getDecorView(),"mumbai-home-native.png");
                poke(a.fullBtn,(View)a.cityView.getParent());
            });
            ui(()->{
                ok(a.fullMapLayer!=null&&a.owned[0]==0,"expand opens map without building a shop");
                frameCoversMap();
                fullVisible(a.fullBtn,"fullscreen exit remains visible");
                poke(a.fullBtn,(View)a.cityView.getParent());
            });
            ui(()->{
                ok(a.fullMapLayer==null&&a.owned[0]==0,"same control returns without taking plot action");
                View frame=(View)a.cityView.getParent();
                poke(find(frame,"Mumbai. Open cities",true),frame);
            });
            ui(()->{
                ok(a.empireView==18,"Mumbai city chip reaches preview");
                ok(find(a.content,"Visit Hyderabad",false)==null,"normal Prestige gate still respected before sample");
                ok(find(a.content,"Bengaluru",false)==null&&find(a.content,"Delhi",false)==null,"only requested cities appear");
                click("Unlock Hyderabad preview");
                ok(find(a.content,"Unlock Hyderabad preview",false)==null,"fixture is a one-time QA action");
                click("Visit Hyderabad");
                click("Open Hyderabad district");
            });
            ui(()->{
                View board=find(a.content,"Hyderabad district. 17 business plots.",true);
                ok(board!=null&&board.getWidth()>0&&board.getHeight()>0,"painted Hyderabad district laid out");
                ok(find(a.content,"Chai",false)!=null,"Hyderabad business board is playable");
                CityTravelFileStore.Snapshot state=new CityTravelFileStore(c.getFilesDir(),true).snapshot();
                ok(state!=null&&state.state.active==HYDERABAD,"Hyderabad saved as current isolated preview city");
                capture(board,"hyderabad-home-native.png");
            });
            out.putString("stream","\nGULLY_PLAYTEST_FIXES passed "+checks+" checks\n");finish(Activity.RESULT_OK,out);
        }catch(Throwable t){out.putString("stream","\n"+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,out);}
    }
}
