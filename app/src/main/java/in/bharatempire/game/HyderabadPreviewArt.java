package in.bharatempire.game;

/** QA preview bindings; only the Hyderabad board requests these optional sprites. */
final class HyderabadPreviewArt {
    static final String STAGE_ONE_CHAI="hyderabad/irani_chai_stage_one.png";
    private HyderabadPreviewArt(){}
    static boolean usesChaiCandidate(int plot,int stage){return plot==0&&stage==1;}
    static boolean stageOneSize(int width,int height){return width==340&&height==323;}
    static final class Prop {
        final String path;
        final int bitmapW,bitmapH,l,t,r,b,ax,ay;
        final float x,y,width,shadowW,shadowH;
        Prop(String path,int bitmapW,int bitmapH,int l,int t,int r,int b,int ax,int ay,
             float x,float y,float width,float shadowW,float shadowH){
            this.path=path;this.bitmapW=bitmapW;this.bitmapH=bitmapH;
            this.l=l;this.t=t;this.r=r;this.b=b;this.ax=ax;this.ay=ay;
            this.x=x;this.y=y;this.width=width;this.shadowW=shadowW;this.shadowH=shadowH;
        }
        boolean accepts(int actualW,int actualH){return bitmapW==actualW&&bitmapH==actualH;}
        float scale(){return width/(r-l);}
        float left(){return x+(l-ax)*scale();}
        float top(){return y+(t-ay)*scale();}
        float right(){return x+(r-ax)*scale();}
        float bottom(){return y+(b-ay)*scale();}
    }
    static final Prop[] PROPS={
        new Prop("hyderabad/streetscape/old_city_lantern.webp",220,524,12,12,208,512,83,511,366,250,8,3.8f,1.35f),
        new Prop("hyderabad/streetscape/teal_timber_bench.webp",415,412,12,12,403,400,262,399,385,253,14,6f,1.65f),
        new Prop("hyderabad/streetscape/bougainvillea_planter.webp",452,477,12,12,440,465,230,464,405,256,12,4.3f,1.5f),
    };
}
