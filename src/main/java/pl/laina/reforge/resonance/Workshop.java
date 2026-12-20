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

import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.data.*;
import org.bukkit.inventory.meta.Damageable;

final class Workshop implements Listener {
    final Forge forge;
    Workshop(Forge f){forge=f;}
    record Change(Block b,BlockData before,BlockData after,Material cost,boolean drop){}
    record Plan(Block root,Relic relic,ItemStack tool,ItemStack supply,List<Change> list,int expires){}
    record Spot(Location pos,int remaining,int expires){}
    final Map<UUID,Plan> plans=new HashMap<>();
    final Map<UUID,Spot> spots=new HashMap<>();
    void clear(Player p){plans.remove(p.getUniqueId());spots.remove(p.getUniqueId());}
    static boolean ore(Material m){return m.name().endsWith("_ORE");}
    static boolean allowed(Player p,Block b){
        return p.getWorld()==b.getWorld()&&p.getWorld().getWorldBorder().isInside(b.getLocation())
            &&p.getEyeLocation().distanceSquared(b.getLocation().add(.5,.5,.5))<=Math.pow(p.getAttribute(Attribute.BLOCK_INTERACTION_RANGE).getValue()+.3,2);
    }
    boolean visible(Player p,Block b){
        if(!allowed(p,b))return false;
        Vector v=b.getLocation().add(.5,.5,.5).subtract(p.getEyeLocation()).toVector();
        var ray=b.getWorld().rayTraceBlocks(p.getEyeLocation(),v,v.length()+.01,FluidCollisionMode.NEVER,true);
        return ray==null||b.equals(ray.getHitBlock());
    }
    final Map<Material,Material> crops=Map.of(Material.WHEAT_SEEDS,Material.WHEAT, Material.CARROT,Material.CARROTS,
        Material.POTATO,Material.POTATOES,Material.BEETROOT_SEEDS,Material.BEETROOTS);
    static boolean wood(Material a,Material b){
        return Tag.PLANKS.isTagged(a)&&Tag.PLANKS.isTagged(b)||Tag.LOGS.isTagged(a)&&Tag.LOGS.isTagged(b);
    }
    List<Change> plan(Player p,Relic r,Block b,BlockFace face,ItemStack supply){
        List<Change> list=new ArrayList<>();
        Material held=supply.getType(),base=b.getType();
        if(r==Relic.KILOF){
            if(!ore(base))return list;
            Set<Block> seen=new HashSet<>();Queue<Block> queue=new ArrayDeque<>();queue.add(b);
            while(!queue.isEmpty()&&list.size()<6){
                Block at=queue.remove();
                if(!seen.add(at)||at.getType()!=base||!visible(p,at))continue;
                list.add(new Change(at,at.getBlockData(),Material.AIR.createBlockData(),null,true));
                for(BlockFace f:List.of(BlockFace.NORTH,BlockFace.SOUTH,BlockFace.EAST,BlockFace.WEST,BlockFace.UP,BlockFace.DOWN))queue.add(at.getRelative(f));
            }
            return list;
        }
        Map<Material,Integer> count=new HashMap<>();
        boolean vertical=(r==Relic.SIEKIERA||r==Relic.NOZYCE)&&face.getModY()==0;
        List<Block> area=new ArrayList<>();
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)area.add(b.getRelative(vertical&&face.getModX()!=0?0:x,vertical?z:0,vertical?face.getModX()!=0?x:0:z));
        area.sort(Comparator.comparingDouble((Block q)->q.getLocation().distanceSquared(b.getLocation())).thenComparingInt(Block::getZ).thenComparingInt(Block::getX));
        for(Block pos:area){
            Block at=pos;Material mat=at.getType();
            Material cost=null;BlockData next=Material.AIR.createBlockData();boolean drop=true;
            switch(r){
                case SIEKIERA -> {
                    if(mat!=base||held==mat||!wood(mat,held)||supply.hasItemMeta())continue;
                    next=held.createBlockData();cost=held;
                    if(next instanceof Orientable o&&at.getBlockData() instanceof Orientable old)o.setAxis(old.getAxis());
                }
                case NOZYCE -> {
                    if(base!=mat||!Tag.LEAVES.isTagged(mat))continue;
                    if(at.getBlockData() instanceof Leaves l&&l.isWaterlogged())continue;
                }
                case LOPATA -> {
                    if(held==Material.DIRT&&!supply.hasItemMeta()){
                        if(!at.getType().isAir()||!at.getRelative(BlockFace.DOWN).getType().isSolid())continue;
                        if(!at.getWorld().getNearbyEntities(new org.bukkit.util.BoundingBox(at.getX(),at.getY(),at.getZ(),at.getX()+1,at.getY()+1,at.getZ()+1)).isEmpty())continue;
                        next=Material.DIRT.createBlockData();cost=held;drop=false;
                    }else if(!supply.isEmpty()||mat!=Material.DIRT&&mat!=Material.GRASS_BLOCK||!at.getRelative(BlockFace.UP).getType().isAir())continue;
                }
                case MOTYKA -> {
                    if(!crops.containsValue(mat)||!(at.getBlockData() instanceof Ageable crop)||crop.getAge()!=crop.getMaximumAge())continue;
                    cost=supply.isEmpty()?crops.entrySet().stream().filter(e->e.getValue()==mat).findFirst().orElseThrow().getKey():held;
                    if(!crops.containsKey(cost)||supply.hasItemMeta())continue;
                    next=crops.get(cost).createBlockData();
                }
                default -> {continue;}
            }
            if(!visible(p,at))continue;
            if(cost!=null){
                int n=count.merge(cost,1,Integer::sum);
                if(!supply.isEmpty()?supply.getAmount()<n:!p.getInventory().containsAtLeast(new ItemStack(cost),n))continue;
            }
            list.add(new Change(at,at.getBlockData(),next,cost,drop));
        }
        return list;
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void use(PlayerInteractEvent e){
        if(e.getHand()!=EquipmentSlot.HAND||e.getAction()!=Action.RIGHT_CLICK_BLOCK)return;
        Player p=e.getPlayer();Relic r=Relic.read(e.getItem());
        if(!Forge.tester(p)||!p.isSneaking()||r==null||r.ordinal()<7||r==Relic.WEDKA)return;
        e.setCancelled(true);Block b=e.getClickedBlock();
        if(p.getWorld()==forge.arena.world){forge.arena.exercise(p,r,b);return;}
        if(p.getWorld()!=Bukkit.getWorlds().getFirst()||p.getGameMode()!=GameMode.SURVIVAL){Forge.hud(p,"Warsztat • tryb przetrwania w świecie głównym");return;}
        if(forge.cooling(p,r.name()))return;
        UUID id=p.getUniqueId();
        var inv=p.getInventory();var tool=inv.getItemInMainHand();var supply=inv.getItemInOffHand();
        Plan old=plans.remove(id);
        var list=plan(p,r,b,e.getBlockFace(),supply);
        if(list.isEmpty()){Forge.hud(p,"Brak widocznych bloków lub odpowiednich materiałów.");return;}
        if(old==null||!old.root.equals(b)||old.relic!=r||old.expires<=forge.tick){
            plans.put(id,new Plan(b,r,tool.clone(),supply.clone(),list,forge.tick+80));
            Forge.hud(p,"Zmiany • "+list.size()+"  ✦  PPM ponownie w 4 s");return;
        }
        if(!old.list.equals(list)||!tool.equals(old.tool)||!supply.equals(old.supply)){
            Forge.hud(p,"Zmiana podglądu • anulowano.");return;}
        if(tool.getType().getMaxDurability()-((Damageable)tool.getItemMeta()).getDamage()<=list.size()){
            Forge.hud(p,"Zbyt mała trwałość.");return;}
        for(Change c:list){
            if(c.drop){
                var test=new BlockBreakEvent(c.b,p);
                if(!test.callEvent()||!test.isDropItems()){Forge.hud(p,"Teren chroniony.");return;}
            }
            if(c.cost!=null){
                var place=new BlockPlaceEvent(c.b,c.b.getState(),c.b.getRelative(BlockFace.DOWN),new ItemStack(c.cost),p,true,EquipmentSlot.OFF_HAND);
                if(!place.callEvent()||!place.canBuild()){Forge.hud(p,"Budowa zabroniona.");return;}
            }
        }
        if(!inv.getItemInMainHand().equals(old.tool)||!inv.getItemInOffHand().equals(old.supply)
                ||!list.equals(plan(p,r,b,e.getBlockFace(),supply)))return;
        int n=(int)list.stream().filter(c->c.cost!=null).count();
        if(!supply.isEmpty()&&n>0){supply.setAmount(supply.getAmount()-n);inv.setItemInOffHand(supply);}
        else for(Change c:list)if(c.cost!=null)inv.removeItem(new ItemStack(c.cost));
        for(Change c:list){
            if(c.drop)c.b.breakNaturally(tool,true,true);
            if(c.after.getMaterial()!=Material.AIR)c.b.setBlockData(c.after,false);
        }
        p.damageItemStack(EquipmentSlot.HAND,list.size());
        int base=switch(r){case KILOF->160;case SIEKIERA->80;case LOPATA->100;case MOTYKA->120;default->60;};
        int delay=Balance.workDelay(base,list.size());
        forge.cd(p,r.name(),delay);
        p.playSound(b.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,1,.85f);Forge.hud(p,"✦ Warsztat • "+list.size()+" zmian • "+(delay/20.)+" s"+(delay<base?" • −50%":""));
    }
    @EventHandler(ignoreCancelled=true)
    public void fish(PlayerFishEvent e){
        Player p=e.getPlayer();if(!Forge.tester(p)||Relic.read(p.getInventory().getItemInMainHand())!=Relic.WEDKA)return;
        if(e.getState()==PlayerFishEvent.State.CAUGHT_FISH&&p.isSneaking()){
            spots.put(p.getUniqueId(),new Spot(e.getHook().getLocation(),3,forge.tick+600));Forge.hud(p,"Echo • zapisano miejsce połowu");
        }else if(e.getState()==PlayerFishEvent.State.FISHING){
            Spot s=spots.remove(p.getUniqueId());
            if(s==null||s.expires<=forge.tick||s.pos.getWorld()!=p.getWorld()||s.pos.distanceSquared(p.getLocation())>576)return;
            if(s.remaining>1)spots.put(p.getUniqueId(),new Spot(s.pos,s.remaining-1,s.expires));
            Bukkit.getScheduler().runTaskLater(forge.plugin,()->{
                if(e.getHook().isValid()&&e.getHook().getWorld()==s.pos.getWorld()){
                    var hook=e.getHook();
                    double distance=s.pos.distance(hook.getLocation());
                    boolean bonus=distance<=2&&s.expires>forge.tick&&hook.isInWater()&&hook.getShooter()==p&&
                            p.isOnline()&&Relic.read(p.getInventory().getItemInMainHand())==Relic.WEDKA;
                    if(bonus&&hook.getWaitTime()>1)hook.setWaitTime(Math.max(1,hook.getWaitTime()/2));
                    else bonus=false;
                    Fx.ring(s.pos,.55,14,bonus?Fx.GOLD:Fx.ICE);
                    Forge.hud(p,String.format(Locale.ROOT,"Echo • %.1f m%s",distance,bonus?" • połowa oczekiwania":""));
                }
            },24L);
        }
    }
    void update(){
        if(forge.tick%5!=0)return;
        spots.values().removeIf(s->s.expires<=forge.tick);
        plans.entrySet().removeIf(e->{
            Player p=Bukkit.getPlayer(e.getKey());Plan plan=e.getValue();
            if(p==null||p.getWorld()!=plan.root.getWorld()||plan.expires<=forge.tick||!p.isSneaking())return true;
            for(Change c:plan.list)p.spawnParticle(Particle.DUST,c.b.getLocation().add(.5,1.05,.5),1,Fx.ICE);
            return false;
        });
    }
}
