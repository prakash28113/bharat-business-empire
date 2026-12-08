package in.bharatempire.game;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Optional protected Mumbai QA checkpoint embedded in a complete save, not a second wallet payout. */
final class MumbaiProgressCapsule {
    static final String KEY="mumbaiDistrictCapsule";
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
        if(!input.containsKey(KEY))return;
        Object wire=input.get(KEY);
        unpack(wire);
        output.put(KEY,(String)wire);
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

    /** A deliberately selected legacy-only restore never erases a separate local district. */
    static void keepLocalIfOmitted(Map<String,String> local,Map<String,String> restored){
        if(local.containsKey(KEY)&&!restored.containsKey(KEY))restored.put(KEY,local.get(KEY));
    }
}
