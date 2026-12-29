package pl.laina.reforge.resonance;

/** Immutable state of a single serial. No Bukkit dependency, including migrations. */
record WeaponRank(Style style, int level, int points, Path path) {
    enum Path { NONE, HUNTER, REAPER }
    enum Style {
        OSTRZE(25,20,8,"Próba ostrza", "Zaćmienie • trzeci pełny cios",
                "Jedna fala w 3 wrogów", "Przebij 2 wrogów • Shift + PPM"),
        KUSZA(20,15,8,"Próba celności", "Traf trzecim bełtem",
                "Traf z min. 12 bloków", "Traf po odbiciu od ściany"),
        KOSTUR(20,15,8,"Próba grawitacji", "Traf implozją wiru",
                "Pełny wir (2,1 s) w 3 wrogów", "Oddaj pocisk • Shift + LPM");

        private final int[] goals;
        final String trial, combo, technique, special;
        Style(int kills,int combos,int techniques,String trial,String combo,String technique,String special){
            this.goals=new int[]{kills,combos,techniques,3,3,0};
            this.trial=trial;
            this.combo=combo;
            this.technique=technique;
            this.special=special;
        }
        String hunt(){
            return switch(this){
                case OSTRZE -> "Traf bossa trzecim ciosem";
                case KUSZA -> "Traf bossa z 12+ bloków lub rykoszetem";
                case KOSTUR -> "Traf bossa pełnym wirem (2,1 s)";
            };
        }
        String trialStep(int step){
            return switch(step){
                case 0 -> this==KUSZA?technique:combo;
                case 1 -> switch(this){
                    case OSTRZE -> "Traf falą 3 cele lub przebij 2";
                    case KUSZA -> special;
                    case KOSTUR -> "Pełny wir w 3 cele lub oddaj pocisk";
                };
                case 2 -> "Traf finałem • 100% i Shift + F";
                default -> "Wybierz specjalizację u kowala";
            };
        }
    }

    /** One successful attack can satisfy multiple daily cards but only one mission step. */
    record Move(boolean opening, boolean combo, boolean technique, boolean special, boolean hunt, boolean finale) {
        static final Move BASIC = new Move(true,false,false,false,false,false);
        static final Move SECONDARY = new Move(false,false,false,false,false,false);
        static final Move RETURN = new Move(false,false,false,true,false,false);
        static final Move FINISH = new Move(false,false,false,false,false,true);
        static Move cut(boolean third){return new Move(true,third,false,false,third,false);}
        static Move wave(int hits,boolean vertical){
            return new Move(false,false,hits>=3,vertical&&hits>=2,false,false);
        }
        static Move bolt(boolean third,double distanceSquared,boolean bounced){
            boolean far=distanceSquared>=144;
            return new Move(distanceSquared>=64,third,far,bounced,far||bounced,false);
        }
        static Move implosion(int age,int hits){
            boolean full=age>=42;
            return new Move(false,hits>0,full&&hits>=3,false,full&&hits>0,false);
        }
    }

    static final int PURCHASE=384, SCHEMA=3;
    private static final int[] V1={8,4,6,10,3,0}, V2={25,30,10,3,3,0};
    private static final int[] COSTS={32,64,128,256,416,0};

    WeaponRank {
        if(style==null||level<1||level>6||points<0||points>style.goals[level-1]
                ||path==null||(level==6)!=(path!=Path.NONE))
            throw new IllegalArgumentException("Invalid weapon rank");
    }
    static WeaponRank start(Style style){return new WeaponRank(style,1,0,Path.NONE);}
    static WeaponRank legacy(Style style){return new WeaponRank(style,5,0,Path.NONE);}

    static WeaponRank restore(Style style,int version,int level,int points,Path path){
        if(version==SCHEMA)return new WeaponRank(style,level,points,path);
        if(version<1||version>SCHEMA||level<1||level>6)throw new IllegalArgumentException("Unknown weapon format");
        int before=(version==1?V1:V2)[level-1], goal=style.goals[level-1];
        if(points<0||points>before)throw new IllegalArgumentException("Invalid mission");
        // Preserve completed missions exactly. A partial mission never completes by migration alone.
        int scaled=points==before?goal:Math.min(goal-1,(points*goal+before-1)/before);
        return new WeaponRank(style,level,scaled,path);
    }
    static int sockets(int level){return level<3?0:level==3?1:2;}
    int goal(){return style.goals[level-1];}
    int price(){return COSTS[level-1];}
    boolean ready(){return level<6&&points==goal();}
    String objective(){
        if(ready())return level==5?style.trialStep(3):"Misja wykonana • /rezonans ulepsz";
        return switch(level){
            case 1 -> switch(style){
                case OSTRZE -> "Pokonaj potwory pełnym cięciem";
                case KUSZA -> "Pokonaj potwory z min. 8 bloków";
                case KOSTUR -> "Pokonaj potwory impulsem • LPM";
            };
            case 2 -> style.combo;
            case 3 -> style==Style.KUSZA&&points>=5?style.special:style.technique;
            case 4 -> style.hunt();
            case 5 -> style.trialStep(points);
            default -> path==Path.HUNTER?"Łowca • finał na bossów i elity":"Żniwiarz • finał na grupy";
        };
    }
    private WeaponRank step(boolean success){
        return success&&!ready()&&level<6?new WeaponRank(style,level,points+1,path):this;
    }
    WeaponRank kill(boolean boss,boolean qualified){
        return step(qualified&&(level==1||level==4&&boss));
    }
    WeaponRank perform(Move move,boolean trialActive){
        return step(switch(level){
            case 2 -> move.combo;
            case 3 -> style==Style.KUSZA&&points>=5?move.special:move.technique;
            case 5 -> trialActive&&switch(points){
                case 0 -> style==Style.KUSZA?move.technique:move.combo;
                case 1 -> move.special||style!=Style.KUSZA&&move.technique;
                case 2 -> move.finale;
                default -> false;
            };
            default -> false;
        });
    }
    WeaponRank advance(Path choice){
        if(!ready())throw new IllegalStateException("Mission incomplete");
        return new WeaponRank(style,level+1,0,choice);
    }
    boolean canSwitch(int xp,boolean used){return level==6&&!used&&xp>=0&&xp<100;}
    WeaponRank switchPath(int xp,boolean used){
        if(!canSwitch(xp,used))throw new IllegalStateException("Path locked");
        return new WeaponRank(style,6,0,path==Path.HUNTER?Path.REAPER:Path.HUNTER);
    }
    double ultimate(double base,boolean boss,boolean elite){
        if(boss)return path==Path.HUNTER?base*1.25:base;
        if(elite)return path==Path.HUNTER?base*1.10:base;
        return path==Path.REAPER?base*1.15:base;
    }
}
