package in.bharatempire.game;

/** Height- and width-preserving camera calibration for the two visible faces. */
final class MumbaiSpriteProjection {
    static final int WIDTH=480,HEIGHT=640;
    static final float PIN_X=240f,PIN_Y=486f;
    // Actual grass-pad edges from CityView.PAD_QUADS, converting map fractions to pixels.
    static final double LEFT=1296.0*.0824/(3024.0*.0651), RIGHT=-1296.0*.0914/(3024.0*.0660);
    final float seam,leftSlope,rightSlope;
    MumbaiSpriteProjection(float seam,float measuredLeftSlope,float measuredRightSlope){
        this.seam=seam;
        leftSlope=(float)(LEFT-measuredLeftSlope);
        rightSlope=(float)(RIGHT-measuredRightSlope);
    }
    float slope(boolean right){return right?rightSlope:leftSlope;}
    float offset(boolean right){return -seam*slope(right)-relative(PIN_X);}
    private float relative(float x){return (x-seam)*slope(x>=seam);}
    float projectY(float x,float y){return y+(relative(x)-relative(PIN_X));}
    static MumbaiSpriteProjection of(int business,int visualStage){
        float[] p=MumbaiSpriteAngles.TABLE[business][visualStage==1?0:visualStage==5?1:2];
        return new MumbaiSpriteProjection(p[0],p[1],p[2]);
    }
}
