package com.nexolith.fallencrowns.raid;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.entity.MobKinds;
import com.nexolith.fallencrowns.entity.ModEntities;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.quest.TownGuard;
import com.nexolith.fallencrowns.quest.Townsfolk;
import com.nexolith.fallencrowns.skill.Heroes;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One attack on a town: waves of enemies until all are beaten. */
public final class TownRaid {

  private static final int FIRST_PAUSE = 160;
  private static final int PAUSE = 140;
  private static final int ALONE_TICKS = 1200;
  private static final int THINK_TICKS = 40;
  private static final int LONGEST_WAVE = 6000;
  private static final int MOST_AT_ONCE = 22;
  private static final int FIELD = 40; // how far around the town it goes on

  private final ServerLevel level;
  private final Town town;
  private final int crowns;
  private final int waves;
  private final ServerBossEvent bar = new ServerBossEvent(
    Component.empty(),
    BossEvent.BossBarColor.RED,
    BossEvent.BossBarOverlay.NOTCHED_6
  );
  private final List<RealmMob> raiders = new ArrayList<>();

  private int wave;
  private int pause = FIRST_PAUSE;
  private int age; // of this wave
  private int alone;
  private float health = 1; // of the whole wave when it arrived

  TownRaid(ServerLevel level, Town town, ServerPlayer player) {
    this.level = level;
    this.town = town;
    crowns = Powers.of(player).crowns();
    waves = 3 + crowns / 3;
    bar.setName(Component.translatable("raid.fallencrowns.coming"));
    bar.setProgress(0);
    level.playSound(
      null,
      town.square(),
      SoundEvents.BELL_BLOCK,
      SoundSource.BLOCKS,
      8,
      0.8F
    );
    tell(Component.translatable("raid.fallencrowns.warning"));
  }

  public int wave() {
    return wave;
  }

  public int waves() {
    return waves;
  }

  public List<RealmMob> raiders() {
    return raiders;
  }

  boolean owns(Entity entity) {
    return raiders.contains(entity);
  }

  /** Returns false when it is over. */
  boolean tick() {
    List<ServerPlayer> defenders = defenders();
    for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
      if (!isNear(player)) bar.removePlayer(player);
    }
    level.players().stream().filter(this::isNear).forEach(bar::addPlayer);

    alone = defenders.isEmpty() ? alone + 1 : 0;
    if (alone > ALONE_TICKS) return lose();
    raiders.removeIf(raider -> !raider.isAlive());

