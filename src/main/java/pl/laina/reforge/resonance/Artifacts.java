package pl.laina.reforge.resonance;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import pl.laina.reforge.resonance.Tempering.Weapon;

/** Secondary attacks use Eclipse.strike, never the input path that spawned them. */
final class Artifacts {
    private final Forge f;
    private final Eclipse fx;
    private record Stack(UUID target,String serial,int hits,int until){}
    private final Map<UUID,Stack> spears=new HashMap<>();
    private final Map<UUID,String> scopes=new HashMap<>();
    private final Map<UUID,Integer> steady=new HashMap<>();
    Artifacts(Forge forge){f=forge;fx=f.eclipse;}
    static ItemStack heart(){
        var item=new ItemStack(Material.ECHO_SHARD);
        item.editMeta(m->{
            m.setMaxStackSize(1);
            m.setItemModel(Relic.model("serce_odlewnika"));
            m.displayName(Relic.line("❖ Serce Odlewnika",0xffbb59));
            m.lore(List.of(Relic.line("Druga ręka • broń IV lub wyższa",0x91ffff),
                Relic.line("Zaćmienie • echo trzech cięć",0xffc867),
                Relic.line("Trzy trafienia w jeden cel • wyładowanie",0x72d9ff),
                Relic.line("Wir zwraca do 5 wrogich strzał",0xbf8aff)));
            m.getPersistentDataContainer().set(Relic.key("foundry_heart"),PersistentDataType.BYTE,(byte)1);
        });
        return item;
    }
    static ItemStack heartIcon(){
        var item=heart();
        item.editMeta(m->m.displayName(Relic.line("Kup Serce Odlewnika • 512 odłamków",0xffc45a)));
        return item;
    }
    static boolean equipped(Player p,Weapon w){
        var item=p.getInventory().getItemInOffHand();
        return w!=null&&w.level()>=4&&item.getType()==Material.ECHO_SHARD&&item.getAmount()==1
            &&item.getPersistentDataContainer().has(Relic.key("foundry_heart"),PersistentDataType.BYTE);
    }
    private boolean show(Player p){return !f.quiet.contains(p.getUniqueId());}
    private boolean valid(Player p,LivingEntity m){return f.ascension.valid(p,m)&&p.hasLineOfSight(m);}
    private List<LivingEntity> around(Player p,Location l,double radius){
        return f.ascension.around(p,l,radius,6);
    }
    void endRound(Player p){
        UUID id=p.getUniqueId();
        spears.remove(id);scopes.remove(id);steady.remove(id);cuts.remove(id);
    }
    void tick(){
        if(f.tick%20==0){
            cuts.values().removeIf(s->f.tick-s.tick>140);
            spears.values().removeIf(s->s.until<f.tick);
            scopes.keySet().removeIf(id->Bukkit.getPlayer(id)==null);
            steady.keySet().retainAll(scopes.keySet());
        }
        for(Player p:Bukkit.getOnlinePlayers()){
            UUID id=p.getUniqueId();
            var main=p.getInventory().getItemInMainHand();
            if(!p.isSneaking()||main.getType()!=Material.CROSSBOW||p.isDead()||!Forge.tester(p)){
                steady.remove(id);scopes.remove(id);continue;
            }
            var w=Tempering.hand(p);
            if(w==null||!w.hunter()||!(main.getItemMeta() instanceof CrossbowMeta bow)||!bow.hasChargedProjectiles()){
                steady.remove(id);scopes.remove(id);continue;
            }
            if(!w.id().equals(scopes.put(id,w.id())))steady.put(id,f.tick);
            int age=f.tick-steady.get(id);
            if(age==20){Forge.hud(p,"✦ PRZEBICIE • STRZEL");p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,1.9f);}
            if(age%3==0&&show(p)){
                var eye=p.getEyeLocation();
                var dir=eye.getDirection();
                var side=new Vector(dir.getZ(),0,-dir.getX());
                if(side.lengthSquared()<.001)side=new Vector(1,0,0);
                side.normalize();
                var up=dir.clone().crossProduct(side);
                for(int i=0;i<16;i++){
                    double a=i*Math.TAU/16,r=.095+Math.max(0,20-age)*.014;
                    var pt=eye.clone().add(dir.clone().multiply(2)).add(side.clone().multiply(Math.cos(a)*r)).add(up.clone().multiply(Math.sin(a)*r));
                    Fx.dot(pt,0,0,0,age>=20?Fx.GOLD:Fx.ICE);
                }
            }
        }
    }
    boolean snipe(Player p,Weapon w){
        UUID id=p.getUniqueId();
        boolean ready=w.hunter()&&p.isSneaking()&&w.id().equals(scopes.remove(id))&&f.tick-steady.getOrDefault(id,f.tick)>=20;
        steady.remove(id);
        return ready;
    }
    double offer(Player p,Weapon w){
        if(w==null||!w.has(Rune.OFFERING)||p.getHealth()<=2||f.debt.protectedNow(p))return 1;
        p.setHealth(p.getHealth()-2);
        if(show(p))Fx.ring(p.getLocation().add(0,1,0),.7,18,Fx.GOLD);
        return 1.25;
    }
    void echo(Player p,Weapon w,Location l,List<LivingEntity> targets,double base){
        if(w==null||!w.has(Rune.ECHO)||targets.isEmpty()||ThreadLocalRandom.current().nextInt(5)!=0)return;
        Forge.hud(p,"✧ ECHO");
        fx.run(p,13,1,t->{
            if(show(p))Fx.ring(l,.65,9,Eclipse.MIST);
            for(var m:targets)if(valid(p,m)&&m.getLocation().distanceSquared(l)<49)fx.secondary(p,w,m,base*.5);
        });
    }
    private record Swing(String id,int tick,double first,double second){}
    private final Map<UUID,Swing> cuts=new HashMap<>();
    void slash(Player p,LivingEntity m,Weapon w,boolean finish,double damage){
        if(w.hunter()&&!finish)f.ascension.cleave(p,m.getEyeLocation(),null);
        UUID id=p.getUniqueId();
        var last=cuts.remove(id);
        if(!equipped(p,w))return;
        if(!finish){
            cuts.put(id,new Swing(w.id(),f.tick,last!=null&&last.id.equals(w.id())?last.second:0,damage));return;
        }
        if(last==null||!last.id.equals(w.id())||last.first<=0)return;
        for(int i=0;i<3;i++){
            int side=i==1?-1:1;
            double copy=i==0?last.first:i==1?last.second:damage;
            fx.run(p,23+i*11,1,t->{
                if(!valid(p,m)||m.getLocation().distanceSquared(p.getLocation())>144)return;
                var l=m.getEyeLocation();
                if(show(p)){
                    fx.cut(p,l,side,1.85);
                    p.getWorld().playSound(l,Sound.ENTITY_PLAYER_ATTACK_SWEEP,.8f,1.35f);
                }
                fx.secondary(p,w,m,Math.min(6,copy*.4));
            });
        }
    }
    void kill(Player p,LivingEntity m){
        var w=Tempering.hand(p);
        if(w==null||!(m instanceof Enemy)||m.hasMetadata("NPC")||m.getScoreboardTags().contains("NPC"))return;
        if(w.has(Rune.ETERNITY)){
            var times=f.timers.get(p.getUniqueId());
            if(times!=null)for(String key:List.of("flare","rift","lance","wall","execution","stormRain","ray"))
                times.computeIfPresent(key,(k,v)->Math.max(f.tick,v-20));
        }
        if(!w.reaper()||w.type()!=Relic.OSTRZE||!f.ready(p,"reap"))return;
        f.cd(p,"reap",10);
        Location at=m.getEyeLocation();
        fx.run(p,2,1,t->{
            if(show(p)){fx.collapse(p,at,true);fx.cut(p,at,-1,2.7);}
            for(var enemy:around(p,at,4))fx.secondary(p,w,enemy,16);
        });
    }
    void bolt(Player p,LivingEntity m,Weapon w,boolean big,boolean heart,boolean sniper,double amount){
        Location hit=m.getEyeLocation();
        if(sniper&&!big&&show(p))fx.lightning(p,hit,3);
        if(big)echo(p,w,hit,List.of(m),amount);
        if(big&&w.reaper()&&f.ready(p,"stormRain")){
            f.cd(p,"stormRain",40);
            for(int i=0;i<3;i++)fx.run(p,23+i*12,1,t->{
                if(show(p))fx.lightning(p,hit,3.5);
                for(var enemy:around(p,hit,6)){
                    if(show(p))fx.arc(hit,enemy.getEyeLocation());
                    fx.secondary(p,w,enemy,5);
                }
            });
        }
        if(!heart)return;
        UUID id=p.getUniqueId();
        var last=spears.get(id);
        int n=last!=null&&last.until>=f.tick&&last.target.equals(m.getUniqueId())&&last.serial.equals(w.id())?last.hits+1:1;
        if(n==3)spears.remove(id);else spears.put(id,new Stack(m.getUniqueId(),w.id(),n,f.tick+120));
        if(show(p))p.getWorld().playSound(hit,Sound.BLOCK_AMETHYST_BLOCK_CHIME,.32f,.6f+.35f*n);
        if(show(p))fx.run(p,0,12,t->{
            if(t%2!=0||!valid(p,m))return;
            double radius=n==3?.55*(12-t)/12.:.4;
            for(int i=0;i<n;i++){
                double angle=i*Math.TAU/3+t*.09;
                Fx.dot(m.getEyeLocation(),Math.cos(angle)*radius,.36,Math.sin(angle)*radius,Eclipse.STEEL);
            }
        });
        if(n==3)fx.run(p,12,1,t->{
            if(!valid(p,m))return;
            if(show(p))fx.lightning(p,m.getLocation(),2.4);
            fx.secondary(p,w,m,12);
        });
    }
    void ray(Player p,Weapon w){
        if(!w.hunter()||!f.ready(p,"ray"))return;
        f.cd(p,"ray",80);
        p.getWorld().playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.36f,.81f);
        fx.run(p,1,34,new java.util.function.IntConsumer(){
            boolean ended;
            public void accept(int t){
                if(ended||t%2!=0)return;
                var current=Tempering.hand(p);
                if(current==null||!w.id().equals(current.id())||!w.rank().equals(current.rank())||p.getGameMode()==GameMode.SPECTATOR){ended=true;return;}
                var aim=f.rift.aim(p,28);
                if(aim==null)return;
                if(show(p)){
                    if(t>0)fx.beam(p,aim.end());
                }
                if(t%10==0&&t>0&&aim.target()!=null)fx.secondary(p,w,aim.target(),6);
            }
        });
    }
    void detonate(Player p,Weapon w,Location l,int stored){
        if(stored>0&&equipped(p,w)){
            var targets=around(p,l,12);
            if(!targets.isEmpty())for(int i=0;i<stored;i++){
                var m=targets.get(i%targets.size());
                int delay=4+i*3;
                fx.run(p,delay,1,t->{
                    if(!valid(p,m))return;
                    fx.run(p,0,9,k->{
                        if(!valid(p,m)||!m.hasLineOfSight(l))return;
                        var at=l.clone().add(m.getEyeLocation().subtract(l).toVector().multiply(k/8.)).add(0,Math.sin(k*Math.PI/8)*2,0);
                        if(show(p))Fx.dot(at,0,0,0,Eclipse.MIST);
                        if(k==8)fx.secondary(p,w,m,10);
                    });
                });
            }
        }
        if(!w.reaper())return;
        var axis=new Vector(1,0,0).rotateAroundY(-Math.toRadians(p.getYaw()));
        var cores=new ArrayList<Location>();
        for(int side:new int[]{-1,1}){
            var at=l.clone().add(axis.clone().multiply(2.6*side));
            if(!at.isChunkLoaded()||!at.getBlock().isPassable()||!Ascension.unblocked(l,at))continue;
            cores.add(at);
            if(show(p))fx.run(p,0,31,t->fx.spiral(p,at,t,31,4,true,w.level()));
        }
        fx.run(p,0,32,t->{
            if(t%3!=1)return;
            var hit=new HashSet<UUID>();
            if(show(p)&&cores.size()==2&&t%6==1)fx.trace(cores.getFirst(),cores.getLast(),Eclipse.MIST);
            for(var at:cores){
                if(t==31)fx.collapse(p,at,true);
                for(var m:around(p,at,4))if(hit.add(m.getUniqueId())){
                    if(t==31)fx.secondary(p,w,m,24);else f.ascension.gravity(m,at,t);
                }
            }
        });
    }
}
