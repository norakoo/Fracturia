package com.norako.fracturia.mixin.end;

import com.norako.fracturia.dimension.end.entity.enderman.EndermanCombat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Le jeu fait apparaître le bloc au sol tout de suite : ici, l'Enderman prend le temps de se baisser et de le poser. */
@Mixin(targets = "net.minecraft.world.entity.monster.Enderman$EndermanLeaveBlockGoal")
abstract class EndermanLeaveBlockGoalMixin {
	@Shadow
	@Final
	private Enderman enderman;

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void fracturia$bendDown(CallbackInfo info) {
		// Le jeu vise une fois sur deux un bloc trop haut, et ne pose rien : on garde le même rythme.
		if (enderman.level() instanceof ServerLevel level && enderman.getRandom().nextBoolean()) {
			EndermanCombat.place(level, enderman);
		}
		info.cancel();
	}
}
