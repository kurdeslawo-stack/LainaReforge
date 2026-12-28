package pl.laina.reforge.resonance;

import java.util.List;
import org.bukkit.*;
import org.bukkit.entity.*;
import pl.laina.reforge.resonance.Tempering.Weapon;

/** PvE support only. No extra damage, quest hits or duplicate kill rewards. */
final class DuetCombat {
    private final Forge forge;
    final Duet window=new Duet();
    DuetCombat(Forge forge){this.forge=forge;}

    private boolean available(Player p,LivingEntity target){
        return p!=null&&p.isOnline()&&!p.isDead()&&Forge.tester(p)&&!forge.duel.joined(p)
            &&p.getGameMode()!=GameMode.SPECTATOR&&p.getWorld()==target.getWorld()
            &&p.getLocation().distanceSquared(target.getLocation())<=32*32;
    }
    void hit(Player p,Weapon w,LivingEntity target){
        if(w.level()<5||!available(p,target)||target.isDead())return;
        var match=window.hit(forge.tick,target.getUniqueId(),p.getUniqueId(),w.rank().style(),
            id->available(Bukkit.getPlayer(id),target));
        if(match==null)return;
        var first=Bukkit.getPlayer(match.partner());
        if(first==null)return;
        var reaction=match.reaction();
        boolean show=true;
        for(var member:List.of(first,p)){
            var id=member.getUniqueId();
            switch(reaction){
                case ARC -> forge.ascension.gain(member,15);
                case VORTEX -> {
                    var timers=forge.timers.get(id);
                    if(timers!=null)for(String key:List.of("rift","flare"))
                        timers.computeIfPresent(key,(k,v)->Math.max(forge.tick,v-60));
                }
                case STORM -> forge.moves.merge(id,forge.tick+80,Math::max);
            }
            member.sendMessage("§b✦ "+reaction.title+" §7• "+reaction.effect+" • "+(member==p?first:p).getName());
            if(forge.quiet.contains(id))show=false;
            else member.playSound(member.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.48f,
                switch(reaction){case ARC -> 1.8f;case VORTEX -> .68f;case STORM -> 1.15f;});
        }
        if(!show)return;
        var center=target.getLocation().add(0,target.getHeight()*.6,0);
        forge.eclipse.emblem(p,center,reaction.model,20,2.4,false);
        var tint=switch(reaction){case ARC -> Fx.ICE;case VORTEX -> Fx.GOLD;case STORM -> Fx.UV;};
        Motion.streak(first.getEyeLocation(),center,Motion.VIOLET,6);
        Motion.streak(p.getEyeLocation(),center,Motion.HONEY,6);
        forge.eclipse.run(p,1,16,t->{
            if(!center.isChunkLoaded()||forge.quiet.contains(p.getUniqueId())||forge.quiet.contains(first.getUniqueId()))return;
            double radius=1.5-.08*t;
            for(int i=0;i<3;i++){
                double a=t*.45+i*Math.TAU/3;
                Fx.dot(center,Math.cos(a)*radius,t*.09-.6,Math.sin(a)*radius,tint);
            }
        });
    }
}
