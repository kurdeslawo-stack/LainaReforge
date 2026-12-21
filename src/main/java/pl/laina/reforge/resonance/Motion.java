package pl.laina.reforge.resonance;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.*;
import org.bukkit.util.Vector;

/** Short client-side trails and debris sampled from the actual impact surface. */
final class Motion {
    private Motion(){}
    static final Color SILVER=Color.fromRGB(182,207,219);
    static final Color VIOLET=Color.fromRGB(153,137,190);
    static final Color HONEY=Color.fromRGB(244,184,100);

    static void streak(Location from,Location to,Color color,int ticks){
        if(from.getWorld()!=to.getWorld()||!from.isChunkLoaded()||!to.isChunkLoaded())return;
        double d=from.distanceSquared(to);
        if(d<.003||d>1600)return;
        from.getWorld().spawnParticle(Particle.TRAIL,from,1,0,0,0,0,new Particle.Trail(to,color,ticks));
    }
    static void sparks(Location point,Vector direction,int count,boolean hot){
        if(!point.isChunkLoaded())return;
        var rng=ThreadLocalRandom.current();
        var axis=direction.clone();
        if(axis.lengthSquared()>.0001)axis.normalize();
        for(int i=0;i<count;i++){
            double speed=rng.nextDouble(.055,.185);
            double x=speed*axis.getX()+rng.nextDouble(-.045,.045);
            double y=speed*axis.getY()+rng.nextDouble(.025,.12);
            double z=speed*axis.getZ()+rng.nextDouble(-.045,.045);
            Particle type=hot?(i%3==0?Particle.SMALL_FLAME:Particle.CRIT):Particle.ELECTRIC_SPARK;
            point.getWorld().spawnParticle(type,point,0,x,y,z,1.);
        }
    }
    static Location floor(Location at){
        if(!at.isChunkLoaded())return null;
        var hit=at.getWorld().rayTraceBlocks(at.clone().add(0,.35,0),new Vector(0,-1,0),3.6,FluidCollisionMode.NEVER,true);
        return hit==null?null:hit.getHitPosition().toLocation(at.getWorld()).add(0,.045,0);
    }
    static void chips(Location at,int count){
        if(!at.isChunkLoaded())return;
        var block=at.clone().subtract(0,.1,0).getBlock();
        if(!block.getType().isSolid())return;
        at.getWorld().spawnParticle(Particle.BLOCK,at,count,.13,.025,.13,.065,block.getBlockData());
    }
    static void rim(Location at,double radius,Particle.DustOptions tint){
        Location base=floor(at);
        if(base==null)return;
        // Interrupted dashes keep the ground visible, even where two wells overlap.
        for(int i=0;i<12;i++){
            double a=i*Math.TAU/12;
            for(int j=-1;j<=1;j++){
                double angle=a+j*.19/radius;
                Fx.dot(base,Math.cos(angle)*radius,.04,Math.sin(angle)*radius,tint);
            }
        }
    }
    static void blade(Location center,Location eye,int side,double width,int frame){
        Vector forward=center.toVector().subtract(eye.toVector());
        if(forward.lengthSquared()<.04)return;
        forward.normalize();
        double yaw=Math.toRadians(eye.getYaw());
        Vector right=new Vector(Math.cos(yaw),0,Math.sin(yaw));
        Vector up=forward.clone().crossProduct(right);
        if(up.lengthSquared()<.01)return;
        up.normalize();
        Vector axis=up.multiply(-.43).add(right.multiply(.9*side)).normalize();
        for(int i=0;i<6;i++){
            double time=(frame*6+i)/17.;
            double u=Math.sin((time-.5)*Math.PI);
            var point=center.clone().add(axis.clone().multiply(width*.5*u))
                    .subtract(forward.clone().multiply(width*.23*u*u));
            if(point.distanceSquared(eye)<.64)continue;
            Fx.dot(point,0,0,0,Eclipse.ASH);
            if(i%2==0){
                double length=.035+Math.sin(time*Math.PI)*width*.115;
                streak(point,point.clone().subtract(forward.clone().multiply(length)),HONEY,3);
            }
        }
        if(frame==1)sparks(center,axis,4,true);
    }
}
