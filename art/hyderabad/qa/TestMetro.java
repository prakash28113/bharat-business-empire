package in.bharatempire.game;
import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
public final class TestMetro {
 public static void main(String[] args) throws Exception {
  var c=new HyderabadMetroMotion.Car();
  var previous=new HyderabadMetroMotion.Car();
  if(HyderabadMetroMotion.at(-1,0,c) || HyderabadMetroMotion.at(Double.NaN,0,c)
   || HyderabadMetroMotion.at(Double.POSITIVE_INFINITY,0,c) || HyderabadMetroMotion.at(1,12,c) || c.active)
   throw new AssertionError("Invalid times/IDs must remain hidden");
  long ok=5;
  try(BufferedReader in=Files.newBufferedReader(Path.of(args[0]))) {
   String row;
   while((row=in.readLine())!=null) {
    var f=row.split(",");
    double t=Double.parseDouble(f[0]);
    int i=Integer.parseInt(f[1]);
    boolean on=HyderabadMetroMotion.at(t,i,c);
    if(on!=Boolean.parseBoolean(f[2]) || on!=c.active)throw new AssertionError("Visibility drift "+row);
    ok++;
    if(!on)continue;
    double[] points={c.rearX,c.rearY,c.frontX,c.frontY,c.angleRadians()};
    for(int n=0;n<points.length;n++) {
     if(Math.abs(points[n]-Double.parseDouble(f[n+3]))>1e-7)
      throw new AssertionError("Track drift "+row);
     ok++;
    }
    if(i>0 && HyderabadMetroMotion.at(t,i-1,previous)) {
     if(Math.abs(previous.distance-c.distance-HyderabadMetroMotion.PITCH)>1e-7) throw new AssertionError("Coupler pitch");
     ok++;
    }
   }
  }
  System.out.println("METRO_NATIVE_MODEL "+ok+" checks passed; Java simulation only");
 }
}
