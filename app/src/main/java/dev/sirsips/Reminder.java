package dev.sirsips;
import android.app.*;
import android.content.*;
import java.util.*;
import static dev.sirsips.Engine.*;

// All entry points use the app's main looper, including private broadcasts.
public class Reminder extends BroadcastReceiver {
    static final String FIRE="dev.sirsips.FIRE", STOP="dev.sirsips.STOP";
    static final int FLAGS=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("local",0);}
    static AlarmManager manager(Context c){return c.getSystemService(AlarmManager.class);}
    static Engine data;
    static int revision;
    static boolean problem;
    static String recent="";
    static long expiry;
    static void process(Context c){
        try{
            Engine e=get(c);
            ArrayList<Alert> alerts=e.tick(System.currentTimeMillis(),true);
            commit(c);
            alert(c,alerts,e.privateAlerts);
        }catch(Exception ex){problem=true;}
    }
    static Engine get(Context c)throws Exception{
        if(data==null)data=Store.load(c);
        return data;
    }
    static PendingIntent show(Context c){
        return PendingIntent.getActivity(c,0,new Intent(c,Home.class),FLAGS);
    }
    static PendingIntent event(Context c,String token,int flags){
        return PendingIntent.getBroadcast(c,1,new Intent(c,Reminder.class).setAction(FIRE).putExtra("key",token),flags);
    }
    static void drop(Context c){
        PendingIntent pi=event(c,"",PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_NO_CREATE);
        if(pi!=null){manager(c).cancel(pi);pi.cancel();}
    }
    static void schedule(Context c,Engine e){
        long due=e.earliest();
        String token=UUID.randomUUID().toString();
        prefs(c).edit().putString("token",token).apply();
        drop(c);
        if(due!=0)manager(c).setAlarmClock(new AlarmManager.AlarmClockInfo(due,show(c)),
                event(c,token,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_CANCEL_CURRENT));
    }
    static boolean commit(Context c){
        revision++;
        try{Store.write(c,data);Controls.update(c,data);schedule(c,data);problem=false;return true;}
        catch(Exception ex){problem=true;return false;}
    }
    static void silence(Context c){
        prefs(c).edit().remove("sound").apply();
        c.stopService(new Intent(c,Ring.class));
        c.getSystemService(NotificationManager.class).cancel(Ring.NOTICE);
    }
    static void restore(Context c){
        try{
            Engine e=get(c);
            if(e.earliest()>0&&e.earliest()<=System.currentTimeMillis()){
                process(c);return;
            }
            commit(c);
        }catch(Exception ex){problem=true;}
    }
    static void alert(Context c,ArrayList<Alert> list,boolean hide){
        if(list.isEmpty()||!Ring.notifications(c))return;
        String title=list.size()==1?list.get(0).title:list.size()+" routine updates";
        StringBuilder body=new StringBuilder();
        int mode=QUIET,cue=0;boolean starting=false;
        for(Alert a:list){
            if(a.sound==ALARM||mode==QUIET||(a.sound==CUE&&mode==CHIME)){
                mode=a.sound;cue=a.cue;starting=a.starting;
            }
            if(body.length()>0)body.append("\n");
            if(list.size()>1)body.append(a.title).append(" • ");
            body.append(a.text);
        }
        recent=title+"\n"+body;
        expiry=android.os.SystemClock.elapsedRealtime()+30000;
        String key=UUID.randomUUID().toString();
        if(mode!=QUIET&&prefs(c).getBoolean("buzz",false)){
            try{
                android.os.Vibrator vib=c.getSystemService(android.os.VibratorManager.class).getDefaultVibrator();
                vib.vibrate(android.os.VibrationEffect.createWaveform(new long[]{0,140,90,140},-1),
                    android.os.VibrationAttributes.createForUsage(android.os.VibrationAttributes.USAGE_ALARM));
            }catch(RuntimeException ignored){}
        }
        if(mode!=QUIET)prefs(c).edit().putString("sound",key).apply();
        Intent i=new Intent(c,Ring.class).putExtra("key",key).putExtra("mode",mode).putExtra("cue",cue).putExtra("starting",starting)
            .putExtra("title",hide?"Kairo • Timer update":title)
            .putExtra("body",hide?"Open Kairo for details":body.substring(0,Math.min(2500,body.length())));
        if(mode==QUIET){
            c.getSystemService(NotificationManager.class).notify(25,new Notification.Builder(c,Ring.CHANNEL)
                .setSmallIcon(R.drawable.mark).setContentTitle(i.getStringExtra("title")).setContentText(i.getStringExtra("body"))
                .setStyle(new Notification.BigTextStyle().bigText(i.getStringExtra("body")))
                .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(show(c)).setAutoCancel(true).setTimeoutAfter(30000).build());
        }else c.startForegroundService(i);
    }
    public void onReceive(Context c,Intent intent){
        String action=intent.getAction(),key=intent.getStringExtra("key");
        SharedPreferences p=prefs(c);
        if(action!=null&&action.startsWith(Controls.ACTION)){Controls.receive(c,intent);return;}
        if(Intent.ACTION_TIMEZONE_CHANGED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)){
            try{for(Plan plan:get(c).plans)plan.reset(System.currentTimeMillis());}
            catch(Exception ignored){problem=true;return;}
        }
        if(STOP.equals(action)){
            if(key!=null&&key.equals(p.getString("sound","")))silence(c);
            return;
        }
        if(!FIRE.equals(action)){restore(c);return;}
        if(key==null||!key.equals(p.getString("token","")))return;
        process(c);
    }
}
