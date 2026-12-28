package pl.laina.reforge.resonance;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import static org.bukkit.persistence.PersistentDataType.*;
import static pl.laina.reforge.resonance.Mastery.*;

/** Small, bounded item journal. No per-player history or entity IDs retained. */
final class WeaponJournal {
    private WeaponJournal(){}
    private static final NamespacedKey OWNER=Relic.key("first_wielder"), DATE=Relic.key("forged_on"),
        KILLS=Relic.key("victories"), BOSSES=Relic.key("boss_victories"), FINALS=Relic.key("finals_hit"),
        RECORD=Relic.key("best_final"), BONUS=Relic.key("skill_xp"), CARDS=Relic.key("daily_cards"),
        SWITCHED=Relic.key("respec_used");

    static ItemStack issue(ItemStack stack,String player){
        if(Tempering.weapon(Relic.read(stack)))stack.editMeta(m->{
            var data=m.getPersistentDataContainer();
            data.set(OWNER,STRING,player);
            data.set(DATE,STRING,LocalDate.now(ZONE).format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        });
        return stack;
    }
    static boolean switched(ItemStack stack){return stack.getPersistentDataContainer().has(SWITCHED);}
    static void lockPath(ItemStack stack){stack.editMeta(m->m.getPersistentDataContainer().set(SWITCHED,BYTE,(byte)1));}

    private static void add(PersistentDataContainer data,NamespacedKey key,int amount){
        int old=data.getOrDefault(key,INTEGER,0);
        data.set(key,INTEGER,Math.clamp((long)old+amount,0,Integer.MAX_VALUE));
    }
    static void victory(ItemStack stack,boolean boss){
        stack.editMeta(m->{
            var data=m.getPersistentDataContainer();
            add(data,KILLS,1);
            if(boss)add(data,BOSSES,1);
        });
    }
    static void finale(ItemStack stack,int targets){
        stack.editMeta(m->{
            var data=m.getPersistentDataContainer();
            if(targets==1)add(data,FINALS,1);
            if(targets>data.getOrDefault(RECORD,INTEGER,0))data.set(RECORD,INTEGER,targets);
        });
    }
    static Daily daily(ItemStack stack,WeaponRank.Style style){
        return Daily.read(today(),stack.getPersistentDataContainer().get(CARDS,INTEGER_ARRAY),style);
    }
    static void save(ItemStack stack,Daily daily,int bonus){
        stack.editMeta(m->{
            var data=m.getPersistentDataContainer();
            data.set(CARDS,INTEGER_ARRAY,daily.save());
            if(bonus>0)add(data,BONUS,bonus);
        });
    }
    static String[] lines(ItemStack stack,Tempering.Weapon w){
        var data=stack.getPersistentDataContainer();
        return new String[]{
            "Wykuto • "+data.getOrDefault(DATE,STRING,"nieznana data"),
            "Pierwszy właściciel • "+data.getOrDefault(OWNER,STRING,"brak zapisu"),
            "Pokonani • "+data.getOrDefault(KILLS,INTEGER,0)+"   w tym bossowie • "+data.getOrDefault(BOSSES,INTEGER,0),
            "Celne finały • "+data.getOrDefault(FINALS,INTEGER,0),
            "Rekord celów jednym finałem • "+data.getOrDefault(RECORD,INTEGER,0),
            "PD z wyzwań • "+data.getOrDefault(BONUS,INTEGER,0),
            "Numer • "+w.id().substring(0,Math.min(w.id().length(),8))
        };
    }
}
