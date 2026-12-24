package com.nexolith.fallencrowns.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A black sun over the throne and one star for every realm, each of them over
 * its own spire. The picture has the six sides of a box around you.
 */
public class CrownfallSky extends DimensionSpecialEffects {

  private static final ResourceLocation SKY = FallenCrowns.id(
    "textures/environment/crownfall_sky.png"
  );
  private static final float DISTANCE = 100;

  // Three in the first row of the picture, three in the second.
  private static final Direction[] SIDES = {
    Direction.NORTH,
    Direction.EAST,
    Direction.SOUTH,
    Direction.WEST,
    Direction.UP,
    Direction.DOWN,
  };

  public CrownfallSky() {
    super(Float.NaN, false, SkyType.NONE, true, false);
  }

  @Override
  public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
    return color;
  }

  @Override
  public boolean isFoggyAt(int x, int y) {
    return false;
  }

  @Override
  public boolean renderSky(
    ClientLevel level,
    int ticks,
    float partialTick,
    Matrix4f view,
    Camera camera,
    Matrix4f projection,
    boolean isFoggy,
    Runnable setupFog
  ) {
    RenderSystem.disableBlend();
    RenderSystem.disableCull();
    RenderSystem.depthMask(false);
    RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
    RenderSystem.setShaderTexture(0, SKY);
    BufferBuilder buffer = Tesselator.getInstance().begin(
      VertexFormat.Mode.QUADS,
      DefaultVertexFormat.POSITION_TEX_COLOR
    );
    for (int i = 0; i < SIDES.length; i++) {
      side(buffer, view, SIDES[i], (i % 3) / 3F, i / 3 / 2F);
    }
    BufferUploader.drawWithShader(buffer.buildOrThrow());
    RenderSystem.depthMask(true);
    RenderSystem.enableCull();
    return true;
  }

  private static void side(
    BufferBuilder buffer,
    Matrix4f view,
    Direction side,
    float u,
    float v
  ) {
    Vector3f out = side.step();
    Vector3f up = switch (side) {
      case UP -> new Vector3f(0, 0, 1);
      case DOWN -> new Vector3f(0, 0, -1);
      default -> new Vector3f(0, 1, 0);
    };
    Vector3f right = out.cross(up, new Vector3f());
    corner(buffer, view, out, right, up, -1, 1, u, v);
    corner(buffer, view, out, right, up, -1, -1, u, v + 0.5F);
    corner(buffer, view, out, right, up, 1, -1, u + 1 / 3F, v + 0.5F);
    corner(buffer, view, out, right, up, 1, 1, u + 1 / 3F, v);
  }

  private static void corner(
    BufferBuilder buffer,
    Matrix4f view,
    Vector3f out,
    Vector3f right,
    Vector3f up,
    float x,
    float y,
    float u,
    float v
  ) {
    Vector3f at = new Vector3f(out)
      .add(new Vector3f(right).mul(x))
      .add(new Vector3f(up).mul(y))
      .mul(DISTANCE);
    buffer.addVertex(view, at.x, at.y, at.z).setUv(u, v).setColor(-1);
  }
}
