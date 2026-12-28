package pl.laina.reforge.resonance;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Husk;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class Resonance implements Listener, TabExecutor {

    private static final long COMBO_TIMEOUT = TimeUnit.SECONDS.toNanos(8);
    private static final NamespacedKey IDLE_MODEL = new NamespacedKey("laina_rezonans", "ostrze_rezonansu");
    private static final NamespacedKey CHARGED_MODEL = new NamespacedKey("laina_rezonans", "ostrze_rezonansu_naladowane");

    private final JavaPlugin plugin;
    private final NamespacedKey swordKey;
    private final boolean localPilot;
    private final Set<String> approvedWorlds;
    private final Map<UUID, Charge> charges = new HashMap<>();
    
    
    private final Map<UUID, Attempt> attempts = new HashMap<>();
    
    private final Map<UUID, EntityDamageByEntityEvent> finishes = new HashMap<>();
    private Forge forge;
    private final Map<UUID, Husk> trials = new HashMap<>();

    public Resonance(JavaPlugin plugin) {
        this.plugin = plugin;
        swordKey = new NamespacedKey(plugin, "resonance_sword");
        Path configPath = plugin.getDataFolder().toPath().resolve("resonance.yml");
        if (Files.notExists(configPath)) {
            plugin.saveResource("resonance.yml", false);
        }
        var config = YamlConfiguration.loadConfiguration(configPath.toFile());
        localPilot = config.getBoolean("local-pilot");
        approvedWorlds = Set.copyOf(config.getStringList("approved-worlds"));
    }

    public boolean pilotEnabled() { return localPilot; }

    public void start() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        var command = Objects.requireNonNull(plugin.getCommand("rezonans"));
        command.setExecutor(this);
        if(localPilot){
            forge = new Forge(plugin,this::eligible);
            forge.start();
        }
        command.setTabCompleter(this);
        Bukkit.getScheduler().runTaskTimer(plugin, this::update, 4L, 4L);
        plugin.getLogger().info("Pożeracz Słońc gotowy. Lokalna proba: " + localPilot
                + ", zatwierdzone swiaty: " + approvedWorlds.size());
    }

    public void stop() {
        Bukkit.getOnlinePlayers().forEach(this::clear);
        trials.values().forEach(Entity::remove);
        trials.clear();
        if(forge!=null)forge.stop();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if(forge!=null && sender instanceof Player p && forge.command(p,args)) return true;
        if (args.length == 0) {
            sender.sendMessage("§b/rezonans daj [gracz] §7— wydaje Pożeracz Słońc.");
            if (localPilot) {
                sender.sendMessage("§b/rezonans proba §7— stawia cel do testu miecza na 3 minuty.");
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("daj") && args.length <= 2) {
            Player recipient = args.length == 2 ? Bukkit.getPlayerExact(args[1])
                    : sender instanceof Player player ? player : null;
            if (recipient == null) {
                sender.sendMessage("§cPodaj nick gracza, który jest online.");
            } else if (recipient.getInventory().firstEmpty() < 0) {
                sender.sendMessage("§cPotrzebne jest wolne miejsce w ekwipunku.");
            } else {
                recipient.getInventory().addItem(localPilot?Relic.OSTRZE.issue(recipient):createSword());
                sender.sendMessage("§bPożeracz Słońc otrzymał " + recipient.getName() + ".");
            }
        } else if (localPilot && args[0].equalsIgnoreCase("proba") && args.length == 1
                && sender instanceof Player player) {
            spawnTrial(player);
        } else {
            sender.sendMessage("§7Wpisz /rezonans, żeby zobaczyć dostępne komendy.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = localPilot ? List.of("daj", "proba","pvp","menu","mistrzostwo","historia","wyzwania","pomiar","duet","klatwy","muzeum","nazwa","mistrzowie","energia","kostur","totem","bronie","misje","ulepsz","pokazowe","odlamki","serce","runy","ewolucje","pokaz","set","arena","start","wyjdz","efekty","kronika","zapora","warsztat","rytm","staty","matryca","ksiegi") : List.of("daj");
            return options.stream().filter(value -> value.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if(localPilot&&args.length==2&&args[0].equalsIgnoreCase("pomiar"))
            return List.of("start","stop").stream().filter(v->v.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        return args.length == 2 && args[0].equalsIgnoreCase("daj") ? null : List.of();
    }

    private ItemStack createSword() { return Relic.OSTRZE.make(localPilot); }

    private void spawnTrial(Player player) {
        Location base = player.getLocation();
        var forward = base.getDirection().setY(0).normalize();
        Location location = base.clone().add(forward.multiply(2.5));
        if (!location.getBlock().isPassable() || !location.clone().add(0, 1, 0).getBlock().isPassable()
                || location.clone().subtract(0, 1, 0).getBlock().isPassable()) {
            player.sendMessage("§cStań na płaskim podłożu i zostaw przed sobą 3 bloki miejsca.");
            return;
        }
        Husk previous = trials.remove(player.getUniqueId());
        if (previous != null) {
            previous.remove();
        }
        Husk trial = player.getWorld().spawn(location, Husk.class, mob -> {
            mob.customName(Component.text("Widmo Rezonansu", NamedTextColor.DARK_AQUA));
            mob.setCustomNameVisible(true);
            mob.setAI(false);mob.setAdult();
            mob.addScoreboardTag("rytm_"+player.getUniqueId());
            mob.setSilent(true);
            mob.setPersistent(false);
            mob.setCanPickupItems(false);
            mob.getEquipment().clear();
            Objects.requireNonNull(mob.getAttribute(Attribute.MAX_HEALTH)).setBaseValue(460.0);
            Objects.requireNonNull(mob.getAttribute(Attribute.KNOCKBACK_RESISTANCE)).setBaseValue(1.0);
            mob.setHealth(460.0);
        });
        trials.put(player.getUniqueId(), trial);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (trials.remove(player.getUniqueId(), trial)) {
                trial.remove();
            }
        }, 20L * 180);
        player.sendMessage("§bWidmo gotowe. §7Od poziomu II co trzeci atak miecza lub kuszy odpala finał. Widmo nie liczy się do misji.");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void beforeAttack(PrePlayerAttackEntityEvent event) {
        Player player = event.getPlayer();
        String sword = swordId(player.getInventory().getItemInMainHand());
        if (event.willAttack() && sword != null) {
            attempts.put(player.getUniqueId(), new Attempt(
                    event.getAttacked().getUniqueId(), sword, player.getAttackCooldown() >= 0.8f,
                    Bukkit.getCurrentTick()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void amplify(EntityDamageByEntityEvent event) {
        if(isHollowKing(event.getEntity())||!(event.getDamager() instanceof Player p)||event.getCause()!=DamageCause.ENTITY_ATTACK
                || (forge!=null&&forge.eclipse.casting(p)) || !canFinish(p,event.getEntity())) return;
        double base=beforeAbsorption(event);
        if(base>0 && applyBonus(event,base,Balance.bonus(base)))finishes.put(p.getUniqueId(),event);
    }

    private boolean canFinish(Player p,Entity e){
        Attempt a=attempts.get(p.getUniqueId());
        Charge charge=charges.get(p.getUniqueId());
        return a!=null && a.tick()==Bukkit.getCurrentTick() && a.full() && charge!=null
                && a.target().equals(e.getUniqueId()) && charge.sword().equals(a.sword())
                && System.nanoTime()-charge.lastHit()<COMBO_TIMEOUT && charge.energy()==2
                && eligible(p,e);
    }

    @SuppressWarnings("removal")
    private static double beforeAbsorption(EntityDamageByEntityEvent event) {
        double absorption = event.isApplicable(DamageModifier.ABSORPTION)
                ? event.getDamage(DamageModifier.ABSORPTION) : 0.0;
        return event.getFinalDamage() - absorption;
    }

    private static boolean applyBonus(EntityDamageByEntityEvent event, double base, double bonus) {
        // Paper recalculates armor, effects and absorption when the raw damage changes.
        // Find the raw value that reaches the intended post-defense bonus in this same event.
        double original = event.getDamage();
        double desired = base + bonus;
        double low = original;
        double high = original + bonus;
        for (int step = 0; step < 15; step++) {
            event.setDamage(high);
            if (beforeAbsorption(event) >= desired) {
                for (int probe = 0; probe < 22; probe++) {
                    double current = (low + high) / 2.0;
                    event.setDamage(current);
                    if (beforeAbsorption(event) > desired) {
                        high = current;
                    } else {
                        low = current;
                    }
                }
                event.setDamage(low);
                if(Math.abs(desired-beforeAbsorption(event))<0.002)return true;
                event.setDamage(original);
                return false;
            }
            low = high;
            high = original + 2.0 * (high - original);
        }
        event.setDamage(original);
        return false;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void afterDamage(EntityDamageByEntityEvent event) {
        if (event.getCause() != DamageCause.ENTITY_ATTACK || !(event.getDamager() instanceof Player player)
                || (forge!=null&&forge.eclipse.casting(player)) || event.getFinalDamage() <= 0.0 || !player.equals(event.getDamageSource().getDirectEntity())) {
            return;
        }
        recordHit(player,event.getEntity(),finishes.remove(player.getUniqueId())==event,event.getFinalDamage());
    }

    @EventHandler
    public void onHollowKingMelee(HollowKingMeleeEvent event) {
        Player player=event.player();
        Entity carrier=event.carrier();
        if (!eligible(player,carrier)||event.baseDamage()<=0)return;
        boolean finish=canFinish(player,carrier);
        if(forge!=null&&forge.debt.active(player))event.debtBoost();
        event.addResonance(finish?Balance.bonus(event.baseDamage()):0, applied->{
            if(forge!=null)forge.debt.credit(player,applied);
            if(applied>0)recordHit(player,carrier,finish,applied);
        });
    }

    private void recordHit(Player player, Entity target,boolean finish,double damage) {
        UUID id=player.getUniqueId();
        Attempt attempt=attempts.remove(id);
        if (attempt == null || attempt.tick() != Bukkit.getCurrentTick()
                || !attempt.target().equals(target.getUniqueId())
                || !attempt.sword().equals(swordId(player.getInventory().getItemInMainHand()))) {
            return;
        }

        if(!attempt.full() || !eligible(player,target))return;
        if(forge!=null){
            var weapon=Tempering.hand(player);
            if(weapon!=null){
                forge.progress.hit(player,weapon,target,WeaponRank.Move.cut(finish));
                if(weapon.level()>=5)forge.ascension.gain(player,finish?14:10);
                if(weapon.level()>=4){
                    forge.ascension.melee(player,target,finish);
                    if(target instanceof org.bukkit.entity.LivingEntity mob)forge.artifacts.slash(player,mob,weapon,finish,damage);
                }
                if(weapon.level()==1){forge.eclipse.confirmedSlash(player,target);return;}
            }
            forge.eclipse.confirmedSlash(player,target);
            forge.rift.link(player,target);
        }
        if(finish){
            charges.remove(id);
            paint(player.getInventory().getItemInMainHand(),IDLE_MODEL);
            Location hit=target.getLocation().add(0,target.getHeight()*.6,0);
            if(forge!=null){
                forge.finish(player,target);
                forge.eclipse.nova(player,target,hit);
            }else ResonanceEffects.release(plugin,player,hit);
            player.sendActionBar(Component.text("✦  ZAĆMIENIE  •  FALA GOTOWA  ✦",NamedTextColor.GOLD));
            return;
        }
        Charge current=charges.get(id);
        long now=System.nanoTime();
        int energy=current==null || !current.sword().equals(attempt.sword()) || now-current.lastHit()>=COMBO_TIMEOUT
            ? 1 : Math.min(2,current.energy()+1);
        charges.put(id,new Charge(attempt.sword(),energy,now));
        paint(player.getInventory().getItemInMainHand(),energy==1?CHARGED_MODEL:Relic.model("przelamanie"));
        if(forge!=null)forge.eclipse.contact(player,target,energy);
        showStatus(player,energy);
    }

    private static boolean isHollowKing(Entity target) {
        return target.getScoreboardTags().contains(HollowKingMeleeEvent.CARRIER_TAG);
    }

    private boolean eligible(Player player, Entity target) {
        var team = player.getScoreboard().getEntryTeam(player.getScoreboardEntryName());
        if(target instanceof Player victim)return forge!=null&&forge.duel.opponents(player,victim)&&!victim.isInvulnerable();
        if(forge!=null&&forge.duel.joined(player))return false;
        if (!(target instanceof Enemy) || target.isDead() || !target.isValid() || target.isInvulnerable()
                || !target.getWorld().equals(player.getWorld())
                || (team != null && team.hasEntry(target.getScoreboardEntryName()))) {
            return false;
        }
        if (localPilot && player.hasPermission("lainareforge.admin")) {
            return !target.getScoreboardTags().contains("NPC") && !target.hasMetadata("NPC");
        }
        if (!approvedWorlds.contains(target.getWorld().getName()) || !player.hasPermission("lainareforge.rezonans.walka")) {
            return false;
        }
        Set<String> tags = target.getScoreboardTags();
        return isHollowKing(target) || tags.contains("rezonans_mob") || tags.contains("rezonans_boss");
    }

    private void update() {
        long now=System.nanoTime();
        for (UUID id:List.copyOf(charges.keySet())) {
            Player p=Bukkit.getPlayer(id);
            Charge c=charges.get(id);
            if(p==null){charges.remove(id);continue;}
            if(now-c.lastHit()>=COMBO_TIMEOUT || !c.sword().equals(swordId(p.getInventory().getItemInMainHand())))clear(p);
        }
        finishes.clear();
        attempts.values().removeIf(attempt -> attempt.tick() != Bukkit.getCurrentTick());
    }

    private void showStatus(Player p,int n){
        p.sendActionBar(Relic.line(n==2?"◆ ◆ ◇   NASTĘPNY CIOS • ZAĆMIENIE":"◆ ◇ ◇   POŻERACZ SŁOŃC",0xffbd51));
    }

    private String swordId(ItemStack stack) {
        return stack != null && stack.getType() == Material.NETHERITE_SWORD
                ? stack.getPersistentDataContainer().get(swordKey, PersistentDataType.STRING) : null;
    }

    private void paint(ItemStack stack, NamespacedKey model) {
        if (swordId(stack) != null) {
            var w=Tempering.read(stack);
            NamespacedKey resolved=w==null?model:w.model(model.getKey(),false);
            stack.editMeta(meta -> {
                if (!resolved.equals(meta.getItemModel())) {
                    meta.setItemModel(resolved);
                }
            });
        }
    }

    private void clear(Player player) {
        Charge previous = charges.remove(player.getUniqueId());
        if(previous!=null)restoreModels(player);
        if (previous != null) {
            player.sendActionBar(Component.empty());
        }
    }

    private void restoreModels(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            paint(item, IDLE_MODEL);
        }
        paint(player.getItemOnCursor(), IDLE_MODEL);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Fx.speed(event.getPlayer(),"lunge",0);
        restoreModels(event.getPlayer());
        if(localPilot)Relic.upgradeInventory(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeldChange(PlayerItemHeldEvent event) {
        clear(event.getPlayer());
        if(localPilot)Relic.upgradeSlot(event.getPlayer().getInventory(),event.getNewSlot());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        clear(event.getPlayer());
        paint(event.getMainHandItem(), IDLE_MODEL);
        paint(event.getOffHandItem(), IDLE_MODEL);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        ItemStack item = event.getItemDrop().getItemStack();
        if (swordId(item) != null) {
            clear(event.getPlayer());
            paint(item, IDLE_MODEL);
            event.getItemDrop().setItemStack(item);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSlotChange(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && (swordId(event.getCurrentItem()) != null
                || swordId(event.getCursor()) != null
                || event.getHotbarButton() == player.getInventory().getHeldItemSlot())) {
            clear(player);
            paint(event.getCurrentItem(), IDLE_MODEL);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player && swordId(event.getOldCursor()) != null) {
            clear(player);
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        clear(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        clear(player);
        Husk trial = trials.remove(player.getUniqueId());
        if (trial != null) {
            trial.remove();
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        UUID target = event.getEntity().getUniqueId();
        if(trials.values().removeIf(trial -> trial.getUniqueId().equals(target))){event.getDrops().clear();event.setDroppedExp(0);}
        if (event.getEntity() instanceof Player player) {
            clear(player);
            event.getDrops().forEach(item -> paint(item, IDLE_MODEL));
        }
    }

    private record Charge(String sword,int energy,long lastHit) { }

    private record Attempt(UUID target, String sword, boolean full, int tick) { }

}
