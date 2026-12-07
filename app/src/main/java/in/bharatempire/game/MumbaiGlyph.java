package in.bharatempire.game;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Original Mumbai interface icons. Painted silhouettes, cocoa edges and small enamel highlights. */
final class MumbaiGlyph extends Drawable {
    private static final int COCOA = 0xff573322, IVORY = 0xfffff3d0, CREAM = 0xffffe5ad;
    private static final int GOLD = 0xfff3b745, DARK_GOLD = 0xffa95322, HONEY = 0xffffda65;
    private static final int LEAF = 0xff66b844, FOREST = 0xff275f31, MINT = 0xffb5e993;
    private static final int TEAL = 0xff399e91, DARK_TEAL = 0xff195e5b, SKY = 0xffbce7db;
    private static final int BRICK = 0xffcf6240, OCHRE = 0xff853925, PEACH = 0xfff4a17e;
    private static final int STEEL = 0xff736a64, LIGHT_STEEL = 0xffb4a797;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final String name;
    private final int tint;
    private final boolean illustrated;
    private int opacity = 255;

    MumbaiGlyph(String name, int tint, boolean illustrated) {
        this.name = name; this.tint = tint; this.illustrated = illustrated;
        paint.setStrokeCap(Paint.Cap.ROUND); paint.setStrokeJoin(Paint.Join.ROUND);
    }

