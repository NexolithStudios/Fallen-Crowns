package com.nexolith.fallencrowns.combat;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.net.ModNetwork;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.skill.Skill;
import com.nexolith.fallencrowns.sound.ModSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Stagger {

  private static final int STAGGER_TICKS = 30;
  private static final int POISE_RESET_TICKS = 100;

  public static final DeferredRegister<MobEffect> EFFECTS =
    DeferredRegister.create(Registries.MOB_EFFECT, FallenCrowns.MOD_ID);

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  public static final DeferredHolder<MobEffect, MobEffect> STAGGERED =
    EFFECTS.register("staggered", () ->
      new StaggeredEffect().addAttributeModifier(
        Attributes.MOVEMENT_SPEED,
        FallenCrowns.id("staggered"),
        -1.0,
        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
      )
    );

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Poise>
  > POISE = ATTACHMENTS.register("poise", () ->
    AttachmentType.builder(() -> new Poise(0, 0)).build()
  );

  /** Adds poise damage. Staggers the target once its poise is used up. */
  public static void hit(LivingEntity target, float amount) {
    if (
      target.level().isClientSide ||
      !target.isAlive() ||
      target.hasEffect(STAGGERED)
    ) return;

    long now = target.level().getGameTime();
    Poise poise = target.getData(POISE);
    float previous =
      now - poise.lastHit() > POISE_RESET_TICKS ? 0 : poise.damage();
    float total = previous + amount;
    float limit =
      target instanceof RealmMob mob
        ? mob.kind().poise()
        : target.getMaxHealth() * 0.5F;

    if (total < limit) {
      target.setData(POISE, new Poise(total, now));
      if (target instanceof RealmMob mob) mob.setPoiseLost(total / limit);
      return;
    }
    stagger(target);
  }

  public static void stagger(LivingEntity target) {
    int ticks =
      target instanceof RealmMob mob
        ? mob.kind().staggerTicks()
        : STAGGER_TICKS;
    if (target instanceof Player player) {
      ticks -= Math.round(ticks * Heroes.percent(player, Skill.STEADFAST));
    }
    target.setData(POISE, new Poise(0, target.level().getGameTime()));
    target.addEffect(new MobEffectInstance(STAGGERED, ticks));
    if (target instanceof RealmMob mob) mob.onStaggered();
    if (target instanceof ServerPlayer player) {
      ModNetwork.animate(player, "stagger", 20, false);
    }
    target
      .level()
      .playSound(
        null,
        target.blockPosition(),
        target.getMaxHealth() > 100
          ? ModSounds.GUARD_BREAK.get()
          : ModSounds.STAGGER.get(),
        SoundSource.PLAYERS,
        1,
        1
      );
  }

  // Staggered attackers can't land melee hits.
  @SubscribeEvent
  static void onIncomingDamage(LivingIncomingDamageEvent event) {
    if (
      event.getSource().getDirectEntity() instanceof LivingEntity attacker &&
      attacker.hasEffect(STAGGERED)
    ) event.setCanceled(true);
  }

  private record Poise(float damage, long lastHit) {}

  private static final class StaggeredEffect extends MobEffect {

    private StaggeredEffect() {
      super(MobEffectCategory.HARMFUL, 0xE0B040);
    }
  }

  private Stagger() {}
}
