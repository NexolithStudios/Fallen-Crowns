package com.nexolith.fallencrowns.block.entity;

import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Clicks when you step on it, and stabs a moment later. */
public class SpikeTrapBlockEntity
  extends BlockEntity
  implements GeoBlockEntity
{

  private static final int STAB_TICK = 8;
  private static final int RETRACT_TICK = 32;
  private static final int REST_TICK = 60;
  private static final float DAMAGE = 7;

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);
  private int time;

  public SpikeTrapBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntities.SPIKES.get(), pos, state);
  }

  public static void tick(
    Level level,
    BlockPos pos,
    BlockState state,
    SpikeTrapBlockEntity trap
  ) {
    if (trap.time == 0) {
      if (level.getGameTime() % 2 == 0 && !trap.victims(level, pos).isEmpty()) {
        trap.time = 1;
        trap.triggerAnim("main", "trigger");
        trap.play(level, pos, SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON);
      }
      return;
    }
    trap.time++;
    if (trap.time == STAB_TICK) {
      trap.play(level, pos, ModSounds.SPIKES_OUT.get());
      for (LivingEntity victim : trap.victims(level, pos)) {
        victim.hurt(level.damageSources().generic(), DAMAGE);
      }
    } else if (trap.time == RETRACT_TICK) {
      trap.triggerAnim("main", "retract");
      trap.play(level, pos, ModSounds.SPIKES_IN.get());
    } else if (trap.time >= REST_TICK) {
      trap.time = 0;
    }
  }

  // The castle's own soldiers know where not to step.
  private List<LivingEntity> victims(Level level, BlockPos pos) {
    return level.getEntitiesOfClass(
      LivingEntity.class,
      new AABB(pos),
      entity -> !(entity instanceof Enemy) && !entity.isSpectator()
    );
  }

  private void play(Level level, BlockPos pos, SoundEvent sound) {
    level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.8F, 0.8F);
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "main", 0, state ->
        state.setAndContinue(RawAnimation.begin().thenLoop("idle"))
      )
        .triggerableAnim(
          "trigger",
          RawAnimation.begin().thenPlayAndHold("trigger")
        )
        .triggerableAnim("retract", RawAnimation.begin().thenPlay("retract"))
        // The marks in the animation files are only notes.
        .setCustomInstructionKeyframeHandler(mark -> {})
    );
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
