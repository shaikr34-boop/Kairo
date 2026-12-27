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
        HashMap<String,Routine> index=new HashMap<>();
        for(Routine r:Library.presets())assert index.put(r.id,r)==null;
        assert index.size()==128;
        for(String g:groups)assert index.values().stream().filter(r->r.category.equals(g)).count()==16;
        Routine h=index.get("preset:HIIT"),tab=index.get("preset:Tabata-style timer");
        assert h.repeat==8&&h.step(0).seconds==40&&h.step(1).seconds==20;
        assert tab.repeat==8&&tab.step(0).seconds==20&&tab.step(1).seconds==10;
        assert Library.matches(tab,"activity",5)&&!Library.matches(h,"",5);
        assert Library.matches(h,"EXERCISE",8);
        Routine box=index.get("preset:Boxing rounds");
        assert box.step(0).seconds==180&&box.step(1).seconds==60;
        Engine plank=new Engine();plank.start(index.get("preset:Plank timer"),now);
        plank=Engine.decode(plank.encode());
        for(int x=0;x<4;x++){
            Alert cue=plank.tick(now+(x+1)*15000L,true).get(0);
            assert cue.sound==CUE&&cue.cue==x;
        }
        System.out.println("Unique IDs, 16 per category, fitness timing, search and restored voice cues passed");
        System.out.println(Library.presets().size()+" presets passed in "+groups.size()+" groups");
        Engine profile=new Engine();
        List<Routine> all=Library.presets();
        for(int g=0;g<8;g++){
            List<Routine> ordered=Library.ranked(all,g,"",0,profile);
            assert ordered.size()==16;
            for(int i=0;i<3;i++)assert Library.pick(g,ordered.get(i))==i:ordered.get(i).name;
            for(Routine r:Library.ranked(all,g,"",5,profile))assert r.length()<=300;
        }
        Routine testPick=index.get("preset:Plank timer");
        profile.start(testPick,now);profile.clear();profile.personalize(true);
        assert profile.uses(testPick)==0;
        profile.start(testPick,now);profile.start(testPick,now);
        profile.saved.add(testPick.copy());profile.saved.get(0).favorite=true;
        profile=Engine.decode(profile.encode());
        assert profile.uses(testPick)==2;
        assert Library.ranked(all,3,"",0,profile).get(0).id.equals(testPick.id);
        assert Library.ranked(all,3,"boxing",0,profile).size()==1;
        profile.personalize(false);
        profile=Engine.decode(profile.encode());profile.personalize(true);
        assert profile.uses(testPick)==0&&profile.saved.get(0).favorite&&profile.runs.size()==2;
        assert Library.ranked(all,3,"",0,profile).get(0).name.equals("Gym rest timer");
        System.out.println("All 24 picks, search, ranking, opt-in and clearing counts passed");
        Engine home=new Engine();
        assert home.featured(all).id.equals("preset:Pomodoro 25 / 5");
        assert home.choose(3)&&home.choose(0)&&home.choose(7)&&!home.choose(1);
        assert home.featured(all).id.equals("preset:Gym rest timer");
        assert home.groupAt(0)==3&&home.groupAt(1)==0&&home.groupAt(2)==7;
        Set<Integer> order=new HashSet<>();
        for(int x=0;x<8;x++)assert order.add(home.groupAt(x));
        assert home.choose(3)&&home.groupAt(0)==0;
        home.start(all.get(0),now);assert home.recent.isEmpty();home.clear();
        home.setRecent(true);
        for(int x=0;x<7;x++)home.start(all.get(x),now);
        assert home.recent.size()==5&&home.recent.get(4).id.equals(all.get(2).id);
        home.start(all.get(2),now);
        assert home.recent.size()==5&&home.recent.get(0).id.equals(all.get(2).id);
        Routine custom=all.get(7).copy();custom.id="local";custom.favorite=true;
        home.saved.add(custom);home.featureId=custom.id;home.start(custom,now);
        custom.steps.get(0).seconds=40;
        assert home.recent.get(0).step(0).seconds!=40;
        home.showTools=false;home.showFavorites=false;home.showFeature=false;
        home=Engine.decode(home.encode());
        assert home.recent.size()==5&&home.interests.size()==2&&home.runs.size()==9;
        assert home.featured(all).id.equals("local")&&home.saved.get(0).favorite;
        assert !home.showTools&&!home.showFeature&&!home.showFavorites;
        home.forget(home.saved.get(0));
        assert home.featureId.isEmpty()&&home.recent.size()==4;
        home.setRecent(false);home=Engine.decode(home.encode());
        assert home.recent.isEmpty()&&!home.keepRecent&&home.runs.size()==9;
        System.out.println("Home choices, order, recent limit, copies, removal, privacy and restore passed");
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
        // Local wall clock changes, DST, start windows and repeated weekly alarms.
        TimeZone initial=TimeZone.getDefault();
        try{
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
            ZoneId eastern=ZoneId.systemDefault();
            long saturday=LocalDate.of(2026,3,7).atTime(18,0).atZone(eastern).toInstant().toEpochMilli();
            Routine tiny=Library.make(1,"Ten seconds",1,"Go",10,"");
            Plan gap=new Plan(tiny,64,150,saturday);
            assert Instant.ofEpochMilli(gap.next).atZone(eastern).toLocalTime().equals(LocalTime.of(3,30));
            long fall=LocalDate.of(2026,11,1).atStartOfDay(eastern).toInstant().toEpochMilli();
            Plan repeated=new Plan(tiny,64,90,fall);
            repeated.reset(repeated.next);
            assert Instant.ofEpochMilli(repeated.next).atZone(eastern).getDayOfMonth()==8;
            for(int mask=1;mask<=127;mask++)for(int minute:new int[]{0,90,150,490,1439}){
                Plan plan=new Plan(tiny,mask,minute,saturday);
                for(int trial=0;trial<9;trial++){
                    long previous=plan.next;int day=Instant.ofEpochMilli(previous).atZone(eastern).getDayOfWeek().getValue();
                    assert (mask&(1<<(day-1)))!=0;
                    plan.reset(previous);assert plan.next>previous&&plan.next-previous<=169L*3600000;
                }
            }
            Engine weekly=new Engine();weekly.plans.add(new Plan(tiny,31,480,saturday));
            long monday=LocalDate.of(2026,3,9).atTime(8,0).atZone(eastern).toInstant().toEpochMilli();
            assert weekly.earliest()==monday;
            weekly=Engine.decode(weekly.encode());assert weekly.earliest()==monday;
            assert weekly.tick(monday-1,true).isEmpty();
            assert weekly.tick(monday,true).get(0).starting;
            assert weekly.tick(monday,true).isEmpty()&&weekly.runs.size()==1;
            weekly.tick(monday+10000,true);assert weekly.runs.isEmpty();
            long tue=weekly.earliest();assert tue==monday+86400000L;
            assert weekly.tick(tue+60000,true).isEmpty()&&weekly.runs.isEmpty();
            long wed=weekly.earliest();weekly.start(tiny,wed-1000);
            assert weekly.tick(wed,true).isEmpty()&&weekly.runs.size()==1;
            weekly.clear();weekly.plans.get(0).enabled=false;assert weekly.earliest()==0;
            System.out.println("5,715 recurrence transitions, DST, lateness, overlap, disable and restore passed");

            Engine log=new Engine();log.start(tiny,monday);log.tick(monday+10000,true);assert log.history.isEmpty();
            log.tracking(true);Run timer=log.start(tiny,monday);
            assert !log.control("pause","wrong",0,monday+2000);
            assert !log.control("pause",timer.id,1,monday+2000);
            assert log.control("pause",timer.id,0,monday+2000);
            assert !log.control("pause",timer.id,0,monday+3000);
            assert log.control("more",timer.id,0,monday+4000);
            assert log.control("resume",timer.id,0,monday+7000);
            log.controls=true;log=Engine.decode(log.encode());assert log.controls;
            assert log.earliest()==monday+75000;
            log.tick(monday+75000,true);assert log.history.get(0).seconds==70;
            long date=LocalDate.of(2026,3,9).toEpochDay();
            assert log.streak(date)==1&&log.streak(date+1)==1&&log.streak(date+2)==0;
            Run a1=log.start(tiny,tue),a2=log.start(tiny,tue);
            assert log.control("cycle",a1.id,0,tue)&&log.selected()==a2;
            log.tick(tue+10000,true);assert log.streak(date+1)==2;
            assert Arrays.equals(log.totals(date,3),new long[]{70,20,0});
            Run canceled=log.start(tiny,wed);log.clear();assert log.history.size()==3;
            log=Engine.decode(log.encode());assert log.history.size()==3;
            log.tracking(false);assert Engine.decode(log.encode()).history.isEmpty();
            System.out.println("Insights opt-in, private erase, paused time, extensions, streaks and control guards passed");
        }finally{TimeZone.setDefault(initial);}
        List<float[][]> samples=Arrays.asList(tone(9,300),tone(10,300),tone(11,300));
        assert Voice.matches(samples,tone(12,300));
        assert !Voice.matches(samples,tone(10,2700));
        System.out.println("Synthetic sound checks passed");
    }
}
