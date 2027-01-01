package io.github.felipecoletti.fcarena;

import io.github.felipecoletti.fcarena.domain.Combat;
import io.github.felipecoletti.libraries.messages.Messages;
import io.papermc.paper.event.entity.EntityPushedByEntityAttackEvent;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectTypeCategory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Stops players from hurting each other where the rules don't allow it, in every world. */
final class PvpListener implements Listener {
    private final Rules rules;
    private final Combat combat;
    private final Messages messages;

    PvpListener(Rules rules, Combat combat, Messages messages) {
        this.rules = rules;
        this.combat = combat;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        Player attacker = attacker(event);

        if (attacker != null && event.getEntity() instanceof Player victim && !rules.mayFight(attacker, victim)) {
            event.setCancelled(true);
            messages.send(attacker, "no-pvp");
        }
    }

    /** Last, when it is certain that the hit happened. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        Player attacker = attacker(event);

        if (attacker != null && event.getEntity() instanceof Player victim && !attacker.equals(victim)) {
            combat.hit(attacker.getUniqueId(), victim.getUniqueId());
            land(attacker);
            land(victim);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPush(EntityPushedByEntityAttackEvent event) {
        Player pusher = responsible(event.getPushedBy());

        if (pusher != null && event.getEntity() instanceof Player pushed && !rules.mayFight(pusher, pushed)) {
            event.setCancelled(true);
        }
    }

    /** A fishing rod could pull someone off an island. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getCaught() instanceof Player caught && !rules.mayFight(event.getPlayer(), caught)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSplash(PotionSplashEvent event) {
        Player thrower = responsible(event.getPotion());

        if (thrower == null || !isHarmful(event.getPotion().getEffects())) {
            return;
        }

        for (LivingEntity affected : event.getAffectedEntities()) {
            if (affected instanceof Player player && !rules.mayFight(thrower, player)) {
                event.setIntensity(player, 0);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCloud(AreaEffectCloudApplyEvent event) {
        if (!(event.getEntity().getSource() instanceof Player thrower)) {
            return;
        }

        List<PotionEffect> effects = new ArrayList<>(event.getEntity().getCustomEffects());

        if (event.getEntity().getBasePotionType() != null) {
            effects.addAll(event.getEntity().getBasePotionType().getPotionEffects());
        }

        if (isHarmful(effects)) {
            event.getAffectedEntities().removeIf(affected ->
                    affected instanceof Player player && !rules.mayFight(thrower, player));
        }
    }

    private static boolean isHarmful(Collection<PotionEffect> effects) {
        return effects.stream().anyMatch(effect ->
                effect.getType().getCategory() == PotionEffectTypeCategory.HARMFUL);
    }

    /** Flying would decide the fight. The staff, in creative mode, is left alone. */
    private static void land(Player player) {
        if (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE) {
            player.setFlying(false);
            player.setAllowFlight(false);
        }
    }

    /** The source of the damage also knows who lit TNT, which the entity that caused it doesn't say. */
    private static Player attacker(EntityDamageByEntityEvent event) {
        Player behind = responsible(event.getDamageSource().getCausingEntity());

        return behind != null ? behind : responsible(event.getDamager());
    }

    /** The player behind an entity: themselves, who shot it or who tamed it. Null when there is none. */
    private static Player responsible(Entity entity) {
        return switch (entity) {
            case Player player -> player;
            case Projectile projectile when projectile.getShooter() instanceof Player shooter -> shooter;
            case Tameable pet when pet.getOwner() instanceof Player owner -> owner;
            case null, default -> null;
        };
    }
}
