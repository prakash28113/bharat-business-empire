package in.bharatempire.game;

/** Shared coordinates for regional plot art, overlays and touch zones. */
final class RegionalPlotGeometry {
    static final int COUNT=17, WIDTH=450, HEIGHT=265;
    static final float HALF_WIDTH=40f, HALF_HEIGHT=20f;
    // Reserved foreground scenery area, separated from every playable footprint.
    static final float SCENERY_LEFT=116, SCENERY_TOP=196, SCENERY_RIGHT=438, SCENERY_BOTTOM=257;
    private RegionalPlotGeometry(){}
    static float centerX(int i){return 56+(i%4)*98+(i/4%2)*19;}
    static float centerY(int i){return 37+(i/4)*44;}
    static boolean valid(float size){return Float.isFinite(size)&&size>0;}
    static float scale(float w,float h){return valid(w)&&valid(h)?Math.min(w/WIDTH,h/HEIGHT):0;}
    static float left(float w,float s){return (w-WIDTH*s)*.5f;}
    static float top(float h,float s){return (h-HEIGHT*s)*.5f;}
    static int hit(float x,float y,float w,float h){
        float s=scale(w,h);
        if(s==0||!Float.isFinite(x)||!Float.isFinite(y))return -1;
        float mapX=(x-left(w,s))/s,mapY=(y-top(h,s))/s;
        for(int i=0;i<COUNT;i++){
            if(Math.abs(mapX-centerX(i))/HALF_WIDTH+Math.abs(mapY-centerY(i))/HALF_HEIGHT<=1.00001f)return i;
        }
        return -1;
    }
}
