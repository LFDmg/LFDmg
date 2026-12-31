import static lfdmg.core.Combat.*;
import static lfdmg.core.Timeline.*;
import lfdmg.core.Scenario;
import lfdmg.client26.InventoryView;
import lfdmg.client26.MenuState;
import lfdmg.profile.Profiles;
import java.util.*;
import java.nio.file.*;

public class Regression {
    static int tests;
    static void ok(boolean yes){tests++;if(!yes)throw new AssertionError("check "+tests);}
    static void eq(double x,double y){ok(Math.abs(x-y)<1e-7);}
    static void reject(Runnable task){
        try{task.run();throw new AssertionError("accepted invalid");}
        catch(IllegalArgumentException expected){tests++;}
    }
    static Map<String,String> form(){
        var m=Scenario.blank("fixture");
        m.putAll(Map.of("type","MELEE","target","test","damage","95","str","100","cd","100","cc","50","speed","0"));
        m.putAll(Map.of("additive","0","overload","0","factor","1","landed","1","rates","0,2;10,3",
            "cap","0","total","6","allocation","0,0,0,0","step","1,1,1,2"));
        return m;
    }
    static Input input(Map<String,String> m){return new Scenario.Form(m).parse(true).build();}
    public static void main(String[] args)throws Exception{
        for (int[] size : new int[][]{{320,240},{427,240},{480,270},{640,360},{960,540}}) {
            var view = InventoryView.fit(size[0], size[1]);
            ok(view.left() >= 0 && view.top() >= 0);
            var menu = new MenuState();
            ok(menu.page() == MenuState.Page.HOME && menu.count() == 0);
            menu.open(MenuState.Page.SELECT_ITEM);
            ok(view.selectedPitch() >= 17);
            ok(InventoryView.iconSize(view.pitch() - 1) >= 16);
            ok(InventoryView.iconSize(view.pitch() - 1) <= view.pitch() - 1);
            for (int slot = 0; slot < 36; slot++) {
                ok(view.hoveredSlot(slot, view.x(slot)+8, view.y(slot)+8, menu) == slot);
                menu.toggle(slot);
                ok(view.hoveredSlot(slot, view.selectedX(slot)+8, view.selectedY(slot)+8, menu) == slot);
                ok(view.selectedX(slot)+view.selectedPitch() <= view.left()+view.width()-8);
                ok(view.selectedY(slot)+view.selectedPitch() <= view.top()+view.height()-6);
            }
            menu.back();
            ok(menu.page() == MenuState.Page.HOME && menu.count() == 36);
            menu.open(MenuState.Page.SELECT_ITEM);
            menu.toggle(8);
            ok(menu.slotAt(8) == 9 && !menu.contains(8));
            menu.toggle(menu.slotAt(0));
            ok(menu.slotAt(0) == 1 && menu.count() == 34);
            menu.toggle(-1);
            ok(menu.count() == 34);
            menu.back();
            menu.back();
            ok(menu.page() == MenuState.Page.HOME);
        }
        ok(InventoryView.iconSize(31) == 24);
        var zero=new Points(0,0,0,0);
        var m=form();
        var b=input(m);
        var h=hit(b,zero);
        eq(h.normal(),200);eq(h.critical(),400);eq(h.expected(),300);eq(h.effective(),600);
        eq(b.rate(9.99),2);eq(b.rate(10),3);
        m.put("cap","250");eq(hit(input(m),zero).expected(),225);
        m.put("cap","0");m.put("overload","5");reject(()->input(m));
        m.put("type","TERMINATOR");m.put("cc","600");m.put("landed","2");
        h=hit(input(m),zero);
        eq(h.chance(),150);eq(h.megaChance(),.5);eq(h.mega(),600);
        eq(h.expected(),500);eq(h.shot(),1500);eq(h.perfect(),3000);eq(h.effective(),2000);
        m.put("cc","400");eq(hit(input(m),zero).megaChance(),0);
        m.put("cc","900");eq(hit(input(m),zero).megaChance(),1);
        m.put("cc","200");eq(hit(input(m),zero).expected(),300);
        m.put("allocation","3,3,0,0");
        eq(hit(input(m),new Points(3,3,0,0)).expected(),300);
        m.put("additive","NaN");reject(()->input(m));
        var first=new Scenario.Form(form()).parse(true);
        var changed=form();changed.put("damage","200");changed.put("cost","50");
        changed.put("sameGear","false");changed.put("weapon","alt");
        var alt=new Scenario.Form(changed).parse(false);
        var pool=List.of(first,alt);
        for(Mode mode:Mode.values()){
            var best=optimize(pool,mode,49,Set.of("weapon"),5000);
            ok(best.choice()==(mode==Mode.MAXIMUM?alt:first));
            ok(best.complete());ok(best.points().total()==6);
        }
        ok(optimize(pool,Mode.BUDGET,50,Set.of(),5000).choice()==alt);
        ok(!optimize(pool,Mode.MAXIMUM,0,Set.of(),2).complete());
        // Independent Cartesian oracle with a synthetic speed breakpoint.
        for(int n=0;n<12;n++){
            var input=form();input.put("total",""+n);
            var result=new Scenario.Form(input).run(Path.of("no-candidates"));
            double peak=0;long count=0;
            for(int i=0;i<=n;i++)for(int j=0;j<=n;j++)for(int k=0;k<=n;k++)for(int l=0;l<=n;l++){
                if(i+j+k+l!=n)continue;
                count++;
                peak=Math.max(peak,100*(2+i*.01)*(1+(.5+.01*k)*(1+.01*j))*(l>=5?3:2));
            }
            eq(result.best().effective(),peak);ok(result.count()<=count);
        }
        for(String lock:List.of("speed","cc","str","cd","str,cd","str,cd,cc,speed")){
            var base=form();base.put("allocation","1,2,1,2");base.put("speed","4");
            var one=new Scenario.Form(base).parse(true);
            var locked=Set.of(lock.split(","));
            var result=optimize(List.of(one),Mode.CUSTOM,0,locked,5000);
            double max=0;
            for(int a=0;a<=6;a++)for(int c=0;c<=6-a;c++)for(int s=0;s<=6-a-c;s++){
                int d=6-a-c-s;
                if(locked.contains("speed")&&a!=2||locked.contains("cc")&&c!=1||
                   locked.contains("str")&&s!=1||locked.contains("cd")&&d!=2)continue;
                max=Math.max(max,hit(one.build(),new Points(s,d,c,a)).effective());
            }
            eq(result.best().effective(),max);
        }
        var fixture=Files.readString(Path.of("tests/replay.json"));
        var report=read(fixture).analyze();
        eq(report.total(),100);eq(report.killTick(),2);eq(report.hits(),1);
        reject(()->read(fixture.replace("manaCost","invalid")));
        var events=List.of(
            new Event(0,Phase.HITS,Source.DIRECT,500,0,0,0,0,500),
            new Event(1,Phase.IMMUNE,Source.DIRECT,500,0,0,0,0,500),
            new Event(2,Phase.HP,Source.ABILITY,80,10,0,5,2,60),
            new Event(3,Phase.HP,Source.DIRECT,80,0,0,0,0,80),
            new Event(4,Phase.HP,Source.ABILITY,80,10,10,5,0,60),
            new Event(5,Phase.HP,Source.FEROCITY,30,0,0,0,0,100),
            new Event(7,Phase.HP,Source.ABILITY,80,10,0,5,0,60));
        var r=replay(events,20,5,20,140,10,10);
        eq(r.hits(),1);eq(r.skipped(),3);eq(r.ability(),120);eq(r.ferocity(),30);
        eq(r.effectiveDps(),140);eq(r.killTick(),7);eq(r.burstDps(),240);eq(r.sustainedDps(),150);
        String json="""
        {"success":true,"profiles":[{"cute_name":"A","members":{"abc":{"x":1}}},
        {"cute_name":"B","selected":true,"members":{"abc":{"inventory":{"test":1},
        "pets_data":{"pets":[{"active":true,"type":"TEST"}]}}}}]}
        """;
        var profiles=Profiles.parse(json,"abc");
        ok(profiles.size()==2);ok(profiles.getFirst().selected());ok(profiles.getFirst().pet().equals("TEST"));
        ok(!profiles.getLast().inventoryVisible());
        ok(Profiles.parse("{\"success\":true,\"profiles\":null}","abc").isEmpty());
        reject(()->Profiles.parse("{\"success\":false}","abc"));
        ok(RULES.revision().equals("2026.12.31-r1"));
        for(String name:List.of("lfdmg.client26.LFDmg","lfdmg.client26.Dashboard"))
            Class.forName(name,false,Regression.class.getClassLoader()).getDeclaredMethods();
        System.out.println(tests+" Java checks passed (synthetic)");
    }
}
