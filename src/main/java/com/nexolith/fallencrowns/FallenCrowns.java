package com.nexolith.fallencrowns;

import com.nexolith.fallencrowns.block.LandBlocks;
import com.nexolith.fallencrowns.block.ModBlocks;
import com.nexolith.fallencrowns.block.entity.ModBlockEntities;
import com.nexolith.fallencrowns.combat.Dodge;
import com.nexolith.fallencrowns.combat.Stagger;
import com.nexolith.fallencrowns.combat.Stamina;
import com.nexolith.fallencrowns.combat.Swing;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.entity.ModEntities;
import com.nexolith.fallencrowns.item.ArmorSets;
import com.nexolith.fallencrowns.item.ModComponents;
import com.nexolith.fallencrowns.item.ModCreativeTabs;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.loot.LootQuality;
import com.nexolith.fallencrowns.menu.ModMenus;
import com.nexolith.fallencrowns.mount.ModMounts;
import com.nexolith.fallencrowns.net.ModNetwork;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.quest.Quests;
import com.nexolith.fallencrowns.recipe.ModRecipes;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.story.Tale;
import com.nexolith.fallencrowns.story.Tales;
import com.nexolith.fallencrowns.survival.Survival;
import com.nexolith.fallencrowns.survival.SurvivalData;
import com.nexolith.fallencrowns.survival.SurvivalSettings;
import com.nexolith.fallencrowns.travel.Waystones;
import com.nexolith.fallencrowns.trinket.Trinkets;
import com.nexolith.fallencrowns.world.ModStructures;
import com.nexolith.fallencrowns.world.crownfall.Crownfall;
import com.nexolith.fallencrowns.world.land.LandFeatures;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

@Mod(FallenCrowns.MOD_ID)
public class FallenCrowns {

  public static final String MOD_ID = "fallencrowns";

  public FallenCrowns(IEventBus modBus, ModContainer mod) {
    mod.registerConfig(ModConfig.Type.SERVER, SurvivalSettings.SPEC);
    LandBlocks.init();
    ModMounts.init();
    ModItems.ITEMS.register(modBus);
    ModBlocks.BLOCKS.register(modBus);
    ModBlockEntities.BLOCK_ENTITIES.register(modBus);
    ModEntities.ENTITIES.register(modBus);
    ModCreativeTabs.TABS.register(modBus);
    ModComponents.COMPONENTS.register(modBus);
    ModMenus.MENUS.register(modBus);
    ModRecipes.TYPES.register(modBus);
    ModRecipes.SERIALIZERS.register(modBus);
    ModParticles.PARTICLES.register(modBus);
    ModSounds.SOUNDS.register(modBus);
    ModEffects.EFFECTS.register(modBus);
    ModStructures.TYPES.register(modBus);
    ModStructures.PLACEMENTS.register(modBus);
    LandFeatures.register(modBus);
    ArmorSets.MATERIALS.register(modBus);

    Stagger.EFFECTS.register(modBus);
    Stagger.ATTACHMENTS.register(modBus);
    Stamina.ATTACHMENTS.register(modBus);
    Dodge.ATTACHMENTS.register(modBus);
    Swing.ATTACHMENTS.register(modBus);
    Powers.ATTACHMENTS.register(modBus);
    Quests.ATTACHMENTS.register(modBus);
    Heroes.ATTACHMENTS.register(modBus);
    Tales.ATTACHMENTS.register(modBus);
    Trinkets.ATTACHMENTS.register(modBus);
    Waystones.ATTACHMENTS.register(modBus);
    Crownfall.ATTACHMENTS.register(modBus);
    Survival.ATTACHMENTS.register(modBus);
    LootQuality.MODIFIERS.register(modBus);

    modBus.addListener(LandBlocks::setup);
    modBus.addListener(ModNetwork::register);
    modBus.addListener(SurvivalData::register);
    modBus.addListener((DataPackRegistryEvent.NewRegistry event) ->
      event.dataPackRegistry(Tale.REGISTRY, Tale.CODEC, Tale.CODEC)
    );
    modBus.addListener(ModEntities::registerAttributes);
    modBus.addListener(ModEntities::registerSpawns);
    modBus.addListener(ModMounts::registerAttributes);
    modBus.addListener(ModMounts::registerSpawns);
  }

  public static ResourceLocation id(String path) {
    return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
  }
}
