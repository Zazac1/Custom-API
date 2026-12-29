import fr.zazac1.customapi.*;
import fr.zazac1.customapi.Registry.*;
import fr.zazac1.customapi.menu.Shortcuts;
import fr.zazac1.customapi.menu.Shortcuts.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;

public class Checks {
    static final String R="customrecipe", L="customloottables", M="mp3musicdiscs",
            B="custombiomes", D="customdimensions", T="customtrades";
    static final Context TITLE=new Context(Scope.TITLE,Map.of());
    static int checks;
    static void expect(boolean ok) {
        checks++;
        if(!ok) throw new AssertionError("check "+checks);
    }
    static Key home(String id) { return new Key(id,"home"); }
    static Descriptor<String> descriptor(String id, BooleanSupplier route, Function<Context,State> policy) {
        return new Descriptor<>(id,"1",id+".open",Key.parse("minecraft:paper"),700,home(id),
            route,policy,(parent,c) -> parent+"/"+id+"/"+c.scope(),
            List.of(new Service("catalog",1,Set.of("list"),r -> policy.apply(r.context()),
                r -> r.context().values().containsKey("empty") ? List.of() : List.of("oak"))));
    }
    static List<String> subset(List<String> pool,int mask) {
        List<String> ids=new ArrayList<>();
        for(int i=0;i<pool.size();i++) if((mask&(1<<i))!=0) ids.add(pool.get(i));
        return ids;
    }
    static void matrix() {
        int scenarios=0;
        for(var pool: List.of(List.of(R,L,M,B,D),List.of(R,L,M,T)))
        for(int mask=0;mask<(1<<pool.size());mask++)
        for(int mode=0;mode<4;mode++)
        for(boolean menu:List.of(false,true))
        for(boolean present:List.of(false,true)) {
            scenarios++;
            var ids=subset(pool,mask);
            Scope scope=mode==0?Scope.TITLE:mode==1?Scope.LOCAL:Scope.REMOTE;
            boolean allowed=mode==2;
            var surface=mode==0?Surface.TITLE:Surface.PAUSE;
            List<String> expected=new ArrayList<>();
            for(String id:ids) {
                if(mode==0 && menu && !id.equals(M)) continue;
                if(mode>=2 && !(allowed && (id.equals(M)||id.equals(T)))) continue;
                expected.add(id);
            }
            Map<String,String> installed=new HashMap<>();
            List<Descriptor<String>> entries=new ArrayList<>();
            for(String id:ids) {
                installed.put(id,"1");
                entries.add(descriptor(id,()->!id.equals(M),c ->
                    c.scope()!=Scope.REMOTE || allowed && Set.of(M,T).contains(id) ? State.READY:State.DENIED));
            }
            Collections.reverse(entries);
            var registry=new Registry<>(installed,present?entries:List.of(),Set.of());
            var context=new Context(scope,Map.of());
            for(int[] size:List.of(new int[]{320,240},new int[]{480,300},new int[]{640,360},new int[]{1280,720})) {
                var frame=new Shortcuts(registry,surface,scenarios);
                List<String> standalone=new ArrayList<>();
                for(var entry:entries) {
                    boolean claimed=frame.claim(entry.id(),surface,scenarios);
                    expect(claimed==present);
                    if(!claimed && entry.access().apply(context)==State.READY &&
                       !(scope==Scope.TITLE && menu && entry.modMenuReady().getAsBoolean())) standalone.add(entry.id());
                }
                var view=frame.layout(size[0],size[1],context,menu,List.of());
                expect(view.size()==(present?ids.size():0));
                if(!present) {
                    Collections.reverse(standalone);
                    expect(standalone.equals(expected)); // eligibility only; no legacy geometry simulated
                    continue;
                }
                int rank=0;
                for(String id:ids) {
                    var dest=frame.destination(home(id)).orElseThrow();
                    if(expected.contains(id)) {
                        expect(expected.get(rank).equals(id));
                        expect(dest.kind()==Kind.BUTTON);
                        expect(dest.bounds().orElseThrow().equals(new Rect(size[0]-28,size[1]-(mode==0?40:28)-rank*24,20,20)));
                        rank++;
                    } else {
                        expect(dest.bounds().isEmpty());
                        expect(dest.kind()==(mode==0?Kind.MOD_MENU:Kind.HIDDEN));
                    }
                }
                expect(rank==expected.size());
            }
        }
        expect(scenarios==768);
        System.out.println("PASS: "+scenarios+" configurations x 4 viewports (384 delegated, 384 standalone eligibility)");
    }

