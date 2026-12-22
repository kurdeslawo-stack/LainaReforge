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

/** Local counterparts of the two mutually exclusive profiles, isolated from production enchantments. */
final class Matrix implements Listener {
    static final NamespacedKey PROFILE=Relic.key("profile");
    static final NamespacedKey BOOK=Relic.key("profile_book");
    static final String[] NAMES={"Świetność V","Berserk V","Tarcza życia IV","Tarcza knura IV"};
    final Forge forge;
    Matrix(Forge forge){this.forge=forge;}
    int profile(ItemStack s){
        return Relic.read(s)==null?-1:s.getPersistentDataContainer().getOrDefault(PROFILE,PersistentDataType.INTEGER,-1);
    }
    ItemStack book(int i){
        var b=new ItemStack(Material.ENCHANTED_BOOK);
        b.editMeta(m->{
            m.displayName(Relic.line("Matryca • "+NAMES[i],0xd3a8ff));
            m.getPersistentDataContainer().set(BOOK,PersistentDataType.INTEGER,i);
            m.lore(List.of(Relic.line("Księga szkoleniowa • Odlewnia",0x71fff2)));
        });
        return b;
    }
    void books(Player p){
        if(Arrays.stream(p.getInventory().getStorageContents()).filter(Objects::isNull).count()<4){p.sendMessage("§cPotrzebne cztery miejsca.");return;}
        for(int i=0;i<4;i++)p.getInventory().addItem(book(i));
        p.sendMessage("§bWeź Ostrze albo element zbroi do ręki i użyj Matrycy w /reforge sklep.");
    }
    void switchProfile(Player p,boolean confirm){
        if(forge.arena.running&&p.getWorld()==forge.arena.world||forge.cooling(p,"combat")){
            p.sendMessage("§7Matryca wymaga 30 s spokoju poza walką.");return;}
        var inv=p.getInventory();var held=inv.getItemInMainHand();
        Relic r=Relic.read(held);
        if(r==null||r!=Relic.OSTRZE&&(r.ordinal()<3||r.ordinal()>6)){
            p.sendMessage("§7Trzymaj Ostrze lub część Egidy.");return;}
        int old=profile(held),base=r==Relic.OSTRZE?0:2,active=old<0?base:old^1;
        if(old<0){
            if(!inv.containsAtLeast(book(base),1)||!inv.containsAtLeast(book(base+1),1)){
                p.sendMessage("§7Brak dwóch ksiąg. Testowo • /rezonans ksiegi");return;}
            if(!confirm){
                p.sendMessage("§6Zużyjesz "+NAMES[base]+" i "+NAMES[base+1]+". §fPotwierdź trzymając ten przedmiot • /rezonans matryca tak");return;}
        }
        var result=held.clone();
        result.editMeta(m->{
            var lore=new ArrayList<>(Objects.requireNonNullElse(m.lore(),List.<Component>of()));
            if(old>=0)lore.remove(Relic.line("Matryca • "+NAMES[old],0xe8a7ff));
            lore.add(Relic.line("Matryca • "+NAMES[active],0xe8a7ff));
            m.lore(lore);
            m.getPersistentDataContainer().set(PROFILE,PersistentDataType.INTEGER,active);
        });
        if(old<0)inv.removeItem(book(base),book(base+1));
        inv.setItemInMainHand(result);
        p.playSound(p.getLocation(),Sound.BLOCK_ENCHANTMENT_TABLE_USE,.7f,1.3f);
        p.sendMessage("§d✦ Matryca • "+NAMES[active]);
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void profiles(EntityDamageByEntityEvent e){
        if(e.getDamager() instanceof Player p&&!forge.eclipse.casting(p)&&Forge.tester(p)&&(e.getEntity() instanceof Enemy||forge.duel.opponents(p,e.getEntity()))&&
                e.getCause()==EntityDamageEvent.DamageCause.ENTITY_ATTACK){
            int active=profile(p.getInventory().getItemInMainHand());
            double ratio=p.getHealth()/p.getAttribute(Attribute.MAX_HEALTH).getValue();
            if(active==0||active==1)e.setDamage(e.getDamage()*Balance.multiplier(active,ratio));
        }
        if(e.getEntity() instanceof Player p&&Forge.tester(p)&&e.getDamageSource().getCausingEntity() instanceof Enemy mob){
            int kind=mob instanceof AbstractSkeleton||mob instanceof Zombie||mob instanceof Phantom||mob instanceof Wither?2:
                    mob instanceof PiglinAbstract||mob instanceof Hoglin?3:-1;
            if(kind<0)return;
            long pieces=Arrays.stream(p.getInventory().getArmorContents()).filter(it->profile(it)==kind).count();
            if(java.util.concurrent.ThreadLocalRandom.current().nextDouble()<.08*pieces){
                double blocked=e.getFinalDamage();
                if(blocked<=0)return;
                e.setCancelled(true);
                Forge.hud(p,String.format(Locale.ROOT,"✦ %s • zablokowano %.1f HP",NAMES[kind],blocked));
                forge.eclipse.defend(p,false);
            }
        }
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void combat(EntityDamageEvent e){
        if(e.getFinalDamage()<=0)return;
        if(e.getDamageSource().getCausingEntity() instanceof Player p)forge.cd(p,"combat",600);
        if(e.getEntity() instanceof Player p)forge.cd(p,"combat",600);
    }
}
