package pl.laina.reforge.resonance;

import java.util.*;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import pl.laina.reforge.LainaReforgePlugin;
import pl.laina.reforge.service.*;
import static pl.laina.reforge.resonance.WeaponRank.*;
import static pl.laina.reforge.resonance.Relic.line;

/** The serial, mission and specialization travel with the actual item, including during trades. */
final class Tempering implements Listener {
    private static final NamespacedKey RANK=Relic.key("mastery");
    private static final NamespacedKey POINTS=Relic.key("mission");
    private static final NamespacedKey SPEC=Relic.key("branch");
    private static final NamespacedKey SERIAL=Relic.key("serial");
    private static final int GOLD=0xffc963, AQUA=0x6aeee4, GRAY=0xb7bdd0;
    private static final String[] ROMAN={"","I","II","III","IV","V","VI"};
    private final Forge forge;
    private final CurrencyService currency;
    private final TransactionLogService transactions;

    Tempering(Forge forge) {
        this.forge=forge;
        var plugin=(LainaReforgePlugin)forge.plugin;
        currency=new CurrencyService(plugin);
        transactions=new TransactionLogService(plugin);
    }

    record Weapon(Relic type,String id,WeaponRank rank,int runes) {
        boolean has(Rune r){return r.in(runes);}
        boolean hunter(){return rank.path()==Path.HUNTER;}
        boolean reaper(){return rank.path()==Path.REAPER;}
        String evolution(boolean hunt){
            return switch(type){
                case OSTRZE -> hunt?"Echo pełnych cięć":"Zabici wrogowie eksplodują";
                case KUSZA -> hunt?"Kucaj 1 s z nabitą kuszą • snajper":"Co trzeci strzał • deszcz piorunów";
                default -> hunt?"Po impulsie prowadź promień celownikiem":"Podwójna osobliwość po detonacji";
            };
        }
        int level(){return rank.level();}
        String objective(){
            return switch(rank.task()){
                case HIT -> switch(type){
                    case OSTRZE -> "Traf pełnym zamachem";
                    case KUSZA -> "Traf strzałą";
                    default -> "Traf impulsem (LPM)";
                };
                case COMBO -> switch(type){
                    case OSTRZE -> "Wywołaj zaćmienie trzecim ciosem";
                    case KUSZA -> "Traf trzecim strzałem";
                    default -> "Zrań wroga implozją wiru";
                };
                case TECHNIQUE -> switch(type){
                    case OSTRZE -> "Traf bezpośrednio falą (PPM)";
                    case KUSZA -> "Traf strzałą z co najmniej 8 m";
                    default -> "Traf pełną implozją (odczekaj 2,1 s)";
                };
                case HUNT -> "Pokonaj potwory w walce tą bronią";
                case ULTIMATE -> "Zrań wroga mocą Shift + F";
                case COMPLETE -> rank.path()==Path.HUNTER?"Łowca • +25% mocy na bossów":"Żniwiarz • +15% mocy na zwykłe moby";
            };
        }
        String unlock(int n){
            return switch(n){
                case 1 -> type==Relic.OSTRZE?"Pełne cięcia":type==Relic.KUSZA?"Strzały • 15 obrażeń":"Impuls • LPM";
                case 2 -> type==Relic.OSTRZE?"Zaćmienie co trzeci cios":type==Relic.KUSZA?"Łańcuch i burza • 18 / 34":"Wir i detonacja • PPM / LPM";
                case 3 -> type==Relic.OSTRZE?"PPM • ogień 3 s • obok 2 s":type==Relic.KUSZA?"Pieczęcie i wtórne uderzenie":"Zapora, grawitacja i pochłanianie";
                case 4 -> type==Relic.OSTRZE?"Echo cięcia i egzekucja":type==Relic.KUSZA?"Przenoszenie pieczęci i reakcja":"Dusze i reakcja z inną bronią";
                case 5 -> "Shift + F • "+(type==Relic.OSTRZE?"Śmierć Słońca":type==Relic.KUSZA?"Gniew Niebios":"Koniec Rzeczywistości");
                default -> "Przebudzenie • Łowca lub Żniwiarz";
            };
        }
        String progress(){return level()==6?"Mistrzostwo":rank.points()+" / "+rank.goal();}
        String next(){return level()==6?"Przebudzenie":unlock(level()+1)+" • "+rank.price()+" odł.";}
    }

