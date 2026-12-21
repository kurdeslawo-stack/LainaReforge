package pl.laina.reforge.resonance;

import java.util.*;
import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerChangedWorldEvent;

/** A personal ward. Only real, post-armor PvE hits consume it. */
final class Aegis implements Listener {
    private static final int DURATION=120, COOLDOWN=240;
    private final Forge forge;
    private final Map<UUID,Ward> wards=new HashMap<>();
    private static final class Ward {
        final BossBar bar=Bukkit.createBossBar("Egida",BarColor.BLUE,BarStyle.SEGMENTED_10);
        final int start;
        int cooldown=COOLDOWN;
        final double max;
        double left;
        int feedback;
        String note="";
        Ward(Player p,int now){
            start=now;
            left=max=Balance.capacity(Relic.full(p));
            bar.addPlayer(p);
        }
    }

    Aegis(Forge forge){this.forge=forge;}
    void clear(Player p){
        Ward ward=wards.remove(p.getUniqueId());
        if(ward!=null)ward.bar.removeAll();
    }
    void stop(){
        wards.values().forEach(w->w.bar.removeAll());
        wards.clear();
    }
    @EventHandler public void world(PlayerChangedWorldEvent e){clear(e.getPlayer());}
    @EventHandler public void death(PlayerDeathEvent e){clear(e.getEntity());}
    private boolean equipped(Player p){
        return p.isOnline()&&!p.isDead()&&Forge.tester(p)&&Relic.read(p.getInventory().getChestplate())==Relic.PANCERZ;
    }
    private void update(Player p,Ward w){
        int age=forge.tick-w.start;
        if(age>=DURATION)w.left=0;
        if(!Relic.full(p))w.left=Math.min(w.left,Balance.capacity(false));
        boolean active=w.left>.001;
        int seconds=((active?DURATION:w.cooldown)-age+19)/20;
        w.bar.setColor(active?BarColor.BLUE:BarColor.WHITE);
        w.bar.setProgress(active?w.left/w.max:Math.clamp((double)age/w.cooldown,0,1));
        String state=active?String.format(Locale.ROOT,"✦ EGIDA   %.1f / %.0f HP",w.left,w.max):"◇ EGIDA   •   odnowienie";
        w.bar.setTitle(state+"   •   "+seconds+" s"+(w.feedback>forge.tick?w.note:""));
    }
    void renew(Player p){
        Ward w=wards.get(p.getUniqueId());
        if(w==null||!equipped(p)||!Relic.full(p)||w.max<10||!forge.ready(p,"renew"))return;
        if(w.left>.001&&forge.tick-w.start<DURATION){
            double old=w.left;
            w.left=Math.min(w.max,w.left+2);
            w.note=String.format(Locale.ROOT,"   •   +%.1f HP",w.left-old);
        }else{
            w.cooldown=Math.max(DURATION,w.cooldown-40);
            forge.cd(p,"aegis",Math.max(0,w.start+w.cooldown-forge.tick));
            w.note="   •   przyspieszenie";
        }
        forge.cd(p,"renew",40);
        w.feedback=forge.tick+26;
        update(p,w);
    }
    void tick(){
        if(forge.tick%4!=0)return;
        wards.entrySet().removeIf(entry->{
            Player p=Bukkit.getPlayer(entry.getKey());
            Ward w=entry.getValue();
            if(p==null||!equipped(p)||forge.tick-w.start>=w.cooldown){
                w.bar.removeAll();
                if(p!=null&&equipped(p))Forge.hud(p,"✦ Egida gotowa");
                return true;
            }
            update(p,w);
            if(w.left>.001&&!forge.quiet.contains(entry.getKey())){
                Location l=p.getLocation();
                for(int i=0;i<6;i++){
                    double a=i*Math.TAU/6+forge.tick*.09;
                    double x=.87*Math.cos(a),z=.87*Math.sin(a);
                    for(int j=0;j<3;j++)Fx.dot(l,x,.29+.35*j+.18*Math.sin(a*2),z,j==1?Fx.GOLD:Fx.ICE);
                }
            }
            return false;
        });
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void absorb(EntityDamageByEntityEvent e){
        if(!(e.getEntity() instanceof Player p)||!(e.getDamageSource().getCausingEntity() instanceof Enemy||forge.duel.opponents(p,e.getDamageSource().getCausingEntity()))
                ||!equipped(p)||forge.debt.protectedNow(p)||e.getFinalDamage()<=0)return;
        Ward w=wards.get(p.getUniqueId());
        if(forge.ready(p,"aegis")){
            clear(p);
            w=new Ward(p,forge.tick);
            wards.put(p.getUniqueId(),w);
            forge.cd(p,"aegis",COOLDOWN);
        }
        if(w==null||forge.tick-w.start>=DURATION||w.left<=.001)return;
        if(!Relic.full(p))w.left=Math.min(w.left,Balance.capacity(false));
        double total=e.getFinalDamage(),amount=Balance.block(w.left,total);
        if(amount<=0)return;
        {
            // Preserve armor, enchantment and absorption calculations on the remaining damage.
            double low=0,high=e.getDamage();
            for(int i=0;i<22;i++){
                double mid=(low+high)*.5;
                e.setDamage(mid);
                if(e.getFinalDamage()>total-amount)high=mid;else low=mid;
            }
            e.setDamage(high);
            amount=total-e.getFinalDamage();
        }
        if(amount<=0)return;
        w.left=Math.max(0,w.left-amount);
        boolean broken=w.left<=.001;
        if(broken){
            var weapon=Tempering.hand(p);
            if(weapon!=null&&weapon.level()>=5&&weapon.has(Rune.REVENGE))forge.ascension.gain(p,15);
        }
        boolean counter=broken&&w.max>6&&Relic.full(p);
        w.note=String.format(Locale.ROOT,"   •   %s−%.1f osłony   •   −%.2f HP",counter?"KONTRA   •   ":"",amount,e.getFinalDamage());
        w.feedback=forge.tick+35;
        update(p,w);
        forge.cd(p,"combat",600);
        forge.arena.credit(p);
        forge.eclipse.defend(p,counter);
        if(counter)forge.boost(p);
    }
}
