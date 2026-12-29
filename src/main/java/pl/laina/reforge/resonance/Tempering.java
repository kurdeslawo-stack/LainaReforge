package pl.laina.reforge.resonance;

import java.util.*;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import pl.laina.reforge.LainaReforgePlugin;
import pl.laina.reforge.service.*;
import static pl.laina.reforge.resonance.WeaponRank.*;
import static pl.laina.reforge.resonance.Relic.line;

/** The serial, mission and specialization travel with the actual item, including during trades. */
final class Tempering implements Listener {
    private static final NamespacedKey PREVIOUS=Relic.key("forge_progress_v2");
    static final NamespacedKey VERSION=Relic.key("forge_progress_v3");
    private static final NamespacedKey PACT=Relic.key("pact");
    static final NamespacedKey XP=Relic.key("glory");
    private static final String[] TITLES={"","Uśpiona","Rozbudzona","Nasycona","Niestabilna","Legendarna","Boska"};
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

    record Weapon(Relic type,String id,WeaponRank rank,int runes,int xp,Curse curse) {
        int mastery(){return Mastery.level(xp);}
        String base(){return switch(type){case OSTRZE -> "ostrze_rezonansu";case KUSZA -> "kusza";default -> "kostur";};}
        NamespacedKey model(String base,boolean full){
            String tier=level()<5?"_l"+level():level()==5?"":reaper()?"_vi_reaper":"_vi";
            return Relic.model(base+tier+(mastery()==100?"_m":"")+(full&&level()>=5?"_full":""));
        }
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
        String objective(){return rank.objective();}
        void trail(Location from,Location to,int duration){
            Motion.streak(from,to,mastery()<40?Motion.HONEY:reaper()?Motion.VIOLET:Motion.SILVER,duration);
            if(mastery()>=70)Motion.streak(from.clone().add(0,.14,0),to.clone().add(0,.14,0),Motion.HONEY,duration+1);
        }
        String unlock(int n){
            return switch(n){
                case 1 -> type==Relic.OSTRZE?"Pełne cięcia":type==Relic.KUSZA?"Strzały • 11 obrażeń":"Impuls • LPM";
                case 2 -> type==Relic.OSTRZE?"Zaćmienie co trzeci cios":type==Relic.KUSZA?"Łańcuch i burza • 13 / 21":"Wir i detonacja • PPM / LPM";
                case 3 -> type==Relic.OSTRZE?"PPM • fala / Shift + PPM • przebicie":type==Relic.KUSZA?"Rykoszet • 3 trafienia ładują kuszę":"Kucnij • prowadź wir / LPM • wystrzał";
                case 4 -> type==Relic.OSTRZE?"Echo cięcia i egzekucja":type==Relic.KUSZA?"Przenoszenie pieczęci i reakcja":"Dusze i reakcja z inną bronią";
                case 5 -> "Shift + F • "+(type==Relic.OSTRZE?"Śmierć Słońca":type==Relic.KUSZA?"Gniew Niebios":"Koniec Rzeczywistości");
                default -> "Przebudzenie • Łowca lub Żniwiarz";
            };
        }
        String progress(){return level()==6?"Mistrzostwo "+mastery()+" / 100 • "+xp+" PD":rank.points()+" / "+rank.goal();}
        String next(){return level()==6?Mastery.Reward.next(mastery()):unlock(level()+1)+" • "+rank.price()+" odł.";}
    }

