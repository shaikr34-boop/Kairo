package dev.sirsips;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.widget.*;
import android.view.*;
import java.time.ZoneId;
import java.util.Date;
import static android.Manifest.permission.*;

public class Home extends Activity {
    final Handler h=new Handler(Looper.getMainLooper());
    final int ink=0xff102e39,mint=0xff64e2cd,muted=0xff506a71;
    SharedPreferences prefs;
    LinearLayout root;
    TextView range,status,voice;
    Button send,listen,teach,forget,test;
    ScrollView scroll;
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    void add(LinearLayout parent,View v,int gap){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);parent.addView(v,p);
    }
    TextView label(LinearLayout parent,String s,int size,int color,boolean bold,int gap){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        add(parent,t,gap);return t;
    }
    Button button(String s,int color,View.OnClickListener l){
        Button b=new Button(this);b.setFilterTouchesWhenObscured(true);b.setText(s);b.setAllCaps(false);b.setTextSize(16);
        b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextColor(ink);b.setBackground(bg(color,16));
        b.setMinHeight(dp(52));b.setOnClickListener(l);add(root,b,10);return b;
    }
    String time(long t){return android.text.format.DateFormat.format(android.text.format.DateFormat.is24HourFormat(this)?"HH:mm:ss":"h:mm:ss a",t).toString();}
    public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("local",0);
        next=readPlan("next");
        initPrivacy();
        scroll=new ScrollView(this);scroll.setBackgroundColor(0xfff2f8f6);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22),dp(22),dp(22),dp(30));scroll.addView(root);
        scroll.setOnApplyWindowInsetsListener((v,w)->{
            v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());return w;});
        setContentView(scroll);
        TextView title=label(root,"Kairo",32,ink,true,0);
        Drawable icon=getDrawable(R.drawable.kairo);icon.setBounds(0,0,dp(62),dp(62));
        title.setCompoundDrawables(icon,null,null,null);title.setCompoundDrawablePadding(dp(14));title.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(bg(ink,26));card.setPadding(dp(20),dp(21),dp(20),dp(22));add(root,card,20);
        label(card,"DAILY WATER REMINDERS",12,mint,true,0).setLetterSpacing(.10f);
        headline=label(card,"",34,Color.WHITE,true,9);
        detail=label(card,"",16,Color.WHITE,false,2);
        range=label(card,"",17,mint,true,18);
        edit=button("Customize schedule",0xffd9eae7,v->customize());
        status=label(root,"",15,ink,false,15);
        access=button("Allow notifications",mint,v->access());
        dismiss=button("Dismiss this alarm",mint,v->{Reminder.silence(this);message="Alarm dismissed";});
        send=button("Start manually",mint,v->{
            if(pending>SystemClock.elapsedRealtime())start();else confirm();
        });
        cancel=button("Cancel all & reset voice",0xffffdcd4,v->askCancel());
        label(root,"Private voice control",22,ink,true,20);
        voice=label(root,"",15,ink,true,10);
        listen=button("Listen",0xffffd37e,v->{if(ear!=null)stopMic("Stopped");else arm("listen");});
        test=button("Test without alarms",0xffd9eae7,v->arm("test"));
        teach=button("Teach a phrase",0xffd9eae7,v->arm("train"));
        forget=button("Erase voice pattern",0xffe4efec,v->{
            try{vault.erase();message="Pattern deleted";}catch(Exception e){message="Erase failed. Clear app data in Settings.";}
        });
        label(root,"Say “Hey Kairo” or a phrase of your choice three times during setup. Pause between samples. Audio stays in memory. Only the encrypted pattern is saved.",14,muted,false,16);
        label(root,"Listening needs this screen open. Confirming locks voice access until tomorrow or the end of this round, whichever is later. You can cancel the round and reset the lock at any time.",14,muted,false,12);
        render();
    }
    Plan next;
    TextView headline,detail;
    Button edit;
    Plan readPlan(String prefix){
        int n=prefs.getInt(prefix+"Total",20),m=prefs.getInt(prefix+"Minutes",15);
        return Plan.valid(n,m)?new Plan(n,m):new Plan(20,15);
    }
    String window(Plan plan,long base){
        long end=plan.last(base);
        String a=android.text.format.DateFormat.format("MMM d",base)+"  "+time(base);
        String b=android.text.format.DateFormat.format("MMM d",end)+"  "+time(end);
        return plan.total==1?"Alarm   "+a:"First   "+a+"\nLast    "+b;
    }
    EditText field(LinearLayout box,String name,int initial){
        TextView t=label(box,name,15,ink,true,10);
        EditText e=new EditText(this);e.setId(View.generateViewId());t.setLabelFor(e.getId());
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        e.setText(String.valueOf(initial));e.setSelectAllOnFocus(true);e.setTextColor(ink);
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        add(box,e,0);return e;
    }
    int number(EditText e){
        try{return Integer.parseInt(e.getText().toString());}catch(NumberFormatException ex){return 0;}
    }
    void customize(){
        if(ear!=null||pending!=0)return;
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22),dp(6),dp(22),dp(4));
        EditText n=field(box,"Number of alarms (1–100)",next.total);
        EditText m=field(box,"Minutes between alarms",next.minutes);
        TextView preview=label(box,"",16,ink,true,12);
        label(box,"The first alarm comes after one interval. Saving doesn’t start or change a running round.",14,muted,false,10);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Customize schedule").setView(box)
            .setPositiveButton("Save",null).setNegativeButton("Cancel",null).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.show();
        Button save=d.getButton(AlertDialog.BUTTON_POSITIVE);
        save.setFilterTouchesWhenObscured(true);
        Runnable update=()->{
            int a=number(n),b=number(m);
            boolean ok=Plan.valid(a,b);save.setEnabled(ok);
            if(!ok){preview.setText(a<1||a>100?"Choose 1 to 100 alarms.":b<1?"Enter at least 1 minute.":"Keep the full schedule under 24 hours.");return;}
            Plan p=new Plan(a,b);
            preview.setText(p.detail()+(System.currentTimeMillis()<until?"\nFor the next round":"\n"+window(p,p.first(System.currentTimeMillis()))));
        };
        android.text.TextWatcher watcher=new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable s){update.run();}
        };
        n.addTextChangedListener(watcher);m.addTextChangedListener(watcher);update.run();
        save.setOnClickListener(v->{
            int a=number(n),b=number(m);
            if(!Plan.valid(a,b))return;
            next=new Plan(a,b);
            prefs.edit().putInt("nextTotal",a).putInt("nextMinutes",b).apply();
            d.dismiss();render();
            Toast.makeText(this,"Saved • "+next.title()+" • "+next.detail(),Toast.LENGTH_SHORT).show();
        });
    }
    Button cancel,dismiss,access;
    Vault vault;
    Ear ear;
    long until,pending;
    boolean resumed,failed;
    String message="";
    void initPrivacy(){
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        vault=new Vault(this);
        java.io.File legacy=new java.io.File(getNoBackupFilesDir(),"phrase.bin");
        if(legacy.exists()&&!legacy.delete())failed=true;
        if(!prefs.getBoolean("native",false)){
            boolean old=prefs.contains("count")||prefs.contains("first");
            if(!prefs.edit().remove("until").remove("first").remove("count").remove("review").remove("tag")
                .remove("roundTotal").remove("roundMinutes").putBoolean("native",true).commit())failed=true;
            if(old)new AlertDialog.Builder(this).setTitle("Your alarms now live in Kairo")
                .setMessage("Older alarms are still in Samsung Clock. Remove only the old Kairo or Sir Sips entries there once. New alarms clear automatically.")
                .setPositiveButton("Got it",null).show();
        }
        Ring.channel(this);
        until=prefs.getLong("until",0);
    }
    boolean exact(){return Reminder.manager(this).canScheduleExactAlarms();}
    void access(){
        if(ear!=null)return;
        android.net.Uri uri=android.net.Uri.parse("package:"+getPackageName());
        try{
            if(checkSelfPermission(POST_NOTIFICATIONS)!=0&&!prefs.getBoolean("asked",false)){
                prefs.edit().putBoolean("asked",true).apply();
                requestPermissions(new String[]{POST_NOTIFICATIONS},2);
            }else if(!Ring.notifications(this)){
                startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));
            }else if(!exact()){
                startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,uri));
            }else Reminder.restore(this);
        }catch(RuntimeException e){message="Open Settings to allow notifications and Alarms & reminders.";}
    }
    void askCancel(){
        pending=0;stopMic("");
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Cancel all & reset voice?")
            .setMessage("Stop this round, silence any ringing Kairo alarm and unlock voice control. Your saved phrase stays on this phone. The microphone stays off.")
            .setPositiveButton("Reset now",(dialog,w)->{
                if(!Reminder.cancel(this))failed=true;
                until=0;message="Round cleared • Voice reset";render();
            }).setNegativeButton("Keep round",null).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.show();d.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    boolean allowed(){
        return resumed&&hasWindowFocus()&&!getSystemService(KeyguardManager.class).isDeviceLocked()
            &&!failed&&System.currentTimeMillis()>=until&&!Reminder.read(this).active()&&!Ring.playing;
    }
    void arm(String action){
        if(!allowed()||ear!=null||pending!=0)return;
        if(checkSelfPermission(RECORD_AUDIO)!=0){
            requestPermissions(new String[]{RECORD_AUDIO},1);return;
        }
        ear=new Ear(this,action);ear.begin();render();
    }
    public void onRequestPermissionsResult(int id,String[] p,int[] result){
        super.onRequestPermissionsResult(id,p,result);
        if(id==2){render();return;}
        message=result.length>0&&result[0]==0?"Permission granted • Tap again to begin":"Voice off • Manual mode available";
    }
    void stopMic(String note){
        if(ear!=null){ear.close();ear=null;}
        message=note;
    }
    void confirm(){
        if(!allowed()||ear!=null)return;
        if(!exact()||!Ring.notifications(this)){message="Enable alarm access and notifications first";return;}
        pending=SystemClock.elapsedRealtime()+20000;
        scroll.smoothScrollTo(0,0);render();
    }
    void start(){
        if(!allowed()||ear!=null||pending<=SystemClock.elapsedRealtime()||!exact()||!Ring.notifications(this))return;
        pending=0;
        message=Reminder.begin(this,next)?"":"Couldn’t schedule. Check alarm access.";
        render();
    }
    void enable(Button b,boolean ok){b.setEnabled(ok);b.setAlpha(ok?1f:.45f);}
    void render(){
        long now=System.currentTimeMillis();
        if(pending<=SystemClock.elapsedRealtime())pending=0;
        until=prefs.getLong("until",0);
        Timeline t=Reminder.read(this);
        boolean live=t.active(),locked=now<until||live||Ring.playing,active=ear!=null;
        boolean alerts=Ring.notifications(this),precise=exact(),error=prefs.getBoolean("error",false);
        boolean ready=!locked&&!failed&&!active;
        Plan shown=live?t.plan:next;
        headline.setText(live?(shown.total-t.index)+" remaining":locked?"Round ended":next.title());
        detail.setText(live?shown.detail():locked?"Voice locked • Reset to start again":next.detail());
        range.setText(live?"Next   "+time(t.due())+"\nLast    "+android.text.format.DateFormat.format("MMM d",shown.last(t.first))+"  "+time(shown.last(t.first)):
            locked?"Next round   "+next.total+" × "+next.minutes+" min":window(next,next.first(now)));
        edit.setText(locked?"Edit next round":"Customize schedule");
        edit.setVisibility(!active&&pending==0?View.VISIBLE:View.GONE);
        status.setText(failed?"Private storage error. Start blocked.":!alerts?"Allow notifications to see and dismiss ringing alarms.":!precise?"Allow Alarms & reminders for on-time alerts.":error?"Alarm scheduling was interrupted. Retry or reset.":
            Ring.playing?"Time for water • Rings for up to 30 seconds":live?"Kairo is scheduling one alarm at a time. You can close this screen.":
            locked?"Voice locked until "+android.text.format.DateFormat.format("MMM d",until)+" at "+time(until):pending>0?"Confirm within 20 seconds.":"First alarm starts one interval after confirmation.");
        access.setText(!alerts?"Allow notifications":!precise?"Allow alarms & reminders":"Retry scheduling");
        access.setVisibility(!active&&(!alerts||!precise||error)?View.VISIBLE:View.GONE);
        dismiss.setVisibility(Ring.playing?View.VISIBLE:View.GONE);
        cancel.setText(live||Ring.playing?"Cancel all & reset voice":"Reset voice lock");
        cancel.setVisibility(locked?View.VISIBLE:View.GONE);
        send.setVisibility(locked?View.GONE:View.VISIBLE);
        send.setText(pending>0?"Confirm "+next.title():"Start manually");
        enable(send,ready&&alerts&&precise);
        boolean trained=vault.exists();
        String msg=(active?"Mic on • ":locked?"Mic locked • ":"Mic off • ")+(active?message+" ("+Math.max(0,(ear.end-SystemClock.elapsedRealtime()+999)/1000)+"s)":message.isEmpty()?(trained?"Encrypted pattern saved":"No pattern saved"):message);
        if(!msg.contentEquals(voice.getText()))voice.setText(msg);
        listen.setText(active?"Stop listening":"Listen for 15 seconds");
        listen.setVisibility(active||trained?View.VISIBLE:View.GONE);
        enable(listen,active||(ready&&pending==0&&alerts&&precise));
        test.setVisibility(trained&&ready&&pending==0?View.VISIBLE:View.GONE);
        teach.setText(trained?"Retrain phrase":"Teach a phrase");
        enable(teach,ready&&pending==0);
        forget.setVisibility(trained&&!active&&pending==0?View.VISIBLE:View.GONE);
    }
    final Runnable refresh=new Runnable(){public void run(){
        if(resumed){render();h.postDelayed(this,450);}
    }};
    public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(!focus){pending=0;if(ear!=null)stopMic("Stopped • Screen lost focus");}
    }
    protected void onResume(){
        super.onResume();resumed=true;
        Timeline t=Reminder.read(this);
        if(t.active()&&exact()&&(t.due()<System.currentTimeMillis()-60000||
            Reminder.event(this,"",PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE)==null))Reminder.restore(this);
        h.post(refresh);
    }
    protected void onPause(){
        resumed=false;pending=0;h.removeCallbacks(refresh);
        if(ear!=null)stopMic("Stopped");
        super.onPause();
    }
}
