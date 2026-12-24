package com.nexolith.fallencrowns.cutscene;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.entity.MobKinds;
import com.nexolith.fallencrowns.entity.ModEntities;
import com.nexolith.fallencrowns.entity.RealmMob;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Starts the films of the eight bosses and keeps everyone safe meanwhile. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Cutscenes {

  private static final List<Cutscene> RUNNING = new ArrayList<>();

  /** A boss gate was just opened. */
  public static void onGateOpened(
    ServerLevel level,
    BlockPos gate,
    Direction outside
  ) {
    bossBehind(level, gate, outside)
      .filter(RealmMob::isDormant)
      .ifPresent(boss ->
        play(
          "entrance",
          boss,
          new Stage(boss.position(), outside.toYRot()),
          playersNear(level, gate.getCenter(), 12)
        )
      );
  }

  /** The living boss in the hall behind this gate. */
  public static Optional<RealmMob> bossBehind(
    ServerLevel level,
    BlockPos gate,
    Direction outside
  ) {
    Direction in = outside.getOpposite();
    Direction side = in.getClockWise();
    AABB hall = AABB.encapsulatingFullBlocks(
      gate.relative(side, -20).below(4),
      gate.relative(side, 20).relative(in, 46).above(16)
    );
    return level
      .getEntitiesOfClass(
        RealmMob.class,
        hall,
        mob -> mob.kind().isBoss() && mob.isAlive()
      )
      .stream()
      .min(
        Comparator.comparingDouble(mob -> mob.distanceToSqr(gate.getCenter()))
      );
  }

  /** Somebody walked up to a sleeping boss. True if a film starts. */
  public static boolean onApproach(RealmMob boss) {
    return (
      boss.level() instanceof ServerLevel level &&
      play(
        "entrance",
        boss,
        new Stage(boss.position(), boss.getYRot()),
        playersNear(level, boss.position(), 20)
      )
    );
  }

  public static void onDefeat(RealmMob boss) {
    if (!(boss.level() instanceof ServerLevel level)) return;
    Stage stage = boss.stage();
    if (stage == null) stage = new Stage(boss.position(), boss.getYRot());
    play("victory", boss, stage, playersNear(level, boss.position(), 40));
  }

  private static boolean play(
    String scene,
    RealmMob boss,
    Stage stage,
    List<ServerPlayer> cast
  ) {
    Film film = Films.get(boss.kind().id, scene);
    if (film == null || cast.isEmpty()) return false;
    Cutscene cutscene = new Cutscene(
      film,
      boss,
      stage,
      new ArrayList<>(cast),
      scene.equals("victory")
    );
    RUNNING.add(cutscene);
    cutscene.start();
    return true;
  }

  private static List<ServerPlayer> playersNear(
    ServerLevel level,
    Vec3 pos,
    double range
  ) {
    return level
      .getPlayers(
        player ->
          player.isAlive() &&
          !player.isSpectator() &&
          of(player) == null &&
          player.distanceToSqr(pos) < range * range
      )
      .stream()
      .sorted(Comparator.comparingDouble(player -> player.distanceToSqr(pos)))
      .toList();
  }

  @Nullable
  private static Cutscene of(@Nullable Entity entity) {
    for (Cutscene cutscene : RUNNING) {
      if (cutscene.boss == entity || cutscene.cast.contains(entity)) {
        return cutscene;
      }
    }
    return null;
  }

  public static void skip(ServerPlayer player) {
    Cutscene cutscene = of(player);
    if (cutscene != null) cutscene.skip(player);
  }

  @SubscribeEvent
  static void onTick(ServerTickEvent.Post event) {
    if (!event.getServer().tickRateManager().runsNormally()) return;
    for (Cutscene cutscene : List.copyOf(RUNNING)) {
      if (cutscene.tick()) continue;
      RUNNING.remove(cutscene);
      cutscene.end();
    }
  }

  // Nothing may get lost if the world closes in the middle of a film.
  @SubscribeEvent
  static void onStop(ServerStoppingEvent event) {
    RUNNING.forEach(Cutscene::end);
    RUNNING.clear();
  }

  @SubscribeEvent
  static void onHurt(EntityInvulnerabilityCheckEvent event) {
    if (
      !RUNNING.isEmpty() &&
      !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) &&
      of(event.getEntity()) != null
    ) event.setInvulnerable(true);
  }

  @SubscribeEvent
  static void onTarget(LivingChangeTargetEvent event) {
    if (
      !RUNNING.isEmpty() && of(event.getNewAboutToBeSetTarget()) != null
    ) event.setCanceled(true);
  }

  // The loot of a boss comes out when its film is over.
  @SubscribeEvent
  static void onDrops(LivingDropsEvent event) {
    Cutscene cutscene = of(event.getEntity());
    if (cutscene == null) return;
    cutscene.loot.addAll(event.getDrops());
    event.setCanceled(true);
  }

  @SubscribeEvent
  static void onExperience(LivingExperienceDropEvent event) {
    Cutscene cutscene = of(event.getEntity());
    if (cutscene == null) return;
    cutscene.experience += event.getDroppedExperience();
    event.setCanceled(true);
  }

  @SubscribeEvent
  static void onReload(AddReloadListenerEvent event) {
    event.addListener(new Films());
  }

  // To look at a film without a fight: /fallencrowns cutscene fallen_king entrance
  @SubscribeEvent
  static void onCommands(RegisterCommandsEvent event) {
    event.getDispatcher().register(
      Commands.literal(FallenCrowns.MOD_ID)
        .requires(source -> source.hasPermission(2))
        .then(
          Commands.literal("cutscene").then(
            Commands.argument("boss", StringArgumentType.word())
              .suggests((context, builder) ->
                SharedSuggestionProvider.suggest(
                  MobKinds.all()
                    .stream()
                    .filter(MobKind::isBoss)
                    .map(kind -> kind.id),
                  builder
                )
              )
              .then(
                Commands.argument("scene", StringArgumentType.word())
                  .suggests((context, builder) ->
                    SharedSuggestionProvider.suggest(
                      List.of("entrance", "victory"),
                      builder
                    )
                  )
                  .executes(context ->
                    show(
                      context.getSource(),
                      StringArgumentType.getString(context, "boss"),
                      StringArgumentType.getString(context, "scene")
                    )
                  )
              )
          )
        )
    );
  }

  private static int show(CommandSourceStack source, String id, String scene) {
    ServerLevel level = source.getLevel();
    if (
      Films.get(id, scene) == null ||
      !(ModEntities.mob(id).create(level) instanceof RealmMob boss)
    ) return 0;
    Stage stage = new Stage(source.getPosition(), source.getRotation().y);
    boss.setPos(stage.origin());
    if (scene.equals("entrance")) boss.setDormant();
    level.addFreshEntity(boss);
    boss.onlyForShow();
    if (scene.equals("victory")) boss.play("death");
    return play(scene, boss, stage, playersNear(level, stage.origin(), 40))
      ? 1
      : 0;
  }

  private Cutscenes() {}
}
