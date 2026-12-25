package dev.sirsips;
import java.time.*;
import java.util.*;
import java.io.*;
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
        Plan defaults=new Plan(20,15);
        long t=Instant.parse("2026-12-25T23:50:00Z").toEpochMilli();
        for(int i=0;i<20;i++)assert defaults.at(defaults.first(t),i)==t+(i+1)*900000L;
        assert defaults.at(defaults.first(t),19)==Instant.parse("2026-12-26T04:50:00Z").toEpochMilli();
        assert !defaults.stable(Instant.parse("2026-03-08T05:00:00Z").toEpochMilli(),ZoneId.of("America/New_York"));
        ZoneId zone=ZoneId.of("America/New_York");
        assert defaults.lockEnd(t,ZoneOffset.UTC)==Instant.parse("2026-12-26T04:51:00Z").toEpochMilli();
        assert defaults.lockEnd(Instant.parse("2026-12-25T14:00:00Z").toEpochMilli(),zone)==Instant.parse("2026-12-26T05:00:00Z").toEpochMilli();
        for(int i=0;i<1440;i++){
            ZonedDateTime local=LocalDate.of(2026,12,25).atStartOfDay(zone).plusMinutes(i);
            long start=local.toInstant().toEpochMilli();
            long until=defaults.lockEnd(start,zone);
            assert until>defaults.at(defaults.first(start),19);
            assert Instant.ofEpochMilli(until).atZone(zone).toLocalDate().isAfter(local.toLocalDate());
        }
        int cases=0;
        for(int n=1;n<=100;n++)for(int m=1;m<=1439;m++){
            assert Plan.valid(n,m)==(n*m<1440);
            if(!Plan.valid(n,m))continue;
            Plan p=new Plan(n,m);
            long first=p.first(t);
            assert first==t+m*60000L;
            assert p.last(first)==t+n*m*60000L;
            assert p.lockEnd(t,zone)>p.last(first);
            for(int j=0;j<n;j++)assert p.at(first,j)==t+(j+1)*m*60000L;
            cases++;
        }
        assert !Plan.valid(0,15)&&!Plan.valid(101,1)&&!Plan.valid(1,0)&&!Plan.valid(1,1440);
        assert new Plan(1,5).title().equals("1 alarm");
        assert new Plan(6,10).detail().contains("1 hr");
        assert new Plan(1,1).stable(Instant.parse("2026-03-08T05:00:00Z").toEpochMilli(),zone);
        System.out.println("Passed "+cases+" valid schedules");
        for(int n=1;n<=100;n++){
            Plan p=new Plan(n,1);
            long base=p.first(t+15432);
            assert base==t+75432;
            Timeline q=new Timeline("original",base,p,0);
            for(int j=0;j<n;j++){
                String token=q.token();
                assert q.active()&&q.accepts(token)&&q.index==j;
                Timeline cancelled=new Timeline("",0,p,0);
                assert !cancelled.active()&&!cancelled.accepts(token);
                assert !new Timeline("replacement",base,p,0).accepts(token);
                assert q.advance(q.due()-5,false).index==j;
                assert q.advance(q.due()+1,false).index==j+1;
                q=q.advance(q.due(),true);
                assert !q.accepts(token);
            }
            assert !q.active();
        }
        Timeline delayed=new Timeline("test",t,defaults,0);
        assert delayed.advance(t+1900000,true).index==3;
        assert !delayed.advance(t+86400000L,false).active();
        System.out.println("Passed release, cancellation, replay, replacement and restart checks");
        List<float[][]> a=Arrays.asList(tone(9,300),tone(10,300),tone(11,300));
        assert Voice.matches(a,tone(12,300));
        assert !Voice.matches(a,tone(10,2700));
        System.out.println("Passed timing, rollover, DST and synthetic sound checks");
    }
}
