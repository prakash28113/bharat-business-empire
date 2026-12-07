package in.bharatempire.game;

/** Localized outer UI only. Locale IDs never change game data, currency rules, or navigation IDs. */
final class ShellLanguage {
    enum Language {
        EN("en","English"), TE("te","తెలుగు"), HI("hi","हिन्दी"), HINGLISH("hi-latn","Hinglish");
        final String id, label;
        Language(String id,String label){this.id=id;this.label=label;}
        static Language parse(String saved){
            for(Language l:values())if(l.id.equals(saved))return l;
            return EN;
        }
    }
    enum Key {
        BUSINESSES("Businesses","వ్యాపారాలు","व्यवसाय","Businesses"),
        MY_EMPIRE("My Empire","నా సామ్రాజ్యం","मेरा साम्राज्य","Meri Empire"),
        MENU("Menu","మెనూ","मेनू","Menu"),
        NET_WORTH("NET WORTH","నికర సంపద","कुल संपत्ति","NET WORTH"),
        NET_WORTH_DETAIL("Net Worth","నికర సంపద","कुल संपत्ति","Net worth"),
        CASH("Cash","నగదు","नकद","Cash"),
        SAVINGS("Bank savings","బ్యాంక్ పొదుపు","बैंक बचत","Bank savings"),
        LOANS_DUE("Loans due","చెల్లించాల్సిన రుణాలు","बकाया ऋण","Loan baki"),
        TAX_DUE("Tax bills due","చెల్లించాల్సిన పన్నులు","बकाया कर बिल","Tax baki"),
        BANK("Bank","బ్యాంక్","बैंक","Bank"),
        STOCKS("Stocks","షేర్లు","शेयर","Stocks"),
        REAL_ESTATE("Real Estate","స్థిరాస్తి","अचल संपत्ति","Property"),
        LUXURIES("Luxuries","విలాస వస్తువులు","लग्ज़री","Luxuries"),
        MISSIONS("Missions","లక్ష్యాలు","मिशन","Missions"),
        STORE("Store","దుకాణం","स्टोर","Store"),
        LICENCES("Business Licenses","వ్యాపార లైసెన్సులు","व्यवसाय लाइसेंस","Business Licenses"),
        CRYPTO("Cryptocurrency","క్రిప్టోకరెన్సీ","क्रिप्टोकरेंसी","Crypto"),
        TAXES("Taxes","పన్నులు","कर","Tax"),
        MENU_SUB("Run your businesses and manage your empire.","మీ వ్యాపారాలను నడపండి, మీ సామ్రాజ్యాన్ని చూసుకోండి.","अपने व्यवसाय चलाएँ और अपना साम्राज्य सँभालें।","Apne businesses chalao aur empire sambhalo."),
        COMING_SOON("Coming soon","త్వరలో","जल्द आएगा","Jald aa raha hai"),
        LOCKED("Locked","ఇంకా తెరవలేదు","अभी बंद","Abhi locked"),
        SELECTED("Selected","ఎంచుకున్నారు","चुना गया","Selected"),
        OPEN_FIRST("Open your first business","మీ తొలి వ్యాపారాన్ని ప్రారంభించండి","अपना पहला व्यवसाय शुरू करें","Pehla business kholo"),
        ONE_LAKH("Unlocks at ₹1 lakh net worth","నికర సంపద ₹1 లక్షకు చేరితే తెరుచుకుంటుంది","₹1 लाख की कुल संपत्ति पर खुलेगा","₹1 lakh net worth par khulega"),
        TEN_LAKH("Unlocks at ₹10 lakh net worth","నికర సంపద ₹10 లక్షలకు చేరితే తెరుచుకుంటుంది","₹10 लाख की कुल संपत्ति पर खुलेगा","₹10 lakh net worth par khulega"),
        CRYPTO_OFF("Cryptocurrency is not available in this build","ఈ వెర్షన్‌లో క్రిప్టోకరెన్సీ లేదు","इस बिल्ड में क्रिप्टोकरेंसी उपलब्ध नहीं है","Is build mein crypto nahi hai"),
        SETTINGS("Settings","సెట్టింగ్‌లు","सेटिंग्स","Settings"),
        BACK("Back to empire","సామ్రాజ్యానికి తిరిగి వెళ్లండి","साम्राज्य पर वापस","Empire par wapas"),
        LANGUAGE("Display language","ప్రదర్శన భాష","दिखाने की भाषा","Display language"),
        LANGUAGE_SCOPE("Applies to navigation, the main menu and selected settings. Other screens still use English.","నావిగేషన్, ప్రధాన మెనూ, కొన్ని సెట్టింగ్‌లకు వర్తిస్తుంది. ఇతర తెరలు ఆంగ్లంలో ఉంటాయి.","नेविगेशन, मुख्य मेनू और कुछ सेटिंग्स पर लागू है। बाकी स्क्रीन अंग्रेज़ी में हैं।","Navigation, main menu aur kuch settings par lagu hoti hai. Baaki screens English mein hain."),
        CANCEL("Cancel","రద్దు చేయండి","रद्द करें","Cancel"),
        GAME("GAME","గేమ్","गेम","GAME"),
        SFX("Sound effects","శబ్ద ప్రభావాలు","ध्वनि प्रभाव","Sound effects"),
        SFX_SUB("Coins, purchases and milestones","నాణేలు, కొనుగోళ్లు, మైలురాళ్లు","सिक्के, खरीदारी और उपलब्धियाँ","Coins, kharidari aur milestones"),
        MUSIC("Music","సంగీతం","संगीत","Music"),
        MUSIC_SUB("Background music","నేపథ్య సంగీతం","पृष्ठभूमि संगीत","Background music"),
        AMBIENCE("City ambience","నగర పరిసర శబ్దాలు","शहर की परिवेश ध्वनि","Shehar ki awaazein"),
        AMBIENCE_SUB("Soft street sounds","మృదువైన వీధి శబ్దాలు","सड़क की हल्की आवाज़ें","Sadak ki halki awaazein"),
        HAPTICS("Haptics","స్పర్శ స్పందన","कंपन","Vibration"),
        HAPTICS_SUB("A light buzz on taps","తాకినప్పుడు స్వల్ప కంపనం","टैप करने पर हल्का कंपन","Tap par halka vibration"),
        REMINDERS("Reminders","రిమైండర్‌లు","रिमाइंडर","Reminders"),
        REMINDERS_SUB("Full tijori, daily gift, tax bills, loans, festivals","నిండిన తిజోరీ, రోజువారీ బహుమతి, పన్ను బిల్లులు, రుణాలు, పండుగలు","भरी तिजोरी, दैनिक उपहार, कर बिल, ऋण, त्योहार","Bhari tijori, daily gift, tax bills, loans aur festivals"),
        MOTION("Reduce motion","కదలికలను తగ్గించండి","गति कम करें","Motion kam rakho"),
        MOTION_SUB("Fewer celebrations and no camera moves","తక్కువ సంబరాలు, కెమెరా కదలికలు ఉండవు","कम उत्सव और कैमरा नहीं हिलेगा","Kam celebrations, camera move nahi karega"),
        POWER("Battery saver graphics","బ్యాటరీ ఆదా గ్రాఫిక్స్","बैटरी बचाने वाले ग्राफ़िक्स","Battery saver graphics"),
        POWER_SUB("Fewer people, 20 fps city; on automatically in power saver","తక్కువ మంది, నగరం 20 fps; పవర్ సేవర్‌లో స్వయంగా ఆన్ అవుతుంది","कम लोग, शहर 20 fps पर; पावर सेवर में अपने आप चालू","Kam log, shehar 20 fps par; power saver mein apne aap on"),
        APPEARANCE("APPEARANCE","రూపం","दिखावट","LOOK"),
        SYSTEM("System","సిస్టమ్","सिस्टम","System"),
        LIGHT("Light","లైట్","हल्का","Light"),
        DARK("Dark","డార్క్","गहरा","Dark"),
        ABOUT("ABOUT","గురించి","जानकारी","ABOUT"),
        HELP("HELP & LEGAL","సహాయం, చట్టపరమైన సమాచారం","मदद और कानूनी जानकारी","HELP AUR LEGAL");
        private final String[] words;
        Key(String en,String te,String hi,String hinglish){words=new String[]{en,te,hi,hinglish};}
        String in(Language language){return words[(language==null?Language.EN:language).ordinal()];}
    }
    private ShellLanguage(){}
}
