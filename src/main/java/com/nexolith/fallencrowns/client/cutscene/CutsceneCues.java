package com.nexolith.fallencrowns.client.cutscene;

import com.mojang.math.Transformation;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.client.ClientSettings;
import com.nexolith.fallencrowns.client.PlayerAnimations;
import com.nexolith.fallencrowns.cutscene.Film.Cue;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import com.nexolith.fallencrowns.particle.ModParticles;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Everything in a film that isn't the camera: sounds, sparks and spells. */
final class CutsceneCues {

  /** An item that floats from one place to another. */
  private record Floating(Display.ItemDisplay item, Cue cue) {}

  private static final List<Entity> PROPS = new ArrayList<>();
  private static final List<Floating> ITEMS = new ArrayList<>();

  static void reset() {
    PROPS.forEach(Entity::discard);
    PROPS.clear();
    ITEMS.clear();
  }

  static void tick(ClientLevel level, int age) {
    for (Cue cue : CutsceneClient.show.film().cues()) {
      switch (cue.action()) {
        case "sound" -> {
          if (cue.startsAt(age)) sound(level, cue);
        }
        case "particles" -> {
          if (cue.startsAt(age) || cue.runsAt(age)) particles(level, cue);
        }
        case "spell" -> {
          if (cue.startsAt(age)) spell(level, cue);
        }
        case "item" -> {
          if (cue.startsAt(age)) item(level, cue);
        }
        case "player" -> {
          if (cue.startsAt(age)) player(level, cue);
        }
        case "vanish" -> {
          RealmMob boss = CutsceneClient.boss();
          if (cue.startsAt(age) && boss != null) boss.vanished = true;
        }
        default -> {
        }
      }
    }
    for (Floating floating : ITEMS) moveItem(floating, age);
  }

  private static void sound(ClientLevel level, Cue cue) {
    Vec3 pos = CutsceneClient.show.stage().at(cue.pos());
    BuiltInRegistries.SOUND_EVENT.getOptional(
      ResourceLocation.parse(cue.id())
    ).ifPresent(sound ->
      level.playLocalSound(
        pos.x,
        pos.y,
        pos.z,
        sound,
        SoundSource.HOSTILE,
        cue.size(),
        cue.pitch(),
        false
      )
    );
  }

  /** They fly towards "to", and into all directions with "speed". */
  private static void particles(ClientLevel level, Cue cue) {
    ParticleOptions type = particle(cue.id());
    RandomSource random = level.random;
    Vec3 way = CutsceneClient.show.stage().turn(cue.to());
    // Half a particle means one every second time.
    int count = (int) (cue.count() + random.nextDouble());
    for (int i = 0; i < count; i++) {
      Vec3 pos = CutsceneClient.show
        .stage()
        .at(
          cue
            .pos()
            .add(
              cue.spread().x * (random.nextDouble() * 2 - 1),
              cue.spread().y * (random.nextDouble() * 2 - 1),
              cue.spread().z * (random.nextDouble() * 2 - 1)
            )
        );
      level.addParticle(
        type,
        true,
        pos.x,
        pos.y,
        pos.z,
        way.x + random.nextGaussian() * cue.speed(),
        way.y + random.nextGaussian() * cue.speed(),
        way.z + random.nextGaussian() * cue.speed()
      );
    }
  }

  /** A particle of this mod, one of Minecraft's, or pieces of a block. */
  private static ParticleOptions particle(String id) {
    if (id.startsWith("block/")) {
      return new BlockParticleOption(
        ParticleTypes.BLOCK,
        BuiltInRegistries.BLOCK.get(
          ResourceLocation.parse(id.substring(6))
        ).defaultBlockState()
      );
    }
    if (ModParticles.ALL.containsKey(id)) return ModParticles.get(id);
    return BuiltInRegistries.PARTICLE_TYPE.get(
        ResourceLocation.parse(id)
      ) instanceof
      ParticleOptions options
      ? options
      : ParticleTypes.POOF;
  }

  // "shockwave" has the color of the boss, "shockwave.sun" the one of the sun.
  private static void spell(ClientLevel level, Cue cue) {
    RealmMob boss = CutsceneClient.boss();
    String[] name = cue.id().toUpperCase(Locale.ROOT).split("\\.");
    Realm realm = boss == null ? null : boss.kind().realm;
    SpellEntity prop = SpellEntity.prop(
      level,
      Spell.valueOf(name[0]),
      name.length > 1 ? Realm.valueOf(name[1]) : realm,
      CutsceneClient.show.stage().at(cue.pos()),
      CutsceneClient.show.stage().yaw() + (float) cue.to().y,
      cue.size(),
      (int) Math.round((cue.until() - cue.at()) * 20)
    );
    PROPS.add(prop);
    level.addEntity(prop);
  }

  /** It turns "speed" times a second and shines by itself. */
  private static void item(ClientLevel level, Cue cue) {
    var item = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
    CompoundTag tag = new CompoundTag();
    tag.put(
      "item",
      new ItemStack(
        BuiltInRegistries.ITEM.get(ResourceLocation.parse(cue.id()))
      ).save(level.registryAccess())
    );
    Transformation.EXTENDED_CODEC.encodeStart(
      NbtOps.INSTANCE,
      new Transformation(null, null, new Vector3f(cue.size()), null)
    ).ifSuccess(size -> tag.put("transformation", size));
    Brightness.CODEC.encodeStart(
      NbtOps.INSTANCE,
      Brightness.FULL_BRIGHT
    ).ifSuccess(bright -> tag.put("brightness", bright));
    item.load(tag);
    item.setId(SpellEntity.nextPropId());
    item.setPos(CutsceneClient.show.stage().at(cue.pos()));
    item.setOldPosAndRot();
    PROPS.add(item);
    ITEMS.add(new Floating(item, cue));
    level.addEntity(item);
  }

  private static void moveItem(Floating floating, int age) {
    Cue cue = floating.cue();
    double shown = age / 20.0 - cue.at();
    double done = Mth.smoothstep(
      Mth.clamp(shown / Math.max(0.05, cue.until() - cue.at()), 0, 1)
    );
    floating
      .item()
      .setPos(CutsceneClient.show.stage().at(cue.pos().lerp(cue.to(), done)));
    floating.item().setYRot((float) (shown * cue.speed() * 360));
  }

  private static void player(ClientLevel level, Cue cue) {
    for (int id : CutsceneClient.show.cast()) {
      if (level.getEntity(id) instanceof AbstractClientPlayer player) {
        PlayerAnimations.play(
          player,
          cue.id(),
          (int) Math.round((cue.until() - cue.at()) * 20),
          false
        );
      }
    }
  }

  /** How far the camera is turned by all shakes: yaw, pitch and roll. */
  static Vec3 shake(double time) {
    double strength = 0;
    for (Cue cue : CutsceneClient.show.film().cues()) {
      if (!cue.action().equals("shake")) continue;
      if (time < cue.at() || time > cue.until()) continue;
      strength +=
        cue.size() * (1 - (time - cue.at()) / (cue.until() - cue.at()));
    }
    strength *= ClientSettings.CAMERA_SHAKE.get();
    return new Vec3(
      strength * (Math.sin(time * 61) + Math.sin(time * 97 + 1)),
      strength * (Math.sin(time * 71 + 2) + Math.sin(time * 113 + 3)),
      strength * 0.6 * Math.sin(time * 53 + 4)
    );
  }

  private CutsceneCues() {}
}
