package pl.laina.reforge.resonance;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageEvent;

/** One opt-in sparring match in the existing foundry. No persistent PvP flags. */
final class Duel implements Listener {
    private final Forge f;
    private final List<Player> players=new ArrayList<>(2);
    private final Set<UUID> spent=new HashSet<>();
    private boolean previous;
    private int start;
    Duel(Forge f){this.f=f;}
    boolean busy(){return !players.isEmpty();}
    boolean joined(Player p){return players.contains(p);}
    boolean ready(Player p){
        return p.isOnline()&&!p.isDead()&&Forge.tester(p)&&p.getWorld()==f.arena.world
            &&(p.getGameMode()==GameMode.SURVIVAL||p.getGameMode()==GameMode.ADVENTURE);
    }
    boolean opponents(Player p,Entity other){
        return players.size()==2&&f.tick>=start&&other instanceof Player q&&!p.equals(q)
            &&joined(p)&&joined(q)&&ready(p)&&ready(q);
    }
    boolean useTotem(Player p){return spent.add(p.getUniqueId());}
    void toggle(Player p){
        if(!Forge.tester(p))return;
        if(joined(p)){end(null);return;}
        Foundry a=f.arena;
        if(a.running||a.student!=null||players.size()==2){p.sendMessage("§cOdlewnia zajęta.");return;}
        if(p.getGameMode()!=GameMode.SURVIVAL&&p.getGameMode()!=GameMode.ADVENTURE){
            p.sendMessage("§eNajpierw /gamemode survival, potem /rezonans pvp.");return;
        }
        if(f.debt.protectedNow(p)){p.sendMessage("§cPoczekaj na koniec działania totemu.");return;}
        if(!a.returns.containsKey(p.getUniqueId())){
            if(p.getWorld()==a.world)a.returns.put(p.getUniqueId(),Bukkit.getWorlds().getFirst().getSpawnLocation());
            else a.enter(p);
        }
        if(!ready(p)||!a.returns.containsKey(p.getUniqueId()))return;
        players.add(p);
        if(players.size()==1){
            p.sendTitle("§6PvP","§fDrugie konto wpisuje /rezonans pvp",2,65,6);
            p.sendMessage("§bCzekasz na rywala. /rezonans pvp anuluje oczekiwanie.");
            return;
        }
        previous=a.world.getPVP();
        if(!previous)a.world.setPVP(true);
        start=f.tick+60;
        for(int i=0;i<2;i++){
            Player fighter=players.get(i);
            Location spot=a.at(0,0,i==0?6:-6);spot.setYaw(i==0?180:0);
            if(!fighter.teleport(spot)){end(null);return;}
            reset(fighter);
            fighter.sendMessage("§6PvP • "+players.get(1-i).getName()+" §7• /rezonans pvp kończy sparing. Przedmioty zostają.");
        }
    }
    void tick(){
        if(!busy())return;
        for(Player p:players)if(!ready(p)){end(null);return;}
        if(players.size()!=2)return;
        int left=start-f.tick;
        if(left>=0&&left%20==0)for(Player p:players){
            p.sendTitle(left==0?"§c§lWALCZ!":"§6"+left/20,"§fOdlewnia • pojedynek",0,16,3);
            p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BELL,.7f,left==0?1.8f:1);
        }
    }
    // Block unauthorized hits before any ward, debt or weapon handler runs.
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void guard(EntityDamageEvent e){
        if(!(e.getEntity() instanceof Player p)||p.getWorld()!=f.arena.world)return;
        if(joined(p)&&(players.size()!=2||f.tick<start||e.getDamageSource().getCausingEntity() instanceof Enemy))e.setCancelled(true);
        else if(e.getDamageSource().getCausingEntity() instanceof Player attacker&&!opponents(attacker,p))e.setCancelled(true);
    }
    private void reset(Player p){
        f.artifacts.endRound(p);
        f.debt.endDuel(p);
        f.ascension.reset(p);
        f.eclipse.endRound(p);
        f.timers.computeIfPresent(p.getUniqueId(),(id,map)->{
            for(String skill:List.of("aegis","flare","rift","wall","lance","stormRain","ray","execution"))map.remove(skill);
            return map;
        });
        f.rift.remove(p);
        f.walls.removeIf(w->w.owner==p);
        f.aegis.clear(p);
        if(!p.isDead()&&p.isOnline()){
            p.setFireTicks(0);p.setFallDistance(0);
            p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
        }
    }
    void end(Player loser){
        var members=List.copyOf(players);
        players.clear();spent.clear();
        if(members.size()==2&&!previous)f.arena.world.setPVP(false);
        for(Player p:members){
            if(members.size()==2)reset(p);
            if(!p.isOnline())continue;
            String title=loser==null?"§7Koniec PvP":loser.equals(p)?"§cPRZEGRANA":"§6ZWYCIĘSTWO";
            p.sendTitle(title,"§fRewanż • /rezonans pvp",2,40,8);
            p.sendMessage(title+" §7• /rezonans pvp — nowy sparing • /rezonans wyjdz — powrót");
        }
    }
}