    if (pause > 0) {
      bar.setProgress(Mth.clamp(1 - (float) pause / PAUSE, 0, 1));
      if (--pause == 0 && !defenders.isEmpty()) attack(defenders);
      else if (pause == 0) pause = 20;
      return true;
    }
    age++;
    if (raiders.isEmpty()) {
      if (wave >= waves) return win(defenders);
      pause = PAUSE;
      bar.setName(Component.translatable("raid.fallencrowns.next"));
      return true;
    }
    float left = 0;
    for (RealmMob raider : raiders) left += raider.getHealth();
    bar.setProgress(Mth.clamp(left / health, 0, 1));
    if (age % THINK_TICKS == 0) think(defenders);
    return true;
  }

  // ---- the enemy ----

  private void attack(List<ServerPlayer> defenders) {
    wave++;
    age = 0;
    bar.setName(Component.translatable("raid.fallencrowns.wave", wave, waves));
    RandomSource random = level.random;
    double from = random.nextDouble() * Mth.TWO_PI;
    float strength =
      (5 + wave * 2.2F + crowns * 0.9F) * (0.65F + 0.35F * defenders.size());
    List<String> army = army(random, Math.min(MOST_AT_ONCE, strength));
    BlockPos camp = null;
    health = 0;
    for (int i = 0; i < army.size(); i++) {
      if (i % 6 == 0) {
        camp = camp(random, from + (i / 6) * 2.1);
        horn(camp);
      }
      BlockPos spot = ground(
        camp.getX() + random.nextInt(9) - 4,
        camp.getZ() + random.nextInt(9) - 4
      );
      RealmMob raider = ModEntities.mob(army.get(i)).create(
        level,
        null,
        spot,
        MobSpawnType.EVENT,
        false,
        false
      );
      if (raider == null) continue;
      raider.addTag(Raids.RAIDER);
      raider.setPersistenceRequired();
      raider.restrictTo(town.square(), 12);
      level.addFreshEntityWithPassengers(raider);
      raider.setTarget(nearest(raider, defenders));
      raiders.add(raider);
      health += raider.getHealth();
    }
    tell(Component.translatable("raid.fallencrowns.arrived", side(camp)));
  }

  /** Bandits first. With every crown worse things come along. */
  private List<String> army(RandomSource random, float strength) {
    List<String> army = new ArrayList<>();
    if (wave == waves) {
      army.add("bandit_chief");
      strength -= 4;
    }
    while (strength > 0) {
      int realm = random.nextInt(crowns + 1);
      if (realm > 0 && random.nextBoolean()) {
        army.add(creature(random, Realm.byIndex(realm - 1)));
        strength -= 1.4F;
      } else if (random.nextInt(5) == 0) {
        army.add("bandit_brute");
        strength -= 2;
      } else {
        army.add(random.nextInt(3) == 0 ? "bandit_archer" : "bandit");
        strength--;
      }
    }
    return army;
  }

  private static String creature(RandomSource random, Realm realm) {
    List<MobKind> kinds = MobKinds.all()
      .stream()
      .filter(
        kind ->
          kind.realm == realm &&
          kind.rank == MobKind.Rank.MOB &&
          kind.movement == MobKind.Movement.WALK &&
          !kind.id.startsWith("bandit")
      )
      .toList();
    return kinds.isEmpty()
      ? "bandit"
      : kinds.get(random.nextInt(kinds.size())).id;
  }

  /** A dry place outside the walls. */
  private BlockPos camp(RandomSource random, double angle) {
    BlockPos best = null;
    for (int i = 0; i < 24; i++) {
      double way = angle + (i % 2 == 0 ? i : -i) * 0.14;
      double far = town.radius() + 7 + random.nextInt(9);
      BlockPos spot = ground(
        Mth.floor(town.square().getX() + Math.cos(way) * far),
        Mth.floor(town.square().getZ() + Math.sin(way) * far)
      );
      if (best == null) best = spot;
      if (
        level.getFluidState(spot.below()).isEmpty() &&
        Math.abs(spot.getY() - town.square().getY()) < 12
      ) return spot;
    }
    return best;
  }

  private BlockPos ground(int x, int z) {
    return level.getHeightmapPos(
      Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
      new BlockPos(x, 0, z)
    );
  }

  // Nobody gets lost: whoever sees no enemy goes for the nearest one, and
  // whoever fell into a hole or takes forever comes back from another side.
  private void think(List<ServerPlayer> defenders) {
    for (RealmMob raider : raiders) {
      LivingEntity target = raider.getTarget();
      if (target == null || !target.isAlive()) {
        raider.setTarget(nearest(raider, defenders));
      }
      boolean lost =
        !raider.blockPosition().closerThan(town.square(), field()) ||
        raider.getY() < town.square().getY() - 14 ||
        (age % 800 == 0 && raider.getHealth() == raider.getMaxHealth());
      if (lost && !raider.isAttacking()) {
        BlockPos spot = camp(level.random, level.random.nextDouble() * 6);
        raider.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
      }
      if (raiders.size() <= 3 || age > LONGEST_WAVE) {
        raider.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60));
      }
    }
  }

  private static LivingEntity nearest(
    RealmMob raider,
    List<ServerPlayer> defenders
  ) {
    ServerPlayer nearest = null;
    for (ServerPlayer player : defenders) {
      if (player.isCreative()) continue;
      if (
        nearest == null ||
        raider.distanceToSqr(player) < raider.distanceToSqr(nearest)
      ) nearest = player;
    }
    return nearest;
  }

  // ---- the end ----

  private boolean win(List<ServerPlayer> defenders) {
    finish();
    tell(Component.translatable("raid.fallencrowns.won"));
    for (ServerPlayer player : defenders) {
      give(player, "crown_coin", 4 + waves + crowns * 2);
      give(player, "silver_coin", 8 + level.random.nextInt(9));
      give(player, "sealed_relic", 1);
      if (crowns > 2) give(player, "crown_shard", 1);
      Heroes.addXp(player, 120 + crowns * 60);
      Heroes.award(player, "town_saved");
    }
    for (Entity person : people()) {
      if (person instanceof Townsfolk folk) folk.cheer();
      if (person instanceof TownGuard guard) guard.heal(guard.getMaxHealth());
      firework(person.position());
    }
    level.playSound(
      null,
      town.square(),
      SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
      SoundSource.PLAYERS,
      4,
      1
    );
    return false;
  }

  /** The shops are empty until they get something new. */
  private boolean lose() {
    finish();
    for (Entity person : people()) {
      if (person instanceof Townsfolk folk) folk.sellOut();
    }
    return false;
  }

  private void finish() {
    bar.removeAllPlayers();
    raiders.forEach(Entity::discard);
  }

  private List<Entity> people() {
    return level.getEntities(
      (Entity) null,
      new AABB(town.square()).inflate(town.radius(), 24, town.radius()),
      entity -> entity instanceof Townsfolk || entity instanceof TownGuard
    );
  }

  private void give(ServerPlayer player, String item, int count) {
    Item kind = ModItems.get(item);
    ItemStack stack = new ItemStack(kind, count);
    if (!player.getInventory().add(stack)) player.drop(stack, false);
  }

  private void firework(Vec3 pos) {
    ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
    rocket.set(
      DataComponents.FIREWORKS,
      new Fireworks(
        1,
        List.of(
          new FireworkExplosion(
            FireworkExplosion.Shape.STAR,
            IntList.of(
              DyeColor.YELLOW.getFireworkColor(),
              DyeColor.BLUE.getFireworkColor()
            ),
            IntList.of(),
            true,
            true
          )
        )
      )
    );
    level.addFreshEntity(
      new FireworkRocketEntity(level, pos.x, pos.y + 2, pos.z, rocket)
    );
  }

  // ---- who and where ----

  private int field() {
    return town.radius() + FIELD;
  }

  private boolean isNear(ServerPlayer player) {
    return (
      player.serverLevel() == level &&
      player.blockPosition().closerThan(town.square(), field())
    );
  }

  private List<ServerPlayer> defenders() {
    return level
      .players()
      .stream()
      .filter(player -> player.isAlive() && !player.isSpectator())
      .filter(this::isNear)
      .toList();
  }

  private void horn(BlockPos pos) {
    level.playSound(
      null,
      pos,
      SoundEvents.RAID_HORN.value(),
      SoundSource.HOSTILE,
      10,
      1
    );
  }

  private Component side(BlockPos camp) {
    double dx = camp.getX() - town.square().getX();
    double dz = camp.getZ() - town.square().getZ();
    int side = Math.floorMod(
      Math.round((float) (Mth.atan2(dx, -dz) / Math.PI) * 4),
      8
    );
    return Component.translatable("gui.fallencrowns.direction." + side);
  }

  private void tell(Component words) {
    for (ServerPlayer player : level.players()) {
      if (isNear(player)) player.displayClientMessage(words, true);
    }
  }
}
