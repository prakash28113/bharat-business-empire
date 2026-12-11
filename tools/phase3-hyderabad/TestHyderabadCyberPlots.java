package in.bharatempire.game;

final class TestHyderabadCyberPlots {
    private static int count;
    private static void check(boolean ok,String what){
        count++;
        if(!ok)throw new AssertionError(what);
    }
    static int hit(float x,float y,int width,int height){
        return HyderabadCyberPlots.hit(x*width/1200,y*height/514,width,height);
    }
    static void test(int width,int height){
        int n=HyderabadCyberPlots.COUNT;
        for(int i=0;i<n;i++){
            float x=HyderabadCyberPlots.anchorX(i),y=HyderabadCyberPlots.anchorY(i);
            check(hit(x,y,width,height)==i,"building ground anchor "+i+" at "+width);
            for(int v=0;v<4;v++){
                float dx=HyderabadCyberPlots.x(i,v),dy=HyderabadCyberPlots.y(i,v);
                for(float t:new float[]{.03f,.4f,.7f,.97f}){
                    check(hit(x+(dx-x)*t,y+(dy-y)*t,width,height)==i,"inside sector "+i);
                }
            }
        }
        for(int t=0;t<1800;t++){
            HyderabadMetroMotion.Car car=RAIL_CAR;
            if(!HyderabadMetroMotion.at(t/120.0,0,car))continue;
            check(hit((float)car.x(),(float)car.y(),width,height)<0,"metro outside touch regions at "+t);
        }
        check(hit(-1,-1,width,height)<0,"outside viewport");
        check(hit(0,0,width,height)<0,"top left corner");
        check(hit(1200,514,width,height)<0,"bottom right corner");
        check(HyderabadCyberPlots.hit(1,1,0,height)<0,"zero width");
        check(HyderabadCyberPlots.hit(Float.NaN,2,width,height)<0,"NaN touch");
    }
    static final HyderabadMetroMotion.Car RAIL_CAR=new HyderabadMetroMotion.Car();
    public static void main(String[] args){
        RegionalCatalogue.Spec[] real=RegionalCatalogue.forCity(CityTravelState.City.HYDERABAD);
        for(int i=0;i<real.length;i++){
            check(HyderabadCyberPlots.slotMatches(i,real[i].id,real[i].plot),"existing save slot "+i);
            check(!HyderabadCyberPlots.slotMatches(i,real[(i+1)%real.length].id,real[i].plot),"mismatched shop "+i);
            check(!HyderabadCyberPlots.slotMatches(i,real[i].id,real[(i+1)%real.length].plot),"mismatched plot "+i);
            for(int j=i+1;j<real.length;j++)check(separate(i,j)||separate(j,i),"overlap "+i+"/"+j);
        }
        for(int width:new int[]{240,320,360,414,600,900,1440})test(width,Math.round(width*514f/1200f));
        HyderabadCyberPlots.Tap t=new HyderabadCyberPlots.Tap();
        check(t.down(2,10,12)&&t.up(2,12,12,8)==2,"ordinary tap");
        check(t.down(4,10,12)&&t.up(5,12,12,8)==-1,"crossed plot");
        check(t.down(5,10,12)&&t.up(5,99,99,8)==-1,"drag");
        check(t.down(5,10,12),"starts multi-touch fixture");
        t.cancel();check(t.up(5,10,12,8)==-1,"cancel");
        check(!t.down(-1,0,0)&&t.up(5,10,12,8)==-1,"scenery does not open shop");
        check(t.down(5,10,12),"starts move-out fixture");
        t.move(-1,10,15,8);check(t.up(5,10,12,8)==-1,"move out cannot rearm");
        System.out.println(count+" host checks passed: 17 mapped plots, seven widths, metro clearance and gestures.");
    }
    static boolean separate(int a,int b){
        for(int e=0;e<4;e++){
            int next=(e+1)%4;
            float nx=HyderabadCyberPlots.y(a,next)-HyderabadCyberPlots.y(a,e);
            float ny=HyderabadCyberPlots.x(a,e)-HyderabadCyberPlots.x(a,next);
            float lo=Float.POSITIVE_INFINITY,hi=Float.NEGATIVE_INFINITY,lo2=lo,hi2=hi;
            for(int v=0;v<4;v++){
                float p=HyderabadCyberPlots.x(a,v)*nx+HyderabadCyberPlots.y(a,v)*ny;
                float q=HyderabadCyberPlots.x(b,v)*nx+HyderabadCyberPlots.y(b,v)*ny;
                lo=Math.min(lo,p);hi=Math.max(hi,p);lo2=Math.min(lo2,q);hi2=Math.max(hi2,q);
            }
            if(hi<lo2||hi2<lo)return true;
        }
        return false;
    }
}
