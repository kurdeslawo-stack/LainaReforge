package pl.laina.reforge.resonance;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.*;

final class Fx {
    static final Particle.DustOptions ICE=new Particle.DustOptions(Color.fromRGB(57,242,252),.84f);
    static final Particle.DustOptions GOLD=new Particle.DustOptions(Color.fromRGB(255,154,42),1.04f);
    static final Particle.DustOptions UV=new Particle.DustOptions(Color.fromRGB(146,70,255),.96f);
    static void dot(Location base,double x,double y,double z,Particle.DustOptions col){
        base.getWorld().spawnParticle(Particle.DUST,base.getX()+x,base.getY()+y,base.getZ()+z,1,0,0,0,0,col);
    }
    static void ring(Location o,double r,int n,Particle.DustOptions c){
        for(int i=0;i<n;i++)dot(o,r*Math.cos(i*Math.TAU/n),.08,r*Math.sin(i*Math.TAU/n),c);
    }
    static void speed(Player p,String source,double value){
        var att=p.getAttribute(Attribute.MOVEMENT_SPEED);
        if(att==null)return;
        var key=Relic.key(source);
        att.removeModifier(key);
        if(value>0)att.addTransientModifier(new AttributeModifier(key,value,AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        if(source.equals("lunge")){
            var support=att.getModifier(Relic.key("support"));
            if(support!=null&&value>0)att.removeModifier(support);
        }
    }
    static void path(Player p,Location start,boolean ready){
        Location pos=p.getLocation();
        for(int i=0;i<16;i++){
            double a=i*Math.PI/8+Bukkit.getCurrentTick()*.07;
            dot(start,2*Math.cos(a),.12,2*Math.sin(a),ready?GOLD:UV);
            dot(pos,.82*Math.sin(a),.2+.22*Math.sin(3*a),.82*Math.cos(a),ready?GOLD:ICE);
        }
    }
    static void orbit(Player p,boolean crown){
        Location l=p.getLocation();
        double t=Bukkit.getCurrentTick()*.082;
        for(int s:new int[]{-1,1}){
            double a=s*t;
            for(int j=0;j<4;j++){
                double r=.65+.06*j;
                dot(l,r*Math.sin(a),.14+.26*Math.cos(a*2)+.18*j,r*Math.cos(a),s>0?ICE:UV);
                a-=.13*s;
            }
        }
        if(!crown)return;
        double yaw=Math.toRadians(l.getYaw());
        for(int s:new int[]{-1,1}) for(int i=0;i<8;i++){
            double r=s*(.22+i*.139),b=.38+.05*i+.12*Math.sin(t);
            dot(l,r*Math.cos(yaw)+b*Math.sin(yaw),1.13+.16*i-.05*Math.sin(t+i),r*Math.sin(yaw)-b*Math.cos(yaw),i%3==0?GOLD:ICE);
        }
    }
    static void shatter(JavaPlugin plugin,Player p,Location hit){
        Vector side=p.getLocation().getDirection().crossProduct(new Vector(0,1,0));
        if(side.lengthSquared()<.001)side=new Vector(1,0,0);
        Vector right=side.normalize();
        World w=hit.getWorld();
        w.playSound(hit,Sound.ITEM_TRIDENT_THUNDER,.35f,1.8f);
        for(int n=0;n<8;n++){
            int step=n;
            Bukkit.getScheduler().runTaskLater(plugin,()->{
                if(!w.isChunkLoaded(hit.getBlockX()>>4,hit.getBlockZ()>>4))return;
                double t=step/7.;
                for(int s:new int[]{-1,1})for(int k=0;k<11;k++){
                    double a=(t-0.5)*2.65+.018*k;
                    double x=2.24*Math.sin(a);
                    Location at=hit.clone().add(right.clone().multiply(x)).add(0,s*x*.69+.14*Math.sin(k),0);
                    dot(at,0,.03*k,0,k%3==0?GOLD:s>0?ICE:UV);
                }
                for(int i=0;i<12;i++){
                    double a=Math.TAU*i/12+.36*t,r=2.1-.91*t;
                    dot(hit,r*Math.cos(a),t*2.7-1,r*Math.sin(a),i%3==0?GOLD:UV);
                }
                if(step==4){w.spawnParticle(Particle.END_ROD,hit,18,.24,.45,.24,.18);w.playSound(hit,Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE,.56f,1.5f);}
            },n+1L);
        }
    }
}
