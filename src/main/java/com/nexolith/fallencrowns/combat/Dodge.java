package com.nexolith.fallencrowns.combat;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.DodgeClient;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.skill.Skill;
import com.nexolith.fallencrowns.skill.SkillEffects;
import com.nexolith.fallencrowns.trinket.TrinketEffects;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Dodge {

  private static final float STAMINA_COST = 25.0F;

  /** Length and safe time in ticks, then the speed it starts with. */
  public enum Direction {
    FORWARD("dodge_forward", 14, 9, 0.55),
    BACK("dodge_back", 11, 6, 0.45),
    LEFT("dodge_left", 11, 6, 0.45),
    RIGHT("dodge_right", 11, 6, 0.45);

    public final String animation;
    public final int ticks;
    public final double speed;
    private final int safeTicks;

    Direction(String animation, int ticks, int safeTicks, double speed) {
      this.animation = animation;
      this.ticks = ticks;
      this.safeTicks = safeTicks;
      this.speed = speed;
    }
  }

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Active>
  > ACTIVE = ATTACHMENTS.register("dodge", () ->
    AttachmentType.builder(() -> new Active(Direction.BACK, -100)).build()
  );

  /** The dodge the player is in right now, or null. */
  @Nullable
  public static Direction active(Player player) {
    Active active = player.getData(ACTIVE);
    return age(player) < active.direction().ticks ? active.direction() : null;
  }

  /** The client calls this first so it feels instant, then the server. */
  public static boolean start(Player player, Direction direction) {
    if (
      !player.onGround() ||
      player.isPassenger() ||
      player.isInWater() ||
      player.isSpectator() ||
      player.hasEffect(Stagger.STAGGERED) ||
      !Stamina.use(player, STAMINA_COST - Heroes.bonus(player, Skill.NIMBLE))
    ) return false;

    begin(player, direction);
    if (player instanceof ServerPlayer server) TrinketEffects.onDodge(server);
    return true;
  }

  public static void begin(Player player, Direction direction) {
    player.setData(ACTIVE, new Active(direction, player.level().getGameTime()));
    player
      .level()
      .playSound(
        player,
        player.blockPosition(),
        SoundEvents.PLAYER_ATTACK_NODAMAGE,
        SoundSource.PLAYERS,
        1.0F,
        1.4F
      );
  }

  private static long age(Player player) {
    return player.level().getGameTime() - player.getData(ACTIVE).start();
  }

  private static boolean isSafe(Entity entity) {
    return (
      entity instanceof Player player &&
      age(player) <
        player.getData(ACTIVE).direction().safeTicks +
          Heroes.bonus(player, Skill.SLIP_AWAY)
    );
  }

  // Only attacks can be dodged. Falling, fire and poison still hurt.
  @SubscribeEvent
  static void onIncomingDamage(LivingIncomingDamageEvent event) {
    if (
      event.getSource().getDirectEntity() == null || !isSafe(event.getEntity())
    ) return;
    event.setCanceled(true);
    if (event.getEntity() instanceof ServerPlayer player) {
      SkillEffects.onDodged(player);
    }
  }

  // Arrows fly past instead of bouncing off.
  @SubscribeEvent
  static void onProjectile(ProjectileImpactEvent event) {
    if (
      event.getRayTraceResult() instanceof EntityHitResult hit &&
      isSafe(hit.getEntity())
    ) event.setCanceled(true);
  }

  public static void registerPayload(RegisterPayloadHandlersEvent event) {
    event
      .registrar("1")
      .playBidirectional(
        Payload.TYPE,
        Payload.CODEC,
        new DirectionalPayloadHandler<>(
          (payload, context) -> DodgeClient.show(payload),
          Dodge::onRequest
        )
      );
  }

  private static void onRequest(Payload payload, IPayloadContext context) {
    Player player = context.player();
    if (!start(player, payload.direction())) return;
    PacketDistributor.sendToPlayersTrackingEntity(
      player,
      new Payload(player.getId(), payload.direction())
    );
  }

  public record Payload(
    int playerId,
    Direction direction
  ) implements CustomPacketPayload {
    static final Type<Payload> TYPE = new Type<>(FallenCrowns.id("dodge"));

    static final StreamCodec<FriendlyByteBuf, Payload> CODEC =
      StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        Payload::playerId,
        NeoForgeStreamCodecs.enumCodec(Direction.class),
        Payload::direction,
        Payload::new
      );

    @Override
    public Type<Payload> type() {
      return TYPE;
    }
  }

  private record Active(Direction direction, long start) {}

  private Dodge() {}
}
