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

public enum Relic {
    OSTRZE(Material.NETHERITE_SWORD,"Pożeracz Słońc","LPM • co trzeci celny cios wywołuje zaćmienie","PPM • fala 18 m • finał odnawia falę"),
    KUSZA(Material.CROSSBOW,"Serce Burzy","Przytrzymaj PPM • naciągnij z użyciem strzały","Co trzeci strzał • burza i wtórne uderzenie"),
    KOSTUR(Material.IRON_SWORD,"Berło Osobliwości","PPM • przyciągnij wrogów do wiru","LPM • impuls lub detonacja  |  Shift + PPM • zapora"),
    HELM(Material.NETHERITE_HELMET,"Hełm Nasłuchu","Nasłuch • ostrzega przed ciosem Odlewnika","Trafienie z dystansu • pokazuje HP wroga"),
    PANCERZ(Material.NETHERITE_CHESTPLATE,"Napierśnik Egidy","−60% od mobów • 6 HP na 6 s • co 12 s","Set • 10 HP i kontra • finały odnawiają osłonę"),
    NOGI(Material.NETHERITE_LEGGINGS,"Nogawice Uskoku","Po odrzucie lub detonacji wiru","+20% ruchu na 2 s"),
    BUTY(Material.NETHERITE_BOOTS,"Buty Zapartego Kroku","Automatyczna kotwica na ziemi","75% mniej odrzutu • 4 s"),
    KILOF(Material.NETHERITE_PICKAXE,"Kilof Żyły","Do 6 odsłoniętych rud obok siebie","8 s"),
    SIEKIERA(Material.NETHERITE_AXE,"Siekiera Cieśli","Drewno w drugiej ręce • podmień belki","3 × 3 • 4 s"),
    LOPATA(Material.NETHERITE_SHOVEL,"Łopata Niwelatora","Pusta ręka ścina, ziemia uzupełnia","3 × 3 • 5 s"),
    MOTYKA(Material.NETHERITE_HOE,"Motyka Siewcy","Zbierz i odnów • nasiona w drugiej ręce","3 × 3 • 6 s"),
    NOZYCE(Material.SHEARS,"Nożyce Ogrodnika","Przytnij płaszczyznę liści","3 × 3 • 3 s"),
    WEDKA(Material.FISHING_ROD,"Wędka Echa","Kucnij przy udanym połowie","3 rzuty w promieniu 2 m • szybsze branie");

