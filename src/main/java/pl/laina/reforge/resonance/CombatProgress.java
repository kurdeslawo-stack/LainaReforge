package pl.laina.reforge.resonance;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import static pl.laina.reforge.resonance.Mastery.*;
import static pl.laina.reforge.resonance.WeaponRank.*;
import static pl.laina.reforge.resonance.Tempering.*;

/** Resolve a hit against the fired serial, even if the player changes slots mid-flight. */
final class CombatProgress implements Listener {
    private final Forge forge;
    private record Trial(String serial,int until){}
    private final Map<UUID,Trial> trials=new HashMap<>();
    private record Hunt(Weapon weapon,int until,int qualifiedUntil){}
    private final Map<UUID,Map<UUID,Hunt>> hunts=new HashMap<>();
    CombatProgress(Forge forge){this.forge=forge;}

    static EnemyTier tier(LivingEntity mob){
        var tags=mob.getScoreboardTags();
        return EnemyTier.classify(Ascension.boss(mob),tags.contains("rezonans_elita")||Ascension.protectedMob(mob),
            tags.contains("rezonans_rajd"),tags.contains("rezonans_wydarzenie"));
    }
    private static boolean eligible(Player p,Entity target){
        return target instanceof Enemy&&!(target instanceof Player)&&!target.hasMetadata("NPC")
            &&target.getScoreboardTags().stream().noneMatch(t->t.equals("NPC")||t.startsWith("rytm_"))
            &&p.isOnline()&&!p.isDead()&&Forge.tester(p)&&p.getGameMode()!=GameMode.SPECTATOR;
    }
    private record Equipped(ItemStack item,Weapon weapon){}
    private static Equipped locate(Player p,Weapon fired){
        var inv=p.getInventory();
        for(int i=0;i<36;i++){
            var stack=inv.getItem(i);
            if(stack==null||stack.getType()!=fired.type().type)continue;
            Weapon now=read(stack);
            if(now!=null&&now.id().equals(fired.id())&&now.level()==fired.level())return new Equipped(stack,now);
        }
        return null;
    }
    void begin(Player p,Weapon w){
        trials.put(p.getUniqueId(),new Trial(w.id(),forge.tick+3600));
        p.sendMessage("§6"+w.rank().style().trial+" • 180 s §f"+w.objective());
    }
    int seconds(Player p,Weapon w){
        Trial t=trials.get(p.getUniqueId());
        return t==null||!t.serial.equals(w.id())?0:Math.max(0,(t.until-forge.tick+19)/20);
    }
    @EventHandler public void quit(PlayerQuitEvent e){trials.remove(e.getPlayer().getUniqueId());}
    void tick(){
        if(forge.tick%20!=0)return;
        forge.duets.window.expire(forge.tick);
        if(forge.tick%100==0)hunts.values().removeIf(map->{
            map.values().removeIf(h->h.until<forge.tick);
            return map.isEmpty();
        });
        trials.entrySet().removeIf(entry->{
            var p=Bukkit.getPlayer(entry.getKey());
            if(p==null)return true;
            if(entry.getValue().until<=forge.tick){
                p.sendMessage("§eCzas próby minął. Wznów od zapisanego etapu • /rezonans misje");
                return true;
            }
            var w=hand(p);
            if(w!=null&&w.id().equals(entry.getValue().serial)&&w.level()==5){
                int left=seconds(p,w);
                if(left<=10||left%15==0)Forge.hud(p,left+" s • "+w.objective());
            }
            return false;
        });
    }

