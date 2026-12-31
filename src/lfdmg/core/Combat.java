package lfdmg.core;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.util.*;

public final class Combat {
    public record Rules(String revision,double base,double terminatorDivisor,int arrows,double[] megaBonus) {}
    public static final Rules RULES = new Gson().fromJson(new InputStreamReader(
        Objects.requireNonNull(Combat.class.getResourceAsStream("/rules.json"))),Rules.class);
    public enum Weapon { MELEE, BOW, TERMINATOR }
    public record Points(int str,int cd,int cc,int speed) {
        public int total(){return str+cd+cc+speed;}
        public String label(){return str+" / "+cd+" / "+cc+" / "+speed;}
    }
    public record Stats(double str,double cd,double cc,double speed) {
        public Stats change(Points from,Points to,Stats step){
            return new Stats(str+(to.str-from.str)*step.str,cd+(to.cd-from.cd)*step.cd,
                cc+(to.cc-from.cc)*step.cc,speed+(to.speed-from.speed)*step.speed);
        }
    }
    // A row gives the first applicable speed and the measured attacks per second.
    public record Rate(double threshold,double attacks) {}
    public record Input(String name,String target,Weapon type,double damage,Stats now,
                        Points allocation,int available,Stats step,int overload,double additive,
                        double factor,List<Rate> rates,double landed,double cap) {
        public double rate(double speed) {
            for(int i=rates.size()-1;i>=0;i--)
                if(speed+1e-9>=rates.get(i).threshold)return rates.get(i).attacks;
            throw new IllegalArgumentException("공속 구간 누락");
        }
        public Stats stats(Points p){return now.change(allocation,p,step);}
    }
    public record Hit(Stats stats,double chance,double megaChance,double normal,double critical,
                      double mega,double expected,double shot,double rate,double perfect,double effective) {}
    static double probability(double percent){return Math.clamp(percent/100,0,1);}
    public static Hit hit(Input b, Points p) {
        Stats s=b.stats(p);
        double cc=s.cc/(b.type==Weapon.TERMINATOR?RULES.terminatorDivisor:1);
        double crit=probability(cc);
        // Hypothesis only. Never add enchantment sheet stats a second time.
        double mega=b.overload==0?0:probability(cc-100);
        double raw=(RULES.base+b.damage)*(1+s.str/100)*(1+b.additive/100)*b.factor;
        double critical=raw*(1+s.cd/100);
        double n=Math.min(b.cap,raw),c=Math.min(b.cap,critical);
        double m=Math.min(b.cap,critical*(1+RULES.megaBonus[b.overload]));
        double mean=n*(1-crit)+c*(crit-mega)+m*mega;
        double shot=mean*(b.type==Weapon.TERMINATOR?RULES.arrows:1);
        double rate=b.rate(s.speed);
        return new Hit(s,cc,mega,n,c,m,mean,shot,rate,shot*rate,mean*b.landed*rate);
    }
    public enum Mode { FREE, CURRENT, BUDGET, MAXIMUM, CUSTOM }
    public record Candidate(Input build,long price,boolean sameGear,Map<String,String> parts) {}
    public record Result(Candidate choice,Points points,Hit current,Hit best,long count,boolean complete) {}
    // An extra point within a constant rate plateau can always be moved to STR
    // or CD without reducing any branch of capped expected damage.
    private static boolean plateau(Input b,int a){
        double speed=b.now.speed+(a-b.allocation.speed)*b.step.speed;
        double before=b.now.speed+(a-1-b.allocation.speed)*b.step.speed;
        return b.rate(speed)==b.rate(before);
    }
    public static Result optimize(List<Candidate> builds,Mode mode,long budget,Set<String> locks,long limit){
        Candidate first=builds.getFirst(),choice=first;
        Points winner=first.build.allocation;
        Hit current=hit(first.build,winner),best=current;
        long count=0;
        for(Candidate candidate:builds){
            if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
            Input b=candidate.build;
            if(!first.build.target.equals(b.target)||candidate.price<0)throw new IllegalArgumentException("후보 대상/비용 확인");
            if(mode==Mode.FREE && candidate.price!=0 || mode==Mode.CURRENT && !candidate.sameGear ||
               mode==Mode.BUDGET && candidate.price>budget)continue;
            if(mode==Mode.CUSTOM && locks.stream().anyMatch(k->!Objects.equals(first.parts.get(k),candidate.parts.get(k))))continue;
            int n=b.available;
            boolean custom=mode==Mode.CUSTOM;
            boolean lockSpeed=custom&&locks.contains("speed"),lockCc=custom&&locks.contains("cc");
            boolean lockStr=custom&&locks.contains("str"),lockCd=custom&&locks.contains("cd");
            Points fixed=first.build.allocation;
            int maxSpeed=b.step.speed>0?n:0;
            int minSpeed=lockSpeed?fixed.speed:0;
            for(int a=minSpeed;a<=maxSpeed;a++){
                if(lockSpeed&&a!=minSpeed)break;
                if(a>0&&!lockSpeed&&(!lockStr||!lockCd)&&plateau(b,a))continue;
                int maxCc=b.step.cc>0?n-a:0;
                for(int c=lockCc?fixed.cc:0;c<=maxCc;c++){
                    if(lockCc&&c!=fixed.cc)break;
                    int rest=n-a-c;
                    int min=lockStr?fixed.str:lockCd?rest-fixed.cd:0;
                    int max=lockCd?rest-fixed.cd:lockStr?fixed.str:rest;
                    if(min<0||max>rest||lockStr&&lockCd&&min!=max)continue;
                    for(int s=min;s<=max;s++){
                        Points p=new Points(s,rest-s,c,a);
                        if(count==limit)return new Result(choice,winner,current,best,count,false);
                        if((++count&16383)==0 && Thread.currentThread().isInterrupted())
                            throw new java.util.concurrent.CancellationException();
                        Hit h=hit(b,p);
                        if(h.effective>best.effective || h.effective==best.effective && (candidate.price<choice.price || candidate==choice && winner.total()<n)){
                            best=h;winner=p;choice=candidate;
                        }
                    }
                }
            }
        }
        return new Result(choice,winner,current,best,count,true);
    }
}
