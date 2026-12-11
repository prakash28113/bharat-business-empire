package in.bharatempire.game;
final class TestHyderabadMetroProjection {
    public static void main(String[] args) {
        final var lead=new HyderabadMetroMotion.Car();
        final var next=new HyderabadMetroMotion.Car();
        final float[] m=new float[9];
        if(HyderabadMetroMotion.CARS!=3)throw new AssertionError("not three cars");
        int checks=1, both=0, left=0, top=0;
        double worst=0;
        for(int i=0;i<2880;i++){
            double t=i/240.0; int previous=-1; boolean leftEdge=false,topEdge=false;
            for(int car=0;car<3;car++){
                if(!HyderabadMetroMotion.at(t,car,lead))continue;
                if(previous>=0&&car!=previous+1)throw new AssertionError("second detached group");
                previous=car;
                HyderabadMetroProjection.matrix(lead,m);
                if(m[0]*m[4]-m[1]*m[3]<=0)throw new AssertionError("mirrored");
                double a=err(m,HyderabadMetroProjection.AX,HyderabadMetroProjection.AY,lead.rearX,lead.rearY);
                double b=err(m,HyderabadMetroProjection.BX,HyderabadMetroProjection.BY,lead.frontX,lead.frontY);
                worst=Math.max(worst,Math.max(a,b));
                if(worst>.0002)throw new AssertionError("anchor error "+worst);
                leftEdge|=lead.rearX<0&&lead.frontX>=0;
                topEdge|=lead.rearY>=0&&lead.frontY<0;
                if(car<2&&HyderabadMetroMotion.at(t,car+1,next)){
                    if(Math.hypot(lead.frontX-next.rearX,lead.frontY-next.rearY)>.0001)
                        throw new AssertionError("coupler separated");
                    checks++;
                }
                if(args.length==1&&i%4==0){
                    System.out.print(i+","+car+","+lead.rearX+","+lead.rearY+","+lead.frontX+","+lead.frontY);
                    for(int k=0;k<6;k++)System.out.print(","+m[k]);
                    System.out.println();
                }
                checks+=4;
            }
            if(leftEdge)left++; if(topEdge)top++; if(leftEdge&&topEdge)both++;
        }
        if(left==0||top==0||both>0)throw new AssertionError("short train must cross each edge separately");
        if(HyderabadMetroMotion.at(-1,0,lead)||HyderabadMetroMotion.at(Double.NaN,0,lead)||HyderabadMetroMotion.at(0,3,lead))throw new AssertionError("invalid input");
        System.err.println("checks="+(checks+6)+"; left frames="+left+"; top frames="+top+"; greatest anchor error="+worst);
    }
    private static double err(float[] a,double x,double y,double expectX,double expectY){
        return Math.hypot(a[0]*x+a[1]*y+a[2]-expectX,a[3]*x+a[4]*y+a[5]-expectY);
    }
}
