package in.bharatempire.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.VideoView;

/** Optional six-second local movie; never owns navigation or the player save. */
final class FirstRunIntro {
    private static final int BACKDROP=0xff134542;
    static final String SEEN_KEY="mumbaiIntroSeen";
    static final String SKIP_TAG="mumbaiIntroSkip";
    static final long SAFETY_TIMEOUT_MS=8000;
    private final MainActivity a;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable timeout=this::close;
    private FrameLayout layer;
    private VideoView video;
    private int previousAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_AUTO;

    FirstRunIntro(MainActivity activity){a=activity;}

    static boolean shouldShow(boolean enabled,boolean seen,boolean established,
                              boolean reducedMotion,boolean touchExploration){
        return enabled&&!seen&&!established&&!reducedMotion&&!touchExploration;
    }

    void show(){
        SharedPreferences prefs=a.playerPrefs();
        AccessibilityManager am=(AccessibilityManager)a.getSystemService(Context.ACCESSIBILITY_SERVICE);
        if(layer!=null||a.root==null||a.isFinishing()||!shouldShow(MainActivity.introOn,
            prefs.getBoolean(SEEN_KEY,false),a.named(),a.reducedMotion(),
            am!=null&&am.isTouchExplorationEnabled()))return;
        // Consume before playing so Home/interruption, a load error or Back never
        // traps a newcomer in a replay loop. A new game keeps this app-level flag.
        prefs.edit().putBoolean(SEEN_KEY,true).apply();
        CoverFrame overlay=new CoverFrame(a);
        overlay.setBackgroundColor(BACKDROP);
        overlay.setClickable(true);
        layer=overlay;
        previousAccessibility=a.root.getImportantForAccessibility();
        a.root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        video=new VideoView(a);
        video.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if(Build.VERSION.SDK_INT>=26)video.setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE);
        overlay.movie=video;
        overlay.addView(video,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
        TextView skip=a.pillButton(skipLabel(prefs.getString("revamp_display_language","en")),
                a.PANEL2,a.WHITE,this::close);
        skip.setTag(SKIP_TAG);
        skip.setContentDescription(skip.getText());
        skip.setMinHeight(a.dp(48));
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
        pos.setMarginEnd(a.dp(14));pos.topMargin=a.dp(16);
        overlay.addView(skip,pos);
        overlay.setOnApplyWindowInsetsListener((v,insets)->{
            // Insets protect the Skip control only. The movie goes behind them.
            int side=v.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL
                    ?insets.getSystemWindowInsetLeft():insets.getSystemWindowInsetRight();
            int end=a.dp(14)+side,top=a.dp(16)+insets.getSystemWindowInsetTop();
            if(pos.getMarginEnd()!=end||pos.topMargin!=top){
                pos.setMarginEnd(end);pos.topMargin=top;skip.setLayoutParams(pos);
            }
            return insets;
        });
        a.addContentView(overlay,new ViewGroup.LayoutParams(-1,-1));
        overlay.requestApplyInsets();
        skip.requestFocus();
        video.setOnPreparedListener(player->{
            if(layer!=overlay)return;
            overlay.sourceSize(player.getVideoWidth(),player.getVideoHeight());
            AudioManager audio=(AudioManager)a.getSystemService(Context.AUDIO_SERVICE);
            boolean audible=prefs.getBoolean("sound",true)
                    &&(audio==null||audio.getRingerMode()==AudioManager.RINGER_MODE_NORMAL);
            float volume=audible?.8f:0f;
            player.setVolume(volume,volume);
            player.setLooping(false);
        });
        video.setOnErrorListener((mp,what,extra)->{close();return true;});
        video.setOnCompletionListener(mp->close());
        handler.postDelayed(timeout,SAFETY_TIMEOUT_MS);
        try{
            video.setVideoURI(Uri.parse("android.resource://"+a.getPackageName()+"/"+R.raw.gully_intro));
            video.start();
        }catch(RuntimeException unavailable){close();}
    }

    boolean close(){
        FrameLayout current=layer;
        if(current==null)return false;
        layer=null;
        handler.removeCallbacks(timeout);
        VideoView old=video;video=null;
        if(old!=null){
            old.setOnPreparedListener(null);
            old.setOnCompletionListener(null);
            old.setOnErrorListener(null);
            try{old.stopPlayback();}catch(RuntimeException alreadyClosed){/* Resume the game. */}
        }
        if(current.getParent() instanceof ViewGroup)((ViewGroup)current.getParent()).removeView(current);
        if(a.root!=null)a.root.setImportantForAccessibility(previousAccessibility);
        return true;
    }

    /** Center-crop without stretching. This uses the exact existing local motion artwork. */
    static int[] coverSize(int width,int height,int sourceWidth,int sourceHeight){
        if(width<=0||height<=0||sourceWidth<=0||sourceHeight<=0)return new int[]{width,height};
        if((long)width*sourceHeight>=(long)height*sourceWidth)
            return new int[]{width,(int)(((long)width*sourceHeight+sourceWidth-1)/sourceWidth)};
        return new int[]{(int)(((long)height*sourceWidth+sourceHeight-1)/sourceHeight),height};
    }

    private static final class CoverFrame extends FrameLayout {
        VideoView movie;
        int sourceWidth=720,sourceHeight=1280;
        CoverFrame(Context c){super(c);setClipChildren(true);}
        void sourceSize(int w,int h){
            if(w<=0||h<=0||(w==sourceWidth&&h==sourceHeight))return;
            sourceWidth=w;sourceHeight=h;requestLayout();
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            super.onMeasure(widthSpec,heightSpec);
            if(movie==null)return;
            int[] cover=coverSize(getMeasuredWidth(),getMeasuredHeight(),sourceWidth,sourceHeight);
            movie.measure(MeasureSpec.makeMeasureSpec(cover[0],MeasureSpec.EXACTLY),
                          MeasureSpec.makeMeasureSpec(cover[1],MeasureSpec.EXACTLY));
        }
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            super.onLayout(changed,l,t,r,b);
            if(movie==null)return;
            int x=(r-l-movie.getMeasuredWidth())/2,y=(b-t-movie.getMeasuredHeight())/2;
            movie.layout(x,y,x+movie.getMeasuredWidth(),y+movie.getMeasuredHeight());
        }
    }

    static String skipLabel(String lang){
        if("te".equals(lang))return "దాటవేయి";
        if("hi".equals(lang))return "छोड़ें";
        if("hinglish".equals(lang)||"hing".equals(lang))return "Skip";
        return "Skip";
    }
}
