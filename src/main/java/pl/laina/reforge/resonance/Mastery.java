package pl.laina.reforge.resonance;

import java.time.*;
import static pl.laina.reforge.resonance.WeaponRank.*;

/** Permanent XP and independent once-per-day challenges. Dates belong to the item. */
final class Mastery {
    private Mastery(){}
    static final int CAP=1000;
    static final ZoneId ZONE=ZoneId.of("Europe/Warsaw");
    static int today(){return Math.toIntExact(LocalDate.now(ZONE).toEpochDay());}
    static int level(int xp){return Math.clamp(xp,0,CAP)/10;}
    static int add(int xp,int reward){return Math.clamp((long)xp+reward,0,CAP);}

    enum EnemyTier {
        NORMAL(1), ELITE(3), BOSS(15), RAID(25), EVENT(40);
        final int xp;
        EnemyTier(int xp){this.xp=xp;}
        boolean boss(){return this==BOSS||this==RAID||this==EVENT;}
        static EnemyTier classify(boolean boss,boolean elite,boolean raid,boolean event){
            if(event)return EVENT;
            if(raid)return RAID;
            if(boss)return BOSS;
            return elite?ELITE:NORMAL;
        }
    }
    enum Reward {
        EMBERS(5,"Iskry przy dobyciu"), NAME(10,"Kolor nazwy"), CHIME(15,"Dźwięk dobycia"),
        CONTACT(20,"Iskry trafienia"), TRAIL(25,"Złota smuga"), SEAL(30,"Pieczęć na broni"),
        TINT(40,"Barwa specjalizacji"), DRAW(50,"Animacja i /rezonans nazwa <tekst>"),
        CHORD(60,"Akord finału"), TWIN(70,"Podwójna smuga"), FALL(75,"Znak pokonania"),
        AURA(80,"Aura spoczynku"), CORONA(90,"Korona pełnej energii"), MASTER(100,"Model mistrza i tytuł");
        final int level;
        final String title;
        Reward(int level,String title){this.level=level;this.title=title;}
        String label(){return level+" • "+title;}
        static String next(int level){
            for(var reward:values())if(level<reward.level)return reward.label();
            return "✦ Mistrz Rezonansu • /rezonans nazwa <tekst>";
        }
    }
    enum Card {
        COMBO(10), TECHNIQUE(15), SPECIAL(25);
        final int xp;
        Card(int xp){this.xp=xp;}
        String label(Style style){
            return switch(this){
                case COMBO -> style.combo;
                case TECHNIQUE -> style.technique;
                case SPECIAL -> style.special;
            };
        }
        int goal(Style style){
            return switch(this){
                case COMBO -> style==Style.OSTRZE?10:6;
                case TECHNIQUE -> style==Style.KUSZA?6:3;
                case SPECIAL -> style==Style.KOSTUR?1:2;
            };
        }
    }
    record Daily(int day,int combos,int techniques,int specials) {
        static Daily read(int today,int[] saved,Style style){
            if(saved==null||saved.length!=4||saved[0]<today)return new Daily(today,0,0,0);
            return new Daily(saved[0],Math.clamp(saved[1],0,Card.COMBO.goal(style)),
                    Math.clamp(saved[2],0,Card.TECHNIQUE.goal(style)),Math.clamp(saved[3],0,Card.SPECIAL.goal(style)));
        }
        int[] save(){return new int[]{day,combos,techniques,specials};}
        int count(Card card){
            return switch(card){case COMBO -> combos;case TECHNIQUE -> techniques;case SPECIAL -> specials;};
        }
        int earned(Style style){
            int sum=0;
            for(var card:Card.values())if(count(card)==card.goal(style))sum+=card.xp;
            return sum;
        }
        Daily apply(Style style,Move move){
            return new Daily(day,Math.min(Card.COMBO.goal(style),combos+(move.combo()?1:0)),
                Math.min(Card.TECHNIQUE.goal(style),techniques+(move.technique()?1:0)),
                Math.min(Card.SPECIAL.goal(style),specials+(move.special()?1:0)));
        }
    }
}
