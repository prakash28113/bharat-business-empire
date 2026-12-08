import java.io.InputStream;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.jar.JarFile;

/** Offline JAR verification. Never loads a private key or uploads a file. */
public final class VerifyBundleSigner {
    public static void main(String[] args) throws Exception {
        String fingerprint=null;
        HashSet<String> names=new HashSet<>();
        try(JarFile bundle=new JarFile(Path.of(args[0]).toFile(),true)){
            var entries=bundle.entries();
            while(entries.hasMoreElements()){
                var entry=entries.nextElement();
                String name=entry.getName();
                if(!names.add(name))throw new SecurityException("Duplicate bundle entry");
                if(entry.isDirectory()||name.toUpperCase(Locale.ROOT).startsWith("META-INF/"))continue;
                try(InputStream data=bundle.getInputStream(entry)){
                    byte[] chunk=new byte[32768];while(data.read(chunk)!=-1){}
                }
                var signers=entry.getCodeSigners();
                if(signers==null||signers.length!=1)throw new SecurityException("Unsigned or multiply-signed bundle entry");
                var leaf=signers[0].getSignerCertPath().getCertificates().get(0);
                String sha=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(leaf.getEncoded()));
                if(fingerprint!=null&&!fingerprint.equals(sha))throw new SecurityException("Different entry signing keys");
                fingerprint=sha;
            }
        }
        if(fingerprint==null||!names.contains("BundleConfig.pb")||!names.contains("base/manifest/AndroidManifest.xml"))
            throw new SecurityException("Not a signed Android App Bundle");
        System.out.println(fingerprint);
    }
}
