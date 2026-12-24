package com.norako.fracturia.mixin.sift;

import com.norako.fracturia.dimension.sift.entity.warden.WardenBossBar;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Donne sa barre de boss à chaque Warden. */
@Mixin(Warden.class)
abstract class WardenBossBarMixin extends Monster {
	@Unique
	private final WardenBossBar fracturia$bossBar = new WardenBossBar((Warden) (Object) this);

	private WardenBossBarMixin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void fracturia$tickBossBar(CallbackInfo info) {
		if (level() instanceof ServerLevel level && !isRemoved()) {
			fracturia$bossBar.tick(level);
		}
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		fracturia$bossBar.hide(player);
	}
}
