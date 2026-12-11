package in.bharatempire.game;

/** Safe painted-stage placement for all 17 Cyber map businesses. */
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
        new Fit(0,1,336,302,"hyderabad/cyber_chai_1.webp",177.89550749f,223.15050163f,0f,0f,0.1220238095f),
        new Fit(0,5,336,306,"hyderabad/cyber_chai_5.webp",161.58446602f,226.66611207f,0f,0f,0.1785714286f),
        new Fit(0,10,294,232,"hyderabad/cyber_chai_10.webp",143.23076923f,166.06228129f,0f,0f,0.2500000000f),
        new Fit(2,1,360,369,"hyderabad/cyber_kirana_1.webp",176.40718563f,271.44784574f,0f,0f,0.1218227795f),
        new Fit(2,5,360,357,"hyderabad/cyber_kirana_5.webp",180.63943162f,260.23584108f,0f,0f,0.1641945867f),
        new Fit(2,10,360,305,"hyderabad/cyber_kirana_10.webp",179.70099668f,207.39233460f,0f,0f,0.2084048861f),
        new Fit(1,1,360,399,"hyderabad/cyber_vegetable_1.webp",178.15384615f,286.63249628f,0f,0f,0.1018108652f),
        new Fit(1,5,360,401,"hyderabad/cyber_vegetable_5.webp",177.52380952f,283.20104310f,0f,0f,0.1299781182f),
        new Fit(1,10,360,314,"hyderabad/cyber_vegetable_10.webp",180.31386225f,202.62554733f,0f,0f,0.1710154170f),
        new Fit(3,1,360,319,"hyderabad/cyber_restaurant_1.webp",179.83531565f,208.74607463f,0f,0f,0.1158241492f),
        new Fit(3,5,360,347,"hyderabad/cyber_restaurant_5.webp",178.93220339f,226.41540525f,0f,0f,0.1487202124f),
        new Fit(3,10,360,291,"hyderabad/cyber_restaurant_10.webp",180.00000000f,177.69438505f,0f,0f,0.1926050039f),
        new Fit(4,1,560,592,"hyderabad/cyber_clothing_1.webp",263f,462f,0f,0f,.2857142857f),
        new Fit(4,5,560,592,"hyderabad/cyber_clothing_5.webp",240.5f,462f,0f,0f,.2857142857f),
        new Fit(4,10,336,346,"hyderabad/cyber_clothing_10.webp",157.38827258f,249.60272479f,0f,0f,0.2321428571f),
        new Fit(5,1,560,592,"hyderabad/cyber_salon_1.webp",268f,462f,0f,0f,.2857142857f),
        new Fit(5,5,560,592,"hyderabad/cyber_salon_5.webp",237.5f,462f,0f,0f,.2857142857f),
        new Fit(5,10,336,412,"hyderabad/cyber_salon_10.webp",158.53687316f,322.99615119f,0f,0f,0.2083333333f),
        new Fit(6,1,560,592,"hyderabad/cyber_gym_1.webp",266f,462f,0f,0f,.2857142857f),
        new Fit(6,5,560,592,"hyderabad/cyber_gym_5.webp",223.5f,462f,0f,0f,.2857142857f),
        new Fit(6,10,336,387,"hyderabad/cyber_gym_10.webp",158.44816054f,283.69139535f,0f,0f,0.2500000000f),
        new Fit(7,1,560,592,"hyderabad/cyber_pharmacy_1.webp",266.0f,462f,0f,0f,.2857142857f),
        new Fit(7,5,560,592,"hyderabad/cyber_pharmacy_5.webp",240.5f,462f,0f,0f,.2857142857f),
        new Fit(7,10,560,592,"hyderabad/cyber_pharmacy_10.webp",246.0f,462f,0f,0f,.2857142857f),
        new Fit(8,1,560,592,"hyderabad/cyber_hotel_1.webp",261.5f,462f,0f,0f,.2857142857f),
        new Fit(8,5,560,592,"hyderabad/cyber_hotel_5.webp",229.5f,462f,0f,0f,.2857142857f),
        new Fit(8,10,560,592,"hyderabad/cyber_hotel_10.webp",238.5f,462f,0f,0f,.2857142857f),
        new Fit(9,1,336,388,"hyderabad/cyber_cinema_1.webp",157.10625000f,303.12082087f,0f,0f,0.1250000000f),
        new Fit(9,5,336,303,"hyderabad/cyber_cinema_5.webp",159.03279743f,219.52130916f,0f,0f,0.1636904762f),
        new Fit(9,10,336,240,"hyderabad/cyber_cinema_10.webp",141.04512535f,166.08770371f,0f,0f,0.2023809524f),
        new Fit(10,1,560,592,"hyderabad/cyber_mall_1.webp",247.0f,462f,0f,0f,.2857142857f),
        new Fit(10,5,560,592,"hyderabad/cyber_mall_5.webp",226.5f,462f,0f,0f,.2857142857f),
        new Fit(10,10,560,592,"hyderabad/cyber_mall_10.webp",241.0f,462f,0f,0f,.2857142857f),
        new Fit(11,1,336,276,"hyderabad/cyber_hospital_1.webp",175.18127925f,190.57788606f,0f,0f,0.1458333333f),
        new Fit(11,5,336,269,"hyderabad/cyber_hospital_5.webp",171.69846564f,208.67798464f,0f,0f,0.2172619048f),
        new Fit(11,10,336,250,"hyderabad/cyber_hospital_10.webp",166.34808260f,188.83339032f,0f,0f,0.2916666667f),
        new Fit(12,1,560,592,"hyderabad/cyber_factory_1.webp",276.5f,462f,0f,0f,.2857142857f),
        new Fit(12,5,560,592,"hyderabad/cyber_factory_5.webp",274.0f,462f,0f,0f,.2857142857f),
        new Fit(12,10,560,592,"hyderabad/cyber_factory_10.webp",262.5f,462f,0f,0f,.2857142857f),
        new Fit(13,1,560,592,"hyderabad/cyber_itoffice_1.webp",250.5f,462f,0f,0f,.2857142857f),
        new Fit(13,5,560,592,"hyderabad/cyber_itoffice_5.webp",237.0f,462f,0f,0f,.2857142857f),
        new Fit(13,10,560,592,"hyderabad/cyber_itoffice_10.webp",225.5f,462f,0f,0f,.2857142857f),
        new Fit(14,1,560,592,"hyderabad/cyber_bank_1.webp",237.5f,462f,0f,0f,.2857142857f),
        new Fit(14,5,560,592,"hyderabad/cyber_bank_5.webp",210.5f,462f,0f,0f,.2857142857f),
        new Fit(14,10,560,592,"hyderabad/cyber_bank_10.webp",198.5f,462f,0f,0f,.2857142857f),
        new Fit(15,1,560,592,"hyderabad/cyber_lab_1.webp",239.0f,462f,0f,0f,.2857142857f),
        new Fit(15,5,560,592,"hyderabad/cyber_lab_5.webp",230.5f,462f,0f,0f,.2857142857f),
        new Fit(15,10,560,592,"hyderabad/cyber_lab_10.webp",243.0f,462f,0f,0f,.2857142857f),
        new Fit(16,1,560,592,"hyderabad/cyber_ev_1.webp",292.5f,462f,0f,0f,.2857142857f),
        new Fit(16,5,560,592,"hyderabad/cyber_ev_5.webp",261.0f,462f,0f,0f,.2857142857f),
        new Fit(16,10,560,592,"hyderabad/cyber_ev_10.webp",250.5f,462f,0f,0f,.2857142857f)
    };
    private static final int[] DRAW_SHOPS=drawOrder();
    private HyderabadCyberBuildings(){}
    static int count(){return FITS.length;}
    static Fit fit(int index){return FITS[index];}
    static int drawShopCount(){return DRAW_SHOPS.length;}
    static int drawShop(int i){return DRAW_SHOPS[i];}
    static int fitIndex(int shop,int level){
        if(level<1||level>10)return -1;
        int best=-1;
        for(int i=0;i<FITS.length;i++){
            Fit f=FITS[i];
            if(f.shop==shop&&f.stage<=level&&(best<0||f.stage>FITS[best].stage))best=i;
        }
        return best;
    }
    private static int[] drawOrder(){
        boolean[] seen=new boolean[HyderabadCyberPlots.COUNT];
        int n=0;
        for(Fit f:FITS)if(!seen[f.shop]){seen[f.shop]=true;n++;}
        int[] rows=new int[n];int filled=0;
        for(int shop=0;shop<seen.length;shop++){
            if(!seen[shop])continue;
            int i=filled++;
            while(i>0&&depth(rows[i-1])>depth(shop)){rows[i]=rows[i-1];i--;}
            rows[i]=shop;
        }
        return rows;
    }
    private static float depth(int shop){
        Fit ground=FITS[fitIndex(shop,1)];
        return HyderabadCyberPlots.anchorY(shop)+ground.offsetY;
    }
}
