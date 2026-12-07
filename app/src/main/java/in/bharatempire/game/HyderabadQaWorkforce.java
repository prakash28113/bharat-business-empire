package in.bharatempire.game;

/** Test-only policy, visibly separate from the approved production economy. */
final class HyderabadQaWorkforce {
    private static final long[] SAMPLE_LICENSE_RUPEES={
        150,308,630,1292,2649,5431,11133,22823,46787,95913,196621,403073,
        826300,1693914,3472524,7118675,14593284
    };
    private static final int[] SAMPLE_CAPACITY={1,1,1,2,2,2,3,3,3,4};
    private static final String[][] ROLES={
        {"Tea maker","Counter attendant"},{"Produce sorter","Vendor"},{"Cashier","Stock clerk"},
        {"Chef","Server"},{"Sales associate","Tailor"},{"Stylist","Receptionist"},
        {"Trainer","Attendant"},{"Pharmacist","Assistant"},{"Receptionist","Housekeeper"},
        {"Projection technician","Usher"},{"Facility manager","Security attendant"},
        {"Doctor","Nurse"},{"Machine operator","Supervisor"},{"Developer","Analyst"},
        {"Teller","Loan officer"},{"Research scientist","Lab technician"},
        {"Assembly technician","Engineer"}
    };
    private HyderabadQaWorkforce(){}
    static int lockLevel(int plot){return plot==0?8:3;}
    static int firstWarning(int plot){return plot==0?6:1;}
    static int capacity(int level){return level<=0?0:SAMPLE_CAPACITY[level-1];}
    static long licenseQuote(int plot){return SAMPLE_LICENSE_RUPEES[plot]*100;}
    static String role(int plot,int slot){return ROLES[plot][slot%2];}
    static long charge(long baseRate,int staffLevel){return Math.max(1000L,baseRate*(120+staffLevel*30L));}
    static long contribution(long baseRate,int staffLevel){return baseRate*(2L*staffLevel)/100;}
}
