package in.bharatempire.game;

/** Append-only identifiers: existing save indexes must never be reordered. */
final class GameContent {
 static final String[] BUSINESS_NAMES={"Chai Stall","Kirana Shop","Food Truck","Restaurant","Delivery Fleet","Textile Factory","IT Startup","Shopping Mall","Solar Farm","Business Conglomerate","Pharma Lab","EV Manufacturing"};
 static final String[] BUSINESS_ICONS={"☕","🛒","🚚","🍛","📦","🧵","💻","🏬","☀️","🏙️","⚕","⚡"};
 /** v0.9 long-game prices (2–3 month first run): each business from the Restaurant up costs 1.85× more per tier than v0.8 (the first three keep v0.8 prices so the first 15 minutes stay lively). Income rates are unchanged so saves never earn less. */
 static final double[] BUSINESS_COST={500,3500,15000,475000,4700000,47500000,480000000,5200000000.0,55000000000.0,630000000000.0,4200000000000.0,22000000000000.0};
 /** v0.8 prices: resale value is based on these so old units can't be sold for more than they cost. */
 static final double[] BUSINESS_RESALE={500,3500,15000,75000,400000,2200000,12000000,70000000,400000000,2500000000.0,9000000000.0,25000000000.0};
 static final double[] BUSINESS_RATE={.5,3,12,55,250,1400,8500,48000,270000,1700000,6000000,16000000};
 static final int[] BUSINESS_LEVEL={1,1,2,3,4,5,7,9,12,15,20,25};
 static final String[] INDUSTRIES={"Food","Retail","Hospitality","Logistics","Manufacturing","Technology","Energy","Diversified","Pharma","Mobility"};
 static final int[] BUSINESS_INDUSTRY={0,1,0,2,3,4,5,1,6,7,8,9};
 static final String[] STOCK_NAMES={"Bharat Tech","Desi Motors","Naya Energy","Swadeshi Retail","Janata Finance","Arogya Pharma","Bharat Logistics","Monsoon Foods","Kalpa Softworks","Nimbus Datalabs","Chakra Cloud","Tarang Systems","Akshara AI","Nidhi Trust Bank","Sukh Sampada Bank","Gullak Finance","Tijori Bank","Dhoop Solar","Bijlighar Grid","Pawan Turbines","Agni Petro","Neel Hydro","Rath Motors","Pahiya Tyres","Chalak EV","Sawari Scooters","Sanjeevani Labs","Aushadhi Pharma","Vaidya Biotech","Nirog Health","Chatpata Foods","Masala Junction","Doodh Dairy","Mithai Mahal","Thandai Drinks","Bazaar Bharat","Mela Mart","Haat Online","Taar Telecom","Awaaz Media","Rangmanch Studios","Filmi Duniya","Pul Infra","Neev Builders","Sadak Projects","Imarat Realty","Ghar Homes","Basera Realty","Loha Steel","Tamba Metals","Khadan Minerals","Pankh Airways","Dabba Express","Gaadi Freight","Safar Hotels","Mehman Resorts","Rasayan Chem","Rangoli Paints","Resham Textiles","Kurta Kraft","Mitti Seeds","Fasal Agritech","Pathshala Learning","Gyaan Edtech"};
 static final String[] STOCK_SYMBOLS={"BTEC","DMOT","NENE","SRET","JFIN","AROG","BLOG","MFOO","KALP","NMBS","CHKR","TRNG","AKSH","NIDH","SUKH","GULK","TIJO","DHUP","BJLG","PAWN","AGNI","NEEL","RATH","PAHI","CHLK","SAWR","SNJV","AUSH","VAID","NIRG","CHAT","MSLJ","DOOD","MITH","THND","BZRB","MELA","HAAT","TAAR","AWAZ","RANG","FLMD","PULI","NEEV","SADK","IMRT","GHAR","BASR","LOHA","TAMB","KHDN","PANK","DABB","GADI","SAFR","MHMN","RSYN","RNGL","RESM","KRTK","MITI","FSAL","PATH","GYAN"};
 static final double[] STOCK_BASE={120,250,80,450,180,340,95,220,1180,640,410,275,890,530,310,145,720,66,205,158,980,48,1520,385,112,265,760,425,198,310,88,430,172,615,57,350,128,540,92,64,238,145,188,96,142,455,310,77,134,286,52,168,224,118,392,146,505,1290,84,212,73,156,268,99};
 /** All companies are fictional; names are invented and do not refer to real listed companies. */
 static final String[] STOCK_SECTOR={"Technology","Automotive","Energy","Retail","Banking","Pharma","Logistics","Food & FMCG","Technology","Technology","Technology","Technology","Technology","Banking","Banking","Banking","Banking","Energy","Energy","Energy","Energy","Energy","Automotive","Automotive","Automotive","Automotive","Pharma","Pharma","Pharma","Pharma","Food & FMCG","Food & FMCG","Food & FMCG","Food & FMCG","Food & FMCG","Retail","Retail","Retail","Telecom & Media","Telecom & Media","Telecom & Media","Telecom & Media","Infrastructure","Infrastructure","Infrastructure","Real estate","Real estate","Real estate","Metals","Metals","Metals","Logistics","Logistics","Logistics","Travel","Travel","Chemicals","Chemicals","Textiles","Textiles","Agriculture","Agriculture","Education","Education"};
 static final String[] PROPERTY_NAMES={"Pune Studio","Hyderabad Apartment","Bengaluru Office","Delhi Retail Plaza","Mumbai Sea View Tower","Chennai Beach Villa","Kolkata Heritage Bungalow","Jaipur Palace Hotel"};
 static final String[] PROPERTY_ICONS={"🏠","🏢","🏙️","🏬","🌇","🏖️","🏛️","🏰"};
 static final double[] PROPERTY_COST={25000,180000,1200000,9500000,85000000,650000000,4800000000.0,35000000000.0};
 static final double[] PROPERTY_RENT={1.5,11,72,560,5200,40000,300000,2200000};
 private GameContent(){}
}
