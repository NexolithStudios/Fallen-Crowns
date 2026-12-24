package com.nexolith.fallencrowns.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.EightfoldCrownItem;
import com.nexolith.fallencrowns.loot.Bonus;
import com.nexolith.fallencrowns.loot.Gear;
import com.nexolith.fallencrowns.net.ModNetwork;
import com.nexolith.fallencrowns.net.PowerPayload;
import com.nexolith.fallencrowns.net.PowersPayload;
import com.nexolith.fallencrowns.net.ToastPayload;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.skill.Skill;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Which crown powers a player has claimed and which three are ready to use. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Powers {

  public static final int SLOTS = 4;
  public static final int EMPTY = -1;

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Data>
  > DATA = ATTACHMENTS.register("powers", () ->
    AttachmentType.builder(() -> new Data(0, List.of()))
      .serialize(Data.CODEC)
      .copyOnDeath()
      .build()
  );

  /** What gets saved. Cooldowns are only kept while playing. */
  public static final class Data {

    static final Codec<Data> CODEC = RecordCodecBuilder.create(instance ->
      instance
        .group(
          Codec.INT.fieldOf("claimed").forGetter(data -> data.claimed),
          Codec.INT.listOf()
            .fieldOf("slots")
            .forGetter(data -> data.slots)
        )
        .apply(instance, Data::new)
    );

    private int claimed;
    private final List<Integer> slots;
    private final long[] readyAt = new long[Power.values().length];

    Data(int claimed, List<Integer> slots) {
      this.claimed = claimed;
      this.slots = new ArrayList<>(slots);
      while (this.slots.size() < SLOTS) this.slots.add(EMPTY);
    }

    public boolean hasAny() {
      return claimed != 0;
    }

    public boolean has(Power power) {
      return (claimed & (1 << power.ordinal())) != 0;
    }

    /** How many of the eight crowns this player has taken. */
    public int crowns() {
      int count = 0;
      for (Power power : Power.values()) {
        if (!power.isArt() && has(power)) count++;
      }
      return count;
    }

    /** The power in a slot, or null. */
    public Power slot(int slot) {
      int index = slots.get(slot);
      return index < 0 ? null : Power.values()[index];
    }

    /** From 1 right after using it down to 0 when it is ready. */
    public float cooldown(Player player, Power power) {
      long left = readyAt[power.ordinal()] - player.level().getGameTime();
      return Math.clamp((float) left / power.cooldown, 0F, 1F);
    }
  }

  public static Data of(Player player) {
    return player.getData(DATA);
  }

  /** Puts it on the first free key, too. */
  public static void learn(ServerPlayer player, Power power) {
    Data data = of(player);
    data.claimed |= 1 << power.ordinal();
    int free = data.slots.indexOf(EMPTY);
    if (free >= 0) data.slots.set(free, power.ordinal());
    sync(player);
  }

  public static void forgetArts(ServerPlayer player) {
    Data data = of(player);
    for (Power power : Power.values()) {
      if (!power.isArt()) continue;
      data.claimed &= ~(1 << power.ordinal());
      data.slots.replaceAll(slot -> slot == power.ordinal() ? EMPTY : slot);
    }
    sync(player);
  }

  public static void claim(ServerPlayer player, Realm realm) {
    learn(player, Power.of(realm));
    ModNetwork.animate(player, "claim_crown", 64, false);
    PacketDistributor.sendToPlayer(
      player,
      new ToastPayload("crown_claimed", realm.id)
    );
    player
      .level()
      .playSound(
        null,
        player.blockPosition(),
        ModSounds.CROWN.get(),
        SoundSource.PLAYERS,
        1,
        1
      );
  }

  /** A key was pressed, or the powers screen moved something. */
  public static void onRequest(ServerPlayer player, PowerPayload payload) {
    Data data = of(player);
    int slot = payload.slot();
    if (slot < 0 || slot >= SLOTS) return;

    if (payload.power() == PowerPayload.USE) {
      Power power = data.slot(slot);
      if (power == null || data.cooldown(player, power) > 0) return;
      if (!PowerUses.use(player, power)) return;
      float faster =
        Heroes.percent(player, Skill.CROWN_BOND) +
        Gear.percent(player, Bonus.FOCUS) +
        (EightfoldCrownItem.isWorn(player) ? EightfoldCrownItem.FOCUS : 0);
      data.readyAt[power.ordinal()] =
        player.level().getGameTime() +
        Math.round(power.cooldown * Math.max(0.3F, 1 - faster));
    } else {
      int power = payload.power();
      if (power >= Power.values().length) return;
      if (power >= 0 && !data.has(Power.values()[power])) return;
      int other = power < 0 ? -1 : data.slots.indexOf(power);
      if (other >= 0) data.slots.set(other, data.slots.get(slot));
      data.slots.set(slot, Math.max(EMPTY, power));
    }
    sync(player);
  }

  /** Makes everything that is recharging ready sooner. */
  public static void hasten(ServerPlayer player, int ticks) {
    Data data = of(player);
    for (int i = 0; i < data.readyAt.length; i++) data.readyAt[i] -= ticks;
    sync(player);
  }

  public static void sync(ServerPlayer player) {
    Data data = of(player);
    List<Integer> left = new ArrayList<>();
    for (long ready : data.readyAt) {
      left.add((int) Math.max(0, ready - player.level().getGameTime()));
    }
    List<Integer> slots = data.slots
      .stream()
      .map(slot -> slot + 1)
      .toList();
    PacketDistributor.sendToPlayer(
      player,
      new PowersPayload(data.claimed, slots, left)
    );
  }

  /** Client side: remember what the server said. */
  public static void receive(Player player, PowersPayload payload) {
    Data data = of(player);
    data.claimed = payload.claimed();
    for (int i = 0; i < SLOTS; i++) {
      data.slots.set(i, payload.slots().get(i) - 1);
    }
    for (int i = 0; i < data.readyAt.length; i++) {
      data.readyAt[i] =
        player.level().getGameTime() + payload.cooldowns().get(i);
    }
  }

  // Slams land when the player does, and breath lasts a while.
  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    if (!player.isAlive()) {
      PowerUses.LANDINGS.remove(player);
      PowerUses.BREATHS.remove(player);
      return;
    }

    PowerUses.Landing landing = PowerUses.LANDINGS.get(player);
    if (landing != null) {
      int age = player.tickCount - landing.until() + 80;
      player.resetFallDistance();
      if (landing.power() == Power.STORM_DIVE && age == 12) {
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        player.setDeltaMovement(look.x * 0.9, -1.6, look.z * 0.9);
        player.hurtMarked = true;
      }
      if (age > 6 && player.onGround()) {
        PowerUses.LANDINGS.remove(player);
        PowerUses.land(player, landing.power());
      } else if (player.tickCount > landing.until()) {
        PowerUses.LANDINGS.remove(player);
      }
    }

    Integer breath = PowerUses.BREATHS.get(player);
    if (breath == null) return;
    PowerUses.breathTick(player, breath);
    if (breath <= 1) PowerUses.BREATHS.remove(player);
    else PowerUses.BREATHS.put(player, breath - 1);
  }

  @SubscribeEvent
  static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) sync(player);
  }

  @SubscribeEvent
  static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) sync(player);
  }

  @SubscribeEvent
  static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) sync(player);
  }

  private Powers() {}
}
