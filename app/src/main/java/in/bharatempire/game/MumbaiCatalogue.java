package in.bharatempire.game;

/** Read-only Mumbai expansion catalogue from the revamp plan. Never use these IDs as legacy save indexes. */
final class MumbaiCatalogue {
    static final int LEVEL_CAP=10;
    static final class Entry {
        final String id, title, icon, sector;
        private Entry(String id,String title,String icon,String sector){
            this.id="mumbai:"+id;this.title=title;this.icon=icon;this.sector=sector;
        }
    }
    private static final Entry[] ENTRIES={
        new Entry("vada-pav-stall","Vada Pav Stall","business","Food"),
        new Entry("pav-bhaji-shop","Pav Bhaji Shop","business","Food"),
        new Entry("fish-market","Fish Market","market","Food"),
        new Entry("laundry-service","Laundry Service","home","Services"),
        new Entry("tailoring-shop","Tailoring Shop","shop","Services"),
        new Entry("street-fashion-outlet","Street Fashion Outlet","shop","Retail"),
        new Entry("jewellery-shop","Jewellery Shop","crown","Retail"),
        new Entry("seafood-restaurant","Seafood Restaurant","business","Food"),
        new Entry("travel-agency","Travel Agency","pin","Services"),
        new Entry("event-management-company","Event Management Company","mission","Services"),
        new Entry("advertising-agency","Advertising Agency","chart","Services"),
        new Entry("film-production-studio","Film Production Studio","market","Media"),
        new Entry("diamond-processing-centre","Diamond Processing Centre","crown","Manufacturing"),
        new Entry("shipping-company","Shipping Company","truck","Logistics"),
        new Entry("insurance-company","Insurance Company","bank","Finance"),
        new Entry("stock-brokerage-firm","Stock Brokerage Firm","chart","Finance"),
        new Entry("container-port","Container Port","truck","Logistics")
    };
    private MumbaiCatalogue(){}
    static Entry[] entries(){return ENTRIES.clone();}
    static int artLevel(int level){
        if(level<1||level>LEVEL_CAP)throw new IllegalArgumentException("Unknown building level");
        return level==10?10:level>=5?5:1;
    }
    static boolean timedUpgrade(int fromLevel){return fromLevel==4||fromLevel==9;}
    static boolean prestigeBadge(int level){return level==LEVEL_CAP;}
}
