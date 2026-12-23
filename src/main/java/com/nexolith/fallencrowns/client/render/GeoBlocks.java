package com.nexolith.fallencrowns.client.render;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.block.RealmChestBlock;
import com.nexolith.fallencrowns.block.entity.AltarBlockEntity;
import com.nexolith.fallencrowns.block.entity.BossGateBlockEntity;
import com.nexolith.fallencrowns.block.entity.RealmChestBlockEntity;
import com.nexolith.fallencrowns.block.entity.SpikeTrapBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

/** The four animated blocks. */
public final class GeoBlocks {

  private static class Base<
    T extends BlockEntity & GeoAnimatable
  > extends GeoBlockRenderer<T> {

    Base(GeoModel<T> model) {
      super(model);
      addRenderLayer(new GlowLayer<>(this));
    }
  }

  public static GeoBlockRenderer<AltarBlockEntity> altar() {
    return new Base<>(
      new DefaultedBlockGeoModel<>(FallenCrowns.id("awakening_altar"))
    );
  }

  public static GeoBlockRenderer<SpikeTrapBlockEntity> spikes() {
    return new Base<>(
      new DefaultedBlockGeoModel<>(FallenCrowns.id("spike_trap"))
    );
  }

  public static GeoBlockRenderer<BossGateBlockEntity> gate() {
    return new Base<>(
      new DefaultedBlockGeoModel<>(FallenCrowns.id("boss_gate"))
    ) {
      // Much bigger than its own block, so it has to stay visible for longer.
      @Override
      public AABB getRenderBoundingBox(BossGateBlockEntity gate) {
        BlockPos pos = gate.getBlockPos();
        return new AABB(pos).inflate(2, 0, 2).expandTowards(0, 5, 0);
      }
    };
  }

  public static GeoBlockRenderer<RealmChestBlockEntity> chest() {
    return new Base<>(
      new DefaultedBlockGeoModel<>(FallenCrowns.id("realm_chest")) {
        @Override
        public ResourceLocation getTextureResource(
          RealmChestBlockEntity chest
        ) {
          RealmChestBlock block = (RealmChestBlock) chest
            .getBlockState()
            .getBlock();
          return FallenCrowns.id(
            "textures/block/realm_chest_" + block.realm.id + ".png"
          );
        }
      }
    );
  }

  private GeoBlocks() {}
}
