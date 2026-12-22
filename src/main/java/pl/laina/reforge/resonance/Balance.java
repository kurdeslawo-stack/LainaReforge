package pl.laina.reforge.resonance;

final class Balance {
    static int workDelay(int base,int count){return count>=4?base/2:base;}
    static double implosion(int age,int power){
        return (14+Math.clamp(age,0,42)/3.)*(1+.025*Math.clamp(power,0,20));
    }
    static int vortexCooldown(int ez){return 160-(int)Math.round(4.8*Math.clamp(ez,0,10));}
    static double vortexRange(int ez){return 24*(1+.05*Math.clamp(ez,0,10));}
    static double bolt(int tier,boolean storm,boolean sniper,double offer){
        return (tier==1?11:storm?21:13)*offer+(sniper?8:0);
    }
    // A cast shares one raw damage allowance per victim, including delayed pulses and arcs.
    static double allowance(boolean pvp,boolean protectedMob,double hp,double factor){
        if(pvp)return 10;
        if(!protectedMob)return 80*factor;
        return Math.min(60,Math.min(44,hp*.05)*factor);
    }
    static double capacity(boolean full){return full?10:6;}
    static double multiplier(int active,double hp){
        return 1+(active==0?.1*Math.clamp((hp-.8)*5,0,1):active==1?.4*Math.clamp((.6-hp)*5,0,1):0);
    }
    static double bonus(double base){return Math.clamp(base*.6,0,9);}
    static double block(double remaining,double damage){return Math.max(0,Math.min(remaining,damage*.60));}
    static int hp(int count){return 1200+720*(Math.clamp(count,1,4)-1);}
    static boolean onMark(double dx,double dz){return Math.abs(dx)<=1.5 && Math.abs(dz)<=1.5;}
    static double width(int e){return 4+.2*Math.clamp(e,0,10);}
    static int duration(int m){return Math.clamp(80+16*m,80,160);}
    static int cooldown(int e){return 600-18*Math.clamp(e,0,10);}
}
