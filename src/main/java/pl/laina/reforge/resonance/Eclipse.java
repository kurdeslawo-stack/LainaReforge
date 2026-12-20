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
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Fixed-duration display animations. Damage is resolved separately from the visuals. */
final class Eclipse implements Listener {
    private static final Particle.DustOptions EMBER=new Particle.DustOptions(Color.fromRGB(253,63,18),1.25f);
    private static final Particle.DustOptions CORE=new Particle.DustOptions(Color.fromRGB(255,235,143),1.1f);
    private final Forge forge;
    private final BiPredicate<Player,Entity> eligible;
    private final Map<UUID,Integer> shots=new HashMap<>();
    private final Set<UUID> reverse=new HashSet<>();
    private final Map<Display,Integer> displays=new HashMap<>();
    private final List<Clip> clips=new ArrayList<>();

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
    void stop(){
        displays.keySet().forEach(Entity::remove);
        displays.clear();clips.clear();shots.clear();reverse.clear();
    }
    void tick(){
        int now=forge.tick;
        displays.entrySet().removeIf(e->{
            if(e.getValue()>now&&e.getKey().isValid())return false;
            e.getKey().remove();return true;
        });
        if(clips.isEmpty())return;
        for(var clip:List.copyOf(clips)){
            int age=now-clip.start;
            if(age>=clip.length||!clip.owner.isOnline()||clip.owner.isDead()||clip.owner.getWorld()!=clip.world){
                clips.remove(clip);
            }else if(age>=0)clip.frame.accept(age);
        }
    }
    private void run(Player p,int delay,int length,IntConsumer frame){
        clips.add(new Clip(p,p.getWorld(),forge.tick+delay,length,frame));
        if(delay==0)frame.accept(0);
    }
    private boolean muted(Player p){return forge.quiet.contains(p.getUniqueId());}
    @EventHandler public void quit(PlayerQuitEvent e){
        UUID id=e.getPlayer().getUniqueId();
        shots.remove(id);reverse.remove(id);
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
    private void cut(Player p,Location center,int side,double size,int life){
        Quaternionf view=face(p);
        ItemDisplay blade=mesh(center,"solar_arc",life,new Quaternionf(view).rotateZ(side*.69f),size*.25,.42);
        run(p,1,life-1,a->{
            double t=(a+1.)/life;
            double radius=size*(.35+.7*Math.sin(t*2.35));
            pose(blade,new Quaternionf(view).rotateZ((float)(side*(.78-1.42*t))),radius,
                    radius*(.1+.63*Math.sin(t*Math.PI)));
        });
    }
    void confirmedSlash(Player p){
        if(!Forge.tester(p)||!forge.ready(p,"cut")||muted(p))return;
        forge.cd(p,"cut",5);
        boolean right=reverse.add(p.getUniqueId());
        if(!right)reverse.remove(p.getUniqueId());
        int side=right?1:-1;
        Location l=p.getEyeLocation();
        Vector forward=l.getDirection();
        Vector lateral=new Vector(Math.cos(Math.toRadians(l.getYaw())),0,Math.sin(Math.toRadians(l.getYaw())));
        Location at=l.clone().add(forward.clone().multiply(2.18)).subtract(0,.35,0);
        cut(p,at,side,3.8,8);
        at.getWorld().playSound(at,Sound.ENTITY_PLAYER_ATTACK_SWEEP,.68f,right?1.32f:.87f);
        at.getWorld().playSound(at,Sound.ITEM_TRIDENT_RIPTIDE_1,.23f,1.81f);
        run(p,0,5,a->{
            for(int j=0;j<5;j++){
                double angle=((a*5+j)/24.-.5)*2.65;
                Location point=l.clone().add(forward.clone().multiply(1.86*Math.cos(angle)))
                    .add(lateral.clone().multiply(side*1.78*Math.sin(angle))).add(0,.64*Math.sin(angle)-.27,0);
                Fx.dot(point,0,0,0,CORE);
                Fx.dot(point,0,-.10,0,EMBER);
            }
        });
    }
    void contact(Player p,Entity mob,int stage){
        if(muted(p))return;
        Location l=mob.getLocation().add(0,mob.getHeight()*.6,0);
        l.getWorld().spawnParticle(Particle.FLAME,l,11,.17,.22,.17,.085);
        l.getWorld().spawnParticle(Particle.CRIT,l,9,.24,.25,.24,.31);
        l.getWorld().playSound(l,Sound.BLOCK_AMETHYST_BLOCK_CHIME,.83f,.77f+.46f*stage);
        if(stage==2)l.getWorld().playSound(l,Sound.BLOCK_RESPAWN_ANCHOR_CHARGE,.58f,1.5f);
    }
    void nova(Player p,Entity mob,Location hit){
        // Resolve after the triggering damage event so it never modifies its own hit or sweep.
        run(p,1,1,a->splash(p,hit,mob,4.3,14,6,false));
        forge.cd(p,"flare",0);
        forge.aegis.renew(p);
        if(!muted(p))sun(p,hit);
    }
    private void sun(Player p,Location hit){
        World w=hit.getWorld();
        Location high=hit.clone().add(0,1.82,0);
        Quaternionf q=face(p);
        ItemDisplay star=mesh(high,"black_sun",20,q,.44,.44);
        w.playSound(hit,Sound.ENTITY_WARDEN_SONIC_CHARGE,.7f,1.72f);
        w.playSound(hit,Sound.BLOCK_END_PORTAL_FRAME_FILL,.79f,.69f);
        run(p,0,20,a->{
            double t=a/19.;
            double diameter=.21+3.68*Math.pow(Math.sin(Math.PI*t),.64);
            pose(star,new Quaternionf(q).rotateZ((float)(2.1*t)),diameter,diameter);
            if(a<13){
                for(int i=0;i<8;i++){
                    double rad=i*Math.TAU/8+3.1*t;
                    Fx.dot(high,(2.3-3*t)*Math.sin(rad),-1.8+2.6*t,(2.3-3*t)*Math.cos(rad),i%2==0?CORE:EMBER);
                }
            }
            if(a==8){
                cut(p,hit,1,5.75,10);cut(p,hit,-1,5.75,10);
                w.playSound(hit,Sound.ENTITY_GENERIC_EXPLODE,.91f,.66f);
                w.playSound(hit,Sound.BLOCK_ANVIL_LAND,.26f,1.86f);
                w.spawnParticle(Particle.FLAME,hit,42,.35,.3,.35,.22);
                w.spawnParticle(Particle.LAVA,hit,13,.4,.4,.4);
            }
            if(a>=9&&a%2==1)Fx.ring(hit.clone().subtract(0,.74,0),(a-8)*.385,34,a%4==1?EMBER:CORE);
        });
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
    private void lightning(Player p,Location bottom,double length){
        Location mid=bottom.clone().add(0,length*.5,0);
        var q=new Quaternionf().rotateY((float)-Math.toRadians(p.getYaw()));
        var bolt=mesh(mid,"fork",7,q,1.4,length);
        run(p,1,6,a->pose(bolt,q,a%2==0?1.63: .55,length));
        for(int i=0;i<15;i++)Fx.dot(bottom,.17*Math.sin(i*1.6),length*i/15,.12*Math.cos(i),Fx.ICE);
        bottom.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,bottom,11,.23,.14,.23,.19);
    }
    private void storm(Player p,Location center){
        World world=center.getWorld();
        portal(p,center.clone().add(0,3.8,0),5.5,23,true);
        portal(p,center.clone().subtract(0,1.1,0),3.7,19,true);
        world.playSound(center,Sound.ITEM_TRIDENT_THUNDER,.65f,1.45f);
        run(p,0,19,a->{
            if(a%3==0){
                double k=a*Math.TAU/18;
                Location ground=a==0||a==18?center:center.clone().add(1.87*Math.cos(k),0,1.87*Math.sin(k));
                lightning(p,ground,3.9);
                world.playSound(ground,Sound.ENTITY_FIREWORK_ROCKET_BLAST,.36f,1.04f+a*.04f);
            }
            if(a%2==0)Fx.ring(center,1+.18*a,28,a%4==0?Fx.UV:Fx.ICE);
        });
    }
    ItemDisplay riftMesh(Player p,Location at,boolean flat){
        var rotation=flat?new Quaternionf().rotateX(1.31f):face(p);
        return mesh(at,flat?"rift_disc":"rift_core",46,rotation,.35,.35);
    }
    void spiral(Player p,ItemDisplay core,ItemDisplay disc,Location at,int age,boolean linked){
        double r=Math.min(1,age/7.)*Math.min(1,(44-age)/9.);
        double diameter=r*(linked?2.45:1.75);
        pose(core,face(p).rotateZ(age*.145f),diameter,diameter);
        pose(disc,new Quaternionf().rotateX(1.27f).rotateY((float)(.27*Math.sin(age*.12)))
                .rotateZ(-age*.19f),r*6.4,r*6.4);
        for(int i=0;i<12;i++){
            double t=((age+i*3)%18)/18.;
            double a=age*.28+i*Math.TAU/3+t*2;
            double radius=(1-t)*4.6;
            Fx.dot(at,radius*Math.cos(a),Math.sin(i+age*.16)*radius*.32,radius*Math.sin(a),
                    linked?Fx.GOLD:i%2==0?Fx.UV:Fx.ICE);
        }
    }
    void collapse(Player p,Location at,boolean linked){
        at.getWorld().playSound(at,Sound.ENTITY_WARDEN_SONIC_BOOM,.75f,.63f);
        if(muted(p))return;
        var ring=mesh(at,"rift_disc",10,face(p),.45,.45);
        run(p,0,10,a->{
            pose(ring,face(p).rotateZ(a*.21f),.5+a*.55,.5+a*.55);
            Fx.ring(at,.5+a*.47,28,linked?Fx.GOLD:Fx.UV);
        });
        if(linked){cut(p,at,1,5,10);cut(p,at,-1,5,10);}
    }
    void beam(Player p,Location to){
        Location from=p.getEyeLocation().subtract(0,.22,0);
        Vector v=to.toVector().subtract(from.toVector());
        int n=(int)Math.clamp(v.length()*4,8,74);
        Vector side=new Vector(-v.getZ(),0,v.getX());
        if(side.lengthSquared()>.001)side.normalize();
        for(int i=1;i<=n;i++){
            double t=(double)i/n;
            Location l=from.clone().add(v.clone().multiply(t));
            double r=.14*Math.sin(t*Math.PI);
            Fx.dot(l,0,0,0,Fx.ICE);
            Fx.dot(l,r*Math.cos(i*.58)*side.getX(),r*Math.sin(i*.58),r*Math.cos(i*.58)*side.getZ(),Fx.UV);
        }
        var mark=mesh(to,"rift_disc",7,face(p),1.35,1.35);
        run(p,1,6,a->pose(mark,face(p).rotateZ(a*.35f),1.5-a*.22,1.5-a*.22));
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
        sun(p,spot);
        run(p,27,1,a->storm(p,spot));
        run(p,55,1,a->{
            cut(p,spot,-1,5.1,13);cut(p,spot,1,5.1,13);
            spot.getWorld().playSound(spot,Sound.ENTITY_WARDEN_SONIC_BOOM,.61f,1.53f);
        });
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
        if(e.getHand()==EquipmentSlot.HAND&&e.getRightClicked() instanceof Enemy&&fire(e.getPlayer()))e.setCancelled(true);
    }
    private boolean fire(Player p){
        if(!Forge.tester(p)||p.getGameMode()==GameMode.SPECTATOR)return false;
        ItemStack held=p.getInventory().getItemInMainHand();
        Relic r=Relic.read(held);
        if(r==Relic.KOSTUR)return forge.rift.cast(p);
        boolean sword=r==Relic.OSTRZE;
        if(!sword&&r!=Relic.KUSZA)return false;
        // A pre-upgrade crossbow can still have a real arrow or firework inside.
        if(!sword&&held.getItemMeta() instanceof CrossbowMeta m&&m.hasChargedProjectiles())return false;
        String id=sword?"flare":"tempest";
        if(!forge.ready(p,id)){
            if(sword&&forge.ready(p,"flareInput"))forge.cooling(p,id);
            return true;
        }
        forge.cd(p,id,sword?100:16);
        if(sword)forge.cd(p,"flareInput",5);
        Location eye=p.getEyeLocation();
        Vector forward=eye.getDirection();
        Location muzzle=eye.clone().add(forward.clone().multiply(1.48)).add(0,-.16,0);
        int charge=sword?0:shots.merge(p.getUniqueId(),1,(a,b)->(a+1)%3);
        boolean big=!sword&&charge==0;
        if(!sword){
            held.editMeta(meta->meta.setItemModel(Relic.model(charge==2?"kotwica":"kusza")));
            if(p.getGameMode()!=GameMode.CREATIVE)p.damageItemStack(EquipmentSlot.HAND,1);
            p.swingMainHand();
            p.getWorld().playSound(eye,Sound.ITEM_CROSSBOW_SHOOT,.88f,big?.72f:1.55f);
            p.getWorld().playSound(eye,Sound.ENTITY_GUARDIAN_ATTACK,.21f,1.9f);
            Forge.hud(p,big?"⚡  OKO CYKLONU  ⚡":charge==2?"◆ ◆ ◇   NASTĘPNY STRZAŁ • BURZA":"◆ ◇ ◇   SERCE BURZY");
            if(!muted(p))portal(p,muzzle,big?2.45:1.26,9,false);
        }else{
            p.swingMainHand();
            p.getWorld().playSound(eye,Sound.ENTITY_BLAZE_SHOOT,1,.71f);
            p.getWorld().playSound(eye,Sound.ITEM_TRIDENT_RIPTIDE_3,.74f,1.27f);
            p.sendActionBar(Relic.line("✦  ROZŁAM  •  5 s",0xffad31));
        }
        fly(p,eye,forward,sword,big);
        return true;
    }
    private void fly(Player p,Location start,Vector dir,boolean sword,boolean big){
        final double speed=sword?1.8:4;
        final int steps=sword?10:12;
        final Quaternionf basis=face(p);
        final Location pos=start.clone();
        final ItemDisplay blade=sword&&!muted(p)?mesh(start.clone().add(dir.clone().multiply(1.5)),"solar_arc",steps+1,basis,2.7,.9):null;
        run(p,1,steps,new IntConsumer(){
            boolean done;
            @Override public void accept(int a){
                if(done)return;
                World w=pos.getWorld();
                Location end=pos.clone().add(dir.clone().multiply(speed));
                if(!w.isChunkLoaded(end.getBlockX()>>4,end.getBlockZ()>>4)){
                    done=true;if(blade!=null)blade.remove();return;
                }
                var collision=w.rayTrace(pos,dir,speed,FluidCollisionMode.NEVER,true,sword?.52:.16,
                    e->e instanceof LivingEntity&&e!=p&&eligible.test(p,e));
                double dist=collision==null?speed:collision.getHitPosition().distance(pos.toVector());
                if(!muted(p)){
                    Vector side=new Vector(dir.getZ(),0,-dir.getX());
                    for(double k=.1;k<=dist;k+=.2){
                        double phi=(a*speed+k)*3.65;
                        Location v=pos.clone().add(dir.clone().multiply(k));
                        double r=sword?.28:big?.22:.11;
                        Fx.dot(v,0,0,0,sword?CORE:Fx.ICE);
                        Fx.dot(v,r*side.getX()*Math.sin(phi),r*Math.cos(phi),r*side.getZ()*Math.sin(phi),sword?EMBER:Fx.UV);
                    }
                }
                pos.add(dir.clone().multiply(dist));
                if(blade!=null){
                    blade.teleport(pos.clone().setDirection(new Vector(0,0,1)));
                    pose(blade,new Quaternionf(basis).rotateZ((float)(.49-.1*a)),3.45+.13*a,1.74);
                }
                if(collision==null&&a<steps-1)return;
                done=true;if(blade!=null)blade.remove();
                LivingEntity primary=collision!=null&&collision.getHitEntity() instanceof LivingEntity m?m:null;
                if(primary!=null&&strike(p,primary,sword?22:big?34:18)){
                    forge.rift.link(p,primary);
                    if(big){
                        forge.aegis.renew(p);
                        Location echo=primary.getLocation();
                        run(p,14,1,k->{
                            if(!primary.isValid()||primary.getWorld()!=echo.getWorld()||
                                    primary.getLocation().distanceSquared(echo)>25||!primary.hasLineOfSight(echo.clone().add(0,.6,0)))return;
                            strike(p,primary,10);
                            if(!muted(p))lightning(p,primary.getLocation(),3.4);
                        });
                    }
                }
                Location center=pos.clone().subtract(dir.clone().multiply(.11));
                if(sword){
                    splash(p,center,primary,3.25,12,5,false);
                    if(!muted(p)){
                        cut(p,center,-1,4.2,9);
                        w.spawnParticle(Particle.FLAME,center,28,.32,.44,.32,.16);
                        w.playSound(center,Sound.ENTITY_GENERIC_EXPLODE,.52f,1.38f);
                    }
                }else if(big){
                    splash(p,center,primary,5,16,6,true);
                    if(!muted(p))storm(p,center);
                }else{
                    splash(p,center,primary,3.5,8,2,true);
                    if(!muted(p)){
                        lightning(p,center,2.7);
                        w.playSound(center,Sound.BLOCK_AMETHYST_BLOCK_BREAK,.85f,1.3f);
                    }
                }
            }
        });
    }
    private void splash(Player p,Location loc,Entity primary,double range,double damage,int limit,boolean electric){
        loc.getNearbyLivingEntities(range).stream().filter(m->m!=primary&&eligible.test(p,m)
                &&m.getLocation().distanceSquared(loc)<=range*range&&m.hasLineOfSight(loc))
            .sorted(Comparator.comparingDouble(m->m.getLocation().distanceSquared(loc))).limit(limit).forEach(m->{
                if(electric&&!muted(p)){
                    Vector v=m.getEyeLocation().subtract(loc).toVector();
                    for(int i=1;i<17;i++){
                        double t=i/17.;
                        Fx.dot(loc,v.getX()*t,v.getY()*t+.18*Math.sin(i*2),v.getZ()*t,i%2==0?Fx.ICE:Fx.UV);
                    }
                }
                strike(p,m,damage);
            });
    }
    boolean strike(Player p,LivingEntity target,double damage){
        if(!eligible.test(p,target)||!Forge.tester(p)||p.getGameMode()==GameMode.SPECTATOR)return false;
        double hp=target.getHealth();
        var source=DamageSource.builder(DamageType.ARROW).withDirectEntity(p).withCausingEntity(p).build();
        target.damage(damage,source);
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
