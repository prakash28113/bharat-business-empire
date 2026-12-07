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
        CLOUD_HEADING("CLOUD SAVE","క్లౌడ్ సేవ్","क्लाउड सेव","Cloud save"),
        CLOUD_UNAVAILABLE("Cloud save works in the Play Store version of the game.","క్లౌడ్ సేవ్ గేమ్ యొక్క ప్లే స్టోర్ వెర్షన్‌లో పనిచేస్తుంది.","क्लाउड सेव गेम के Play Store संस्करण में काम करता है।","Cloud save game ke Play Store version mein kaam karta hai."),
        BACKUP_PAUSED("Cloud backup is paused on this phone. Your local progress is still saved.","ఈ ఫోన్‌లో క్లౌడ్ బ్యాకప్ నిలిపివేశారు. ఈ ఫోన్‌లో మీ ఆట పురోగతి ఇంకా సేవ్ అవుతోంది.","इस फ़ोन पर क्लाउड बैकअप रुका है। इस फ़ोन पर आपकी प्रगति अब भी सेव हो रही है।","Is phone par cloud backup paused hai. Yahan aapki progress ab bhi save hoti hai."),
        BACKUP_SIGNED_IN("Signed in to Google Play Games. Your progress can be backed up and restored on a new phone.","Google Play Gamesలో సైన్ ఇన్ అయ్యారు. మీ పురోగతిని బ్యాకప్ చేసి కొత్త ఫోన్‌లో తిరిగి పొందవచ్చు.","Google Play Games में साइन इन है। आप अपनी प्रगति का बैकअप लेकर नए फ़ोन पर वापस पा सकते हैं।","Google Play Games mein sign in hai. Progress ka backup le sakte hain aur naye phone par restore kar sakte hain."),
        BACKUP_SIGN_IN_HINT("Sign in with Google Play Games to back up your progress and restore it on a new phone. Playing without signing in is fine.","పురోగతిని బ్యాకప్ చేసి కొత్త ఫోన్‌లో తిరిగి పొందడానికి Google Play Gamesలో సైన్ ఇన్ చేయండి. సైన్ ఇన్ చేయకుండానూ ఆడవచ్చు.","प्रगति का बैकअप लेकर नए फ़ोन पर वापस पाने के लिए Google Play Games में साइन इन करें। बिना साइन इन किए भी खेल सकते हैं।","Progress ka backup lekar naye phone par restore karne ke liye Google Play Games mein sign in karein. Bina sign in ke bhi khel sakte hain."),
        BACKUP_SIGN_IN("SIGN IN WITH GOOGLE","GOOGLEతో సైన్ ఇన్ చేయండి","GOOGLE से साइन इन करें","Google se sign in"),
        BACKUP_SYNC("SYNC NOW","ఇప్పుడే సమకాలీకరించండి","अभी सिंक करें","Abhi sync karein"),
        BACKUP_RESUME("RESUME CLOUD BACKUP","క్లౌడ్ బ్యాకప్‌ను కొనసాగించండి","क्लाउड बैकअप फिर चालू करें","Cloud backup phir chalu karein"),
        BACKUP_PAUSE("PAUSE CLOUD BACKUP","క్లౌడ్ బ్యాకప్‌ను నిలిపివేయండి","क्लाउड बैकअप रोकें","Cloud backup pause karein"),
        BACKUP_DELETE("DELETE PLAY GAMES BACKUP","PLAY GAMES బ్యాకప్‌ను తొలగించండి","PLAY GAMES बैकअप हटाएँ","Play Games backup delete karein"),
        BACKUP_WAIT("Wait for the current cloud action to finish","ప్రస్తుత క్లౌడ్ పని పూర్తయ్యే వరకు వేచి ఉండండి","मौजूदा क्लाउड कार्रवाई पूरी होने तक रुकें","Cloud ka abhi jo kaam chal raha hai, use poora hone dein"),
        BACKUP_SETTING_FAILED("Could not save the backup setting","బ్యాకప్ సెట్టింగ్‌ను సేవ్ చేయలేకపోయాం","बैकअप सेटिंग सेव नहीं हो सकी","Backup setting save nahi hui"),
        BACKUP_NOT_FOUND("No Play Games backup found. You can pause future backups in Settings.","Play Games బ్యాకప్ కనిపించలేదు. సెట్టింగ్‌లలో భవిష్యత్తు బ్యాకప్‌లను నిలిపివేయవచ్చు.","Play Games बैकअप नहीं मिला। आगे के बैकअप सेटिंग्स में रोक सकते हैं।","Play Games backup nahi mila. Settings mein aage ke backups pause kar sakte hain."),
        BACKUP_DELETE_QUESTION("Delete Play Games backup?","Play Games బ్యాకప్‌ను తొలగించాలా?","Play Games बैकअप हटाएँ?","Play Games backup delete karein?"),
        BACKUP_DATE("Backup last saved %s.","చివరి బ్యాకప్: %s.","आखिरी बैकअप: %s।","Aakhri backup: %s."),
        BACKUP_DELETE_DETAILS("This deletes the Gully Tycoon backup for the currently signed-in Play Games player and pauses backup on this phone. It does not erase local progress, Android backups, purchases or your Google account. Pause backup on your other phones first so they do not recreate it.","ఇది ప్రస్తుతం సైన్ ఇన్ చేసిన Play Games ఆటగాడి Gully Tycoon బ్యాకప్‌ను తొలగిస్తుంది. ఈ ఫోన్‌లో బ్యాకప్ నిలిచిపోతుంది. ఈ ఫోన్‌లోని పురోగతి, Android బ్యాకప్‌లు, కొనుగోళ్లు, Google ఖాతా తొలగవు. ఇతర ఫోన్‌లు మళ్లీ బ్యాకప్ చేయకుండా వాటిలో ముందే బ్యాకప్ నిలిపివేయండి.","इससे अभी साइन इन किए गए Play Games खिलाड़ी का Gully Tycoon बैकअप हटेगा और इस फ़ोन पर बैकअप रुकेगा। इस फ़ोन की प्रगति, Android बैकअप, खरीदारी और Google खाता नहीं मिटेंगे। अपने दूसरे फ़ोन पर पहले बैकअप रोकें ताकि वे इसे दोबारा न बनाएँ।","Isse abhi sign in kiye hue Play Games player ka Gully Tycoon backup delete hoga aur is phone par backup pause hoga. Local progress, Android backups, purchases aur Google account nahi mitenge. Pehle apne doosre phones par backup pause karein taaki woh ise dobara na bana dein."),
        BACKUP_DELETE_CONFIRM("Delete backup","బ్యాకప్ తొలగించండి","बैकअप हटाएँ","Backup delete karein"),
        BACKUP_PAUSE_FAILED("Could not pause backups. No deletion was requested.","బ్యాకప్‌లను నిలిపివేయలేకపోయాం. తొలగింపు కోరలేదు.","बैकअप नहीं रुक सका। हटाने का अनुरोध नहीं किया गया।","Backups pause nahi hue. Delete request nahi bheji gayi."),
        BACKUP_DELETED("Play Games backup deleted. Local progress is unchanged.","Play Games బ్యాకప్ తొలగించాం. ఈ ఫోన్‌లోని పురోగతి మారలేదు.","Play Games बैकअप हट गया। इस फ़ोन की प्रगति नहीं बदली।","Play Games backup delete ho gaya. Local progress waise hi hai."),
        BACKUP_NOT_CONFIRMED("Deletion was not confirmed. Backup is still paused here.","తొలగింపు నిర్ధారించబడలేదు. ఈ ఫోన్‌లో బ్యాకప్ ఇంకా నిలిచే ఉంది.","हटाने की पुष्टि नहीं हुई। इस फ़ोन पर बैकअप अब भी रुका है।","Deletion confirm nahi hui. Is phone par backup ab bhi paused hai."),
        BACKUP_LOOKUP_FAILED("Could not check the Play Games backup. No deletion was requested.","Play Games బ్యాకప్‌ను తనిఖీ చేయలేకపోయాం. తొలగింపు కోరలేదు.","Play Games बैकअप की जाँच नहीं हो सकी। हटाने का अनुरोध नहीं किया गया।","Play Games backup check nahi ho saka. Delete request nahi bheji gayi."),
        HELP("HELP & LEGAL","సహాయం, చట్టపరమైన సమాచారం","मदद और कानूनी जानकारी","HELP AUR LEGAL");
        private final String[] words;
        Key(String en,String te,String hi,String hinglish){words=new String[]{en,te,hi,hinglish};}
        String in(Language language){return words[(language==null?Language.EN:language).ordinal()];}
    }
    private ShellLanguage(){}
}
