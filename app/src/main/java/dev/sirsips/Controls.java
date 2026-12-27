package dev.sirsips;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.SystemClock;
import android.widget.RemoteViews;
import static dev.sirsips.Engine.*;

public class Controls extends AppWidgetProvider {
    static final String CHANNEL="kairo.controls", ACTION="dev.sirsips.CONTROL.";
    static PendingIntent button(Context c,Run j,String action){
        Intent i=new Intent(c,Reminder.class).setAction(ACTION+action)
            .setData(android.net.Uri.parse("kairo://timer/"+j.id+"/"+j.pos))
            .putExtra("id",j.id).putExtra("pos",j.pos);
        return PendingIntent.getBroadcast(c,8,i,Reminder.FLAGS);
    }
    static void receive(Context c,Intent i){
        try{
            Engine e=Reminder.get(c);
            long now=System.currentTimeMillis();
            if(e.earliest()!=0&&e.earliest()<=now){Reminder.process(c);return;}
            String action=i.getAction().substring(ACTION.length());
            if("resume".equals(action)&&!Reminder.manager(c).canScheduleExactAlarms())return;
            if(e.control(action,i.getStringExtra("id"),i.getIntExtra("pos",-1),now))Reminder.commit(c);
        }catch(Exception ignored){Reminder.problem=true;}
    }
    static void update(Context c,Engine e){
        try{
            Run j=e.selected();
            AppWidgetManager wm=AppWidgetManager.getInstance(c);
            int[] ids=wm.getAppWidgetIds(new ComponentName(c,Controls.class));
            long now=System.currentTimeMillis();
            boolean live=j!=null&&j.due!=0;
            String name=j==null?"Kairo":e.privateAlerts?"Kairo · Timer "+(e.runs.indexOf(j)+1):j.r.name;
            String toggle=live?"Pause":j!=null&&j.waiting?"Begin":"Resume";
            String time=j==null?"Open Kairo":Home.time((j.remaining(now)+999)/1000);
            if(ids.length>0){
                RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
                v.setTextViewText(R.id.caption,name);
                v.setOnClickPendingIntent(R.id.open,Reminder.show(c));
                v.setViewVisibility(R.id.buttons,j==null?8:0);
                v.setViewVisibility(R.id.clock,live?0:8);
                v.setViewVisibility(R.id.still,live?8:0);
                v.setTextViewText(R.id.still,time);
                if(j!=null){
                    if(live){v.setChronometerCountDown(R.id.clock,true);
                        v.setChronometer(R.id.clock,SystemClock.elapsedRealtime()+j.remaining(now),null,true);}
                    v.setTextViewText(R.id.toggle,toggle);
                    v.setOnClickPendingIntent(R.id.toggle,button(c,j,live?"pause":"resume"));
                    v.setOnClickPendingIntent(R.id.more,button(c,j,"more"));
                    v.setViewVisibility(R.id.cycle,e.runs.size()>1?0:8);
                    v.setOnClickPendingIntent(R.id.cycle,button(c,j,"cycle"));
                }
                wm.updateAppWidget(ids,v);
            }
            NotificationManager nm=c.getSystemService(NotificationManager.class);
            if(j==null||!e.controls){nm.cancel(28);return;}
            NotificationChannel n=new NotificationChannel(CHANNEL,"Timer controls",NotificationManager.IMPORTANCE_LOW);
            n.setSound(null,null);n.setShowBadge(false);nm.createNotificationChannel(n);
            Notification.Builder b=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.mark)
                .setContentTitle(name).setContentText(live?"Running":(j.waiting?"Ready":"Paused")+" · "+time)
                .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(Reminder.show(c))
                .setVisibility(e.privateAlerts?Notification.VISIBILITY_PUBLIC:Notification.VISIBILITY_PRIVATE)
                .addAction(new Notification.Action.Builder(null,toggle,button(c,j,live?"pause":"resume")).build())
                .addAction(new Notification.Action.Builder(null,"+1 min",button(c,j,"more")).build());
            if(live)b.setWhen(j.due).setUsesChronometer(true).setChronometerCountDown(true);
            if(e.runs.size()>1)b.addAction(new Notification.Action.Builder(null,"Next timer",button(c,j,"cycle")).build());
            nm.notify(28,b.build());
        }catch(RuntimeException ignored){android.util.Log.w("Kairo","Timer controls unavailable");}
    }
    public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
        try{update(c,Reminder.get(c));}catch(Exception ignored){}
    }
}
