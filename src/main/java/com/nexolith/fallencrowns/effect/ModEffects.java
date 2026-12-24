package com.nexolith.fallencrowns.effect;

import com.nexolith.fallencrowns.FallenCrowns;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {

  public static final DeferredRegister<MobEffect> EFFECTS =
    DeferredRegister.create(Registries.MOB_EFFECT, FallenCrowns.MOD_ID);

  public static final DeferredHolder<MobEffect, MobEffect> BLEEDING = harmful(
    "bleeding",
    0x9E1B1B,
    entity -> hurt(entity, 1)
  );
  public static final DeferredHolder<MobEffect, MobEffect> BURNING_CURSE =
    harmful("burning_curse", 0xFFB02E, entity -> hurt(entity, 1.5F));
  public static final DeferredHolder<MobEffect, MobEffect> DROWNING_CURSE =
    EFFECTS.register("drowning_curse", () ->
      new TickEffect(MobEffectCategory.HARMFUL, 0x1F7F8C, entity -> {
        if (entity.canBreatheUnderwater()) return;
        entity.setAirSupply(Math.max(-20, entity.getAirSupply() - 80));
        if (entity.getAirSupply() <= 0) hurt(entity, 1);
      }).addAttributeModifier(
        Attributes.MOVEMENT_SPEED,
        FallenCrowns.id("drowning_curse"),
        -0.15,
        Operation.ADD_MULTIPLIED_TOTAL
      )
    );
  public static final DeferredHolder<MobEffect, MobEffect> FROSTBITE =
    EFFECTS.register("frostbite", () ->
      new TickEffect(MobEffectCategory.HARMFUL, 0xBFE8FF, entity ->
        entity.setTicksFrozen(
          Math.min(entity.getTicksRequiredToFreeze() - 1, 130)
        )
      )
        .addAttributeModifier(
          Attributes.MOVEMENT_SPEED,
          FallenCrowns.id("frostbite"),
          -0.3,
          Operation.ADD_MULTIPLIED_TOTAL
        )
        .addAttributeModifier(
          Attributes.ATTACK_SPEED,
          FallenCrowns.id("frostbite"),
          -0.2,
          Operation.ADD_MULTIPLIED_TOTAL
        )
    );
  public static final DeferredHolder<MobEffect, MobEffect> SHOCKED =
    EFFECTS.register("shocked", () ->
      new TickEffect(MobEffectCategory.HARMFUL, 0xFFF36B, entity ->
        hurt(entity, 1)
      ).addAttributeModifier(
        Attributes.ATTACK_DAMAGE,
        FallenCrowns.id("shocked"),
        -0.2,
        Operation.ADD_MULTIPLIED_TOTAL
      )
    );
  public static final DeferredHolder<MobEffect, MobEffect> HOLLOWED =
    EFFECTS.register("hollowed", () ->
      new TickEffect(MobEffectCategory.HARMFUL, 0x5B2A86, entity -> {
        if (entity.getHealth() > entity.getMaxHealth()) {
          entity.setHealth(entity.getMaxHealth());
        }
      }).addAttributeModifier(
        Attributes.MAX_HEALTH,
        FallenCrowns.id("hollowed"),
        -0.2,
        Operation.ADD_MULTIPLIED_TOTAL
      )
    );
  public static final DeferredHolder<MobEffect, MobEffect> ROOTED =
    EFFECTS.register("rooted", () ->
      new TickEffect(MobEffectCategory.HARMFUL, 0x4B6B2A, entity -> {})
        .addAttributeModifier(
          Attributes.MOVEMENT_SPEED,
          FallenCrowns.id("rooted"),
          -1,
          Operation.ADD_MULTIPLIED_TOTAL
        )
        .addAttributeModifier(
          Attributes.JUMP_STRENGTH,
          FallenCrowns.id("rooted"),
          -1,
          Operation.ADD_MULTIPLIED_TOTAL
        )
    );
  public static final DeferredHolder<MobEffect, MobEffect> EXHAUSTED =
    EFFECTS.register("exhausted", () ->
      new TickEffect(
        MobEffectCategory.HARMFUL,
        0x7A6A55,
        entity -> {}
      ).addAttributeModifier(
        Attributes.MOVEMENT_SPEED,
        FallenCrowns.id("exhausted"),
        -0.15,
        Operation.ADD_MULTIPLIED_TOTAL
      )
    );
  /** Everything in the realms knows where you are. See RealmMob. */
  public static final DeferredHolder<MobEffect, MobEffect> HUNTED = harmful(
    "hunted",
    0xC22B2B,
    entity -> {}
  );

  /** More health, and dodges and heavy attacks cost less. See Stamina. */
  public static final DeferredHolder<MobEffect, MobEffect> HEARTY_MEAL =
    EFFECTS.register("hearty_meal", () ->
      new TickEffect(
        MobEffectCategory.BENEFICIAL,
        0xE8A33D,
        entity -> {}
      ).addAttributeModifier(
        Attributes.MAX_HEALTH,
        FallenCrowns.id("hearty_meal"),
        4,
        Operation.ADD_VALUE
      )
    );
  public static final DeferredHolder<MobEffect, MobEffect> KINGS_BLESSING =
    EFFECTS.register("kings_blessing", () ->
      new TickEffect(MobEffectCategory.BENEFICIAL, 0xFFD76A, entity -> {})
        .addAttributeModifier(
          Attributes.ATTACK_DAMAGE,
          FallenCrowns.id("kings_blessing"),
          0.2,
          Operation.ADD_MULTIPLIED_TOTAL
        )
        .addAttributeModifier(
          Attributes.ARMOR,
          FallenCrowns.id("kings_blessing"),
          4,
          Operation.ADD_VALUE
        )
    );
  public static final DeferredHolder<MobEffect, MobEffect> SUNBLESSED =
    EFFECTS.register("sunblessed", () ->
      new TickEffect(MobEffectCategory.BENEFICIAL, 0xFFE58A, entity ->
        entity.heal(0.5F)
      ).addAttributeModifier(
        Attributes.MOVEMENT_SPEED,
        FallenCrowns.id("sunblessed"),
        0.1,
        Operation.ADD_MULTIPLIED_TOTAL
      )
    );
  /** A night in a real bed: you learn faster. See Heroes. */
  public static final DeferredHolder<MobEffect, MobEffect> RESTED =
    EFFECTS.register("rested", () ->
      new TickEffect(MobEffectCategory.BENEFICIAL, 0xF2C879, entity -> {})
    );
  /** A hot meal against the cold, a cold one against the heat. See Climate. */
  public static final DeferredHolder<MobEffect, MobEffect> WARMED =
    EFFECTS.register("warmed", () ->
      new TickEffect(MobEffectCategory.BENEFICIAL, 0xFF9A3C, entity -> {})
    );
  public static final DeferredHolder<MobEffect, MobEffect> REFRESHED =
    EFFECTS.register("refreshed", () ->
      new TickEffect(MobEffectCategory.BENEFICIAL, 0x6CC8FF, entity -> {})
    );
  /** That's what raw water does. Makes thirsty, see Survival. */
  public static final DeferredHolder<MobEffect, MobEffect> UPSET_STOMACH =
    harmful("upset_stomach", 0x8EAA48, entity -> {});
  /** Staves and tomes recharge at once. See SkillEffects. */
  public static final DeferredHolder<MobEffect, MobEffect> OVERLOAD =
    EFFECTS.register("overload", () ->
      new TickEffect(MobEffectCategory.BENEFICIAL, 0x6BD8EC, entity -> {})
    );
  /** Spells only do half damage. See SpellEntity. */
  public static final DeferredHolder<MobEffect, MobEffect> WARDED =
    EFFECTS.register("warded", () ->
      new TickEffect(MobEffectCategory.BENEFICIAL, 0x8E9BFF, entity -> {})
    );

  private static DeferredHolder<MobEffect, MobEffect> harmful(
    String name,
    int color,
    Consumer<LivingEntity> everySecond
  ) {
    return EFFECTS.register(name, () ->
      new TickEffect(MobEffectCategory.HARMFUL, color, everySecond)
    );
  }

  private static void hurt(LivingEntity entity, float amount) {
    entity.hurt(entity.damageSources().magic(), amount);
  }

  private static final class TickEffect extends MobEffect {

    private final Consumer<LivingEntity> everySecond;

    private TickEffect(
      MobEffectCategory category,
      int color,
      Consumer<LivingEntity> everySecond
    ) {
      super(category, color);
      this.everySecond = everySecond;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
      everySecond.accept(entity);
      return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
      return duration % 20 == 0;
    }
  }

  private ModEffects() {}
}
