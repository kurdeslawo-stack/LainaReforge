package pl.laina.reforge.resonance;

import java.util.*;
import java.util.function.BiPredicate;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.joml.Quaternionf;

/** Single-use PvE wager. Only confirmed kills and actual encounter HP count. */
public final class DeathDebt implements Listener {
    private static final NamespacedKey ID=Relic.key("death_debt"), LEFT=Relic.key("debt_ticks"), SCORE=Relic.key("debt_score");
    private static final int LIMIT=200;
    private static final Particle.DustOptions DARK=new Particle.DustOptions(Color.fromRGB(28,9,47),1.6f);
    private final Forge forge;
    private final BiPredicate<Player,Entity> eligible;
    private final Map<UUID,Trial> trials=new HashMap<>();
    private final Map<UUID,Integer> grace=new HashMap<>();
    private static final class Trial {
        final BossBar bar=Bukkit.createBossBar("DŁUG ŚMIERCI",BarColor.PURPLE,BarStyle.SEGMENTED_10);
        final List<ItemDisplay> clock=new ArrayList<>();
        int end;
        double score;
    }
    DeathDebt(Forge forge,BiPredicate<Player,Entity> eligible){this.forge=forge;this.eligible=eligible;}
    public static ItemStack make(){
        ItemStack item=new ItemStack(Material.TOTEM_OF_UNDYING);
        item.editMeta(m->{
            m.getPersistentDataContainer().set(ID,PersistentDataType.BYTE,(byte)1);
            m.setItemModel(Relic.model("dlug_smierci"));m.setTooltipStyle(Relic.model("void"));
            m.displayName(Relic.line("☠  Dług Śmierci",0xffca65));
            m.lore(List.of(Relic.line("TOTEM   ✦   OSTATNI WYROK",0xc89bff),
                Relic.line("Śmierć pożyczy ci dziesięć sekund.",0xbab1cf),
                Relic.line("Spłacisz je cudzą duszą albo własną.",0xbab1cf),
                Relic.line("◆ ━━━━━━━━━━━━━━━━━━━ ◆",0xfac25c),
                Relic.line("Trzymaj w dłoni • jednorazowy • PvE",0xffe6be),
                Relic.line("1 serce • +50% obrażeń • +30% ruchu",0xd3c4ff),
                Relic.line("Zabij potwora lub zadaj bossom 100 obrażeń.",0xffe6be),
                Relic.line("Spłata • pełne HP i 5 s ochrony",0x6fffba),
                Relic.line("Po 10 s bez spłaty zginiesz.",0xff707a)));
        });
        return item;
    }
    private static boolean ours(ItemStack i){
        return i!=null&&i.getType()==Material.TOTEM_OF_UNDYING&&i.getPersistentDataContainer().has(ID,PersistentDataType.BYTE);
    }
    boolean protectedNow(Player p){return active(p)||grace.getOrDefault(p.getUniqueId(),0)>forge.tick;}
    boolean active(Player p){return trials.containsKey(p.getUniqueId());}
    private double max(Player p){return p.getAttribute(Attribute.MAX_HEALTH).getValue();}

    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void lethal(EntityDamageEvent e){
        if(!(e.getEntity() instanceof Player p)||e.getFinalDamage()<=0||p.isDead()
                ||e.getDamageSource().getCausingEntity() instanceof Player attacker&&!forge.duel.opponents(p,attacker))return;
        switch(e.getCause()){
            case VOID,KILL,SUICIDE -> {return;}
            default -> {}
        }
        if(protectedNow(p)){e.setCancelled(true);return;}
        if(!Forge.tester(p)||p.getGameMode()==GameMode.CREATIVE||p.getGameMode()==GameMode.SPECTATOR
                ||e.getFinalDamage()<p.getHealth())return;
        var inv=p.getInventory();
        var hand=inv.getItemInMainHand();
        if(hand.getType()==Material.TOTEM_OF_UNDYING&&!ours(hand))return;
        EquipmentSlot slot=ours(hand)?EquipmentSlot.HAND:EquipmentSlot.OFF_HAND;
        if(!ours(inv.getItem(slot)))return;
        if(forge.duel.joined(p)&&!forge.duel.useTotem(p))return;
        e.setCancelled(true);
        // Emit while the client still sees the custom model in the hand.
        p.playEffect(EntityEffect.TOTEM_RESURRECT);
        if(!forge.duel.joined(p))inv.setItem(slot,null);
        p.setHealth(Math.min(2,max(p)));
        p.setAbsorptionAmount(0);
        begin(p,LIMIT,0);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void vanilla(EntityResurrectEvent e){
        if(e.getEntity() instanceof Player p&&e.getHand()!=null&&ours(p.getInventory().getItem(e.getHand())))e.setCancelled(true);
    }
    void begin(Player p,int remaining,double score){
        Trial t=new Trial();t.end=forge.tick+remaining;t.score=score;
        trials.put(p.getUniqueId(),t);t.bar.addPlayer(p);
        Fx.speed(p,"debt",.30);
        p.sendTitle("§5§lDŁUG ŚMIERCI",forge.duel.joined(p)?"§fZadaj rywalowi 10 obrażeń":"§fZabij potwora lub zadaj bossom 100 obrażeń",1,38,5);
        p.getWorld().playSound(p.getLocation(),Sound.ENTITY_WITHER_SPAWN,.42f,1.5f);
        refresh(p,t,remaining);
        if(!forge.quiet.contains(p.getUniqueId())){
            Fx.ring(p.getLocation(),1.7,44,Fx.UV);
            for(int i=0;i<8;i++){
                double a=i*Math.TAU/8;
                for(int j=1;j<=9;j++){
                    double r=j*.27,angle=a+.09*Math.sin(j*2.7+i);
                    Fx.dot(p.getLocation(),r*Math.cos(angle),.06,r*Math.sin(angle),j%3==0?Fx.GOLD:DARK);
                }
            }
        }
    }
    private void refresh(Player p,Trial t,int ticks){
        t.bar.setProgress(Math.clamp(ticks/200.,0,1));
        t.bar.setColor(ticks<=60?BarColor.RED:BarColor.PURPLE);
        t.bar.setTitle(String.format(Locale.ROOT,forge.duel.joined(p)?"☠  %.1f s   •   PvP %.0f / 10":"☠  %.1f s   •   Zabij potwora lub bossowie %.0f / 100",ticks/20.,Math.floor(t.score)));
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void empower(EntityDamageByEntityEvent e){
        if(e.getDamageSource().getCausingEntity() instanceof Player p&&active(p)
                &&!forge.eclipse.casting(p)
                &&!hollow(e.getEntity())&&eligible.test(p,e.getEntity()))e.setDamage(e.getDamage()*1.5);
    }
    private boolean hollow(Entity mob){return mob.getScoreboardTags().contains(HollowKingMeleeEvent.CARRIER_TAG);}
    private boolean boss(Entity mob){
        return mob==forge.arena.boss||hollow(mob)||(mob instanceof LivingEntity living&&Ascension.boss(living));
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void vanillaBoss(EntityDamageByEntityEvent e){
        if(e.getEntity() instanceof Player victim&&e.getDamageSource().getCausingEntity() instanceof Player rival
                &&active(rival)&&forge.duel.opponents(victim,rival)){
            credit(rival,Math.min(victim.getHealth(),e.getFinalDamage()));return;
        }
        if(e.getEntity() instanceof LivingEntity mob&&boss(mob)&&mob!=forge.arena.boss&&!hollow(mob)
                &&e.getDamageSource().getCausingEntity() instanceof Player p&&active(p)&&eligible.test(p,mob))
            credit(p,Math.min(mob.getHealth(),e.getFinalDamage()));
    }
    void credit(Player p,double damage){
        Trial t=trials.get(p.getUniqueId());
        if(t==null||!Double.isFinite(damage)||damage<=0)return;
        t.score+=damage;
        if(t.score>=(forge.duel.joined(p)?10:100))win(p);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void slain(EntityDeathEvent e){
        LivingEntity mob=e.getEntity();
        if(mob instanceof Player p){clean(p);grace.remove(p.getUniqueId());return;}
        if(!(mob instanceof Enemy)||boss(mob)||mob.hasMetadata("NPC")||mob.getScoreboardTags().contains("NPC")
                ||mob.getScoreboardTags().stream().anyMatch(tag->tag.startsWith("rytm_")))return;
        if(e.getDamageSource().getCausingEntity() instanceof Player p&&active(p)&&mob.getKiller()==p)win(p);
    }
    @EventHandler(ignoreCancelled=true)
    public void heal(EntityRegainHealthEvent e){
        if(e.getEntity() instanceof Player p&&active(p))e.setCancelled(true);
    }
    void endDuel(Player p){clean(p);grace.remove(p.getUniqueId());}
    private void clean(Player p){
        Trial t=trials.remove(p.getUniqueId());
        if(t==null)return;
        t.clock.forEach(Entity::remove);t.bar.removeAll();Fx.speed(p,"debt",0);
    }
    private void win(Player p){
        clean(p);
        p.setHealth(max(p));p.setFireTicks(0);
        grace.put(p.getUniqueId(),forge.tick+(forge.duel.joined(p)?20:100));
        p.sendTitle("§6§lDŁUG SPŁACONY",forge.duel.joined(p)?"§aPełne zdrowie • 1 s ochrony":"§aPełne zdrowie  •  5 s ochrony PvE",1,35,7);
        Location at=p.getLocation();
        at.getWorld().playSound(at,Sound.UI_TOAST_CHALLENGE_COMPLETE,.75f,1.3f);
        if(!forge.quiet.contains(p.getUniqueId())){
            at.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING,at.clone().add(0,1,0),95,.55,.72,.55,.42);
            for(int i=1;i<5;i++)Fx.ring(at,i*.65,32,Fx.GOLD);
        }
    }
    private void fail(Player p){
        clean(p);
        p.sendTitle("§4§lWYROK","§cCzas minął",0,25,5);
        var at=p.getLocation();
        at.getWorld().playSound(at,Sound.ENTITY_WITHER_DEATH,.65f,.7f);
        if(!forge.quiet.contains(p.getUniqueId()))at.getWorld().spawnParticle(Particle.SOUL,at,40,.5,.15,.5,.08);
        if(forge.duel.joined(p)){forge.duel.end(p);return;}
        if(p.getWorld()==forge.arena.world){
            p.sendMessage("§cDług niespłacony. Odpadasz z próby.");forge.arena.leave(p);
        }else p.setHealth(0);
    }
    @EventHandler public void quit(PlayerQuitEvent e){if(forge.duel.joined(e.getPlayer()))forge.duel.end(null);else pause(e.getPlayer());}
    private void pause(Player p){
        Trial t=trials.get(p.getUniqueId());
        if(t==null)return;
        var data=p.getPersistentDataContainer();
        data.set(LEFT,PersistentDataType.INTEGER,Math.max(1,t.end-forge.tick));
        data.set(SCORE,PersistentDataType.DOUBLE,t.score);
        clean(p);
    }
    @EventHandler public void join(PlayerJoinEvent e){resume(e.getPlayer());}
    void resume(Player p){
        var data=p.getPersistentDataContainer();
        Fx.speed(p,"debt",0);
        Integer left=data.get(LEFT,PersistentDataType.INTEGER);
        if(left==null)return;
        double score=data.getOrDefault(SCORE,PersistentDataType.DOUBLE,0.);
        data.remove(LEFT);data.remove(SCORE);
        if(!p.isDead())begin(p,left,score);
    }
    void stop(){
        for(Player p:Bukkit.getOnlinePlayers())pause(p);
        grace.clear();
    }
    void tick(){
        grace.entrySet().removeIf(entry->entry.getValue()<=forge.tick);
        if(trials.isEmpty())return;
        for(UUID id:List.copyOf(trials.keySet())){
            Player p=Bukkit.getPlayer(id);Trial t=trials.get(id);
            if(p==null||t==null)continue;
            int left=t.end-forge.tick;
            if(left<=0){fail(p);continue;}
            if(left%2!=0)continue;
            if(p.getHealth()>2)p.setHealth(2);
            refresh(p,t,left);
            if(left%20==0){
                p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BELL,.7f,left<=60?1.8f:.75f);
                if(left<=60)p.sendTitle("§c§l"+left/20,forge.duel.joined(p)?"§fZadaj rywalowi jeszcze "+(int)Math.ceil(10-t.score)+" obrażeń":"§fZabij potwora lub zadaj jeszcze "+(int)Math.ceil(100-t.score)+" obrażeń bossom",0,13,3);
            }
            if(forge.quiet.contains(id)){t.clock.forEach(Entity::remove);t.clock.clear();continue;}
            visuals(p,t,left);
        }
    }
    private void visuals(Player p,Trial t,int left){
        var at=p.getLocation();
        var center=at.clone().add(0,p.getHeight()+1.25,0);
        center.setYaw(0);center.setPitch(0);
        if(!t.clock.isEmpty()&&t.clock.stream().anyMatch(d->!d.isValid()||d.getWorld()!=p.getWorld())){
            t.clock.forEach(Entity::remove);t.clock.clear();
        }
        if(t.clock.isEmpty()){
            for(String sprite:List.of("debt_clock","debt_hand")){
                ItemDisplay d=forge.eclipse.mesh(center,sprite,left+1,new Quaternionf(),2.15,2.15);
                if(d==null){t.clock.forEach(Entity::remove);t.clock.clear();break;}
                d.setBillboard(Display.Billboard.VERTICAL);d.setInterpolationDuration(2);t.clock.add(d);
            }
        }
        if(t.clock.size()==2){
            t.clock.forEach(d->d.teleport(center));
            Eclipse.pose(t.clock.get(1),new Quaternionf().rotateZ((float)(left*Math.TAU/200)),2.15,2.15);
        }
        double a=left*.12;
        for(int i=0;i<3;i++){
            double b=a+i*Math.TAU/3,r=left<25?.25+left*.04:1.28;
            at.getWorld().spawnParticle(Particle.SOUL,at.clone().add(r*Math.cos(b),.95+.6*Math.sin(b*2),r*Math.sin(b)),1,0,0,0,0);
        }
        if(left%4!=0)return;
        double yaw=Math.toRadians(p.getBodyYaw()),c=Math.cos(yaw),s=Math.sin(yaw);
        for(int side:new int[]{-1,1})for(int feather=0;feather<5;feather++){
            for(int i=0;i<=4;i++){
                double x=side*(.28+feather*.25+i*.12),z=.38+i*.09;
                double y=p.getHeight()-.45+.19*feather-i*(.28-.03*feather)+.09*Math.sin(a);
                Fx.dot(at,c*x+s*z,y,s*x-c*z,i==4?Fx.UV:DARK);
            }
        }
    }
}

