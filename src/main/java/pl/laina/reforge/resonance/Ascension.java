package pl.laina.reforge.resonance;

import java.util.*;
import java.util.function.BiPredicate;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.*;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.bukkit.util.Transformation;

/** Combat state belongs to one player in one world. Only confirmed direct attacks grant energy. */
final class Ascension implements Listener {
    private final Forge f;
    private final Eclipse fx;
    private final BiPredicate<Player,Entity> eligible;
    private final Map<Player,Charge> states=new HashMap<>();
    private static final class Charge {
        final BossBar bar=Bukkit.createBossBar("Rezonans",BarColor.YELLOW,BarStyle.SEGMENTED_10);
        final Map<LivingEntity,Integer> marks=new LinkedHashMap<>();
        final ItemDisplay[] orbit=new ItemDisplay[5];
        Relic orbitType;
        void trim(int n){
            for(int i=n;i<orbit.length;i++)if(orbit[i]!=null){orbit[i].remove();orbit[i]=null;}
        }
        int power,souls,until,combat;
        LivingEntity focus;
    }
    Ascension(Forge forge,BiPredicate<Player,Entity> eligible){
        f=forge;fx=f.eclipse;this.eligible=eligible;
    }
    private static Relic held(Player p){return Relic.read(p.getInventory().getItemInMainHand());}
    private static boolean weapon(Relic r){return r==Relic.OSTRZE||r==Relic.KUSZA||r==Relic.KOSTUR;}
    private static String name(Relic r){
        return r==Relic.OSTRZE?"Śmierć Słońca":r==Relic.KUSZA?"Gniew Niebios":"Koniec Rzeczywistości";
    }
    private boolean show(Player p){return !f.quiet.contains(p.getUniqueId());}
    private boolean active(Player p){return p.isOnline()&&!p.isDead()&&Forge.tester(p)&&p.getGameMode()!=GameMode.SPECTATOR;}
    private void reset(Player p){
        Charge c=states.remove(p);
        if(c!=null){c.bar.removeAll();c.trim(0);}
        fx.interrupt(p);
    }
    void stop(){List.copyOf(states.keySet()).forEach(this::reset);}
    @EventHandler public void quit(PlayerQuitEvent e){reset(e.getPlayer());}
    @EventHandler public void change(PlayerChangedWorldEvent e){reset(e.getPlayer());}
    @EventHandler public void death(PlayerDeathEvent e){reset(e.getEntity());}
    void gain(Player p,int amount){
        if(!active(p))return;
        Charge c=states.computeIfAbsent(p,k->new Charge());
        c.combat=f.tick+65;
        if(c.until>f.tick||c.power==100)return;
        c.power=Math.min(100,c.power+amount);
        if(c.power==100){
            p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.55f,1.35f);
            Forge.hud(p,"✦ 100% • Kucnij i naciśnij F");
        }
    }
    private boolean valid(Player p,LivingEntity m){
        return m!=null&&eligible.test(p,m)&&m.getLocation().distanceSquared(p.getLocation())<1600;
    }
    private List<LivingEntity> around(Player p,Location l,double radius,int limit){
        return l.getNearbyLivingEntities(radius).stream().filter(m->valid(p,m)&&m.hasLineOfSight(l)
            &&m.getLocation().distanceSquared(l)<=radius*radius)
            .sorted(Comparator.comparingDouble(m->m.getLocation().distanceSquared(l))).limit(limit).toList();
    }
    void tick(){
        if(f.tick%4!=0)return;
        for(Player p:List.copyOf(states.keySet())){
            if(!active(p)){reset(p);continue;}
            Charge c=states.get(p);
            c.marks.entrySet().removeIf(e->e.getValue()<f.tick||!valid(p,e.getKey()));
            if(!valid(p,c.focus))c.focus=null;
            Relic r=held(p);
            if(!weapon(r)){c.bar.removeAll();c.trim(0);continue;}
            boolean full=c.power==100;
            c.bar.setColor(r==Relic.OSTRZE?BarColor.YELLOW:r==Relic.KUSZA?BarColor.BLUE:BarColor.PURPLE);
            c.bar.setProgress(c.power/100.);
            String label=name(r)+"  •  "+(full?"✦ SHIFT + F":c.power+"%")+(r==Relic.KOSTUR?"  •  Dusze "+c.souls+"/5":"");
            if(!label.equals(c.bar.getTitle()))c.bar.setTitle(label);
            if(!c.bar.getPlayers().contains(p))c.bar.addPlayer(p);
            if(!show(p)){c.trim(0);continue;}
            for(var m:c.marks.keySet()){
                Location top=m.getLocation().add(0,m.getHeight()+.48,0);
                Fx.ring(top,.29,10,Fx.ICE);
                for(int i=-2;i<=2;i++)Fx.dot(top,.06*Math.sin(i*2),i*.105,0,Fx.UV);
            }
            int n=r==Relic.KOSTUR?c.souls:r==Relic.OSTRZE&&c.combat>f.tick?3:0;
            c.trim(c.orbitType==r?n:0);
            c.orbitType=r;
            for(int i=0;i<n;i++){
                double a=f.tick*.09+Math.TAU*i/n;
                Location l=p.getLocation().add(1.13*Math.cos(a),1+.32*Math.sin(2*a),1.13*Math.sin(a));
                ItemDisplay d=c.orbit[i];
                if(d==null||!d.isValid()){
                    d=c.orbit[i]=fx.mesh(l,r==Relic.KOSTUR?"soul_fire":"black_sun",600,new Quaternionf(),.31,.38);
                    if(d!=null){d.setBillboard(Display.Billboard.CENTER);d.setTeleportDuration(4);}
                }else move(d,l);
            }
        }
    }
    @EventHandler(priority=EventPriority.NORMAL,ignoreCancelled=true)
    public void swap(PlayerSwapHandItemsEvent e){
        Player p=e.getPlayer();
        Relic r=held(p);
        if(!p.isSneaking()||!active(p)||!weapon(r))return;
        e.setCancelled(true);
        Charge c=states.computeIfAbsent(p,k->new Charge());
        if(c.power<100){Forge.hud(p,name(r)+" • "+c.power+"/100 • Trafiaj potwory");return;}
        var aim=f.rift.aim(p,r==Relic.OSTRZE?12:26);
        if(aim==null||!aim.end().getBlock().isPassable())return;
        Location l=aim.end();
        if(r==Relic.KUSZA&&aim.target()==null&&(!valid(p,c.focus)||!p.hasLineOfSight(c.focus))
                &&around(p,l,9,1).isEmpty()){Forge.hud(p,"Wyceluj w potwora");return;}
        c.power=0;c.until=f.tick+(r==Relic.KUSZA?120:50);
        Forge.hud(p,"✦  "+name(r).toUpperCase(Locale.ROOT)+"  ✦");
        l.getWorld().playSound(l,Sound.BLOCK_END_PORTAL_SPAWN,.62f,r==Relic.KUSZA?1.8f:.74f);
        if(r==Relic.OSTRZE)knight(p,l,true);
        else if(r==Relic.KUSZA){
            if(aim.target()!=null)c.focus=aim.target();
            battery(p,c,l);
        }else abyss(p,l);
    }
    private static boolean boss(LivingEntity m){
        return m instanceof Boss||m.getScoreboardTags().contains("rezonans_boss")
            ||m.getScoreboardTags().contains(HollowKingMeleeEvent.CARRIER_TAG);
    }
    void melee(Player p,Entity victim,boolean finisher){
        gain(p,finisher?20:12);
        if(!(victim instanceof LivingEntity m))return;
        if(finisher)knight(p,m.getLocation().add(0,1,0),false);
        fx.run(p,1,1,a->{
            if(!valid(p,m)||m.getHealth()>=.15*m.getAttribute(Attribute.MAX_HEALTH).getValue()
                    ||!f.ready(p,"execution"))return;
            f.cd(p,"execution",80);
            if(show(p))fx.rain(p,m.getLocation(),false);
            fx.run(p,11,1,t->{
                if(!valid(p,m)||!p.hasLineOfSight(m)||m.getHealth()>=.15*m.getAttribute(Attribute.MAX_HEALTH).getValue())return;
                fx.strike(p,m,boss(m)||m.getAttribute(Attribute.MAX_HEALTH).getValue()>=150?18:Math.min(96,m.getHealth()*4+10));
            });
        });
    }
    private void knight(Player p,Location l,boolean ult){
        double s=ult?5.8:2.55;
        Vector forward=flat(p),side=new Vector(forward.getZ(),0,-forward.getX());
        Location back=(ult?l:p.getLocation()).clone().subtract(forward.clone().multiply(ult?1.4:1.75))
                .add(side.clone().multiply(ult?0:1.4)).add(0,s*.83,0);
        Quaternionf face=new Quaternionf().rotateY((float)-Math.toRadians(p.getYaw()));
        int time=ult?32:12;
        var body=show(p)?fx.mesh(back,"sun_knight",time+8,face,s,s):null;
        var blade=show(p)?fx.mesh(back,"sun_blade",time+5,face,s,s):null;
        if(ult&&show(p))fx.sun(p,l.clone().add(0,5,0));
        fx.run(p,0,time+6,a->{
            double t=Math.min(1,a/(double)time),swing=Math.pow(t,3);
            Location center=back.clone().add(forward.clone().multiply(swing*1.6)).add(0,s*(.17*Math.sin(t*Math.PI)-.34*swing),0);
            if(body!=null){
                move(body,center);
                float size=(float)(s*Math.min(1,(a+1)*.23)*Math.min(1,(time+7-a)*.16));
                body.setTransformation(new Transformation(new Vector3f(),new Quaternionf(face).rotateY((float)(.45-swing)),new Vector3f(size),new Quaternionf()));
            }
            if(blade!=null){
                double angle=-1.05+3.45*swing;
                move(blade,center.clone().add(side.clone().multiply(-Math.sin(angle)*s*.73)).add(0,s*(.68*Math.cos(angle)-.3),0).add(forward.clone().multiply(s*.7)));
                Eclipse.pose(blade,new Quaternionf(face).rotateZ((float)angle+3.14159f),s*.55,s*1.65);
            }
            if(a!=time)return;
            if(show(p)){
                fx.cut(p,l,1,ult?16:6,10);
                Fx.ring(l,ult?8:3,64,Fx.GOLD);
                l.getWorld().playSound(l,Sound.ENTITY_GENERIC_EXPLODE,1,.57f);
            }
            for(var m:around(p,l,ult?8:3,ult?12:4))fx.strike(p,m,ult?88:12);
        });
    }
    private static Vector flat(Player p){Location l=p.getLocation();l.setPitch(0);return l.getDirection();}
    private static void move(ItemDisplay d,Location l){
        if(d==null||!d.isValid()||!l.isChunkLoaded())return;
        Location copy=l.clone();copy.setYaw(0);copy.setPitch(0);d.teleport(copy);
    }
    void fissure(Player p,Location eye,Vector dir){
        Set<UUID> hit=new HashSet<>();
        for(int i=1;i<=8;i++){
            Location pt=eye.clone().add(dir.clone().multiply(2.2*i));
            if(!pt.isChunkLoaded()||!p.hasLineOfSight(pt))break;
            var floor=pt.getWorld().rayTraceBlocks(pt,new Vector(0,-1,0),4,FluidCollisionMode.NEVER,true);
            if(floor==null)continue;
            Location base=floor.getHitPosition().toLocation(pt.getWorld()).add(0,.15,0);
            int k=i;
            fx.run(p,10+i*2,1,a->{
                if(!base.isChunkLoaded())return;
                if(show(p)){
                    Fx.ring(base,.98,15,Fx.GOLD);
                    base.getWorld().playSound(base,Sound.ENTITY_BLAZE_SHOOT,.36f,.7f+.085f*k);
                    var flame=fx.mesh(base.clone().add(0,1.7,0),"sun_pillar",11,new Quaternionf(),2.5,3.8);
                    if(flame!=null)flame.setBillboard(Display.Billboard.VERTICAL);
                    base.getWorld().spawnParticle(Particle.FLAME,base,14,.32,.5,.32,.09);
                }
                for(var m:around(p,base,2,5))if(hit.add(m.getUniqueId())&&fx.strike(p,m,9))gain(p,3);
            });
        }
    }
    private void mark(Charge c,LivingEntity m){
        if(c.marks.size()>=8&&!c.marks.containsKey(m))c.marks.remove(c.marks.keySet().iterator().next());
        c.marks.put(m,f.tick+160);
    }
    void arrow(Player p,LivingEntity m,boolean big){
        gain(p,20);
        Charge c=states.get(p);
        if(c==null)return;
        c.focus=m;mark(c,m);
        if(!big)return;
        Location source=m.getEyeLocation();
        var volley=List.copyOf(c.marks.keySet());
        c.marks.clear();
        fx.run(p,26,1,a->{
            var damaged=new HashSet<LivingEntity>();
            for(var target:volley){
                if(!valid(p,target)||!p.hasLineOfSight(target))continue;
                Location l=target.getEyeLocation();
                if(show(p)){arc(source,l);fx.lightning(p,target.getLocation(),4);}
                source.getWorld().playSound(l,Sound.ITEM_TRIDENT_THUNDER,.48f,1.55f);
                if(damaged.add(target))fx.strike(p,target,17);
                for(var other:around(p,l,3,4))if(!volley.contains(other)&&damaged.add(other))fx.strike(p,other,9);
            }
        });
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void killed(EntityDeathEvent e){
        LivingEntity m=e.getEntity();
        for(var entry:states.entrySet()){
            Player p=entry.getKey();
            Charge c=entry.getValue();
            if(c.marks.remove(m)!=null&&active(p)&&p.getWorld()==m.getWorld()){
                around(p,m.getEyeLocation(),7,6).stream().filter(n->n!=m&&!c.marks.containsKey(n)).limit(2).forEach(n->mark(c,n));
            }
        }
        Player p=m.getKiller();
        if(p==null||!active(p)||held(p)!=Relic.KOSTUR||!(m instanceof Enemy)||m.hasMetadata("NPC")||m.getScoreboardTags().contains("NPC"))return;
        Charge c=states.computeIfAbsent(p,k->new Charge());
        c.souls=Math.min(5,c.souls+1);
        if(show(p))arc(m.getEyeLocation(),p.getEyeLocation());
    }
    private void arc(Location from,Location to){
        Vector v=to.toVector().subtract(from.toVector());
        int n=(int)Math.clamp(v.length()*3,6,46);
        for(int i=1;i<=n;i++){
            double t=i/(double)n;
            Fx.dot(from,t*v.getX()+.09*Math.sin(i*7),t*v.getY()+.14*Math.sin(i*2),t*v.getZ(),i%3==0?Fx.UV:Fx.ICE);
        }
    }
    private void battery(Player p,Charge c,Location l){
        ItemDisplay[] bows=new ItemDisplay[6];
        if(show(p)){
            fx.storm(p,l);
            for(int i=0;i<6;i++)bows[i]=fx.mesh(p.getLocation().add(0,3,0),"kotwica",120,new Quaternionf(),1,1);
        }
        fx.run(p,0,120,a->{
            if(a%2!=0||!active(p))return;
            if(!valid(p,c.focus)||!p.hasLineOfSight(c.focus)){
                c.focus=null;
                if(a%10==0&&l.isChunkLoaded())c.focus=around(p,l,10,10).stream().filter(p::hasLineOfSight).findFirst().orElse(null);
            }
            LivingEntity target=c.focus;
            Location end=target==null?l:target.getEyeLocation();
            for(int i=0;i<6;i++){
                double angle=i*Math.TAU/6+a*.044;
                Location start=p.getLocation().add(2.42*Math.cos(angle),3+.45*Math.sin(2*angle),2.42*Math.sin(angle));
                if(bows[i]!=null){
                    move(bows[i],start);
                    Vector aim=end.toVector().subtract(start.toVector());
                    if(aim.lengthSquared()>.01)Eclipse.pose(bows[i],new Quaternionf().rotationTo(new Vector3f(0,1,0),
                            new Vector3f((float)aim.getX(),(float)aim.getY(),(float)aim.getZ()).normalize()),1,1);
                }
                if(target!=null&&a%12==6&&i==(a/12)%6){
                    if(!unblocked(start,end))start=p.getEyeLocation();
                    if(show(p)){
                        arc(start,end);fx.lightning(p,target.getLocation(),5);
                        start.getWorld().playSound(start,Sound.ITEM_CROSSBOW_SHOOT,.82f,1.42f);
                    }
                    fx.strike(p,target,14);
                }
            }
        });
    }
    void souls(Player p,Location l){
        Charge c=states.get(p);
        if(c==null||c.souls==0)return;
        var victims=around(p,l,7,5).stream().filter(p::hasLineOfSight).toList();
        if(victims.isEmpty())return;
        int n=c.souls;c.souls=0;
        for(int i=0;i<n;i++){
            var target=victims.get(i%victims.size());
            double angle=i*Math.TAU/n;
            Location start=p.getEyeLocation().add(Math.cos(angle),.65,Math.sin(angle));
            fx.run(p,1+i*3+9*(i/victims.size()),1,t->{
                var spirit=show(p)?fx.mesh(start,"soul_fire",13,new Quaternionf(),.68,.94):null;
                if(spirit!=null)spirit.setBillboard(Display.Billboard.CENTER);
                fx.run(p,0,13,k->{
                    if(!valid(p,target)||!p.hasLineOfSight(target))return;
                    double u=k/12.;
                    Location pos=start.clone().add(target.getEyeLocation().subtract(start).toVector().multiply(u)).add(0,2*Math.sin(Math.PI*u),0);
                    move(spirit,pos);
                    if(show(p))Fx.dot(pos,0,0,0,Fx.UV);
                    if(k==12)fx.strike(p,target,11);
                });
            });
        }
    }
    void debris(Player p,Location l,int life,double radius){
        if(!show(p))return;
        for(int i=0;i<6;i++){
            var shard=fx.mesh(l,"rift_shard",life,new Quaternionf(),.6,.6);
            if(shard==null)return;
            double offset=Math.TAU*i/6;
            fx.run(p,0,life,t->{
                if(t%2!=0)return;
                double a=offset+t*.17,r=radius*(1.-t/(double)life);
                move(shard,l.clone().add(r*Math.cos(a),.62*Math.sin(2*a)+.35,r*Math.sin(a)));
                shard.setTransformation(new Transformation(new Vector3f(),new Quaternionf().rotateY((float)a).rotateZ((float)a),
                        new Vector3f(.82f),new Quaternionf()));
            });
        }
    }
    private static boolean unblocked(Location a,Location b){
        Vector v=b.toVector().subtract(a.toVector());
        return v.lengthSquared()<.01||a.getWorld().rayTraceBlocks(a,v,v.length(),FluidCollisionMode.NEVER,true)==null;
    }
    void absorb(Player p,Location l,double radius){
        for(Entity e:l.getWorld().getNearbyEntities(l,radius,radius,radius)){
            if(e instanceof AbstractArrow arrow&&!arrow.isInBlock()&&arrow.getShooter() instanceof LivingEntity shooter
                    &&valid(p,shooter)&&arrow.getLocation().distanceSquared(l)<=radius*radius&&unblocked(l,arrow.getLocation())){
                if(show(p))arc(arrow.getLocation(),l);
                arrow.remove();
            }
        }
    }
    private boolean movable(LivingEntity m){
        return !boss(m)&&!m.isInsideVehicle()&&m.getPassengers().isEmpty();
    }
    void gravity(LivingEntity m,Location l,int age){
        if(!movable(m))return;
        Vector v=l.toVector().subtract(m.getLocation().toVector()).setY(0);
        if(v.lengthSquared()>.25)v.normalize().multiply(.38);else v.zero();
        m.setVelocity(v.setY(age>=37?-1.35:age>=25?.39:Math.clamp(m.getVelocity().getY(),-.35,.05)));
    }
    private void abyss(Player p,Location l){
        Location sky=l.clone().add(0,5,0);
        debris(p,l,48,6);
        if(show(p)){
            fx.portal(p,sky,10,48,true);
            var core=fx.riftMesh(p,l,false);
            var disc=fx.riftMesh(p,l,true);
            fx.run(p,0,44,t->fx.spiral(p,core,disc,l,t,true));
        }
        fx.run(p,0,49,a->{
            if(!l.isChunkLoaded()||a%2!=0)return;
            var mobs=around(p,l,9,12);
            absorb(p,l,8);
            if(a==48){
                fx.collapse(p,l,true);
                for(var m:mobs)fx.strike(p,m,76);
                return;
            }
            if(a%4==0){
                for(var m:mobs)if(movable(m)){
                    Vector v=l.toVector().subtract(m.getLocation().toVector());
                    if(v.lengthSquared()>.1)v.normalize().multiply(.78);
                    m.setVelocity(v.setY(a>=40?-1.6:a>=28?.47:Math.clamp(v.getY(),-.4,.26)));
                }
                if(show(p))Fx.ring(l,8-a*.15,48,Fx.UV);
            }
            if(a%6==0&&a<30&&!mobs.isEmpty()){
                LivingEntity m=mobs.get(a/6%mobs.size());
                Location end=m.getEyeLocation();
                var spear=show(p)?fx.mesh(sky,"ion_lance",8,new Quaternionf(),.62,3):null;
                fx.run(p,0,8,k->{
                    move(spear,sky.clone().add(end.clone().subtract(sky).toVector().multiply(k/7.)));
                    if(k==7&&valid(p,m)&&m.hasLineOfSight(l)&&m.getLocation().distanceSquared(l)<81)fx.strike(p,m,13);
                });
            }
        });
    }
}
