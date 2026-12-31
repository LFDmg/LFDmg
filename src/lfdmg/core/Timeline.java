package lfdmg.core;

import java.util.*;
import com.google.gson.*;

// Replay only explicitly supplied events. No inferred boss phases or server tick rounding.
public final class Timeline {
    public record Log(String environment,int ticks,int burst,double ticksPerSecond,double hp,
                      double mana,double maximum,List<Event> events) {
        public Report analyze(){
            return replay(events,ticks,burst,ticksPerSecond,hp,mana,maximum);
        }
    }
    public static Log read(String data){
        var root=JsonParser.parseString(data).getAsJsonObject();
        requireFields(root,Log.class);
        for(var event:root.getAsJsonArray("events"))requireFields(event.getAsJsonObject(),Event.class);
        return new Gson().fromJson(root,Log.class);
    }
    private static void requireFields(JsonObject node,Class<?> type){
        for(var component:type.getRecordComponents()){
            String k=component.getName();
            if(!node.has(k)||node.get(k).isJsonNull()||
                component.getType()==int.class && node.get(k).getAsDouble()!=node.get(k).getAsInt())
                throw new IllegalArgumentException(k);
        }
    }
    public enum Phase { HP, IMMUNE, HITS }
    public enum Source { DIRECT, FEROCITY, ABILITY }
    public record Event(int tick,Phase phase,Source source,double damage,double manaCost,
                        double manaGain,int cooldown,int lockout,double cap){}
    public record Report(double total,double burstDps,double sustainedDps,double effectiveDps,
                         double ferocity,double ability,int hits,int skipped,double mana,Integer killTick){}
    public static Report replay(List<Event> events,int ticks,int burst,double ticksPerSecond,
                                double hp,double mana,double maximum){
        if(ticks<1||burst<1||burst>ticks||ticksPerSecond<=0||hp<=0||mana<0||mana>maximum||
                !Double.isFinite(hp+mana+maximum+ticksPerSecond))throw new IllegalArgumentException();
        int last=-1,hits=0,skipped=0;
        long ready=0,immune=0;
        Integer killed=null;
        double total=0,early=0,ability=0,extra=0;
        for(Event e:events){
            if(e.tick<last||e.tick>=ticks||e.damage<0||e.cap<0||e.manaCost<0||e.manaGain<0||
                e.cooldown<0||e.lockout<0||!Double.isFinite(e.damage+e.manaCost+e.manaGain+e.cap)||
                e.phase==null||e.source==null)throw new IllegalArgumentException();
            last=e.tick;
            mana=Math.min(maximum,mana+e.manaGain);
            if(mana<e.manaCost||e.source==Source.ABILITY&&e.tick<ready){skipped++;continue;}
            mana-=e.manaCost;
            if(e.source==Source.ABILITY)ready=(long)e.tick+e.cooldown;
            if(e.tick<immune||e.phase==Phase.IMMUNE){skipped++;continue;}
            immune=(long)e.tick+e.lockout;
            if(e.phase==Phase.HITS){hits++;continue;}
            double d=Math.min(e.damage,e.cap);
            if(e.source==Source.FEROCITY)extra+=d;
            if(e.source==Source.ABILITY)ability+=d;
            total+=d;
            if(e.tick<burst)early+=d;
            if(killed==null&&total>=hp)killed=e.tick;
        }
        return new Report(total,early*ticksPerSecond/burst,total*ticksPerSecond/ticks,
            Math.min(hp,total)*ticksPerSecond/ticks,extra,ability,hits,skipped,mana,killed);
    }
}
