package dev.sirsips;
import android.content.*;
import android.security.keystore.*;
import android.util.AtomicFile;
import java.io.*;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

// Separate key from voice enrollment. Timers must work after the screen locks.
final class Store {
    static final String ALIAS="kairo.routines.4";
    static AtomicFile file(Context c){return new AtomicFile(new File(c.getNoBackupFilesDir(),"routines.enc"));}
    static KeyStore keys()throws Exception{
        KeyStore k=KeyStore.getInstance("AndroidKeyStore");k.load(null);return k;
    }
    static SecretKey key(boolean create)throws Exception{
        SecretKey k=(SecretKey)keys().getKey(ALIAS,null);
        if(k!=null||!create)return k;
        KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build());
        return g.generateKey();
    }
    static Engine load(Context c)throws Exception{
        if(!file(c).getBaseFile().exists()){
            Engine e=new Engine(); SharedPreferences p=Reminder.prefs(c);
            Engine.Routine water=Library.water(p.getInt("nextTotal",20),p.getInt("nextMinutes",15));
            boolean fresh=!p.contains("nextTotal")&&!p.contains("native");
            if(fresh){Engine.Routine recall=Library.presets().get(3);recall.favorite=true;e.saved.add(recall);}
            water.favorite=true;e.saved.add(water);
            if(fresh){Engine.Routine quiet=Library.presets().get(15);quiet.favorite=true;e.saved.add(quiet);}
            if(p.getBoolean("native",false)){
                e.lock=p.getLong("until",0);
                if(p.contains("run")){
                    Engine.Routine old=Library.water(p.getInt("roundTotal",20),p.getInt("roundMinutes",15));
                    Engine.Run j=new Engine.Run(old,0);j.pos=p.getInt("index",0);
                    j.due=p.getLong("first",0)+j.pos*old.step(0).seconds*1000L;e.runs.add(j);
                    e.tick(System.currentTimeMillis(),false);
                }
            }
            write(c,e);return e;
        }
        byte[] blob=file(c).readFully();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,blob,0,12));
        byte[] plain=cipher.doFinal(blob,12,blob.length-12);
        try{return Engine.decode(plain);}finally{Arrays.fill(plain,(byte)0);}
    }
    static void write(Context c,Engine e)throws Exception{
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key(true));
        byte[] raw=e.encode(),enc;
        try{enc=cipher.doFinal(raw);}finally{Arrays.fill(raw,(byte)0);}
        AtomicFile f=file(c);FileOutputStream out=f.startWrite();
        try{out.write(cipher.getIV());out.write(enc);f.finishWrite(out);}
        catch(Exception ex){f.failWrite(out);throw ex;}
    }
}
