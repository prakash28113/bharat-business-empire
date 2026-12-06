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
    /** Map art: one painted building per business for the early stages (a: stages 1-2) and one for the late stages (b: stages 3-4), drawn without a plinth. */
    static final int[][] GEN = {
        {R.drawable.city_g00_a, R.drawable.city_g00_b},
        {R.drawable.city_g01_a, R.drawable.city_g01_b},
        {R.drawable.city_g02_a, R.drawable.city_g02_b},
        {R.drawable.city_g03_a, R.drawable.city_g03_b},
        {R.drawable.city_g04_a, R.drawable.city_g04_b},
        {R.drawable.city_g05_a, R.drawable.city_g05_b},
        {R.drawable.city_g06_a, R.drawable.city_g06_b},
        {R.drawable.city_g07_a, R.drawable.city_g07_b},
        {R.drawable.city_g08_a, R.drawable.city_g08_b},
        {R.drawable.city_g09_a, R.drawable.city_g09_b},
        {R.drawable.city_g10_a, R.drawable.city_g10_b},
        {R.drawable.city_g11_a, R.drawable.city_g11_b}
    };
    /** Fine-dining look for the Dhaba's stage 3 (business 3). */
    static final int GEN_DHABA_MID = R.drawable.city_g03_m;
    private static final float[] GEN_SCALE = {.72f, 1f, .86f, 1f};
    /** Per-business fit: the Food Truck art is wider than its plot (it spilled onto the road), so it is drawn smaller. */
    private static final float[] FIT = {1f, 1f, .52f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f};
    /** Per-business nudge of the art inside its plot, as a fraction of the plot width: {right, up}. */
    static final float[][] NUDGE = {{0,0},{0,0},{.05f,.10f},{0,0},{0,0},{0,0},{0,0},{0,0},{0,0},{0,0},{0,0},{0,0}};
    /** Plot anchors for the geometry-pass sprites: the plot's front tip as {x, y} in the stored bitmap, which is 300 px per plot width. null = the older centred drawing. */
    static final float[][][] ANCH = {
        {{134.5f,342.5f}, {81.3f,273.7f}},
        {{109.4f,298.6f}, {123.3f,233.9f}},
        {null, {117.5f,248.3f}},
        {{106.4f,278.9f}, {86.2f,420.3f}},
        {{118.8f,266.5f}, {123.9f,185.1f}},
        {{114.8f,275.4f}, {102.0f,273.4f}},
        {{83.3f,271.5f}, {124.6f,274.3f}},
        {{124.9f,331.0f}, {105.8f,228.9f}},
        {{109.5f,210.6f}, {126.3f,251.7f}},
        {{107.2f,378.7f}, {113.0f,466.8f}},
        {{102.3f,239.1f}, {118.4f,211.8f}},
        {{90.7f,210.9f}, {124.6f,210.1f}}
    };
    static final float[] ANCH_DHABA_MID = {111.3f, 268.5f};
    static final float ANCH_W = 300f;
    static float[] anchor(int business, int stage) { return business == 3 && stage == 3 ? ANCH_DHABA_MID : ANCH[business][stage <= 2 ? 0 : 1]; }
    static int genSprite(int business, int stage) { return business == 3 && stage == 3 ? GEN_DHABA_MID : GEN[business][stage <= 2 ? 0 : 1]; }
    static float genScale(int business, int stage) { return (business == 3 && stage == 3 ? 1f : GEN_SCALE[stage - 1]) * FIT[business]; }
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
            AUTO = R.drawable.city_auto, BUS = R.drawable.city_bus, AUTO_REAR = R.drawable.city_auto_rear, BUS_REAR = R.drawable.city_bus_rear, PLANTS = R.drawable.city_plants, MARIGOLD = R.drawable.city_marigold,
            MUNIM = R.drawable.city_munim, MUNIM_CHEER = R.drawable.munim_cheer, SKY_DAY = R.drawable.city_skyday, SKY_NIGHT = R.drawable.city_skynight, MAP_MUMBAI = R.drawable.city_map_mumbai;

    /** Property art in GameContent.PROPERTY_NAMES order (Pune studio … Mumbai sea-view tower). */
    static final int[] PROPERTIES = {R.drawable.city_prop0, R.drawable.city_prop1, R.drawable.city_prop2, R.drawable.city_prop3, R.drawable.city_prop4, R.drawable.city_prop5, R.drawable.city_prop6, R.drawable.city_prop7};
    /** Luxury art in Luxury.NAME order: 3 cars, 3 homes, 3 jets, 3 yachts. */
    static final int[] LUXURY = {R.drawable.city_lux00, R.drawable.city_lux01, R.drawable.city_lux02, R.drawable.city_lux03, R.drawable.city_lux04, R.drawable.city_lux05,
            R.drawable.city_lux06, R.drawable.city_lux07, R.drawable.city_lux08, R.drawable.city_lux09, R.drawable.city_lux10, R.drawable.city_lux11};
    /** Pedestrians walking toward the viewer's bottom-left (mirrored for the other street direction). */
    /** v0.9 original art: headquarters evolution (5 stages), sector company art, festival decorations. */
    static final int[] HQ = {R.drawable.city_hq1, R.drawable.city_hq2, R.drawable.city_hq3, R.drawable.city_hq4, R.drawable.city_hq5};
    static final int FEST_TORAN = R.drawable.fest_toran, FEST_DIYAS = R.drawable.fest_diyas, FEST_LANTERN = R.drawable.fest_lantern, FEST_RANGOLI = R.drawable.fest_rangoli, FEST_STALL = R.drawable.fest_stall, EXCHANGE = R.drawable.sec_exchange;
    static final String[] SECTORS = {"Technology", "Automotive", "Energy", "Retail", "Banking", "Pharma", "Logistics", "Food & FMCG", "Telecom & Media", "Infrastructure", "Real estate", "Metals", "Travel", "Chemicals", "Textiles", "Agriculture", "Education"};
    static final int[] SECTOR_ART = {R.drawable.sec_technology, R.drawable.sec_automotive, R.drawable.sec_energy, R.drawable.sec_retail, R.drawable.sec_banking, R.drawable.sec_pharma, R.drawable.sec_logistics, R.drawable.sec_food, R.drawable.sec_telecom, R.drawable.sec_infrastructure, R.drawable.sec_realestate, R.drawable.sec_metals, R.drawable.sec_travel, R.drawable.sec_chemicals, R.drawable.sec_textiles, R.drawable.sec_agriculture, R.drawable.sec_education};
    static final int[] SECTOR_COLOR = {0xff4f46e5, 0xffe2475a, 0xff22a35a, 0xffff8a3d, 0xff3d7bff, 0xff10b981, 0xff0ea5e9, 0xfff59e0b, 0xff8a5cf6, 0xff78716c, 0xffd97706, 0xff64748b, 0xff06b6d4, 0xffa855f7, 0xffec4899, 0xff65a30d, 0xffef4444};
    /** Illustrated UI icons (v0.9 board review): one art style for dock, Empire and Shop. */
    static int icon(String name) { switch (name) { case "munim_worried": return R.drawable.munim_worried; case "munim_think": return R.drawable.munim_think; case "munim_cheer": return R.drawable.munim_cheer; case "ic_hustles": return R.drawable.ic_hustles; case "ic_earn": return R.drawable.ic_earn; case "ic_missions": return R.drawable.ic_missions; case "ic_shop": return R.drawable.ic_shop; case "ic_taxes": return R.drawable.ic_taxes; case "ic_bank": return R.drawable.ic_bank; case "ic_luxury": return R.drawable.ic_luxury; case "ic_licences": return R.drawable.ic_licences; case "ic_gift": return R.drawable.ic_gift; case "ic_starter": return R.drawable.ic_starter; case "ic_pass": return R.drawable.ic_pass; case "ic_income2x": return R.drawable.ic_income2x; case "ic_noads": return R.drawable.ic_noads; case "ic_tijori_s": return R.drawable.ic_tijori_s; case "ic_tijori_m": return R.drawable.ic_tijori_m; case "ic_tijori_l": return R.drawable.ic_tijori_l; case "ic_skips": return R.drawable.ic_skips; case "ic_festival": return R.drawable.ic_festival; case "munim_head": return R.drawable.munim_head; default: return R.drawable.ic_gift; } }
    static int sectorIndex(String sector) { for (int i = 0; i < SECTORS.length; i++) if (SECTORS[i].equals(sector)) return i; return 0; }
    /** Wide map decor: three house looks and the shopping complex (generated art). */
    static final int[] HOMES = {R.drawable.city_home0, R.drawable.city_home1, R.drawable.city_home2};
    static final int MALL = R.drawable.city_mall;
    static final int[] PEOPLE = {R.drawable.city_person0, R.drawable.city_person1, R.drawable.city_person2, R.drawable.city_person3, R.drawable.city_person4, R.drawable.city_person5, R.drawable.city_person6};
    /** Visible bounds {xMin, xMax, yMin, yMax} (fractions of the bitmap) of each pedestrian: the sprites have uneven transparent margins, so drawing uses these to put the feet on the ground point and make every person the same height. */
    static final float[][] PEOPLE_BOX = {{0.010f,1.000f,0.011f,1.000f}, {0.384f,1.000f,0.006f,1.000f}, {0.350f,1.000f,0.006f,1.000f}, {0.393f,0.994f,0.011f,1.000f}, {0.360f,1.000f,0.106f,0.994f}, {0.329f,1.000f,0.100f,0.994f}, {0.406f,0.993f,0.161f,0.994f}};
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