    static boolean weapon(Relic type){return type==Relic.OSTRZE||type==Relic.KUSZA||type==Relic.KOSTUR;}
    static Weapon read(ItemStack stack){
        Relic type=Relic.read(stack);
        if(!weapon(type)||stack.getAmount()!=1)return null;
        var data=stack.getPersistentDataContainer();
        String id=data.get(SERIAL,PersistentDataType.STRING);
        if(id==null||id.isBlank())return null;
        if(!data.has(RANK))return new Weapon(type,id,WeaponRank.legacy(type.style()),0,0,Curse.NONE);
        try{
            int level=data.getOrDefault(RANK,PersistentDataType.INTEGER,0);
            int points=data.getOrDefault(POINTS,PersistentDataType.INTEGER,0);
            Path choice=Path.valueOf(data.getOrDefault(SPEC,PersistentDataType.STRING,"NONE"));
            int version=data.getOrDefault(VERSION,PersistentDataType.INTEGER,data.getOrDefault(PREVIOUS,PersistentDataType.INTEGER,1));
            int xp=level==6?Math.clamp(data.getOrDefault(XP,PersistentDataType.INTEGER,0),0,1000):0;
            return new Weapon(type,id,WeaponRank.restore(type.style(),version,level,points,choice),Rune.active(stack),xp,
                level>=5?Curse.read(data.getOrDefault(PACT,PersistentDataType.STRING,"NONE")):Curse.NONE);
        }catch(IllegalArgumentException ex){return null;}
    }
    static Weapon hand(Player p){return read(p.getInventory().getItemInMainHand());}
    static int level(Player p){
        Weapon w=hand(p);return w==null?0:w.level();
    }
    static void describe(ItemStack stack,WeaponRank rank){
        Weapon before=read(stack);
        if(before==null)return;
        if(before.type.style()!=rank.style())throw new IllegalArgumentException("Wrong weapon style");
        Weapon w=new Weapon(before.type,before.id,rank,before.runes,before.xp,before.curse);
        stack.editMeta(meta->{
            var data=meta.getPersistentDataContainer();
            int oldSize=data.has(RANK)?10:8;
            var old=meta.lore();
            var lore=new ArrayList<Component>();
            if(old!=null)lore.addAll(old.subList(0,Math.min(3,old.size())));
            while(lore.size()<3)lore.add(Component.empty());
            lore.add(line("◆  POZIOM "+ROMAN[w.level()]+" • "+TITLES[w.level()]+"  ◆",GOLD));
            lore.add(line(w.mastery()>=30?"✧ "+(w.hunter()?"Pieczęć Łowcy":"Pieczęć Żniwiarza")+" • "+w.unlock(5):w.unlock(Math.min(5,w.level())),AQUA));
            lore.add(line(w.objective(),0xffefbf));
            lore.add(line(rank.ready()?"✓ Misja wykonana • odwiedź kowala":w.progress(),rank.ready()?0x68f595:GRAY));
            lore.add(line(w.next(),GOLD));
            lore.add(line(Rune.label(w.runes)+(w.curse==Curse.NONE?"":" • "+w.curse.name),w.curse==Curse.NONE?GRAY:0xf78eac));
            lore.add(line(w.level()==6?w.evolution(w.hunter()):"/rezonans ulepsz",AQUA));
            if(old!=null&&old.size()>oldSize)lore.addAll(old.subList(oldSize,old.size()));
            meta.lore(lore);
            data.remove(Relic.key("trial_victims"));
            data.remove(PREVIOUS);
            data.set(VERSION,PersistentDataType.INTEGER,SCHEMA);
            if(w.mastery()>=10&&meta.displayName()!=null)
                meta.displayName(meta.displayName().color(net.kyori.adventure.text.format.TextColor.color(w.reaper()?0xff75b9:0xffce63)));
            data.set(RANK,PersistentDataType.INTEGER,w.level());
            data.set(POINTS,PersistentDataType.INTEGER,rank.points());
            data.set(SPEC,PersistentDataType.STRING,rank.path().name());
            meta.setItemModel(w.model(w.base(),false));
        });
    }

