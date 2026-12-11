package in.bharatempire.game;
final class TestCyberBusinessStages {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    public static void main(String[] args){
        int[] expected={-1,0,0,0,0,1,1,1,1,1,2};
        for(int slot=-1;slot<=17;slot++)for(int level=-1;level<=11;level++){
            int target=level<1||level>10?-1:slot==0?expected[level]:slot==2?(expected[level]+3):slot==1?(expected[level]+6):slot==3?(expected[level]+9):slot==4?(expected[level]+12):slot==5?(expected[level]+15):slot==6?(expected[level]+18):slot==7?(expected[level]+21):slot==8?(expected[level]+24):slot==9?(expected[level]+27):slot==10?(expected[level]+30):slot==11?(expected[level]+33):slot==12?(expected[level]+36):slot==13?(expected[level]+39):slot==14?(expected[level]+42):slot==15?(expected[level]+45):slot==16?(expected[level]+48):-1;
            check(HyderabadCyberBuildings.fitIndex(slot,level)==target,"level-to-sprite mapping");
        }
        float px=0,py=0;
        for(int i=0;i<HyderabadCyberBuildings.count();i++){
            HyderabadCyberBuildings.Fit f=HyderabadCyberBuildings.fit(i);
            float x=f.left()+f.pivotX*f.scale,y=f.top()+f.pivotY*f.scale;
            check(HyderabadCyberPlots.hit(x,y,1200,514)==f.shop,"pivot is in the intended lot");
            if(i%3==0){px=x;py=y;}
            check(Math.abs(px-x)<.0001f&&Math.abs(py-y)<.0001f,"each shop pivot stays fixed across stages");
            check(f.accepts(f.width,f.height)&&!f.accepts(f.width+1,f.height),"exact source dimensions");
            check(f.left()>=0&&f.top()>=0&&f.right()<1200&&f.bottom()<514,"canvas bounds");
        }
        boolean[] seen=new boolean[HyderabadCyberPlots.COUNT];
        float last=-1;
        check(HyderabadCyberBuildings.drawShopCount()==17,"seventeen painted business types");
        for(int i=0;i<HyderabadCyberBuildings.drawShopCount();i++){
            int shop=HyderabadCyberBuildings.drawShop(i);
            check(!seen[shop],"only one draw slot per business");
            seen[shop]=true;
            HyderabadCyberBuildings.Fit f=HyderabadCyberBuildings.fit(HyderabadCyberBuildings.fitIndex(shop,1));
            float y=HyderabadCyberPlots.anchorY(shop)+f.offsetY;
            check(y>=last,"sorted from back to front");
            last=y;
        }
        System.out.println(checks+" host checks: committed levels, shared pivot and source bounds.");
    }
}
