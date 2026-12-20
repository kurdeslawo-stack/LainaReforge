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

/** One stationary gravity well per caster. No block edits or real explosions. */
final class Rift implements Listener {
    private final Forge forge;
    private final BiPredicate<Player,Entity> eligible;
    private final Map<UUID,Well> wells=new HashMap<>();
    private static final class Well {
        final Player caster;
        final Location center;
        final int start,power;
        final ItemDisplay core,disc;
        int detonate=42;
        boolean linked;
        Well(Player player,Location spot,int now,int power,ItemDisplay core,ItemDisplay disc){
            caster=player;center=spot;start=now;this.power=power;this.core=core;this.disc=disc;
        }
        void close(){
            if(core!=null)core.remove();
            if(disc!=null)disc.remove();
        }
    }
    Rift(Forge forge,BiPredicate<Player,Entity> eligible){
        this.forge=forge;this.eligible=eligible;
    }
    void clear(){wells.values().forEach(Well::close);wells.clear();}
    void remove(Player p){
        Well w=wells.remove(p.getUniqueId());
        if(w!=null)w.close();
    }
    private boolean staff(Player p){
        return Forge.tester(p)&&p.getGameMode()!=GameMode.SPECTATOR&&
                Relic.read(p.getInventory().getItemInMainHand())==Relic.KOSTUR;
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void melee(PrePlayerAttackEntityEvent event){
        Player p=event.getPlayer();
        if(staff(p)&&event.getAttacked() instanceof Enemy){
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
    private record Aim(Location end,LivingEntity target){}
    private Aim aim(Player p,int distance){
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
        if(!forge.ready(p,"rift")){
            if(forge.ready(p,"riftInput"))forge.cooling(p,"rift");
            return true;
        }
        Aim hit=aim(p,24);
        if(hit==null||!hit.end.getBlock().isPassable())return true;
        var data=p.getPersistentDataContainer();
        int ez=data.getOrDefault(Relic.key("ez"),PersistentDataType.INTEGER,0);
        int power=data.getOrDefault(Relic.key("moc"),PersistentDataType.INTEGER,0);
        forge.cd(p,"rift",Balance.vortexCooldown(ez));forge.cd(p,"riftInput",5);
        var fx=forge.eclipse;
        boolean show=!forge.quiet.contains(p.getUniqueId());
        Well w=new Well(p,hit.end,forge.tick,power,show?fx.riftMesh(p,hit.end,false):null,
                show?fx.riftMesh(p,hit.end,true):null);
        wells.put(p.getUniqueId(),w);
        if(show)fx.beam(p,hit.end);
        hit.end.getWorld().playSound(hit.end,Sound.BLOCK_END_PORTAL_FRAME_FILL,1,.62f);
        Forge.hud(p,"✦ OSOBLIWOŚĆ • LPM detonuje • traf bronią, by wzmocnić");
        return true;
    }
    void link(Player p,Entity hit){
        Well w=wells.get(p.getUniqueId());
        if(w==null||w.linked||hit.getWorld()!=w.center.getWorld()||hit.getLocation().distanceSquared(w.center)>25)return;
        w.linked=true;
        w.center.getWorld().playSound(w.center,Sound.BLOCK_RESPAWN_ANCHOR_CHARGE,.9f,1.8f);
        Forge.hud(p,"✦ REAKCJA • +12 do implozji");
    }
    private void pulse(Player p){
        Well w=wells.get(p.getUniqueId());
        if(w!=null){
            w.detonate=Math.min(w.detonate,Math.max(3,forge.tick-w.start+1));
            return;
        }
        if(!forge.ready(p,"lance"))return;
        Aim hit=aim(p,28);
        if(hit==null)return;
        forge.cd(p,"lance",13);
        if(!forge.quiet.contains(p.getUniqueId()))forge.eclipse.beam(p,hit.end);
        p.getWorld().playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.94f,1.63f);
        if(hit.target!=null)forge.eclipse.strike(p,hit.target,15);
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
            if(age>=w.detonate){
                remove(p);
                double power=Balance.implosion(age,w.power)+(w.linked?12:0);
                List<LivingEntity> victims=targets(w);
                for(var m:victims)forge.eclipse.strike(p,m,power);
                forge.eclipse.collapse(p,at,w.linked);
                if(!victims.isEmpty()&&Relic.read(p.getInventory().getLeggings())==Relic.NOGI)forge.boost(p);
                Forge.hud(p,"✦ IMPLOZJA • "+victims.size()+" celów"+(w.linked?" • REAKCJA":""));
                continue;
            }
            if(!forge.quiet.contains(p.getUniqueId()))
                forge.eclipse.spiral(p,w.core,w.disc,at,age,w.linked);
            if(age%4!=1)continue;
            for(var mob:targets(w)){
                if(mob instanceof Boss||mob.getScoreboardTags().contains("rezonans_boss")||
                        mob.getScoreboardTags().contains(HollowKingMeleeEvent.CARRIER_TAG)||
                        mob.isInsideVehicle()||!mob.getPassengers().isEmpty())continue;
                Vector delta=at.toVector().subtract(mob.getLocation().toVector()).setY(0);
                if(delta.lengthSquared()<.25)continue;
                mob.setVelocity(delta.normalize().multiply(.38).setY(Math.clamp(mob.getVelocity().getY(),-.35,.05)));
            }
        }
    }
}
