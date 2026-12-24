package com.nexolith.fallencrowns.survival;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.effect.ModEffects;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Thirst, heat and cold. Once a second everybody feels a little different. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Survival {

  private static final int EVERY = 20;
  private static final int HARM_EVERY = 80;

  // Points of water for every second. A full bar lasts for about 27 minutes.
  private static final float BREATHING = 0.012F;
  private static final float RUNNING = 0.018F;
  private static final float SWEATING = 0.2F; // more for every degree of heat
  private static final float SICK = 3;
  private static final float EFFORT = 0.003F; // for every point of stamina

  // Bodies are slow. Coming back to a fire is faster than getting cold.
  private static final float CHANGE = 0.02F;
  private static final float RELIEF = 0.07F;

  private static final float SICK_CHANCE = 0.25F;
  private static final int SICK_SECONDS = 40;
  private static final int FROST = 130; // just less than what the game hurts for

  private static final ResourceKey<DamageType> THIRST = damage("thirst");
  private static final ResourceKey<DamageType> HEAT = damage("heat");
  private static final ResourceKey<DamageType> COLD = damage("cold");

  private static final ResourceLocation WEAK = FallenCrowns.id("body");

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  /** Doesn't survive death. A new day, a new body. */
  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Body>
  > BODY = ATTACHMENTS.register("body", () ->
    AttachmentType.builder(() -> Body.FRESH)
      .serialize(Body.CODEC)
      .sync((holder, viewer) -> holder == viewer, Body.STREAM_CODEC)
      .build()
  );

  private static ResourceKey<DamageType> damage(String name) {
    return ResourceKey.create(Registries.DAMAGE_TYPE, FallenCrowns.id(name));
  }

  public static Body of(Player player) {
    return player.getData(BODY);
  }

  private static void set(ServerPlayer player, Body body) {
    if (!body.equals(of(player))) player.setData(BODY, body);
  }

  private static boolean suffers(Player player) {
    return player.isAlive() && !player.isCreative() && !player.isSpectator();
  }

  /** Tired, thirsty people take longer to catch their breath. */
  public static float breath(Player player) {
    if (!suffers(player)) return 1;
    Body body = of(player);
    float breath = body.water() == 0 ? 0.4F : body.isThirsty() ? 0.7F : 1;
    return body.isCold() || body.isHot() ? breath * 0.8F : breath;
  }

  /** A warm bed and a jug of water. */
  public static void recover(ServerPlayer player) {
    set(player, Body.FRESH);
  }

  /** Every dodge and every heavy blow makes thirsty. */
  public static void tire(ServerPlayer player, float stamina) {
    if (!SurvivalSettings.THIRST.get() || !suffers(player)) return;
    set(player, of(player).sweat(stamina * EFFORT));
  }

  // ---- once a second ----

  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    Body body = of(player);
    if (body.isFreezing() && suffers(player)) {
      player.setTicksFrozen(Math.max(player.getTicksFrozen(), frost(body)));
    }
    int time = player.tickCount + player.getId();
    if (time % EVERY != 0) return;
    Body now = suffers(player) ? next(player, body) : Body.FRESH;
    set(player, now);
    weaken(player, now);
    complain(player, body, now);
    if (time % HARM_EVERY == 0) harm(player, now);
  }

  private static Body next(ServerPlayer player, Body body) {
    Body now = body;
    if (!SurvivalSettings.THIRST.get()) now = now.drink(Body.MAX_WATER);
    else if (player.level().getDifficulty() == Difficulty.PEACEFUL) {
      now = now.drink(1);
    } else now = now.sweat(thirst(player, body));
    float to = Climate.around(player);
    float from = body.warmth();
    float speed = Math.abs(to) < Math.abs(from) ? RELIEF : CHANGE;
    speed *= SurvivalSettings.BODY_SPEED.get().floatValue();
    // A small step at the end, so it gets there one day.
    float step = Mth.approach(from, to, 0.02F) - from;
    return now.withWarmth(
      from + step + (to - from - step) * Math.min(1, speed)
    );
  }

  private static float thirst(Player player, Body body) {
    float thirst = BREATHING;
    if (player.isSprinting() || player.isSwimming()) thirst += RUNNING;
    thirst *= 1 + Math.max(0, body.warmth() - 3) * SWEATING;
    if (player.hasEffect(ModEffects.UPSET_STOMACH)) thirst *= SICK;
    return thirst * SurvivalSettings.THIRST_SPEED.get().floatValue();
  }

  private static int frost(Body body) {
    float cold = Mth.inverseLerp(-body.warmth(), Body.BAD, Body.DANGEROUS);
    return Math.round(Mth.clampedLerp(40, FROST, cold));
  }

  // ---- what it does ----

  private static void weaken(ServerPlayer player, Body body) {
    boolean dry = body.water() == 0;
    boolean hot = body.isOverheating();
    change(
      player,
      Attributes.MOVEMENT_SPEED,
      (dry ? -0.12 : 0) + (hot ? -0.08 : 0)
    );
    change(player, Attributes.ATTACK_DAMAGE, dry || hot ? -0.15 : 0);
    change(player, Attributes.ATTACK_SPEED, body.isFreezing() ? -0.15 : 0);
  }

  private static void change(
    ServerPlayer player,
    Holder<Attribute> attribute,
    double amount
  ) {
    AttributeInstance value = player.getAttribute(attribute);
    if (value == null) return;
    AttributeModifier old = value.getModifier(WEAK);
    if (old == null ? amount == 0 : old.amount() == amount) return;
    value.removeModifier(WEAK);
    if (amount != 0) {
      value.addTransientModifier(
        new AttributeModifier(WEAK, amount, Operation.ADD_MULTIPLIED_TOTAL)
      );
    }
  }

  /** Says it once, when it begins. */
  private static void complain(ServerPlayer player, Body old, Body now) {
    complain(player, old, now, body -> body.water() == 0, "parched");
    complain(player, old, now, Body::isThirsty, "thirsty");
    complain(player, old, now, Body::isFreezing, "freezing");
    complain(player, old, now, Body::isCold, "cold");
    complain(player, old, now, Body::isOverheating, "overheating");
    complain(player, old, now, Body::isHot, "hot");
  }

  private static void complain(
    ServerPlayer player,
    Body old,
    Body now,
    Predicate<Body> feels,
    String message
  ) {
    if (!feels.test(now) || feels.test(old)) return;
    player.displayClientMessage(
      Component.translatable("message.fallencrowns." + message),
      true
    );
  }

  // Like hunger: how far it goes depends on the difficulty.
  private static void harm(ServerPlayer player, Body body) {
    if (!SurvivalSettings.HARM.get()) return;
    float spares = switch (player.level().getDifficulty()) {
      case PEACEFUL -> Float.MAX_VALUE;
      case EASY -> 10;
      case NORMAL -> 1;
      case HARD -> 0;
    };
    if (player.getHealth() <= spares) return;
    if (body.water() == 0) hurt(player, THIRST);
    if (body.isInDanger()) hurt(player, body.warmth() > 0 ? HEAT : COLD);
  }

  private static void hurt(ServerPlayer player, ResourceKey<DamageType> by) {
    player.hurt(player.damageSources().source(by), 1);
  }

  // ---- drinking ----

  @SubscribeEvent
  static void onFinish(LivingEntityUseItemEvent.Finish event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    Drink drink = SurvivalData.drink(event.getItem());
    if (drink == null) return;
    // Only bottles of water can be raw, not the potions in the same bottles.
    PotionContents potion = event.getItem().get(DataComponents.POTION_CONTENTS);
    boolean brewed = potion != null && !potion.is(Potions.WATER);
    drink(player, brewed ? drink.boiled() : drink);
  }

  public static void drink(ServerPlayer player, Drink drink) {
    Body body = of(player);
    set(
      player,
      body.drink(drink.water()).withWarmth(body.warmth() + drink.warmth())
    );
    effect(player, ModEffects.WARMED, drink.warmed());
    effect(player, ModEffects.REFRESHED, drink.refreshed());
    if (
      drink.raw() &&
      SurvivalSettings.THIRST.get() &&
      SurvivalSettings.RAW_WATER.get() &&
      player.getRandom().nextFloat() < SICK_CHANCE
    ) effect(player, ModEffects.UPSET_STOMACH, SICK_SECONDS);
  }

  private static void effect(
    ServerPlayer player,
    Holder<MobEffect> effect,
    int seconds
  ) {
    if (seconds > 0) {
      player.addEffect(new MobEffectInstance(effect, seconds * 20));
    }
  }

  private Survival() {}
}
