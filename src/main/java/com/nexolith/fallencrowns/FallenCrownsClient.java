package com.nexolith.fallencrowns;

import com.nexolith.fallencrowns.block.entity.ModBlockEntities;
import com.nexolith.fallencrowns.client.ChargeHud;
import com.nexolith.fallencrowns.client.ClientSettings;
import com.nexolith.fallencrowns.client.CrownfallSky;
import com.nexolith.fallencrowns.client.FindClient;
import com.nexolith.fallencrowns.client.HeroHud;
import com.nexolith.fallencrowns.client.Keys;
import com.nexolith.fallencrowns.client.MagicHud;
import com.nexolith.fallencrowns.client.MountHud;
import com.nexolith.fallencrowns.client.PlayerAnimations;
import com.nexolith.fallencrowns.client.RealmParticle;
import com.nexolith.fallencrowns.client.StaminaHud;
import com.nexolith.fallencrowns.client.SurvivalHud;
import com.nexolith.fallencrowns.client.TargetHud;
import com.nexolith.fallencrowns.client.TrackerHud;
import com.nexolith.fallencrowns.client.render.CloakLayer;
import com.nexolith.fallencrowns.client.render.CrownGateRenderer;
import com.nexolith.fallencrowns.client.render.GeoBlocks;
import com.nexolith.fallencrowns.client.render.MobRenderer;
import com.nexolith.fallencrowns.client.render.MountRenderer;
import com.nexolith.fallencrowns.client.render.PedestalRenderer;
import com.nexolith.fallencrowns.client.render.RealmArrowRenderer;
import com.nexolith.fallencrowns.client.render.SpellRenderer;
import com.nexolith.fallencrowns.client.render.SpiritWolfRenderer;
import com.nexolith.fallencrowns.client.render.TownGuardRenderer;
import com.nexolith.fallencrowns.client.render.TownsfolkRenderer;
import com.nexolith.fallencrowns.client.screen.AltarScreen;
import com.nexolith.fallencrowns.client.screen.HeroScreen;
import com.nexolith.fallencrowns.client.screen.RealmChestScreen;
import com.nexolith.fallencrowns.client.screen.StationScreen;
import com.nexolith.fallencrowns.entity.MobKinds;
import com.nexolith.fallencrowns.entity.ModEntities;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.item.RealmBowItem;
import com.nexolith.fallencrowns.item.RealmShieldItem;
import com.nexolith.fallencrowns.item.WaterskinItem;
import com.nexolith.fallencrowns.item.WeaponItem;
import com.nexolith.fallencrowns.menu.ModMenus;
import com.nexolith.fallencrowns.mount.ModMounts;
import com.nexolith.fallencrowns.mount.MountKind;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.world.crownfall.Crownfall;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@Mod(value = FallenCrowns.MOD_ID, dist = Dist.CLIENT)
public class FallenCrownsClient {

  public FallenCrownsClient(IEventBus modBus, ModContainer mod) {
    mod.registerConfig(ModConfig.Type.CLIENT, ClientSettings.SPEC);
    mod.registerExtensionPoint(
      IConfigScreenFactory.class,
      ConfigurationScreen::new
    );
    modBus.addListener(FallenCrownsClient::setup);
    modBus.addListener(FallenCrownsClient::registerLayers);
    modBus.addListener(FallenCrownsClient::registerRenderers);
    modBus.addListener(FallenCrownsClient::registerScreens);
    modBus.addListener(FallenCrownsClient::registerParticles);
    modBus.addListener(Keys::register);
    modBus.addListener(FindClient::registerDecorations);
    modBus.addListener(FallenCrownsClient::registerModels);
    modBus.addListener(FallenCrownsClient::addLayers);
    modBus.addListener(FallenCrownsClient::registerSkies);
  }

  private static void setup(FMLClientSetupEvent event) {
    event.enqueueWork(() -> {
      PlayerAnimations.register();
      ModItems.ITEMS.getEntries().forEach(item ->
        registerProperties(item.get())
      );
    });
  }

  // These names are what the item models ask for.
  private static void registerProperties(Item item) {
    if (
      item instanceof WeaponItem ||
      item instanceof RealmBowItem ||
      item instanceof RealmShieldItem
    ) {
      ItemProperties.register(
        item,
        FallenCrowns.id("awakened"),
        (stack, level, holder, seed) -> WeaponItem.isAwakened(stack) ? 1 : 0
      );
    }
    if (item instanceof WaterskinItem) {
      ItemProperties.register(
        item,
        FallenCrowns.id("filled"),
        (stack, level, holder, seed) -> WaterskinItem.sips(stack) > 0 ? 1 : 0
      );
    }
    if (item instanceof RealmBowItem) {
      ItemProperties.register(
        item,
        ResourceLocation.withDefaultNamespace("pulling"),
        (stack, level, holder, seed) ->
          holder != null && holder.isUsingItem() && holder.getUseItem() == stack
            ? 1
            : 0
      );
      ItemProperties.register(
        item,
        ResourceLocation.withDefaultNamespace("pull"),
        (stack, level, holder, seed) ->
          holder == null || holder.getUseItem() != stack
            ? 0
            : (stack.getUseDuration(holder) -
                holder.getUseItemRemainingTicks()) /
              20F
      );
    }
    if (item instanceof RealmShieldItem) {
      ItemProperties.register(
        item,
        ResourceLocation.withDefaultNamespace("blocking"),
        (stack, level, holder, seed) ->
          holder != null && holder.isUsingItem() && holder.getUseItem() == stack
            ? 1
            : 0
      );
    }
  }

