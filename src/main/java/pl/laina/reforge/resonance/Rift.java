package pl.laina.reforge.resonance;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.*;
import java.util.function.BiPredicate;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/** One steerable gravity well per caster. No block edits or real explosions. */
final class Rift implements Listener {
    private final Forge forge;
    private final BiPredicate<Player,Entity> eligible;
    private final Map<UUID,Well> wells=new HashMap<>();
    private static final class Well {
        final Player caster;
        final Tempering.Weapon weapon;
        final Location center;
        final int start,power;
        int stored;
        final Set<UUID> collided=new HashSet<>();
        int detonate=42;
        boolean linked;
        Well(Player player,Location spot,int now,int power){
            weapon=Tempering.hand(player);caster=player;center=spot;start=now;this.power=power;
        }
    }
    Rift(Forge forge,BiPredicate<Player,Entity> eligible){
        this.forge=forge;this.eligible=eligible;
    }
    void clear(){wells.clear();}
    void remove(Player p){wells.remove(p.getUniqueId());}
    private boolean staff(Player p){
        return Forge.tester(p)&&p.getGameMode()!=GameMode.SPECTATOR&&
                Relic.read(p.getInventory().getItemInMainHand())==Relic.KOSTUR;
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void melee(PrePlayerAttackEntityEvent event){
        Player p=event.getPlayer();
        if(staff(p)&&(event.getAttacked() instanceof Enemy||forge.duel.opponents(p,event.getAttacked()))){
            event.setCancelled(true);pulse(p);
        }
    }
    @EventHandler(priority=EventPriority.HIGH)
    public void click(PlayerInteractEvent event){
        Player p=event.getPlayer();
        if(event.getHand()!=EquipmentSlot.HAND||!staff(p))return;
        if(event.getAction()==org.bukkit.event.block.Action.LEFT_CLICK_AIR){
            event.setCancelled(true);pulse(p);
        }
    }
    record Aim(Location end,LivingEntity target){}
    Aim aim(Player p,double distance){
        Location start=p.getEyeLocation();
        Vector dir=start.getDirection();
        // Clamp the trace to already loaded terrain.
        for(int i=1;i<=distance;i++){
            Location pos=start.clone().add(dir.clone().multiply(i));
            if(!pos.getWorld().isChunkLoaded(pos.getBlockX()>>4,pos.getBlockZ()>>4)){distance=i-1;break;}
        }
        if(distance==0)return null;
        var hit=start.getWorld().rayTrace(start,dir,distance,FluidCollisionMode.NEVER,true,.26,
                e->e instanceof LivingEntity&&eligible.test(p,e));
        if(hit==null)return new Aim(start.clone().add(dir.multiply(distance)),null);
        if(hit.getHitEntity() instanceof LivingEntity mob)
            return new Aim(mob.getLocation().add(0,Math.min(1.15,mob.getHeight()*.6),0),mob);
        return new Aim(hit.getHitPosition().toLocation(p.getWorld()).subtract(dir.multiply(.25)),null);
    }
    boolean cast(Player p){
        if(p.isSneaking()||forge.arena.student==p&&forge.arena.course==1)return false;
        if(Tempering.level(p)<2){Forge.hud(p,"Wir • wymaga II poziomu");return true;}
        if(!forge.ready(p,"rift")){
            if(forge.ready(p,"riftInput"))forge.cooling(p,"rift");
            return true;
        }
        var data=p.getPersistentDataContainer();
        int ez=data.getOrDefault(Relic.key("ez"),PersistentDataType.INTEGER,0);
        Aim hit=aim(p,Balance.vortexRange(ez));
        if(hit==null||!hit.end.getBlock().isPassable())return true;
        int power=data.getOrDefault(Relic.key("moc"),PersistentDataType.INTEGER,0);
        forge.cd(p,"rift",Balance.vortexCooldown(ez));forge.cd(p,"riftInput",5);
        var fx=forge.eclipse;
        boolean show=!forge.quiet.contains(p.getUniqueId());
        Well w=new Well(p,hit.end,forge.tick,power);
        wells.put(p.getUniqueId(),w);
        if(Tempering.level(p)>=4)forge.ascension.souls(p,hit.end);
        if(show){
            fx.beam(p,hit.end);
            if(w.weapon.level()>=3)fx.emblem(p,hit.end,"rift_core",8,.82,false);
        }
        hit.end.getWorld().playSound(hit.end,Sound.BLOCK_END_PORTAL_FRAME_FILL,.36f,1.1f);
        Forge.hud(p,"✦ OSOBLIWOŚĆ • LPM detonuje"+(w.weapon.level()>=4?" • traf bronią, by wzmocnić":""));
        return true;
    }
    void link(Player p,Entity hit){
        Well w=wells.get(p.getUniqueId());
        if(w==null||w.weapon.level()<4||w.linked||hit.getWorld()!=w.center.getWorld()||hit.getLocation().distanceSquared(w.center)>25)return;
        w.linked=true;
        forge.eclipse.emblem(p,w.center,"rift_disc",9,1.6,true);
        w.center.getWorld().playSound(w.center,Sound.BLOCK_RESPAWN_ANCHOR_CHARGE,.35f,1.8f);
        Forge.hud(p,"✦ REAKCJA • +8 do implozji");
    }
    private void pulse(Player p){
        Well w=wells.get(p.getUniqueId());
        if(w!=null){
            var held=Tempering.hand(p);
            if(held==null||!held.id().equals(w.weapon.id()))return;
            if(w.stored>0&&p.isSneaking()){
                Aim aim=aim(p,26);
                if(aim!=null&&aim.target!=null&&Ascension.unblocked(w.center,aim.target.getEyeLocation())){
                    int charge=w.stored;w.stored=0;
                    if(!forge.quiet.contains(p.getUniqueId()))forge.eclipse.arc(w.center,aim.target.getEyeLocation());
                    if(forge.eclipse.strike(p,aim.target,6+charge*3))
                        forge.progress.hit(p,w.weapon,aim.target,WeaponRank.Move.RETURN);
                    Forge.hud(p,"Wyładowanie rdzenia • "+charge);
                }else Forge.hud(p,"Wyceluj w widocznego przeciwnika");
                return;
            }
            w.detonate=Math.min(w.detonate,Math.max(3,forge.tick-w.start+1));
            return;
        }
        if(!forge.ready(p,"lance"))return;
        Aim hit=aim(p,28);
        if(hit==null)return;
        forge.cd(p,"lance",13);
        if(!forge.quiet.contains(p.getUniqueId())){
            if(Tempering.level(p)==1)Motion.streak(p.getEyeLocation().add(p.getEyeLocation().getDirection()),hit.end,Motion.VIOLET,3);
            else forge.eclipse.beam(p,hit.end);
            var held=Tempering.hand(p);
            if(held!=null&&held.mastery()>=25)held.trail(p.getEyeLocation(),hit.end,4);
        }
        p.getWorld().playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.38f,1.63f);
        var weapon=Tempering.hand(p);
        if(weapon!=null)forge.artifacts.ray(p,weapon);
        if(weapon!=null&&hit.target!=null&&forge.eclipse.strike(p,hit.target,10)){
            forge.progress.hit(p,weapon,hit.target,WeaponRank.Move.BASIC);
            if(weapon.level()>=5)forge.ascension.gain(p,8);
        }
        if(Tempering.level(p)>=4)forge.ascension.souls(p,hit.end);
    }
    private List<LivingEntity> targets(Well w){
        Location at=w.center;
        return at.getNearbyLivingEntities(5).stream().filter(m->eligible.test(w.caster,m)
                &&m.getLocation().distanceSquared(at)<=25&&m.hasLineOfSight(at))
                .sorted(Comparator.comparingDouble(m->m.getLocation().distanceSquared(at))).limit(8).toList();
    }
    void tick(){
        for(Well w:List.copyOf(wells.values())){
            Player p=w.caster;
            Location at=w.center;
            if(!p.isOnline()||p.isDead()||!Forge.tester(p)||p.getGameMode()==GameMode.SPECTATOR||
                    p.getWorld()!=at.getWorld()||p.getLocation().distanceSquared(at)>1600||
                    !at.getWorld().isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4)){
                remove(p);continue;
            }
            int age=forge.tick-w.start;
            if(age<30&&age%2==0&&w.weapon.level()>=3&&p.isSneaking()){
                var held=Tempering.hand(p);
                if(held!=null&&held.id().equals(w.weapon.id())){
                    var aim=aim(p,Math.clamp(at.distance(p.getEyeLocation()),2,22));
                    if(aim!=null){
                        Vector v=aim.end.toVector().subtract(at.toVector());
                        if(v.lengthSquared()>.16)v.normalize().multiply(.4);
                        Location next=at.clone().add(v);
                        if(next.isChunkLoaded()&&next.getBlock().isPassable()&&Ascension.unblocked(at,next)&&p.hasLineOfSight(next))at.add(v);
                    }
                }
            }
            if(age>=w.detonate){
                remove(p);
                double power=Balance.implosion(age,w.power)+(w.linked?8:0);
                List<LivingEntity> victims=targets(w);
                forge.artifacts.detonate(p,w.weapon,at,w.stored);
                if(!victims.isEmpty())power*=forge.artifacts.offer(p,w.weapon);
                boolean connected=false;
                int missionHits=0;
                var impact=WeaponRank.Move.implosion(age,1);
                for(var m:victims)if(forge.eclipse.strike(p,m,power)){
                    if(forge.progress.mark(p,w.weapon,m,impact))missionHits++;
                    connected=true;
                }
                if(missionHits>0)forge.progress.perform(p,w.weapon,WeaponRank.Move.implosion(age,missionHits));
                if(connected)forge.artifacts.echo(p,w.weapon,at,victims,power);
                if(connected&&w.weapon.level()>=5)forge.ascension.gain(p,16);
                forge.eclipse.collapse(p,at,w.linked);
                if(!victims.isEmpty()&&Relic.read(p.getInventory().getLeggings())==Relic.NOGI)forge.boost(p);
                Forge.hud(p,"✦ IMPLOZJA • "+victims.size()+" celów"+(w.linked?" • REAKCJA":""));
                continue;
            }
            if(!forge.quiet.contains(p.getUniqueId()))
                forge.eclipse.spiral(p,at,age,42,5,w.linked,w.weapon.level());
            if(w.weapon.level()>=3&&age%2==1){
                int n=forge.ascension.absorb(p,at,5);
                if(n>0){
                    w.stored=Math.min(5,w.stored+n);
                    Forge.hud(p,"Rdzeń "+w.stored+"/5 • Shift + LPM wystrzeliwuje");
                }
            }
            if(w.stored>0&&age%6==0&&!forge.quiet.contains(p.getUniqueId()))
                forge.eclipse.emblem(p,at,"rift_core",6,.8+.22*w.stored,false);
            if(age%4==1){
                var mobs=targets(w);
                for(var mob:mobs)forge.ascension.gravity(mob,at,w.weapon.level()>=3?age:0);
                if(w.weapon.level()>=3&&age>=9&&age<=25)for(var mob:mobs){
                    if(mob instanceof Player||Ascension.protectedMob(mob)||w.collided.contains(mob.getUniqueId())
                        ||mob.getLocation().distanceSquared(at)>4)continue;
                    for(var other:mobs){
                        if(other==mob||other instanceof Player||Ascension.protectedMob(other)||w.collided.contains(other.getUniqueId())
                            ||other.getLocation().distanceSquared(mob.getLocation())>1.44)continue;
                        for(var m:List.of(mob,other)){
                            w.collided.add(m.getUniqueId());
                            forge.eclipse.secondary(p,w.weapon,m,4);
                        }
                        if(!forge.quiet.contains(p.getUniqueId()))Fx.ring(at,.8,12,Eclipse.MIST);
                        break;
                    }
                }
            }
        }
    }
}
