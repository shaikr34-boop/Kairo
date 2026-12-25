package dev.sirsips;
import android.app.*;
import android.content.*;
import java.time.ZoneId;
import java.util.UUID;

public class Reminder extends BroadcastReceiver {
    static final String FIRE="dev.sirsips.FIRE", STOP="dev.sirsips.STOP";
    static final int FLAGS=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("local",0);}
    static AlarmManager manager(Context c){return c.getSystemService(AlarmManager.class);}
    static Timeline read(Context c){
        SharedPreferences p=prefs(c);
        return new Timeline(p.getString("run",""),p.getLong("first",0),
            new Plan(p.getInt("roundTotal",20),p.getInt("roundMinutes",15)),p.getInt("index",0));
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
    static boolean save(Context c,Timeline t,long until){
        SharedPreferences.Editor e=prefs(c).edit().putLong("until",until).remove("error");
        if(!t.active())return e.remove("run").remove("index").remove("first").remove("roundTotal").remove("roundMinutes").commit();
        if(!e.putLong("first",t.first).putString("run",t.id).putInt("index",t.index)
           .putInt("roundTotal",t.plan.total).putInt("roundMinutes",t.plan.minutes).commit())return false;
        try{
            // One immutable PendingIntent at a time. Never reuse an old delivery's extras.
            drop(c);
            manager(c).setAlarmClock(new AlarmManager.AlarmClockInfo(t.due(),show(c)),
                event(c,t.token(),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_CANCEL_CURRENT));
            return true;
        }catch(RuntimeException ex){return false;}
    }
    static boolean begin(Context c,Plan p){
        long now=System.currentTimeMillis();
        if(read(c).active()||prefs(c).getLong("until",0)>now)return false;
        Timeline t=new Timeline(UUID.randomUUID().toString(),p.first(now),p,0);
        if(save(c,t,p.lockEnd(now,ZoneId.systemDefault())))return true;
        cancel(c);return false;
    }
    static void silence(Context c){
        prefs(c).edit().remove("sound").apply();
        c.stopService(new Intent(c,Ring.class));
        c.getSystemService(NotificationManager.class).cancel(Ring.NOTICE);
    }
    static boolean cancel(Context c){
        boolean ok=prefs(c).edit().remove("run").remove("first").remove("index").remove("until")
            .remove("roundTotal").remove("roundMinutes").remove("error").remove("sound").commit();
        drop(c);silence(c);return ok;
    }
    static void restore(Context c){
        Timeline t=read(c);
        if(!t.active()||!manager(c).canScheduleExactAlarms())return;
        if(!save(c,t.advance(System.currentTimeMillis(),false),prefs(c).getLong("until",0)))
            prefs(c).edit().putBoolean("error",true).apply();
    }
    public void onReceive(Context c,Intent intent){
        String action=intent.getAction(),key=intent.getStringExtra("key");
        SharedPreferences p=prefs(c);
        if(STOP.equals(action)){
            if(key!=null&&key.equals(p.getString("sound","")))silence(c);
            return;
        }
        if(!FIRE.equals(action)){restore(c);return;}
        Timeline t=read(c);
        if(!t.accepts(key))return;
        long now=System.currentTimeMillis();
        if(now+1000<t.due()){restore(c);return;}
        if(!save(c,t.advance(now,true),p.getLong("until",0)))p.edit().putBoolean("error",true).apply();
        if(now-t.due()>=60000||!Ring.notifications(c))return;
        p.edit().putString("sound",key).apply();
        try{c.startForegroundService(new Intent(c,Ring.class).putExtra("key",key)
             .putExtra("number",t.index+1).putExtra("total",t.plan.total));}
        catch(RuntimeException e){p.edit().remove("sound").putBoolean("error",true).apply();}
    }
}