    public static final int WEAPON_PRICE=WeaponRank.PURCHASE;
    WeaponRank.Style style(){return WeaponRank.Style.valueOf(name());}
    ItemStack issue(Player player){return WeaponJournal.issue(make(),player.getName());}
    final Material type;
    final String name, first, second;
    static NamespacedKey key(String s){ return new NamespacedKey("lainareforge",s); }
    static NamespacedKey model(String s){return new NamespacedKey("laina_rezonans",s);}
    Relic(Material type,String name,String first,String second){
        this.type=type;this.name=name;this.first=first;this.second=second;
    }
    static Component line(String s,int rgb){
        return Component.text(s,TextColor.color(rgb)).decoration(TextDecoration.ITALIC,false);
    }
    public static Relic read(ItemStack i){
        if(i==null||i.getType().isAir()) return null;
        var id=i.getPersistentDataContainer().get(key("relic"),PersistentDataType.STRING);
        if(id!=null)for(var v:values()) if(v.type==i.getType() && v.name().equals(id))return v;
        return null;
    }
    public static ItemStack fresh(ItemStack stack,Player buyer){
        if(read(stack)==null)return stack;
        var copy=stack.clone();
        copy.editMeta(m-> {
            String id=UUID.randomUUID().toString();
            m.getPersistentDataContainer().set(key("serial"),PersistentDataType.STRING,id);
            if(read(stack)==OSTRZE){
                m.getPersistentDataContainer().set(key("resonance_sword"),PersistentDataType.STRING,id);
            }
        });
        return WeaponJournal.issue(copy,buyer.getName());
    }
    static void upgradeInventory(Player p){
        var inv=p.getInventory();
        for(int i=0;i<inv.getSize();i++)upgradeSlot(inv,i);
    }
    static void upgradeSlot(PlayerInventory inv,int slot){
        ItemStack original=inv.getItem(slot);
        if(original==null||original.getType().isAir())return;
        Relic type=read(original);
        if(original.getPersistentDataContainer().has(key(type!=null&&type.ordinal()<3?"ultimate_v7":"odlew_v5"))){
            if(Tempering.weapon(type)&&!original.getPersistentDataContainer().has(Tempering.VERSION)){
                var legacy=original.clone();
                var old=Tempering.read(legacy);
                if(old!=null)Tempering.describe(legacy,old.rank());
                inv.setItem(slot,legacy);
            }
            if(type!=null&&type.isArmor()&&original.getItemMeta().getEquippable().getSlot()!=type.type.getEquipmentSlot()){
                ItemStack repaired=original.clone();
                repaired.editMeta(type::applyEquipment);
                inv.setItem(slot,repaired);
            }
            return;
        }
        ItemStack stack=original.clone();
        if(type==null&&stack.getType()==Material.NETHERITE_SWORD){
            String serial=stack.getPersistentDataContainer().get(key("resonance_sword"),PersistentDataType.STRING);
            if(serial==null||serial.isBlank())return;
            type=OSTRZE;
            stack.editMeta(m->{
                m.getPersistentDataContainer().set(key("relic"),PersistentDataType.STRING,"OSTRZE");
                m.getPersistentDataContainer().set(key("serial"),PersistentDataType.STRING,serial);
                if(m.getAttributeModifiers(Attribute.ATTACK_SPEED)==null)
                    m.addAttributeModifier(Attribute.ATTACK_SPEED,new AttributeModifier(key("tempo"),-2.4,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
                var old=m.lore();
                if(old!=null&&old.size()>2){
                    var retained=new ArrayList<>(old);
                    retained.add(0,Component.empty());
                    m.lore(retained);
                }
            });
        }
        if(type==null)return;
        type.refresh(stack);
        if(Tempering.weapon(type))Tempering.describe(stack,WeaponRank.legacy(type.style()));
        inv.setItem(slot,stack);
    }

    private boolean isArmor(){return this==HELM||this==PANCERZ||this==NOGI||this==BUTY;}
    private void applyEquipment(org.bukkit.inventory.meta.ItemMeta meta){
        var equipment=meta.getEquippable();
        equipment.setSlot(type.getEquipmentSlot());
        equipment.setModel(model("egida"));
        meta.setEquippable(equipment);
    }
    private void refresh(ItemStack stack){
        stack.editMeta(m->{
            boolean oldTool=m.getPersistentDataContainer().has(key("rift_v3"));
            m.setTooltipStyle(model(switch(this){
                case OSTRZE -> "sun";
                case KUSZA -> "storm";
                case KOSTUR -> "void";
                default -> "forge";
            }));
            boolean oldWeapon=m.getPersistentDataContainer().has(key("odlew_v5"))||m.getPersistentDataContainer().has(key("burza_v6"));
            var marker=key(ordinal()<3?"ultimate_v7":"odlew_v5");
            m.getPersistentDataContainer().set(marker,PersistentDataType.BYTE,(byte)1);
            if(ordinal()>=7){
                if(oldTool)return;
                var old=m.lore();
                if(old==null||old.size()<3)return;
                var lore=new ArrayList<>(old);
                if(this==WEDKA)lore.set(2,line(second,0x92b7cc));
                else lore.add(line("4+ bloki • odnowienie o połowę krótsze",0xf3b65e));
                m.lore(lore);
                return;
            }
            if(isArmor()){
                applyEquipment(m);
                m.setItemModel(model("egida_"+name().toLowerCase(Locale.ROOT)));
                m.setEnchantmentGlintOverride(false);
                var armor=(org.bukkit.inventory.meta.ArmorMeta)m;
                if(armor.hasTrim()&&armor.getTrim().getMaterial().equals(org.bukkit.inventory.meta.trim.TrimMaterial.DIAMOND)
                        &&armor.getTrim().getPattern().equals(org.bukkit.inventory.meta.trim.TrimPattern.SILENCE))armor.setTrim(null);
                var armorLore=new ArrayList<>(List.of(line("E G I D A    /    P A N C E R Z",0x71fff2),
                        line(first,0xd7dafb),line(second,0x92b7cc)));
                var old=m.lore();
                if(old!=null&&old.size()>3)armorLore.addAll(old.subList(3,old.size()));
                m.lore(armorLore);
                m.displayName(line("✦ "+name,0x71fff2));
                return;
            }
            int accent=this==OSTRZE?0xffb345:this==KUSZA?0x69eaff:0xc39aff;
            m.displayName(line("✦ "+name,accent).decorate(TextDecoration.BOLD));
            var previous=m.lore();
            var lines=new ArrayList<Component>();
            String[] story=switch(this){
                case OSTRZE -> new String[]{"MIECZ   ✦   ZAĆMIENIE","Gdy zgasł ostatni piec Odlewni,","na ostrzu wciąż wschodziło słońce.",
                    "LPM • Co trzeci pełny cios wywołuje zaćmienie",
                    "PPM • Fala   16 obrażeń   /   18 m   /   5 s",
                    "Zaćmienie natychmiast odnawia falę."};
                case KUSZA -> new String[]{"KUSZA   ✦   BURZA","Kowal złapał piorun w stalową cięciwę.","Grzmot do dziś próbuje się uwolnić.",
                    "Przytrzymaj PPM • naciągnij strzałę",
                    "Co trzeci strzał   21 + 5 od III poziomu",
                    "PPM • strzel   /   13 obrażeń i łańcuch"};
                default -> new String[]{"BERŁO   ✦   OSOBLIWOŚĆ","W jego rdzeniu zamknięto ciszę.","Nawet światło wpada do środka.",
                    "PPM • Wir   14–28 obrażeń   /   8 s",
                    "LPM • Impuls za 10 lub detonacja wiru",
                    "Shift + PPM • Zapora   /   Dłuższy wir bije mocniej."};
            };
            lines.add(line(story[0],accent));
            lines.add(line(story[1],0xbdb6cf));
            lines.add(line(story[2],0xbdb6cf));
            lines.add(line("◆ ━━━━━━━━━━━━━━━━━━━━━ ◆",accent));
            for(int i=3;i<story.length;i++)lines.add(line(story[i],i==3?0xffedce:0xb6d5e7));
            lines.add(line("Shift + F   ✦   "+switch(this){
                case OSTRZE -> "Śmierć Słońca";
                case KUSZA -> "Gniew Niebios";
                default -> "Koniec Rzeczywistości";
            }+"   /   100%",accent));
            int header=oldWeapon?7:3;
            if(previous!=null&&previous.size()>header)lines.addAll(previous.subList(header,previous.size()));
            m.lore(lines);
            m.setItemModel(model(this==KOSTUR?"kostur":this==OSTRZE?"ostrze_rezonansu":"kusza"));
            if(this==OSTRZE){
                var mods=m.getAttributeModifiers(Attribute.ATTACK_DAMAGE);
                if(mods!=null)for(var mod:List.copyOf(mods))if(mod.getKey().equals(key("blade")))
                    m.removeAttributeModifier(Attribute.ATTACK_DAMAGE,mod);
                m.addAttributeModifier(Attribute.ATTACK_DAMAGE,new AttributeModifier(key("blade"),10,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
            }
        });
    }
    public ItemStack make(){return make(true);}
    ItemStack make(boolean progression){
        ItemStack item=new ItemStack(type);
        item.editMeta(m->{
            String id=UUID.randomUUID().toString();
            var data=m.getPersistentDataContainer();
            data.set(key("relic"),PersistentDataType.STRING,name());
            data.set(key("serial"),PersistentDataType.STRING,id);
            m.displayName(line("✦ "+name,0x71fff2));
            var lore=new ArrayList<>(List.of(line("R E Z O N A N S    /    "+(ordinal()<3?"BROŃ":ordinal()<7?"EGIDA":"WARSZTAT"),0xf3b65e),
                    line(first,0xd7dafb),line(second,0x92b7cc)));
            if(ordinal()>=7&&this!=WEDKA)lore.add(line("Kucnij • dwukrotny PPM na bloku",0x71fff2));
            m.lore(lore);
            m.addEnchant(Enchantment.MENDING,1,true);
            m.addEnchant(Enchantment.UNBREAKING,3,true);
            if(ordinal()<3||ordinal()>=7)m.setEnchantmentGlintOverride(false);
            if(ordinal()>=7)m.setItemModel(model(name().toLowerCase(Locale.ROOT)));
            switch(this){
                case OSTRZE -> {
                    m.setItemModel(model("ostrze_rezonansu"));
                    data.set(key("resonance_sword"),PersistentDataType.STRING,id);
                    m.addEnchant(Enchantment.SHARPNESS,5,true);

                    m.addAttributeModifier(Attribute.ATTACK_SPEED,new AttributeModifier(key("tempo"),-2.4,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
                }
                case KUSZA -> {m.setItemModel(model("kusza"));m.addEnchant(Enchantment.QUICK_CHARGE,3,true);}
                case KOSTUR -> {m.setItemModel(model("kostur"));m.addEnchant(Enchantment.KNOCKBACK,3,true);}
                case HELM,PANCERZ,NOGI,BUTY -> {
                    m.addEnchant(Enchantment.PROTECTION,4,true);
                    if(this==BUTY)m.addEnchant(Enchantment.FEATHER_FALLING,4,true);
                }
                case WEDKA -> {m.addEnchant(Enchantment.LURE,3,true);m.addEnchant(Enchantment.LUCK_OF_THE_SEA,3,true);}
                default -> m.addEnchant(Enchantment.EFFICIENCY,5,true);
            }
        });
        refresh(item);
        if(progression&&Tempering.weapon(this))Tempering.describe(item,WeaponRank.start(style()));
        return item;
    }
    static boolean full(Player p){
        var e=p.getInventory();
        return read(e.getHelmet())==HELM && read(e.getChestplate())==PANCERZ && read(e.getLeggings())==NOGI && read(e.getBoots())==BUTY;
    }
}
