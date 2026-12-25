package dev.sirsips;
import java.time.*;
final class Plan {
    final int total,minutes;
    static boolean valid(int n,int m){return n>=1&&n<=100&&m>=1&&m<=1439&&n*m<1440;}
    Plan(int n,int m){
        if(!valid(n,m))throw new IllegalArgumentException();
        total=n;minutes=m;
    }
    long lockEnd(long now, ZoneId zone){
        long midnight=Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        return Math.max(midnight,last(first(now))+60000);
    }
    long first(long now){return now+minutes*60000L;}
    long at(long first,int index){return first+index*minutes*60000L;}
    long last(long first){return at(first,total-1);}
    boolean stable(long now,ZoneId zone){
        return zone.getRules().getOffset(Instant.ofEpochMilli(now)).equals(
            zone.getRules().getOffset(Instant.ofEpochMilli(last(first(now)))));
    }
    String title(){return total+(total==1?" alarm":" alarms");}
    String detail(){
        int duration=total*minutes,h=duration/60,m=duration%60;
        String length=(h==0?"":h+" hr ")+(m==0?"":m+" min");
        return total==1?"In "+length.trim():"Every "+minutes+" min  •  "+length.trim()+" total";
    }
}
