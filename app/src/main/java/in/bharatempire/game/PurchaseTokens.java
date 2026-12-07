package in.bharatempire.game;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Compact receipt deduplication keys. Accepts legacy literal entries without storing new opaque Play tokens. */
final class PurchaseTokens {
    private static final char[] HEX="0123456789abcdef".toCharArray();
    private PurchaseTokens(){}
    static boolean valid(String token){return token!=null&&!token.isEmpty()&&token.length()<=8000;}
    private static String key(String token){
        try{
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder b=new StringBuilder("h_");
            for(byte x:digest){b.append(HEX[(x&255)>>>4]).append(HEX[x&15]);}
            return b.toString();
        }catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    static boolean seen(String ledger,String token){
        if(!valid(token)||ledger==null||ledger.isEmpty())return false;
        return (token.indexOf('|')<0&&ledger.contains("|"+token+"|"))||ledger.contains("|"+key(token)+"|");
    }
    /** Raw keys from build 20 and their digest keys represent the same paid receipt. */
    private static java.util.Set<String> identities(String ledger){
        java.util.Set<String> ids=new java.util.HashSet<>();
        for(String part:SaveCodec.cleanTokens(ledger).split("\\|")){
            if(!valid(part))continue;
            ids.add(part.matches("h_[0-9a-f]{64}")?part:key(part));
        }
        return ids;
    }
    static boolean covers(String retained,String replaced){return identities(retained).containsAll(identities(replaced));}

    static String append(String ledger,String token){
        if(!valid(token))throw new IllegalArgumentException("Invalid purchase receipt");
        String normalized=SaveCodec.cleanTokens(ledger);
        if(seen(normalized,token))return normalized;
        if(normalized.isEmpty()||normalized.charAt(normalized.length()-1)!='|')normalized+="|";
        return SaveCodec.cleanTokens(normalized+key(token)+"|");
    }
}
