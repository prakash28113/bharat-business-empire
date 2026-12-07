package in.bharatempire.game;

import android.app.Activity;
import android.content.Context;
import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Google Play Billing. Product ids come from {@link Shop}; they must exist in Play Console.
 * Persist consumable rewards before consuming; restored PURCHASED receipts retry delivery or consumption.
 * The game is offline and single-player, so purchases are checked on the device (no server).
 */
final class Store {
    interface Listener {
        void granted(String productId, String token);
        void owned(Set<String> productIds);
        void message(String text);
    }
    static final boolean FAKE = false;
    private static BillingClient client;
    private static Listener listener;
    private static Activity host;
    private static boolean connected, connecting;
    /** Only existing journals from older builds remain. They may already have been consumed. */
    private static android.content.SharedPreferences pending;
    private static final Set<String> verifiedConsumables=Collections.synchronizedSet(new HashSet<>());
    private static final Set<String> consuming=Collections.synchronizedSet(new HashSet<>());

    private static final Map<String, ProductDetails> details = new HashMap<>();
    private Store() {}

    static void init(Activity activity, Listener l) {
        host = activity; listener = l;
        if (pending == null) pending = activity.getApplicationContext().getSharedPreferences("bbe_iap_pending", Context.MODE_PRIVATE);
        if (client == null) {
            Context app = activity.getApplicationContext();
            client = BillingClient.newBuilder(app)
                    .setListener((result, purchases) -> {
                        if (result.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) for (Purchase p : purchases) handle(p, true);
                        else if (result.getResponseCode() == BillingClient.BillingResponseCode.USER_CANCELED) { }
                        else if (result.getResponseCode() == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) restore();
                        else post(() -> listener.message("Purchase didn't go through. Please try again."));
                    })
                    .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                    .build();
        }
        connect();
        replayPending();
    }

