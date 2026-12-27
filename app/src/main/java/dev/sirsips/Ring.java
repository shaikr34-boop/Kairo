package dev.sirsips;
import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.provider.Settings;

public class Ring extends Service {
    static final int NOTICE=24;
    static final String CHANNEL="kairo.water";
    static boolean playing;
    private final Handler h=new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private ToneGenerator fallback;
    private String key,title;
    private PowerManager.WakeLock wake;
    public IBinder onBind(Intent i){return null;}
    static void channel(Context c){
        NotificationChannel n=new NotificationChannel(CHANNEL,"Routine alerts",NotificationManager.IMPORTANCE_HIGH);
        n.setSound(null,null);
        n.setDescription("Dismiss the ringing alarm. Audio uses your alarm volume.");
        c.getSystemService(NotificationManager.class).createNotificationChannel(n);
    }
    static boolean notifications(Context c){
        NotificationManager m=c.getSystemService(NotificationManager.class);
        NotificationChannel n=m.getNotificationChannel(CHANNEL);
        return m.areNotificationsEnabled()&&n!=null&&n.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    Notification notification(String text){
        PendingIntent off=PendingIntent.getBroadcast(this,2,new Intent(this,Reminder.class)
            .setAction(Reminder.STOP).putExtra("key",key),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_CANCEL_CURRENT);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.mark)
            .setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
            .setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(Reminder.show(this)).setOngoing(true)
            .setDeleteIntent(off).addAction(new Notification.Action.Builder(null,"Dismiss",off).build()).build();
    }
    public int onStartCommand(Intent i,int flags,int startId){
        String incoming=i==null?null:i.getStringExtra("key");
        if(incoming==null||!incoming.equals(Reminder.prefs(this).getString("sound",""))){
            if(!playing)stopSelf();return START_NOT_STICKY;
        }
        release();
        key=incoming;
        title=i.getStringExtra("title");
        startForeground(NOTICE,notification(i.getStringExtra("body")));
        playing=true;
        wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Kairo:Water");
        wake.acquire(35000);
        int style=Reminder.prefs(this).getInt("soundStyle",0);
        if((i.getIntExtra("mode",1)==Engine.CUE&&style!=2)||(i.getIntExtra("mode",1)==Engine.CHIME&&style==1&&!i.getBooleanExtra("starting",false))){
            int[] clips={R.raw.cue_next,R.raw.cue_halfway,R.raw.cue_last,R.raw.cue_complete};
            try{
                AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
                player=MediaPlayer.create(this,clips[i.getIntExtra("cue",0)],attrs,0);
                if(player!=null){
                    player.setOnCompletionListener(p->stopSelf(startId));
                    player.start();
                    h.postDelayed(()->stopSelf(startId),5000);
                    return START_NOT_STICKY;
                }
            }catch(RuntimeException ignored){}
        }
        if(i.getIntExtra("mode",1)==Engine.CHIME||i.getIntExtra("mode",1)==Engine.CUE){
            try{
                fallback=new ToneGenerator(AudioManager.STREAM_ALARM,65);
                int[] tones={ToneGenerator.TONE_PROP_ACK,ToneGenerator.TONE_PROP_BEEP,ToneGenerator.TONE_PROP_BEEP2};
                fallback.startTone(tones[Reminder.prefs(this).getInt("tone",0)],400);
            }catch(RuntimeException ignored){}
            h.postDelayed(()->stopSelf(startId),8000);
            return START_NOT_STICKY;
        }
        h.postDelayed(()->stopSelf(startId),30000);
        int alarm=Reminder.prefs(this).getInt("ringSound",0);
        if(alarm!=0){
            try{
                fallback=new ToneGenerator(AudioManager.STREAM_ALARM,alarm==1?45:75);
                h.post(new Runnable(){public void run(){
                    if(fallback==null||!playing)return;
                    fallback.startTone(alarm==1?ToneGenerator.TONE_PROP_BEEP:ToneGenerator.TONE_PROP_BEEP2,500);
                    h.postDelayed(this,alarm==1?1800:1200);
                }});
                return START_NOT_STICKY;
            }catch(RuntimeException ignored){}
        }
        try{
            player=new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            player.setDataSource(this,Settings.System.DEFAULT_ALARM_ALERT_URI);
            player.setLooping(true);
            player.setOnPreparedListener(p->{if(p==player)p.start();});
            player.setOnErrorListener((p,a,b)->{audioError();return true;});
            player.prepareAsync();
        }catch(Exception e){audioError();}
        return START_NOT_STICKY;
    }
    void audioError(){
        if(fallback!=null||!playing)return;
        try{
            fallback=new ToneGenerator(AudioManager.STREAM_ALARM,65);
            h.post(new Runnable(){public void run(){
                if(fallback!=null){
                    fallback.startTone(ToneGenerator.TONE_PROP_BEEP2,500);
                    h.postDelayed(this,1800);
                }
            }});
        }catch(RuntimeException e){
            getSystemService(NotificationManager.class).notify(NOTICE,notification("Check your alarm sound settings."));
        }
    }
    void release(){
        h.removeCallbacksAndMessages(null);
        if(fallback!=null){fallback.release();fallback=null;}
        if(player!=null){player.release();player=null;}
        if(wake!=null&&wake.isHeld())wake.release();
        playing=false;
    }
    public void onDestroy(){
        release();
        if(key!=null&&key.equals(Reminder.prefs(this).getString("sound","")))Reminder.prefs(this).edit().remove("sound").apply();
        stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
}
