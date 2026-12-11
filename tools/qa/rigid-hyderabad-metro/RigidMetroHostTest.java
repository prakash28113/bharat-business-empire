package in.bharatempire.game;
final class RigidMetroHostTest {
  public static void main(String[] a) {
    final var car=new HyderabadMetroMotion.Car(); final var next=new HyderabadMetroMotion.Car();
    float[] m=new float[9], p=new float[2], q=new float[2];
    double min=47,maxHalf=0,maxArt=0,maxGap=0,maxJointLeg=0,maxScaleError=0,maxAngleErr=0;
    int left=0,top=0,both=0,curved=0,straight=0,maxAngleFrame=-1,joints=0,poses=0;
    for(int f=0;f<715;f++){
      double t=f/60.;
      boolean lx=false,ty=false;
      for(int i=0;i<3;i++){
        if(!HyderabadMetroMotion.at(t,i,car))continue; poses++;
        HyderabadMetroProjection.matrix(car,m);
        double x0=m[0]*99+m[1]*281+m[2], y0=m[3]*99+m[4]*281+m[5];
        double x1=m[0]*449+m[1]*191+m[2], y1=m[3]*449+m[4]*191+m[5];
        double old=Math.hypot(car.frontX-car.rearX,car.frontY-car.rearY);
        min=Math.min(old,min);
        maxHalf=Math.max(maxHalf,Math.max(Math.hypot(x0-car.rearX,y0-car.rearY),Math.hypot(x1-car.frontX,y1-car.frontY)));
        maxScaleError=Math.max(maxScaleError,Math.abs(Math.hypot(x1-x0,y1-y0)-47));
        maxAngleErr=Math.max(maxAngleErr,Math.abs(Math.atan2(y1-y0,x1-x0)-car.angleRadians()));
        if(Math.hypot((x0+x1)/2-car.x(),(y0+y1)/2-car.y())>.0002)throw new AssertionError("shifted center");
        if(m[0]*m[4]-m[1]*m[3]<=0)throw new AssertionError("mirrored");
        lx|=x0<0&&x1>=0; ty|=y0>=0&&y1<0;
        if(i==2)continue;
        if(!HyderabadMetroMotion.at(t,i+1,next))continue;
        if(Math.hypot(car.frontX-next.rearX,car.frontY-next.rearY)>.0001)throw new AssertionError("moved track joint");
        double da=Math.abs(car.angleRadians()-next.angleRadians());
        if(da>maxArt){maxArt=da;maxAngleFrame=f;}
        if(da>Math.toRadians(8))curved++; if(da<Math.toRadians(2))straight++;
        HyderabadMetroProjection.socket(car,true,4,p);HyderabadMetroProjection.socket(next,false,4,q);
        maxGap=Math.max(maxGap,Math.hypot(p[0]-q[0],p[1]-q[1]));
        double dx=Math.cos(car.angleRadians())+Math.cos(next.angleRadians());
        double dy=Math.sin(car.angleRadians())+Math.sin(next.angleRadians());
        double d=Math.hypot(dx,dy),hx=car.frontX+4*dy/d,hy=car.frontY-4*dx/d;
        maxJointLeg=Math.max(maxJointLeg,Math.max(Math.hypot(p[0]-hx,p[1]-hy),Math.hypot(q[0]-hx,q[1]-hy)));
        joints++;
      }
      if(lx)left++;if(ty)top++;if(lx&&ty)both++;
    }
    if(maxScaleError>.0002||maxAngleErr>.00001||maxHalf>2||maxGap>6||maxJointLeg>3||left==0||top==0||both>0||curved==0||straight==0)
      throw new AssertionError(String.format("limits scale=%f angle=%f half=%f gap=%f leg=%f edges=%d/%d/%d",maxScaleError,maxAngleErr,maxHalf,maxGap,maxJointLeg,left,top,both));
    System.out.printf(java.util.Locale.ROOT,"PASS frames=715 poses=%d joints=%d curvedPairs=%d straightPairs=%d leftCrossings=%d topCrossings=%d simultaneous=%d oldMinBody=%.4f fixedBody=47 maxEndDelta=%.4f maxScaleError=%.7f maxAngleErrorDeg=%.7f maxHingeDeg=%.3f worstFrame=%d maxSocketGap=%.4f maxHingeLeg=%.4f%n",poses,joints,curved,straight,left,top,both,min,maxHalf,maxScaleError,Math.toDegrees(maxAngleErr),Math.toDegrees(maxArt),maxAngleFrame,maxGap,maxJointLeg);
  }
}