    // One credit per victim for a kill. Keep the qualifying hit's own deadline:
    // subsequent ordinary attacks must neither erase nor renew the boss technique.
    boolean mark(Player p,Weapon w,Entity target,Move move){
        if(w==null||!(target instanceof LivingEntity mob)||!eligible(p,target))return false;
        if(move.hunt())forge.duets.hit(p,w,mob);
        boolean boss=Ascension.boss(mob);
        int until=forge.tick+(boss?600:100);
        var participants=hunts.computeIfAbsent(target.getUniqueId(),k->new HashMap<>());
        Hunt last=participants.get(p.getUniqueId());
        boolean qualifies=w.level()==1&&move.opening()||w.level()==4&&boss&&move.hunt();
        int qualifiedUntil=qualifies?until:last!=null&&last.weapon.id().equals(w.id())?last.qualifiedUntil:-1;
        participants.put(p.getUniqueId(),new Hunt(w,until,qualifiedUntil));
        if(qualifies&&w.level()==4&&(last==null||last.qualifiedUntil<forge.tick))
            Forge.hud(p,"◆ Boss oznaczony • pokonaj w 30 s");
        if(w.mastery()>=20&&forge.ready(p,"masteryHit")&&!forge.quiet.contains(p.getUniqueId())){
            forge.cd(p,"masteryHit",6);
            Motion.sparks(mob.getEyeLocation(),p.getEyeLocation().getDirection(),3,w.hunter());
        }
        return true;
    }
    void hit(Player p,Weapon w,Entity target,Move move){
        if(mark(p,w,target,move))perform(p,w,move);
    }
    // A volley / implosion / travelling blade reports its aggregate move only once.
    void perform(Player p,Weapon w,Move move){
        if(w==null||w.level()==1||w.level()==4||w.rank().ready())return;
        if(w.level()==6&&(w.xp()>=CAP||!move.combo()&&!move.technique()&&!move.special()))return;
        boolean trial=w.level()==5&&seconds(p,w)>0;
        if(w.level()==5&&!trial)return;
        Equipped eq=locate(p,w);
        if(eq==null)return;
        Weapon now=eq.weapon;
        if(now.level()<6){
            step(p,eq,now.rank().perform(move,trial));
            return;
        }
        var style=now.rank().style();
        var before=WeaponJournal.daily(eq.item,style);
        var after=before.apply(style,move);
        if(after.equals(before))return;
        int bonus=Math.min(CAP-now.xp(),after.earned(style)-before.earned(style));
        WeaponJournal.save(eq.item,after,bonus);
        if(bonus>0){
            forge.meter.bonus(p,now,bonus);
            p.sendMessage("§b✦ Wyzwanie • +"+bonus+" PD §7("+after.earned(style)+"/50 dziś)");
            award(p,eq,bonus);
        }
    }
    void finale(Player p,Weapon w,LivingEntity target,Set<UUID> distinct){
        if(!mark(p,w,target,Move.FINISH)||!distinct.add(target.getUniqueId()))return;
        var eq=locate(p,w);
        if(eq==null)return;
        WeaponJournal.finale(eq.item,distinct.size());
        if(distinct.size()==1)forge.meter.finale(p,w);
        if(distinct.size()==1&&w.level()==5)perform(p,w,Move.FINISH);
    }
    private void step(Player p,Equipped eq,WeaponRank next){
        var w=eq.weapon;
        if(next==w.rank())return;
        describe(eq.item,next);
        forge.meter.step(p,w);
        if(next.ready()){
            if(next.level()==5)trials.remove(p.getUniqueId());
            p.sendMessage("§6✦ "+w.type().name+" • Misja wykonana! §b/rezonans ulepsz §7• "+next.price()+" odłamków");
            p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.7f,1.3f);
        }else if(!next.objective().equals(w.objective())||next.level()==5){
            p.sendMessage("§a✓ "+next.points()+"/"+next.goal()+" §fDalej • "+next.objective());
        }else if(next.points()==1||next.points()%2==0){
            Forge.hud(p,next.objective()+" • "+next.points()+"/"+next.goal());
        }
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void death(EntityDeathEvent e){
        var mob=e.getEntity();
        if(mob instanceof Enemy&&(mob.getKiller()!=null||hunts.containsKey(mob.getUniqueId())))victory(mob,mob.getKiller());
    }
    void victory(LivingEntity victim,Player killer){
        UUID id=victim.getUniqueId();
        EnemyTier kind=tier(victim);
        Location at=victim.getLocation();
        int deathTick=forge.tick;
        // A lethal spell returns after the synchronous death event. Drain only once.
        Bukkit.getScheduler().runTask(forge.plugin,()->{
            var participants=hunts.remove(id);
            if(participants==null)return;
            participants.forEach((owner,h)->{
                Player p=Bukkit.getPlayer(owner);
                if(p==null||!Forge.tester(p)||p.getWorld()!=at.getWorld()||p.isDead()||p.getGameMode()==GameMode.SPECTATOR||
                   deathTick>h.until||(!kind.boss()&&killer!=p)||p.getLocation().distanceSquared(at)>6400)return;
                Equipped eq=locate(p,h.weapon);
                if(eq==null)return;
                WeaponJournal.victory(eq.item,kind.boss());
                var now=eq.weapon;
                forge.meter.victory(p,now,kind.boss(),now.level()==6?Math.min(CAP-now.xp(),kind.xp):0);
                if(now.level()<6){
                    step(p,eq,now.rank().kill(kind.boss(),deathTick<=h.qualifiedUntil));
                    return;
                }
                if(now.mastery()>=75&&!forge.quiet.contains(owner)&&forge.ready(p,"masteryFall")){
                    forge.cd(p,"masteryFall",5);
                    Fx.ring(at.clone().add(0,.35,0),.85,18,Fx.GOLD);
                    forge.eclipse.emblem(p,at.clone().add(0,1,0),"gate",10,1.3,false);
                }
                if(now.xp()<CAP)award(p,eq,kind.xp);
            });
        });
    }
    private void award(Player p,Equipped eq,int amount){
        var now=eq.weapon;
        int xp=Mastery.add(now.xp(),amount);
        setXp(eq.item,xp);
        int level=Mastery.level(xp);
        if(level<=now.mastery())return;
        p.sendMessage("§6✦ "+now.type().name+" • Mistrzostwo "+level+"/100");
        p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.5f,1.6f);
        for(Reward r:Reward.values())if(r.level>now.mastery()&&r.level<=level)
            p.sendMessage("§bOdblokowano • "+r.title);
        if(level==100&&!forge.quiet.contains(p.getUniqueId())){
            p.sendTitle("§6✦ Mistrz Rezonansu ✦","§f"+now.type().name,8,50,12);
            p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.65f,1.25f);
        }
    }
}
