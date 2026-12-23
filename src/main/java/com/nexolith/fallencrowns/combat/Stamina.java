package com.nexolith.fallencrowns.combat;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.effect.ModEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Stamina refills on its own, so only the last use is stored. */
public final class Stamina {

  public static final float MAX = 100.0F;
  private static final int REFILL_DELAY = 20;
  private static final float REFILL_PER_TICK = 1.25F;
  private static final float LAG_SLACK = 5.0F;

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Used>
  > USED = ATTACHMENTS.register("stamina", () ->
    AttachmentType.builder(() -> new Used(0, 0)).build()
  );

  public static float get(Player player) {
    Used used = player.getData(USED);
    long refilling = player.level().getGameTime() - used.time() - REFILL_DELAY;
    float missing = used.amount() - Math.max(0, refilling) * REFILL_PER_TICK;
    return MAX - Math.max(0, missing);
  }

  /** Runs on both sides, so the player never waits for the server. */
  public static boolean use(Player player, float amount) {
    if (player.hasEffect(ModEffects.HEARTY_MEAL)) amount *= 0.75F;
    if (player.hasEffect(ModEffects.EXHAUSTED)) amount *= 1.5F;
    float left = get(player);
    float slack = player.level().isClientSide ? 0 : LAG_SLACK;
    if (left + slack < amount) return false;

    player.setData(
      USED,
      new Used(MAX - left + amount, player.level().getGameTime())
    );
    return true;
  }

  public static void refill(Player player) {
    player.setData(USED, new Used(0, 0));
  }

  private record Used(float amount, long time) {}

  private Stamina() {}
}