    static Drawable art(String name) {
        switch (name) {
            case "ic_hustles": return hero("briefcase");
            case "ic_earn": return hero("coin");
            case "ic_missions": return hero("mission");
            case "ic_shop": return hero("cart");
            case "ic_taxes": return hero("doc");
            case "ic_bank": return hero("bank");
            case "ic_luxury": return hero("gem");
            case "ic_licences": return hero("license");
            case "ic_gift": case "ic_starter": return hero("gift");
            case "ic_pass": return hero("pass");
            case "ic_income2x": return hero("bolt");
            case "ic_noads": return hero("noads");
            case "ic_tijori_s": return hero("safe");
            case "ic_tijori_m": return hero("safe_plus");
            case "ic_tijori_l": return hero("safe_gold");
            case "ic_skips": return hero("skip");
            case "ic_festival": return hero("festival");
            default: return null; // Do not replace portraits or decorative photos.
        }
    }
    private static Drawable hero(String key) { return new MumbaiGlyph(key, 0xff654637, true); }
    @Override public int getIntrinsicWidth() { return 24; }
    @Override public int getIntrinsicHeight() { return 24; }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    @Override public void setAlpha(int value) { opacity = value; invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    private void fill(int color) {
        paint.setStyle(Paint.Style.FILL); paint.setColor(color);
        paint.setAlpha(Math.round(Color.alpha(color)*opacity/255f));
    }
    private void stroke(int color, float width) {
        fill(color); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(width);
    }
    private void round(Canvas c,float l,float t,float r,float b,float radius,int color) {
        fill(color); c.drawRoundRect(l,t,r,b,radius,radius,paint);
    }
    private void orb(Canvas c,float x,float y,float radius,int color) {
        fill(color); c.drawCircle(x,y,radius,paint);
    }
    private void poly(Canvas c,int color,float... points) {
        path.rewind(); path.moveTo(points[0],points[1]);
        for (int i=2; i<points.length; i+=2) path.lineTo(points[i],points[i+1]);
        path.close(); fill(color); c.drawPath(path,paint);
    }
    private void line(Canvas c,int color,float width,float... points) {
        path.rewind(); path.moveTo(points[0],points[1]);
        for (int i=2; i<points.length; i+=2) path.lineTo(points[i],points[i+1]);
        stroke(color,width); c.drawPath(path,paint);
    }
    private void panel(Canvas c,float l,float t,float r,float b,int color) {
        round(c,l,t,r,b,2,COCOA); round(c,l+1.1f,t+1.1f,r-1.1f,b-1.35f,1.3f,color);
    }
    private void base(Canvas c,float l,float r) {
        fill(0x38694b31); c.drawOval(l,19.2f,r,22f,paint);
    }
    private void tick(Canvas c,int color,float x,float y,float size) {
        line(c,color,1.7f,x,y+size*.42f,x+size*.38f,y+size*.85f,x+size,y);
    }
    private void star(Canvas c,int color,float x,float y,float size) {
        poly(c,color,x,y-size,x+size*.19f,y-size*.24f,x+size*.95f,y-size*.22f,x+size*.38f,y+size*.25f,x+size*.59f,y+size*.96f,x,y+size*.53f,x-size*.59f,y+size*.96f,x-size*.38f,y+size*.25f,x-size*.95f,y-size*.22f,x-size*.19f,y-size*.24f);
    }

    @Override public void draw(Canvas c) {
        Rect b = getBounds(); float dim = Math.min(b.width(),b.height());
        if (dim <= 0) return;
        c.save();
        c.translate(b.exactCenterX()-dim*.5f,b.exactCenterY()-dim*.5f); c.scale(dim/24f,dim/24f);
        if (illustrated) {
            // The large artwork variant uses the same palette, with a subtle cream badge behind the object.
            orb(c,12.1f,12.4f,11f,0xffe9c484); orb(c,12,11.9f,10.6f,0xffffdfa4);
            orb(c,12,11.3f,9.95f,0xfffff0cd);
            c.translate(1.05f,1.05f); c.scale(.913f,.913f);
        }
        int control = tint == Color.WHITE ? Color.WHITE : COCOA;
        switch (name) {
            case "home":
                base(c,1.7f,22.1f); panel(c,4.75f,9.2f,19.4f,21f,IVORY);
                round(c,10,14,14.6f,20.15f,1,FOREST); round(c,11,15,13.8f,19.9f,.5f,TEAL);
                round(c,6.3f,13.7f,9.05f,17.2f,.5f,DARK_TEAL); round(c,15.5f,13.7f,17.95f,17.2f,.5f,DARK_TEAL);
                poly(c,COCOA,1.6f,10.4f,12,2.35f,22.4f,10.4f,20.9f,12.55f,12,5.8f,3.1f,12.55f);
                poly(c,BRICK,3,10.35f,12,3.45f,21,10.35f,20.55f,11.2f,12,4.75f,3.5f,11.2f);
                line(c,PEACH,.85f,5.2f,9.35f,11.95f,4.25f); break;
            case "briefcase":
                base(c,1.8f,22); panel(c,7.9f,3.4f,16.2f,9.9f,HONEY); panel(c,2.6f,7.1f,21.4f,20.5f,DARK_GOLD);
                round(c,3.75f,8.2f,20.25f,13.6f,1.2f,BRICK); line(c,PEACH,.88f,5,9.3f,18.8f,9.3f);
                panel(c,9.5f,11.25f,14.5f,16.15f,GOLD); break;
            case "chart": case "trend":
                panel(c,2.9f,3.3f,21.1f,20.8f,DARK_TEAL); round(c,4.35f,4.65f,19.65f,18.9f,1,SKY);
                line(c,0xff66a495,.63f,6.1f,15.9f,17.7f,15.9f);
                line(c,FOREST,2.2f,6.5f,15.8f,10.2f,10.7f,13.5f,12.85f,17.9f,7.3f);
                orb(c,17.9f,7.3f,1.48f,FOREST); orb(c,17.9f,7.3f,.78f,HONEY); break;
            case "crown": case "pass":
                base(c,2.8f,21.2f);
                poly(c,COCOA,2.1f,6.1f,7.6f,10.9f,12,3.5f,16.4f,10.9f,21.9f,6.1f,20.1f,19.4f,3.9f,19.4f);
                poly(c,GOLD,3.7f,8.65f,7.9f,12.9f,12,5.7f,16.1f,12.9f,20.3f,8.65f,18.95f,18.15f,5.05f,18.15f);
                line(c,HONEY,.95f,4.3f,9.4f,7.9f,13.7f,12,6.8f); line(c,DARK_GOLD,1.3f,6,17.15f,18,17.15f);
                poly(c,BRICK,12,9.5f,14.25f,13.15f,12,16.4f,9.75f,13.15f);
                if (name.equals("pass")) star(c,IVORY,12,12.9f,1.75f);
                break;
            case "mission": case "target": case "doc": case "license":
                base(c,4,20); panel(c,4.35f,4.2f,19.7f,21.2f,DARK_GOLD);
                round(c,6,5.8f,18.05f,19.4f,1.15f,IVORY); panel(c,8,2.15f,16,7.5f,GOLD);
                if (name.equals("license")) {
                    orb(c,13.7f,15.7f,3.15f,BRICK); star(c,IVORY,13.7f,15.5f,1.8f);
                    line(c,COCOA,1.1f,7.8f,9.15f,16.4f,9.15f); line(c,DARK_GOLD,1.1f,7.8f,11.45f,15,11.45f);
                } else {
                    if (name.equals("doc")) orb(c,8.55f,10.9f,1.1f,BRICK); else tick(c,FOREST,7.35f,9.35f,3.2f);
                    line(c,DARK_GOLD,1.1f,12.1f,10.65f,16.3f,10.65f);
                    tick(c,FOREST,7.35f,14.35f,3.2f); line(c,DARK_GOLD,1.1f,12.1f,15.7f,16.3f,15.7f);
                }
                break;
            case "cart": case "store":
                base(c,2,21.4f); panel(c,4.5f,7f,19.6f,20.75f,CREAM);
                round(c,10.6f,13.15f,16.9f,19.6f,.9f,DARK_TEAL); round(c,6.05f,13.15f,9.4f,17.75f,.7f,TEAL);
                poly(c,COCOA,2.3f,7.7f,5.15f,3.5f,18.9f,3.5f,21.75f,7.7f,21.75f,11.4f,2.3f,11.4f);
                for(int i=0;i<4;i++) {
                    float x=3.4f+i*4.3f;
                    poly(c,(i&1)==0?BRICK:IVORY,x,10.5f,x,8.1f,6+i*3.05f,4.7f,9+i*3.05f,4.7f,x+4.3f,8.1f,x+4.3f,10.5f);
                }
                if (name.equals("cart")) orb(c,16.05f,16.7f,.55f,HONEY);
                break;
            case "coin":
                base(c,4,20); orb(c,12,12.4f,9.4f,COCOA); orb(c,11.9f,11.8f,8.15f,DARK_GOLD);
                orb(c,11.9f,11.1f,7.1f,GOLD); orb(c,11.9f,11.1f,5.55f,HONEY);
                line(c,COCOA,1.2f,9.35f,7.4f,14.4f,7.4f);
                line(c,COCOA,1.2f,9.35f,9.75f,14.4f,9.75f);
                line(c,COCOA,1.2f,9.7f,7.45f,12.35f,7.85f,13.05f,9.5f,12.1f,11.6f,9.7f,12.2f,13.2f,15f); break;
            case "bank":
                base(c,1.8f,22.1f); panel(c,3.05f,17f,21f,21f,DARK_TEAL);
                for(int x=5;x<=17;x+=4) { round(c,x,9f,x+2.6f,18.2f,.45f,COCOA); round(c,x+.62f,10f,x+1.98f,17.65f,.35f,CREAM); }
                poly(c,COCOA,1.95f,10.4f,12,2.5f,22.05f,10.4f);
                poly(c,TEAL,5.4f,9.2f,12,4.2f,18.6f,9.2f); line(c,SKY,.78f,7.05f,8.45f,12,4.8f); break;
            case "bolt": case "skip":
                poly(c,COCOA,13.7f,1.7f,3.4f,14f,10.35f,14f,9.65f,22.1f,20.75f,9.3f,13.75f,9.3f,14.9f,2.25f);
                poly(c,GOLD,13.15f,4.1f,5.95f,12.85f,11.75f,12.85f,11.2f,19.25f,18.2f,10.55f,12.35f,10.55f);
                line(c,HONEY,1,12.3f,6.4f,8.05f,11.65f);
                if (name.equals("skip")) line(c,DARK_TEAL,1.75f,20.4f,13.8f,20.4f,19.6f);
                break;
            case "gift": case "festival":
                base(c,2.7f,21.4f); panel(c,4,9.1f,20f,20.8f,BRICK);
                panel(c,2.8f,6.7f,21.2f,11.8f,PEACH); round(c,10.35f,7.6f,13.65f,19.7f,.55f,HONEY);
                line(c,DARK_GOLD,1.6f,11.95f,7.62f,7f,5.95f,6.5f,3.45f,9.4f,3.9f,11.95f,7.62f,17.1f,5.9f,17.25f,3.55f,14.5f,4.1f,11.95f,7.62f);
                if(name.equals("festival")) star(c,IVORY,17.05f,15.8f,1.45f); break;
            case "wallet":
                base(c,2,22); panel(c,3,5.8f,21,19.8f,DARK_GOLD);
                line(c,PEACH,.87f,5.1f,8.15f,18.95f,8.15f);
                panel(c,13.3f,10.05f,22,15.8f,BRICK); orb(c,16.1f,12.95f,1.2f,HONEY); break;
            case "gem":
                base(c,4,20); poly(c,COCOA,1.8f,8.6f,6.3f,3.4f,17.7f,3.4f,22.2f,8.6f,12,21.1f);
                poly(c,TEAL,3.5f,8.6f,7,4.65f,17,4.65f,20.5f,8.6f,12,19.18f);
                poly(c,SKY,7,4.65f,12,4.65f,8.7f,8.6f,3.5f,8.6f);
                poly(c,MINT,8.7f,8.6f,12,4.65f,15.15f,8.6f,12,18.8f);
                line(c,DARK_TEAL,.8f,4.6f,8.55f,19.4f,8.55f); break;
            case "safe": case "safe_plus": case "safe_gold":
                base(c,2.8f,21); panel(c,3.1f,4.15f,21,20.2f,name.equals("safe_gold")?GOLD:TEAL);
                panel(c,5.75f,6.8f,17.35f,17.45f,name.equals("safe_gold")?DARK_GOLD:DARK_TEAL);
                orb(c,11.6f,12.3f,3.25f,IVORY); orb(c,11.6f,12.3f,2.1f,name.equals("safe_gold")?BRICK:TEAL);
                line(c,COCOA,.9f,10.05f,12.3f,13.15f,12.3f);
                if (name.equals("safe_plus")) line(c,COCOA,.9f,11.6f,10.75f,11.6f,13.85f);
                line(c,IVORY,1.1f,18.7f,9.35f,18.7f,14.15f); break;
            case "noads": case "play":
                orb(c,12,12,9.35f,COCOA); orb(c,12,11.7f,7.95f,name.equals("noads")?BRICK:LEAF);
                poly(c,IVORY,9.55f,7.65f,15.95f,11.7f,9.55f,15.75f);
                if(name.equals("noads")) line(c,COCOA,1.55f,6.85f,6.8f,17.15f,17.1f); break;
            case "clock":
                orb(c,12,12.15f,9.4f,COCOA); orb(c,12,11.7f,8.1f,TEAL); orb(c,12,11.7f,6.15f,IVORY);
                line(c,FOREST,1.5f,12,7.75f,12,12,15,13.75f); break;
            case "lock":
                round(c,7.1f,3f,16.9f,14.5f,4.65f,COCOA); round(c,8.55f,4.4f,15.45f,13.15f,3.45f,LIGHT_STEEL);
                round(c,9.65f,5.5f,14.35f,12.4f,2.3f,COCOA);
                panel(c,4.75f,9.5f,19.25f,20.35f,LIGHT_STEEL);
                orb(c,12,13.48f,1.45f,COCOA); round(c,11.43f,14.2f,12.57f,16.8f,.48f,COCOA); break;
            case "building":
                base(c,2.9f,21.5f); panel(c,10.4f,9.35f,20.35f,20.55f,BRICK);
                panel(c,4.2f,3f,14.65f,20.55f,IVORY); round(c,6.5f,5.4f,12.25f,6.8f,.42f,TEAL);
                round(c,6.5f,8.5f,12.25f,10f,.42f,TEAL); round(c,6.5f,11.65f,12.25f,13.15f,.42f,TEAL);
                round(c,8.1f,15.2f,11.2f,19.25f,.45f,FOREST); line(c,PEACH,.8f,16,12.5f,18.35f,12.5f); break;
            case "users":
                base(c,2,22); orb(c,16.5f,8.4f,3.9f,COCOA); orb(c,16.5f,8.15f,2.7f,CREAM);
                panel(c,10.05f,13.1f,21.45f,19.95f,TEAL);
                orb(c,8.1f,8.1f,4.35f,COCOA); orb(c,8.1f,7.85f,3.05f,CREAM);
                panel(c,2.35f,13.25f,14.55f,20.3f,BRICK); line(c,PEACH,.85f,5,15.2f,11.5f,15.2f); break;
            case "truck": case "car":
                panel(c,2.6f,7.6f,21.6f,17.95f,BRICK);
                round(c,4.35f,5.1f,14.1f,11.1f,1.25f,TEAL); round(c,5.45f,6f,12.9f,9.5f,.7f,SKY);
                round(c,15.05f,9.3f,19.95f,12.45f,.55f,HONEY);
                for(int x:new int[]{7,17}){orb(c,x,17.45f,2.65f,COCOA);orb(c,x,17.45f,1.36f,LIGHT_STEEL);} break;
            case "pin":
                poly(c,COCOA,5.4f,10.1f,18.6f,10.1f,16.8f,15.35f,12,22.1f,7.25f,15.35f);
                orb(c,12,9.35f,7.15f,COCOA); orb(c,12,9.1f,5.95f,BRICK);
                poly(c,BRICK,7.1f,11.2f,16.9f,11.2f,12,19.75f); orb(c,12,9.15f,2.8f,IVORY); break;
            case "trophy":
                line(c,DARK_GOLD,1.8f,8.5f,7.15f,3.8f,7.15f,4.75f,11.15f,8.25f,12.9f);
                line(c,DARK_GOLD,1.8f,15.5f,7.15f,20.2f,7.15f,19.25f,11.15f,15.75f,12.9f);
                panel(c,6.2f,4.65f,17.8f,14.65f,GOLD); round(c,11,13.95f,13,17.95f,.5f,DARK_GOLD);
                panel(c,6.3f,17f,17.7f,21.35f,DARK_TEAL); line(c,HONEY,.9f,8.4f,6.6f,15.6f,6.6f); break;
            case "star": star(c,COCOA,12,11.6f,9.7f); star(c,GOLD,12,11.35f,7.9f); star(c,HONEY,11.15f,10.6f,3.6f); break;
            case "sun":
                for(int i=0;i<8;i++) {
                    double a=i*Math.PI/4; float x=(float)Math.cos(a), y=(float)Math.sin(a);
                    line(c,DARK_GOLD,1.6f,12+7.4f*x,12+7.4f*y,12+9.5f*x,12+9.5f*y);
                }
                orb(c,12,12,6.25f,COCOA); orb(c,12,11.65f,5.15f,GOLD); orb(c,11.2f,10.65f,2.65f,HONEY); break;
            case "search":
                line(c,control,3.2f,14.8f,14.6f,20.5f,20.4f);
                orb(c,10.4f,10.4f,7.3f,control); orb(c,10.4f,10.4f,5.35f,SKY); orb(c,9.05f,8.6f,1.35f,IVORY); break;
            case "gear":
                for(int i=0;i<8;i++) {c.save();c.rotate(45*i,12,12);round(c,10,2.25f,14,8.4f,.7f,COCOA);c.restore();}
                orb(c,12,12,7.95f,COCOA); orb(c,12,11.7f,6.95f,TEAL); orb(c,12,12,3.6f,DARK_TEAL); orb(c,12,11.8f,2.65f,IVORY); break;
            case "chip":
                for(int k=7;k<=17;k+=5){
                    line(c,DARK_GOLD,1.2f,k,3,k,7);line(c,DARK_GOLD,1.2f,k,17,k,21);
                    line(c,DARK_GOLD,1.2f,3,k,7,k);line(c,DARK_GOLD,1.2f,17,k,21,k);
                }
                panel(c,5.65f,5.65f,18.35f,18.35f,TEAL); panel(c,8.38f,8.38f,15.62f,15.62f,SKY); break;
            case "factory":
                panel(c,14.1f,3.35f,18.55f,14.75f,BRICK);
                poly(c,COCOA,2.7f,21f,2.7f,8.4f,8.6f,11.85f,8.6f,8.4f,14.25f,11.85f,20.65f,11.85f,20.65f,21);
                poly(c,CREAM,3.95f,19.75f,3.95f,10.57f,9.8f,14.15f,9.8f,10.57f,14.1f,13.15f,19.4f,13.15f,19.4f,19.75f);
                for(int x=6;x<=16;x+=5)round(c,x,15.5f,x+2.4f,17.85f,.35f,TEAL); break;
            case "pill":
                c.save();c.rotate(-38,12,12);
                panel(c,3.2f,7.8f,20.8f,16.2f,IVORY); round(c,4.32f,8.95f,12,15f,1.2f,BRICK); c.restore(); break;
            case "fork":
                line(c,control,2.2f,7.3f,5.8f,7.3f,19.4f);
                line(c,control,1.65f,4.85f,4.35f,4.85f,9.3f,7.3f,11f,9.75f,9.3f,9.75f,4.35f);
                poly(c,control,15.2f,4.2f,18.15f,3.7f,18.15f,19.75f,15.35f,19.75f,15.35f,13.25f,12.95f,13.25f,13.35f,8.75f);
                line(c,GOLD,.8f,16.8f,6.2f,16.8f,12f); break;
            case "crane":
                line(c,COCOA,2.55f,6.6f,20.3f,6.6f,4.2f,20.15f,4.2f); line(c,COCOA,2.35f,3.6f,20.3f,10.4f,20.3f);
                line(c,COCOA,1.25f,17f,4.65f,17f,13.45f); panel(c,14.1f,11.55f,20,17.65f,GOLD); break;
            case "check":
                orb(c,12,12,8.7f,FOREST); orb(c,12,11.55f,7.45f,LEAF); tick(c,IVORY,7.35f,9.1f,9.2f); break;
            case "chevron": line(c,control,2.8f,8.1f,5.9f,14.8f,12f,8.1f,18.1f); break;
            case "back": line(c,control,2.8f,15.4f,5.55f,8.1f,12,15.4f,18.45f); break;
            case "arrowup":
                line(c,control,2.6f,12,19.4f,12,5.4f); line(c,control,2.6f,6.45f,10.95f,12,5.4f,17.55f,10.95f);
                break;
            case "arrowdown":
                line(c,control,2.6f,12,4.6f,12,18.6f); line(c,control,2.6f,6.45f,13.05f,12,18.6f,17.55f,13.05f);
                break;
            case "map_expand": case "map_collapse":
                for(int i=0;i<4;i++){
                    c.save(); c.rotate(90*i,12,12);
                    if(name.equals("map_expand")) line(c,control,2.15f,4.7f,9,4.7f,4.7f,9,4.7f);
                    else line(c,control,2.15f,4.7f,9,9,9,9,4.7f);
                    c.restore();
                }
                break;
            default: // The owning control still exposes text; use a deliberate information medal rather than an empty circle.
                orb(c,12,12,8.45f,COCOA);orb(c,12,11.6f,7f,TEAL);orb(c,12,8.2f,1.13f,IVORY);line(c,IVORY,2.15f,12,11.8f,12,15.8f);
        }
        c.restore();
    }
}
