package in.bharatempire.game;

import android.app.Activity;
import java.util.HashSet;
import java.util.Set;

/** QA build: a fake Google Play store. Purchases succeed instantly so device tests are deterministic and free. */
final class Store {
    interface Listener {
        /** A purchase completed (or a pending one was found): grant it once. */
        void granted(String productId, String token);
        /** Products the player owns right now (one-time packs and an active Seth Pass). */
        void owned(Set<String> productIds);
        void message(String text);
        default void managersOwned(Set<String> ids) {}
    }
    static final boolean FAKE = true;
    static boolean available = true;
    static int purchases;
    static final Set<String> ownedNow = new HashSet<>();
    private static Listener listener;
    private Store() {}
    static void init(Activity activity, Listener l) { listener = l; }
    static boolean ready() { return available; }
    static String price(String id) { return null; }
    static void buy(Activity activity, String id) {
        if (!available) { if (listener != null) listener.message("The store is not available right now."); return; }
        purchases++;
        if (Shop.type(id) != Shop.CONSUMABLE) ownedNow.add(id);
        if (listener != null) listener.granted(id, "qa-" + id + "-" + purchases);
    }
    static String managerPrice(String id){return available&&BuildConfig.MANAGER_CHECKOUT_BUILD&&SupplyManager.productBusiness(id)>=0?"₹199 (test)":null;}
    static void buyManager(Activity activity,String id,String quote){
        if(quote==null||!quote.equals(managerPrice(id))||ownedNow.contains(id)||listener==null)return;
        purchases++;
        listener.granted(id,"qa-"+id+"-"+purchases);
    }
    static void confirmManagerGranted(String id,String token) {ownedNow.add(id);}
    static void confirmGranted(String token) { }
    static void restore() {
        if(listener==null)return;
        listener.owned(new HashSet<>(ownedNow));
        for(String id:new HashSet<>(ownedNow))if(SupplyManager.productBusiness(id)>=0)listener.granted(id,"qa-restore-"+id);
        listener.managersOwned(new HashSet<>(ownedNow));
    }
}
