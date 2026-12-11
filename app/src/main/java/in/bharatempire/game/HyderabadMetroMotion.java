package in.bharatempire.game;

/**
 * QA-only animation model for the 1200 by 514 projection of the Cyber Towers map.
 * Call with monotonic elapsed animation time, not wall-clock time. No game state,
 * touch handling, allocations per frame, or writes to business or economy data.
 */
final class HyderabadMetroMotion {
    static final int CARS=3;
    static final double PITCH=47, HALF_SUPPORT=PITCH/2, SPEED=50;
    static final double VIEW_W=1200, VIEW_H=514;
    // Centers measured between the two painted rails on the runtime map.
    // These points use map pixels: x-major on the straight, y-major on the curve.
    private static final double[] WAY={
        -59,210.5, 0,180, 30,165, 60,149, 100,128, 140,106.5, 180,85.5, 200,74.5,
        221.5,60, 240,44, 253.5,27, 259.5,12, 260,0, 260,-54
    };
    // Near rail / top of foreground parapet, traced on the 1200x514 painted map.
    // Occlusion is separate from the route, so painted wheels sit inside the deck.
    static final float[] FRONT_EDGE={
        0,185, 30,170, 60,154, 100,133, 140,111, 180,90, 200,79,
        227,60, 246,44, 260,27, 265,12, 266,0
    };
    private static final double[] PATH=smooth(smooth(WAY));
    private static final double[] LENGTH=cumulative(PATH);
    static final double TOTAL=LENGTH[LENGTH.length-1];
    private static final double ENTRY=edge(false)+HALF_SUPPORT+11;
    private static final double EXIT=edge(true)-HALF_SUPPORT-(CARS-1)*PITCH-10;
    static final double PERIOD=(ENTRY-EXIT)/SPEED;

    private static double edge(boolean left){
        int axis=left?0:1;
        int stride=PATH.length/2;
        for(int i=1;i<stride;i++){
            double a=PATH[2*(i-1)+axis],b=PATH[2*i+axis];
            if((left&&a<=0&&b>0)||(!left&&a>=0&&b<0))
                return lerp(LENGTH[i-1],LENGTH[i],-a/(b-a));
        }
        throw new IllegalStateException("Metro path must cross both map edges");
    }

    static final class Car {
        boolean active;
        double rearX,rearY,frontX,frontY,distance;
        double x(){return (rearX+frontX)/2;}
        double y(){return (rearY+frontY)/2;}
        double angleRadians(){return Math.atan2(frontY-rearY,frontX-rearX);}
    }
    private HyderabadMetroMotion(){}

    /** Returns false and marks output inactive for off-track and invalid cars. */
    static boolean at(double seconds,int index,Car out){
        if(out==null)return false;
        out.active=false;
        if(!(seconds>=0) || !Double.isFinite(seconds) || index<0 || index>=CARS)return false;
        double s=ENTRY-((seconds+2.0)%PERIOD)*SPEED+index*PITCH;
        if(s<HALF_SUPPORT || s>TOTAL-HALF_SUPPORT)return false;
        out.distance=s;
        support(s-HALF_SUPPORT,out,false);
        support(s+HALF_SUPPORT,out,true);
        out.active=true;
        return true;
    }
    private static void support(double s,Car c,boolean front) {
        // Binary search produces the same samples as the art QA preview.
        int lo=0, hi=LENGTH.length-1;
        while (hi-lo>1) {
            int m=(lo+hi)>>>1;
            if(LENGTH[m]<=s)lo=m;else hi=m;
        }
        double t=(s-LENGTH[lo])/(LENGTH[hi]-LENGTH[lo]);
        double x=lerp(PATH[lo*2],PATH[hi*2],t);
        double y=lerp(PATH[lo*2+1],PATH[hi*2+1],t);
        if(front){c.frontX=x;c.frontY=y;}
        else{c.rearX=x;c.rearY=y;}
    }
    private static double lerp(double a,double b,double t){ return a+(b-a)*t; }
    private static double[] cumulative(double[] p) {
        double[] result=new double[p.length/2];
        for(int i=1;i<result.length;i++)result[i]=result[i-1]
            +Math.hypot(p[2*i]-p[2*i-2],p[2*i+1]-p[2*i-1]);
        return result;
    }
    private static double[] smooth(double[] p) {
        double[] q=new double[p.length*2];int j=0;
        q[j++]=p[0];q[j++]=p[1];
        for(int i=0;i<p.length-2;i+=2)for(double t:new double[]{.25,.75}){
            q[j++]=lerp(p[i],p[i+2],t);q[j++]=lerp(p[i+1],p[i+3],t);
        }
        q[j++]=p[p.length-2];q[j]=p[p.length-1];
        return q;
    }
}
