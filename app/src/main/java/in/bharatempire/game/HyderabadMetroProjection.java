package in.bharatempire.game;

/** Exact bogie-to-rail alignment in the QA map projection; independent of Android. */
final class HyderabadMetroProjection {
    static final int MAP_W=1200, MAP_H=514, CAR_W=548, CAR_H=320, ATLAS_H=3*CAR_H;
    static final double AX=99, AY=281;
    static final double BX=449, BY=191;
    private static final double DX=BX-AX, DY=BY-AY, SOURCE=Math.hypot(DX,DY);
    private static final double CS=DX/SOURCE, SS=DY/SOURCE;
    // Deepen the visible roof and side around the bogie line. The wheels,
    // coupler positions and edge-to-edge timing must stay exactly on the route.
    private static final double PROFILE=1.0; // The supplied atlas already contains the painted depth.
    private HyderabadMetroProjection(){}

    static void matrix(HyderabadMetroMotion.Car car,float[] out){
        double dx=car.frontX-car.rearX,dy=car.frontY-car.rearY;
        // Compose target rotation, longitudinal/perpendicular scale, source rotation.
        double a=(dx*CS+dy*PROFILE*SS)/SOURCE;
        double b=(dx*SS-dy*PROFILE*CS)/SOURCE;
        double c=(dy*CS-dx*PROFILE*SS)/SOURCE;
        double d=(dy*SS+dx*PROFILE*CS)/SOURCE;
        out[0]=(float)a;out[1]=(float)b;out[2]=(float)(car.rearX-a*AX-b*AY);
        out[3]=(float)c;out[4]=(float)d;out[5]=(float)(car.rearY-c*AX-d*AY);
        out[6]=0;out[7]=0;out[8]=1;
    }
}
