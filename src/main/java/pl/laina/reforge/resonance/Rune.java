package pl.laina.reforge.resonance;

import java.util.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

enum Rune {
    ECHO("Echo","20% na drugie trafienie za 50% mocy"),
    REVENGE("Zemsta","Pęknięcie Egidy daje 15% energii od V"),
    OVERLOAD("Przeciążenie","Limit 150% • do +50% mocy finału od V"),
    OFFERING("Ofiara","−2 HP za +25% mocy • wymaga ponad 2 HP"),
    ETERNITY("Wieczność","Zabójstwo skraca odnowienie o 1 s");

    final String title,info;
    Rune(String title,String info){this.title=title;this.info=info;}
    int bit(){return 1<<ordinal();}
    boolean in(int flags){return (flags&bit())!=0;}
    static int flags(ItemStack item,String key){
        return item.getPersistentDataContainer().getOrDefault(Relic.key(key),PersistentDataType.INTEGER,0)&31;
    }
    static int active(ItemStack item){
        int bits=flags(item,"sockets")&flags(item,"unlocked");
        return Integer.bitCount(bits)>2?0:bits;
    }
    static int toggle(int flags,Rune r){
        int next=flags^r.bit();
        return Integer.bitCount(next)>2?flags:next;
    }
    static String label(int flags){
        var names=new StringJoiner(" • ");
        for(Rune r:values())if(r.in(flags))names.add(r.title);
        return flags==0?"Runy • 0 / 2":names.toString();
    }
    static double scale(int energy){return Math.clamp(energy,100,150)/100.;}
}