    static boolean weapon(Relic type){return type==Relic.OSTRZE||type==Relic.KUSZA||type==Relic.KOSTUR;}
    static Weapon read(ItemStack stack){
        Relic type=Relic.read(stack);
        if(!weapon(type)||stack.getAmount()!=1)return null;
        var data=stack.getPersistentDataContainer();
        String id=data.get(SERIAL,PersistentDataType.STRING);
        if(id==null||id.isBlank())return null;
        if(!data.has(RANK))return new Weapon(type,id,LEGACY,0);
        try{
            int level=data.getOrDefault(RANK,PersistentDataType.INTEGER,0);
            int points=data.getOrDefault(POINTS,PersistentDataType.INTEGER,0);
            Path choice=Path.valueOf(data.getOrDefault(SPEC,PersistentDataType.STRING,"NONE"));
            return new Weapon(type,id,new WeaponRank(level,points,choice),Rune.active(stack));
        }catch(IllegalArgumentException ex){return null;}
    }
    static Weapon hand(Player p){return read(p.getInventory().getItemInMainHand());}
    static int level(Player p){
        Weapon w=hand(p);return w==null?0:w.level();
    }
    static void describe(ItemStack stack,WeaponRank rank){
        Weapon before=read(stack);
        if(before==null)return;
        Weapon w=new Weapon(before.type,before.id,rank,before.runes);
        stack.editMeta(meta->{
            var data=meta.getPersistentDataContainer();
            int oldSize=data.has(RANK)?10:8;
            var old=meta.lore();
            var lore=new ArrayList<Component>();
            if(old!=null)lore.addAll(old.subList(0,Math.min(3,old.size())));
            while(lore.size()<3)lore.add(Component.empty());
            lore.add(line("◆  POZIOM "+ROMAN[w.level()]+" / VI  ◆",GOLD));
            lore.add(line(w.unlock(Math.min(5,w.level())),AQUA));
            lore.add(line(w.objective(),0xffefbf));
            lore.add(line(rank.ready()?"✓ Misja wykonana • odwiedź kowala":w.progress(),rank.ready()?0x68f595:GRAY));
            lore.add(line(w.next(),GOLD));
            lore.add(line(Rune.label(w.runes),GRAY));
            lore.add(line(w.level()==6?w.evolution(w.hunter()):"/rezonans ulepsz",AQUA));
            if(old!=null&&old.size()>oldSize)lore.addAll(old.subList(oldSize,old.size()));
            meta.lore(lore);
            data.set(RANK,PersistentDataType.INTEGER,w.level());
            data.set(POINTS,PersistentDataType.INTEGER,rank.points());
            data.set(SPEC,PersistentDataType.STRING,rank.path().name());
            if(w.level()==6)meta.setItemModel(Relic.model((switch(w.type){
                case OSTRZE -> "ostrze_rezonansu_vi";case KUSZA -> "kusza_vi";default -> "kostur_vi";
            })+(w.reaper()?"_reaper":"")));
        });
    }

