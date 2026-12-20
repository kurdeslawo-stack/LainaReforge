package pl.laina.reforge.resonance;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

final class ResonanceEffects {

    private static final Color CYAN = Color.fromRGB(57, 245, 233);
    private static final Color VIOLET = Color.fromRGB(155, 74, 255);
    private static final Color NAVY = Color.fromRGB(54, 42, 110);
    private static final Particle.DustTransition RUNE = new Particle.DustTransition(CYAN, VIOLET, 1.15f);
    private static final Particle.DustTransition DIM_RUNE = new Particle.DustTransition(NAVY, VIOLET, 0.8f);
    private static final Particle.DustTransition EDGE = new Particle.DustTransition(Color.WHITE, CYAN, 1.35f);

    private ResonanceEffects() { }

    static void hit(Player player, Entity target, int energy) {
        Location center = target.getLocation().add(0, target.getHeight() * 0.55, 0);
        World world = center.getWorld();
        world.spawnParticle(Particle.ELECTRIC_SPARK, center, energy + 2, 0.31, 0.38, 0.31, 0.07);
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.55f, 0.75f + energy * 0.15f);
        if (energy == 4) {
            ring(center, 0.95, 14, Math.PI / 3, EDGE);
            world.spawnParticle(Particle.SCULK_SOUL, center, 8, 0.28, 0.48, 0.28, 0.06);
            player.playSound(player.getLocation(), Sound.ENTITY_WARDEN_SONIC_CHARGE, 0.45f, 1.7f);
        }
    }

    static void aura(Player player, Entity target, int energy, boolean ready) {
        boolean full = energy == 4;
        double phase = Bukkit.getCurrentTick() * 0.16;
        Location base = player.getLocation();
        for (int rune = 0; rune < energy; rune++) {
            double angle = phase + 2.0 * Math.PI * rune / 4;
            double radius = full ? 1.05 : 0.77;
            double height = 0.89 + 0.37 * Math.sin(angle * 2);
            Location point = base.clone().add(radius * Math.cos(angle), height, radius * Math.sin(angle));
            dust(point, full && ready ? EDGE : DIM_RUNE);
            if (full && ready) {
                dust(base.clone().add(-1.22 * Math.cos(angle), 1.35 - height / 2, 1.22 * Math.sin(angle)), RUNE);
            }
        }
        if (full && ready && base.distanceSquared(target.getLocation()) < 144) {
            Location mark = target.getLocation().add(0, target.getHeight() * 0.72, 0);
            ring(mark, Math.max(0.7, target.getWidth() * 0.72), 6, phase, RUNE);
        }
    }

    static void release(JavaPlugin plugin, Player player, Location contact) {
        Location origin = player.getEyeLocation().subtract(0, 0.25, 0);
        World world = contact.getWorld();
        Vector axis = contact.toVector().subtract(origin.toVector());
        Vector side = axis.clone().crossProduct(new Vector(0, 1, 0));
        if (side.lengthSquared() < 1e-6) {
            side = new Vector(1, 0, 0);
        }
        side.normalize();

        for (int step = 0; step <= 16; step++) {
            double t = step / 16.0;
            Location middle = origin.clone().add(axis.clone().multiply(t));
            double spiral = Math.sin(t * Math.PI) * 0.56;
            double turn = t * Math.PI * 3;
            Vector offset = side.clone().multiply(spiral * Math.cos(turn)).setY(spiral * Math.sin(turn));
            dust(middle.clone().add(offset), EDGE);
            dust(middle.clone().subtract(offset), RUNE);
        }
        world.spawnParticle(Particle.SONIC_BOOM, contact, 1);
        world.spawnParticle(Particle.ELECTRIC_SPARK, contact, 18, 0.32, 0.48, 0.32, 0.15);
        world.spawnParticle(Particle.SOUL_FIRE_FLAME, contact, 12, 0.42, 0.55, 0.42, 0.06);
        world.playSound(contact, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.65f, 1.43f);
        world.playSound(contact, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 0.72f);

        for (int frame = 0; frame < 3; frame++) {
            double radius = 0.48 + frame * 0.47;
            long delay = 1L + frame * 3L;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!world.isChunkLoaded(contact.getBlockX() >> 4, contact.getBlockZ() >> 4)) {
                    return;
                }
                ring(contact, radius, 16, radius, RUNE);
                ring(contact.clone().subtract(0, 0.47, 0), radius * 0.78, 10, -radius, DIM_RUNE);
            }, delay);
        }
    }

    private static void ring(Location center, double radius, int count, double rotation,
                             Particle.DustTransition color) {
        for (int i = 0; i < count; i++) {
            double angle = rotation + Math.TAU * i / count;
            dust(center.clone().add(radius * Math.cos(angle), 0.18 * Math.sin(2 * angle),
                    radius * Math.sin(angle)), color);
        }
    }

    private static void dust(Location point, Particle.DustTransition color) {
        point.getWorld().spawnParticle(Particle.DUST_COLOR_TRANSITION, point, 1, color);
    }
}