    static void contracts() {
        var access=new AtomicReference<>(State.READY);
        var b=descriptor(B,()->{throw new LinkageError();}, c -> access.get());
        var d=descriptor(D,()->true,c -> State.READY);
        var r=new Registry<>(Map.of(B,"1",D,"1",M,"0",R,"1",L,"2"),List.of(b,d,descriptor(L,()->false,c->State.READY)),Set.of(R));
        expect(r.status(M)==State.UNREGISTERED && r.status(R)==State.INCOMPATIBLE && r.status(L)==State.INCOMPATIBLE);
        expect(new Registry<>(Map.of(B,"1"),List.of(b,b),Set.of()).status(B)==State.INCOMPATIBLE);
        expect(r.resolve(T,"catalog",1,"list",TITLE).state()==State.ABSENT);
        expect(r.resolve(B,"catalog",2,"list",TITLE).state()==State.INCOMPATIBLE);
        expect(r.resolve(B,"catalog",1,"write",TITLE).state()==State.DENIED);
        expect(r.resolve(B,"other",1,"list",TITLE).state()==State.UNKNOWN);
        expect(r.resolve(B,"catalog",1,"list",TITLE).value().orElseThrow().equals(List.of("oak")));
        expect(r.resolve(B,"catalog",1,"list",new Context(Scope.LOCAL,Map.of("empty","1"))).state()==State.EMPTY);
        expect(r.open(home(B),"parent",TITLE).value().orElseThrow().equals("parent/"+B+"/TITLE"));
        var f=new Shortcuts(r,Surface.TITLE,17);
        expect(!f.claim(B,Surface.TITLE,16) && !f.claim(B,Surface.PAUSE,17));
        expect(f.claim(B,Surface.TITLE,17) && f.claim(B,Surface.TITLE,17) && f.claim(D,Surface.TITLE,17));
        var view=f.layout(640,360,TITLE,true,List.of(new Rect(610,315,24,24)));
        expect(view.get(home(B)).bounds().orElseThrow().y()==272 && view.get(home(D)).kind()==Kind.MOD_MENU);
        expect(view.size()==2 && f.claim(B,Surface.TITLE,17));
        var exact=f.layout(640,360,TITLE,true,List.of(new Rect(612,320,20,20)));
        expect(exact.get(home(B)).bounds().orElseThrow().y()==296);
        var small=f.layout(320,40,TITLE,false,List.of());
        expect(small.get(home(B)).kind()==Kind.BUTTON && small.get(home(D)).kind()==Kind.KEYBOARD);
        for(State state:List.of(State.PENDING,State.DENIED)) {
            access.set(state);
            expect(r.open(home(B),"parent",TITLE).state()==state);
            expect(r.resolve(B,"catalog",1,"list",TITLE).state()==state);
            expect(f.layout(640,360,TITLE,false,List.of()).get(home(D)).bounds().orElseThrow().y()==320);
        }
        var late=new Shortcuts(r,Surface.TITLE,18);
        late.layout(640,360,TITLE,false,List.of());
        expect(!late.claim(B,Surface.TITLE,18));
        for(int rights=0;rights<4;rights++) {
            int bits=rights;
            var remote=new Registry<>(Map.of(M,"1",T,"1"),List.of(
                descriptor(T,()->false,c -> (bits&2)>0?State.READY:State.DENIED),
                descriptor(M,()->false,c -> (bits&1)>0?State.READY:State.DENIED)),Set.of());
            var pause=new Shortcuts(remote,Surface.PAUSE,2);
            for(String id:List.of(T,M)) expect(pause.claim(id,Surface.PAUSE,2));
            var map=pause.layout(320,240,new Context(Scope.REMOTE,Map.of()),true,List.of());
            expect(map.values().stream().filter(dest -> dest.kind()==Kind.BUTTON).count()==Integer.bitCount(bits));
            if(bits==2) expect(map.get(home(T)).bounds().orElseThrow().y()==212);
        }
        for(String bad:List.of("bad","bad:../x","A:b","foo:bar//x","foo:a:b","foo:")) {
            try { Key.parse(bad); throw new AssertionError(bad); }
            catch(IllegalArgumentException expected) { checks++; }
        }
    }

    public static void main(String[] args) {
        matrix();
        contracts();
        System.out.println("PASS: "+checks+" checks");
    }
}
