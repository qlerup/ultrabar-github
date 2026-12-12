package dk.qlerup.githubwidget;

import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.nio.file.Files;
import java.security.*;
import java.security.spec.MGF1ParameterSpec;
import javax.crypto.Cipher;
import javax.crypto.spec.*;

public final class StudioLiveReceiver extends BroadcastReceiver {
    private static final String ALIAS = "live-widget-v1";

    @Override public void onReceive(Context context, Intent intent) {
        if (!(context.getPackageName()+".STUDIO_LIVE").equals(intent.getAction())) return;
        PendingResult result = goAsync();
        new Thread(() -> {
            try { handle(new File(context.getFilesDir(), "ultrabar-live")); }
            catch (Exception ignored) { /* Never log the envelope or a service error body. */ }
            finally { result.finish(); }
        }).start();
    }

    private static synchronized void handle(File dir) throws Exception {
        File input = new File(dir,"request.json");
        if (!input.isFile() || input.length()>32768) return;
        JSONObject req = new JSONObject(new String(Files.readAllBytes(input.toPath()), "UTF-8"));
        input.delete();
        if (req.getInt("api")!=1 || !"repos".equals(req.getString("widget"))) return;
        JSONObject reply = new JSONObject().put("api",1).put("revision",req.getString("revision"));
        KeyStore keys = KeyStore.getInstance("AndroidKeyStore");
        keys.load(null);
        if ("key".equals(req.getString("operation"))) {
            if (!keys.containsAlias(ALIAS)) {
                KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA","AndroidKeyStore");
                gen.initialize(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_DECRYPT)
                    .setKeySize(2048).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
                    .setDigests(KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA1).build());
                gen.generateKeyPair();
            }
            reply.put("publicKey", Base64.encodeToString(keys.getCertificate(ALIAS).getPublicKey().getEncoded(), Base64.NO_WRAP));
        } else if ("read".equals(req.getString("operation"))) {
            Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
            cipher.init(Cipher.DECRYPT_MODE,keys.getKey(ALIAS,null),
                new OAEPParameterSpec("SHA-256","MGF1",MGF1ParameterSpec.SHA1,PSource.PSpecified.DEFAULT));
            String token = new String(cipher.doFinal(Base64.decode(req.getString("sealed"),0)), "UTF-8");
            reply.put("pages", Repos.pages(token,req.getJSONObject("settings").optString("repositories","")));
        } else return;
        File tmp = new File(dir,"response.tmp");
        Files.write(tmp.toPath(),reply.toString().getBytes("UTF-8"));
        if (!tmp.renameTo(new File(dir,"response.json"))) tmp.delete();
    }
}
