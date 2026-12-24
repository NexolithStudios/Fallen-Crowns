package com.nexolith.fallencrowns.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether a rider holds the jump key. The game knows, but doesn't tell. */
@Mixin(LivingEntity.class)
public interface JumpAccessor {
  @Accessor("jumping")
  boolean fallencrowns$isJumping();
}