    // One credit per triggering action, even for penetrating arrows, volleys and area attacks.
    void credit(Player p,Weapon fired,Task task,Entity target){
        if(target instanceof Player||fired==null||fired.rank.task()!=task||fired.rank.ready()||!Forge.tester(p)
                ||target.getScoreboardTags().stream().anyMatch(t->t.startsWith("rytm_")))return;
        if(!p.isOnline()||p.getGameMode()==GameMode.SPECTATOR)return;
        var inv=p.getInventory();
        for(int i=0;i<36;i++){
            var stack=inv.getItem(i);
            if(stack==null||stack.getType()!=fired.type.type)continue;
            Weapon now=read(stack);
            if(now==null||!now.id.equals(fired.id)||now.level()!=fired.level())continue;
            WeaponRank next=now.rank.credit(task);
            if(next==now.rank)return;
            describe(stack,next);
            if(next.ready()){
                p.sendMessage("§6✦ "+now.type.name+" • Misja wykonana! §b/rezonans ulepsz §7• "+next.price()+" odłamków");
                p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.7f,1.3f);
            }else if(next.points()==1||next.points()%2==0){
                Forge.hud(p,now.objective()+" • "+next.points()+"/"+next.goal());
            }
            return;
        }
    }

    private record Hunt(Weapon weapon,UUID owner,int until){}
    private final Map<UUID,Hunt> hunts=new HashMap<>();
    void hit(Player p,Weapon w,Entity target,Task action){
        if(w==null||target instanceof Player)return;
        if(w.level()==4){
            hunts.put(target.getUniqueId(),new Hunt(w,p.getUniqueId(),forge.tick+100));
            if(target instanceof LivingEntity mob&&mob.isDead())payout(mob,mob.getKiller());
        }else credit(p,w,action,target);
    }
    private void payout(LivingEntity victim,Player p){
        Hunt h=hunts.remove(victim.getUniqueId());
        if(h!=null&&p!=null&&h.owner.equals(p.getUniqueId())&&forge.tick<=h.until)
            credit(p,h.weapon,Task.HUNT,victim);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void death(EntityDeathEvent e){payout(e.getEntity(),e.getEntity().getKiller());}
    void tick(){if(forge.tick%100==0)hunts.values().removeIf(h->h.until<forge.tick);}
    private static final class Bench implements InventoryHolder {
        final Weapon weapon;
        final int slot;
        final Inventory inventory;
        boolean used;
        Bench(Weapon w,int slot){
            weapon=w;this.slot=slot;
            inventory=Bukkit.createInventory(this,36,Component.text("Kowal • "+w.type.name));
        }
        public Inventory getInventory(){return inventory;}
    }
    private static ItemStack icon(Material type,String name,int color,String... details){
        var icon=new ItemStack(type);
        icon.editMeta(m->{
            m.displayName(line(name,color));
            m.lore(Arrays.stream(details).map(s->line(s,GRAY)).toList());
        });
        return icon;
    }
    // Only the local administrator can obtain a small stack to exercise the payment flow.
    void testPayment(Player p){
        if(!Forge.tester(p)||!((LainaReforgePlugin)forge.plugin).resonancePilot())return;
        var plan=new InventoryStorage(p.getInventory());
        var shard=currency.createShard(1);
        if(!plan.add(shard,64)){p.sendMessage("§cZrób miejsce na 64 odłamki.");return;}
        plan.commit();
        p.sendMessage("§dTryb lokalny • 64 odłamki do testów awansu.");
    }
    private void extras(Player p,Bench b,int slot){
        boolean heart=slot==27;
        if(!heart&&(slot<29||slot>33))return;
        b.used=true;
        Bukkit.getScheduler().runTask(forge.plugin,()->{
            if(!p.isOnline()||!Forge.tester(p)||p.getOpenInventory().getTopInventory()!=b.inventory)return;
            p.closeInventory();
            var inv=p.getInventory();
            if(inv.getHeldItemSlot()!=b.slot||!b.weapon.equals(hand(p)))return;
            var plan=new InventoryStorage(inv);
            int price;
            String name;
            if(heart){
                price=512;
                name="serce_odlewnika";
                if(!plan.withdraw(price,currency::isShard)){p.sendMessage("§cPotrzebujesz 512 odłamków.");return;}
                if(!plan.add(Artifacts.heart(),1)){p.sendMessage("§cZwolnij miejsce w plecaku.");return;}
            }else{
                Rune r=Rune.values()[slot-29];
                var item=inv.getItemInMainHand().clone();
                int owned=Rune.flags(item,"unlocked"), active=Rune.active(item);
                int next=Rune.toggle(active,r);
                if(next==active){p.sendMessage("§eNajpierw wyłącz jedną z dwóch aktywnych run.");return;}
                name="runa_"+r.name();
                price=r.in(owned)?0:128;
                if(price>0&&!plan.withdraw(price,currency::isShard)){p.sendMessage("§cPotrzebujesz 128 odłamków.");return;}
                item.editMeta(meta->{
                    var data=meta.getPersistentDataContainer();
                    data.set(Relic.key("unlocked"),PersistentDataType.INTEGER,owned|r.bit());
                    data.set(Relic.key("sockets"),PersistentDataType.INTEGER,next);
                });
                describe(item,b.weapon.rank);
                if(!plan.replace(b.slot,inv.getItemInMainHand(),item))return;
            }
            plan.commit();
            if(price>0)transactions.logPurchase(p,name,price,1);
            p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,1.3f);
            if(heart)p.sendMessage("§6Serce Odlewnika • trzymaj w drugiej ręce z bronią IV+");
            else open(p);
        });
    }
    void open(Player p){
        Weapon w=hand(p);
        if(!Forge.tester(p))return;
        if(w==null){p.sendMessage("§eWeź miecz, kuszę lub kostur Rezonansu do głównej ręki.");return;}
        var bench=new Bench(w,p.getInventory().getHeldItemSlot());
        var inv=bench.inventory;
        int balance=Arrays.stream(p.getInventory().getStorageContents()).filter(currency::isShard).mapToInt(ItemStack::getAmount).sum();
        inv.setItem(4,p.getInventory().getItemInMainHand().clone());
        for(int i=1;i<=6;i++){
            boolean unlocked=w.level()>=i;
            inv.setItem(i+9,icon(unlocked?Material.LIME_STAINED_GLASS_PANE:i==w.level()+1?Material.ORANGE_STAINED_GLASS_PANE:Material.GRAY_STAINED_GLASS_PANE,
                ROMAN[i]+" • "+w.unlock(i),unlocked?AQUA:GOLD,unlocked?"Odblokowano":"Wymaga poprzedniego poziomu"));
        }
        inv.setItem(19,icon(Material.WRITABLE_BOOK,w.objective(),AQUA,w.progress(),"Widmo treningowe nie liczy się do misji."));
        inv.setItem(25,icon(Material.AMETHYST_SHARD,"Odłamki • "+balance,GOLD,"Koszt awansu • "+w.rank.price()));
        if(w.level()==6)inv.setItem(22,icon(Material.NETHER_STAR,w.objective(),GOLD,w.evolution(w.hunter())));
        else if(!w.rank.ready())inv.setItem(22,icon(Material.BARRIER,"Dokończ misję",0xff8877,w.progress(),w.next()));
        else if(w.level()<5)inv.setItem(22,icon(Material.ANVIL,"Przekuj • "+w.rank.price()+" odłamków",GOLD,w.next(),"Kliknij lewym przyciskiem, aby zapłacić."));
        else{
            inv.setItem(21,icon(Material.NETHERITE_AXE,"Łowca • 512 odłamków",GOLD,w.evolution(true),"+25% obrażeń finału przeciw bossom","Wybór na stałe • kliknij, aby zapłacić"));
            inv.setItem(23,icon(Material.DIAMOND_HOE,"Żniwiarz • 512 odłamków",AQUA,w.evolution(false),"+15% obrażeń finału przeciw zwykłym mobom","Większy obszar lub dodatkowy cel salwy","Wybór na stałe • kliknij, aby zapłacić"));
        }
        inv.setItem(27,Artifacts.heartIcon());
        int owned=Rune.flags(inv.getItem(4),"unlocked");
        for(var rune:Rune.values()){
            boolean on=w.has(rune);
            inv.setItem(29+rune.ordinal(),icon(on?Material.LIME_DYE:rune.in(owned)?Material.AMETHYST_SHARD:Material.ECHO_SHARD,
                rune.title+(on?" • aktywna":""),on?AQUA:GOLD,rune.info,
                rune==Rune.ECHO||rune==Rune.OFFERING?switch(w.type){
                    case OSTRZE -> "Fala • PPM";
                    case KUSZA -> "Trzeci strzał";
                    default -> "Implozja wiru";
                }:"Efekt pasywny",
                rune.in(owned)?on?"Wyłącz bezpłatnie":"Włącz bezpłatnie":"Kup i włącz • 128 odłamków",
                "Na tej broni • maks. 2 aktywne"));
        }
        p.openInventory(inv);
    }
    @EventHandler public void drag(InventoryDragEvent e){
        if(e.getView().getTopInventory().getHolder() instanceof Bench)e.setCancelled(true);
    }
    @EventHandler public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof Bench b))return;
        e.setCancelled(true);
        if(b.used||!(e.getWhoClicked() instanceof Player p)||!Forge.tester(p)||e.getClick()!=ClickType.LEFT
                ||!e.getCursor().getType().isAir())return;
        int slot=e.getRawSlot();
        if(slot>=27){extras(p,b,slot);return;}
        if(!b.weapon.rank.ready())return;
        if(b.weapon.level()==5?slot!=21&&slot!=23:slot!=22)return;
        b.used=true;
        Path choice=slot==21?Path.HUNTER:slot==23?Path.REAPER:Path.NONE;
        Bukkit.getScheduler().runTask(forge.plugin,()->{
            if(!p.isOnline()||!Forge.tester(p)||p.getOpenInventory().getTopInventory()!=b.inventory)return;
            p.closeInventory();
            var inv=p.getInventory();
            if(inv.getHeldItemSlot()!=b.slot||!b.weapon.equals(hand(p))){
                p.sendMessage("§cBroń się zmieniła. Otwórz kuźnię ponownie.");return;
            }
            var upgraded=inv.getItemInMainHand().clone();
            var rank=b.weapon.rank.advance(choice);
            describe(upgraded,rank);
            var plan=new InventoryStorage(inv);
            int price=b.weapon.rank.price();
            if(!plan.withdraw(price,currency::isShard)){
                p.sendMessage("§cPotrzebujesz "+price+" odłamków. Postęp został zachowany.");return;
            }
            if(!plan.replace(b.slot,inv.getItemInMainHand(),upgraded))return;
            plan.commit();
            transactions.logPurchase(p,"awans_"+b.weapon.type.name()+"_"+rank.level()+"_"+choice,price,1);
            p.playSound(p.getLocation(),Sound.BLOCK_ANVIL_USE,.62f,1.4f);
            p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.56f,1.3f);
            Fx.ring(p.getLocation().add(0,1,0),1.6,42,Fx.GOLD);
            p.sendMessage("§6✦ "+b.weapon.type.name+" • "+ROMAN[rank.level()]+" §b"+hand(p).objective());
        });
    }
}
