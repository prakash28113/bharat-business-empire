package in.bharatempire.game;

import android.content.Context;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

/** Shared illustrated symbols for Mumbai screens and Store product art. */
final class PlayfulMumbaiIcons {
    private PlayfulMumbaiIcons() {}

    static Drawable compact(Context context,String role,int tint) {
        Drawable painted=painted(context,role);
        return painted!=null?painted:new MumbaiGlyph(role,tint,false);
    }

    static Drawable painted(Context context,String role) { return drawable(context,resource(role)); }

    static Drawable drawable(Context context,int id) {
        if(id==0)return null;
        Drawable d=context.getDrawable(id);
        if(d instanceof BitmapDrawable)((BitmapDrawable)d).setFilterBitmap(true);
        return d;
    }

    /** Use the immutable Play product ID, rather than a shared gift or coin symbol. */
    static int product(String id) {
        if(id==null)return 0;
        switch(id) {
            case Shop.STARTER:return R.drawable.ic_starter;
            case Shop.PASS:return R.drawable.ic_pass;
            case Shop.INCOME_X2:return R.drawable.ic_income2x;
            case Shop.REMOVE_ADS:return R.drawable.ic_noads;
            case Shop.TIJORI_S:return R.drawable.ic_tijori_s;
            case Shop.TIJORI_M:return R.drawable.ic_tijori_m;
            case Shop.TIJORI_L:return R.drawable.ic_tijori_l;
            case Shop.SKIPS:return R.drawable.ic_skips;
            case Shop.FESTIVAL:return R.drawable.ic_festival;
            default:return 0;
        }
    }

    static int resource(String role) {
        if(role==null)return 0;
        switch(role) {
            case "home":return R.drawable.mumbai_play_home;
            case "business":case "building":return R.drawable.mumbai_play_business;
            case "chart":case "market":case "trend":return R.drawable.mumbai_play_market;
            case "empire":return R.drawable.mumbai_play_empire;
            case "hustles":case "briefcase":case "ic_hustles":return R.drawable.mumbai_play_hustles;
            case "earn":case "wallet":case "ic_earn":return R.drawable.mumbai_play_earn;
            case "coin":return R.drawable.ic_earn;
            case "mission":case "target":case "ic_missions":return R.drawable.mumbai_play_missions;
            case "shop":case "cart":case "store":case "ic_shop":return R.drawable.mumbai_play_shop;
            case "bank":case "ic_bank":return R.drawable.mumbai_play_bank;
            case "tax":case "ic_taxes":return R.drawable.ic_taxes;
            case "doc":case "license":case "ic_licences":return R.drawable.ic_licences;
            case "lock":return R.drawable.mumbai_play_lock;
            case "gear":return R.drawable.mumbai_play_settings;
            case "gift":case "ic_gift":return R.drawable.mumbai_play_gift;
            case "pin":return R.drawable.mumbai_play_pin;
            case "bolt":return R.drawable.mumbai_play_boost;
            case "menu":return R.drawable.mumbai_play_menu;
            case "gem":case "ic_luxury":return R.drawable.ic_luxury;
            case "crew":case "users":return R.drawable.mumbai_play_crew;
            case "crown":case "trophy":case "star":return R.drawable.mumbai_play_trophy;
            case "crane":return R.drawable.mumbai_play_crane;
            case "clock":return R.drawable.mumbai_play_clock;
            case "crypto":return R.drawable.mumbai_play_crypto;
            case "fork":return R.drawable.sec_food;
            case "truck":return R.drawable.sec_logistics;
            case "car":return R.drawable.sec_automotive;
            case "chip":return R.drawable.sec_technology;
            case "factory":return R.drawable.sec_infrastructure;
            case "pill":return R.drawable.sec_pharma;
            case "sun":return R.drawable.sec_energy;
            case "safe":case "ic_tijori_s":return product(Shop.TIJORI_S);
            case "safe_plus":case "ic_tijori_m":return product(Shop.TIJORI_M);
            case "safe_gold":case "ic_tijori_l":return product(Shop.TIJORI_L);
            case "pass":case "ic_pass":return product(Shop.PASS);
            case "ic_starter":return product(Shop.STARTER);
            case "ic_income2x":return product(Shop.INCOME_X2);
            case "noads":case "ic_noads":return product(Shop.REMOVE_ADS);
            case "skip":case "ic_skips":return product(Shop.SKIPS);
            case "festival":case "ic_festival":return product(Shop.FESTIVAL);
            default:return 0; // Small directional, search, playback and status controls remain conventional glyphs.
        }
    }
}
