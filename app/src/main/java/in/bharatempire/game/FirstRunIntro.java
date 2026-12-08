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
        FrameLayout overlay=new FrameLayout(a);
        overlay.setBackgroundColor(BACKDROP);
        overlay.setClickable(true);
        overlay.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                         insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        layer=overlay;
        previousAccessibility=a.root.getImportantForAccessibility();
        a.root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        video=new VideoView(a);
        video.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if(Build.VERSION.SDK_INT>=26)video.setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE);
        overlay.addView(video,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
        TextView skip=a.pillButton(skipLabel(prefs.getString("revamp_display_language","en")),
                a.PANEL2,a.WHITE,this::close);
        skip.setTag(SKIP_TAG);
        skip.setContentDescription(skip.getText());
        skip.setMinHeight(a.dp(48));
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
        pos.setMarginEnd(a.dp(14));pos.topMargin=a.dp(16);
        overlay.addView(skip,pos);
        a.addContentView(overlay,new ViewGroup.LayoutParams(-1,-1));
        overlay.requestApplyInsets();
        skip.requestFocus();
        video.setOnPreparedListener(player->{
            if(video==null)return;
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

    static String skipLabel(String lang){
        if("te".equals(lang))return "దాటవేయి";
        if("hi".equals(lang))return "छोड़ें";
        if("hinglish".equals(lang)||"hing".equals(lang))return "Skip";
        return "Skip";
    }
}
