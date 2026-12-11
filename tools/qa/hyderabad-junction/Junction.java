import java.util.Locale;

/** Standalone state slice. Coordinates match Hyderabad's 1200x514 native QA map. */
public final class Junction {
  static final double CYCLE=16.0, END=119.0, STOP_D=41, RELEASE=6.5, START=0.8;
  static final double CRUISE=16, DECEL=9, ACCEL=10;
  record P(double x,double y) {
    P plus(P p){return new P(x+p.x,y+p.y);}
    P times(double k){return new P(x*k,y*k);}
    P minus(P p){return plus(p.times(-1));}
    double len(){return Math.hypot(x,y);}
    P unit(){return times(1/len());}
    P lerp(P p,double f){return plus(p.minus(this).times(f));}
  }
  // North-east approach, near-side lane, through the bottom-left junction.
  static final P ORIGIN=new P(277,426), HEAD=new P(-1,0.562).unit();
  // Stationary constable is stationed on the west sidewalk not in moving traffic.
  static final P CONSTABLE=new P(194,461);
  static final P A0=new P(169,473), A1=new P(176,469), A2=new P(181,466);
  static final P B0=new P(192,458), B1=new P(188,459), B2=new P(187,463);
  enum Gesture { RELAXED, HOLD_PALM, WAVE_THROUGH }
  enum Mode { WALK, TALK, LOOK_IN, EXIT }
  record Ped(P pos, P face, Mode mode, int frame) {}
  record Vehicle(P pos, double d, double speed, double opacity) {}
  record Scene(Gesture gesture, Vehicle vehicle, Ped a, Ped b) {}
  static double phase(double x) {return ((x%CYCLE)+CYCLE)%CYCLE;}
  static double brakeTime(){return CRUISE/DECEL;}
  static double brakeD(){return CRUISE*CRUISE/(2*DECEL);}
  static double brakeAt(){return START+(STOP_D-brakeD())/CRUISE;}
  static double stoppedAt(){return brakeAt()+brakeTime();}
  static Gesture gesture(double t,double releaseTime){
    return t>=1 && t<releaseTime ? Gesture.HOLD_PALM
      : t>=releaseTime && t<releaseTime+1.25 ? Gesture.WAVE_THROUGH : Gesture.RELAXED;
  }
  static Vehicle vehicle(double t,double releaseTime) {
    if(releaseTime<stoppedAt())throw new IllegalArgumentException("release before configured braking window");
    double d=0,v=0;
    if(t>=START && t<brakeAt()){ d=(t-START)*CRUISE; v=CRUISE; }
    else if(t>=brakeAt() && t<stoppedAt()){
      double dt=t-brakeAt();
      d=STOP_D-brakeD()+CRUISE*dt-.5*DECEL*dt*dt; v=CRUISE-DECEL*dt;
    } else if(t>=stoppedAt() && t<releaseTime){d=STOP_D;}
    else if(t>=releaseTime){
      double dt=t-releaseTime, ta=CRUISE/ACCEL, ramp=Math.min(dt,ta);
      d=STOP_D+.5*ACCEL*ramp*ramp+CRUISE*Math.max(0,dt-ta);
      v=ACCEL*ramp;
    }
    if(d>=END){d=END;v=0;}
    double opacity=Math.max(0,Math.min(1,Math.min(d/5,(END-d)/5)));
    return new Vehicle(ORIGIN.plus(HEAD.times(d)),d,v,opacity);
  }
  static Ped person(double t,P p0,P p1,P p2,P peer) {
    if(t<3){
      P p=t<1.5?p0.lerp(p1,t/1.5):p1.lerp(p2,(t-1.5)/1.5);
      return new Ped(p,(t<1.5?p1.minus(p0):p2.minus(p1)).unit(),Mode.WALK,(int)(t*8)%4);
    }
    if(t<5.5) return new Ped(p2,peer.minus(p2).unit(),Mode.TALK,0);
    if(t<8) return new Ped(p2,new P(143,481).minus(p2).unit(),Mode.LOOK_IN,0);
    if(t<11){
      double e=t-8;
      P p=e<1.5?p2.lerp(p1,e/1.5):p1.lerp(p0,(e-1.5)/1.5);
      return new Ped(p,(e<1.5?p1.minus(p2):p0.minus(p1)).unit(),Mode.WALK,(int)(e*8)%4);
    }
    return new Ped(p0,new P(143,481).minus(p0).unit(),Mode.EXIT,0);
  }
  static Scene at(double time) {
    double t=phase(time);
    return new Scene(gesture(t,RELEASE),vehicle(t,RELEASE),person(t,A0,A1,A2,B2),person(t,B0,B1,B2,A2));
  }
  public static void main(String[] args) {
    // When the same junction signal stays in its hold state for another 1.5 seconds,
    // the car must remain at exactly the same stop line, then leave when released.
    if(gesture(7.5,8.0)!=Gesture.HOLD_PALM || vehicle(7.5,8.0).speed!=0 ||
       vehicle(7.5,8.0).d!=STOP_D || gesture(8.15,8.0)!=Gesture.WAVE_THROUGH ||
       vehicle(8.15,8.0).speed<=0) throw new AssertionError("extended hold or release failed");
    Locale.setDefault(Locale.ROOT);
    System.out.println("t,gesture,d,speed,cx,cy,opacity,mode,ax,ay,afx,afy,frame,bx,by,bfx,bfy");
    for(int i=0;i<=1600;i++){
      double t=i/100.; Scene s=at(t); Vehicle v=s.vehicle; Ped a=s.a,b=s.b;
      System.out.printf("%.2f,%s,%.6f,%.6f,%.6f,%.6f,%.6f,%s,%.6f,%.6f,%.6f,%.6f,%d,%.6f,%.6f,%.6f,%.6f%n",
        t,s.gesture,v.d,v.speed,v.pos.x,v.pos.y,v.opacity,a.mode,a.pos.x,a.pos.y,a.face.x,a.face.y,a.frame,b.pos.x,b.pos.y,b.face.x,b.face.y);
    }
  }
}
