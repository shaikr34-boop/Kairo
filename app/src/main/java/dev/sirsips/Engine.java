package dev.sirsips;
import java.io.*;
import java.util.*;
import java.time.*;

final class Engine {
    static final int CHIME=0,ALARM=1,QUIET=2;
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
            for(Step s:steps)if(s.seconds<1||s.seconds>86399||s.name.trim().isEmpty()||s.sound<0||s.sound>2)return false;
            return length()<86400;
        }
        Step step(int i){return steps.get(i%steps.size());}
    }
    static final class Run {
        String id=UUID.randomUUID().toString();
        Routine r;
        int pos;
        long due,left;
        boolean waiting;
        Run(Routine r,long now){
            this.r=r.copy();due=now+step().seconds*1000L;
        }
        Step step(){return r.step(pos);}
        long remaining(long now){return due==0?left:Math.max(0,due-now);}
        void toggle(long now){
            if(due==0){due=now+left;left=0;waiting=false;}
            else{left=Math.max(1,due-now);due=0;}
        }
        void extend(long seconds){
            if(due==0)left+=seconds*1000;else due+=seconds*1000;
        }
        boolean advance(long base,boolean automatic){
            if(++pos==r.count())return false;
            waiting=automatic&&r.manual;
            left=waiting?step().seconds*1000L:0;
            due=waiting?0:base+step().seconds*1000L;
            return true;
        }
    }
    static final class Alert {
        String title,text;
        int sound;
        Alert(Run j,Step finished,boolean more){
            title=j.r.name+" • "+(more?j.step().name:"Complete");
            text=finished.name+" finished"+(finished.note.isEmpty()?"":" · "+finished.note);
            if(more)text+="\n"+(j.waiting?"Ready for ":"Now ")+j.step().name+" · "+duration(j.step().seconds);
            sound=finished.sound;
        }
    }
    ArrayList<Routine> saved=new ArrayList<>();
    ArrayList<Run> runs=new ArrayList<>();
    long lock;
    boolean privateAlerts=true;
    long earliest(){
        long t=Long.MAX_VALUE;
        for(Run j:runs)if(j.due>0)t=Math.min(t,j.due);
        return t==Long.MAX_VALUE?0:t;
    }
    Run start(Routine r,long now){
        if(!r.valid())throw new IllegalArgumentException();
        Run j=new Run(r,now);runs.add(j);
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
                if(!more){iter.remove();break;}
            }
            if(latest!=null)result.add(latest);
        }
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
        return e;
    }
}