    /** Grants any paid pack that was consumed but never confirmed as granted (the game dedupes by purchase token). */
    private static void replayPending() {
        if (pending == null || pending.getAll().isEmpty()) return;
        // Wait until the game screen is built before granting.
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            for (Map.Entry<String, ?> e : new HashMap<>(pending.getAll()).entrySet()) {
                final String token = e.getKey(); final String id = String.valueOf(e.getValue());
                if (PurchaseTokens.valid(token)&&isConsumable(id)) post(() -> listener.granted(id, token));
            }
        }, 4000);
    }

    private static boolean isConsumable(String id){return Shop.index(id)>=0&&Shop.type(id)==Shop.CONSUMABLE;}

    /** Only a saved grant (or its durable replay) authorizes consumption. */
    static void confirmGranted(String token) {
        if (!PurchaseTokens.valid(token)||!connected||client==null) return;
        Object older=pending==null?null:pending.getAll().get(token);
        boolean legacy=older instanceof String&&isConsumable((String)older);
        if ((!legacy&&!verifiedConsumables.contains(token))||!consuming.add(token)) return;
        try{
            client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(token).build(),(result,returned)->{
                try{
                    int code=result.getResponseCode();
                    if(code==BillingClient.BillingResponseCode.OK
                        || (legacy&&code==BillingClient.BillingResponseCode.ITEM_NOT_OWNED)){
                        verifiedConsumables.remove(token);
                        if(legacy)pending.edit().remove(token).commit();
                    }
                    // An unconsumed new receipt remains queryable from Play after a crash or retry.
                }finally{consuming.remove(token);}
            });
        }catch(RuntimeException error){consuming.remove(token);}
    }

    private static void connect() {
        if (client == null || connected || connecting) return;
        connecting = true;
        client.startConnection(new BillingClientStateListener() {
            @Override public void onBillingSetupFinished(BillingResult result) {
                connecting = false;
                connected = result.getResponseCode() == BillingClient.BillingResponseCode.OK;
                if (connected) { queryDetails(); restore(); replayPending(); }
            }
            @Override public void onBillingServiceDisconnected() { connected = false; connecting = false; }
        });
    }

    private static void queryDetails() {
        List<QueryProductDetailsParams.Product> inapp = new ArrayList<>(), subs = new ArrayList<>();
        for (String id : Shop.IDS) {
            boolean sub = Shop.type(id) == Shop.SUBSCRIPTION;
            QueryProductDetailsParams.Product p = QueryProductDetailsParams.Product.newBuilder().setProductId(id)
                    .setProductType(sub ? BillingClient.ProductType.SUBS : BillingClient.ProductType.INAPP).build();
            (sub ? subs : inapp).add(p);
        }
        for (List<QueryProductDetailsParams.Product> list : new ArrayList<List<QueryProductDetailsParams.Product>>() {{ add(inapp); add(subs); }}) {
            if (list.isEmpty()) continue;
            client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(list).build(), (result, found) -> {
                if (result.getResponseCode() != BillingClient.BillingResponseCode.OK || found == null) return;
                synchronized (details) { for (ProductDetails d : found.getProductDetailsList()) details.put(d.getProductId(), d); }
            });
        }
    }

    static boolean ready() { return connected && !details.isEmpty(); }

    static String price(String id) {
        ProductDetails d;
        synchronized (details) { d = details.get(id); }
        if (d == null) return null;
        try {
            if (Shop.type(id) == Shop.SUBSCRIPTION) {
                List<ProductDetails.SubscriptionOfferDetails> offers = d.getSubscriptionOfferDetails();
                if (offers == null || offers.isEmpty()) return null;
                List<ProductDetails.PricingPhase> phases = offers.get(0).getPricingPhases().getPricingPhaseList();
                return phases.isEmpty() ? null : phases.get(phases.size() - 1).getFormattedPrice() + "/month";
            }
            ProductDetails.OneTimePurchaseOfferDetails o = d.getOneTimePurchaseOfferDetails();
            return o == null ? null : o.getFormattedPrice();
        } catch (RuntimeException e) { return null; }
    }

    static void buy(Activity activity, String id) {
        host = activity;
        ProductDetails d;
        synchronized (details) { d = details.get(id); }
        if (!connected || d == null) { connect(); listener.message("The store is still loading. Try again in a moment."); return; }
        BillingFlowParams.ProductDetailsParams.Builder pb = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d);
        if (Shop.type(id) == Shop.SUBSCRIPTION) {
            List<ProductDetails.SubscriptionOfferDetails> offers = d.getSubscriptionOfferDetails();
            if (offers == null || offers.isEmpty()) { listener.message("The Seth Pass isn't available right now."); return; }
            pb.setOfferToken(offers.get(0).getOfferToken());
        }
        BillingFlowParams params = BillingFlowParams.newBuilder().setProductDetailsParamsList(Collections.singletonList(pb.build())).build();
        client.launchBillingFlow(activity, params);
    }

    /** Re-reads what the player owns (new phone, reinstall) and finishes any purchase that was interrupted. */
    static void restore() {
        if (client == null) return;
        if (!connected) { connect(); return; }
        final Set<String> owned = Collections.synchronizedSet(new HashSet<>());
        final int[] left = {2};
        final boolean[] ok = {true};
        for (String type : new String[]{BillingClient.ProductType.INAPP, BillingClient.ProductType.SUBS}) {
            client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(type).build(), (result, list) -> {
                if (result.getResponseCode() != BillingClient.BillingResponseCode.OK) ok[0] = false;
                else if (list != null) for (Purchase p : list) {
                    if (p.getPurchaseState() != Purchase.PurchaseState.PURCHASED) continue;
                    for (String id : p.getProducts()) if (Shop.type(id) != Shop.CONSUMABLE) owned.add(id);
                    handle(p, false);
                }
                boolean last;
                synchronized (left) { last = --left[0] == 0; }
                if (last && ok[0]) post(() -> listener.owned(new HashSet<>(owned)));
            });
        }
    }

    private static void handle(Purchase p, boolean fresh) {
        if (p.getPurchaseState() == Purchase.PurchaseState.PENDING) { if (fresh) post(() -> listener.message("Payment pending. Your pack arrives as soon as it's confirmed.")); return; }
        if (p.getPurchaseState() != Purchase.PurchaseState.PURCHASED) return;
        final String token = p.getPurchaseToken();
        if (!PurchaseTokens.valid(token)) return;
        for (String id : p.getProducts()) {
            if (Shop.index(id)<0) continue;
            if (isConsumable(id)) {
                // This catalogue has one product/one quantity per purchase. Do not consume an unexpected bundle.
                if(p.getProducts().size()!=1||p.getQuantity()!=1)return;
                verifiedConsumables.add(token);
                post(() -> listener.granted(id, token));
            } else if (!p.isAcknowledged()) {
                client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build(), result -> {
                    if (result.getResponseCode() == BillingClient.BillingResponseCode.OK) post(() -> listener.granted(id, token));
                });
            } else if (fresh) post(() -> listener.granted(id, token));
        }
    }

    private static void post(Runnable r) { Activity a = host; if (a != null && listener != null) a.runOnUiThread(r); }
}
