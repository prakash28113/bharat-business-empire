package in.bharatempire.game;

/** Common world-coordinate grounding for all Hyderabad stage sprites. */
final class HyderabadArtGeometry {
    private static final String[] FAMILIES={"chai","vegetable","kirana","restaurant","clothing","salon"};
    static final float SCALE=44f/760f, W=1000*SCALE, H=950*SCALE;
    static final float FRONT_X=500*SCALE, FRONT_Y=850*SCALE, FRONT_MARGIN=2;
    private HyderabadArtGeometry(){}
    static int stage(int level){return level<1?0:level<5?1:level<10?5:10;}
    static String asset(int plot,int level) {
        int stage=stage(level);
        return plot<0||plot>=FAMILIES.length||stage==0?null:FAMILIES[plot]+"_stage_"+stage+".png";
    }
    static final int ATLAS_WIDTH=1620, ATLAS_HEIGHT=1026, CELL_W=180, CELL_H=171, COLS=9;
    static int atlasSlot(int plot,int level) {
        int art=stage(level);
        if(plot<FAMILIES.length||plot>=RegionalPlotGeometry.COUNT||art==0)return -1;
        return plot*3+(art==1?0:art==5?1:2);
    }
    static float left(int plot){return RegionalPlotGeometry.centerX(plot)-FRONT_X;}
    static float top(int plot){return RegionalPlotGeometry.centerY(plot)+RegionalPlotGeometry.HALF_HEIGHT-FRONT_MARGIN-FRONT_Y;}
}
