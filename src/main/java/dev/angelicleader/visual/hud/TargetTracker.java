package dev.angelicleader.visual.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Picks the entity the Target HUD shows: the living entity under the crosshair, otherwise the last entity the
 * player hit (kept for a few seconds while it is alive and near). Read-only: it never acts on the target.
 */
public final class TargetTracker {
	private static final long ATTACK_MEMORY_MS = 6000;
	private static final double MAX_DISTANCE = 12;

	private @Nullable LivingEntity lastAttacked;
	private long lastAttackMs;
	private @Nullable LivingEntity current;
	private long lastSeenMs;

	public void onAttack(Entity entity) {
		if (entity instanceof LivingEntity living) {
			lastAttacked = living;
			lastAttackMs = System.currentTimeMillis();
		}
	}

	public void tick(Minecraft mc, long lingerMs) {
		long now = System.currentTimeMillis();
		LivingEntity found = null;
		if (mc.player != null && mc.level != null) {
			if (mc.crosshairPickEntity instanceof LivingEntity living && living.isAlive()) {
				found = living;
			} else if (lastAttacked != null && lastAttacked.isAlive() && now - lastAttackMs < ATTACK_MEMORY_MS
					&& lastAttacked.distanceTo(mc.player) < MAX_DISTANCE) {
				found = lastAttacked;
			}
		}
		if (found != null) {
			current = found;
			lastSeenMs = now;
		} else if (current != null && (now - lastSeenMs > lingerMs || !current.isAlive() && now - lastSeenMs > 600)) {
			current = null;
		}
		if (lastAttacked != null && (!lastAttacked.isAlive() || now - lastAttackMs > ATTACK_MEMORY_MS)) {
			lastAttacked = null;
		}
	}

	/** The entity to display, or null. */
	public @Nullable LivingEntity getTarget() {
		return current;
	}

	/** True while the target is still actively seen (not lingering). */
	public boolean isFresh() {
		return current != null && System.currentTimeMillis() - lastSeenMs < 120;
	}

	public void clear() {
		current = null;
		lastAttacked = null;
	}
}
