package in.bharatempire.game;

import android.content.Context;

/** QA asset registry; business identity and save/slot IDs live in MumbaiDistrictData instead. */
final class MumbaiDistrictArt {
    static final String[] KEYS={"vada","bhaji","fish","laundry","tailoring","fashion","jewellery","seafood","travel","events","advertising","film","diamond","shipping","insurance","brokerage","port"};
    static int resource(Context c,int shop,int stage){
        if(stage==0)return 0;
        return c.getResources().getIdentifier("mumbai_"+KEYS[shop]+"_stage_"+stage,"drawable",c.getPackageName());
    }
}
