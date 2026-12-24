package com.nexolith.fallencrowns.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Plays its frames once while it drifts. Magic ones glow in the dark. */
public class RealmParticle extends TextureSheetParticle {

  private final SpriteSet sprites;
  private final boolean glows;

  private RealmParticle(
    ClientLevel level,
    double x,
    double y,
    double z,
    double dx,
    double dy,
    double dz,
    SpriteSet sprites,
    Look look
  ) {
    super(level, x, y, z);
    this.sprites = sprites;
    glows = look.glows;
    xd = dx + (random.nextDouble() - 0.5) * look.drift;
    yd = dy + (random.nextDouble() - 0.3) * look.drift;
    zd = dz + (random.nextDouble() - 0.5) * look.drift;
    gravity = look.gravity;
    friction = 0.92F;
    quadSize = look.size * (0.8F + random.nextFloat() * 0.4F);
    hasPhysics = look.gravity > 0;
    lifetime = (int) (look.ticks * (0.8F + random.nextFloat() * 0.4F));
    setSpriteFromAge(sprites);
  }

  @Override
  public void tick() {
    super.tick();
    setSpriteFromAge(sprites);
  }

  // Right in front of your eyes it would cover half the screen.
  @Override
  public void render(VertexConsumer buffer, Camera camera, float partialTick) {
    if (camera.getPosition().distanceToSqr(x, y, z) < 0.64) return;
    super.render(buffer, camera, partialTick);
  }

  @Override
  protected int getLightColor(float partialTick) {
    return glows ? 0xF000F0 : super.getLightColor(partialTick);
  }

  @Override
  public ParticleRenderType getRenderType() {
    return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
  }

  private enum Look {
    SPARK(0.12F, 14, 0.06, 0.35F, true),
    WISP(0.22F, 22, 0.03, -0.03F, true),
    SLASH(0.9F, 7, 0, 0, true),
    IMPACT(0.7F, 8, 0, 0, true),
    RUNE(0.2F, 26, 0.02, -0.05F, true),
    BREATH(0.62F, 15, 0.02, -0.01F, true),
    DUST(0.3F, 18, 0.05, 0.02F, false),
    LEAF(0.13F, 50, 0.04, 0.06F, false),
    FLAKE(0.1F, 55, 0.03, 0.05F, true),
    DROP(0.1F, 18, 0.05, 0.8F, false);

    private final float size;
    private final int ticks;
    private final double drift;
    private final float gravity;
    private final boolean glows;

    Look(float size, int ticks, double drift, float gravity, boolean glows) {
      this.size = size;
      this.ticks = ticks;
      this.drift = drift;
      this.gravity = gravity;
      this.glows = glows;
    }

    static Look of(String name) {
      return switch (name) {
        case "blood_drop" -> DROP;
        case "briar_leaf", "golden_leaf", "rose_petal", "storm_feather" -> LEAF;
        case "snow_crystal" -> FLAKE;
        case "dodge_puff", "slam_dust", "sand_grain" -> DUST;
        case "ember_ash", "healing_mote", "void_mote", "tide_bubble" -> WISP;
        case "stagger_star" -> SPARK;
        default -> valueOf(
          name.substring(name.indexOf('_') + 1).toUpperCase(Locale.ROOT)
        );
      };
    }
  }

  public static ParticleProvider<SimpleParticleType> provider(
    String name,
    SpriteSet sprites
  ) {
    Look look = Look.of(name);
    return (type, level, x, y, z, dx, dy, dz) ->
      new RealmParticle(level, x, y, z, dx, dy, dz, sprites, look);
  }
}
