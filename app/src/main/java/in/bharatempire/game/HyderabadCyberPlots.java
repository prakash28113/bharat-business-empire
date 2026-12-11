package in.bharatempire.game;

/** Cyber map touch polygons. Lot 01 through 17 preserve the existing shop and save slot IDs. */
final class HyderabadCyberPlots {
    static final int COUNT=17;
    private static final String[] SHOP_IDS={
        "hyderabad:chai-stall",
        "hyderabad:vegetable-shop",
        "hyderabad:kirana-store",
        "hyderabad:restaurant",
        "hyderabad:clothing-store",
        "hyderabad:salon",
        "hyderabad:gym",
        "hyderabad:pharmacy",
        "hyderabad:hotel",
        "hyderabad:cinema",
        "hyderabad:shopping-mall",
        "hyderabad:hospital",
        "hyderabad:factory",
        "hyderabad:it-company",
        "hyderabad:bank",
        "hyderabad:pharma-lab",
        "hyderabad:ev-manufacturing"
    };
    private static final float[] POLYGONS={
        149.00004f,139.99998f,210.99996f,173.00001f,150.99996f,206.99998f,95.00004f,177.00001f,
        375.99996f,142.00000f,441.99996f,173.00001f,366.00000f,213.00001f,303.00000f,177.00001f,
        599.00004f,153.00002f,680.00004f,193.00001f,612.00000f,229.00000f,537.99996f,192.00002f,
        729.00000f,99.99998f,795.00000f,133.00002f,720.99996f,169.00001f,654.00000f,131.99998f,
        948.00000f,109.00002f,1017.00000f,143.99998f,945.00000f,182.00000f,878.00004f,147.99998f,
        255.99996f,202.00000f,315.00000f,230.99998f,257.00004f,273.00000f,192.99996f,241.99999f,
        843.00000f,163.99998f,906.99996f,201.00001f,834.00000f,241.00000f,773.00004f,205.00001f,
        153.99996f,259.00003f,204.99996f,285.00000f,126.00000f,324.99999f,84.00000f,300.99999f,
        363.00000f,271.00002f,429.00000f,307.00002f,360.99996f,348.99999f,300.00000f,311.00002f,
        746.00004f,245.99999f,804.00000f,272.00001f,716.00004f,315.00002f,677.00004f,289.99998f,
        948.00000f,237.00000f,1028.00004f,273.00000f,953.00004f,316.00000f,899.00004f,280.00001f,
        224.00004f,340.99999f,320.00004f,376.99998f,231.00000f,426.00001f,146.00004f,383.00001f,
        495.00000f,341.99997f,567.00000f,372.99998f,477.99996f,424.99997f,414.99996f,395.00000f,
        849.99996f,300.00001f,918.00000f,336.00000f,834.00000f,378.00002f,762.00000f,341.99997f,
        1083.99996f,311.00002f,1155.00000f,341.99997f,1073.00004f,386.00002f,1014.99996f,346.00003f,
        945.00000f,366.00002f,1052.00004f,415.00000f,947.00004f,462.00001f,878.00004f,422.00001f,
        602.00004f,388.99998f,704.00004f,437.00002f,597.99996f,495.99998f,518.00004f,451.00000f
    };
    private static final float[] ANCHORS={
        150.04776f,175.10181f,
        371.34744f,175.03319f,
        605.75268f,192.47712f,
        725.23128f,132.50519f,
        946.47828f,146.02940f,
        256.48272f,236.27614f,
        838.43616f,203.04671f,
        139.28304f,293.68983f,
        362.02368f,309.07678f,
        730.14444f,282.46772f,
        950.54448f,277.20303f,
        227.22816f,380.19902f,
        486.25704f,384.68649f,
        842.01588f,338.92245f,
        1079.13540f,344.16756f,
        946.10964f,419.25998f,
        599.91276f,444.83452f
    };
    private HyderabadCyberPlots(){}
    static boolean slotMatches(int shop,String shopId,String plotId) {
        if(shop<0||shop>=COUNT||!SHOP_IDS[shop].equals(shopId))return false;
        int ordinal=shop+1;
        return ("hyderabad:plot:"+(ordinal<10?"0":"")+ordinal).equals(plotId);
    }
    static float x(int plot,int vertex){return POLYGONS[plot*8+vertex*2];}
    static float y(int plot,int vertex){return POLYGONS[plot*8+vertex*2+1];}
    static float anchorX(int plot){return ANCHORS[plot*2];}
    static float anchorY(int plot){return ANCHORS[plot*2+1];}
    static int hit(float x,float y,float width,float height) {
        if(!Float.isFinite(x)||!Float.isFinite(y)||!Float.isFinite(width)||!Float.isFinite(height)
           ||width<=0||height<=0||x<0||y<0||x>width||y>height)return -1;
        float u=x/width*HyderabadMetroProjection.MAP_W,v=y/height*HyderabadMetroProjection.MAP_H;
        for(int plot=0;plot<COUNT;plot++){
            boolean positive=false,negative=false;
            for(int i=0;i<4;i++){
                int j=(i+1)%4;
                float ax=x(plot,i),ay=y(plot,i);
                float cross=(x(plot,j)-ax)*(v-ay)-(y(plot,j)-ay)*(u-ax);
                positive|=cross>.001f;negative|=cross<-.001f;
            }
            if(!(positive&&negative))return plot;
        }
        return -1;
    }
    /** Touch begins and ends on the same plot; scrolling, cancel, or another finger disarms it. */
    static final class Tap {
        private int shop=-1;
        private float x,y;
        boolean down(int at,float x,float y){
            shop=at;this.x=x;this.y=y;return shop>=0;
        }
        void move(int at,float u,float v,float slop){
            float dx=u-x,dy=v-y;
            if(shop!=at||dx*dx+dy*dy>slop*slop)cancel();
        }
        int up(int at,float u,float v,float slop){
            move(at,u,v,slop);
            int result=shop;cancel();return result;
        }
        void cancel(){shop=-1;}
    }
}
