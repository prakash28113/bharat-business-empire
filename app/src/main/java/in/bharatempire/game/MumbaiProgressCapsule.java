package in.bharatempire.game;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Optional protected Mumbai QA checkpoint embedded in a complete save, not a second wallet payout. */
final class MumbaiProgressCapsule {
    static final String KEY="mumbaiDistrictCapsule";
    static final String APPLY_KEY="mumbaiDistrictApplyOnLoad";
    static final String SAVE_VERSION="4";
    private static final int MAX_RECORD_BYTES=10_000;
    private MumbaiProgressCapsule(){}

    static String pack(String record){
        if(record==null||record.length()>MAX_RECORD_BYTES||MumbaiDistrict.read(record)==null)
            throw new IllegalArgumentException("Invalid Mumbai progress");
        byte[] bytes=record.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>MAX_RECORD_BYTES)throw new IllegalArgumentException("Mumbai progress is too large");
        // SaveCodec's Properties format escapes line breaks and covers these
        // exact characters in its outer checksum. No dependency on Android APIs.
        return record;
    }

    static String unpack(Object wire){
        if(!(wire instanceof String))throw new IllegalArgumentException("Unreadable Mumbai progress");
        return pack((String)wire);
    }

    static void includeValidated(Map<String,?> input,Map<String,String> output){
        if(!input.containsKey(KEY)){
            if(input.containsKey(APPLY_KEY))throw new IllegalArgumentException("No district to apply");
            return;
        }
        Object wire=input.get(KEY);
        unpack(wire);
        output.put(KEY,(String)wire);
        if(input.containsKey(APPLY_KEY)){
            if(!"1".equals(input.get(APPLY_KEY)))throw new IllegalArgumentException("Invalid restore marker");
            output.put(APPLY_KEY,"1");
        }
    }

    /** A legacy-only candidate cannot silently replace a complete acknowledged cloud revision. */
    static boolean doesNotOmitDistrict(Map<String,String> candidate,Map<String,String> previous){
        return previous==null||!previous.containsKey(KEY)||(candidate!=null&&candidate.containsKey(KEY));
    }

    /** Until the cloud chooser can show both districts, never pick between diverging district records. */
    static boolean compatibleDistrictCopies(Map<String,String> first,Map<String,String> second){
        return first==null||second==null||!first.containsKey(KEY)||!second.containsKey(KEY)
                ||java.util.Objects.equals(first.get(KEY),second.get(KEY));
    }

    /** Captures exactly the two district checkpoints shown for an explicit whole-save choice. */
    static final class RestoreChoice {
        private final String before,selected;
        RestoreChoice(Map<String,String> local,Map<String,String> cloud){
            before=local.get(KEY);selected=cloud.get(KEY);
            if(before==null||selected==null||before.equals(selected))
                throw new IllegalArgumentException("No distinct districts to choose");
            unpack(before);unpack(selected);
        }
        boolean matches(Map<String,String> local,Map<String,String> cloud){
            return before.equals(local.get(KEY))&&selected.equals(cloud.get(KEY));
        }
    }

    /** A deliberately selected legacy-only restore never erases a separate local district. */
    static void keepLocalIfOmitted(Map<String,String> local,Map<String,String> restored){
        if(local.containsKey(KEY)&&!restored.containsKey(KEY))restored.put(KEY,local.get(KEY));
    }
}
