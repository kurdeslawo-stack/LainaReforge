package pl.laina.reforge.resonance;

import java.util.*;
import org.bukkit.entity.Player;
import pl.laina.reforge.resonance.Tempering.Weapon;

/** Opt-in pilot stopwatch. Session-only, no external reporting, scoped to one serial. */
final class PilotMeter {
    private final Map<UUID,Sample> samples=new HashMap<>();
    private static final class Sample {
        final String serial, name;
        final long start=System.nanoTime();
        int kills,bosses,finals,base,bonus,steps;
        Sample(Weapon w){serial=w.id();name=w.type().name+" • start "+w.level()+" • "+w.xp()+" PD";}
        void report(Player p){
            long seconds=Math.max(1,(System.nanoTime()-start)/1_000_000_000L);
            p.sendMessage("§6"+name+" §7• "+seconds+" s");
            p.sendMessage("§fPokonani "+kills+" • w tym bossowie "+bosses+" • celne finały "+finals);
            p.sendMessage("§bKroki misji "+steps+" • PD z walki "+base+" • z wyzwań "+bonus);
            if(seconds>=60)p.sendMessage("§aTempo • "+Math.round(base*3600.0/seconds)+" PD/h z walki, bez premii");
        }
    }
    void clear(Player p){samples.remove(p.getUniqueId());}
    void command(Player p,String[] args){
        if(!Forge.tester(p))return;
        String action=args.length<2?"":args[1].toLowerCase(Locale.ROOT);
        if(action.equals("start")){
            var w=Tempering.hand(p);
            if(w==null){p.sendMessage("§eWeź broń Rezonansu do ręki.");return;}
            samples.put(p.getUniqueId(),new Sample(w));
            p.sendMessage("§bPomiar • "+w.type().name+" • /rezonans pomiar stop");
            return;
        }
        var sample=samples.get(p.getUniqueId());
        if(sample==null||!action.isEmpty()&&!action.equals("stop")){
            p.sendMessage("§e/rezonans pomiar start | /rezonans pomiar | /rezonans pomiar stop");return;
        }
        sample.report(p);
        if(action.equals("stop"))clear(p);
    }
    private Sample find(Player p,Weapon w){
        var s=samples.get(p.getUniqueId());
        return s!=null&&s.serial.equals(w.id())?s:null;
    }
    void victory(Player p,Weapon w,boolean boss,int xp){
        var s=find(p,w);
        if(s!=null){s.kills++;if(boss)s.bosses++;s.base+=xp;}
    }
    void step(Player p,Weapon w){var s=find(p,w);if(s!=null)s.steps++;}
    void bonus(Player p,Weapon w,int xp){var s=find(p,w);if(s!=null)s.bonus+=xp;}
    void finale(Player p,Weapon w){var s=find(p,w);if(s!=null)s.finals++;}
}
