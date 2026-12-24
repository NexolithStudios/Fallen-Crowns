package com.nexolith.fallencrowns.combat;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.loot.Bonus;
import com.nexolith.fallencrowns.loot.Gear;
import com.nexolith.fallencrowns.net.StaminaPayload;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.skill.Skill;
import com.nexolith.fallencrowns.survival.Survival;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Stamina refills on its own, so only the last use is stored. */
public final class Stamina {

  private static final float MAX = 100.0F;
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

  public static float max(Player player) {
    return (
      MAX +
      Heroes.bonus(player, Skill.ENDURANCE) +
      Gear.bonus(player, Bonus.STAMINA)
    );
  }

  public static float get(Player player) {
    Used used = player.getData(USED);
    long refilling = player.level().getGameTime() - used.time() - REFILL_DELAY;
    float refilled =
      Math.max(0, refilling) * REFILL_PER_TICK * Survival.breath(player);
    float missing = used.amount() - refilled;
    return max(player) - Math.max(0, missing);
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
      new Used(max(player) - left + amount, player.level().getGameTime())
    );
    if (player instanceof ServerPlayer server) Survival.tire(server, amount);
    return true;
  }

  public static void refill(Player player) {
    player.setData(USED, new Used(0, 0));
  }

  /** A skill gave some back. Only the server knows, so it tells the player. */
  public static void give(ServerPlayer player, float amount) {
    Used used = player.getData(USED);
    if (amount <= 0 || get(player) >= max(player)) return;
    Used less = new Used(Math.max(0, used.amount() - amount), used.time());
    player.setData(USED, less);
    PacketDistributor.sendToPlayer(
      player,
      new StaminaPayload(less.amount(), less.time())
    );
  }

  public static void receive(Player player, StaminaPayload payload) {
    player.setData(USED, new Used(payload.used(), payload.time()));
  }

  private record Used(float amount, long time) {}

  private Stamina() {}
}
