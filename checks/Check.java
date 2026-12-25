package dev.sirsips;
import java.time.*;
import java.util.*;
import java.io.*;
import static dev.sirsips.Engine.*;
public class Check {
    static float[][] tone(int step,int pitch){
        Voice v=new Voice();short[] frame=new short[320];
        for(int i=0;i<step*4;i++){
            for(int j=0;j<320;j++)frame[j]=(short)(4800*Math.sin(2*Math.PI*(pitch+310*(i/step))*j/16000));
            v.accept(frame);
        }
        Arrays.fill(frame,(short)0);
        for(int i=0;i<18;i++)assert v.accept(frame)==null;
        return v.accept(frame);
    }
    public static void main(String[] args)throws Exception{
        long now=Instant.parse("2026-12-25T23:50:00Z").toEpochMilli();
        int valid=0;
        for(int n=1;n<=100;n++)for(int minutes=1;minutes<=1439;minutes++){
            Routine p=Library.water(n,minutes);
            assert p.valid()==(n*minutes<1440);
            if(!p.valid())continue;
            valid++;
            Engine e=new Engine();e.start(p,now);
            for(int j=1;j<=n;j++){
                assert e.earliest()==now+j*minutes*60000L;
                assert e.tick(e.earliest(),true).size()==1;
            }
            assert e.runs.isEmpty()&&e.earliest()==0&&e.locked(now);
        }
        assert valid==7404;
        System.out.println(valid+" interval schedules passed");
        HashSet<String> groups=new HashSet<>();
        for(Routine r:Library.presets()){
            groups.add(r.category);assert r.valid():r.name;
            Engine e=new Engine();e.start(r,now);int i=0;
            while(e.earliest()!=0){
                long when=e.earliest();
                assert e.tick(when-1,true).isEmpty();
                assert e.tick(when,true).size()==1;
                assert e.tick(when,true).isEmpty();
                i++;
            }
            assert i==r.count();assert e.runs.isEmpty();
        }
        assert groups.size()==8;
        System.out.println(Library.presets().size()+" presets passed in "+groups.size()+" groups");
        Routine pom=Library.pomodoro(30,5,4,20);
        assert pom.length()==155*60;
        Engine e=new Engine();
        Run a=e.start(pom,now),b=e.start(Library.water(2,15),now);
        assert e.earliest()==b.due;
        a.toggle(now+1000);assert a.left==1799000&&e.earliest()==b.due;
        a.extend(60);assert a.left==1859000;
        a.toggle(now+2000);assert a.due==now+1861000;
        e.runs.remove(b);assert e.earliest()==a.due;
        assert a.advance(now,false)&&a.step().seconds==300;
        e.clear();assert e.earliest()==0&&!e.locked(now)&&e.tick(now+9999999,true).isEmpty();
        e.start(pom,now);e.start(pom,now);assert e.tick(now+1800000,true).size()==2;
        e.clear();pom.manual=true;pom.favorite=true;pom.steps.get(0).note="Test • 你好";
        e.saved.add(pom);a=e.start(pom,now);
        pom.steps.get(0).name="Edited";
        assert !a.step().name.equals("Edited");
        assert e.tick(a.due,true).get(0).text.contains("你好");
        assert a.waiting&&e.earliest()==0&&a.left==300000;
        Engine restart=Engine.decode(e.encode());
        assert restart.saved.get(0).favorite&&restart.saved.get(0).steps.get(0).note.equals("Test • 你好");
        a=restart.runs.get(0);assert a.waiting&&a.pos==1;
        a.toggle(now);assert a.due==now+300000&&!a.waiting;
        restart.clear();restart.start(Library.water(10,1),now);
        assert restart.tick(now+200000,false).isEmpty()&&restart.earliest()==now+240000;
        assert restart.tick(now+9999999,true).isEmpty()&&restart.runs.isEmpty();
        assert !Library.make(1,"Empty",1).valid();
        assert !Library.make(1,"Invalid",1,"A",0,"").valid();
        assert Library.make(1,"Second",1,"A",1,"").valid();
        System.out.println("Parallel, manual, pause/resume, skip, extend, cancel, restart and notes passed");
        List<float[][]> samples=Arrays.asList(tone(9,300),tone(10,300),tone(11,300));
        assert Voice.matches(samples,tone(12,300));
        assert !Voice.matches(samples,tone(10,2700));
        System.out.println("Synthetic sound checks passed");
    }
}
