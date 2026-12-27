package dev.sirsips;
import java.io.*;
import java.util.*;
import java.time.*;

final class Engine {
    static final int CHIME=0,ALARM=1,QUIET=2,CUE=3;
    static final class Step {
        String name,note;
        int seconds,sound;
        Step(String name,int seconds,String note,int sound){
            this.name=name;this.seconds=seconds;this.note=note;this.sound=sound;
        }
        Step copy(){return new Step(name,seconds,note,sound);}
    }
    static final class Routine {
        String id=UUID.randomUUID().toString(),name,category;
        int repeat=1;
        boolean favorite,manual;
        ArrayList<Step> steps=new ArrayList<>();
        Routine(String name,String category){this.name=name;this.category=category;}
        Routine copy(){
            Routine r=new Routine(name,category);
            r.id=id;r.repeat=repeat;r.manual=manual;r.favorite=favorite;
            for(Step s:steps)r.steps.add(s.copy());
            return r;
        }
        int count(){return steps.size()*repeat;}
        int length(){int n=0;for(Step s:steps)n+=s.seconds;return n*repeat;}
        boolean valid(){
            if(name.trim().isEmpty()||steps.isEmpty()||steps.size()>100||repeat<1||repeat>100)return false;
            for(Step s:steps)if(s.seconds<1||s.seconds>86399||s.name.trim().isEmpty()||s.sound<0||s.sound>CUE)return false;
            return length()<86400;
        }
        Step step(int i){return steps.get(i%steps.size());}
    }
    static final class Run {
        String id=UUID.randomUUID().toString();
        Routine r;
        int pos;
        long due,left;
        boolean waiting,tracked;
        long anchor,spent;
        void accrue(long now){
            if(tracked&&due!=0)spent+=Math.max(0,Math.min(due,now)-anchor);
            anchor=now;
        }
        Run(Routine r,long now){
            this.r=r.copy();anchor=now;due=now+step().seconds*1000L;
        }
        Step step(){return r.step(pos);}
        long remaining(long now){return due==0?left:Math.max(0,due-now);}
        void toggle(long now){
            accrue(now);
            if(due==0){due=now+left;left=0;waiting=false;}
            else{left=Math.max(1,due-now);due=0;}
        }
        void extend(long seconds){
            if(due==0)left+=seconds*1000;else due+=seconds*1000;
        }
        boolean advance(long base,boolean automatic){
            accrue(base);
            if(++pos==r.count())return false;
            waiting=automatic&&r.manual;
            left=waiting?step().seconds*1000L:0;
            due=waiting?0:base+step().seconds*1000L;
            return true;
        }
    }
    static final class Alert {
        String title,text;
        int sound,cue;boolean starting;
        Alert(Run j){
            starting=true;title=j.r.name+" • Started";text=j.step().name+" · "+duration(j.step().seconds);sound=CHIME;
        }
        Alert(Run j,Step finished,boolean more){
            title=j.r.name+" • "+(more?j.step().name:"Complete");
            text=finished.name+" finished"+(finished.note.isEmpty()?"":" · "+finished.note);
            if(more)text+="\n"+(j.waiting?"Ready for ":"Now ")+j.step().name+" · "+duration(j.step().seconds);
            sound=finished.sound;
            cue=!more?3:j.pos==j.r.count()-1?2:j.pos*2==j.r.count()?1:0;
        }
    }
    ArrayList<Routine> saved=new ArrayList<>();
    ArrayList<Run> runs=new ArrayList<>();
    long lock;
    boolean privateAlerts=true;
    long earliest(){
        long t=Long.MAX_VALUE;
        for(Run j:runs)if(j.due>0)t=Math.min(t,j.due);
        for(Plan p:plans)if(p.enabled)t=Math.min(t,p.next);
        return t==Long.MAX_VALUE?0:t;
    }
    // Settings and recent starts are inside the encrypted routine store.
    final ArrayList<Integer> interests=new ArrayList<>();
    final ArrayList<Routine> recent=new ArrayList<>();
    boolean showTools=true,showFavorites=true,showFeature=true,keepRecent=false;
    String featureId="";
    boolean choose(int group){
        if(interests.remove(Integer.valueOf(group)))return true;
        if(group<0||group>=Library.groups.length||interests.size()>=3)return false;
        interests.add(group);return true;
    }
    int groupAt(int index){
        if(index<interests.size())return interests.get(index);
        int remaining=index-interests.size();
        for(int i=0;i<Library.groups.length;i++)if(!interests.contains(i)&&remaining--==0)return i;
        throw new IllegalArgumentException();
    }
    Routine featured(List<Routine> catalog){
        for(Routine r:saved)if(r.id.equals(featureId))return r;
        for(Routine r:catalog)if(r.id.equals(featureId))return r;
        return Library.ranked(catalog,groupAt(0),"",0,this).get(0);
    }
    void setRecent(boolean on){
        keepRecent=on;
        if(!on)recent.clear();
    }
    void remember(Routine r){
        if(!keepRecent)return;
        recent.removeIf(old->old.id.equals(r.id)||(r.category.equals("Quick")&&old.category.equals("Quick")
            &&old.name.equals(r.name)&&old.length()==r.length()&&old.repeat==r.repeat));
        recent.add(0,r.copy());
        if(recent.size()>5)recent.remove(5);
    }
    void forget(Routine r){
        saved.remove(r);
        recent.removeIf(old->old.id.equals(r.id));
        if(featureId.equals(r.id))featureId="";
    }
    boolean personal;
    private final HashMap<String,Integer> counts=new HashMap<>();
    void personalize(boolean enable){
        personal=enable;
        if(!enable)counts.clear();
    }
    int uses(Routine r){return personal?counts.getOrDefault(r.id,0):0;}
    Run start(Routine r,long now){
        if(!r.valid())throw new IllegalArgumentException();
        Run j=new Run(r,now);j.tracked=stats;runs.add(j);remember(r);
        if(personal&&r.id.startsWith("preset:")&&uses(r)<Integer.MAX_VALUE)counts.put(r.id,uses(r)+1);
        long midnight=Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().plusDays(1)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        lock=Math.max(lock,Math.max(midnight,now+1000L*r.length()));
        return j;
    }
    boolean locked(long now){return lock>now||!runs.isEmpty();}
    void clear(){runs.clear();lock=0;}
    ArrayList<Alert> tick(long now,boolean notify){
        ArrayList<Alert> result=new ArrayList<>();
        Iterator<Run> iter=runs.iterator();
        while(iter.hasNext()){
            Run j=iter.next();
            Alert latest=null;
            while(j.due>0&&j.due<=now){
                Step step=j.step();long when=j.due;
                boolean more=j.advance(when,true);
                if(notify&&now-when<60000)latest=new Alert(j,step,more);
                if(!more){finish(j,when);iter.remove();break;}
            }
            if(latest!=null)result.add(latest);
        }
        weekly(now,notify,result);
        return result;
    }
    static String duration(long n){
        return (n>=3600?n/3600+"h ":"")+(n%3600>=60?n/60%60+"m ":"")+(n%60>0||n==0?n%60+"s":"");
    }
    static void write(DataOutputStream o,Routine r)throws IOException{
        o.writeUTF(r.id);o.writeUTF(r.name);o.writeUTF(r.category);o.writeInt(r.repeat);
        o.writeBoolean(r.manual);o.writeBoolean(r.favorite);o.writeInt(r.steps.size());
        for(Step s:r.steps){o.writeUTF(s.name);o.writeInt(s.seconds);o.writeUTF(s.note);o.writeInt(s.sound);}
    }
    static Routine read(DataInputStream in)throws IOException{
        String id=in.readUTF();Routine r=new Routine(in.readUTF(),in.readUTF());r.id=id;
        r.repeat=in.readInt();r.manual=in.readBoolean();r.favorite=in.readBoolean();
        int n=in.readInt();
        for(int i=0;i<n;i++)r.steps.add(new Step(in.readUTF(),in.readInt(),in.readUTF(),in.readInt()));
        if(!r.valid())throw new IOException();return r;
    }
    byte[] encode()throws IOException{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DataOutputStream o=new DataOutputStream(bytes);
        o.writeInt(4);o.writeLong(lock);o.writeBoolean(privateAlerts);
        o.writeInt(saved.size());for(Routine r:saved)write(o,r);
        o.writeInt(runs.size());for(Run j:runs){
            write(o,j.r);o.writeUTF(j.id);o.writeInt(j.pos);o.writeLong(j.due);o.writeLong(j.left);o.writeBoolean(j.waiting);
        }
        // Optional encrypted suffix. Existing v4 files end before it.
        o.writeBoolean(personal);
        o.writeInt(counts.size());
        for(Map.Entry<String,Integer> entry:counts.entrySet()){
            o.writeUTF(entry.getKey());o.writeInt(entry.getValue());
        }
        o.writeInt(44);o.writeBoolean(showFeature);o.writeBoolean(showTools);
        o.writeBoolean(showFavorites);o.writeUTF(featureId);
        o.writeInt(interests.size());for(int g:interests)o.writeInt(g);
        o.writeBoolean(keepRecent);o.writeInt(recent.size());for(Routine r:recent)write(o,r);
        writeFive(o);
        return bytes.toByteArray();
    }
    static Engine decode(byte[] bytes)throws IOException{
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));
        if(in.readInt()!=4)throw new IOException();
        Engine e=new Engine();e.lock=in.readLong();e.privateAlerts=in.readBoolean();
        int n=in.readInt();for(int i=0;i<n;i++)e.saved.add(read(in));
        n=in.readInt();for(int i=0;i<n;i++){
            Run j=new Run(read(in),0);j.id=in.readUTF();j.pos=in.readInt();j.due=in.readLong();
            j.left=in.readLong();j.waiting=in.readBoolean();e.runs.add(j);
        }
        if(in.available()>0){
            e.personal=in.readBoolean();
            n=in.readInt();
            if(n<0||n>in.available()/6)throw new IOException();
            for(int i=0;i<n;i++){
                String id=in.readUTF();int count=in.readInt();
                if(e.personal&&id.startsWith("preset:")&&count>0)e.counts.put(id,count);
            }
        }
        if(in.available()>0){
            if(in.readInt()!=44)throw new IOException();
            e.showFeature=in.readBoolean();e.showTools=in.readBoolean();e.showFavorites=in.readBoolean();
            e.featureId=in.readUTF();
            n=in.readInt();if(n<0||n>3)throw new IOException();
            for(int i=0;i<n;i++){
                int g=in.readInt();
                if(g<0||g>=Library.groups.length||e.interests.contains(g))throw new IOException();
                e.interests.add(g);
            }
            e.keepRecent=in.readBoolean();n=in.readInt();
            if(n<0||n>5||(!e.keepRecent&&n!=0))throw new IOException();
            for(int i=0;i<n;i++)e.recent.add(read(in));
        }
        if(in.available()>0)e.readFive(in);
        return e;
    }
    static class Plan {
        Routine routine;
        int days,minute;
        boolean enabled=true;
        long next;
        Plan(Routine r,int days,int minute,long now){
            if(!r.valid()||days<1||days>127||minute<0||minute>=1440)throw new IllegalArgumentException();
            routine=r.copy();this.days=days;this.minute=minute;
            reset(now);
        }
        long on(LocalDate date){
            if((days&(1<<(date.getDayOfWeek().getValue()-1)))==0)return -1;
            return date.atTime(minute/60,minute%60).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        }
        void reset(long now){
            ZoneId zone=ZoneId.systemDefault();
            LocalDate date=Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
            for(int i=0;i<=7;i++,date=date.plusDays(1)){
                long candidate=on(date);
                if(candidate>now){next=candidate;return;}
            }
            throw new IllegalStateException();
        }
    }
    static class Finish {
        long day,seconds;String name,category;
        Finish(long day,long seconds,String name,String category){
            this.day=day;this.seconds=seconds;this.name=name;this.category=category;
        }
    }
    final ArrayList<Finish> history=new ArrayList<>();
    final ArrayList<Plan> plans=new ArrayList<>();
    boolean stats,controls;
    String focus="";
    void tracking(boolean yes){
        stats=yes;
        if(!yes)history.clear();
        for(Run j:runs){j.tracked=false;j.spent=0;}
    }
    int streak(long day){
        HashSet<Long> active=new HashSet<>();
        for(Finish f:history)active.add(f.day);
        if(!active.contains(day))day--;
        int n=0;while(active.contains(day--))n++;return n;
    }
    long[] totals(long from,int size){
        long[] sums=new long[size];
        for(Finish f:history)if(f.day>=from&&f.day<from+size)sums[(int)(f.day-from)]+=f.seconds;
        return sums;
    }
    void finish(Run j,long when){
        if(!stats||!j.tracked)return;
        long day=Instant.ofEpochMilli(when).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
        history.add(new Finish(day,j.spent/1000,j.r.name,j.r.category));
        history.sort((a,b)->Long.compare(a.day,b.day));
        if(history.size()>2000)history.remove(0);
    }
    void weekly(long now,boolean notify,ArrayList<Alert> result){
        for(Plan p:plans)if(p.enabled&&p.next<=now){
            boolean timely=now-p.next<60000;
            p.reset(now);
            if(!timely||!notify)continue;
            boolean active=false;
            for(Run j:runs)if(j.r.id.equals(p.routine.id)){active=true;break;}
            if(!active){
                Run j=start(p.routine,now);
                if(j.step().sound!=QUIET)result.add(new Alert(j));
            }
        }
    }
    Run selected(){
        for(Run j:runs)if(j.id.equals(focus))return j;
        return runs.isEmpty()?null:runs.get(0);
    }
    boolean control(String action,String id,int stage,long now){
        Run j=selected();
        if(j==null||!j.id.equals(id)||j.pos!=stage||(j.due>0&&j.due<=now))return false;
        if("cycle".equals(action))focus=runs.get((runs.indexOf(j)+1)%runs.size()).id;
        else if("more".equals(action))j.extend(60);
        else if(("pause".equals(action)&&j.due>0)||("resume".equals(action)&&j.due==0))j.toggle(now);
        else return false;
        return true;
    }
    void writeFive(DataOutputStream o)throws IOException{
        o.writeInt(50);o.writeBoolean(stats);o.writeBoolean(controls);o.writeUTF(focus);
        for(Run j:runs){o.writeBoolean(j.tracked);o.writeLong(j.anchor);o.writeLong(j.spent);}
        o.writeInt(history.size());
        for(Finish f:history){o.writeLong(f.day);o.writeLong(f.seconds);o.writeUTF(f.name);o.writeUTF(f.category);}
        o.writeInt(plans.size());
        for(Plan p:plans){write(o,p.routine);o.writeInt(p.days);o.writeInt(p.minute);o.writeLong(p.next);o.writeBoolean(p.enabled);}
    }
    void readFive(DataInputStream in)throws IOException{
        if(in.readInt()!=50)throw new IOException();
        stats=in.readBoolean();controls=in.readBoolean();focus=in.readUTF();
        for(Run j:runs){j.tracked=in.readBoolean();j.anchor=in.readLong();j.spent=in.readLong();}
        int n=in.readInt();if(n<0||n>2000)throw new IOException();
        for(int i=0;i<n;i++)history.add(new Finish(in.readLong(),in.readLong(),in.readUTF(),in.readUTF()));
        n=in.readInt();if(n<0||n>64)throw new IOException();
        for(int i=0;i<n;i++){
            Plan p=new Plan(read(in),in.readInt(),in.readInt(),System.currentTimeMillis());
            p.next=in.readLong();p.enabled=in.readBoolean();plans.add(p);
        }
    }
}
