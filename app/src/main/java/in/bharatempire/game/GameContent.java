package in.bharatempire.game;

/** Append-only identifiers: existing save indexes must never be reordered. */
final class GameContent {
 static final String[] BUSINESS_NAMES={"Chai Stall","Kirana Shop","Food Truck","Restaurant","Delivery Fleet","Textile Factory","IT Startup","Shopping Mall","Solar Farm","Business Conglomerate","Pharma Lab","EV Manufacturing"};
 static final String[] BUSINESS_ICONS={"☕","🛒","🚚","🍛","📦","🧵","💻","🏬","☀️","🏙️","⚕","⚡"};
 static final double[] BUSINESS_COST={500,3500,15000,75000,400000,2200000,12000000,70000000,400000000,2500000000.0,9000000000.0,25000000000.0};
 static final double[] BUSINESS_RATE={.5,3,12,55,250,1400,8500,48000,270000,1700000,6000000,16000000};
 static final int[] BUSINESS_LEVEL={1,1,2,3,4,5,7,9,12,15,20,25};
 static final String[] INDUSTRIES={"Food","Retail","Hospitality","Logistics","Manufacturing","Technology","Energy","Diversified","Pharma","Mobility"};
 static final int[] BUSINESS_INDUSTRY={0,1,0,2,3,4,5,1,6,7,8,9};
 static final String[] STOCK_NAMES={"Bharat Tech","Desi Motors","Naya Energy","Swadeshi Retail","Janata Finance","Arogya Pharma","Bharat Logistics","Monsoon Foods"};
 static final String[] STOCK_SYMBOLS={"BTEC","DMOT","NENE","SRET","JFIN","AROG","BLOG","MFOO"};
 static final double[] STOCK_BASE={120,250,80,450,180,340,95,220};
 static final String[] PROPERTY_NAMES={"Pune Studio","Hyderabad Apartment","Bengaluru Office","Delhi Retail Plaza","Mumbai Sea View Tower"};
 static final String[] PROPERTY_ICONS={"🏠","🏢","🏙️","🏬","🌇"};
 static final double[] PROPERTY_COST={25000,180000,1200000,9500000,85000000};
 static final double[] PROPERTY_RENT={.25,1.8,12,90,850};
 private GameContent(){}
}
