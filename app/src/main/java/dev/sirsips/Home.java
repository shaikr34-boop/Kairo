package dev.sirsips;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.text.*;
import android.provider.Settings;
import java.util.*;
import java.time.LocalDate;
import java.time.LocalTime;
import static dev.sirsips.Engine.*;
import static android.Manifest.permission.*;

public class Home extends Activity {
    final Handler h=new Handler(Looper.getMainLooper());
    int bg,ink,muted,panel,soft,red,mint,honey,on,line,wash;
    Typeface font,medium,strong;
    int detailBack=1,voiceBack=9,savedBack=0;
    boolean reduce;
    Run target;
    Routine detail;
    String query="";
    int category=-1,libraryY,limit;
    boolean expanded;
    int homeBack;
    final List<Routine> catalog=Library.presets();
    TextView prompt;
    View source;
    boolean motion(){return !reduce&&android.animation.ValueAnimator.areAnimatorsEnabled();}
    boolean compact(){return getResources().getConfiguration().screenWidthDp<376;}
    int side(){return compact()?16:24;}
    boolean big(){return getResources().getConfiguration().fontScale>1.27f;}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    GradientDrawable outline(int color,int radius){
        GradientDrawable d=shape(color,radius);d.setStroke(Math.max(1,dp(1)),line);return d;
    }
    LinearLayout body,nav;
    ScrollView scroll;
    Engine e;
    Ear ear;
    Vault vault;
    SharedPreferences prefs;
    String message="";
    TextView speech;
    boolean resumed,dark,editing;
    int page,group,version;
    Routine draft,spoken;
    ArrayList<Runnable> ticks=new ArrayList<>();
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    void add(LinearLayout parent,View v,int gap){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);parent.addView(v,p);
    }
    LinearLayout box(LinearLayout p,boolean row,int gap){
        LinearLayout l=new LinearLayout(this);l.setOrientation(row?0:1);
        if(row)l.setGravity(Gravity.CENTER_VERTICAL);
        add(p,l,gap);return l;
    }
    LinearLayout group(LinearLayout parent,int gap,int x,int y){
        LinearLayout a=box(parent,false,gap);a.setBackground(outline(panel,20));pad(a,x,y);return a;
    }
    LinearLayout card(int color){return group(body,12,16,16);}
    LinearLayout list(LinearLayout p,int gap){return group(p,gap,16,0);}
    void rule(LinearLayout p){
        if(p.getChildCount()==0)return;
        View v=new View(this);v.setBackgroundColor(line);p.addView(v,new LinearLayout.LayoutParams(-1,1));
    }
    void fit(View v,int w,int height){v.setLayoutParams(new LinearLayout.LayoutParams(w<0?w:dp(w),height<0?height:dp(height)));}
    void hit(View v,Runnable r){
        v.setMinimumHeight(dp(48));v.setMinimumWidth(dp(48));
        v.setFilterTouchesWhenObscured(true);
        v.setOnClickListener(x->{source=x;x.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);r.run();});
        v.setOnTouchListener((x,event)->{
            if(motion()){
                boolean down=event.getActionMasked()==MotionEvent.ACTION_DOWN;
                if(down||event.getActionMasked()==MotionEvent.ACTION_UP||event.getActionMasked()==MotionEvent.ACTION_CANCEL)
                    x.animate().scaleX(down?.97f:1).scaleY(down?.97f:1).setDuration(150).start();
            }
            return false;
        });
    }
    Drawable glyph(int res,int sz,int color){
        Drawable d=getDrawable(res).mutate();d.setTint(color);d.setBounds(0,0,dp(sz),dp(sz));return d;
    }
    void leading(TextView t,int res,int size){
        t.setCompoundDrawables(glyph(res,size,t.getCurrentTextColor()),null,null,null);
        t.setCompoundDrawablePadding(dp(8));t.setGravity(Gravity.CENTER);
    }
    ImageView symbol(LinearLayout a,int res,int size,int color,int area){
        ImageView v=new ImageView(this);v.setImageDrawable(glyph(res,size,color));v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        pad(v,(area-size)/2,(area-size)/2);a.addView(v,dp(area),dp(area));return v;
    }
    ImageView icon(LinearLayout a,int res,String desc,int color,Runnable r){
        ImageView v=symbol(a,res,22,color,48);v.setContentDescription(desc);hit(v,r);return v;
    }
    TextView center(TextView t){t.setGravity(Gravity.CENTER);return t;}
    TextView link(LinearLayout a,String s,Runnable r){
        TextView t=center(txt(a,s,14,mint,true,0));hit(t,r);if(a.getOrientation()==0)fit(t,-2,-2);return t;
    }
    LinearLayout section(String name,String right,Runnable action){
        LinearLayout a=box(body,true,12);weight(txt(a,name,19,ink,true,0),0);link(a,right,action);return a;
    }
    LinearLayout bar(String name,Runnable back){
        LinearLayout a=box(body,true,0);a.setMinimumHeight(dp(56));
        icon(a,R.drawable.ic_back,"Back",ink,back);weight(center(txt(a,name,16,ink,true,0)),0);
        return a;
    }
    void spacer(LinearLayout a){a.addView(new View(this),dp(48),1);}
    TextView title(String s){return txt(body,s,32,ink,true,12);}
    LinearLayout entry(LinearLayout list,int sym,String text,String sub,Runnable r){
        rule(list);LinearLayout row=box(list,true,0);if(r!=null)hit(row,r);
        row.setMinimumHeight(dp(72));pad(row,0,8);
        if(sym!=0)symbol(row,sym,22,mint,24);
        LinearLayout copy=box(row,false,0);weight(copy,sym==0?0:12);
        txt(copy,text,16,ink,true,0);if(!sub.isEmpty())txt(copy,sub,13,muted,false,2);
        return row;
    }
    void arrow(LinearLayout a,int res,String t,String sub,Runnable r){
        symbol(entry(a,res,t,sub,r),R.drawable.ic_next,18,muted,20);
    }
    void toggle(LinearLayout a,int res,String t,String sub,boolean yes,Runnable r){
        LinearLayout row=entry(a,res,t,sub,r);
        row.setStateDescription(yes?"On":"Off");
        FrameLayout track=new FrameLayout(this);row.addView(track,dp(44),dp(26));
        track.setBackground(yes?shape(mint,15):shape(muted,15));
        View dot=new View(this);dot.setBackground(shape(yes?on:panel,10));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(dp(18),dp(18),Gravity.CENTER_VERTICAL|(yes?Gravity.END:Gravity.START));
        lp.setMargins(dp(4),0,dp(4),0);track.addView(dot,lp);
    }
    void weight(View v,int margin){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.leftMargin=dp(margin);v.setLayoutParams(p);
    }
    TextView txt(LinearLayout parent,String s,int size,int color,boolean bold,int gap){
        TextView v=new TextView(this);v.setText(s);v.setTextColor(color);v.setTextSize(size);
        v.setTypeface(bold?strong:font);v.setIncludeFontPadding(false);
        v.setLetterSpacing(size>=25?-.043f:size>=16?-.022f:-.01f);
        v.setLineHeight((int)((size>=20?size*1.21f:size*1.41f)*getResources().getDisplayMetrics().scaledDensity));
        add(parent,v,gap);return v;
    }
    TextView label(LinearLayout p,String s){
        TextView t=txt(p,s,11,muted,true,20);t.setLetterSpacing(.12f);return t;
    }
    TextView btn(LinearLayout parent,String s,int color,Runnable click){
        boolean filled=color==mint;TextView v=center(txt(parent,s,compact()?14:15,filled?on:ink,true,10));
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x298b9cff),filled?shape(color,16):outline(panel,16),null));
        pad(v,6,8);hit(v,click);v.setMinHeight(dp(56));
        if(parent.getOrientation()==0)weight(v,parent.getChildCount()==1?0:10);return v;
    }
    void toast(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
    long now(){return System.currentTimeMillis();}
    void theme(){
        dark=prefs.getBoolean("dark",true);
        bg=dark?Color.BLACK:0xfffafaf8;ink=dark?0xfff2f2f5:0xff151518;muted=dark?0xff9a9aa2:0xff5f6068;
        panel=soft=red=dark?0xff0d0d0f:Color.WHITE;line=dark?0xff1c1c21:0xffe8e8e4;
        int accent=prefs.getInt("accent",0);mint=honey=(dark?darkAccents:lightAccents)[accent];on=dark?Color.BLACK:Color.WHITE;wash=(mint&0xffffff)|(dark?0x26000000:0x18000000);
        reduce=prefs.getBoolean("reduced",false);
        font=Typeface.createFromAsset(getAssets(),"inter.ttf");
        medium=Typeface.create(font,510,false);strong=Typeface.create(font,610,false);
        getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        prefs=Reminder.prefs(this);vault=new Vault(this);Ring.channel(this);
        new java.io.File(getNoBackupFilesDir(),"phrase.bin").delete();
        try{e=Reminder.get(this);}catch(Exception ex){
            new AlertDialog.Builder(this).setTitle("Private storage unavailable").setMessage("Unlock the phone and reopen Kairo. Your data has not been overwritten.")
              .setCancelable(false).setPositiveButton("Close",(d,w)->finish()).show();return;
        }
        theme();
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(bg);
        getWindow().setDecorFitsSystemWindows(false);
        root.setOnApplyWindowInsetsListener((v,i)->{
            Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(a.left,a.top,a.right,a.bottom);return i;});
        scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=new LinearLayout(this);body.setOrientation(1);scroll.addView(body);
        body.setPadding(dp(side()),dp(8),dp(side()),dp(24));
        nav=box(root,true,0);nav.setPadding(dp(8),dp(10),dp(8),dp(6));nav.setBackgroundColor(bg);
        setContentView(root);
        page=prefs.getBoolean("intro4",false)||!e.runs.isEmpty()||Ring.playing?0:8;
        Object retained=getLastNonConfigurationInstance();
        if(retained instanceof Routine){draft=(Routine)retained;editing=true;page=2;}
        if(state!=null&&!editing){
            int n=state.getInt("screen",page);
            if(n==0||n==1||n==2||n==3||n==4||n==9||n==10||n==11||n==12||n==13||n==14||n==15)page=n;
            homeBack=state.getInt("homeBack",0);
        }
        render();
    }
    protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("screen",page);b.putInt("homeBack",homeBack);}
    public Object onRetainNonConfigurationInstance(){return editing?draft:null;}
    void go(int n){
        stopMic("");page=n;editing=false;draft=null;render();scroll.scrollTo(0,0);
        if(motion()){body.setAlpha(.35f);body.animate().alpha(1).setDuration(180).start();}
    }
    void navigation(){
        String[] names={"Home","Library","Create","Timers","Settings"};
        int[] dest={0,1,-1,3,9},icons={R.drawable.ic_home,R.drawable.ic_library,R.drawable.ic_plus,R.drawable.ic_timer,R.drawable.ic_settings};
        for(int i=0;i<5;i++){
            int n=dest[i];boolean sel=page==n||page==2&&i==1;
            if(i==2){ImageView plus=icon(nav,icons[i],"New routine",on,this::create);plus.setBackground(shape(mint,16));continue;}
            TextView t=center(txt(nav,names[i],11,sel?mint:muted,true,0));weight(t,0);
            t.setCompoundDrawables(null,glyph(icons[i],22,t.getCurrentTextColor()),null,null);
            t.setSelected(sel);t.setCompoundDrawablePadding(dp(4));hit(t,()->{if(n==1){query="";category=-1;limit=0;expanded=false;}go(n);});
            t.setMinHeight(dp(54));
        }
    }
    void render(){
        if(e==null)return;
        version=Reminder.revision;ticks.clear();speech=null;prompt=null;
        wasPlaying=Ring.playing;wasLocked=e.locked(now());
        body.removeAllViews();nav.removeAllViews();
        boolean tabs=!editing&&(page<4||page==9);
        nav.setVisibility(tabs?View.VISIBLE:View.GONE);if(tabs)navigation();
        if(editing){editor();return;}
        switch(page){
            case 0:today();break;
            case 1:explore();break;
            case 2:saved();break;
            case 3:multiple();break;
            case 4:privacy();break;
            case 5:details();break;
            case 6:timer();break;
            case 7:voice();break;
            case 8:intro();break;
            case 9:settings();break;
            case 10:homeSettings();break;
            case 11:chooseInterests();break;
            case 12:recentPage();break;
            case 13:insights();break;
            case 14:schedules();break;
            case 15:preferences();break;
        }
    }
    boolean commit(){
        boolean ok=Reminder.commit(this);
        if(!ok)toast("Check storage and alarm access. Changes may not have been scheduled.");
        return ok;
    }
    boolean exact(){return Reminder.manager(this).canScheduleExactAlarms();}
    void access(){
        try{
            if(checkSelfPermission(POST_NOTIFICATIONS)!=0&&!prefs.getBoolean("asked",false)){
                prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{POST_NOTIFICATIONS},2);
            }else if(!Ring.notifications(this))startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
            else if(!exact())startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName())));
            else{Reminder.restore(this);render();}
        }catch(RuntimeException ex){toast("Allow notifications and Alarms & reminders in Settings.");}
    }
    AlertDialog dialog(String title,View content,String button,Runnable action){
        AlertDialog d=new AlertDialog.Builder(this,dark?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
            .setTitle(title).setView(content).setPositiveButton(button,(a,w)->action.run()).setNegativeButton("Back",null).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.getWindow().setBackgroundDrawable(outline(panel,28));d.getWindow().setGravity(Gravity.BOTTOM);
        d.show();d.getWindow().setLayout(-1,-2);
        if(motion()){View sheet=d.getWindow().getDecorView();sheet.setTranslationY(dp(24));sheet.setAlpha(0);sheet.animate().translationY(0).alpha(1).setDuration(260).start();}
        for(int a:new int[]{-1,-2}){d.getButton(a).setTextColor(mint);d.getButton(a).setMinHeight(dp(48));}
        d.getButton(-1).setFilterTouchesWhenObscured(true);return d;
    }
    LinearLayout form(){
        LinearLayout p=new LinearLayout(this);p.setOrientation(1);p.setPadding(dp(24),dp(10),dp(24),dp(12));return p;
    }
    ScrollView wrap(LinearLayout p){ScrollView s=new ScrollView(this);s.addView(p);return s;}
    void ask(String title,String detail,String action,Runnable yes){
        LinearLayout f=form();txt(f,detail,16,ink,false,3);dialog(title,wrap(f),action,yes);
    }
    void brand(boolean mic){
        LinearLayout a=box(body,true,0);a.setMinimumHeight(dp(56));
        symbol(a,R.drawable.mark,30,mint,32);
        weight(txt(a,"Kairo",26,ink,true,0),8);
        if(mic){
            FrameLayout frame=new FrameLayout(this);a.addView(frame,-2,-2);
            TextView badge=new TextView(this);badge.setText("Mic off");badge.setTextColor(muted);badge.setTextSize(13);
            badge.setTypeface(medium);badge.setBackground(outline(panel,24));pad(badge,12,8);
            leading(badge,R.drawable.ic_off,16);frame.addView(badge,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
            hit(frame,()->openVoice(0));frame.setContentDescription("Microphone off. Voice activation");
        }
    }
    Horizon hero(){
        Horizon a=new Horizon(this);add(body,a,16);a.setBackground(outline(panel,20));
        a.setMinimumHeight(dp(224));pad(a,compact()?16:24,24);
        return a;
    }
    void reminders(){
        if(!Ring.notifications(this)||!exact()||Reminder.problem){
            LinearLayout a=card(panel);txt(a,"Set up alerts",18,ink,true,0);
            txt(a,"Allow notifications and Alarms & reminders for on-time alerts.",14,muted,false,4);
            btn(a,!Ring.notifications(this)?"Allow notifications":!exact()?"Allow exact alarms":"Retry scheduling",mint,this::access);
        }
        if(!Reminder.recent.isEmpty()||Ring.playing){
            LinearLayout a=card(panel);
            txt(a,Reminder.recent.isEmpty()?"Alarm ringing":Reminder.recent,15,ink,true,0);
            link(a,"Dismiss update",()->{Reminder.silence(this);getSystemService(NotificationManager.class).cancel(25);Reminder.recent="";render();});
        }
    }
    void today(){
        brand(true);LinearLayout header=box(body,true,16);weight(txt(header,"Today",32,ink,true,0),0);
        fit(txt(header,android.text.format.DateFormat.format("EEE, MMM d",now()).toString(),14,muted,false,0),-2,-2);
        if(!e.runs.isEmpty()){
            section("Active timers","See all",()->go(3));live(e.runs.get(0));
        }else if(e.showFeature){
            Horizon a=hero();Routine pick=e.featured(catalog);
            int group=Arrays.asList(Library.groups).indexOf(pick.category);
            String categoryLabel=group<0?"Custom":cat(group);
            TextView k=txt(a,categoryLabel.toUpperCase(Locale.ROOT)+"   /   "+(e.featureId.isEmpty()?"FOR YOU":"PINNED"),11,mint,true,0);
            k.setLetterSpacing(.10f);
            TextView title=txt(a,name(pick),compact()?24:27,ink,true,12);
            title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);
            title.setPadding(0,0,dp(54),0);hit(title,()->preview(pick));
            txt(a,describe(pick),14,ink,false,0);
            TextView start=btn(a,"Start routine",mint,()->launch(pick));leading(start,R.drawable.ic_play,17);pad(start,18,8);
            start.setMinHeight(dp(48));start.setBackground(shape(mint,28));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.topMargin=dp(24);start.setLayoutParams(p);
        }
        if(e.showTools){
            LinearLayout tools=box(body,!big(),12);
            leading(btn(tools,"Quick timer",panel,()->stage(-1,true)),R.drawable.ic_timer,20);
            leading(btn(tools,"New routine",panel,this::create),R.drawable.ic_plus,20);
        }
        reminders();
        if(e.locked(now())||Ring.playing)resetButton();
        if(e.keepRecent&&!e.recent.isEmpty()){
            section("Recent","See all",()->go(12));
            LinearLayout last=list(body,6);
            for(int i=0;i<Math.min(2,e.recent.size());i++)routineRow(last,e.recent.get(i),false);
        }
        if(!e.interests.isEmpty()){
            section("Your categories","Edit",()->{homeBack=0;go(11);});
            LinearLayout cats=list(body,6);
            for(int g:e.interests){
                Routine pick=Library.ranked(catalog,g,"",0,e).get(0);
                arrow(cats,tiles[g],cat(g),name(pick),()->{category=g;expanded=false;limit=0;query="";go(1);});
            }
        }
        if(e.showFavorites){
            section("Favorites","See all",()->openSaved(0));
            LinearLayout f=list(body,6);int n=0;
            for(Routine r:e.saved)if(r.favorite&&n++<3)routineRow(f,r,false);
            if(n==0)arrow(f,R.drawable.ic_heart,"Find a routine","Tap a heart to pin it here.",()->go(1));
        }
        if(!e.showFeature&&!e.showTools&&!e.showFavorites&&e.interests.isEmpty()&&e.recent.isEmpty()&&e.runs.isEmpty())
            btn(body,"Browse routines",mint,()->go(1));
        link(body,"Customize Home",()->{homeBack=0;go(10);});
    }
    void recentPage(){
        spacer(bar("Recent routines",()->go(0)));
        txt(body,"Your last five starts. Tap play to start a fresh timer with the same settings.",14,muted,false,8);
        LinearLayout f=list(body,16);
        for(Routine r:e.recent)routineRow(f,r,false);
        link(body,"Clear recent routines",()->ask("Clear recent routines?","Favorites, saved routines and active timers will stay.","Clear",()->{
            e.recent.clear();commit();go(0);
        }));
    }
    void recentSwitch(LinearLayout f){
        toggle(f,R.drawable.ic_timer,"Recent routines","Keep the last five routines and notes encrypted on this device. Turning off clears them.",e.keepRecent,()->{
            if(e.keepRecent&&!e.recent.isEmpty())ask("Turn off recent routines?","Remove recent copies. Saved routines stay.","Turn off",()->{e.setRecent(false);commit();render();});
            else{e.setRecent(!e.keepRecent);commit();render();}
        });
    }
    void homeSettings(){
        spacer(bar("Customize Home",()->go(homeBack)));
        LinearLayout f=list(body,12);
        arrow(f,R.drawable.ic_library,"Your categories",e.interests.isEmpty()?"Choose up to three":interestSummary(),()->go(11));
        toggle(f,R.drawable.ic_home,"Featured routine",name(e.featured(catalog)),e.showFeature,()->{e.showFeature=!e.showFeature;commit();render();});
        toggle(f,R.drawable.ic_plus,"Quick actions","Quick timer and New routine",e.showTools,()->{e.showTools=!e.showTools;commit();render();});
        toggle(f,R.drawable.ic_heart,"Favorites","Show pinned shortcuts",e.showFavorites,()->{e.showFavorites=!e.showFavorites;commit();render();});
        recentSwitch(f);
        if(!e.featureId.isEmpty())link(body,"Use automatic featured routine",()->{e.featureId="";commit();render();});
        txt(body,"Open a routine and tap Feature on Home to keep it at the top. Active timers always take priority.",14,muted,false,16);
        btn(body,"View Home",mint,()->go(0));
    }
    String interestSummary(){
        ArrayList<String> names=new ArrayList<>();for(int g:e.interests)names.add(cat(g));
        return TextUtils.join(" · ",names);
    }
    void chooseInterests(){
        boolean intro=!prefs.getBoolean("intro4",false);
        if(!intro)spacer(bar("Your categories",()->go(0)));
        title("What fits your day?");
        txt(body,"Choose up to three in order. The first guides your featured routine unless you pin one. All eight stay in Library.",14,muted,false,8);
        if(intro)link(body,"Skip for now",()->{e.interests.clear();finishIntro();});
        LinearLayout f=list(body,12);
        for(int g=0;g<8;g++){
            int k=g,position=e.interests.indexOf(g);
            LinearLayout row=entry(f,tiles[g],cat(g),position<0?"":"Choice "+(position+1),()->{
                if(!e.choose(k)){toast("Remove a choice before adding another.");return;}
                if(!intro)commit();render();
            });
            row.setSelected(position>=0);row.setStateDescription(position<0?"Not selected":"Choice "+(position+1));
            symbol(row,position<0?R.drawable.ic_plus:R.drawable.ic_minus,18,position<0?muted:mint,24);
        }
        btn(body,intro?"Continue":"View Home",mint,()->{if(intro)finishIntro();else go(0);});
    }
    void finishIntro(){
        if(commit()){prefs.edit().putBoolean("intro4",true).apply();go(0);}
    }
    void resetButton(){
        btn(body,e.runs.isEmpty()&&!Ring.playing?"Reset voice lock":"Cancel all & reset voice",panel,()->ask("Reset this session?","Current timers will stop. Recurring schedules stay enabled. Saved routines and your voice pattern stay on the phone. The microphone stays off.","Reset",()->{
            e.clear();Reminder.silence(this);getSystemService(NotificationManager.class).cancel(25);Reminder.recent="";commit();go(0);
        }));
    }
    void multiple(){
        LinearLayout a=box(body,true,6);weight(txt(a,"Timers",32,ink,true,0),0);icon(a,R.drawable.ic_plus,"Quick timer",ink,()->stage(-1,true));
        LinearLayout menu=box(body,true,4);
        weight(link(menu,"Schedules",()->{planBack=3;go(14);}),0);
        weight(link(menu,"Insights",()->{reportBack=3;reportPage=0;historySize=12;go(13);}),0);
        int n=e.runs.size();txt(body,n+" active  ·  Managed on this device",14,muted,false,4);reminders();
        if(n==0)empty("No active timers","Start a routine or create a quick timer.","Browse routines",()->go(1));
        for(Run j:e.runs)live(j);
        if(e.locked(now())||Ring.playing)resetButton();
    }
    String name(Routine r){return r.name.equals("Pomodoro 25 / 5")?"Pomodoro":r.name;}
    static String time(long t){return t>=3600?String.format(Locale.US,"%d:%02d:%02d",t/3600,t/60%60,t%60):String.format(Locale.US,"%02d:%02d",t/60,t%60);}
    void showTime(Run j,TextView clock,Dial dial){
        Runnable r=()->{
            if(j.pos>=j.r.count())return;
            long t=j.remaining(now());String s=time((t+999)/1000);
            if(!s.contentEquals(clock.getText())){clock.setText(s);clock.setContentDescription(duration((t+999)/1000)+" remaining");}
            dial.progress(Math.min(1,t/(j.step().seconds*1000f)));
        };
        ticks.add(r);r.run();
    }
    void live(Run j){
        LinearLayout a=group(body,12,20,14),l=box(a,true,0);tile(l,j.r);
        LinearLayout title=box(l,false,0);weight(title,12);
        txt(title,name(j.r),16,ink,true,0);txt(title,(j.waiting?"Ready":j.due==0?"Paused":j.step().name)+"  ·  "+(j.pos+1)+"/"+j.r.count(),13,muted,false,2);
        icon(l,R.drawable.ic_more,"Timer options",ink,()->runOptions(j));
        LinearLayout row=box(a,true,12);TextView t=txt(row,"",38,ink,true,0);weight(t,0);t.setTypeface(medium);t.setFontFeatureSettings("tnum");
        t.setAutoSizeTextTypeUniformWithConfiguration(18,40,1,2);t.setMaxLines(1);hit(t,()->openTimer(j));
        ImageView change=icon(row,j.due==0?R.drawable.ic_play:R.drawable.ic_pause,j.due==0?"Resume":"Pause",mint,()->pause(j));
        change.setBackground(outline(wash,32));
        Dial bar=new Dial(this,true);add(a,bar,14);fit(bar,-1,5);showTime(j,t,bar);
        LinearLayout controls=box(a,true,6);
        link(controls,"+1 min",()->extend(j));weight(newSpace(controls),0);link(controls,"Open timer  ›",()->openTimer(j));
    }
    View newSpace(LinearLayout p){View v=new View(this);p.addView(v);return v;}
    void pause(Run j){if(e.runs.contains(j)){j.toggle(now());commit();render();}}
    void extend(Run j){if(e.runs.contains(j)){j.extend(60);commit();toast("One minute added");}}
    void skip(Run j){
        if(!e.runs.contains(j))return;
        if(!j.advance(now(),false))e.runs.remove(j);
        commit();render();
    }
    void end(Run j){
        ask("End "+name(j.r)+"?","Other timers will keep running.","End timer",()->{e.runs.remove(j);commit();if(page==6)go(3);else render();});
    }
    void runOptions(Run j){
        LinearLayout f=form();txt(f,j.step().name+"   ·   "+duration(j.step().seconds),16,ink,true,0);
        if(!j.step().note.isEmpty())txt(f,j.step().note,14,muted,false,8);
        AlertDialog d=dialog(name(j.r),wrap(f),"End timer",()->end(j));
        btn(f,"Skip stage",panel,()->{d.dismiss();skip(j);});
        btn(f,page==6?"All timers":"Open timer",panel,()->{d.dismiss();if(page==6)go(3);else openTimer(j);});
    }
    int[] origin;
    void openTimer(Run j){
        origin=null;
        if(motion()&&source!=null&&source.isAttachedToWindow()){
            origin=new int[2];source.getLocationInWindow(origin);
            origin[0]+=source.getWidth()/2;origin[1]+=source.getHeight()/2;
        }
        target=j;go(6);
    }
    void fly(View v){
        int[] xy=origin;origin=null;if(xy==null||!motion())return;
        v.post(()->{
            if(!v.isAttachedToWindow())return;
            int[] to=new int[2];v.getLocationInWindow(to);
            v.setTranslationX(xy[0]-to[0]-v.getWidth()/2);v.setTranslationY(xy[1]-to[1]-v.getHeight()/2);
            v.setScaleX(.18f);v.setScaleY(.18f);v.setAlpha(.4f);
            v.animate().translationX(0).translationY(0).scaleX(1).scaleY(1).alpha(1).setDuration(320)
                .setInterpolator(t->(float)(1-Math.exp(-8*t)*(Math.cos(4.32*t)+1.85*Math.sin(4.32*t)))).start();
        });
    }
    void control(LinearLayout a,int id,String title,boolean main,Runnable action){
        LinearLayout col=box(a,false,0);weight(col,0);col.setGravity(Gravity.CENTER_HORIZONTAL);
        int size=main?80:64;
        ImageView v=symbol(col,id,main?32:26,main?on:ink,size);v.setBackground(main?shape(mint,48):outline(panel,48));
        center(txt(col,title,13,main?ink:muted,true,8));hit(col,action);col.setContentDescription(title);
    }
    void timer(){
        Run j=target;
        if(j==null||!e.runs.contains(j)){
            spacer(bar("Timer",()->go(0)));reminders();empty("Session complete","Your saved routine is ready for next time.","Back to Home",()->go(0));return;
        }
        LinearLayout a=box(body,true,0);icon(a,R.drawable.ic_down,"Minimize",ink,()->go(0));
        weight(center(txt(a,name(j.r),16,ink,true,0)),0);icon(a,R.drawable.ic_more,"Timer options",ink,()->runOptions(j));
        boolean pom=j.r.steps.size()%2==0&&j.r.steps.get(0).name.startsWith("Focus ")&&j.r.steps.get(1).name.contains("break");
        String stage=pom&&j.pos%2==0?"Round "+(j.pos/2+1)+" of "+(j.r.count()/2):j.step().name;
        TextView kind=center(label(body,pom?(j.pos%2==0?"FOCUS SESSION":"RECOVERY"):"STAGE "+(j.pos+1)+" OF "+j.r.count()));kind.setTextColor(mint);
        TextView headline=center(txt(body,stage,30,ink,true,6));headline.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        int size=Math.max(160,Math.min(304,getResources().getConfiguration().screenWidthDp-2*side()));
        FrameLayout circle=new FrameLayout(this);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(size),dp(size));lp.gravity=Gravity.CENTER;lp.topMargin=dp(16);body.addView(circle,lp);
        Dial dial=new Dial(this,false);circle.addView(dial,-1,-1);
        LinearLayout info=new LinearLayout(this);info.setOrientation(1);
        circle.addView(info,new FrameLayout.LayoutParams(dp((int)(size*.74)),-2,Gravity.CENTER));
        TextView t=center(txt(info,"",64,ink,false,0));t.setTypeface(medium);t.setLetterSpacing(-.06f);t.setFontFeatureSettings("tnum");
        t.setMaxLines(1);t.setAutoSizeTextTypeUniformWithConfiguration(20,64,1,2);
        center(txt(info,j.waiting?"Ready to begin":j.due==0?"Paused":pom&&j.pos%2==0?"Focus remaining":"Time remaining",14,muted,false,0));
        showTime(j,t,dial);fly(circle);
        if(!j.step().note.isEmpty()&&(!j.r.id.startsWith("preset:")||!pom))center(txt(body,j.step().note,14,muted,false,8));
        if(Ring.playing)link(body,"Dismiss ringing alert",()->{Reminder.silence(this);render();});
        boolean last=j.pos+1==j.r.count();Step next=last?null:j.r.step(j.pos+1);
        LinearLayout up=list(body,16),r=box(up,true,0);r.setMinimumHeight(dp(80));symbol(r,pom?R.drawable.ic_tea:R.drawable.ic_next,24,mint,28);
        LinearLayout copy=box(r,false,0);weight(copy,14);txt(copy,"Up next",14,muted,false,0);
        txt(copy,last?"Session complete":next.name,16,ink,true,0);if(!last)fit(txt(r,duration(next.seconds).trim(),15,muted,false,0),-2,-2);
        LinearLayout controls=box(body,true,24);
        control(controls,R.drawable.ic_plus,"+1 min",false,()->extend(j));
        control(controls,j.due==0?R.drawable.ic_play:R.drawable.ic_pause,j.waiting?"Begin":j.due==0?"Resume":"Pause",true,()->pause(j));
        control(controls,R.drawable.ic_skip,last?"Finish":"Skip",false,()->skip(j));
        TextView stop=link(body,"End routine",()->end(j));stop.setTextColor(muted);stop.setMinHeight(dp(64));
    }
    void focusSetup(){
        LinearLayout f=form();
        EditText title=input(f,"Subject or task","Study session",60,false);
        EditText note=input(f,"Goal for this session","",400,false);
        LinearLayout x=box(f,true,0),y=box(f,true,8);
        EditText[] inputs=new EditText[4];
        for(int i=0;i<4;i++){
            LinearLayout col=box(i<2?x:y,false,0);weight(col,i%2*7);
            inputs[i]=input(col,new String[]{"Focus (min)","Break (min)","Final break (min)","Rounds (1–50)"}[i],new String[]{"30","5","20","4"}[i],3,true);
        }
        txt(f,"The long break replaces the last short break. Review each stage before saving.",14,muted,false,10);
        AlertDialog d=dialog("Custom Pomodoro",wrap(f),"Build",()->{});
        d.getButton(-1).setOnClickListener(v->{
            int focus=val(inputs[0]),rest=val(inputs[1]),last=val(inputs[2]),cycles=val(inputs[3]);
            if(focus==0||rest==0||last==0||cycles<1||cycles>50||str(title).isEmpty()){
                toast("Enter a subject, positive durations and 1–50 rounds.");return;
            }
            Routine r=Library.pomodoro(focus,rest,cycles,last);r.name=str(title);
            if(!r.valid()){toast("Keep the session under 24 hours.");return;}
            if(!str(note).isEmpty())for(int j=0;j<r.steps.size();j+=2)r.steps.get(j).note=str(note);
            d.dismiss();edit(r,false);
        });
    }
    final int[] tiles={R.drawable.ic_book,R.drawable.ic_work,R.drawable.ic_drop,R.drawable.ic_fitness,R.drawable.ic_leaf,R.drawable.ic_home,R.drawable.ic_tea,R.drawable.ic_skills};
    final int[] night={0xffa9a1ea,0xffe0b27c,0xff83b8dc,0xffdf9085,0xff8ec7ad,0xffc5a1c8,0xffddaa89,0xffbcbd85};
    final int[] day={0xff6256a1,0xff86501d,0xff235f89,0xff9f493e,0xff2e6952,0xff824b87,0xff8e5023,0xff64662c};
    void tile(LinearLayout a,Routine r){
        int i=Arrays.asList(Library.groups).indexOf(r.category);int color=i<0?mint:(dark?night:day)[i];
        symbol(a,i<0?R.drawable.ic_timer:tiles[i],22,color,44).setBackground(shape((color&0xffffff)|0x1a000000,15));
    }
    String describe(Routine r){
        if(r.id.equals("preset:HIIT")||r.id.equals("preset:Tabata-style timer"))return r.steps.get(0).seconds+"s on · "+r.steps.get(1).seconds+"s rest · "+r.repeat+" rounds";
        if(r.id.equals("preset:Plank timer"))return "1 min · Spoken cues";
        if(r.name.equals("Pomodoro 25 / 5"))return "25 min focus · 5 min break";
        if(r.steps.size()==1&&r.repeat>1)return "Every "+duration(r.steps.get(0).seconds).trim()+" · "+r.repeat+" times";
        return duration(r.length()).trim();
    }
    void routineRow(LinearLayout p,Routine r,boolean heart){routineRow(p,r,heart,"");}
    void routineRow(LinearLayout p,Routine r,boolean heart,String tag){
        rule(p);LinearLayout row=box(p,true,0);row.setMinimumHeight(dp(72));
        LinearLayout open=box(row,true,0);weight(open,0);hit(open,()->preview(r));open.setMinimumHeight(dp(72));
        tile(open,r);LinearLayout copy=box(open,false,0);weight(copy,12);
        pad(copy,0,10);
        if(!tag.isEmpty())txt(copy,tag,12,mint,true,0);
        txt(copy,name(r),16,ink,true,0);txt(copy,describe(r),13,muted,false,2);
        if(heart)heart(row,r);else{
            FrameLayout play=new FrameLayout(this);row.addView(play,dp(48),dp(48));hit(play,()->launch(r));play.setContentDescription("Start "+name(r));
            ImageView v=new ImageView(this);v.setImageDrawable(glyph(R.drawable.ic_play,16,mint));pad(v,10,10);v.setBackground(shape(wash,18));
            play.addView(v,new FrameLayout.LayoutParams(dp(36),dp(36),Gravity.CENTER));
        }
    }
    Routine stored(Routine r){for(Routine saved:e.saved)if(saved.id.equals(r.id))return saved;return null;}
    Routine undo;
    final Runnable expireUndo=()->{undo=null;if(resumed&&!editing&&(page==2||page==5))render();};
    void undoChip(){
        if(undo==null)return;
        link(body,"Removed from favorites   ·   Undo",()->{
            if(undo!=null&&e.saved.contains(undo)){undo.favorite=true;commit();}
            h.removeCallbacks(expireUndo);undo=null;render();
        });
    }
    void heart(LinearLayout row,Routine r){
        Routine s=stored(r);boolean pinned=s!=null&&s.favorite;
        ImageView v=icon(row,pinned?R.drawable.ic_liked:R.drawable.ic_heart,pinned?"Unpin from Home":"Pin to Home",mint,()->{
            Routine saved=stored(r);
            if(saved==null){saved=r.copy();e.saved.add(saved);}
            saved.favorite=!pinned;h.removeCallbacks(expireUndo);
            undo=pinned?saved:null;if(undo!=null)h.postDelayed(expireUndo,5000);
            commit();render();
        });v.setSelected(pinned);
    }
    void openSaved(int from){savedBack=from;go(2);}
    String cat(int i){return i==6?"Cooking":Library.groups[i];}
    void browse(int group){
        category=group;expanded=false;render();scroll.scrollTo(0,0);
    }
    void durationMenu(){
        LinearLayout f=form();AlertDialog d=dialog("Total time",wrap(f),"Done",()->{});
        for(int m:new int[]{0,5,15,30,60}){
            String name=m==0?"Any length":"Up to "+m+" minutes";
            btn(f,name,m==limit?mint:panel,()->{limit=m;d.dismiss();browse(category);});
        }
    }
    void explore(){
        LinearLayout a=box(body,true,0);if(category>=0)icon(a,R.drawable.ic_back,"All categories",ink,()->browse(-1));
        weight(txt(a,category<0?"Library":cat(category),category<0?32:26,ink,true,0),0);
        icon(a,R.drawable.ic_heart,"Favorites",ink,()->{libraryY=scroll.getScrollY();openSaved(1);});

        LinearLayout search=box(body,true,16);search.setBackground(outline(panel,16));pad(search,12,2);
        symbol(search,R.drawable.ic_search,20,muted,24);
        EditText field=new EditText(this);field.setHint("Search routines or stages");field.setHintTextColor(muted);field.setTextColor(ink);
        field.setTextSize(15);field.setTypeface(font);field.setSingleLine();field.setBackground(null);field.setText(query);field.setMinHeight(dp(48));
        field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);search.addView(field);weight(field,12);
        LinearLayout tools=box(body,true,4);
        weight(txt(tools,category<0?"Categories":"Routines",17,ink,true,0),0);
        link(tools,limit==0?"Any length  ▾":"≤ "+limit+" min  ▾",this::durationMenu);
        LinearLayout results=box(body,false,0);
        field.addTextChangedListener(new Watch(){public void afterTextChanged(Editable x){query=x.toString();expanded=false;results(results);}});
        results(results);
    }
    abstract class Watch implements TextWatcher{
        public void beforeTextChanged(CharSequence s,int start,int count,int after){}
        public void onTextChanged(CharSequence s,int start,int before,int count){}
    }
    void results(LinearLayout out){
        out.removeAllViews();
        boolean searching=!query.trim().isEmpty();
        LinearLayout categories=null;
        for(int order=0;order<Library.groups.length;order++){
            int i=e.groupAt(order);
            if(category>=0&&category!=i)continue;
            int group=i;
            ArrayList<Routine> rows=Library.ranked(catalog,i,query,limit,e);
            if(rows.isEmpty())continue;
            Routine first=rows.get(0);
            boolean frequent=e.uses(first)>=2;
            if(category<0&&!searching){
                if(categories==null)categories=list(out,0);
                String hint=frequent?"Most used by you":Library.pick(i,first)<3?"Top pick":"Try";
                arrow(categories,tiles[i],cat(i),hint+" · "+name(first),()->browse(group));
                continue;
            }
            if(category<0)txt(out,cat(i)+" · "+rows.size(),18,ink,true,12);
            int visible=expanded||searching&&category>=0?rows.size():Math.min(3,rows.size());
            if(!searching){
                String heading=expanded?"All "+rows.size()+" routines":frequent?"Your picks":limit==0?"Recommended":"Fits your time";
                txt(out,heading,14,muted,true,8);
            }
            LinearLayout card=list(out,10);
            for(int x=0;x<visible;x++){
                Routine r=rows.get(x);
                String tag=x==0&&frequent?"Most used by you":Library.pick(i,r)==0?"Top pick":Library.pick(i,r)<3?"Recommended":"";
                routineRow(card,r,false,tag);
            }
            if(visible<rows.size())link(out,"See all "+rows.size()+" · "+cat(i),()->{
                if(category<0)browse(group);else{expanded=true;results(out);}
            });
            else if(expanded)link(out,"Show fewer",()->browse(group));
            if(category==0&&!searching)link(out,"Custom Pomodoro",this::focusSetup);
            if(category==3&&!searching)link(out,"Build a workout",()->{for(Routine w:catalog)if(w.id.equals("preset:Custom workout")){edit(w,false);break;}});
        }
        if(out.getChildCount()==0){
            txt(out,"No routines found",20,ink,true,28);
            link(out,"Clear search and filters",()->{query="";limit=0;browse(-1);});
        }
    }
    void saved(){
        spacer(bar("Favorites",()->returnTo(savedBack)));
        title("Saved routines");undoChip();txt(body,"Your shortcuts are pinned to Home.",14,muted,false,6);
        for(int k=0;k<2;k++){
            ArrayList<Routine> choices=new ArrayList<>();
            for(Routine r:e.saved)if(r.favorite==(k==0))choices.add(r);
            if(choices.isEmpty()){if(k==0)empty("No favorites yet","Tap the heart on a routine to pin it here.","Find a routine",()->go(1));continue;}
            label(body,k==0?"FAVORITES   /   "+choices.size():"OTHER SAVED ROUTINES");
            LinearLayout a=list(body,12);for(Routine r:choices)routineRow(a,r,true);
        }
        leading(btn(body,"Build a routine",panel,this::create),R.drawable.ic_plus,18);
    }
    void returnTo(int n){go(n);if(n==1)scroll.post(()->scroll.scrollTo(0,libraryY));}
    void preview(Routine r){
        if(page==1)libraryY=scroll.getScrollY();
        detailBack=page;detail=r;go(5);
    }
    void details(){
        Routine r=detail;
        LinearLayout top=bar("Routine",()->returnTo(detailBack));heart(top,r);undoChip();
        tile(box(body,true,18),r);title(name(r));
        txt(body,r.category+"   ·   "+duration(r.length()).trim()+" total",14,muted,false,6);
        for(Step step:r.steps)if(step.sound==CUE){
            txt(body,"Spoken progress cues use alarm volume. Change them in the stage editor.",14,muted,false,12);break;
        }
        txt(body,"Session plan",20,ink,true,24);
        LinearLayout p=list(body,12);
        boolean pom=r.id.startsWith("preset:Pomodoro")&&r.steps.size()>2&&!e.saved.contains(r);
        if(pom){
            int n=r.steps.size()/2;
            stepLine(p,R.drawable.ic_book,n+" focus sessions","",duration(r.step(0).seconds).trim()+" each");
            stepLine(p,R.drawable.ic_tea,n==2?"1 short break":(n-1)+" short breaks","",duration(r.step(1).seconds).trim()+" each");
            stepLine(p,R.drawable.ic_moon,"Final break","",duration(r.step(r.steps.size()-1).seconds).trim());
        }else for(Step s:r.steps)stepLine(p,R.drawable.ic_clock,s.name,s.note,duration(s.seconds).trim());
        txt(body,(pom?"The long break replaces the final short break. ":r.repeat>1?"Repeat "+r.repeat+" times. ":"")+
            (r.manual?"Tap Begin between stages.":"Stages advance automatically."),14,muted,false,16);
        if(r.id.equals("preset:Gym rest timer")){
            txt(body,"Start a rest timer",16,ink,true,16);
            for(int sec:new int[]{60,90,120,150,180})btn(body,sec+" seconds",sec==90?mint:panel,()->{
                Routine copy=r.copy();copy.steps.get(0).seconds=sec;launch(copy);
            });
        }else leading(btn(body,"Start routine",mint,()->launch(r)),R.drawable.ic_play,18);
        boolean saved=e.saved.contains(r);
        leading(btn(body,saved?"Edit routine":"Customize",panel,()->edit(r,saved)),R.drawable.ic_edit,18);
        leading(link(body,"Schedule",()->planEditor(r,null)),R.drawable.ic_clock,18);
        leading(link(body,"Voice activation",()->{spoken=r;openVoice(5);}),R.drawable.ic_mic,18);
        if(!e.recent.contains(r)&&!r.category.equals("Quick")){
            boolean featured=e.featureId.equals(r.id)&&e.showFeature;
            link(body,featured?"Remove featured pin":"Feature on Home",()->{
                e.featureId=featured?"":r.id;e.showFeature=true;if(commit())go(0);
            });
        }
        if(saved)link(body,"Delete saved routine",()->ask("Delete routine?","Active timers and separate schedules keep running.","Delete",()->{e.forget(r);commit();go(2);}));
    }
    void stepLine(LinearLayout p,int icon,String name,String sub,String duration){
        LinearLayout a=entry(p,icon,name,sub,null);
        if(big()){a.setOrientation(1);fit(a.getChildAt(1),-1,-2);}
        fit(txt(a,duration,14,muted,false,0),-2,-2);
    }
    void launch(Routine r){
        if(!resumed||!r.valid())return;
        if(!Ring.notifications(this)||!exact()){
            ask("Set up alerts","Kairo needs notifications and Alarms & reminders. Allow both, then start your routine again.","Review access",this::access);return;
        }
        stopMic("");Run j=e.start(r,now());commit();openTimer(j);
    }
    void create(){
        Routine r=new Routine("My routine","Custom");r.steps.add(new Step("Focus",1800,"",CHIME));edit(r,false);
    }
    void edit(Routine r,boolean existing){
        draft=r.copy();
        if(!existing){draft.id=UUID.randomUUID().toString();draft.favorite=true;}
        editing=true;render();scroll.scrollTo(0,0);
    }
    void discard(){ask("Discard edits?","Only saved changes will be kept.","Discard",()->go(page));}
    void saveDraft(){
        if(!draft.valid()){toast("Keep total time under 24 hours and include at least one stage.");return;}
        int at=-1;for(int i=0;i<e.saved.size();i++)if(e.saved.get(i).id.equals(draft.id))at=i;
        if(at<0)e.saved.add(draft);else e.saved.set(at,draft);
        Routine saved=draft;
        if(commit()){editing=false;draft=null;page=2;preview(saved);}
    }
    static final String[] sounds={"Chime","Ring","Silent","Voice cue"};
    void editor(){
        LinearLayout a=bar("Routine builder",this::discard);link(a,"Save",this::saveDraft);
        EditText name=input(body,"Routine name",draft.name,60,false);
        name.addTextChangedListener(new Watch(){public void afterTextChanged(Editable x){draft.name=x.toString();}});
        LinearLayout head=box(body,true,16);weight(txt(head,"Stages",20,ink,true,0),0);
        fit(txt(head,duration(draft.length()/draft.repeat).trim()+" per cycle",13,muted,false,0),-2,-2);
        if(draft.steps.isEmpty())txt(body,"Add your first stage to get started.",14,muted,false,12);
        else{
            LinearLayout list=list(body,12);
            for(int i=0;i<draft.steps.size();i++){
                int k=i;Step s=draft.steps.get(k);rule(list);LinearLayout row=box(list,true,0);row.setMinimumHeight(dp(72));
                ImageView grip=icon(row,R.drawable.ic_drag,"Move or remove "+s.name,muted,()->moveStage(k));
                grip.setOnLongClickListener(v->v.startDragAndDrop(ClipData.newPlainText("stage",""),new View.DragShadowBuilder(row),Integer.valueOf(k),0));
                row.setOnDragListener((v,event)->{
                    if(!(event.getLocalState() instanceof Integer))return false;
                    if(event.getAction()==DragEvent.ACTION_DRAG_ENTERED)v.setBackgroundColor(wash);
                    if(event.getAction()==DragEvent.ACTION_DRAG_EXITED||event.getAction()==DragEvent.ACTION_DRAG_ENDED)v.setBackgroundColor(Color.TRANSPARENT);
                    if(event.getAction()==DragEvent.ACTION_DROP){
                        int old=(Integer)event.getLocalState();draft.steps.add(k,draft.steps.remove(old));v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);h.post(this::render);
                    }
                    return true;
                });
                LinearLayout c=box(row,false,0);weight(c,4);hit(c,()->stage(k,false));
                txt(c,s.name,16,ink,true,0);TextView note=txt(c,s.note.isEmpty()?sounds[s.sound]:s.note,13,muted,false,2);
                note.setMaxLines(2);note.setEllipsize(TextUtils.TruncateAt.END);
                TextView length=link(row,duration(s.seconds).trim(),()->stage(k,false));length.setTextColor(muted);
            }
        }
        if(draft.steps.size()<100)leading(link(body,"Add stage",()->stage(-1,false)),R.drawable.ic_plus,18);
        LinearLayout p=list(body,8),r=entry(p,R.drawable.ic_repeat,"Repeat","Full sequence",this::rename);
        if(big()||compact()){r=box(p,true,0);r.setGravity(Gravity.CENTER);}
        icon(r,R.drawable.ic_minus,"Fewer cycles",mint,()->{draft.repeat=Math.max(1,draft.repeat-1);render();});
        fit(txt(r,""+draft.repeat,16,ink,true,0),-2,-2);
        icon(r,R.drawable.ic_plus,"More cycles",mint,()->{draft.repeat=Math.min(100,draft.repeat+1);render();});
        toggle(p,R.drawable.ic_skip,"Auto-advance","",!draft.manual,()->{draft.manual=!draft.manual;render();});
        if(!draft.valid())txt(body,"Add a name and at least one stage. Keep the total under 24 hours.",14,mint,true,12);
        btn(body,"Save routine · "+duration(draft.length()).trim(),mint,this::saveDraft);
    }
    void moveStage(int k){
        LinearLayout f=form();AlertDialog d=dialog("Arrange stage",wrap(f),"Done",()->{});
        if(k>0)btn(f,"Move up",panel,()->{Collections.swap(draft.steps,k,k-1);d.dismiss();render();});
        if(k+1<draft.steps.size())btn(f,"Move down",panel,()->{Collections.swap(draft.steps,k,k+1);d.dismiss();render();});
        if(draft.steps.size()<100)btn(f,"Duplicate",panel,()->{draft.steps.add(k+1,draft.steps.get(k).copy());d.dismiss();render();});
        btn(f,"Remove stage",panel,()->{draft.steps.remove(k);d.dismiss();render();});
    }
    EditText input(LinearLayout p,String title,String value,int limit,boolean number){
        TextView l=txt(p,title,13,muted,true,8);
        EditText x=new EditText(this);x.setId(View.generateViewId());l.setLabelFor(x.getId());
        x.setTextColor(ink);x.setTypeface(font);x.setBackground(outline(panel,16));x.setTextSize(16);x.setMinHeight(dp(48));
        x.setPadding(dp(10),dp(6),dp(10),dp(6));
        x.setInputType(number?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|(limit>80?InputType.TYPE_TEXT_FLAG_MULTI_LINE:0));
        x.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        x.setText(value);x.setSelectAllOnFocus(number);
        x.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);add(p,x,4);return x;
    }
    int val(EditText x){try{return Integer.parseInt(x.getText().toString());}catch(Exception ignored){return 0;}}
    String str(EditText x){return x.getText().toString().trim();}
    void rename(){
        LinearLayout f=form();EditText title=input(f,"Routine name",draft.name,60,false),cycles=input(f,"Repeat entire sequence (1–100)",""+draft.repeat,3,true);
        AlertDialog d=dialog("Routine details",wrap(f),"Apply",()->{});
        d.getButton(-1).setOnClickListener(v->{
            if(str(title).isEmpty()||val(cycles)<1||val(cycles)>100){toast("Enter a name and 1–100 cycles.");return;}
            draft.name=str(title);draft.repeat=val(cycles);d.dismiss();render();
        });
    }
    void stage(int k,boolean quick){
        Step s=k<0?new Step(quick?"Quick timer":"New stage",300,"",quick?ALARM:CHIME):draft.steps.get(k);
        LinearLayout f=form();EditText title=input(f,"Name",s.name,60,false);
        LinearLayout row=box(f,true,0);
        EditText[] cells=new EditText[3];
        for(int i=0;i<3;i++){
            LinearLayout col=box(row,false,0);weight(col,i==0?0:7);
            cells[i]=input(col,new String[]{"Hours","Minutes","Seconds"}[i],""+(i==0?s.seconds/3600:i==1?s.seconds/60%60:s.seconds%60),2,true);
        }
        EditText note=input(f,"Note or instruction",s.note,400,false);
        int[] tone={s.sound};
        TextView[] choices=new TextView[sounds.length];
        LinearLayout line=null;
        for(int i=0;i<sounds.length;i++){
            if(i%2==0)line=box(f,true,10);
            int index=i;choices[i]=btn(line,sounds[i],soft,()->{
                tone[0]=index;
                for(int z=0;z<sounds.length;z++)choices[z].setText((z==index?"✓ ":"")+sounds[z]);
            });
            weight(choices[i],i%2==0?0:8);
        }
        choices[tone[0]].setText("✓ "+sounds[tone[0]]);
        txt(f,"Voice cues announce stage progress in English using offline audio. No mic needed.",14,muted,false,8);
        EditText cycles=quick?input(f,"Repeat (1–100)","1",3,true):null;
        AlertDialog d=dialog(quick?"Quick timer":k<0?"Add stage":"Edit stage",wrap(f),quick?"Start":"Apply",()->{});
        d.getButton(-1).setOnClickListener(v->{
            int sec=val(cells[0])*3600+val(cells[1])*60+val(cells[2]);
            if(sec==0||sec>=86400||val(cells[1])>=60||val(cells[2])>=60||str(title).isEmpty()){
                toast("Enter a name and a valid time from 1 second to 23:59:59.");return;
            }
            Step step=new Step(str(title),sec,str(note),tone[0]);
            if(quick){
                Routine r=new Routine(step.name,"Quick");r.repeat=val(cycles);r.steps.add(step);
                if(!r.valid()){toast("Choose 1–100 repeats totalling less than 24 hours.");return;}
                d.dismiss();launch(r);return;
            }
            if(k<0)draft.steps.add(step);else draft.steps.set(k,step);
            d.dismiss();render();
        });
    }
    void empty(String title,String sub,String action,Runnable r){
        LinearLayout a=group(body,24,20,24);
        center(txt(a,title,20,ink,true,0));center(txt(a,sub,14,muted,false,8));btn(a,action,mint,r);
    }
    void intro(){
        brand(false);
        Horizon a=hero();symbol(a,R.drawable.ic_shield,34,ink,36);
        label(body,"PRIVATE BY DEFAULT").setTextColor(mint);
        title("Your time,\non your device.");
        txt(body,"Build a routine or start with a preset. No sign-in. Your notes stay encrypted on this phone.",14,muted,false,8);
        LinearLayout f=box(body,false,16);
        entry(f,R.drawable.ic_bell,"Alerts when you need them","Set up reminders before your first timer.",null);
        entry(f,R.drawable.ic_off,"Voice is optional","The microphone starts off.",null);
        btn(body,"Get started",mint,()->go(11));
        link(body,"How privacy works",()->go(4));
    }
    void settings(){
        title("Settings");label(body,"PREFERENCES");
        LinearLayout f=list(body,12);
        arrow(f,R.drawable.ic_home,"Customize Home","Categories, shortcuts and recent routines",()->{homeBack=9;go(10);});
        toggle(f,R.drawable.ic_moon,"Dark theme","",dark,()->{prefs.edit().putBoolean("dark",!dark).apply();recreate();});
        toggle(f,R.drawable.ic_eye,"Reduce motion","Also follows Android settings",reduce,()->{
            reduce=!reduce;prefs.edit().putBoolean("reduced",reduce).apply();render();
        });
        arrow(f,R.drawable.ic_bell,"Display & alerts","Accent, sound, vibration and timer controls",()->go(15));
        arrow(f,R.drawable.ic_clock,"Schedules","Weekly automatic starts",()->{planBack=9;go(14);});
        arrow(f,R.drawable.ic_library,"Insights","Time, streaks and history",()->{reportBack=9;reportPage=0;historySize=12;go(13);});
        label(body,"DEVICE CONTROLS");LinearLayout a=list(body,12);
        arrow(a,R.drawable.ic_off,"Voice activation",e.locked(now())?"Mic off · Locked":"Mic off",()->openVoice(9));
        arrow(a,R.drawable.ic_shield,"Privacy","Storage and permissions",()->go(4));
        arrow(a,R.drawable.ic_heart,"Saved routines","",()->openSaved(9));
        leading(center(txt(body,"Offline · Kairo 5.0",13,muted,false,32)),R.drawable.ic_lock,16);
    }
    void openVoice(int from){
        voiceBack=from;if(from!=5)spoken=Library.pomodoro(25,5,4,20);
        go(7);
    }
    void voice(){
        LinearLayout a=bar("Voice activation",()->{stopMic("");go(voiceBack);});
        icon(a,R.drawable.ic_shield,"Privacy",ink,()->go(4));
        boolean listening=ear!=null,locked=e.locked(now())||Ring.playing,trained=vault.exists();
        LinearLayout status=box(body,true,24);status.setGravity(Gravity.CENTER);
        TextView pill=txt(status,listening?"Mic on":locked?"Mic off · Locked":"Mic off",13,listening?on:ink,true,0);
        if(listening)speech=pill;
        leading(pill,listening?R.drawable.ic_mic:R.drawable.ic_off,16);pad(pill,14,8);
        fit(pill,-2,-2);pill.setBackground(listening?shape(mint,24):outline(panel,24));
        LinearLayout art=box(body,true,28);art.setGravity(Gravity.CENTER);
        GradientDrawable disc=shape(wash,100);disc.setStroke(dp(1),mint);
        symbol(art,listening?R.drawable.ic_mic:R.drawable.ic_off,60,mint,160).setBackground(disc);
        center(txt(body,listening?"Listening…":locked?"Voice locked":trained?"Tap to listen":"Teach a phrase",28,ink,true,22));
        prompt=center(txt(body,listening?message:locked?"Reset the voice lock from Home. Manual timers are available.":trained?
            "The mic turns off after a match, after 15 seconds, or when you leave this screen.":"Choose a short phrase and say it three times with pauses. Training lasts up to 45 seconds.",14,muted,false,8));
        if(listening){
            btn(body,"Stop listening",mint,()->{stopMic("Listening stopped");render();});return;
        }
        if(!message.isEmpty())center(txt(body,message,14,mint,true,12));
        LinearLayout p=list(body,24);
        if(!locked&&trained){
            LinearLayout line=entry(p,R.drawable.ic_mic,"Custom phrase","Encrypted locally",()->arm("train"));
            fit(txt(line,"Retrain",14,mint,true,0),-2,-2);
        }
        if(spoken==null)spoken=Library.pomodoro(25,5,4,20);
        arrow(p,R.drawable.ic_timer,"Selected routine",name(spoken),this::chooseVoice);
        if(locked)btn(body,"Back to Home",panel,()->go(0));
        else{
            leading(btn(body,trained?"Listen for 15 seconds":"Start training",mint,()->arm(trained?"listen":"train")),R.drawable.ic_mic,18);
            if(trained)link(body,"Test my phrase",()->arm("test"));
        }
    }
    void chooseVoice(){
        LinearLayout f=form();AlertDialog d=dialog("Select routine",wrap(f),"Done",()->{});
        ArrayList<Routine> options=new ArrayList<>(e.saved);
        for(Routine r:catalog)if(stored(r)==null)options.add(r);
        EditText filter=input(f,"Find a routine","",60,false);
        LinearLayout items=box(f,false,8);
        Runnable refresh=new Runnable(){
            int group=-1;
            public void run(){
                items.removeAllViews();
                boolean searching=!str(filter).isEmpty();
                if(!searching&&group==-1){
                    if(!e.saved.isEmpty())arrow(items,R.drawable.ic_heart,"Saved routines","",()->{group=8;run();});
                    for(int i=0;i<8;i++){
                        int k=i;
                        arrow(items,tiles[i],cat(i),"",()->{group=k;run();});
                    }
                    return;
                }
                if(!searching)link(items,"All categories",()->{group=-1;run();});
                List<Routine> rows=searching?options:group==8?e.saved:Library.ranked(catalog,group,"",0,e);
                for(Routine r:rows)if(Library.matches(r,str(filter),0))
                    entry(items,R.drawable.ic_timer,name(r),describe(r),()->{spoken=r;d.dismiss();render();});
                if(items.getChildCount()==0)txt(items,"No matching routines",14,muted,false,8);
            }
        };
        filter.addTextChangedListener(new Watch(){public void afterTextChanged(Editable ignored){refresh.run();}});
        refresh.run();
    }
    void privacy(){
        spacer(bar("Privacy",()->go(prefs.getBoolean("intro4",false)?9:8)));
        LinearLayout a=group(body,16,24,24);symbol(a,R.drawable.ic_shield,36,mint,36);
        txt(a,"Only on this device",20,ink,true,16);
        txt(a,"No account, internet permission, or analytics. Notes and voice patterns are encrypted locally.",14,muted,false,8);
        label(body,"YOUR CONTROLS");LinearLayout f=list(body,12);
        arrow(f,R.drawable.ic_off,"Microphone","Off · Tap to activate",()->openVoice(4));
        toggle(f,R.drawable.ic_eye,"Hide notification details",e.privateAlerts?"Names and notes are private":"Names and notes are visible",e.privateAlerts,()->{
            e.privateAlerts=!e.privateAlerts;commit();render();
        });
        arrow(f,R.drawable.ic_bell,"Alarm access",exact()&&Ring.notifications(this)?"Notifications and exact alarms enabled":"Review permissions",()->{
            if(!exact()||!Ring.notifications(this))access();
            else startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));
        });
        recentSwitch(f);
        trackingSwitch(f);
        toggle(f,R.drawable.ic_library,"Most used by you","Rank built-in routines by starts on this phone. Turning this off clears the counts.",e.personal,()->{
            if(e.personal)ask("Clear routine counts?","Your saved routines and favorites will stay.","Turn off",()->{e.personalize(false);commit();render();});
            else{e.personalize(true);commit();render();}
        });
        label(body,"LOCAL DATA");
        if(vault.exists())btn(body,"Erase voice pattern",panel,()->ask("Erase voice pattern?","This removes the encrypted pattern and its key. Manual timers stay available.","Erase",()->{
            try{vault.erase();toast("Pattern erased");render();}catch(Exception ex){toast("Could not erase pattern");}
        }));
        else txt(body,"No voice pattern saved.",14,muted,false,10);
        btn(body,"Erase all local data",panel,()->ask("Erase all Kairo data?","Stop all timers and erase routines, notes, preferences and the voice pattern. This cannot be undone.","Erase all",()->{
            if(!getSystemService(ActivityManager.class).clearApplicationUserData())toast("Use Android Settings → Apps → Kairo → Storage.");
        }));
        txt(body,"Erasing all data also stops active timers.",14,muted,false,12);
    }
    boolean allowed(){return resumed&&hasWindowFocus()&&!getSystemService(KeyguardManager.class).isDeviceLocked()&&!e.locked(now())&&!Ring.playing;}
    void arm(String action){
        if(!allowed()||ear!=null)return;
        if(checkSelfPermission(RECORD_AUDIO)!=0){requestPermissions(new String[]{RECORD_AUDIO},1);return;}
        ear=new Ear(this,action);ear.begin();render();
    }
    public void onRequestPermissionsResult(int id,String[] p,int[] results){
        super.onRequestPermissionsResult(id,p,results);
        if(id==1)toast(results.length>0&&results[0]==0?"Tap again to start listening":"Voice off. Manual timers are available.");
        render();
    }
    void stopMic(String note){
        if(ear!=null){ear.close();ear=null;}
        message=note;
    }
    void confirm(){
        Routine r=spoken;render();
        if(r!=null&&allowed())ask("Start "+r.name+"?",r.count()+" stages   •   "+duration(r.length()),"Start",()->launch(r));
    }
    boolean wasPlaying,wasLocked;
    final Runnable refresh=new Runnable(){public void run(){
        if(!resumed||e==null)return;
        if(e.earliest()>0&&e.earliest()<=now())Reminder.process(Home.this);
        if(!Reminder.recent.isEmpty()&&SystemClock.elapsedRealtime()>=Reminder.expiry){
            Reminder.recent="";Reminder.revision++;
        }
        if(!editing&&(version!=Reminder.revision||wasPlaying!=Ring.playing||wasLocked!=e.locked(now())||(speech!=null)!=(ear!=null))){
            render();
        }
        wasPlaying=Ring.playing;wasLocked=e.locked(now());
        if(speech!=null&&ear!=null)speech.setText("Mic on  ·  "+Math.max(0,(ear.end-SystemClock.elapsedRealtime()+999)/1000)+"s");
        if(prompt!=null&&ear!=null)prompt.setText(message);
        for(Runnable r:ticks)r.run();
        long delay=ear!=null||!e.runs.isEmpty()?350:3000;
        if(e.earliest()>0)delay=Math.min(delay,Math.max(30,e.earliest()-now()));
        h.postDelayed(this,delay);
    }};
    public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);if(!focus&&ear!=null)stopMic("Listening stopped");
    }
    protected void onResume(){
        super.onResume();resumed=true;if(e==null)return;
        if(exact()&&e.earliest()!=0&&Reminder.event(this,"",PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE)==null)Reminder.restore(this);
        Controls.update(this,e);render();h.post(refresh);
    }
    public void onNewIntent(Intent i){
        super.onNewIntent(i);
        if(!editing&&(Ring.playing||!Reminder.recent.isEmpty()))go(0);
    }
    protected void onDestroy(){h.removeCallbacksAndMessages(null);super.onDestroy();}
    protected void onPause(){resumed=false;h.removeCallbacks(refresh);if(ear!=null)stopMic("Listening stopped");super.onPause();}
    public void onBackPressed(){
        if(ear!=null){stopMic("Stopped");render();}
        else if(editing)discard();
        else if(page==10)go(homeBack);
        else if(page==11)go(prefs.getBoolean("intro4",false)?0:8);
        else if(page==12)go(0);
        else if(page==13)go(reportBack);
        else if(page==15)go(9);
        else if(page==14)go(planBack);
        else if(page==1&&expanded)browse(category);
        else if(page==1&&category>=0)browse(-1);
        else if(page==5)returnTo(detailBack);
        else if(page==7)go(voiceBack);
        else if(page==2)returnTo(savedBack);
        else if(page==4)go(prefs.getBoolean("intro4",false)?9:8);
        else if(page==0||page==8)super.onBackPressed();
        else go(0);
    }

    int reportPage,historySize=12,reportBack=9,planBack=3;
    final String[] weekdays={"Mon","Tue","Wed","Thu","Fri","Sat","Sun"};
    String amount(long seconds){return seconds==0?"0 min":duration(seconds).trim();}
    void trackingSwitch(LinearLayout f){
        toggle(f,R.drawable.ic_library,"Completion history","Keep up to 2,000 finishes locally. Turning off erases this history.",e.stats,()->{
            if(e.stats)ask("Erase completion history?","Your schedules, favorites and active timers will stay.","Turn off",()->{
                e.tracking(false);commit();render();
            });
            else{e.tracking(true);commit();render();}
        });
    }
    void insights(){
        spacer(bar("Insights",()->go(reportBack)));
        trackingSwitch(list(body,12));
        if(!e.stats){
            txt(body,"When enabled, new timers record their name, category, completion date and running time on this phone. No notes or audio are included.",15,muted,false,16);
            return;
        }
        if(e.history.isEmpty()){
            empty("Your first week","Finish a new routine to see its time here. Canceled timers are excluded.","Choose a routine",()->go(1));return;
        }
        long today=LocalDate.now().toEpochDay(),from=today-6-7L*reportPage;
        long[] totals=e.totals(from,7);
        long sum=0,max=1;for(long n:totals){sum+=n;max=Math.max(max,n);}
        int count=0;Map<String,Long> groups=new LinkedHashMap<>();
        for(Finish x:e.history)if(x.day>=from&&x.day<from+7){
            count++;groups.put(x.category,groups.getOrDefault(x.category,0L)+x.seconds);
        }
        LinearLayout head=card(panel);
        txt(head,amount(sum),32,ink,true,0);
        txt(head,count+" finished  ·  Current streak "+e.streak(today)+" days",14,muted,false,6);
        java.time.format.DateTimeFormatter fmt=java.time.format.DateTimeFormatter.ofPattern("MMM d");
        LinearLayout period=box(head,true,12);
        if(e.history.get(0).day<from)icon(period,R.drawable.ic_back,"Previous week",mint,()->{reportPage++;render();});
        weight(center(txt(period,LocalDate.ofEpochDay(from).format(fmt)+" – "+LocalDate.ofEpochDay(from+6).format(fmt),15,ink,true,0)),0);
        if(reportPage>0)icon(period,R.drawable.ic_next,"Next week",mint,()->{reportPage--;render();});
        for(int i=0;i<7;i++){
            LinearLayout row=box(head,true,8);
            fit(txt(row,weekdays[LocalDate.ofEpochDay(from+i).getDayOfWeek().getValue()-1],13,muted,false,0),38,-2);
            Dial graph=new Dial(this,true);graph.progress((float)totals[i]/max);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(8),1);lp.rightMargin=dp(10);row.addView(graph,lp);
            fit(txt(row,amount(totals[i]),13,ink,false,0),-2,-2);
        }
        for(Map.Entry<String,Long> group:groups.entrySet())
            txt(head,group.getKey()+"   ·   "+amount(group.getValue()),14,mint,true,10);
        txt(body,"Each completed timer counts separately, including breaks. Time paused is excluded. Totals go to the finish date.",13,muted,false,12);
        label(body,"RECENT FINISHES");
        LinearLayout rows=list(body,10);
        for(int i=e.history.size()-1;i>=Math.max(0,e.history.size()-historySize);i--){
            Finish x=e.history.get(i);
            entry(rows,R.drawable.ic_check,x.name,LocalDate.ofEpochDay(x.day)+" · "+amount(x.seconds),null);
        }
        if(historySize<e.history.size())link(body,"Show older finishes",()->{historySize+=12;render();});
    }
    String dayText(int mask){
        if(mask==127)return "Every day";if(mask==31)return "Weekdays";if(mask==96)return "Weekends";
        ArrayList<String> picked=new ArrayList<>();
        for(int d=0;d<7;d++)if((mask&(1<<d))!=0)picked.add(weekdays[d]);
        return TextUtils.join(" · ",picked);
    }
    String nextText(Plan plan){
        return new java.text.SimpleDateFormat("EEE, MMM d · HH:mm",Locale.getDefault()).format(new Date(plan.next));
    }
    void agenda(){
        LinearLayout f=form();
        long stamp=now();
        for(int i=0;i<7;i++){
            LocalDate day=LocalDate.now().plusDays(i);
            label(f,(i==0?"TODAY  ·  ":"")+day.format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d")).toUpperCase(Locale.ROOT));
            ArrayList<Plan> rows=new ArrayList<>();
            for(Plan p:e.plans)if(p.enabled){
                long when=p.on(day);
                if(when>=stamp&&when>=p.next)rows.add(p);
            }
            rows.sort(Comparator.comparingLong(p->p.on(day)));
            if(rows.isEmpty())txt(f,"No upcoming starts",14,muted,false,6);
            for(Plan p:rows)entry(f,R.drawable.ic_clock,name(p.routine),
                new java.text.SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date(p.on(day)))+" · "+amount(p.routine.length()),null);
        }
        dialog("Next seven days",wrap(f),"Done",()->{});
    }
    void schedules(){
        spacer(bar("Schedules",()->go(planBack)));
        txt(body,"Routines start automatically at local time. Open a routine and tap Schedule to add it here.",15,muted,false,12);
        if(!exact()||!Ring.notifications(this))btn(body,"Review alarm access",mint,this::access);
        if(!e.plans.isEmpty())link(body,"Next seven days",this::agenda);
        ArrayList<Plan> sorted=new ArrayList<>(e.plans);
        sorted.sort(Comparator.comparingLong(p->p.enabled?p.next:Long.MAX_VALUE));
        for(Plan plan:sorted){
            LinearLayout f=card(panel);
            toggle(f,R.drawable.ic_clock,name(plan.routine),String.format(Locale.US,"%02d:%02d",plan.minute/60,plan.minute%60)+" · "+dayText(plan.days),plan.enabled,()->{
                if(!plan.enabled&&(!exact()||!Ring.notifications(this))){access();return;}
                plan.enabled=!plan.enabled;plan.reset(now());commit();render();
            });
            if(plan.enabled)txt(f,"Next · "+nextText(plan),14,mint,true,6);
            LinearLayout action=box(f,true,4);
            weight(link(action,"Edit time",()->planEditor(plan.routine,plan)),0);
            weight(link(action,"Delete",()->ask("Delete schedule?","Active timers and saved routines stay.","Delete",()->{
                e.plans.remove(plan);commit();render();
            })),0);
        }
        btn(body,"Browse routines",mint,()->go(1));
        link(body,"Choose a saved routine",()->openSaved(14));
        if(!sorted.isEmpty())link(body,"Pause all schedules",()->ask("Pause all schedules?","Current timers keep running.","Pause all",()->{
            for(Plan p:e.plans)p.enabled=false;commit();render();
        }));
    }
    void planEditor(Routine r,Plan original){
        if(original==null&&e.plans.size()>=64){toast("Remove a schedule before adding another.");return;}
        if(!exact()||!Ring.notifications(this)){ask("Set up alerts","Allow notifications and exact alarms, then tap Schedule again.","Review access",this::access);return;}
        LinearLayout f=form();
        txt(f,name(r)+" · "+amount(r.length()),16,ink,true,0);
        LocalTime next=LocalTime.now().plusMinutes(5);
        int[] minute={original==null?next.getHour()*60+next.getMinute():original.minute};
        int[] days={original==null?127:original.days};
        TextView clock=btn(f,"",panel,()->{});
        Runnable show=()->clock.setText(String.format(Locale.US,"Start at %02d:%02d",minute[0]/60,minute[0]%60));
        show.run();
        hit(clock,()->new TimePickerDialog(this,(view,h,m)->{minute[0]=60*h+m;show.run();},minute[0]/60,minute[0]%60,true).show());
        LinearLayout picks=box(f,false,8);
        Runnable draw=new Runnable(){public void run(){
            picks.removeAllViews();
            LinearLayout shortcuts=box(picks,true,0);
            int[] masks={127,31,96};
            for(int mask:masks)weight(link(shortcuts,dayText(mask),()->{days[0]=mask;run();}),0);
            for(int i=0;i<7;i++){
                int bit=1<<i;
                boolean on=(days[0]&bit)!=0;
                LinearLayout row=entry(picks,on?R.drawable.ic_check:R.drawable.ic_plus,weekdays[i],"",()->{days[0]^=bit;run();});
                row.setMinimumHeight(dp(48));row.setStateDescription(on?"Selected":"Not selected");
            }
        }};
        draw.run();
        txt(f,"Saves a separate copy of this routine. Missed starts of one minute or more and duplicate overlapping runs are skipped.",14,muted,false,8);
        AlertDialog d=dialog("Weekly schedule",wrap(f),"Save",()->{});
        d.getButton(-1).setOnClickListener(view->{
            if(days[0]==0){toast("Choose at least one day.");return;}
            Plan p=new Plan(r,days[0],minute[0],now());
            for(Plan other:e.plans)if(other!=original&&other.routine.id.equals(r.id)&&other.minute==p.minute&&(other.days&p.days)!=0){
                toast("This routine is already scheduled at that time.");return;
            }
            if(original!=null){p.enabled=original.enabled;e.plans.remove(original);}
            e.plans.add(p);d.dismiss();if(original==null)planBack=3;commit();go(14);
        });
    }
    final String[] colors={"Periwinkle","Mint","Apricot","Orchid"};
    final int[] darkAccents={0xff8b9cff,0xff75daba,0xffffb581,0xffdaa2ff};
    final int[] lightAccents={0xff4f5fd9,0xff006653,0xff954210,0xff76309c};
    final String[] ringSounds={"System alarm","Soft pulse","Double pulse"};
    final String[] tones={"Classic","Single beep","Double beep"};
    final String[] styles={"Use stage settings","Speak stage changes","Replace speech with chimes"};
    void chooseOption(String title,String key,String[] names){
        LinearLayout f=form();AlertDialog d=dialog(title,wrap(f),"Done",()->{});
        for(int i=0;i<names.length;i++){
            int k=i;btn(f,names[k],prefs.getInt(key,0)==k?mint:panel,()->{
                prefs.edit().putInt(key,k).apply();d.dismiss();theme();render();
            });
        }
    }
    void preferences(){
        spacer(bar("Display & alerts",()->go(9)));
        LinearLayout f=list(body,12);
        arrow(f,R.drawable.ic_eye,"Accent color",colors[prefs.getInt("accent",0)],()->chooseOption("Accent color","accent",colors));
        arrow(f,R.drawable.ic_bell,"Chime",tones[prefs.getInt("tone",0)],()->chooseOption("Chime","tone",tones));
        arrow(f,R.drawable.ic_clock,"Ring sound",ringSounds[prefs.getInt("ringSound",0)],()->chooseOption("Ring sound","ringSound",ringSounds));
        arrow(f,R.drawable.ic_mic,"Voice cues",styles[prefs.getInt("soundStyle",0)],()->chooseOption("Voice cues","soundStyle",styles));
        toggle(f,R.drawable.ic_timer,"Vibrate","Two short pulses with audible alerts",prefs.getBoolean("buzz",false),()->{
            prefs.edit().putBoolean("buzz",!prefs.getBoolean("buzz",false)).apply();render();
        });
        txt(body,"English cues use bundled audio. Silent stages stay silent. Ring uses alarm volume for up to 30 seconds. Set individual alerts in the stage editor.",14,muted,false,12);
        label(body,"QUICK CONTROLS");
        LinearLayout controls=list(body,10);
        toggle(controls,R.drawable.ic_lock,"Timer notification","May allow anyone holding your phone to pause, resume or extend a timer from the lock screen.",e.controls,()->{
            e.controls=!e.controls;commit();render();
        });
        txt(body,"To add the timer widget, long-press an empty area on your phone’s Home screen, choose Widgets and find Kairo. Next switches timers without skipping a stage.",14,muted,false,12);
    }
}
