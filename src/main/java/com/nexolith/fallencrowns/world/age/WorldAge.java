package com.nexolith.fallencrowns.world.age;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.net.AgePayload;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Every time the First King falls, a new age begins: the castles fill again
 * (see Refill), everything in them is stronger, and so is what they guard.
 */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class WorldAge extends SavedData {

  public static final int LAST = 9;

  private static final ResourceLocation AGE = FallenCrowns.id("world_age");
  private static final double HEALTH = 0.4;
  private static final double DAMAGE = 0.2;

  // From the second age on the first castles are almost as hard as the last.
  private static final double WEAK_HEALTH = 1.5;
  private static final double WEAK_DAMAGE = 0.9;

  private static final SavedData.Factory<WorldAge> FACTORY =
    new SavedData.Factory<>(WorldAge::new, WorldAge::load);

  private int age;

  private static WorldAge get(MinecraftServer server) {
    return server
      .overworld()
      .getDataStorage()
      .computeIfAbsent(FACTORY, "fallencrowns_age");
  }

  /** Zero until the First King falls for the first time. */
  public static int of(Level level) {
    return level.getServer() == null ? 0 : get(level.getServer()).age;
  }

  public static void advance(MinecraftServer server) {
    set(server, get(server).age + 1);
    PacketDistributor.sendToAllPlayers(new AgePayload(get(server).age));
  }

  public static void set(MinecraftServer server, int age) {
    WorldAge world = get(server);
    world.age = Math.clamp(age, 0, LAST);
    world.setDirty();
  }

  // Everybody who joins the world is as strong as its age wants, no matter
  // when they were born.
  @SubscribeEvent
  static void onJoin(EntityJoinLevelEvent event) {
    if (
      !event.getLevel().isClientSide() &&
      event.getEntity() instanceof RealmMob mob &&
      !mob.isEcho()
    ) strengthen(mob, of(event.getLevel()));
  }

  private static void strengthen(RealmMob mob, int age) {
    MobKind kind = mob.kind();
    double weak = age == 0 ? 0 : (8 - kind.realm.tier()) / 7.0;
    double left = mob.getHealth() / mob.getMaxHealth();
    if (
      !scale(mob, Attributes.MAX_HEALTH, age * HEALTH + weak * WEAK_HEALTH)
    ) return;
    scale(mob, Attributes.ATTACK_DAMAGE, age * DAMAGE + weak * WEAK_DAMAGE);
    mob.setHealth((float) (left * mob.getMaxHealth()));
  }

  /** False if it already was like that. */
  private static boolean scale(
    RealmMob mob,
    Holder<Attribute> what,
    double more
  ) {
    AttributeInstance value = mob.getAttribute(what);
    AttributeModifier old = value.getModifier(AGE);
    if ((old == null ? 0 : old.amount()) == more) return false;
    value.addOrReplacePermanentModifier(
      new AttributeModifier(AGE, more, Operation.ADD_MULTIPLIED_BASE)
    );
    return true;
  }

  private static WorldAge load(CompoundTag tag, HolderLookup.Provider lookup) {
    WorldAge world = new WorldAge();
    world.age = tag.getInt("Age");
    return world;
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
    tag.putInt("Age", age);
    return tag;
  }
}
