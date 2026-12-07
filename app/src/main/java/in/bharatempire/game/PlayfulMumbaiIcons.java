package in.bharatempire.game;

import android.content.Context;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

/** Illustrated objects for the primary Mumbai game actions. Tiny direction controls stay glyphs. */
final class PlayfulMumbaiIcons {
    private PlayfulMumbaiIcons() {}

    static Drawable compact(Context context,String role,int tint) {
        Drawable painted=painted(context,role);
        return painted!=null?painted:new MumbaiGlyph(role,tint,false);
    }

    static Drawable painted(Context context,String role) {
        int id=resource(role);
        if(id==0)return null;
        Drawable d=context.getDrawable(id);
        if(d instanceof BitmapDrawable)((BitmapDrawable)d).setFilterBitmap(true);
        return d;
    }

    static int resource(String role) {
        switch(role) {
            case "home":return R.drawable.mumbai_play_home;
            case "business":case "building":return R.drawable.mumbai_play_business;
            case "chart":case "market":return R.drawable.mumbai_play_market;
            case "crown":case "empire":return R.drawable.mumbai_play_empire;
            case "hustles":case "ic_hustles":return R.drawable.mumbai_play_hustles;
            case "earn":case "wallet":case "ic_earn":return R.drawable.mumbai_play_earn;
            case "mission":case "target":case "ic_missions":return R.drawable.mumbai_play_missions;
            case "shop":case "cart":case "store":case "ic_shop":return R.drawable.mumbai_play_shop;
            case "bank":case "ic_bank":return R.drawable.mumbai_play_bank;
            case "tax":case "license":case "ic_licences":case "ic_taxes":return R.drawable.mumbai_play_tax;
            case "lock":return R.drawable.mumbai_play_lock;
            case "gear":return R.drawable.mumbai_play_settings;
            case "gift":case "ic_gift":case "ic_starter":return R.drawable.mumbai_play_gift;
            case "pin":return R.drawable.mumbai_play_pin;
            case "bolt":case "ic_income2x":return R.drawable.mumbai_play_boost;
            case "menu":return R.drawable.mumbai_play_menu;
            default:return 0;
        }
    }
}
