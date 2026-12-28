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

/** Combat state belongs to one player in one world. Only confirmed direct attacks grant energy. */
final class Ascension implements Listener {
    private final Forge f;
    private final Eclipse fx;
    private final BiPredicate<Player,Entity> eligible;
    private final Map<Player,Charge> states=new HashMap<>();
    private static final class Charge {
        final BossBar bar=Bukkit.createBossBar("Rezonans",BarColor.YELLOW,BarStyle.SEGMENTED_10);
        final Map<LivingEntity,Integer> marks=new LinkedHashMap<>();
        int power,souls,until,flames;
        String blade;
        LivingEntity focus;
        final Set<LivingEntity> spreading=new HashSet<>();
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
    void reset(Player p){
        Charge c=states.remove(p);
        if(c!=null){c.bar.removeAll();}
        cool(p.getInventory().getItemInMainHand());
        fx.interrupt(p);
    }
    void stop(){List.copyOf(states.keySet()).forEach(this::reset);}
    @EventHandler public void quit(PlayerQuitEvent e){reset(e.getPlayer());}
    @EventHandler public void change(PlayerChangedWorldEvent e){reset(e.getPlayer());}
    @EventHandler public void death(PlayerDeathEvent e){reset(e.getEntity());}
    private Curse pact(Player p,Tempering.Weapon w){
        return w==null||f.duel.joined(p)?Curse.NONE:w.curse();
    }
    void gain(Player p,int amount){
        if(!active(p))return;
        Charge c=states.computeIfAbsent(p,k->new Charge());
        var hand=Tempering.hand(p);
        int limit=hand!=null&&hand.has(Rune.OVERLOAD)?150:100;
        if(c.until>f.tick||c.power>=limit)return;
        int old=c.power;
        c.power=Math.min(limit,c.power+amount);
        int required=pact(p,hand).threshold();
        if(old<required&&c.power>=required||c.power==150){
            p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.55f,1.35f);
            Forge.hud(p,"✦ "+c.power+"% • Kucnij i naciśnij F");
        }
    }
    boolean valid(Player p,LivingEntity m){
        return m!=null&&eligible.test(p,m)&&m.getLocation().distanceSquared(p.getLocation())<1600;
    }
    List<LivingEntity> around(Player p,Location l,double radius,int limit){
        return l.getNearbyLivingEntities(radius).stream().filter(m->valid(p,m)&&m.hasLineOfSight(l)
            &&m.getLocation().distanceSquared(l)<=radius*radius)
            .sorted(Comparator.comparingDouble(m->m.getLocation().distanceSquared(l))).limit(limit).toList();
    }
    static void cool(org.bukkit.inventory.ItemStack item){
        if(item==null||!item.hasItemMeta())return;
        var model=item.getItemMeta().getItemModel();
        if(model==null||!model.getKey().endsWith("_full"))return;
        var w=Tempering.read(item);
        if(w!=null)item.editMeta(meta->meta.setItemModel(w.model(w.base(),false)));
    }
    @EventHandler public void switchSlot(PlayerItemHeldEvent e){
        if(e.getPreviousSlot()>=0)cool(e.getPlayer().getInventory().getItem(e.getPreviousSlot()));
        cool(e.getPlayer().getInventory().getItem(e.getNewSlot()));
    }
    @EventHandler public void drop(PlayerDropItemEvent e){
        var stack=e.getItemDrop().getItemStack();
        if(Tempering.read(stack)!=null){cool(stack);e.getItemDrop().setItemStack(stack);}
    }
    @EventHandler public void inventory(org.bukkit.event.inventory.InventoryClickEvent e){
        if(e.getWhoClicked() instanceof Player p&&states.containsKey(p))cool(p.getInventory().getItemInMainHand());
    }
    @EventHandler public void swapModels(PlayerSwapHandItemsEvent e){
        cool(e.getMainHandItem());cool(e.getOffHandItem());
    }
    @EventHandler public void join(PlayerJoinEvent e){
        for(var item:e.getPlayer().getInventory().getContents())cool(item);
    }
    private void awaken(Player p,Tempering.Weapon w){
        var stack=p.getInventory().getItemInMainHand();
        var key=w.model(w.base(),true);
        if(!key.equals(stack.getItemMeta().getItemModel()))stack.editMeta(m->m.setItemModel(key));
        Curse curse=pact(p,w);
        if(curse!=Curse.NONE&&show(p)&&!p.isInvisible()&&f.tick%60==0)
            fx.emblem(p,p.getLocation().add(0,.12,0),curse.model,24,1.4,true);
        if(w.mastery()>=90&&show(p)&&f.tick%12==0)
            Fx.ring(p.getEyeLocation().add(0,.52,0),.36,9,w.hunter()?Fx.GOLD:Fx.UV);
        if(w.type()==Relic.KUSZA&&show(p)&&f.tick%8==0){
            Location eye=p.getEyeLocation();
            Vector side=new Vector(Math.cos(Math.toRadians(eye.getYaw())),0,Math.sin(Math.toRadians(eye.getYaw()))).multiply(.34);
            Location center=eye.clone().add(eye.getDirection().multiply(.97)).subtract(0,.29,0);
            fx.arc(center.clone().subtract(side),center.clone().add(side));
        }
    }
    void tick(){
        if(f.tick%4!=0)return;
        for(Player p:List.copyOf(states.keySet())){
            if(!active(p)){reset(p);continue;}
            Charge c=states.get(p);
            c.marks.entrySet().removeIf(e->e.getValue()<f.tick||!valid(p,e.getKey()));
            c.spreading.retainAll(c.marks.keySet());
            if(!valid(p,c.focus))c.focus=null;
            Relic r=held(p);
            if(!weapon(r)){c.bar.removeAll();continue;}
            int level=Tempering.level(p);
            if(level<5)c.bar.removeAll();
            var item=Tempering.hand(p);
            if(item==null||!item.has(Rune.OVERLOAD))c.power=Math.min(c.power,100);
            Curse curse=pact(p,item);
            boolean full=c.power>=curse.threshold();
            if(full&&level>=5)awaken(p,item);
            else cool(p.getInventory().getItemInMainHand());
            c.bar.setColor(r==Relic.OSTRZE?BarColor.YELLOW:r==Relic.KUSZA?BarColor.BLUE:BarColor.PURPLE);
            c.bar.setProgress(Math.min(1,c.power/100.));
            String label=name(r)+"  •  "+(full?c.power+"% ✦ SHIFT + F":c.power+"%")+(r==Relic.KOSTUR?"  •  Dusze "+c.souls+"/5":"");
            if(curse!=Curse.NONE)label+=" • "+curse.name;
            if(c.until>f.tick)label+=" • "+((c.until-f.tick+19)/20)+" s";
            if(!label.equals(c.bar.getTitle()))c.bar.setTitle(label);
            if(level>=5&&!c.bar.getPlayers().contains(p))c.bar.addPlayer(p);
            if(!show(p)||r!=Relic.KUSZA||f.tick%8!=0)continue;
            for(var m:c.marks.keySet()){
                Location top=m.getLocation().add(0,m.getHeight()+.28,0);
                Fx.dot(top,0,0,0,Eclipse.STEEL);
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
        var weapon=Tempering.hand(p);
        if(weapon==null||weapon.level()<5){Forge.hud(p,"Moc specjalna • poziom V • /rezonans ulepsz");return;}
        Curse curse=pact(p,weapon);
        if(c.power<curse.threshold()){Forge.hud(p,name(r)+" • "+c.power+"/"+curse.threshold()+" • Trafiaj potwory");return;}
        var aim=f.rift.aim(p,r==Relic.OSTRZE?12:26);
        if(aim==null||!aim.end().getBlock().isPassable())return;
        Location l=aim.end();
        if(r==Relic.KUSZA&&aim.target()==null&&(!valid(p,c.focus)||!p.hasLineOfSight(c.focus))
                &&around(p,l,9,1).isEmpty()){Forge.hud(p,"Wyceluj w potwora");return;}
        double multiplier=weapon.has(Rune.OVERLOAD)?Rune.scale(c.power):1;
        var plan=curse.plan(multiplier,p.getHealth(),f.debt.protectedNow(p));
        if(!plan.allowed()){
            Forge.hud(p,"Krwawy Pakt • wymagane ponad 4 HP i brak ochrony Długu");
            return;
        }
        if(plan.hp()>0)p.setHealth(p.getHealth()-plan.hp());
        cool(p.getInventory().getItemInMainHand());
        c.power=0;c.until=f.tick+curse.lockout(r==Relic.KUSZA?120:50);
        Forge.hud(p,"✦  "+name(r).toUpperCase(Locale.ROOT)+"  ✦");
        var cast=new Cast(weapon,plan.scale());
        if(curse!=Curse.NONE&&show(p)){
            fx.emblem(p,p.getLocation().add(0,.15,0),curse.model,19,2.1,true);
            p.playSound(p.getLocation(),Sound.BLOCK_RESPAWN_ANCHOR_CHARGE,.45f,curse==Curse.BLOOD?.65f:1.75f);
        }
        if(show(p))p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.64f,
                r==Relic.OSTRZE?.77f:r==Relic.KUSZA?1.64f:1.13f);
        if(show(p)&&weapon.mastery()>=60){
            p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.45f,1.5f);
            p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.35f,2f);
        }
        if(r==Relic.OSTRZE)cleave(p,l,cast);
        else if(r==Relic.KUSZA){
            if(aim.target()!=null)c.focus=aim.target();
            battery(p,c,l,cast);
        }else abyss(p,l,cast);
    }
    static boolean protectedMob(LivingEntity m){
        return !(m instanceof Player)&&(boss(m)||m.getAttribute(Attribute.MAX_HEALTH).getValue()>=200);
    }
    static boolean boss(LivingEntity m){
        return m instanceof Boss||m instanceof Warden||m instanceof ElderGuardian||m instanceof Illusioner||m.getScoreboardTags().contains("rezonans_boss")
            ||m.getScoreboardTags().contains("rezonans_rajd")||m.getScoreboardTags().contains("rezonans_wydarzenie")
            ||m.getScoreboardTags().contains(HollowKingMeleeEvent.CARRIER_TAG);
    }
    void melee(Player p,Entity victim,boolean finisher){

        if(!(victim instanceof LivingEntity m))return;
        Charge state=states.get(p);
        var weapon=Tempering.hand(p);
        if(state!=null&&state.flames>f.tick&&weapon!=null&&weapon.id().equals(state.blade)){
            Location edge=p.getEyeLocation();
            Vector forward=edge.getDirection();
            fx.run(p,1,1,a->{
                Location tip=edge.clone().add(forward.clone().multiply(2.6));
                if(show(p)){fx.cut(p,tip,1,1.55);Motion.sparks(tip,forward,5,true);}
                for(var nearby:around(p,tip,2,4)){
                    if(nearby==m||!p.hasLineOfSight(nearby))continue;
                    if(fx.secondary(p,weapon,nearby,5))nearby.setFireTicks(Math.max(nearby.getFireTicks(),30));
                }
                if(valid(p,m))m.setFireTicks(Math.max(m.getFireTicks(),30));
            });
        }
        if(finisher)cleave(p,m.getLocation().add(0,1,0),null);
        fx.run(p,1,1,a->{
            if(!valid(p,m)||m instanceof Player||protectedMob(m)||m.getHealth()>=.15*m.getAttribute(Attribute.MAX_HEALTH).getValue()
                    ||!f.ready(p,"execution"))return;
            f.cd(p,"execution",80);
            if(show(p))fx.cut(p,m.getEyeLocation(),-1,1.35);
            fx.run(p,11,1,t->{
                if(!valid(p,m)||protectedMob(m)||!p.hasLineOfSight(m)||m.getHealth()>=.15*m.getAttribute(Attribute.MAX_HEALTH).getValue())return;
                fx.secondary(p,weapon,m,m.getAttribute(Attribute.MAX_HEALTH).getValue()>=150?18:Math.min(96,m.getHealth()*4+10));
            });
        });
    }
    private final class Cast {
        final Tempering.Weapon weapon;
        final Map<UUID,Double> spent=new HashMap<>();
        final Set<UUID> distinct=new HashSet<>();
        final double multiplier;
        Cast(Tempering.Weapon weapon,double multiplier){this.weapon=weapon;this.multiplier=multiplier;}
        boolean wide(){return weapon.rank().path()==WeaponRank.Path.REAPER;}
        void hit(Player p,LivingEntity target,double damage){
            boolean raid=protectedMob(target);
            boolean duel=target instanceof Player;
            double factor=duel?1:weapon.rank().ultimate(multiplier,boss(target),raid||target.getScoreboardTags().contains("rezonans_elita"));
            double cap=Balance.allowance(duel,raid,target.getAttribute(Attribute.MAX_HEALTH).getValue(),factor);
            UUID id=target.getUniqueId();
            double used=spent.getOrDefault(id,0.);
            // Spread the allowance across the attack so a volley still needs line of sight.
            double total=switch(weapon.type()){
                case KUSZA -> 80;
                case KOSTUR -> 60;
                default -> 56;
            };
            double amount=Math.min(cap-used,damage*Math.min(factor,cap/total));
            if(amount<=0||!fx.abilityDamage(p,target,amount))return;
            spent.put(id,used+amount);
            f.progress.finale(p,weapon,target,distinct);
        }
    }
    void cleave(Player p,Location l,Cast cast){
        boolean ult=cast!=null;
        var source=ult?cast.weapon:Tempering.hand(p);
        int delay=ult?32:12;
        double radius=ult?(cast.wide()?10:8):3;
        if(ult&&show(p)){
            fx.emblem(p,l.clone().add(0,1.95,0),"black_sun",delay,1.82,false);
            Motion.rim(l,radius,Eclipse.ASH);
        }
        fx.run(p,delay,1,t->{
            if(!l.isChunkLoaded())return;
            if(show(p)){
                fx.cut(p,l,-1,ult?5.5:2.5);
                if(ult)fx.finishCue(p,l,cast.weapon);
                l.getWorld().playSound(l,Sound.ENTITY_PLAYER_ATTACK_SWEEP,ult?.86f:.32f,ult?.57f:1.35f);
            }
            if(ult&&states.get(p)!=null){
                states.get(p).flames=f.tick+100;
                states.get(p).blade=cast.weapon.id();
                Forge.hud(p,"Rozżarzone cięcia • 5 s");
            }
            for(var m:around(p,l,radius,ult?12:4)){
                if(ult)cast.hit(p,m,56);else fx.secondary(p,source,m,6);
            }
        });
    }
    void fissure(Player p,Location eye,Vector dir){
        var source=Tempering.hand(p);

        Set<UUID> hit=new HashSet<>();
        for(int i=1;i<=8;i++){
            Location pt=eye.clone().add(dir.clone().multiply(2.2*i));
            if(!pt.isChunkLoaded()||!p.hasLineOfSight(pt))break;
            var floor=pt.getWorld().rayTraceBlocks(pt,new Vector(0,-1,0),4,FluidCollisionMode.NEVER,true);
            if(floor==null)continue;
            Location base=floor.getHitPosition().toLocation(pt.getWorld()).add(0,.15,0);
            fx.run(p,10+i*2,1,a->{
                if(!base.isChunkLoaded())return;
                if(show(p)){
                    Motion.chips(base.clone().subtract(0,.1,0),4);
                    Motion.sparks(base,dir,4,true);
                }
                for(var m:around(p,base,2,5))if(hit.add(m.getUniqueId()))fx.secondary(p,source,m,5);
            });
        }
    }
    private void mark(Charge c,LivingEntity m){
        if(c.marks.size()>=8&&!c.marks.containsKey(m))c.marks.remove(c.marks.keySet().iterator().next());
        c.marks.put(m,f.tick+160);
    }
    void arrow(Player p,LivingEntity m,boolean big,Tempering.Weapon fired){
        int tier=fired.level();
        if(tier>=5)gain(p,14);
        Charge c=states.computeIfAbsent(p,k->new Charge());
        if(tier>=4)c.spreading.add(m);else c.spreading.remove(m);
        c.focus=m;mark(c,m);
        if(!big)return;
        Location source=m.getEyeLocation();
        var volley=List.copyOf(c.marks.keySet());
        c.marks.clear();c.spreading.clear();
        fx.run(p,26,1,a->{
            var damaged=new HashSet<LivingEntity>();
            for(var target:volley){
                if(!valid(p,target)||!p.hasLineOfSight(target))continue;
                Location l=target.getEyeLocation();
                if(show(p))fx.arc(source,l);
                if(damaged.add(target))fx.secondary(p,fired,target,7);
                for(var other:around(p,l,3,4))if(!volley.contains(other)&&damaged.add(other))fx.secondary(p,fired,other,5);
            }
        });
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void killed(EntityDeathEvent e){
        LivingEntity m=e.getEntity();
        for(var entry:states.entrySet()){
            Player p=entry.getKey();
            Charge c=entry.getValue();
            if(c.marks.remove(m)!=null&&c.spreading.remove(m)&&active(p)&&p.getWorld()==m.getWorld()){
                around(p,m.getEyeLocation(),7,6).stream().filter(n->n!=m&&!c.marks.containsKey(n)).limit(2).forEach(n->{mark(c,n);c.spreading.add(n);});
            }
        }
        Player p=m.getKiller();
        if(p!=null&&active(p))f.artifacts.kill(p,m);
        if(p==null||!active(p)||held(p)!=Relic.KOSTUR||Tempering.level(p)<4||!(m instanceof Enemy)||m.hasMetadata("NPC")||m.getScoreboardTags().contains("NPC"))return;
        Charge c=states.computeIfAbsent(p,k->new Charge());
        c.souls=Math.min(5,c.souls+1);
        if(show(p))arc(m.getEyeLocation(),p.getEyeLocation());
    }
    private void arc(Location from,Location to){
        fx.trace(from,to,Eclipse.STEEL);
    }
    private void battery(Player p,Charge c,Location l,Cast cast){
        fx.run(p,0,120,a->{
            if(a%2!=0||!active(p))return;
            if(a%12==6&&held(p)==Relic.KUSZA){
                var sight=f.rift.aim(p,32);
                if(sight!=null&&sight.target()!=null)c.focus=sight.target();
            }
            if(!valid(p,c.focus)||!p.hasLineOfSight(c.focus)){
                c.focus=null;
                if(a%10==0&&l.isChunkLoaded())c.focus=around(p,l,10,10).stream().filter(p::hasLineOfSight).findFirst().orElse(null);
            }
            LivingEntity target=c.focus;
            if(target==null||a%12!=6)return;
            Location end=target.getLocation().add(0,target.getHeight()*.64,0);
            if(show(p)){
                if(a==6)fx.emblem(p,target.getLocation().add(0,target.getHeight()+.5,0),"gate",14,1.46,true);
                if(a==54||a==114)fx.storm(p,end);
                if(a==114)fx.finishCue(p,end,cast.weapon);
                Location eye=p.getEyeLocation();
                Vector aim=end.toVector().subtract(eye.toVector());
                if(aim.lengthSquared()>1.44){
                    Location origin=eye.clone().add(aim.normalize().multiply(1.1)).subtract(0,.18,0);
                    fx.arc(origin,end);
                }
                p.getWorld().playSound(eye,Sound.ITEM_CROSSBOW_SHOOT,.38f,1.15f+(a/12%3)*.06f);
            }
            cast.hit(p,target,8);
            if(cast.wide())around(p,end,4,3).stream().filter(n->n!=target).findFirst().ifPresent(n->{
                if(show(p))fx.arc(end,n.getEyeLocation());
                cast.hit(p,n,4);
            });
        });
    }
    void souls(Player p,Location l){
        var source=Tempering.hand(p);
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
                fx.run(p,0,13,k->{
                    if(!valid(p,target)||!p.hasLineOfSight(target))return;
                    double u=k/12.;
                    Location pos=start.clone().add(target.getEyeLocation().subtract(start).toVector().multiply(u)).add(0,2*Math.sin(Math.PI*u),0);
                    if(show(p))Fx.dot(pos,0,0,0,Eclipse.MIST);
                    if(k==12)fx.secondary(p,source,target,11);
                });
            });
        }
    }
    static boolean unblocked(Location a,Location b){
        Vector v=b.toVector().subtract(a.toVector());
        return v.lengthSquared()<.01||a.getWorld().rayTraceBlocks(a,v,v.length(),FluidCollisionMode.NEVER,true)==null;
    }
    int absorb(Player p,Location l,double radius){
        int absorbed=0;
        for(Entity e:l.getWorld().getNearbyEntities(l,radius,radius,radius)){
            if(e instanceof AbstractArrow arrow&&!arrow.isInBlock()&&arrow.getShooter() instanceof LivingEntity shooter
                    &&!protectedMob(shooter)&&valid(p,shooter)&&arrow.getLocation().distanceSquared(l)<=radius*radius&&unblocked(l,arrow.getLocation())){
                if(show(p))arc(arrow.getLocation(),l);
                arrow.remove();absorbed++;
            }
        }
        return absorbed;
    }
    private boolean movable(LivingEntity m){
        return !protectedMob(m)&&!m.isInsideVehicle()&&m.getPassengers().isEmpty();
    }
    void gravity(LivingEntity m,Location l,int age){
        if(!movable(m))return;
        Vector v=l.toVector().subtract(m.getLocation().toVector()).setY(0);
        if(v.lengthSquared()>.25)v.normalize().multiply(.38);else v.zero();
        m.setVelocity(v.setY(age>=37?-1.35:age>=25?.39:Math.clamp(m.getVelocity().getY(),-.35,.05)));
    }
    private void abyss(Player p,Location l,Cast cast){
        fx.emblem(p,l,"rift_core",48,1.72,false);
        if(show(p))fx.debris(p,l);
        fx.run(p,0,49,a->{
            if(!l.isChunkLoaded()||a%2!=0)return;
            var mobs=around(p,l,cast.wide()?11:9,12);
            absorb(p,l,8);
            if(a<48)fx.spiral(p,l,a,48,cast.wide()?11:9,false,cast.weapon.level());
            if(a==48){
                fx.finishCue(p,l,cast.weapon);
                fx.collapse(p,l,false);
                for(var m:mobs)cast.hit(p,m,40);
                return;
            }
            if(a%4==0){
                for(var m:mobs)if(movable(m)){
                    Vector v=l.toVector().subtract(m.getLocation().toVector());
                    if(v.lengthSquared()>.1)v.normalize().multiply(.78);
                    m.setVelocity(v.setY(a>=40?-1.6:a>=28?.47:Math.clamp(v.getY(),-.4,.26)));
                }

            }
            if(a%6==0&&a<30&&!mobs.isEmpty()){
                LivingEntity m=mobs.get(a/6%mobs.size());
                Location from=m.getEyeLocation();
                fx.run(p,0,8,k->{
                    if(show(p))Fx.dot(from,(l.getX()-from.getX())*k/7.,(l.getY()-from.getY())*k/7.,(l.getZ()-from.getZ())*k/7.,Eclipse.MIST);
                    if(k==7&&valid(p,m)&&m.hasLineOfSight(l)&&m.getLocation().distanceSquared(l)<(cast.wide()?121:81))cast.hit(p,m,4);
                });
            }
        });
    }
}
