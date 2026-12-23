package com.nexolith.fallencrowns.cutscene;

import com.nexolith.fallencrowns.cutscene.Film.Cue;
import com.nexolith.fallencrowns.cutscene.Film.Walk;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.net.CutsceneEndPayload;
import com.nexolith.fallencrowns.net.CutscenePayload;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** A film that is playing right now. The boss and all players are frozen. */
final class Cutscene {

  final RealmMob boss;
  final List<ServerPlayer> cast;
  final List<Entity> loot = new ArrayList<>();
  int experience;

  private final Film film;
  private final Stage stage;
  private final boolean victory;
  private final Set<ServerPlayer> skipped = new HashSet<>();
  private int age;

  Cutscene(
    Film film,
    RealmMob boss,
    Stage stage,
    List<ServerPlayer> cast,
    boolean victory
  ) {
    this.film = film;
    this.boss = boss;
    this.stage = stage;
    this.cast = cast;
    this.victory = victory;
  }

  void start() {
    boss.act(stage);
    CutscenePayload payload = new CutscenePayload(
      film,
      boss.getId(),
      stage,
      victory,
      cast.stream().map(Entity::getId).toList()
    );
    double z = film.walk().map(Walk::start).orElse(film.mark());
    for (ServerPlayer player : cast) {
      player.stopRiding();
      player.stopUsingItem();
      player.closeContainer();
    }
    if (z > 0) lineUp(z, 1);
    cast.forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    calmDown();
  }

  /** Three in a row, so everyone fits through the gate. */
  private void lineUp(double z, double gap) {
    for (int i = 0; i < cast.size(); i++) {
      int column = ((i % 3) * (3 * (i % 3) - 5)) / 2; // 0, -1, 1
      ServerPlayer player = cast.get(i);
      Vec3 spot = ground(player, stage.at(column * gap, 0, z + (i / 3) * 1.5));
      if (spot == null) spot = player.position();
      player.connection.teleport(spot.x, spot.y, spot.z, stage.yaw() + 180, 0);
      player.fallDistance = 0;
    }
  }

  // Bosses can die anywhere, also on a mountain or next to a wall.
  @Nullable
  private static Vec3 ground(Entity entity, Vec3 spot) {
    for (int up : new int[] { 0, 1, -1, 2, -2, 3, -3 }) {
      Vec3 place = spot.add(0, up, 0);
      AABB box = entity.getDimensions(Pose.STANDING).makeBoundingBox(place);
      if (
        entity.level().noBlockCollision(entity, box) &&
        !entity.level().noBlockCollision(entity, box.move(0, -1, 0))
      ) return place;
    }
    return null;
  }

  private void calmDown() {
    for (Mob mob : boss
      .level()
      .getEntitiesOfClass(
        Mob.class,
        new AABB(stage.origin(), stage.origin()).inflate(48)
      )) {
      if (cast.contains(mob.getTarget())) mob.setTarget(null);
    }
  }

  /** False once it is over. */
  boolean tick() {
    age++;
    cast.removeIf(
      player -> player.isRemoved() || player.level() != boss.level()
    );
    if (film.walk().isPresent()) {
      if (age == Math.round(film.walk().get().to() * 20)) {
        lineUp(film.mark(), 2);
      }
    }
    for (Cue cue : film.cues()) {
      if (cue.isForServer() && cue.startsAt(age)) run(cue);
    }
    return (
      age < film.length() * 20 &&
      !boss.isRemoved() &&
      !skipped.containsAll(cast)
    );
  }

  private void run(Cue cue) {
    if (cue.action().equals("boss")) boss.play(cue.id());
    else if (boss.level() instanceof ServerLevel level) {
      boolean clear = cue.id().equals("clear");
      level.setWeatherParameters(
        clear ? 6000 : 0,
        clear ? 0 : 6000,
        !clear,
        cue.id().equals("thunder")
      );
    }
  }

  void skip(ServerPlayer player) {
    skipped.add(player);
  }

  void end() {
    if (film.walk().isPresent() && age < film.walk().get().to() * 20) {
      lineUp(film.mark(), 2);
    }
    for (ServerPlayer player : cast) {
      PacketDistributor.sendToPlayer(player, new CutsceneEndPayload());
    }
    if (victory) dropLoot();
    boss.stopActing(cast.isEmpty() ? null : cast.getFirst());
  }

  private void dropLoot() {
    if (!(boss.level() instanceof ServerLevel level)) return;
    Vec3 spot = ground(boss, stage.at(0, 0, film.mark() / 2));
    if (spot == null) spot = boss.position();
    for (Entity item : loot) {
      item.setPos(spot.add(0, 0.5, 0));
      level.addFreshEntity(item);
    }
    if (experience > 0) ExperienceOrb.award(level, spot, experience);
  }
}
