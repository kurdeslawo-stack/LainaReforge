package pl.laina.reforge.resonance;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import java.util.function.DoubleConsumer;

/** A direct melee hit that Hollow King is about to submit to its encounter health. */
public final class HollowKingMeleeEvent extends Event {
    public static final String CARRIER_TAG = "laina_hollow_king_carrier";
    private static final HandlerList HANDLERS = new HandlerList();
    private final EntityDamageByEntityEvent attack;
    private final double baseDamage;
    private double bonus;
    private DoubleConsumer result;

    public HollowKingMeleeEvent(EntityDamageByEntityEvent attack, double baseDamage) {
        this.attack = attack;
        this.baseDamage = baseDamage;
    }

    public Player player() {
        return (Player) attack.getDamager();
    }

    public Entity carrier() {
        return attack.getEntity();
    }

    public boolean critical() {
        return attack.isCritical();
    }

    public double baseDamage() {
        return baseDamage;
    }

    public void addResonance(double bonus, DoubleConsumer result) {
        this.bonus = Math.clamp(bonus, 0, Balance.bonus(baseDamage));
        this.result = result;
    }

    private boolean empowered;
    void debtBoost(){empowered=true;}
    public double damage() {
        return (baseDamage + bonus)*(empowered?1.5:1);
    }

    public void reportApplied(double amount) {
        if (result != null) {
            result.accept(amount);
        }
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
