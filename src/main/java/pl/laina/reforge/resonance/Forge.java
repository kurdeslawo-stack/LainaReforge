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

import org.bukkit.event.inventory.*;



final class Forge implements Listener {
    final JavaPlugin plugin;
    final Foundry arena;
    final Duel duel=new Duel(this);
    final DeathDebt debt;
    final Workshop workshop;
    final Matrix matrix=new Matrix(this);
    final Set<UUID> quiet=new HashSet<>();
    final Map<UUID,Map<String,Integer>> timers=new HashMap<>();
    final List<Wall> walls=new ArrayList<>();
    final Aegis aegis=new Aegis(this);
    final Map<UUID,Integer> landed=new HashMap<>();
    final Eclipse eclipse;
    final Rift rift;
    final Tempering temper;
    final CombatProgress progress;
    final DuetCombat duets=new DuetCombat(this);
    final PilotMeter meter=new PilotMeter();
    final Ascension ascension;
    final Artifacts artifacts;
    final Map<UUID,Integer> moves=new HashMap<>();
    final Map<UUID,Integer> rhythm=new HashMap<>();

    final Set<UUID> second=new HashSet<>();
    int tick;
    Forge(JavaPlugin plugin,java.util.function.BiPredicate<Player,Entity> eligible){
        this.plugin=plugin;
        eclipse=new Eclipse(this,eligible);
        artifacts=new Artifacts(this);
        rift=new Rift(this,eligible);
        temper=new Tempering(this);
        progress=new CombatProgress(this);
        ascension=new Ascension(this,eligible);
        arena=new Foundry(this);
        debt=new DeathDebt(this,eligible);
        workshop=new Workshop(this);
    }
    void start(){
        for(Relic r:Relic.values())if(Relic.read(r.make())!=r)throw new IllegalStateException(r.name());
        for(var type:List.of(Relic.OSTRZE,Relic.KUSZA,Relic.KOSTUR)){
            for(var path:List.of(WeaponRank.Path.HUNTER,WeaponRank.Path.REAPER)){
                var probe=type.make();
                Tempering.describe(probe,new WeaponRank(type.style(),6,0,path));
                Tempering.setXp(probe,1000);
                var w=Tempering.read(probe);
                if(w.mastery()!=100||!w.model(w.base(),false).equals(probe.getItemMeta().getItemModel()))
                    throw new IllegalStateException("Mastery model "+type);
                probe.editMeta(m->m.setItemModel(w.model(w.base(),true)));
                var restored=ItemStack.deserializeBytes(probe.serializeAsBytes());
                Ascension.cool(restored);
                if(!w.equals(Tempering.read(restored))||!w.model(w.base(),false).equals(restored.getItemMeta().getItemModel()))
                    throw new IllegalStateException("Mastery persistence "+type);
                if(!w.model(w.base(),true).equals(probe.getItemMeta().getItemModel()))
                    throw new IllegalStateException("Awakened model "+type);
            }
        }
        for(Listener listener:List.of(duel,this,matrix,aegis,debt,arena,workshop,eclipse,rift,ascension,temper,progress))Bukkit.getPluginManager().registerEvents(listener,plugin);
        Bukkit.getOnlinePlayers().forEach(debt::resume);
        Bukkit.getScheduler().runTaskTimer(plugin,this::update,1,1);
        plugin.getLogger().info("RESONANCE_FORGE_READY duel=true gear=13 mastery=100 transformations=true runes=5 heart=true ultimates=3 ranks=6 totem=DeathDebt weapons=Eclipse+Tempest+Rift shield=Aegis arena=Odlewnia");
    }
    void stop(){

        duel.end(null);debt.stop();arena.reset();
        for(Player p:Bukkit.getOnlinePlayers())Fx.speed(p,"support",0);
        ascension.stop();rift.clear();eclipse.stop();
        aegis.stop();
    }
    static boolean tester(Player p){return p.hasPermission("lainareforge.admin");}
    boolean ready(Entity p,String id){return timers.getOrDefault(p.getUniqueId(),Map.of()).getOrDefault(id,0)<=tick;}
    void cd(Entity p,String id,int ticks){timers.computeIfAbsent(p.getUniqueId(),k->new HashMap<>()).put(id,tick+ticks);}
    boolean cooling(Player p,String key){
        if(ready(p,key))return false;
        hud(p,"Odnowienie • "+(int)Math.ceil((timers.get(p.getUniqueId()).get(key)-tick)/20.)+" s");return true;
    }
    static void hud(Player p,String msg){p.sendActionBar(Relic.line(msg,0x80f8e4));}
    static void mark(Player p,String name,String text){
        var data=p.getPersistentDataContainer();
        if(data.has(Relic.key(name)))return;
        data.set(Relic.key(name),PersistentDataType.BYTE,(byte)1);
        p.sendMessage("§6✦  Kronika  §f"+text);
        p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.42f,1.3f);
        if(master(p))p.sendMessage("§d✦  Odblokowano aurę Cichy żar.");
    }
    static boolean has(Player p,String k){return p.getPersistentDataContainer().has(Relic.key(k));}
    static boolean master(Player p){return has(p,"rytm")&&has(p,"zapora")&&has(p,"warsztat")&&has(p,"odlewnik");}
    void finish(Player p,Entity e){
        UUID id=p.getUniqueId();
        if(rhythm.containsKey(id)&&e.getScoreboardTags().contains("rytm_"+id)){
            if(!second.add(id)){mark(p,"rytm","Znak Rytmu");rhythm.remove(id);second.remove(id);}
            else p.sendMessage("§bRytm • 1/2  §7Powtórz finał przed końcem 40 s.");
        }
    }
    static final class Menu implements InventoryHolder {
        final Inventory inv=Bukkit.createInventory(this,45,Component.text("✦  Rezonans  /  Kuźnia"));
        public Inventory getInventory(){return inv;}
    }
    final int[] slots={11,13,15,19,21,23,25,28,29,30,32,33,34};
    final String[] buttons={"arena","start","wyjdz","rytm","zapora","warsztat","kronika","efekty","set"};
    void menu(Player p){
        Menu m=new Menu();
        for(int i=0;i<slots.length;i++)m.inv.setItem(slots[i],Relic.values()[i].make());
        Material[] icons={Material.ANVIL,Material.BLAZE_POWDER,Material.ENDER_PEARL,Material.ECHO_SHARD,Material.SHIELD,Material.CRAFTING_TABLE,Material.BOOK,Material.AMETHYST_SHARD,Material.CHEST};
        String[] names={"Wejście do Odlewni","Rozpocznij walkę","Powrót","Próba Rytmu","Próba Zapory","Próba Odbudowy","Kronika","Przełącz aurę","Odbierz cały zestaw"};
        for(int i=0;i<9;i++){
            int n=i;ItemStack icon=new ItemStack(icons[i]);
            icon.editMeta(meta->meta.displayName(Relic.line(names[n],0xffcd6b)));
            m.inv.setItem(36+i,icon);
        }
        var show=new ItemStack(Material.NETHER_STAR);
        show.editMeta(meta->meta.displayName(Relic.line("✦ Pokaz • Zaćmienie i Burza",0xffc762)));
        m.inv.setItem(4,show);
        var bench=new ItemStack(Material.ANVIL);
        bench.editMeta(meta->meta.displayName(Relic.line("Misje • Runy • Historia • Wyzwania",0xffcd6b)));
        m.inv.setItem(6,bench);
        var album=new ItemStack(Material.BOOKSHELF);
        album.editMeta(meta->meta.displayName(Relic.line("Muzeum • katalog Lainy",0xffcd6b)));
        m.inv.setItem(2,album);
        m.inv.setItem(22,DeathDebt.make());
        p.openInventory(m.inv);
    }
    @EventHandler public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof Menu))return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!tester(p)||e.getClickedInventory()!=e.getView().getTopInventory())return;
        int n=e.getRawSlot();
        for(int i=0;i<slots.length;i++)if(n==slots[i]){
            if(p.getInventory().firstEmpty()>=0)p.getInventory().addItem(Relic.values()[i].issue(p));
            else hud(p,"Zwolnij miejsce w plecaku.");
        }
        if(n==2)Bukkit.getScheduler().runTask(plugin,()->{
            if(p.isOnline()&&tester(p)&&p.getOpenInventory().getTopInventory().getHolder() instanceof Menu)
                command(p,new String[]{"muzeum"});
        });
        if(n==6)Bukkit.getScheduler().runTask(plugin,()->{
            if(p.isOnline()&&tester(p)&&p.getOpenInventory().getTopInventory().getHolder() instanceof Menu)temper.open(p);
        });
        if(n==22)command(p,new String[]{"totem"});
        if(n==4)Bukkit.getScheduler().runTask(plugin,()->{
            if(p.isOnline()&&tester(p)){p.closeInventory();command(p,new String[]{"pokaz"});}
        });
        if(n>=36&&n<45)Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||!tester(p))return;
            p.closeInventory();command(p,new String[]{buttons[n-36]});
        });
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu)e.setCancelled(true);}
    private void ammo(Player p){
        if(p.getInventory().firstEmpty()>=0)p.getInventory().addItem(new ItemStack(Material.ARROW,32));
        else p.sendMessage("§eBrak miejsca na strzały. Weź je z zapasów.");
    }
    boolean command(Player p,String[] args){
        UUID id=p.getUniqueId();
        switch(args.length==0?"menu":args[0].toLowerCase(Locale.ROOT)){
            case "menu" -> {Relic.upgradeInventory(p);menu(p);}
            case "totem" -> {
                if(p.getInventory().firstEmpty()<0){p.sendMessage("§cZwolnij jedno miejsce.");return true;}
                p.getInventory().addItem(DeathDebt.make());
                p.sendMessage("§6☠ Dług Śmierci §f• Trzymaj w drugiej ręce. Po śmiertelnym ciosie masz 10 s na zabicie potwora lub zadanie bossom 100 obrażeń. §cPorażka oznacza śmierć!");
            }
            case "kostur" -> {
                if(p.getInventory().firstEmpty()<0){p.sendMessage("§cZwolnij jedno miejsce.");return true;}
                p.getInventory().addItem(Relic.KOSTUR.issue(p));
                p.sendMessage("§dKostur • LPM impuls • /rezonans ulepsz");
            }
            case "serce" -> {
                if(p.getInventory().firstEmpty()<0)p.sendMessage("§cZwolnij miejsce.");
                else {p.getInventory().addItem(Artifacts.heart());p.sendMessage("§6Serce Odlewnika • druga ręka • poziom IV+");}
            }
            case "muzeum" -> {
                var museum=((pl.laina.reforge.LainaReforgePlugin)plugin).museum();
                if(tester(p)&&museum!=null) museum.open(p,String.join(" ",Arrays.copyOfRange(args,1,args.length)));
            }
            case "duet" -> {
                p.sendMessage("§6Duety PvE • dwie bronie V+, różni gracze, ten sam żywy wróg w ciągu 2 s.");
                p.sendMessage("§7Miecz • trzeci cios | Kusza • 12+ bloków lub rykoszet | Kostur • pełna implozja");
                p.sendMessage("§bMiecz + kusza • do +15 energii dla obojga");
                p.sendMessage("§6Miecz + kostur • skrócenie odnowienia fali i wiru o 3 s");
                p.sendMessage("§dKusza + kostur • +20% ruchu na 4 s");
                p.sendMessage("§7Zasięg 32 bloki • odnowienie 10 s na obu graczy i cel");
            }
            case "pomiar" -> meter.command(p,args);
            case "nazwa" -> {if(tester(p))temper.rename(p,args);}
            case "energia" -> {
                if(tester(p)&&Tempering.level(p)>=5)ascension.gain(p,100);
                else hud(p,"Weź broń V lub VI");
            }
            case "ewolucje","mistrzowie" -> {
                if(!tester(p))return true;
                if(Arrays.stream(p.getInventory().getStorageContents()).filter(Objects::isNull).count()<6){
                    p.sendMessage("§cZwolnij 6 miejsc.");return true;
                }
                for(var path:List.of(WeaponRank.Path.HUNTER,WeaponRank.Path.REAPER))
                    for(var type:List.of(Relic.OSTRZE,Relic.KUSZA,Relic.KOSTUR)){
                        var item=type.issue(p);
                        Tempering.describe(item,new WeaponRank(type.style(),6,0,path));
                        if(args[0].equalsIgnoreCase("mistrzowie"))Tempering.setXp(item,1000);
                        p.getInventory().addItem(item);
                    }
                ammo(p);
                p.sendMessage("§6Łowca • pierwsze trzy §dŻniwiarz • kolejne trzy §b/rezonans runy");
            }
            case "ulepsz","misje","runy","mistrzostwo","historia","wyzwania","klatwy" -> temper.open(p);
            case "odlamki" -> temper.testPayment(p);
            case "bronie","pokazowe" -> {
                if(Arrays.stream(p.getInventory().getStorageContents()).filter(Objects::isNull).count()<3){
                    p.sendMessage("§cPotrzebujesz 3 wolnych miejsc na bronie. Sam kostur odbierzesz przez /rezonans kostur.");return true;
                }
                boolean demo=args[0].equalsIgnoreCase("pokazowe");
                for(Relic r:List.of(Relic.OSTRZE,Relic.KUSZA,Relic.KOSTUR)){
                    var weapon=r.issue(p);
                    if(demo)Tempering.describe(weapon,WeaponRank.legacy(r.style()));
                    p.getInventory().addItem(weapon);
                }
                ammo(p);
                if(!demo){
                    p.sendMessage("§6Poziom I • Trafiaj potwory. §b/rezonans ulepsz §7• sprawdź misję i koszt awansu.");
                    return true;
                }
                p.sendMessage("§e✦ Trafiaj potwory • przy 100% kucnij i naciśnij F");
                p.sendMessage("§6Miecz • LPM lub fala pod PPM   §bKusza • przytrzymaj PPM, potem PPM żeby strzelić");
                p.sendMessage("§dKostur • LPM impuls • /rezonans ulepsz");
            }
            case "pokaz" -> {
                if(cooling(p,"show"))return true;
                cd(p,"show",160);
                Location spot=p.getLocation();
                double yaw=Math.toRadians(p.getYaw());
                spot.add(-Math.sin(yaw)*4,1.35,Math.cos(yaw)*4);
                eclipse.demo(p,spot);
            }
            case "ksiegi" -> matrix.books(p);
            case "matryca" -> matrix.switchProfile(p,args.length==2&&args[1].equalsIgnoreCase("tak"));
            case "set" -> {
                if(Arrays.stream(p.getInventory().getStorageContents()).filter(Objects::isNull).count()<13){
                    p.sendMessage("§cPotrzebujesz 13 wolnych miejsc. Po jednej sztuce odbierzesz w /rezonans.");return true;}
                for(Relic r:Relic.values())p.getInventory().addItem(r.issue(p));
                ammo(p);
                p.sendMessage("§b✦ Zestaw wydany • bronie I • /rezonans ulepsz. §7/rezonans proba • /rezonans arena • /rezonans start");
            }
            case "efekty" -> {if(!quiet.add(id))quiet.remove(id);p.sendMessage("§bAura • "+(quiet.contains(id)?"wyłączona":"aktywna"));}
            case "pvp" -> duel.toggle(p);
            case "arena" -> {if(!duel.joined(p))arena.enter(p);}
            case "start" -> arena.begin(p);
            case "wyjdz" -> arena.leave(p);
            case "zapora","warsztat" -> arena.trial(p,args[0].equalsIgnoreCase("zapora"));
            case "rytm" -> {
                if(arena.running){p.sendMessage("§cDokończ walkę.");return true;}
                if(!p.performCommand("rezonans proba"))return true;
                rhythm.put(id,tick+800);second.remove(id);
                p.sendMessage("§bPróba Rytmu • 2 finały Ostrzem w 40 s na nowym widmie.");
            }
            case "kronika" -> {
                for(String k:List.of("rytm","zapora","warsztat","odlewnik","bez_echa"))
                    p.sendMessage((has(p,k)?"§a◆ ":"§8◇ ")+k);
                p.sendMessage("§7/rezonans staty <ezoteryzm> <moc>");
            }
            case "staty" -> {
                try{
                    int ez=Integer.parseInt(args[1]),m=Integer.parseInt(args[2]);
                    if(ez<0||ez>10||m<0||m>20)throw new NumberFormatException();
                    p.getPersistentDataContainer().set(Relic.key("ez"),PersistentDataType.INTEGER,ez);
                    p.getPersistentDataContainer().set(Relic.key("moc"),PersistentDataType.INTEGER,m);
                    p.sendMessage("§bProfil Kostura • "+Balance.width(ez)+" m • "+Balance.duration(m)/20.+" s • CD "+Balance.cooldown(ez)/20.+" s");
                }catch(RuntimeException ex){p.sendMessage("§7/rezonans staty <0-10> <0-20>");}
            }
            default -> {return false;}
        }
        return true;
    }
    @EventHandler public void quit(PlayerQuitEvent e){
        Player p=e.getPlayer();UUID id=p.getUniqueId();aegis.clear(p);quiet.remove(id);meter.clear(p);duets.window.leave(id);
        landed.remove(id);moves.remove(id);second.remove(id);rhythm.remove(id);
        walls.removeIf(w->w.owner==p);rift.remove(p);
        Fx.speed(p,"support",0);workshop.clear(p);
    }
    @EventHandler(priority=EventPriority.HIGH)
    public void cast(PlayerInteractEvent e){
        if(e.getHand()!=EquipmentSlot.HAND || !e.getAction().isRightClick())return;
        Player p=e.getPlayer();if(!tester(p))return;
        Relic r=Relic.read(e.getItem());
        if(r==Relic.KOSTUR&&p.getGameMode()!=GameMode.SPECTATOR){
            if(!p.isSneaking()&&!(arena.student==p&&arena.course==1))return;
            e.setCancelled(true);
            if(Tempering.level(p)<3){hud(p,"Zapora • wymaga III poziomu");return;}
            if(cooling(p,"wall"))return;
            var data=p.getPersistentDataContainer();
            int ez=data.getOrDefault(Relic.key("ez"),PersistentDataType.INTEGER,0),m=data.getOrDefault(Relic.key("moc"),PersistentDataType.INTEGER,0);
            Wall wall=new Wall(p,ez,m);
            if(!wall.free()){hud(p,"Brak miejsca na pełną zasłonę.");return;}
            walls.add(wall);cd(p,"wall",Balance.cooldown(ez));
            p.getWorld().playSound(wall.center,Sound.BLOCK_BEACON_ACTIVATE,.6f,1.58f);
        }
    }
    final class Wall {
        final Player owner;
        final Location center;
        final Vector normal,side;
        final double half;
        int remaining=3,until;
        Wall(Player p,int ez,int m){
            owner=p;normal=new Vector(-Math.sin(Math.toRadians(p.getYaw())),0,Math.cos(Math.toRadians(p.getYaw())));
            side=new Vector(-normal.getZ(),0,normal.getX());center=p.getLocation().add(normal.clone().multiply(2));
            half=Balance.width(ez)/2;until=tick+Balance.duration(m);
        }
        boolean free(){
            for(double d=-half;d<=half;d+=.24)for(int y=0;y<3;y++)
                if(!center.clone().add(side.clone().multiply(d)).add(0,y+.1,0).getBlock().isPassable())return false;
            return true;
        }
        boolean update(){
            if(tick>=until||!owner.isOnline()||owner.getWorld()!=center.getWorld()||owner.isDead())return false;
            if(tick%4==0){
                for(int k=0;k<=14;k++){
                    double x=half*(k/7.-1);
                    for(double h:new double[]{.09,1.5+.65*Math.sin(k*.7+tick*.19),2.95})
                        Fx.dot(center,x*side.getX(),h,x*side.getZ(),k<=remaining*14/3?Fx.ICE:Fx.UV);
                }
                hud(owner,"✦ Zapora  "+remaining+"/3  •  "+(until-tick)/20.+" s");
            }
            for(Arrow a:center.getNearbyEntitiesByType(Arrow.class,9)){
                if(a.getShooter() instanceof LivingEntity shooter&&Ascension.protectedMob(shooter))continue;
                if(!(a.getShooter() instanceof AbstractSkeleton)&&!(a.getShooter() instanceof Player enemy&&duel.opponents(owner,enemy))||a.isDead()||a.isOnGround())continue;
                Vector offset=a.getLocation().subtract(center).toVector(),v=a.getVelocity();
                double d=offset.dot(normal),speed=v.dot(normal);
                if(speed>=-.001||d<0||d+speed>0)continue;
                Vector cross=offset.add(v.multiply(-d/speed));
                if(Math.abs(cross.dot(side))>half||cross.getY()<0||cross.getY()>3)continue;
                Location spot=center.clone().add(cross);
                a.remove();spot.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,spot,12,.1,.1,.1,.12);
                spot.getWorld().playSound(spot,Sound.BLOCK_AMETHYST_BLOCK_BREAK,.9f,1.5f);
                arena.intercept(owner,a);
                if(--remaining==0)return false;
            }
            return true;
        }
    }


    @EventHandler(ignoreCancelled=true)
    public void knock(com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent e){
        if(!(e.getEntity() instanceof Player p)||!(e.getHitBy() instanceof Enemy||duel.opponents(p,e.getHitBy()))||!tester(p)||e.getKnockback().lengthSquared()<.001)return;
        if(p.isOnGround()&&Relic.read(p.getInventory().getBoots())==Relic.BUTY&&ready(p,"boots")){
            e.setKnockback(e.getKnockback().multiply(.25));cd(p,"boots",80);hud(p,"✦ Kotwica • −75% odrzutu");Fx.ring(p.getLocation(),.8,14,Fx.GOLD);
        }
        if(Relic.read(p.getInventory().getLeggings())==Relic.NOGI&&ready(p,"legs"))landed.put(p.getUniqueId(),tick);
    }
    void boost(Player p){moves.merge(p.getUniqueId(),tick+40,Math::max);}
    void update(){
        tick++;duel.tick();
        if(tick%100==0)timers.values().removeIf(t->{t.values().removeIf(n->n<=tick);return t.isEmpty();});
        walls.removeIf(w->!w.update());
        eclipse.tick();
        artifacts.tick();rift.tick();ascension.tick();progress.tick();
        aegis.tick();debt.tick();
        for(Player p:Bukkit.getOnlinePlayers()){
            UUID id=p.getUniqueId();
            if(landed.containsKey(id)&&tick-landed.get(id)>2&&p.isOnGround()){
                landed.remove(id);
                if(Relic.read(p.getInventory().getLeggings())==Relic.NOGI){boost(p);cd(p,"legs",240);}
            }
            if(moves.containsKey(id)){
                if(moves.get(id)<=tick){moves.remove(id);Fx.speed(p,"support",0);}
                else if(p.getAttribute(Attribute.MOVEMENT_SPEED).getModifier(Relic.key("lunge"))==null &&
                        p.getAttribute(Attribute.MOVEMENT_SPEED).getModifier(Relic.key("support"))==null)Fx.speed(p,"support",.20);
            }
            if(tick%2==0)eclipse.regalia(p);
            if(tick%4==0&&tester(p)&&!quiet.contains(id)){
                var held=Relic.read(p.getInventory().getItemInMainHand());
                if((held==Relic.KOSTUR||Relic.full(p)&&(held==Relic.OSTRZE||held==Relic.KUSZA))&&Tempering.level(p)>=4)Fx.orbit(p,Relic.full(p));
                if(tick%8==0&&p.getVelocity().lengthSquared()<.01){
                    var w=Tempering.hand(p);
                    if(w!=null&&w.mastery()>=80){
                        double a=tick*.08;
                        for(int sign:new int[]{-1,1})Fx.dot(p.getLocation(),sign*.78*Math.cos(a),
                            .45+.27*Math.sin(a*2),sign*.78*Math.sin(a),w.hunter()?Fx.GOLD:Fx.UV);
                    }
                }
                if(master(p)&&p.getVelocity().lengthSquared()<.01&&tick%120<24)Fx.ring(p.getLocation(),.55+(tick%120)*.045,24,Fx.GOLD);
            }
        }
        rhythm.entrySet().removeIf(en->en.getValue()<tick);
        arena.update();
        workshop.update();
    }
}
