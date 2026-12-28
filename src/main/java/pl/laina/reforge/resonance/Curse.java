package pl.laina.reforge.resonance;

/** A single voluntary pact per weapon. Evaluated at the moment of casting. */
enum Curse {
    NONE("Bez klątwy","", "Finał od 100%", "Bez dodatkowego kosztu"),
    BLOOD("Krwawy Pakt","pact_blood","Finał +20% mocy • limit mnożnika 1,50",
            "−4 HP za użycie, również przy chybieniu"),
    UNSTABLE("Niestabilność","pact_flux","Finał już przy 80% energii",
            "Po każdym finale o 3 s dłuższa blokada ładowania");

    final String name,model,benefit,cost;
    Curse(String name,String model,String benefit,String cost){
        this.name=name;this.model=model;this.benefit=benefit;this.cost=cost;
    }
    static Curse read(String name){
        for(var c:values())if(c.name().equals(name))return c;
        return NONE;
    }
    int threshold(){return this==UNSTABLE?80:100;}
    int lockout(int base){return base+(this==UNSTABLE?60:0);}
    record Cast(boolean allowed,double scale,int hp){}
    Cast plan(double base,double hp,boolean protectedByDebt){
        if(this!=BLOOD||base>=1.5)return new Cast(true,base,0);
        if(hp<=4||protectedByDebt)return new Cast(false,base,0);
        return new Cast(true,Math.min(1.5,base*1.2),4);
    }
}
