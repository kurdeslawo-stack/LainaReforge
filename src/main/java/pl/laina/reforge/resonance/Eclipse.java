package pl.laina.reforge.resonance;

import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.IntConsumer;
import org.bukkit.*;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.event.entity.*;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Fixed-duration display animations. Damage is resolved separately from the visuals. */
final class Eclipse implements Listener {
    private static final Color BLUE=Color.fromRGB(102,207,255);
    static final Particle.DustOptions STEEL=new Particle.DustOptions(Color.fromRGB(155,205,228),.55f);
    static final Particle.DustOptions ASH=new Particle.DustOptions(Color.fromRGB(245,179,93),.65f);
    static final Particle.DustOptions MIST=new Particle.DustOptions(Color.fromRGB(162,141,207),.59f);
    private final Forge forge;
    private final BiPredicate<Player,Entity> eligible;
    private final Map<UUID,Integer> shots=new HashMap<>();
    private final Set<UUID> reverse=new HashSet<>();
    private final Map<Display,Player> accents=new HashMap<>();
    private final Map<Display,Integer> displays=new HashMap<>();
    private final Set<Clip> clips=new LinkedHashSet<>();

    // The client animates the wings on the chest model. No position packets or passengers.
    void regalia(Player p){
        var inv=p.getInventory();
        var chest=inv.getChestplate();
        if(Relic.read(chest)!=Relic.PANCERZ)return;
        boolean visible=Forge.tester(p)&&!muted(p)&&!p.isDead()&&!p.isInvisible()
                &&p.getGameMode()!=GameMode.SPECTATOR&&Relic.full(p);
        var wanted=Relic.model(!visible?"egida":forge.debt.active(p)?"egida_debt":forge.ready(p,"wingFlash")?"egida_set":"egida_flash");
        var meta=chest.getItemMeta();
        var eq=meta.getEquippable();
        if(wanted.equals(eq.getModel()))return;
        eq.setModel(wanted);
        meta.setEquippable(eq);
        chest.setItemMeta(meta);
        inv.setChestplate(chest);
    }
    private record Clip(Player owner,World world,int start,int length,IntConsumer frame){}
    Eclipse(Forge forge,BiPredicate<Player,Entity> eligible){
        this.forge=forge;
        this.eligible=eligible;
    }
    void endRound(Player p){
        interrupt(p);
        UUID id=p.getUniqueId();
        shots.remove(id);volleys.remove(id);
        bolts.values().removeIf(b->{
            if(b.owner!=p)return false;
            if(!b.arrow.isInBlock())b.arrow.remove();
            return true;
        });
    }
    void interrupt(Player p){
        clips.removeIf(c->c.owner==p);
        accents.forEach((effect,owner)->{if(owner==p)effect.remove();});
    }
    void stop(){
        displays.keySet().forEach(Entity::remove);
        bolts.clear();volleys.clear();displays.clear();accents.clear();clips.clear();shots.clear();reverse.clear();
    }
    void tick(){
        trails();
        int now=forge.tick;
        displays.entrySet().removeIf(e->{
            if(e.getValue()>now&&e.getKey().isValid())return false;
            accents.remove(e.getKey());e.getKey().remove();return true;
        });
        if(clips.isEmpty())return;
        for(var clip:List.copyOf(clips)){
            int age=now-clip.start;
            if(age>=clip.length||!clip.owner.isOnline()||clip.owner.isDead()||clip.owner.getWorld()!=clip.world){
                clips.remove(clip);
            }else if(age>=0&&clips.contains(clip))clip.frame.accept(age);
        }
    }
    void run(Player p,int delay,int length,IntConsumer frame){
        clips.add(new Clip(p,p.getWorld(),forge.tick+delay,length,frame));
        if(delay==0)frame.accept(0);
    }
    private boolean muted(Player p){return forge.quiet.contains(p.getUniqueId());}
    @EventHandler public void quit(PlayerQuitEvent e){
        UUID id=e.getPlayer().getUniqueId();
        shots.remove(id);reverse.remove(id);volleys.remove(id);bolts.values().removeIf(b->b.owner==e.getPlayer());
        clips.removeIf(c->c.owner==e.getPlayer());
    }
    private static Quaternionf face(Player p){
        return new Quaternionf().rotateY((float)-Math.toRadians(p.getYaw())).rotateX((float)Math.toRadians(p.getPitch()));
    }
    static void pose(ItemDisplay d,Quaternionf q,double x,double y){
        if(d==null)return;
        d.setInterpolationDelay(0);
        d.setTransformation(new Transformation(new Vector3f(),q,new Vector3f((float)x,(float)y,.12f),new Quaternionf()));
    }
    ItemDisplay mesh(Location l,String sprite,int life,Quaternionf q,double width,double height){
        if(displays.size()>=96||!l.getWorld().isChunkLoaded(l.getBlockX()>>4,l.getBlockZ()>>4))return null;
        Location origin=l.clone();origin.setYaw(0);origin.setPitch(0);
        ItemStack item=new ItemStack(Material.PAPER);
        item.editMeta(m->m.setItemModel(Relic.model(sprite)));
        ItemDisplay d=l.getWorld().spawn(origin,ItemDisplay.class,v->{
            v.setItemStack(item);v.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            v.setBrightness(new Display.Brightness(15,15));v.setPersistent(false);
            v.setViewRange(.85f);v.setInvulnerable(true);v.setShadowRadius(0);
            v.setTeleportDuration(1);v.setInterpolationDuration(1);
            v.addScoreboardTag("laina_eclipse_fx");
            pose(v,q,width,height);
        });
        displays.put(d,forge.tick+life);
        return d;
    }
    // Each cue uses one short-lived model anchored at the impact point.
    void emblem(Player p,Location at,String model,int life,double diameter,boolean flat){
        if(muted(p)||!at.isChunkLoaded()||!at.getBlock().isPassable())return;
        Quaternionf tilt=flat?new Quaternionf().rotateX((float)Math.PI*.5f):new Quaternionf();
        ItemDisplay d=mesh(at,model,life,tilt,.05,.05);
        if(d==null)return;
        if(!flat)d.setBillboard(Display.Billboard.CENTER);
        accents.put(d,p);
        run(p,0,life,t->{
            if(!d.isValid())return;
            if(muted(p)){d.remove();return;}
            double fade=Math.min(1,Math.min((t+1)/4.,(life-t)/4.));
            double size=diameter*fade*(.93+.07*Math.sin(Math.PI*t/life));
            pose(d,new Quaternionf(tilt).rotateZ((float)(t*.046)),size,size);
        });
    }
    void debris(Player p,Location center){
        for(int i=0;i<8&&displays.size()<88;i++){
            double angle=i*Math.PI/4;
            Location base=center.clone().add(Math.cos(angle)*3,-.6,Math.sin(angle)*3);
            if(!base.isChunkLoaded()||!base.getBlock().isPassable())continue;
            var rock=base.getWorld().spawn(base,BlockDisplay.class,d->{
                d.setBlock(Material.DEEPSLATE.createBlockData());
                d.setPersistent(false);d.addScoreboardTag("laina_eclipse_fx");d.setTeleportDuration(3);
                var pose=d.getTransformation();pose.getScale().set(.19f+(float)Math.abs(Math.sin(angle))*.16f);
                pose.getLeftRotation().rotateXYZ(.5f,(float)angle,.4f);d.setTransformation(pose);
            });
            displays.put(rock,forge.tick+48);
            run(p,1,47,a->{
                if(a%3!=0||!rock.isValid())return;
                double r=3*(1-a/48.);
                rock.teleport(center.clone().add(r*Math.cos(angle+a*.065),2*Math.sin(Math.PI*a/48),r*Math.sin(angle+a*.065)));
            });
        }
    }
    void finishCue(Player p,Location at,Tempering.Weapon w){
        if(muted(p)||w.level()!=6)return;
        if(w.hunter()){
            for(int i=0;i<4;i++){
                double a=i*Math.PI*.5;
                Motion.streak(at.clone().add(1.25*Math.cos(a),.3,1.25*Math.sin(a)),at,Motion.HONEY,4);
            }
        }else{
            for(int i=0;i<8;i++){
                double a=i*Math.PI*.25;
                Motion.streak(at,at.clone().add(1.7*Math.cos(a),.28,1.7*Math.sin(a)),Motion.VIOLET,5);
            }
        }
    }
    void cut(Player p,Location center,int side,double width){
        if(muted(p))return;
        Location eye=p.getEyeLocation();
        run(p,0,3,t->{if(!muted(p))Motion.blade(center,eye,side,width,t);});
    }
    void confirmedSlash(Player p,Entity target){
        if(!Forge.tester(p)||!forge.ready(p,"cut")||muted(p))return;
        forge.cd(p,"cut",5);
        boolean right=reverse.add(p.getUniqueId());
        if(!right)reverse.remove(p.getUniqueId());
        Location at=target.getLocation().add(0,target.getHeight()*.6,0);
        Vector toward=p.getEyeLocation().toVector().subtract(at.toVector());
        if(toward.lengthSquared()>1)at.add(toward.normalize().multiply(Math.min(.55,target.getWidth()*.48)));
        if(Tempering.level(p)==1)Motion.sparks(at,p.getEyeLocation().getDirection(),3,true);
        else cut(p,at,right?1:-1,2.1);
        var held=Tempering.hand(p);
        if(held!=null&&held.mastery()>=25)held.trail(p.getEyeLocation(),at,4);
        at.getWorld().playSound(at,Sound.ENTITY_PLAYER_ATTACK_SWEEP,.38f,right?1.22f:.87f);
    }
    void contact(Player p,Entity mob,int stage){
        if(muted(p))return;
        Location l=mob.getLocation().add(0,mob.getHeight()*.6,0);
        if(stage==2)Motion.sparks(l,p.getEyeLocation().getDirection(),3,true);
        if(stage==2)l.getWorld().playSound(l,Sound.BLOCK_AMETHYST_BLOCK_CHIME,.35f,1.53f);
    }
    void nova(Player p,Entity mob,Location hit){
        // Resolve after the triggering damage event so it never modifies its own hit or sweep.
        var fired=Tempering.hand(p);
        run(p,1,1,a->spread(p,fired,hit,mob,4.3,8,6,false));
        forge.cd(p,"flare",0);
        forge.aegis.renew(p);
        if(!muted(p)){
            int level=Tempering.level(p);
            if(level>=4)emblem(p,hit.clone().add(0,1.35,0),"black_sun",10,1.02,false);
            hit.getWorld().spawnParticle(Particle.FLAME,hit,7,.2,.17,.2,.045);
            hit.getWorld().playSound(hit,Sound.BLOCK_ANVIL_LAND,.17f,1.74f);
        }
    }
    // Short, bounded traces. Leave the first metre clear in first person.
    void trace(Location from,Location to,Particle.DustOptions tint){
        Vector delta=to.toVector().subtract(from.toVector());
        double distance=delta.length();
        if(distance<.05)return;
        int n=(int)Math.clamp(Math.ceil(distance*2.7),3,44);
        for(int i=1;i<=n;i++){
            double t=i/(double)n;
            Fx.dot(from,delta.getX()*t,delta.getY()*t,delta.getZ()*t,tint);
        }
    }
    void lightning(Player p,Location bottom,double length){
        if(muted(p))return;
        if(!bottom.isChunkLoaded())return;
        double height=Math.min(length,4.2);
        var roof=bottom.getWorld().rayTraceBlocks(bottom,new Vector(0,1,0),height,FluidCollisionMode.NEVER,true);
        if(roof!=null)height=roof.getHitPosition().distance(bottom.toVector());
        Location prev=bottom.clone().add(0,height,0);
        var random=java.util.concurrent.ThreadLocalRandom.current();
        for(int i=1;i<=6;i++){
            double t=i/6.,r=.28*Math.sin(t*Math.PI);
            Location next=bottom.clone().add(r*random.nextDouble(-1,1),height*(1-t),r*random.nextDouble(-1,1));
            trace(prev,next,STEEL);
            if(i==3)trace(next,next.clone().add(.34,-.42,.23),STEEL);
            prev=next;
        }
        Motion.sparks(bottom,new Vector(0,1,0),5,false);
    }
    void storm(Player p,Location center){
        if(muted(p)||!center.isChunkLoaded())return;
        var world=center.getWorld();
        var roof=world.rayTraceBlocks(center,new Vector(0,1,0),5,FluidCollisionMode.NEVER,true);
        double h=roof==null?5:roof.getHitPosition().distance(center.toVector());
        if(h>.65){
            var fork=mesh(center.clone().add(0,h*.5,0),"fork",5,new Quaternionf(),1.08,h);
            if(fork!=null){
                fork.setBillboard(Display.Billboard.VERTICAL);
                accents.put(fork,p);
                run(p,1,4,t->pose(fork,new Quaternionf(),1.08-.27*t,h));
            }
        }
        Motion.sparks(center,new Vector(0,1,0),6,false);
        world.playSound(center,Sound.ITEM_TRIDENT_THUNDER,.48f,1.34f);
    }
    void arc(Location from,Location to){
        Vector delta=to.toVector().subtract(from.toVector());
        if(delta.lengthSquared()<.12)return;
        Vector normal=new Vector(-delta.getZ(),0,delta.getX());
        if(normal.lengthSquared()<.001)normal=new Vector(1,0,0);
        normal.normalize();
        Location last=from;
        int n=(int)Math.clamp(Math.ceil(delta.length()/1.4),3,9);
        for(int i=1;i<=n;i++){
            double t=i/(double)n;
            double offset=i==n?0:Math.sin(t*Math.PI)*(i%2==0?.14:-.14);
            Location next=from.clone().add(delta.clone().multiply(t)).add(normal.clone().multiply(offset));
            Motion.streak(last,next,BLUE,2);
            Fx.dot(next,0,0,0,STEEL);
            last=next;
        }
    }
    void spiral(Player p,Location at,int age,int duration,double radius,boolean linked,int tier){
        if(age%2!=0||muted(p))return;
        double remaining=Math.clamp(1.-age/(double)duration,0,1);
        if(age<=2&&tier>=3)Motion.rim(at,radius,MIST);
        for(int arm=0;arm<2;arm++){
            double a=arm*Math.PI+age*.13+age*age*.003;
            double r=.16+Math.min(radius*.35,2)*remaining;
            Location start=at.clone().add(Math.cos(a)*r,-.32*remaining,Math.sin(a)*r);
            Location end=at.clone().add(Math.cos(a+.78)*r*.77,.09,Math.sin(a+.78)*r*.77);
            Motion.streak(start,end,linked&&arm==0?Motion.HONEY:Motion.VIOLET,3);
        }
    }
    void collapse(Player p,Location at,boolean linked){
        if(muted(p))return;
        at.getWorld().playSound(at,Sound.BLOCK_END_PORTAL_FRAME_FILL,.42f,.78f);
        for(int i=0;i<10;i++){
            double a=i*Math.TAU/10;
            Location start=at.clone().add(Math.cos(a)*1.5,.4*Math.sin(a*3),Math.sin(a)*1.5);
            Motion.streak(start,at,linked?Motion.HONEY:Motion.VIOLET,4);
        }
    }
    void beam(Player p,Location to){
        if(muted(p))return;
        Location eye=p.getEyeLocation();
        if(eye.distanceSquared(to)>1.44){
            double yaw=Math.toRadians(eye.getYaw());
            Location hand=eye.clone().add(eye.getDirection().multiply(1.05))
                .add(-.29*Math.cos(yaw),-.21,-.29*Math.sin(yaw));
            Motion.streak(hand,to,Motion.VIOLET,3);
        }
        Fx.dot(to,0,0,0,MIST);
    }
    private void portal(Player p,Location l,double diameter,int ticks,boolean flat){
        Quaternionf basis=flat?new Quaternionf().rotateX((float)Math.PI*.5f):face(p);
        ItemDisplay gate=mesh(l,"gate",ticks,basis,.25,.25);
        run(p,0,ticks,a->{
            double t=(a+.5)/ticks;
            double d=diameter*Math.min(1,Math.sin(t*Math.PI)*2.15);
            pose(gate,new Quaternionf(basis).rotateZ((float)(t*2.39)),d,d);
        });
    }
    void defend(Player p,boolean counter){
        Location at=p.getLocation().add(0,.82,0);
        if(counter)run(p,1,1,a->splash(p,at,null,4.5,16,6,true));
        if(muted(p))return;
        if(Relic.full(p))forge.cd(p,"wingFlash",14);
        for(int side:new int[]{-1,1}){
            Quaternionf tilt=new Quaternionf().rotateY((float)-Math.toRadians(p.getYaw())).rotateZ(side*.52f).rotateX(1.57f);
            var halo=mesh(at,"rift_disc",10,tilt,.25,.25);
            run(p,1,9,a->{
                if(halo==null||!halo.isValid())return;
                Location center=p.getLocation().add(0,.95+side*(a-4)*.14,0);
                center.setYaw(0);center.setPitch(0);halo.teleport(center);
                double size=2.6*Math.sin(Math.PI*(a+1)/11);
                pose(halo,new Quaternionf(tilt).rotateZ(side*a*.22f),size,size);
            });
        }
        Location front=p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(.77)).subtract(0,.26,0);
        portal(p,front,.93,9,false);
        run(p,0,9,a->{
            double t=(a+1)/9.;
            double y=.28+1.93*t;
            double radius=1.08*Math.sqrt(1-t*t);
            Fx.ring(p.getLocation().add(0,y,0),radius,18,a%2==0?Fx.ICE:Fx.GOLD);
        });
        at.getWorld().playSound(at,Sound.ITEM_SHIELD_BLOCK,.83f,1.42f);
        at.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,front,22,.55,.49,.25,.13);
        if(counter){
            portal(p,at.clone().subtract(0,.74,0),5.4,14,true);
            at.getWorld().playSound(at,Sound.ENTITY_WARDEN_SONIC_BOOM,.55f,1.4f);
            run(p,0,10,a->Fx.ring(at,.5+a*.44,32,a%2==0?Fx.ICE:Fx.GOLD));
        }
    }

    void demo(Player p,Location spot){
        cut(p,spot,1,3.2);
        run(p,18,1,a->storm(p,spot));
        run(p,36,22,t->spiral(p,spot,t,22,3,false,3));
        run(p,58,1,t->collapse(p,spot,false));
    }

    @EventHandler(priority=EventPriority.HIGH)
    public void use(PlayerInteractEvent e){
        if(e.getHand()!=EquipmentSlot.HAND||!e.getAction().isRightClick())return;
        if(e.getClickedBlock()!=null&&e.getClickedBlock().getType().isInteractable()&&
                e.getClickedBlock().getState() instanceof org.bukkit.inventory.InventoryHolder)return;
        if(fire(e.getPlayer()))e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void useEntity(PlayerInteractEntityEvent e){
        if(e.getHand()==EquipmentSlot.HAND&&(e.getRightClicked() instanceof Enemy||forge.duel.opponents(e.getPlayer(),e.getRightClicked()))&&fire(e.getPlayer()))e.setCancelled(true);
    }
    private boolean fire(Player p){
        if(!Forge.tester(p)||p.getGameMode()==GameMode.SPECTATOR)return false;
        ItemStack held=p.getInventory().getItemInMainHand();
        Relic r=Relic.read(held);
        if(r==Relic.KOSTUR)return forge.rift.cast(p);
        if(r!=Relic.OSTRZE)return false;
        if(Tempering.level(p)<3){Forge.hud(p,"Fala ognia • wymaga III poziomu");return true;}
        if(!forge.ready(p,"flare")){
            if(forge.ready(p,"flareInput"))forge.cooling(p,"flare");
            return true;
        }
        forge.cd(p,"flare",100);forge.cd(p,"flareInput",5);
        Location eye=p.getEyeLocation();
        p.swingMainHand();
        if(!muted(p))p.getWorld().playSound(eye,Sound.ENTITY_BLAZE_SHOOT,.43f,1.35f);
        p.sendActionBar(Relic.line("✦  ROZŁAM  •  5 s",0xffad31));
        fly(p,eye,eye.getDirection(),p.isSneaking());
        forge.ascension.fissure(p,eye,eye.getDirection());
        return true;
    }
    private static final class Volley {
        final int tick,charge;
        final Tempering.Weapon weapon;
        final Location start;
        boolean spent,heart,sniper;
        int streak;
        double power=1;
        Volley(int tick,int charge,Tempering.Weapon weapon,Location start){
            this.tick=tick;this.charge=charge;this.weapon=weapon;this.start=start;
        }
    }
    private static final class Bolt {
        final AbstractArrow arrow;
        final Player owner;
        final Volley volley;
        Location previous;
        boolean bounced;
        Bolt(AbstractArrow arrow,Player owner,Volley volley){
            this.arrow=arrow;this.owner=owner;this.volley=volley;previous=arrow.getLocation();
        }
    }
    private final Map<UUID,Volley> volleys=new HashMap<>();
    private final Map<UUID,Bolt> bolts=new HashMap<>();

    // Group delayed multishot projectiles within the same pull.
    // Vanilla handles pulling, stored ammunition, trajectory, pickups and crystal explosions.
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void launch(EntityShootBowEvent event){
        if(!(event.getEntity() instanceof Player p)||!Forge.tester(p)||p.getGameMode()==GameMode.SPECTATOR
                ||Relic.read(event.getBow())!=Relic.KUSZA||!(event.getProjectile() instanceof AbstractArrow arrow))return;
        UUID id=p.getUniqueId();
        Volley volley=volleys.get(id);
        var weapon=Tempering.read(event.getBow());
        if(weapon==null)return;
        if(volley==null||forge.tick-volley.tick>3||!volley.weapon.id().equals(weapon.id())){
            if(volley==null||!volley.weapon.id().equals(weapon.id()))shots.remove(id);
            int charge=weapon.level()<2?1:shots.merge(id,1,(a,b)->(a+1)%3);
            int streak=volley!=null&&volley.weapon.id().equals(weapon.id())&&forge.tick-volley.tick<160?volley.streak:0;
            volley=new Volley(forge.tick,charge,weapon,p.getLocation());
            volley.streak=streak;
            volley.heart=Artifacts.equipped(p,weapon);
            volley.sniper=forge.artifacts.snipe(p,weapon);
            if(charge==0)volley.power=forge.artifacts.offer(p,weapon);
            volleys.put(id,volley);
            boolean big=charge==0;
            if(weapon.level()>=2)Forge.hud(p,big?"⚡  OKO CYKLONU  ⚡":charge==2?"◆ ◆ ◇   NASTĘPNY BEŁT • BURZA":"◆ ◇ ◇   SERCE BURZY");
            if(!muted(p)&&weapon.level()>=2){
                if(charge==2)p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.47f,1.8f);
                if(big)p.playSound(p.getLocation(),Sound.ITEM_CROSSBOW_SHOOT,.58f,.72f);
            }
        }
        bolts.put(arrow.getUniqueId(),new Bolt(arrow,p,volley));
    }
    private void trails(){
        if(bolts.isEmpty())return;
        bolts.values().removeIf(b->{
            var arrow=b.arrow;
            int age=forge.tick-b.volley.tick;
            if(age>200||arrow.isDead()||!arrow.isValid()||arrow.isInBlock()||
                    !b.owner.isOnline()||b.owner.getWorld()!=arrow.getWorld())return true;
            if(age>0&&age<=32&&!muted(b.owner)){
                var at=arrow.getLocation();
                Location last=b.previous;
                b.previous=at;
                if(last.getWorld()!=at.getWorld()||last.distanceSquared(at)>64)return false;
                Vector step=at.toVector().subtract(last.toVector());
                if(step.lengthSquared()>.06){
                    boolean charged=b.bounced||b.volley.charge==0||b.volley.sniper;
                    if(b.volley.weapon.mastery()>=25)b.volley.weapon.trail(last,at,charged?3:2);
                    else if(b.volley.weapon.level()>=2)Motion.streak(last,at,charged?Motion.SILVER:BLUE,charged?3:2);
                    if(age>1)Fx.dot(at,-step.getX()*.33,-step.getY()*.33,-step.getZ()*.33,STEEL);
                }
            }
            return false;
        });
    }
    private Bolt bolt(Entity entity){
        Bolt b=bolts.get(entity.getUniqueId());
        return b!=null&&b.owner.equals(b.arrow.getShooter())&&b.owner.getWorld()==entity.getWorld()
                &&Forge.tester(b.owner)&&b.owner.getGameMode()!=GameMode.SPECTATOR?b:null;
    }
    @EventHandler(priority=EventPriority.LOW,ignoreCancelled=true)
    public void power(EntityDamageByEntityEvent e){
        Bolt b=bolt(e.getDamager());
        if(b==null||e.getEntity() instanceof EnderCrystal)return;
        if(!(e.getEntity() instanceof LivingEntity mob)||!eligible.test(b.owner,mob)){
            e.setCancelled(true);return;
        }
        if(!b.volley.spent&&e.getDamage()>0){
            double damage=Balance.bolt(b.volley.weapon.level(),b.bounced||b.volley.charge==0,b.volley.sniper,b.volley.power);
            e.setDamage(mob instanceof Player?Math.min(10,damage*.55):damage);
        }
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void impact(EntityDamageByEntityEvent e){
        Bolt b=bolt(e.getDamager());
        if(b==null||b.volley.spent)return;
        Player p=b.owner;
        if(e.getEntity() instanceof EnderCrystal crystal){
            b.volley.spent=true;
            if(b.volley.weapon.level()>=2&&!muted(p))lightning(p,crystal.getLocation(),4);
            return;
        }
        if(e.getFinalDamage()<=0||!(e.getEntity() instanceof LivingEntity mob)||!eligible.test(p,mob))return;
        b.volley.spent=true;
        boolean big=b.bounced||b.volley.charge==0;
        var weapon=b.volley.weapon;
        int tier=weapon.level();
        if(tier>=3&&++b.volley.streak>=3){
            b.volley.streak=0;
            run(p,1,1,a->reload(p,weapon));
        }
        double distance=b.volley.start.distanceSquared(mob.getLocation());
        forge.progress.hit(p,weapon,mob,WeaponRank.Move.bolt(b.volley.charge==0,distance,b.bounced));
        if(tier<2)return;
        forge.artifacts.bolt(p,mob,weapon,big,b.volley.heart,b.volley.sniper,e.getDamage());
        if(tier>=3)forge.ascension.arrow(p,mob,big,weapon);
        if(!big&&tier>=3&&b.volley.charge==2)
            emblem(p,mob.getLocation().add(0,mob.getHeight()+.48,0),"gate",10,tier>=4?1.04:.75,true);
        Location hit=mob.getLocation().add(0,mob.getHeight()*.55,0);
        run(p,1,1,a->{
            forge.rift.link(p,mob);
            if(big)forge.aegis.renew(p);
            discharge(p,weapon,hit,mob,big);
        });
        if(big&&tier>=3)run(p,14,1,k->{
            if(!mob.isValid()||mob.getWorld()!=hit.getWorld()||mob.getLocation().distanceSquared(hit)>25||!mob.hasLineOfSight(hit))return;
            secondary(p,weapon,mob,5);
            if(!muted(p))Motion.sparks(mob.getEyeLocation(),new Vector(0,-1,0),3,false);
        });
    }
    private void reload(Player p,Tempering.Weapon fired){
        var now=Tempering.hand(p);
        var inv=p.getInventory();
        if(now==null||!now.id().equals(fired.id())||!Forge.tester(p)||p.isDead()||p.isHandRaised())return;
        var stack=inv.getItemInMainHand();
        if(!(stack.getItemMeta() instanceof org.bukkit.inventory.meta.CrossbowMeta meta)||meta.hasChargedProjectiles())return;
        int slot=inv.first(Material.ARROW);
        boolean creative=p.getGameMode()==GameMode.CREATIVE;
        if(!creative&&(slot<0||!inv.getItem(slot).isSimilar(new ItemStack(Material.ARROW))))return;
        int count=stack.containsEnchantment(org.bukkit.enchantments.Enchantment.MULTISHOT)?3:1;
        for(int i=0;i<count;i++)meta.addChargedProjectile(new ItemStack(Material.ARROW));
        if(!stack.setItemMeta(meta))return;
        if(!creative){
            ItemStack ammo=inv.getItem(slot);
            if(ammo.getAmount()==1)inv.setItem(slot,null);
            else ammo.setAmount(ammo.getAmount()-1);
        }
        Forge.hud(p,"⚡ Trzy trafienia • kusza gotowa");
        p.playSound(p.getLocation(),Sound.ITEM_CROSSBOW_LOADING_END,.65f,1.45f);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void ground(ProjectileHitEvent e){
        if(e.getHitBlock()==null)return;
        Bolt b=bolt(e.getEntity());
        if(b==null||b.volley.spent)return;
        if(!b.bounced&&b.volley.weapon.level()>=3&&e.getHitBlockFace()!=null&&e.getHitBlockFace().getModY()==0){
            Vector n=e.getHitBlockFace().getDirection(),v=b.arrow.getVelocity();
            var point=v.lengthSquared()<.01?null:e.getHitBlock().rayTrace(b.arrow.getLocation(),v,6,FluidCollisionMode.NEVER);
            if(point!=null&&v.dot(n)<-.08){
                Location origin=point.getHitPosition().toLocation(b.owner.getWorld()).add(n.clone().multiply(.12));
                Vector reflected=v.clone().subtract(n.clone().multiply(2*v.dot(n))).multiply(.82);
                if(origin.isChunkLoaded()&&origin.getBlock().isPassable()){
                    var copy=(AbstractArrow)b.arrow.copy(origin);
                    copy.setShooter(b.owner);copy.setVelocity(reflected);
                    b.arrow.remove();bolts.remove(b.arrow.getUniqueId());
                    var rebound=new Bolt(copy,b.owner,b.volley);
                    rebound.bounced=true;
                    bolts.put(copy.getUniqueId(),rebound);
                    if(!muted(b.owner))Motion.sparks(origin,n,6,false);
                    return;
                }
            }
        }
        b.volley.streak=0;
        b.volley.spent=true;
        if(!muted(b.owner)&&e.getHitBlockFace()!=null){
            Vector normal=e.getHitBlockFace().getDirection();
            Location at=b.arrow.getLocation().add(normal.clone().multiply(.025));
            at.getWorld().spawnParticle(Particle.BLOCK,at,6,.06,.06,.06,.04,e.getHitBlock().getBlockData());
            if(b.volley.charge==0)Motion.sparks(at,normal,4,false);
        }
        if(b.volley.weapon.level()<2)return;
        Location at=e.getEntity().getLocation();
        run(b.owner,1,1,a->{
            if(b.arrow.isValid()&&b.arrow.isInBlock())discharge(b.owner,b.volley.weapon,b.arrow.getLocation(),null,b.volley.charge==0);
            else if(!muted(b.owner))at.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,at,8,.15,.15,.15,.02);
        });
    }
    private void discharge(Player p,Tempering.Weapon weapon,Location hit,LivingEntity mob,boolean big){
        spread(p,weapon,hit,mob,big?5:3.5,big?10:5,big?6:2,true);
        if(muted(p))return;
        if(big)storm(p,hit);
        else hit.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,hit,3,.1,.1,.1,.04);
    }

    private void fly(Player p,Location start,Vector dir,boolean vertical){
        var weapon=Tempering.hand(p);
        final double speed=1.8;
        final int steps=10;
        final Location pos=start.clone();
        final Quaternionf basis=face(p);
        // Keep the travelling slash confined to the actual right-click projectile.
        final ItemDisplay blade=muted(p)?null:mesh(start.clone().add(dir.clone().multiply(1.25)),
                "solar_arc",steps+1,new Quaternionf(basis).rotateZ(vertical?1.57f:.33f),2.3,1.05);
        Vector side=new Vector(Math.cos(Math.toRadians(start.getYaw())),0,Math.sin(Math.toRadians(start.getYaw())));
        run(p,1,steps,new IntConsumer(){
            boolean done;
            final Set<UUID> pierced=new HashSet<>();
            int hits,missionHits;
            double power;
            @Override public void accept(int a){
                if(done)return;
                World w=pos.getWorld();
                Location end=pos.clone().add(dir.clone().multiply(speed));
                if(!w.isChunkLoaded(end.getBlockX()>>4,end.getBlockZ()>>4)){
                    done=true;if(blade!=null)blade.remove();return;
                }
                var collision=w.rayTrace(pos,dir,speed,FluidCollisionMode.NEVER,true,.52,
                    e->e instanceof LivingEntity&&e!=p&&!pierced.contains(e.getUniqueId())&&eligible.test(p,e));
                double dist=collision==null?speed:collision.getHitPosition().distance(pos.toVector());
                pos.add(dir.clone().multiply(dist));
                if(blade!=null&&blade.isValid()){
                    blade.teleport(pos.clone().setDirection(new Vector(0,0,1)));
                    pose(blade,new Quaternionf(basis).rotateZ(vertical?1.57f:(float)(.33-.061*a)),2.65+.08*a,1.23);
                }
                if(!muted(p)){
                    for(int sign:new int[]{-1,1}){
                        var edge=vertical?pos.clone().add(0,sign*.91,0):pos.clone().add(side.clone().multiply(sign*.86)).add(0,sign*(.33-.061*a),0);
                        Motion.streak(edge,edge.clone().subtract(dir.clone().multiply(.72)),Motion.HONEY,3);
                    }
                }
                if(collision==null&&a<steps-1)return;
                LivingEntity primary=collision!=null&&collision.getHitEntity() instanceof LivingEntity m?m:null;
                if(power==0)power=forge.artifacts.offer(p,weapon);
                if(primary!=null){
                    pierced.add(primary.getUniqueId());
                    if(strike(p,primary,(hits==0?16:9)*power)){
                        ignite(p,primary,60);
                        if(++hits==1){
                            forge.artifacts.echo(p,weapon,primary.getEyeLocation(),List.of(primary),16*power);
                            if(weapon!=null&&weapon.level()>=5)forge.ascension.gain(p,10);
                            var timers=forge.timers.get(p.getUniqueId());
                            if(timers!=null)timers.computeIfPresent("flare",(k,v)->Math.max(forge.tick,v-30));
                        }
                        if(forge.progress.mark(p,weapon,primary,WeaponRank.Move.SECONDARY))missionHits++;
                        forge.rift.link(p,primary);
                    }
                    if(vertical&&pierced.size()<4&&a<steps-1)return;
                }
                done=true;
                if(blade!=null)blade.remove();
                Location center=pos.clone().subtract(dir.clone().multiply(.11));
                if(!vertical){
                    var splashHits=splash(p,center,primary,3.25,8*power,5,false,40);
                    for(var m:splashHits)if(forge.progress.mark(p,weapon,m,WeaponRank.Move.SECONDARY))missionHits++;
                }
                if(missionHits>0)forge.progress.perform(p,weapon,WeaponRank.Move.wave(missionHits,vertical));
                if(!muted(p)){
                    Motion.sparks(center,dir.clone().multiply(-1),9,true);
                    if(collision!=null&&collision.getHitBlock()!=null)
                        w.spawnParticle(Particle.BLOCK,center,7,.13,.1,.13,.06,collision.getHitBlock().getBlockData());
                    w.playSound(center,Sound.ENTITY_PLAYER_ATTACK_SWEEP,.47f,.7f);
                }
            }
        });
    }
    private void splash(Player p,Location loc,Entity primary,double range,double damage,int limit,boolean electric){
        splash(p,loc,primary,range,damage,limit,electric,0);
    }
    private void ignite(Player p,LivingEntity target,int ticks){
        if(!target.isDead()&&eligible.test(p,target)&&target.getFireTicks()<ticks)target.setFireTicks(ticks);
    }
    private List<LivingEntity> splash(Player p,Location loc,Entity primary,double range,double damage,int limit,boolean electric,int burn){
        List<LivingEntity> hits=new ArrayList<>();
        loc.getNearbyLivingEntities(range).stream().filter(m->m!=primary&&eligible.test(p,m)
                &&m.getLocation().distanceSquared(loc)<=range*range&&m.hasLineOfSight(loc))
            .sorted(Comparator.comparingDouble(m->m.getLocation().distanceSquared(loc))).limit(limit).forEach(m->{
                if(electric&&!muted(p))arc(loc,m.getEyeLocation());
                if(strike(p,m,damage)){
                    hits.add(m);
                    if(burn>0)ignite(p,m,burn);
                }
            });
        return hits;
    }
    private void spread(Player p,Tempering.Weapon fired,Location at,Entity primary,double range,double damage,int limit,boolean electric){
        for(var mob:splash(p,at,primary,range,damage,limit,electric,0))
            forge.progress.mark(p,fired,mob,WeaponRank.Move.SECONDARY);
    }
    boolean secondary(Player p,Tempering.Weapon fired,LivingEntity target,double damage){
        if(!strike(p,target,damage))return false;
        forge.progress.mark(p,fired,target,WeaponRank.Move.SECONDARY);
        return true;
    }
    boolean strike(Player p,LivingEntity target,double damage){
        if(target instanceof Player)damage=Math.min(6,damage*.45);
        else if(Ascension.protectedMob(target))damage=Math.min(18,damage*.7);
        return abilityDamage(p,target,damage);
    }
    // Paper reports these synchronous player-sourced hits as ENTITY_ATTACK too.
    private Player casting;
    boolean casting(Player player){return casting==player;}
    boolean abilityDamage(Player p,LivingEntity target,double damage){
        if(!eligible.test(p,target)||!Forge.tester(p)||p.getGameMode()==GameMode.SPECTATOR)return false;
        double hp=target.getHealth();
        var source=DamageSource.builder(DamageType.ARROW).withDirectEntity(p).withCausingEntity(p).build();
        Player previous=casting;
        casting=p;
        try{target.damage(damage,source);}
        finally{casting=previous;}
        if(target.getHealth()>=hp)return false;
        if(Relic.read(p.getInventory().getHelmet())==Relic.HELM&&forge.ready(p,"scan")){
            forge.cd(p,"scan",9);
            if(displays.size()<96&&!muted(p)){
                Location above=target.getLocation().add(0,target.getHeight()+.71,0);
                String text=String.format(Locale.ROOT,"−%.1f    •    %.1f HP",hp-target.getHealth(),target.getHealth());
                var label=above.getWorld().spawn(above,TextDisplay.class,d->{
                    d.text(Relic.line(text,0x93faff));d.setBillboard(Display.Billboard.CENTER);
                    d.setPersistent(false);d.setShadowed(true);d.setTeleportDuration(9);
                    d.addScoreboardTag("laina_eclipse_fx");
                });
                displays.put(label,forge.tick+19);
                run(p,1,1,a->label.teleport(above.clone().add(0,.55,0)));
            }
        }
        return true;
    }
}
