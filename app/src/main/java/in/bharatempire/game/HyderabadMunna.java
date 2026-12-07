package in.bharatempire.game;

/** Local, read-only tips. Nothing leaves the device and it never moves in-game money. */
final class HyderabadMunna {
    static final String[] LANGUAGES = {"English","తెలుగు","हिन्दी","Hinglish"};
    enum Tip { BUILD, GATE, CONSTRUCTION, CLOSED, TAX, LOAN, LICENCE, SUPPLIES, MILESTONE, RUNNING }
    private static final String[][] TIPS = {
        {"This plot is ready. Tap Build when your Hyderabad wallet has enough.",
         "ఈ స్థలం సిద్ధంగా ఉంది. హైదరాబాద్ ఖాతాలో సరిపడా డబ్బు ఉంటే నిర్మాణం మొదలుపెట్టు.",
         "यह प्लॉट तैयार है। हैदराबाद के वॉलेट में पर्याप्त पैसे हों तो निर्माण शुरू करो।",
         "Plot ready hai. Hyderabad wallet mein paise hain toh Build dabao."},
        {"Get the previous shop to level 5 first. One shop at a time, boss!",
         "ముందు మునుపటి దుకాణాన్ని 5వ స్థాయికి తీసుకెళ్లు. ఒక్కో దుకాణంతో మొదలుపెడదాం!",
         "पहले पिछली दुकान को लेवल 5 तक पहुँचाओ। एक दुकान से शुरुआत करो, बॉस!",
         "Pehle pichhli dukaan ko level 5 tak le jao. Ek dukaan ek baar, boss!"},
        {"Construction is underway. Wait, or use a construction credit if you have one.",
         "నిర్మాణం జరుగుతోంది. వేచి ఉండు లేదా నిర్మాణ క్రెడిట్ ఉంటే వాడు.",
         "निर्माण चल रहा है। इंतज़ार करो, या निर्माण क्रेडिट हो तो इस्तेमाल करो।",
         "Construction chal raha hai. Ruko, ya credit hai toh use kar lo."},
        {"You paused this shop. Reopen it when you want sales to resume.",
         "ఈ దుకాణాన్ని తాత్కాలికంగా మూసావు. అమ్మకాలు మొదలవ్వాలంటే మళ్లీ తెరువు.",
         "तुमने यह दुकान रोकी है। बिक्री फिर शुरू करने के लिए इसे खोलो।",
         "Dukaan tumne pause ki thi. Sales chahiye toh Reopen dabao."},
        {"A practice tax bill is overdue. Open Loans and taxes to check what’s due.",
         "పరీక్ష పన్ను బిల్లు గడువు దాటింది. బకాయి కోసం రుణాలు, పన్నుల పేజీ చూడు.",
         "अभ्यास टैक्स बिल की तारीख निकल गई है। बकाया देखने के लिए ऋण और टैक्स खोलो।",
         "Practice tax ki due date nikal gayi. Loans and taxes mein baki rakam dekho."},
        {"Missed practice loan payments blocked this shop. Check the balance under Loans and taxes.",
         "పరీక్ష రుణ వాయిదాలు చెల్లించకపోవడంతో దుకాణం ఆగింది. రుణాలు, పన్నుల పేజీలో బకాయి చూడు.",
         "अभ्यास ऋण की किस्तें छूटने से दुकान रुकी है। ऋण और टैक्स में बकाया देखो।",
         "Practice loan ki payments miss hui hain. Loans and taxes mein balance dekho."},
        {"This shop has reached its licence gate. Check the test quote under Business licences.",
         "ఈ దుకాణానికి ఇప్పుడు లైసెన్స్ కావాలి. వ్యాపార లైసెన్సుల పేజీలో పరీక్ష ధర చూడు.",
         "इस दुकान को अब लाइसेंस चाहिए। बिज़नेस लाइसेंस में अभ्यास कीमत देखो।",
         "Ab licence chahiye, boss. Business licences mein test quote dekho."},
        {"No supplies, no sales. Restock this shop before expecting income.",
         "సరుకు లేకపోతే అమ్మకాలు లేవు. ఆదాయం కోసం ముందు సరుకు తెప్పించు.",
         "सामान नहीं, तो बिक्री नहीं। कमाई के लिए पहले दुकान का स्टॉक भरो।",
         "Stock nahi, sales nahi. Kamai chahiye toh pehle restock karo."},
        {"A local mission reward is ready. Claim it from the district board.",
         "స్థానిక మిషన్ బహుమతి సిద్ధంగా ఉంది. జిల్లా బోర్డు నుంచి తీసుకో.",
         "स्थानीय मिशन का इनाम तैयार है। डिस्ट्रिक्ट बोर्ड से ले लो।",
         "Local mission ka reward ready hai. District board se claim kar lo."},
        {"Sales are running. Keep supplies topped up and watch for the next upgrade.",
         "అమ్మకాలు జరుగుతున్నాయి. సరుకు చూసుకుంటూ తర్వాతి అప్‌గ్రేడ్‌కు సిద్ధమవ్వు.",
         "बिक्री जारी है। स्टॉक पर नज़र रखो और अगले अपग्रेड की तैयारी करो।",
         "Sales chal rahi hain. Stock sambhalo aur agla upgrade plan karo."}
    };
    static Tip choose(RegionalDistrict d, int plot) {
        RegionalDistrict.Shop s=d.shops[plot];
        if(s.target>0)return Tip.CONSTRUCTION;
        if(s.level==0)return d.eligible(plot)?Tip.BUILD:Tip.GATE;
        if(d.isClosed(plot))return Tip.CLOSED;
        if(d.taxLocked(plot))return Tip.TAX;
        if(d.loanLocked(plot))return Tip.LOAN;
        if(d.licenseLocked(plot))return Tip.LICENCE;
        for(int i=0;i<HyderabadQaMissions.TITLES.length;i++)
            if(d.missions.complete(d,i)&&!d.missions.claimed(i))return Tip.MILESTONE;
        return s.stock==0?Tip.SUPPLIES:Tip.RUNNING;
    }
    static String text(Tip tip,int language) {
        return TIPS[tip.ordinal()][language>=0&&language<LANGUAGES.length?language:0];
    }
    private HyderabadMunna(){}
}
