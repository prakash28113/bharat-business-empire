package in.bharatempire.game;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;

/** Original Mumbai UI materials. Colors here are display only; don't use as business state. */
final class IvoryEnamel {
    private IvoryEnamel() {}
    enum Role { PRIMARY, SECONDARY, WARNING, DESTRUCTIVE, UNAVAILABLE }

    static final int COCOA=0xff432a1b, COCOA_SOFT=0xff6c5140;
    static final int IVORY=0xfffffbef, IVORY_EDGE=0xffe5c99b;
    static int dp(Context c,float n){return Math.max(1, Math.round(c.getResources().getDisplayMetrics().density*n));}

    private static GradientDrawable rounded(Context c,int top,int bottom,int stroke,float radius) {
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});
        d.setCornerRadius(dp(c,radius));
        if(stroke!=0)d.setStroke(dp(c,1),stroke);
        return d;
    }
    static Drawable sheet(Context c,boolean dark) {
        GradientDrawable rim=rounded(c,dark?0xff524034:0xfff7dfaf,dark?0xff382920:0xffc7925b,
            dark?0xff8e6952:0xffaa713c,26);
        GradientDrawable face=rounded(c,dark?0xff38302a:IVORY,dark?0xff282522:0xfffff2db,
            dark?0xff604638:0xfffffcf4,24);
        return layer(rim,face,dp(c,2),dp(c,2),dp(c,2),dp(c,5));
    }
    static Drawable inset(Context c,boolean dark) {
        return dark?rounded(c,0xff282421,0xff312a24,0xff574236,15):
            rounded(c,0xfff5e4ca,0xfffff4e3,0xffe2c39a,15);
    }
    private static LayerDrawable layer(Drawable base,Drawable face,int l,int t,int r,int b){
        LayerDrawable d=new LayerDrawable(new Drawable[]{base,face});
        d.setPaddingMode(LayerDrawable.PADDING_MODE_STACK);
        d.setLayerInset(1,l,t,r,b);
        return d;
    }

    static ColorStateList label(Role role, boolean dark){
        int active;
        switch(role) {
            case PRIMARY: active=0xff163a13; break;
            case DESTRUCTIVE: active=0xff4e1710;break;
            case WARNING: active=0xff4a2911;break;
            case UNAVAILABLE: active=dark?0xffd1bca7:0xff665549;break;
            default: active=dark?0xffffefd8:COCOA;
        }
        return new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},
            new int[]{dark?0xffd1bca7:0xff665549,active});
    }
    static final class ButtonFace extends StateListDrawable {
        final Role role;
        ButtonFace(Role role){this.role=role;}
    }
    static Drawable button(Context c,Role role,boolean dark) {
        ButtonFace states=new ButtonFace(role);
        states.addState(new int[]{-android.R.attr.state_enabled},buttonState(c,Role.UNAVAILABLE,dark,false,false));
        states.addState(new int[]{android.R.attr.state_pressed},buttonState(c,role,dark,true,false));
        states.addState(new int[]{android.R.attr.state_focused},buttonState(c,role,dark,false,true));
        states.addState(new int[]{},buttonState(c,role,dark,false,false));
        return states;
    }
    private static Drawable buttonState(Context c,Role role,boolean dark,boolean down,boolean focus) {
        int top,bottom,shade,line;
        switch(role) {
            case PRIMARY:
                top=down?0xffa6df59:0xffc7f782; bottom=down?0xff71b93a:0xff84ce48; shade=0xff376e25;line=0xff57952e;break;
            case WARNING:
                top=down?0xffffce76:0xffffe5a6; bottom=0xffeeb158;shade=0xff95602c;line=0xffb87a36;break;
            case DESTRUCTIVE:
                top=down?0xffffa497:0xffffc3a8; bottom=0xffed9580;shade=0xff963e31;line=0xffa8503d;break;
            case UNAVAILABLE:
                top=dark?0xff51443a:0xfff1e6d8;bottom=dark?0xff44382f:0xffe2d4c3;shade=dark?0xff332923:0xffc8b7a6;line=dark?0xff6c5445:0xffc0a78d;break;
            default:
                top=dark?0xff554332:0xfffffcf1;bottom=dark?0xff46372a:0xfff4e3c8;shade=dark?0xff362a22:0xffcba97d;line=dark?0xff80665a:0xffd6b68e;
        }
        GradientDrawable rim=rounded(c,shade,shade,focus?0xff724a12:shade,16);
        // A brighter top, darker base and changing lip communicate press state without geometry jumps.
        GradientDrawable face=rounded(c,top,bottom,focus?0xff785016:line,15);
        if(focus)face.setStroke(dp(c,2),0xff785016);
        return layer(rim,face,dp(c,1),down?dp(c,3):0,dp(c,1),dp(c,down?1:4));
    }
}
