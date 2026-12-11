package in.bharatempire.game;

/** Safe painted-stage placement for two verified businesses on the Cyber map. */
final class HyderabadCyberBuildings {
    static final class Fit {
        final int shop,stage,width,height;
        final String path;
        final float pivotX,pivotY,offsetX,offsetY,scale;
        Fit(int shop,int stage,int width,int height,String path,float pivotX,float pivotY,float offsetX,float offsetY,float scale){
            this.shop=shop;this.stage=stage;this.width=width;this.height=height;this.path=path;
            this.pivotX=pivotX;this.pivotY=pivotY;this.offsetX=offsetX;this.offsetY=offsetY;this.scale=scale;
        }
        float left(){return HyderabadCyberPlots.anchorX(shop)+offsetX-pivotX*scale;}
        float top(){return HyderabadCyberPlots.anchorY(shop)+offsetY-pivotY*scale;}
        float right(){return left()+width*scale;}
        float bottom(){return top()+height*scale;}
        boolean accepts(int w,int h){return width==w&&height==h;}
    }
    private static final Fit[] FITS={
        new Fit(0,1,416,475,"hyderabad/cyber_chai_1.webp",208f,360f,9f,9f,0.2685714286f),
        new Fit(0,5,416,475,"hyderabad/cyber_chai_5.webp",208f,360f,9f,9f,0.2485714286f),
        new Fit(0,10,416,475,"hyderabad/cyber_chai_10.webp",208f,360f,9f,9f,0.2142857143f),
        new Fit(2,1,340,323,"hyderabad/cyber_kirana_1.webp",169.064f,250.75f,0f,0f,0.3500000000f),
        new Fit(2,5,520,620,"hyderabad/cyber_kirana_5.webp",260f,500f,0f,0f,.2857142857f),
        new Fit(2,10,520,620,"hyderabad/cyber_kirana_10.webp",260f,500f,0f,0f,.2857142857f),
        new Fit(1,1,520,620,"hyderabad/cyber_vegetable_1.webp",254f,500f,0f,0f,.2857142857f),
        new Fit(1,5,520,620,"hyderabad/cyber_vegetable_5.webp",219.5f,500f,0f,0f,.2857142857f),
        new Fit(1,10,520,620,"hyderabad/cyber_vegetable_10.webp",239f,500f,0f,0f,.2857142857f)
    };
    private HyderabadCyberBuildings(){}
    static int count(){return FITS.length;}
    static Fit fit(int index){return FITS[index];}
    static int fitIndex(int shop,int level){
        if(level<1||level>10)return -1;
        if(shop==0)return level==10?2:level>=5?1:0;
        if(shop==2)return level==10?5:level>=5?4:3;
        if(shop==1)return level==10?8:level>=5?7:6;
        return -1;
    }
}
