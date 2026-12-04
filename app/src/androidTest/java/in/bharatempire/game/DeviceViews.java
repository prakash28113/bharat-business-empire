package in.bharatempire.game;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
final class DeviceViews{
 static View find(View v,String prefix){if(v instanceof TextView&&((TextView)v).getText().toString().startsWith(prefix))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View r=find(g.getChildAt(i),prefix);if(r!=null)return r;}}return null;}
 static View findContains(View v,String part){if(v instanceof TextView&&((TextView)v).getText().toString().contains(part))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View r=findContains(g.getChildAt(i),part);if(r!=null)return r;}}return null;}
}
