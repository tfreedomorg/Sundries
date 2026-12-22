package me.totalfreedom.sundries.vanish;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockReceiveGameEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;

import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;

import me.totalfreedom.totalfreedommod.FreedomPlugin;
import me.totalfreedom.totalfreedommod.FreedomService;

/**
 * Keeps a vanished admin from touching the world in ways that would give them away: they pick
 * nothing up, mobs ignore them, nothing hurts them, projectiles pass through them, and sculk
 * doesn't hear them. They can still hurt others, build, chat, and use blocks as normal.
 */
public class VanishProtections extends FreedomService
{
    private final VanishService vanish;

    public VanishProtections(FreedomPlugin plugin, VanishService vanish)
    {
        super(plugin);
        this.vanish = vanish;
    }

    @Override
    public void onStart() {}

    @Override
    public void onStop() {}

    @EventHandler(ignoreCancelled = true)
    public void onEntityPickupItem(EntityPickupItemEvent event)
    {
        if (event.getEntity() instanceof Player player && vanish.isVanished(player))
            event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerPickupArrow(PlayerPickupArrowEvent event)
    {
        if (vanish.isVanished(event.getPlayer()))
            event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerPickupExperience(PlayerPickupExperienceEvent event)
    {
        if (vanish.isVanished(event.getPlayer()))
            event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityTarget(EntityTargetEvent event)
    {
        if (event.getTarget() instanceof Player player && vanish.isVanished(player))
            event.setCancelled(true);
    }

    /**
     * The void is let through, since cancelling it would leave a vanished admin falling forever.
     */
    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event)
    {
        if (event.getEntity() instanceof Player player
                && vanish.isVanished(player)
                && event.getCause() != DamageCause.VOID)
            event.setCancelled(true);
    }

    /**
     * Cancelling makes the projectile fly through, so it doesn't stop where an unseen admin is
     * standing.
     */
    @EventHandler(ignoreCancelled = true)
    public void onProjectileHit(ProjectileHitEvent event)
    {
        if (event.getHitEntity() instanceof Player player && vanish.isVanished(player))
            event.setCancelled(true);
    }

    /**
     * Covers every vibration a vanished admin causes, such as footsteps or breaking blocks, for
     * sculk sensors and shriekers as well as wardens and allays.
     */
    @EventHandler(ignoreCancelled = true)
    public void onBlockReceiveGameEvent(BlockReceiveGameEvent event)
    {
        if (event.getEntity() instanceof Player player && vanish.isVanished(player))
            event.setCancelled(true);
    }
}
