package in.bharatempire.game;

/** Original, deterministic regional music and a quiet city ambience bed. No microphone or third-party assets. */
final class HyderabadMusicData {
    static final int RATE=22050, SECONDS=16;
    private HyderabadMusicData(){}
    static short[] music(){
        double[] m=new double[RATE*SECONDS];
        double[] tune={293.66,329.63,369.99,440,493.88};
        int[] phrases={0,2,3,4,3,2,-1,1,0,1,2,3,2,1,0,-1};
        for(int n=0;n<phrases.length;n++){
            int id=phrases[n];if(id<0)continue;
            for(int i=0;i<RATE*.65;i++){
                double t=i/(double)RATE, p=2*Math.PI*tune[id]*t;
                double env=Math.pow(Math.sin(Math.PI*t/.65),2)*Math.exp(-t*2);
                m[n*RATE+i]+=.29*env*(Math.sin(p)+.22*Math.sin(2*p)+.08*Math.sin(3*p));
            }
        }
        for(int n=0;n<8;n++)for(int i=0;i<RATE*.42;i++){
            double t=i/(double)RATE;
            m[n*2*RATE+i]+=.16*Math.sin(2*Math.PI*(94-42*t)*t)
                    *Math.min(1,t/.016)*Math.exp(-t*10)*(1-t/.42);
        }
        return pcm(m);
    }
    static short[] ambience(){
        double[] a=new double[RATE*SECONDS];
        double slow=0,fast=0;
        java.util.Random random=new java.util.Random(507);
        for(int i=0;i<a.length;i++){
            double x=random.nextDouble()-.5,t=(double)i/RATE;
            slow+=.009*(x-slow);fast+=.085*(x-fast);
            a[i]=.37*(fast-slow)*(.75+.25*Math.sin(t*Math.PI/4));
        }
        chirp(a,2.7,1900,.21,.064);
        chirp(a,2.99,2120,.17,.046);
        chirp(a,6.8,538,.38,.048);
        chirp(a,10.3,1710,.23,.049);
        chirp(a,13.7,2850,.28,.041);
        for(int i=0;i<1103;i++){
            double fade=(double)i/1103;
            a[i]*=fade;a[a.length-1-i]*=fade;
        }
        return pcm(a);
    }
    private static void chirp(double[] buffer,double start,double frequency,double length,double scale){
        int startSample=(int)(start*RATE);
        for(int i=0;i<RATE*length;i++){
            double t=i/(double)RATE;
            buffer[startSample+i]+=scale*Math.pow(Math.sin(Math.PI*t/length),2)
                    *Math.sin(2*Math.PI*(frequency*t-150*t*t));
        }
    }
    private static short[] pcm(double[] v){
        short[] out=new short[v.length];
        for(int i=0;i<v.length;i++)out[i]=(short)Math.round(32767*Math.max(-1,Math.min(1,v[i])));
        return out;
    }
}
