package dk.qlerup.githubwidget;

import android.content.Context;
import android.security.keystore.*;
import android.util.AtomicFile;
import java.io.*;
import java.security.*;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;

final class Vault implements Account.Storage {
    private static final String ALIAS="github-oauth-v1";
    private final AtomicFile file;

    Vault(Context context){
        file=new AtomicFile(new File(context.getNoBackupFilesDir(),"account.bin"));
    }

    private SecretKey key() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if(store.containsAlias(ALIAS))return (SecretKey)store.getKey(ALIAS,null);
        KeyGenerator generator=KeyGenerator.getInstance("AES","AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build());
        return generator.generateKey();
    }

    public JSONObject read() throws Exception {
        if(!file.getBaseFile().exists())return new JSONObject();
        byte[] raw=file.readFully();
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Arrays.copyOf(raw,12)));
        return new JSONObject(new String(c.doFinal(raw,12,raw.length-12),"UTF-8"));
    }

    public void write(JSONObject data) throws Exception {
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,key());
        byte[] body=c.doFinal(data.toString().getBytes("UTF-8"));
        FileOutputStream out=file.startWrite();
        try {
            out.write(c.getIV());
            out.write(body);
            file.finishWrite(out);
        } catch(IOException e){file.failWrite(out);throw e;}
    }
}
