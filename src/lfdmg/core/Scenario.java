package lfdmg.core;

import static lfdmg.core.Combat.*;
import java.util.*;
import java.nio.file.*;
import java.io.*;
import com.google.gson.*;

public final class Scenario {
    public static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    public static final List<String> KEYS=List.of("target","weapon","type","damage","str","cd","cc","speed",
        "overload","additive","factor","landed","rates","cap","total","allocation","step","power","reforge","gear",
        "pet","observed","mode","budget","locks");
    public static Map<String,String> blank(String weapon){
        Map<String,String> m=new LinkedHashMap<>();
        KEYS.forEach(k->m.put(k,""));
        m.put("weapon",weapon);m.put("mode","FREE");
        return m;
    }
    static void check(boolean ok,String field){if(!ok)throw new IllegalArgumentException("입력 확인 · "+field);}
    static double number(String raw,String key){
        try{
            double d=Double.parseDouble(raw.trim());
            check(Double.isFinite(d)&&d>=0&&d<=1e15,key);return d;
        }catch(NumberFormatException e){throw new IllegalArgumentException("숫자 필요 · "+key);}
    }
    static int integer(double d,String key,int max){check(d==(int)d&&d<=max,key);return (int)d;}
    static double[] vector(String raw,int n,String key){
        String[] parts=raw.trim().split(",",-1);
        check(parts.length==n,key);
        return Arrays.stream(parts).mapToDouble(s->number(s,key)).toArray();
    }
    public record Form(Map<String,String> values){
        String get(String k){return Objects.requireNonNullElse(values.get(k),"").trim();}
        double num(String k){return number(get(k),k);}
        public Candidate parse(boolean primary){
            check(!get("target").isBlank()&&!get("weapon").isBlank(),"target / weapon");
            Weapon type;
            try{type=Weapon.valueOf(get("type").toUpperCase(Locale.ROOT));}
            catch(Exception e){throw new IllegalArgumentException("type · MELEE / BOW / TERMINATOR");}
            Stats stats=new Stats(num("str"),num("cd"),num("cc"),num("speed"));
            int ol=integer(num("overload"),"overload",5);
            check(type!=Weapon.MELEE||ol==0,"근접 Overload 불가");
            int total=integer(num("total"),"total",1000);
            double[] p=vector(get("allocation"),4,"allocation");
            Points now=new Points(integer(p[0],"str",total),integer(p[1],"cd",total),
                integer(p[2],"cc",total),integer(p[3],"speed",total));
            check(now.total()<=total,"배분 초과");
            double[] t=vector(get("step"),4,"step");
            check(total==0||t[0]>0&&t[1]>0,"step · STR/CD");
            check((p[2]==0||t[2]>0)&&(p[3]==0||t[3]>0),"step · CC/AS");
            Stats step=new Stats(t[0],t[1],t[2],t[3]);
            Stats base=stats.change(now,new Points(0,0,0,0),step);
            check(Math.min(Math.min(base.str(),base.cd()),Math.min(base.cc(),base.speed()))>=-1e-9,"분배 전 음수");
            List<Rate> rates=new ArrayList<>();
            double prior=-1;
            for(String part:get("rates").split(";",-1)){
                double[] pair=vector(part,2,"rates");
                check(pair[0]>prior&&pair[1]>0,"rates 오름차순");
                rates.add(new Rate(pair[0],pair[1]));prior=pair[0];
            }
            check(rates.getFirst().threshold()==0 && (t[3]==0||rates.size()>1),"rates · 0부터, 공속 탐색 시 구간 필요");
            check(num("landed")<=(type==Weapon.TERMINATOR?RULES.arrows():1),"landed");
            double cap=num("cap");
            Input input=new Input(get("weapon"),get("target"),type,num("damage"),stats,now,total,step,
                ol,num("additive"),num("factor"),rates,num("landed"),cap==0?Double.POSITIVE_INFINITY:cap);
            Map<String,String> parts=new TreeMap<>();
            for(String k:List.of("weapon","type","power","reforge","gear","pet","overload"))parts.put(k,get(k));
            if(!primary)check(Set.of("true","false").contains(get("sameGear")),"sameGear");
            double price=primary?0:num("cost");check(price==Math.floor(price),"cost");
            return new Candidate(input,(long)price,primary||Boolean.parseBoolean(get("sameGear")),parts);
        }
        public Result run(Path dir)throws IOException{
            List<Candidate> pool=new ArrayList<>();pool.add(parse(true));
            if(Files.isDirectory(dir))try(var paths=Files.list(dir)){
                for(Path f:paths.filter(p->p.toString().endsWith(".json")).sorted().toList())
                    pool.add(new Form(read(f)).parse(false));
            }
            Mode mode=Mode.valueOf(get("mode").toUpperCase(Locale.ROOT));
            Set<String> locks=new HashSet<>();
            if(mode==Mode.CUSTOM && !get("locks").isEmpty())for(String k:get("locks").split(",")){
                String key=k.trim();
                check(Set.of("str","cd","cc","speed").contains(key)||
                    !pool.getFirst().parts().getOrDefault(key,"").isBlank(),"locks "+key);
                locks.add(key);
            }
            if(!get("observed").isBlank())check(num("observed")>0,"observed");
            return optimize(pool,mode,mode==Mode.BUDGET?(long)num("budget"):0,locks,5_000_000);
        }
    }
    public static Map<String,String> read(Path path)throws IOException{
        var data=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        Map<String,String> m=new LinkedHashMap<>();
        data.entrySet().forEach(e->m.put(e.getKey(),e.getValue().getAsString()));
        return m;
    }
}
