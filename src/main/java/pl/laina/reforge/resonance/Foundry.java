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

import org.bukkit.boss.*;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.Block;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.joml.Quaternionf;

final class Foundry implements Listener {
    static final String WORLD="laina_odlewnia_v03";
    final Forge forge;
    final Map<UUID,Location> returns=new LinkedHashMap<>();
    final Set<UUID> credit=new HashSet<>();
    final List<Entity> props=new ArrayList<>(),adds=new ArrayList<>();
    final BossBar bar=Bukkit.createBossBar("Odlewnik",BarColor.YELLOW,BarStyle.SEGMENTED_10);
    final int[][] marks={{0,-8},{-8,0},{8,0}};
    World world;
    Husk boss;
    Player target,victim,student;
    Location stamp,oldStamp;
    BlockDisplay hammer;
    boolean running,shield,flawless;
    int phase,elapsed,round,melee,until,intercepts,actions,course;
    double max,hp;
    Foundry(Forge f){forge=f;}
    Location at(double x,double y,double z){return new Location(world,x+.5,96+y,z+.5);}
    Block block(int x,int y,int z){return world.getBlockAt(x,96+y,z);}
    void put(int x,int y,int z,Material mat){block(x,y,z).setType(mat,false);}
    void prepare(){
        if(world!=null)return;
        World existing=Bukkit.getWorld(WORLD);
        if(existing!=null&&!existing.getPersistentDataContainer().has(Relic.key("foundry")))throw new IllegalStateException("Zajęta nazwa świata");
        if(existing==null){
            world=new WorldCreator(WORLD).generator(new ChunkGenerator(){}).generateStructures(false).createWorld();
            Objects.requireNonNull(world);
        } else world=existing;
        world.getPersistentDataContainer().set(Relic.key("foundry"),PersistentDataType.BYTE,(byte)1);
        world.setGameRule(GameRule.DO_MOB_SPAWNING,false);
        world.setGameRule(GameRule.KEEP_INVENTORY,true);
        world.setGameRule(GameRule.MOB_GRIEFING,false);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE,false);
        world.setTime(17900);world.setStorm(false);
        for(int x=-13;x<=13;x++)for(int z=-13;z<=13;z++){
            int r=Math.max(Math.abs(x),Math.abs(z));
            boolean wall=r==13,post=Math.abs(Math.abs(x)-8)<=1&&Math.abs(Math.abs(z)-8)<=1;
            double radius=Math.hypot(x,z);
            Material tile=Math.abs(radius-5)<.44||Math.abs(radius-10)<.44?Material.CUT_COPPER:
                    x==0||z==0?Material.POLISHED_BLACKSTONE:((x+z)&1)==0?Material.DEEPSLATE_TILES:Material.DEEPSLATE_BRICKS;
            put(x,-1,z,Math.abs(radius-3)<.45?Material.OCHRE_FROGLIGHT:tile);
            if(wall||post){
                boolean buttress=post||(Math.abs(x)==13?z:x)%4==0;
                int height=post?6:buttress?9:5;
                for(int y=0;y<height;y++)put(x,y,z,y==height-1||y==0?Material.CHISELED_COPPER:
                    buttress&&y==2?Material.PEARLESCENT_FROGLIGHT:y==4?Material.CUT_COPPER:Material.POLISHED_BLACKSTONE_BRICKS);
                if(buttress&&wall)put(x,height,z,Material.SOUL_LANTERN);
            }
        }
        for(int x=20;x<=44;x++)for(int z=-10;z<=10;z++){
            put(x,-1,z,(x+z)%4==0?Material.CUT_COPPER:Material.DEEPSLATE_TILES);
            if(x==20||x==44||Math.abs(z)==10)for(int y=0;y<4;y++)put(x,y,z,y==2?Material.OCHRE_FROGLIGHT:Material.POLISHED_BLACKSTONE);
        }
        for(int i=0;i<3;i++)paint(i,Material.WAXED_OXIDIZED_CUT_COPPER);
        world.setSpawnLocation(at(0,0,10));
        forge.plugin.getLogger().info("FOUNDRY_WORLD_READY "+world.getName());
    }
    void paint(int i,Material m){
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)put(marks[i][0]+x,-1,marks[i][1]+z,m);
    }
    void enter(Player p){
        if(running||student!=null||returns.size()>=4){p.sendMessage("§cSala zajęta.");return;}
        prepare();
        Location origin=p.getLocation();
        Location to=at(0,0,6);to.setYaw(180);
        if(p.teleport(to)){
            returns.putIfAbsent(p.getUniqueId(),origin);
            p.sendMessage("§6✦ Odlewnia Ciszy §7• Zbierz ekipę, potem §f/rezonans start§7. Wyjście §f/rezonans wyjdz");
            p.sendMessage("§bBoss • podążaj za strzałkami. Sparing • obaj wpiszcie /rezonans pvp.");
        }
    }
    List<Player> party(){
        return returns.keySet().stream().map(Bukkit::getPlayer).filter(Objects::nonNull).filter(p->p.isOnline()&&p.getWorld()==world&&!p.isDead()).toList();
    }
    void leave(Player p){
        if(forge.duel.joined(p))forge.duel.end(null);
        Location origin=returns.remove(p.getUniqueId());bar.removePlayer(p);
        if(origin!=null&&p.getWorld()==world&&!p.teleport(origin))returns.put(p.getUniqueId(),origin);
        if(returns.isEmpty()||student==p)clear();
    }
    @EventHandler public void quit(PlayerQuitEvent e){
        if(returns.containsKey(e.getPlayer().getUniqueId()))leave(e.getPlayer());
    }
    @EventHandler public void join(PlayerJoinEvent e){
        Player p=e.getPlayer();
        if(p.getWorld().getName().equals(WORLD))Bukkit.getScheduler().runTaskLater(forge.plugin,()->{
            if(p.isOnline()&&p.getWorld().getName().equals(WORLD)&&!returns.containsKey(p.getUniqueId()))
                p.teleport(Bukkit.getWorlds().getFirst().getSpawnLocation());
        },40);
    }
    @EventHandler public void changed(PlayerChangedWorldEvent e){
        if(e.getFrom()==world&&returns.containsKey(e.getPlayer().getUniqueId()))leave(e.getPlayer());
    }
    @EventHandler public void destroy(BlockBreakEvent e){if(e.getBlock().getWorld()==world)e.setCancelled(true);}
    @EventHandler public void place(BlockPlaceEvent e){if(e.getBlock().getWorld()==world)e.setCancelled(true);}
    @EventHandler public void natural(CreatureSpawnEvent e){
        if(e.getLocation().getWorld()==world&&e.getSpawnReason()!=CreatureSpawnEvent.SpawnReason.CUSTOM)e.setCancelled(true);
    }
    void begin(Player p){
        if(forge.duel.busy()){p.sendMessage("§cNajpierw zakończ PvP.");return;}
        if(running||student!=null)return;
        if(!returns.containsKey(p.getUniqueId()))enter(p);
        if(!returns.containsKey(p.getUniqueId())||party().isEmpty())return;
        for(Player member:party()){
            if(member.getGameMode()==GameMode.SPECTATOR){p.sendMessage("§cWyjdź z trybu obserwatora.");return;}
            bar.addPlayer(member);
        }
        max=hp=Balance.hp(party().size());running=true;phase=round=0;flawless=true;credit.clear();oldStamp=null;
        boss=world.spawn(at(0,0,0),Husk.class,m->{
            m.setAI(false);m.setPersistent(false);m.setRemoveWhenFarAway(false);
            m.setAdult();m.setCanPickupItems(false);m.addScoreboardTag("rezonans_boss");m.addScoreboardTag("rezonans_rajd");
            m.getAttribute(Attribute.MAX_HEALTH).setBaseValue(600);m.setHealth(600);
            m.getAttribute(Attribute.SCALE).setBaseValue(1.7);
            m.getAttribute(Attribute.ARMOR).setBaseValue(18);
            m.getAttribute(Attribute.KNOCKBACK_RESISTANCE).setBaseValue(1);
            m.customName(Relic.line("✦ ODLEWNIK ✦",0xffad43));m.setCustomNameVisible(true);
            var eq=m.getEquipment();eq.setHelmet(new ItemStack(Material.CARVED_PUMPKIN));
            eq.setChestplate(new ItemStack(Material.NETHERITE_CHESTPLATE));
            eq.setLeggings(new ItemStack(Material.NETHERITE_LEGGINGS));eq.setBoots(new ItemStack(Material.GOLDEN_BOOTS));
            eq.setItemInMainHand(new ItemStack(Material.MACE));
        });
        seal();
    }
    void announce(String s){for(Player p:party())p.sendMessage("§6✦ §f"+s);}
    void seal(){
        shield=true;elapsed=0;stamp=null;victim=null;melee=0;
        boss.customName(Relic.line("◆  ODLEWNIK  •  TARCZA",0xffd24b));
        boss.teleport(at(0,0,0));boss.setInvulnerable(true);boss.setGlowing(true);
        bar.setColor(BarColor.YELLOW);paint(phase,Material.OCHRE_FROGLIGHT);
        if(phase==1){
            for(int side:new int[]{-1,1})adds.add(skeleton(at(5*side,0,-6)));
        }
        next();
    }
    Skeleton skeleton(Location l){
        return world.spawn(l,Skeleton.class,m->{
            m.setAI(false);m.setPersistent(false);m.setRemoveWhenFarAway(false);m.setCanPickupItems(false);
            m.addScoreboardTag("rezonans_mob");m.getEquipment().setItemInMainHand(new ItemStack(Material.BOW));
        });
    }
    private static final Particle.DustOptions SAFE=new Particle.DustOptions(Color.fromRGB(65,255,124),1.25f);
    private static final Particle.DustOptions DANGER=new Particle.DustOptions(Color.fromRGB(255,43,32),1.45f);
    private TextDisplay sign;
    private Boolean aligned;
    private final Set<UUID> danger=new HashSet<>();

    private String letter(){return "ABC".substring(phase,phase+1);}
    private Location field(){return at(marks[phase][0],0,marks[phase][1]);}
    private void hideSign(){
        if(sign!=null){sign.remove();sign=null;}
    }
    private void showSign(){
        hideSign();
        sign=world.spawn(field().add(0,2.9,0),TextDisplay.class,d->{
            d.setPersistent(false);d.setShadowed(true);d.setBillboard(Display.Billboard.CENTER);
            d.setBrightness(new Display.Brightness(15,15));
            d.addScoreboardTag("odlewnia_znak");
            d.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(1.7f),new Quaternionf()));
        });
    }
    private void point(Player p,Location dest,String label,int color){
        Location pos=p.getLocation();
        double dx=dest.getX()-pos.getX(),dz=dest.getZ()-pos.getZ();
        double angle=Math.toDegrees(Math.atan2(-dx,dz))-pos.getYaw();
        int dir=Math.floorMod((int)Math.round(angle/45),8);
        String arrow=String.valueOf("↑↗→↘↓↙←↖".charAt(dir));
        p.sendActionBar(Relic.line(arrow+"   "+label+"   •   "+(int)Math.ceil(Math.hypot(dx,dz))+" m",color));
    }
    private void trail(Location pos,Location dest){
        double dx=dest.getX()-pos.getX(),dz=dest.getZ()-pos.getZ(),length=Math.hypot(dx,dz);
        if(length<.1)return;
        dx/=length;dz/=length;
        for(double t=.7+(elapsed%16)/16.;t<length-.5;t+=1.55){
            Fx.dot(pos,t*dx,.17,t*dz,Fx.GOLD);
            for(int side:new int[]{-1,1})
                Fx.dot(pos,(t-.23)*dx+side*.19*dz,.16,(t-.23)*dz-side*.19*dx,Fx.GOLD);
        }
    }
    private void guide(Location cursor){
        String time=String.format(Locale.ROOT,"%.1f s",(100-elapsed)/20.);
        if(!shield){
            bar.setTitle("BIJ BOSSA  •  Młot śledzi "+target.getName()+"  •  "+time);
            Fx.ring(cursor,2.5,26,Fx.ICE);
            return;
        }
        boolean ok=on(cursor);
        Location dest=field();
        if(aligned==null||aligned!=ok){
            aligned=ok;
            bar.setColor(ok?BarColor.GREEN:BarColor.YELLOW);
            sign.text(Relic.line(ok?"✓  "+letter()+"  •  ZOSTAŃ":"▼  POLE "+letter()+"  ▼",ok?0x56ff93:0xffd24b));
            target.sendTitle(ok?"§a§lZOSTAŃ":"§6§lSTAŃ NA "+letter(),
                    ok?"§fRusz się dopiero na §c§lUCIEKAJ":"§fIdź po złotych strzałkach na jasny kwadrat",0,20,4);
            target.playSound(cursor,ok?Sound.BLOCK_BELL_USE:Sound.BLOCK_BELL_RESONATE,.8f,ok?1.8f:1.1f);
        }
        bar.setTitle("TARCZA  •  "+target.getName()+"  •  "+(ok?"ZOSTAŃ NA ":"STAŃ NA ")+letter()+"  •  "+time);
        if(elapsed%4!=0)return;
        if(!ok){point(target,dest,"POLE "+letter(),0xffd24b);trail(cursor,dest);}
        else target.sendActionBar(Relic.line("✓  Stój do sygnału   •   "+time,0x56ff93));
        for(Player p:party())if(p!=target)p.sendActionBar(Relic.line("Zostaw pole "+letter()+" dla "+target.getName()+" • trzymaj dystans",0xffd24b));
        var color=ok?SAFE:Fx.GOLD;
        for(int i=0;i<8;i++){
            double t=-1.5+i*.375;
            for(int side:new int[]{-1,1}){
                Fx.dot(dest,t,.12,side*1.5,color);Fx.dot(dest,side*1.5,.12,t,color);
            }
        }
        for(int i=0;i<10;i++){
            double a=elapsed*.11+i*Math.PI;
            Fx.dot(dest,Math.cos(a)*1.3,.24*i,Math.sin(a)*1.3,color);
        }
    }
    private boolean echo(){return shield&&phase==2&&oldStamp!=null;}
    private boolean unsafe(Player p){return near(p,stamp)||echo()&&near(p,oldStamp);}
    private void warnImpact(){
        int left=150-elapsed;
        String time=String.format(Locale.ROOT,"%.1f s",left/20.);
        bar.setTitle((echo()?"DWA KOŁA":"MŁOT")+"  •  POZA KOŁA  •  "+time);
        Fx.ring(stamp,2.5,44,DANGER);
        Fx.ring(stamp,2.5*left/50.,22,Fx.GOLD);
        if(echo())Fx.ring(oldStamp,2.5,44,Fx.UV);
        for(Player p:party()){
            boolean inside=unsafe(p);
            if(inside&&danger.add(p.getUniqueId())){
                p.sendTitle("§c§lUCIEKAJ",echo()?"§fOpuść czerwone i fioletowe koło!":"§fWybiegnij poza czerwony okrąg!",0,40,4);
            }else if(!inside&&(danger.remove(p.getUniqueId())||elapsed==100)){
                p.sendTitle("§a§lBEZPIECZNIE",shield?"§fZostań poza kołami do uderzenia":"§fMożesz dalej bić bossa",0,14,4);
            }
            p.sendActionBar(Relic.line((inside?"⚠  WYJDŹ Z KOŁA":"✓  JESTEŚ POZA KOŁEM")+"   •   "+time,inside?0xff5544:0x56ff93));
        }
    }
    private void attackCue(){
        bar.setColor(BarColor.GREEN);
        boss.customName(Relic.line("⚔  ODLEWNIK  •  ATAKUJ",0x56ff93));
        bar.setTitle("BIJ BOSSA  •  "+(int)Math.ceil(hp)+" / "+(int)max+" HP");
        for(Player p:party()){
            p.sendTitle("§a§lBIJ BOSSA","§fTarcza pękła!  "+(phase==3?"Dobij Odlewnika":"Atakuj do "+(phase==1?70:35)+"% HP"),0,26,6);
            point(p,boss.getLocation(),"ODLEWNIK",0x56ff93);
        }
        world.playSound(boss.getLocation(),Sound.ITEM_SHIELD_BREAK,1,.85f);
        for(int i=0;i<5;i++)Fx.ring(boss.getLocation().add(0,.52*i,0),1.3,18,SAFE);
    }
    void next(){
        var group=party();if(group.isEmpty()){clear();return;}
        elapsed=0;stamp=null;target=group.get(round++%group.size());
        aligned=null;danger.clear();
        if(shield){
            showSign();
            Location start=target.getLocation();start.setY(96);guide(start);
        }else{
            target.sendTitle("§6MŁOT CIĘ ŚLEDZI","§fBij bossa • na sygnał wyjdź z koła",1,22,4);
        }
    }
    void credit(Player p){if(running&&returns.containsKey(p.getUniqueId()))credit.add(p.getUniqueId());}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void damage(EntityDamageEvent e){
        if(world==null||e.getEntity().getWorld()!=world)return;
        if(e.getEntity() instanceof Player p){
            if(e.getDamageSource().getCausingEntity() instanceof Player attacker&&!forge.duel.opponents(attacker,p)){
                e.setCancelled(true);return;
            }
            if(e.getFinalDamage()>=p.getHealth()){
                if(forge.duel.joined(p)){
                    e.setCancelled(true);forge.duel.end(p);return;
                }
                e.setCancelled(true);
                if(running)announce(p.getName()+" odpada z walki.");
                else p.sendMessage("§6Odlewnia ochroniła Cię przed śmiercią.");
                if(returns.containsKey(p.getUniqueId()))leave(p);
            }
        }
        if(e.getEntity()==boss && (shield||!(e.getDamageSource().getCausingEntity() instanceof Player p)
                || !returns.containsKey(p.getUniqueId())))e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void record(EntityDamageEvent e){
        if(!running||e.getEntity()!=boss||shield||e.getFinalDamage()<=0)return;
        if(!(e.getDamageSource().getCausingEntity() instanceof Player p))return;
        credit(p);
        double floor=phase==1?max*.7:phase==2?max*.35:0;
        double before=hp;
        hp=Math.max(floor,hp-e.getFinalDamage());
        forge.debt.credit(p,before-hp);
        if(hp<=0){
            forge.progress.victory(boss,p);
            for(Player q:party())if(credit.contains(q.getUniqueId())){
                Forge.mark(q,"odlewnik","Po ostatnim uderzeniu");
                if(flawless)Forge.mark(q,"bez_echa","Bez echa");
            }
            for(Player member:party())member.sendTitle("§6§lZWYCIĘSTWO","§fOdlewnik pokonany",3,45,8);
            announce("Odlewnik pokonany! §7/rezonans wyjdz • /rezonans start");
            world.playSound(boss.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,1,.75f);
            world.spawnParticle(Particle.TOTEM_OF_UNDYING,boss.getLocation().add(0,2,0),100,1,1,1,.25);
            clear();
        }else if(hp==floor)seal();
    }
    @EventHandler public void death(EntityDeathEvent e){
        if(e.getEntity()==boss||adds.contains(e.getEntity())){
            e.getDrops().clear();e.setDroppedExp(0);
        }
    }
    void hammer(){
        if(elapsed<=100&&(!target.isOnline()||!returns.containsKey(target.getUniqueId()))){next();return;}
        Location cursor=elapsed<100?target.getLocation():stamp;
        if(elapsed==100){
            cursor=stamp=target.getLocation().clone();stamp.setY(96);
            hammer=world.spawn(stamp.clone().add(-1.25,8,-.85),BlockDisplay.class,d->{
                d.setBlock(Material.ANVIL.createBlockData());d.setPersistent(false);
                d.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(2.5f,2.4f,1.7f),new Quaternionf()));
            });
            props.add(hammer);
            world.playSound(stamp,Sound.BLOCK_ANVIL_LAND,.75f,1.6f);
            hideSign();bar.setColor(BarColor.RED);
        }
        if(elapsed==105)world.playSound(stamp,Sound.BLOCK_ANVIL_LAND,.75f,1.92f);
        if(elapsed<100&&elapsed%2==0){
            cursor=cursor.clone();cursor.setY(96);guide(cursor);
        }else if(elapsed>=100&&elapsed<150&&elapsed%2==0)warnImpact();
        if(hammer!=null&&elapsed>=136&&elapsed<150)hammer.teleport(stamp.clone().add(-1.25,8*(1-Math.pow((elapsed-135)/15.,2)),-.85));
        if(elapsed==150){
            hammer.remove();props.remove(hammer);hammer=null;
            world.playSound(stamp,Sound.ENTITY_GENERIC_EXPLODE,1,.72f);
            world.spawnParticle(Particle.LAVA,stamp,36,.9,.1,.9,.08);Fx.ring(stamp,2.5,70,Fx.GOLD);
            if(shield&&on(stamp)){credit(target);paint(phase,Material.SEA_LANTERN);announce("Pieczęć pękła!");}
            else if(shield){
                flawless=false;
                bar.setTitle("PUDŁO  •  Wróć na pole "+letter());
                for(Player p:party())p.sendTitle("§6PUDŁO","§fMłot ominął pole "+letter()+" • spróbuj ponownie",0,24,4);
            }
            for(Player p:party()){
                if(unsafe(p)){
                    flawless=false;p.damage(16);
                    if(!running)return;
                }
            }
        }
        if(elapsed>=150){
            if(shield&&!on(stamp)){if(elapsed>=180)next();return;}
            if(shield){
                if(phase==1)oldStamp=stamp;
                phase++;shield=false;boss.setInvulnerable(false);boss.setGlowing(false);
                adds.forEach(Entity::remove);adds.clear();attackCue();
            }else{
                bar.setColor(BarColor.GREEN);
                for(Player p:party())p.sendTitle("§aBIJ BOSSA","§fMłot uderzył",0,14,4);
            }
            elapsed=0;melee=0;target=null;stamp=null;
        }
    }
    boolean on(Location l){return Balance.onMark(l.getX()-.5-marks[phase][0],l.getZ()-.5-marks[phase][1]);}
    boolean near(Player p,Location l){return Math.hypot(p.getX()-l.getX(),p.getZ()-l.getZ())<=2.5;}


    void update(){
        if(student!=null){practice();return;}
        if(!running)return;
        List<Player> group=party();
        if(group.isEmpty()||!boss.isValid()){clear();return;}
        if(boss.getHealth()<600)boss.setHealth(600);
        bar.setProgress(hp/max);elapsed++;
        if(shield||target!=null){
            if(shield&&phase==1&&elapsed<100&&elapsed%36==0&&target.isOnline()&&target.getWorld()==world){
                for(Entity a:adds)if(a.isValid()&&a instanceof Skeleton sk){
                    sk.launchProjectile(Arrow.class,target.getEyeLocation().subtract(sk.getEyeLocation()).toVector().normalize().multiply(1.45));
                }
            }
            hammer();return;
        }
        if(phase==3&&elapsed>=40&&melee==0){next();return;}
        Player nearest=group.stream().min(Comparator.comparingDouble(p->p.getLocation().distanceSquared(boss.getLocation()))).orElseThrow();
        if(elapsed%4==0){
            bar.setTitle("BIJ BOSSA  •  "+(int)Math.ceil(hp)+" / "+(int)max+" HP");
            Fx.ring(boss.getLocation(),1.15,12,SAFE);
            if(elapsed%12==0)for(Player p:group)if(!near(p,boss.getLocation()))point(p,boss.getLocation(),"ODLEWNIK",0x56ff93);
        }
        Location l=boss.getLocation();
        if(melee>0){
            if(melee%3==0)Fx.ring(l,2.5,32,DANGER);
            if(victim.isOnline()&&near(victim,l))victim.sendActionBar(Relic.line("⚠  COFNIJ SIĘ  •  zamach bossa",0xff5544));
            if(--melee==0&&victim.isOnline()&&victim.getWorld()==world&&near(victim,l)&&boss.hasLineOfSight(victim)){
                victim.damage(12,boss);
                if(running)boss.swingMainHand();
            }
            return;
        }
        Vector step=nearest.getLocation().subtract(l).toVector().setY(0);
        if(step.lengthSquared()<=6.25&&forge.ready(boss,"swing")){
            victim=nearest;melee=18;forge.cd(boss,"swing",50);
            Fx.ring(l,2.5,30,Fx.GOLD);boss.swingMainHand();
            if(Relic.read(victim.getInventory().getHelmet())==Relic.HELM&&forge.ready(victim,"helm")){
                forge.cd(victim,"helm",80);Forge.hud(victim,"✦ Odlewnik • unik!");
                victim.playSound(l,Sound.BLOCK_BELL_USE,.9f,1.7f);
            }
        }else if(step.lengthSquared()>4){
            step.normalize().multiply(.117);l.setDirection(step);
            for(double angle:new double[]{0,.78,-.78,1.57,-1.57}){
                Location to=l.clone().add(step.clone().rotateAroundY(angle));
                if(Math.abs(to.getX()-.5)>11.8||Math.abs(to.getZ()-.5)>11.8)continue;
                if(Math.abs(Math.abs(to.getX()-.5)-8)<2.06&&Math.abs(Math.abs(to.getZ()-.5)-8)<2.06)continue;
                boss.teleport(to);break;
            }
        }
    }
    void trial(Player p,boolean magic){
        if(forge.duel.busy()){p.sendMessage("§cNajpierw zakończ PvP.");return;}
        if(running||student!=null||returns.size()>1||!returns.isEmpty()&&!returns.containsKey(p.getUniqueId())){p.sendMessage("§cPotrzebna jest pusta sala.");return;}
        if(magic&&Relic.read(p.getInventory().getItemInMainHand())!=Relic.KOSTUR){
            p.sendMessage("§7Weź Kostur w główną rękę i wpisz /rezonans zapora.");return;}
        if(magic&&forge.cooling(p,"wall"))return;
        prepare();
        Location origin=p.getLocation();
        Location to=at(32,0,3);to.setYaw(180);
        if(!p.teleport(to))return;
        returns.putIfAbsent(p.getUniqueId(),origin);
        student=p;course=magic?1:2;until=forge.tick+(magic?210:2400);intercepts=actions=0;
        if(magic){
            adds.add(skeleton(at(32,0,-6)));
            p.sendMessage("§bZatrzymaj minimum 2 z 3 strzał • salwa za 4 s. Spójrz na szkielet.");
        }else{
            for(int x=0;x<3;x++)for(int i=0;i<3;i++){
                put(31+x,i,0,x==1&&i==1?Material.OAK_LOG:Material.OAK_PLANKS);
                put(31+x,-1,5+i,Material.FARMLAND);
                plant(block(31+x,0,5+i),Material.WHEAT,x==i?0:7);
            }
            p.sendMessage("§6Odbudowa • Siekierą Cieśli kliknij dwa razy na kucaku w deski, potem Motyką Siewcy w dojrzałe pole za tobą. Materiał próbny jest w sali.");
        }
    }
    void plant(Block b,Material type,int age){
        Ageable d=(Ageable)type.createBlockData();d.setAge(age);b.setBlockData(d,false);
    }
    boolean exercise(Player p,Relic r,Block b){
        if(p!=student||course!=2||b==null)return false;
        int x=b.getX()-31,z=b.getZ(),y=b.getY()-96;
        if(x<0||x>2)return false;
        if(r==Relic.SIEKIERA&&z==0&&y>=0&&y<=2&&b.getType()==Material.OAK_PLANKS){
            if((actions&1)==0){actions|=1;Forge.hud(p,"8 desek → świerk • powtórz PPM");}
            else{for(int i=0;i<3;i++)for(int j=0;j<3;j++)if(i!=1||j!=1)put(31+i,j,0,Material.SPRUCE_PLANKS);actions|=2;}
            return true;
        }
        if(r==Relic.MOTYKA&&z>=5&&z<=7&&y==0&&x!=z-5){
            if((actions&4)==0){actions|=4;Forge.hud(p,"6 pól → marchew • powtórz PPM");}
            else{for(int i=0;i<3;i++)for(int j=0;j<3;j++)if(i!=j)plant(block(31+i,0,5+j),Material.CARROTS,0);actions|=8;}
            return true;
        }
        return false;
    }
    @EventHandler public void farm(BlockFadeEvent e){if(e.getBlock().getWorld()==world)e.setCancelled(true);}
    @EventHandler public void farm(BlockGrowEvent e){if(e.getBlock().getWorld()==world)e.setCancelled(true);}
    void practice(){
        int left=until-forge.tick;
        if(student.getWorld()!=world||student.isDead()){clear();return;}
        if(course==1){
            if(left==130||left==110||left==90){
                Skeleton mob=(Skeleton)adds.getFirst();
                if(mob.isValid()){
                    Arrow a=mob.launchProjectile(Arrow.class,new Vector(0,0,1.05));a.setGravity(false);a.setDamage(0);
                    a.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);props.add(a);
                }
            }
            if(left%20==0)Forge.hud(student,(left>130?"Salwa za "+((left-130)/20.+.0)+" s":"Zatrzymane strzały • "+intercepts+"/3"));
        }
        if(left<=0||actions==15){
            if(course==1&&intercepts>=2)Forge.mark(student,"zapora","Znak Osłony");
            else if(course==2&&actions==15)Forge.mark(student,"warsztat","Znak Cieśli");
            else student.sendMessage("§7Spróbuj jeszcze raz.");
            leave(student);
        }
    }
    void intercept(Player p,Arrow a){if(p==student&&course==1&&props.contains(a))intercepts++;credit(p);}
    void clear(){
        hideSign();danger.clear();aligned=null;
        running=false;student=null;course=0;
        if(boss!=null)boss.remove();
        boss=null;target=null;hammer=null;bar.removeAll();
        adds.forEach(Entity::remove);adds.clear();
        props.forEach(Entity::remove);props.clear();
        if(world!=null){
            for(Arrow a:world.getEntitiesByClass(Arrow.class))if(a.getShooter() instanceof Skeleton)a.remove();
            for(int i=0;i<3;i++)paint(i,Material.WAXED_OXIDIZED_CUT_COPPER);
        }
    }
    void reset(){for(Player p:party())leave(p);clear();}
}
