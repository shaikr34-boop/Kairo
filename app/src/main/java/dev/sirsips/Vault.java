package dev.sirsips;
import android.content.Context;
import android.security.keystore.*;
import android.util.AtomicFile;
import java.io.*;
import java.util.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

final class Vault {
    private static final String NAME="kairo.phrase.v2";
    private final AtomicFile file;
    Vault(Context c){file=new AtomicFile(new File(c.getNoBackupFilesDir(),"voice.enc"));}
    boolean exists(){return file.getBaseFile().isFile();}
    private KeyStore store() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);return ks;
    }
    private SecretKey key(boolean create)throws Exception{
        SecretKey k=(SecretKey)store().getKey(NAME,null);
        if(k!=null||!create)return k;
        KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(NAME,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).setUnlockedDeviceRequired(true).build());
        return g.generateKey();
    }
    void erase()throws Exception{
        store().deleteEntry(NAME);file.delete();
        if(exists())throw new IOException();
    }
    void save(List<float[][]> data)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,key(true));
        if(c.getIV().length!=12)throw new IOException();
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DataOutputStream out=new DataOutputStream(bytes);
        for(float[][] a:data){
            out.writeInt(a.length);
            for(float[] row:a)for(float x:row)out.writeFloat(x);
        }
        byte[] plain=bytes.toByteArray(),sealed;
        try{sealed=c.doFinal(plain);}finally{Arrays.fill(plain,(byte)0);}
        FileOutputStream stream=file.startWrite();
        try{stream.write(c.getIV());stream.write(sealed);file.finishWrite(stream);}
        catch(IOException e){file.failWrite(stream);throw e;}
    }
    List<float[][]> load()throws Exception{
        byte[] blob=file.readFully();
        if(blob.length<28||blob.length>24000)throw new IOException();
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,blob,0,12));
        byte[] plain=c.doFinal(blob,12,blob.length-12);
        try{
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(plain));
            List<float[][]> result=new ArrayList<>();
            for(int i=0;i<3;i++){
                int n=in.readInt();if(n<15||n>150)throw new IOException();
                float[][] a=new float[n][Voice.D];
                for(float[] row:a)for(int j=0;j<Voice.D;j++)row[j]=in.readFloat();
                result.add(a);
            }
            return result;
        }finally{Arrays.fill(plain,(byte)0);}
    }
}
