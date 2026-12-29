package pl.laina.reforge.resonance;

import java.util.*;
import java.util.function.Predicate;
import pl.laina.reforge.resonance.WeaponRank.Style;

/** Match two distinct wielders on a single victim. Only the first pulse can consume a mark. */
final class Duet {
    enum Reaction {
        ARC("Łuk słoneczny","duet_arc","do +15 energii"),
        VORTEX("Ognisty wir","duet_vortex","−3 s odnowienia fali i wiru"),
        STORM("Pole burzowe","duet_storm","+20% ruchu przez 4 s");
        final String title,model,effect;
        Reaction(String title,String model,String effect){this.title=title;this.model=model;this.effect=effect;}
        static Reaction pair(Style a,Style b){
            if(a==b)throw new IllegalArgumentException("Two different weapons required");
            if(a!=Style.OSTRZE&&b!=Style.OSTRZE)return STORM;
            return a==Style.KOSTUR||b==Style.KOSTUR?VORTEX:ARC;
        }
    }
    private record Mark(UUID player,Style style,int tick){}
    record Match(UUID partner,Reaction reaction){}
    private final Map<UUID,Mark> marks=new HashMap<>();
    private final Map<UUID,Integer> players=new HashMap<>(),targets=new HashMap<>();

    Match hit(int now,UUID victim,UUID caster,Style style,Predicate<UUID> available){
        if(players.getOrDefault(caster,0)>now||targets.getOrDefault(victim,0)>now)return null;
        Mark first=marks.get(victim);
        if(first==null||now-first.tick>40||first.player.equals(caster)||first.style==style||
                players.getOrDefault(first.player,0)>now||!available.test(first.player)){
            marks.put(victim,new Mark(caster,style,now));
            return null;
        }
        marks.remove(victim);
        players.put(first.player,now+200);
        players.put(caster,now+200);
        targets.put(victim,now+200);
        return new Match(first.player,Reaction.pair(first.style,style));
    }
    void expire(int now){
        marks.values().removeIf(mark->now-mark.tick>40);
        players.values().removeIf(until->until<=now);
        targets.values().removeIf(until->until<=now);
    }
    void leave(UUID player){marks.values().removeIf(mark->mark.player.equals(player));}
}