    static void setXp(ItemStack item,int xp){
        item.editMeta(meta->meta.getPersistentDataContainer().set(XP,PersistentDataType.INTEGER,xp));
        describe(item,read(item).rank());
    }
    void rename(Player p,String[] args){
        Weapon w=hand(p);
        if(w==null||w.mastery()<50){p.sendMessage("§eWymagane mistrzostwo 50.");return;}
        String name=String.join(" ",Arrays.copyOfRange(args,1,args.length)).strip();
        if(name.isBlank()||name.length()>28||!name.chars().allMatch(c->Character.isLetterOrDigit(c)||" -_'".indexOf(c)>=0)){
            p.sendMessage("§e/rezonans nazwa <1–28 liter, cyfr, spacji lub - _ '>");return;
        }
        p.getInventory().getItemInMainHand().editMeta(meta->meta.displayName(line("✦ "+name,w.reaper()?0xff75b9:GOLD)));
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void draw(org.bukkit.event.player.PlayerItemHeldEvent e){
        Player p=e.getPlayer();
        var w=read(p.getInventory().getItem(e.getNewSlot()));
        if(w==null||w.mastery()<5||!Forge.tester(p)||!forge.ready(p,"draw")||forge.quiet.contains(p.getUniqueId()))return;
        forge.cd(p,"draw",20);
        if(w.mastery()>=15)p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.4f,w.hunter()?1.5f:.85f);
        forge.eclipse.run(p,1,w.mastery()>=50?10:1,i->{
            var current=hand(p);
            if(current==null||!w.id.equals(current.id)||forge.quiet.contains(p.getUniqueId()))return;
            if(w.mastery()<50)Motion.sparks(p.getLocation().add(0,1,0),p.getEyeLocation().getDirection(),5,w.hunter());
            else Fx.ring(p.getLocation().add(0,.3+i*.14,0),1-i*.085,12,w.reaper()?Fx.UV:Fx.GOLD);
        });
    }
    private static final class Bench implements InventoryHolder {
        final Weapon weapon;
        final int slot;
        final Inventory inventory;
        boolean used;
        Path confirming;
        Curse pending;
        Bench(Weapon w,int slot){
            weapon=w;this.slot=slot;
            inventory=Bukkit.createInventory(this,54,Component.text("Kuźnia • "+w.type.name));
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
        boolean heart=slot==36;
        if(!heart&&(slot<38||slot>42))return;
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
                Rune r=Rune.values()[slot-38];
                var item=inv.getItemInMainHand().clone();
                int owned=Rune.flags(item,"unlocked"), active=Rune.active(item);
                int next=Rune.toggle(active,r);
                if(Integer.bitCount(next)>WeaponRank.sockets(b.weapon.level())&&Integer.bitCount(next)>Integer.bitCount(active)){
                    p.sendMessage("§ePierwsza runa od III poziomu, druga od IV.");return;
                }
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
    private ItemStack specialization(Weapon w,Path path){
        boolean hunter=path==Path.HUNTER;
        var item=icon(w.type.type,(hunter?"Łowca":"Żniwiarz")+(w.level()==6?" • zmiana": " • "+w.rank.price()+" odł."),
            hunter?GOLD:AQUA,w.evolution(hunter),
            hunter?"Finał • +25% na bossów, +10% na elity":"Finał • +15% na zwykłych wrogów",
            hunter?"Premia podlega limitowi obrażeń":"Większy obszar lub dodatkowy cel salwy",
            "Jedna zmiana przed mistrzostwem 10","Kliknij, aby przejrzeć wybór");
        var preview=new Weapon(w.type,w.id,new WeaponRank(w.rank.style(),6,0,path),w.runes,w.xp,w.curse);
        item.editMeta(meta->meta.setItemModel(preview.model(w.base(),false)));
        return item;
    }
    private void cards(Inventory inv,ItemStack stack,Weapon w){
        var style=w.rank.style();
        var daily=WeaponJournal.daily(stack,style);
        for(var card:Mastery.Card.values()){
            boolean done=daily.count(card)==card.goal(style);
            boolean locked=w.level()<6||w.mastery()==100;
            var material=locked?Material.GRAY_DYE:done?Material.LIME_DYE:Material.PAPER;
            inv.setItem(28+card.ordinal()*3,icon(material,card.label(style),done?AQUA:GOLD,
                locked?(w.level()<6?"Dostępne od poziomu VI":"Osiągnięto maksimum PD"):
                (done?"✓ Ukończono":daily.count(card)+" / "+card.goal(style))+" • +"+card.xp+" PD",
                "Wyzwania • "+daily.earned(style)+"/50 PD","Odnowienie o północy • Warszawa"));
        }
    }
    private void pacts(Inventory inv,Weapon w){
        if(w.level()<5){
            inv.setItem(49,icon(Material.TRIPWIRE_HOOK,"Klątwy • od poziomu V",GRAY,"Możesz wybrać jeden pakt PvE lub pozostać bez klątwy."));
            return;
        }
        for(var pact:Curse.values()){
            boolean chosen=w.curse==pact;
            var option=icon(switch(pact){case BLOOD -> Material.REDSTONE;case UNSTABLE -> Material.ECHO_SHARD;default -> Material.MILK_BUCKET;},
                (chosen?"✓ ":"")+pact.name,chosen?AQUA:GOLD,pact.benefit,pact.cost,
                pact==Curse.BLOOD?"Wymaga ponad 4 HP • nie działa podczas Długu":"Dotyczy wyłącznie finału PvE",
                chosen?"Aktualny wybór":"Kliknij, potem potwierdź pieczęcią po prawej");
            if(pact!=Curse.NONE)option.editMeta(m->m.setItemModel(Relic.model(pact.model)));
            inv.setItem(switch(pact){case BLOOD -> 46;case NONE -> 48;case UNSTABLE -> 50;},option);
        }
        inv.setItem(52,icon(Material.PAPER,"Pieczęć • wybierz pakt",GRAY,"Zmiana bezpłatna • jeden pakt na broń","Sparing wyłącza obie klątwy."));
    }
    private void pact(Player p,Bench b,int slot){
        if(b.weapon.level()<5||forge.duel.joined(p)||!b.weapon.equals(hand(p))||p.getInventory().getHeldItemSlot()!=b.slot)return;
        if(slot!=52){
            Curse picked=switch(slot){case 46 -> Curse.BLOOD;case 48 -> Curse.NONE;case 50 -> Curse.UNSTABLE;default -> null;};
            if(picked==null)return;
            b.pending=picked==b.weapon.curse?null:picked;
            if(b.pending==null){pacts(b.inventory,b.weapon);return;}
            b.inventory.setItem(52,icon(Material.ANVIL,"Potwierdź • "+picked.name,GOLD,picked.benefit,picked.cost,"Zamknij kuźnię, aby anulować"));
            return;
        }
        if(b.pending==null)return;
        b.used=true;
        Bukkit.getScheduler().runTask(forge.plugin,()->{
            if(!p.isOnline()||!Forge.tester(p)||p.getOpenInventory().getTopInventory()!=b.inventory)return;
            p.closeInventory();
            var inv=p.getInventory();
            if(forge.duel.joined(p)||inv.getHeldItemSlot()!=b.slot||!b.weapon.equals(hand(p)))return;
            var copy=inv.getItemInMainHand().clone();
            copy.editMeta(m->{
                var data=m.getPersistentDataContainer();
                if(b.pending==Curse.NONE)data.remove(PACT);
                else data.set(PACT,PersistentDataType.STRING,b.pending.name());
            });
            describe(copy,b.weapon.rank);
            inv.setItem(b.slot,copy);
            p.sendMessage("§d✦ "+b.weapon.type.name+" • "+b.pending.name);
            if(!forge.quiet.contains(p.getUniqueId()))p.playSound(p.getLocation(),Sound.BLOCK_RESPAWN_ANCHOR_CHARGE,.45f,1.2f);
        });
    }
    void open(Player p){
        Weapon w=hand(p);
        if(!Forge.tester(p))return;
        if(w==null){p.sendMessage("§eWeź miecz, kuszę lub kostur Rezonansu do głównej ręki.");return;}
        var bench=new Bench(w,p.getInventory().getHeldItemSlot());
        var inv=bench.inventory;
        int balance=Arrays.stream(p.getInventory().getStorageContents()).filter(currency::isShard).mapToInt(ItemStack::getAmount).sum();
        var stack=p.getInventory().getItemInMainHand();
        inv.setItem(1,icon(Material.WRITTEN_BOOK,"Historia • "+w.type.name,AQUA,WeaponJournal.lines(stack,w)));
        inv.setItem(4,stack.clone());
        inv.setItem(43,icon(Material.BLAZE_POWDER,"Duety • wspólny cel w 2 s",AQUA,
            "Dwie osoby • różne bronie V+ • PvE","Miecz • trzeci pełny cios","Kusza • 12+ bloków lub rykoszet",
            "Kostur • pełna implozja","Premie i zasady • /rezonans duet"));
        var rewards=Arrays.stream(Mastery.Reward.values()).map(r->(w.mastery()>=r.level?"✓ ":"◇ ")+r.label()).toArray(String[]::new);
        inv.setItem(7,icon(Material.NETHER_STAR,"Mistrzostwo • "+w.mastery()+"/100",GOLD,rewards));
        cards(inv,stack,w);
        pacts(inv,w);
        for(int i=1;i<=6;i++){
            boolean unlocked=w.level()>=i;
            inv.setItem(i+9,icon(unlocked?Material.LIME_STAINED_GLASS_PANE:i==w.level()+1?Material.ORANGE_STAINED_GLASS_PANE:Material.GRAY_STAINED_GLASS_PANE,
                ROMAN[i]+" • "+TITLES[i]+" • "+w.unlock(i),unlocked?AQUA:GOLD,unlocked?"Odblokowano":"Wymaga poprzedniego poziomu"));
        }
        String hint=switch(w.level()){
            case 3 -> w.type==Relic.KUSZA?"5 trafień z 12+ bloków, potem 3 rykoszety":"Każdy atak liczy się raz";
            case 4 -> "Pokonaj bossa w ciągu 30 s od techniki";
            case 5 -> w.rank.style().trial+" • 180 s";
            case 6 -> "Zwykły +1 • elita +3 • boss +15 / 25 / 40 PD";
            default -> "Widma treningowe i gracze nie dają postępu";
        };
        inv.setItem(19,icon(Material.WRITABLE_BOOK,w.objective(),AQUA,w.progress(),hint));
        int missing=Math.max(0,w.rank.price()-balance);
        inv.setItem(25,icon(Material.AMETHYST_SHARD,"Odłamki • "+balance,GOLD,
            w.level()==6?"Osiągnięto poziom VI":"Koszt awansu • "+w.rank.price(),missing>0?"Brakuje • "+missing:""));
        if(w.level()==6){
            inv.setItem(22,icon(Material.EXPERIENCE_BOTTLE,w.progress(),GOLD,w.evolution(w.hunter()),
                w.next(),w.mastery()>=50?"/rezonans nazwa <tekst>":"Własna nazwa od mistrzostwa 50"));
            if(w.rank.canSwitch(w.xp,WeaponJournal.switched(stack)))
                inv.setItem(23,specialization(w,w.hunter()?Path.REAPER:Path.HUNTER));
            else inv.setItem(23,icon(Material.TRIPWIRE_HOOK,"Specjalizacja utrwalona",GRAY,w.objective()));
        }else if(w.level()==5&&!w.rank.ready()){
            int left=forge.progress.seconds(p,w);
            var style=w.rank.style();
            inv.setItem(22,icon(Material.CLOCK,style.trial,GOLD,
                "1 • "+style.trialStep(0),"2 • "+style.trialStep(1),"3 • "+style.trialStep(2),
                left>0?"Pozostało "+left+" s • wróć do walki":"Kliknij, aby rozpocząć • 180 s","Etapy zapisują się na broni",w.progress()));
        }else if(!w.rank.ready())inv.setItem(22,icon(Material.BARRIER,"Dokończ misję",0xff8877,w.progress(),w.next()));
        else if(w.level()<5)inv.setItem(22,icon(Material.ANVIL,"Przekuj • "+w.rank.price()+" odłamków",GOLD,w.next(),"Kliknij lewym przyciskiem, aby zapłacić."));
        else{
            inv.setItem(21,specialization(w,Path.HUNTER));
            inv.setItem(23,specialization(w,Path.REAPER));
        }
        inv.setItem(36,Artifacts.heartIcon());
        int owned=Rune.flags(inv.getItem(4),"unlocked");
        for(var rune:Rune.values()){
            boolean on=w.has(rune);
            inv.setItem(38+rune.ordinal(),icon(on?Material.LIME_DYE:rune.in(owned)?Material.AMETHYST_SHARD:Material.ECHO_SHARD,
                rune.title+(on?" • aktywna":""),on?AQUA:GOLD,rune.info,
                rune==Rune.ECHO||rune==Rune.OFFERING?switch(w.type){
                    case OSTRZE -> "Fala • PPM";
                    case KUSZA -> "Trzeci strzał";
                    default -> "Implozja wiru";
                }:"Efekt pasywny",
                rune.in(owned)?on?"Wyłącz bezpłatnie":"Włącz bezpłatnie":"Kup i włącz • 128 odłamków",
                "Gniazda • "+WeaponRank.sockets(w.level())+"/2 • III i IV"));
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
        if(slot<0||slot>=b.inventory.getSize())return;
        if(slot>=45){pact(p,b,slot);return;}
        if(slot>=36){extras(p,b,slot);return;}
        if(!b.weapon.equals(hand(p))||p.getInventory().getHeldItemSlot()!=b.slot){
            p.sendMessage("§cBroń się zmieniła. Otwórz kuźnię ponownie.");return;
        }
        if(slot==22&&b.weapon.level()==5&&!b.weapon.rank.ready()){
            b.used=true;
            Bukkit.getScheduler().runTask(forge.plugin,()->{
                if(!p.isOnline()||!Forge.tester(p)||p.getOpenInventory().getTopInventory()!=b.inventory)return;
                p.closeInventory();
                if(b.weapon.equals(hand(p))&&forge.progress.seconds(p,b.weapon)==0)forge.progress.begin(p,b.weapon);
            });
            return;
        }
        boolean respec=b.weapon.level()==6;
        if(respec){
            if(!b.weapon.rank.canSwitch(b.weapon.xp,WeaponJournal.switched(p.getInventory().getItemInMainHand())))return;
        }else if(!b.weapon.rank.ready())return;
        if(b.weapon.level()>=5&&(slot==23||!respec&&slot==21)){
            b.confirming=respec?(b.weapon.hunter()?Path.REAPER:Path.HUNTER):slot==21?Path.HUNTER:Path.REAPER;
            String name=b.confirming==Path.HUNTER?"Łowca":"Żniwiarz";
            b.inventory.setItem(22,icon(Material.ANVIL,"Potwierdź • "+name,GOLD,
                respec?"Bezpłatnie • zużyjesz jedyną zmianę":"Koszt • "+b.weapon.rank.price()+" odłamków",
                "Zamknij kuźnię, aby anulować"));
            return;
        }
        if(slot!=22||b.weapon.level()>=5&&b.confirming==null)return;
        b.used=true;
        Path choice=b.confirming==null?Path.NONE:b.confirming;
        Bukkit.getScheduler().runTask(forge.plugin,()->{
            if(!p.isOnline()||!Forge.tester(p)||p.getOpenInventory().getTopInventory()!=b.inventory)return;
            p.closeInventory();
            var inv=p.getInventory();
            if(inv.getHeldItemSlot()!=b.slot||!b.weapon.equals(hand(p))){
                p.sendMessage("§cBroń się zmieniła. Otwórz kuźnię ponownie.");return;
            }
            var upgraded=inv.getItemInMainHand().clone();
            boolean used=WeaponJournal.switched(upgraded);
            if(respec&&!b.weapon.rank.canSwitch(b.weapon.xp,used))return;
            var rank=respec?b.weapon.rank.switchPath(b.weapon.xp,used):b.weapon.rank.advance(choice);
            if(respec)WeaponJournal.lockPath(upgraded);
            describe(upgraded,rank);
            var plan=new InventoryStorage(inv);
            int price=b.weapon.rank.price();
            if(price>0&&!plan.withdraw(price,currency::isShard)){
                p.sendMessage("§cPotrzebujesz "+price+" odłamków. Postęp został zachowany.");return;
            }
            if(!plan.replace(b.slot,inv.getItemInMainHand(),upgraded))return;
            plan.commit();
            if(price>0)transactions.logPurchase(p,"awans_"+b.weapon.type.name()+"_"+rank.level()+"_"+choice,price,1);
            p.playSound(p.getLocation(),Sound.BLOCK_ANVIL_USE,.62f,1.4f);
            p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.56f,1.3f);
            Fx.ring(p.getLocation().add(0,1,0),1.6,42,Fx.GOLD);
            p.sendMessage("§6✦ "+b.weapon.type.name+" • "+ROMAN[rank.level()]+" §b"+hand(p).objective());
        });
    }
}
