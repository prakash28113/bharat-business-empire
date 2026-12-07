package in.bharatempire.game;

/** Separate district slot-to-anchor mapping. Reads measured geometry, not the original city's occupancy. */
final class MumbaiDistrictLayout {
    static final int WIDTH=3024, HEIGHT=1296;
    static final float SIZE=.44f;
    static float x(int slot){return CityPlacement.PLACE[0][0][slot][0]/CityPlacement.MAP_W*WIDTH;}
    static float y(int slot){return CityPlacement.PLACE[0][0][slot][1]/CityPlacement.MAP_H*HEIGHT;}
    static int hit(float px,float py){
        for(int slot=0;slot<MumbaiDistrict.SIZE;slot++){
            float[] a=CityView.PAD_QUADS[slot];
            boolean in=true;
            for(int k=0;k<4;k++){
                int n=(k+1)%4;
                float x=a[2*k]*WIDTH,y=a[2*k+1]*HEIGHT,dx=a[2*n]*WIDTH-x,dy=a[2*n+1]*HEIGHT-y;
                if(dx*(py-y)-dy*(px-x)>0){in=false;break;}
            }
            if(in)return slot;
        }
        return -1;
    }
}