  private static void registerLayers(RegisterGuiLayersEvent event) {
    event.registerAbove(
      VanillaGuiLayers.VEHICLE_HEALTH,
      FallenCrowns.id("stamina"),
      StaminaHud::render
    );
    event.registerAbove(
      VanillaGuiLayers.VEHICLE_HEALTH,
      FallenCrowns.id("water"),
      SurvivalHud::renderWater
    );
    event.registerAbove(
      VanillaGuiLayers.HOTBAR,
      FallenCrowns.id("warmth"),
      SurvivalHud::renderWarmth
    );
    event.registerAbove(
      VanillaGuiLayers.CAMERA_OVERLAYS,
      FallenCrowns.id("heat"),
      SurvivalHud::renderHeat
    );
    event.registerAbove(
      VanillaGuiLayers.CROSSHAIR,
      FallenCrowns.id("charge"),
      ChargeHud::render
    );
    event.registerAbove(
      VanillaGuiLayers.CROSSHAIR,
      FallenCrowns.id("target"),
      TargetHud::render
    );
    event.registerAbove(
      VanillaGuiLayers.HOTBAR,
      FallenCrowns.id("magic"),
      MagicHud::render
    );
    event.registerAbove(
      VanillaGuiLayers.HOTBAR,
      FallenCrowns.id("mount"),
      MountHud::render
    );
    event.registerAbove(
      VanillaGuiLayers.EFFECTS,
      FallenCrowns.id("tracker"),
      TrackerHud::render
    );
    event.registerAbove(
      VanillaGuiLayers.TITLE,
      FallenCrowns.id("hero"),
      HeroHud::render
    );
  }

  private static void registerRenderers(
    EntityRenderersEvent.RegisterRenderers event
  ) {
    MobKinds.all().forEach(kind ->
      event.registerEntityRenderer(ModEntities.mob(kind.id), context ->
        new MobRenderer(context, kind)
      )
    );
    ModEntities.TOWNSFOLK.forEach((role, type) ->
      event.registerEntityRenderer(type.get(), context ->
        new TownsfolkRenderer(context, role)
      )
    );
    event.registerEntityRenderer(
      ModEntities.GUARD.get(),
      TownGuardRenderer::new
    );
    event.registerEntityRenderer(ModMounts.DRAGON.get(), context ->
      new MountRenderer<>(context, MountKind.DRAGON)
    );
    ModMounts.BEASTS.values().forEach(type ->
      event.registerEntityRenderer(type.get(), context ->
        new MountRenderer<>(context, MountKind.of(type.get()))
      )
    );
    event.registerEntityRenderer(ModEntities.SPELL.get(), SpellRenderer::new);
    event.registerEntityRenderer(
      ModEntities.SPIRIT_WOLF.get(),
      SpiritWolfRenderer::new
    );
    event.registerEntityRenderer(
      ModEntities.ARROW.get(),
      RealmArrowRenderer::new
    );
    event.registerEntityRenderer(
      ModEntities.FIRE_BOMB.get(),
      ThrownItemRenderer::new
    );

    event.registerBlockEntityRenderer(ModBlockEntities.ALTAR.get(), context ->
      GeoBlocks.altar()
    );
    event.registerBlockEntityRenderer(ModBlockEntities.CHEST.get(), context ->
      GeoBlocks.chest()
    );
    event.registerBlockEntityRenderer(ModBlockEntities.GATE.get(), context ->
      GeoBlocks.gate()
    );
    event.registerBlockEntityRenderer(
      ModBlockEntities.CROWN_GATE.get(),
      context -> new CrownGateRenderer()
    );
    event.registerBlockEntityRenderer(ModBlockEntities.SPIKES.get(), context ->
      GeoBlocks.spikes()
    );
    event.registerBlockEntityRenderer(
      ModBlockEntities.PEDESTAL.get(),
      PedestalRenderer::new
    );
  }

  private static void registerSkies(
    RegisterDimensionSpecialEffectsEvent event
  ) {
    event.register(Crownfall.LEVEL.location(), new CrownfallSky());
  }

  private static void registerModels(
    EntityRenderersEvent.RegisterLayerDefinitions event
  ) {
    event.registerLayerDefinition(CloakLayer.MODEL, CloakLayer::model);
  }

  private static void addLayers(EntityRenderersEvent.AddLayers event) {
    for (PlayerSkin.Model body : event.getSkins()) {
      if (event.getSkin(body) instanceof PlayerRenderer renderer) {
        renderer.addLayer(new CloakLayer(renderer, event.getEntityModels()));
      }
    }
  }

  private static void registerScreens(RegisterMenuScreensEvent event) {
    event.register(ModMenus.STATION.get(), StationScreen::new);
    event.register(ModMenus.ALTAR.get(), AltarScreen::new);
    event.register(ModMenus.CHEST.get(), RealmChestScreen::new);
    event.register(ModMenus.HERO.get(), HeroScreen::new);
  }

  private static void registerParticles(RegisterParticleProvidersEvent event) {
    ModParticles.ALL.forEach((name, type) ->
      event.registerSpriteSet(type.get(), sprites ->
        RealmParticle.provider(name, sprites)
      )
    );
  }
}
