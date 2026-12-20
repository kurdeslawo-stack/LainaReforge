package pl.laina.reforge.resonance;

final class Balance {
    static int workDelay(int base,int count){return count>=4?base/2:base;}
    static double implosion(int age,int power){
        return 20+Math.clamp(age,0,42)/3.+Math.clamp(power,0,20)*.4;
    }
    static int vortexCooldown(int ez){return 160-4*Math.clamp(ez,0,10);}
    static double capacity(boolean full){return full?10:6;}
    static double multiplier(int active,double hp){
        return 1+(active==0?.1*Math.clamp((hp-.8)*5,0,1):active==1?.4*Math.clamp((.6-hp)*5,0,1):0);
    }
    static double bonus(double base){return Math.clamp(base*1.5,0,24);}
    static double block(double remaining,double damage){return Math.max(0,Math.min(remaining,damage*.60));}
    static int hp(int count){return 1200+720*(Math.clamp(count,1,4)-1);}
    static boolean onMark(double dx,double dz){return Math.abs(dx)<=1.5 && Math.abs(dz)<=1.5;}
    static double width(int e){return 4+.2*Math.clamp(e,0,10);}
    static int duration(int m){return Math.clamp(80+16*m,80,160);}
    static int cooldown(int e){return 600-18*Math.clamp(e,0,10);}
}
