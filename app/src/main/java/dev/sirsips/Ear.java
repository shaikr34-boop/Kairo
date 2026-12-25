package dev.sirsips;
import android.media.*;
import android.os.SystemClock;
import java.util.*;
import java.io.*;

// Activity-owned recorder. All operations run on the main looper.
// Nonblocking reads let focus loss release the microphone synchronously.
final class Ear implements Runnable {
    final Home home;
    final String mode;
    final Voice gate=new Voice();
    final short[] frame=new short[Voice.N];
    int filled;
    AudioRecord mic;
    List<float[][]> samples;
    long end;
    Ear(Home h,String action){home=h;mode=action;}
    void begin(){
        try{
            samples=mode.equals("train")?new ArrayList<>():home.vault.load();
            if(!home.allowed())throw new IOException();
            int m=AudioFormat.CHANNEL_IN_MONO,f=AudioFormat.ENCODING_PCM_16BIT;
            mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,m,f,
                Math.max(12800,AudioRecord.getMinBufferSize(16000,m,f)*2));
            mic.startRecording();
            if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IOException();
            end=SystemClock.elapsedRealtime()+(mode.equals("train")?45000:15000);
            home.message=mode.equals("train")?"Say your phrase • 1 of 3":mode.equals("test")?"Test only • Speak now":"Listening • Speak now";
            home.h.post(this);
        }catch(Exception e){home.stopMic("Couldn’t start. Check microphone access or retrain.");}
    }
    void close(){
        home.h.removeCallbacks(this);
        if(mic!=null){mic.release();mic=null;}
        Arrays.fill(frame,(short)0);
    }
    public void run(){
        if(home.ear!=this)return;
        if(!home.allowed()||SystemClock.elapsedRealtime()>=end){home.stopMic("Listening ended");return;}
        try{
            for(int i=0;i<4;i++){
                int r=mic.read(frame,filled,frame.length-filled,AudioRecord.READ_NON_BLOCKING);
                if(r<0)throw new IOException();
                filled+=r;if(filled<frame.length)break;
                filled=0;
                float[][] sound=gate.accept(frame);
                Arrays.fill(frame,(short)0);
                if(sound==null)continue;
                if(mode.equals("train")){
                    if(!samples.isEmpty()&&Voice.distance(samples.get(0),sound)>.92){
                        home.message="Try again with the same phrase";continue;
                    }
                    samples.add(sound);
                    if(samples.size()==3){
                        home.stopMic("Saving pattern…");
                        home.vault.save(samples);
                        home.message="Saved • Try a test first";return;
                    }
                    home.message="Repeat • "+(samples.size()+1)+" of 3";
                }else if(Voice.matches(samples,sound)){
                    home.stopMic("Phrase matched");
                    if(mode.equals("listen"))home.confirm();
                    else home.message="Matched • No alarms sent";
                    return;
                }
            }
            home.h.postDelayed(this,15);
        }catch(Exception e){home.stopMic("Stopped • Couldn’t process the phrase");}
    }
}
