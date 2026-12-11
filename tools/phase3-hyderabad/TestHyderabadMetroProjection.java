package in.bharatempire.game;
final class TestHyderabadMetroProjection {
    public static void main(String[] args) {
        float[] values=new float[9];
        double worst=0;
        int states=0,spans=0,checks=0;
        HyderabadMetroMotion.Car car=new HyderabadMetroMotion.Car();
        for(int t=0;t<4800;t++){
            boolean left=false,top=false;
            for(int i=0;i<HyderabadMetroMotion.CARS;i++){
                if(!HyderabadMetroMotion.at(t/120.0,i,car))continue;
                HyderabadMetroProjection.matrix(car,values);
                worst=Math.max(worst,error(values,HyderabadMetroProjection.AX,HyderabadMetroProjection.AY,car.rearX,car.rearY));
                worst=Math.max(worst,error(values,HyderabadMetroProjection.BX,HyderabadMetroProjection.BY,car.frontX,car.frontY));
                if(!(values[0]*values[4]-values[1]*values[3]>0))throw new AssertionError("Mirrored transform");
                if(worst>.0002)throw new AssertionError("Wheel no longer on rail: "+worst);
                left|=car.rearX<0&&car.frontX>=0;
                top|=car.rearY>=0&&car.frontY<0;
                checks+=3;
                states++;
            }
            if(left&&top)spans++;
        }
        if(spans==0)throw new AssertionError("No edge-to-edge span");
        System.out.println("matrix checks="+(checks+1)+"; active cars="+states+"; both edges="+spans+"; maximum rail error="+worst);
    }
    private static double error(float[] a,double x,double y,double expectX,double expectY){
        return Math.hypot(a[0]*x+a[1]*y+a[2]-expectX,a[3]*x+a[4]*y+a[5]-expectY);
    }
}
