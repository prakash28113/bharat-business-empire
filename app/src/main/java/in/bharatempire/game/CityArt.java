package in.bharatempire.game;

/** Living City art index: 12 businesses x 4 growth stages, props and skylines (generated art, res/drawable-nodpi). */
final class CityArt {
    private CityArt() {}
    /** Units owned at which each look appears: stage 1 at 1, 2 at 10, 3 at 25, 4 at 50. */
    static final int[] STAGE_AT = {1, 10, 25, 50};
    static final int[][] SPRITES = {
        {R.drawable.city_b00_s1,R.drawable.city_b00_s2,R.drawable.city_b00_s3,R.drawable.city_b00_s4},
        {R.drawable.city_b01_s1,R.drawable.city_b01_s2,R.drawable.city_b01_s3,R.drawable.city_b01_s4},
        {R.drawable.city_b02_s1,R.drawable.city_b02_s2,R.drawable.city_b02_s3,R.drawable.city_b02_s4},
        {R.drawable.city_b03_s1,R.drawable.city_b03_s2,R.drawable.city_b03_s3,R.drawable.city_b03_s4},
        {R.drawable.city_b04_s1,R.drawable.city_b04_s2,R.drawable.city_b04_s3,R.drawable.city_b04_s4},
        {R.drawable.city_b05_s1,R.drawable.city_b05_s2,R.drawable.city_b05_s3,R.drawable.city_b05_s4},
        {R.drawable.city_b06_s1,R.drawable.city_b06_s2,R.drawable.city_b06_s3,R.drawable.city_b06_s4},
        {R.drawable.city_b07_s1,R.drawable.city_b07_s2,R.drawable.city_b07_s3,R.drawable.city_b07_s4},
        {R.drawable.city_b08_s1,R.drawable.city_b08_s2,R.drawable.city_b08_s3,R.drawable.city_b08_s4},
        {R.drawable.city_b09_s1,R.drawable.city_b09_s2,R.drawable.city_b09_s3,R.drawable.city_b09_s4},
        {R.drawable.city_b10_s1,R.drawable.city_b10_s2,R.drawable.city_b10_s3,R.drawable.city_b10_s4},
        {R.drawable.city_b11_s1,R.drawable.city_b11_s2,R.drawable.city_b11_s3,R.drawable.city_b11_s4}
    };
    static final String[][] STAGE_NAMES = {
        {"Chai Cart","Chai Stall","Chai Café","Chai Chain"},
        {"Kirana Stall","Kirana Shop","Supermarket","Hypermarket"},
        {"Pani Puri Cart","Food Truck","Food Court","Street Food Plaza"},
        {"Dhaba","Family Restaurant","Fine Dining","Restaurant Tower"},
        {"Courier Corner","Scooter Depot","Van Depot","Logistics Hub"},
        {"Handloom Shed","Tailoring Workshop","Textile Factory","Mega Mill"},
        {"Garage Startup","Startup Office","Glass Office","Tech Park"},
        {"Market Arcade","Shopping Complex","Shopping Mall","Mega Mall"},
        {"Rooftop Solar","Solar Field","Solar Farm","Solar Park"},
        {"Small Office","Corporate Building","HQ Tower","Landmark Skyscraper"},
        {"Chemist Shop","Research Lab","Pharma Plant","Biotech Campus"},
        {"EV Garage","Assembly Workshop","EV Factory","Gigafactory"}
    };
    static final int TREE_NEEM = R.drawable.city_tree_neem, TREE_PINK = R.drawable.city_tree_pink, LAMP = R.drawable.city_lamp, BENCH = R.drawable.city_bench,
            AUTO = R.drawable.city_auto, BUS = R.drawable.city_bus, PLANTS = R.drawable.city_plants, MARIGOLD = R.drawable.city_marigold,
            MUNIM = R.drawable.city_munim, SKY_DAY = R.drawable.city_skyday, SKY_NIGHT = R.drawable.city_skynight;

    /** Property art in GameContent.PROPERTY_NAMES order (Pune studio … Mumbai sea-view tower). */
    static final int[] PROPERTIES = {R.drawable.city_prop0, R.drawable.city_prop1, R.drawable.city_prop2, R.drawable.city_prop3, R.drawable.city_prop4};
    /** Luxury art in Luxury.NAME order: 3 cars, 3 homes, 3 jets, 3 yachts. */
    static final int[] LUXURY = {R.drawable.city_lux00, R.drawable.city_lux01, R.drawable.city_lux02, R.drawable.city_lux03, R.drawable.city_lux04, R.drawable.city_lux05,
            R.drawable.city_lux06, R.drawable.city_lux07, R.drawable.city_lux08, R.drawable.city_lux09, R.drawable.city_lux10, R.drawable.city_lux11};
    /** Pedestrians walking toward the viewer's bottom-left (mirrored for the other street direction). */
    static final int[] PEOPLE = {R.drawable.city_person0, R.drawable.city_person1, R.drawable.city_person2, R.drawable.city_person3, R.drawable.city_person4, R.drawable.city_person5, R.drawable.city_person6};
    /** 0 = not built, else 1..4. */
    static int stage(int owned) {
        int s = 0;
        for (int i = 0; i < STAGE_AT.length; i++) if (owned >= STAGE_AT[i]) s = i + 1;
        return s;
    }
    /** Units needed for the next look, or -1 at the final stage. */
    static int nextStageAt(int owned) {
        for (int at : STAGE_AT) if (owned < at) return at;
        return -1;
    }
    static String stageName(int business, int owned) {
        int s = stage(owned);
        return STAGE_NAMES[business][Math.max(0, s - 1)];
    }
    static boolean isNight(int hour) { return hour < 6 || hour >= 19; }
}
