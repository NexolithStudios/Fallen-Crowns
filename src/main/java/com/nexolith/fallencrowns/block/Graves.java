package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.block.entity.GraveBlockEntity;
import com.nexolith.fallencrowns.world.crownfall.Crownfall;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** You keep what you wear and hold. Everything else waits in a grave. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Graves {

  private static final int VOID_SEARCH = 32;

  // Only filled between the start and the end of a death.
  private static final Map<UUID, Map<EquipmentSlot, ItemStack>> KEPT =
    new HashMap<>();
  private static final Map<UUID, Integer> EXPERIENCE = new HashMap<>();

  private static boolean isOff(Player player) {
    return player
      .level()
      .getGameRules()
      .getBoolean(GameRules.RULE_KEEPINVENTORY);
  }

  // Take the worn gear away before the game drops it.
  @SubscribeEvent(priority = EventPriority.LOWEST)
  static void onDeath(LivingDeathEvent event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    if (isOff(player)) return;

    Map<EquipmentSlot, ItemStack> kept = new HashMap<>();
    for (EquipmentSlot slot : EquipmentSlot.values()) {
      if (slot == EquipmentSlot.BODY) continue;
      ItemStack stack = player.getItemBySlot(slot);
      if (stack.isEmpty() || vanishes(stack)) continue;
      kept.put(slot, stack.copy());
      player.setItemSlot(slot, ItemStack.EMPTY);
    }
    KEPT.put(player.getUUID(), kept);
  }

  private static boolean vanishes(ItemStack stack) {
    return EnchantmentHelper.has(
      stack,
      EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP
    );
  }

  @SubscribeEvent
  static void onExperience(LivingExperienceDropEvent event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;
    if (isOff(player)) return;
    EXPERIENCE.put(player.getUUID(), event.getDroppedExperience());
    event.setCanceled(true);
  }

  @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
  static void onDrops(LivingDropsEvent event) {
    if (!(event.getEntity() instanceof ServerPlayer player)) return;

    // The body holds on to it, so it's safe even if the player leaves now.
    Map<EquipmentSlot, ItemStack> kept = KEPT.remove(player.getUUID());
    if (kept != null) kept.forEach(player::setItemSlot);
    Integer experience = EXPERIENCE.remove(player.getUUID());
    if (isOff(player)) return;

    int points = experience == null ? 0 : experience;
    if (!event.isCanceled() && bury(player, event.getDrops(), points)) {
      event.setCanceled(true);
    } else if (points > 0) {
      ExperienceOrb.award(player.serverLevel(), player.position(), points);
    }
  }

  /** False if there is nothing to bury or no room for a grave. */
  private static boolean bury(
    ServerPlayer player,
    Collection<ItemEntity> drops,
    int experience
  ) {
    if (drops.isEmpty() && experience == 0) return false;
    ServerLevel level = player.serverLevel();
    for (BlockPos at : BlockPos.withinManhattan(ground(player), 4, 8, 4)) {
      if (!level.getBlockState(at).canBeReplaced()) continue;
      level.setBlock(at, ModBlocks.SOUL_GRAVE.get().defaultBlockState(), 3);
      if (
        !(level.getBlockEntity(at) instanceof GraveBlockEntity grave)
      ) continue;
      grave.fill(
        player,
        drops.stream().map(ItemEntity::getItem).toList(),
        experience
      );
      player.sendSystemMessage(
        Component.translatable(
          "message.fallencrowns.grave",
          at.getX(),
          at.getY(),
          at.getZ()
        )
      );
      return true;
    }
    return false;
  }

  /** Where they died. In the void, the closest land. */
  private static BlockPos ground(ServerPlayer player) {
    ServerLevel level = player.serverLevel();
    if (Crownfall.isHere(level)) return Crownfall.GRAVES;
    BlockPos death = player.blockPosition();
    if (death.getY() <= level.getMinBuildHeight()) {
      for (BlockPos at : BlockPos.spiralAround(
        death,
        VOID_SEARCH,
        Direction.EAST,
        Direction.SOUTH
      )) {
        int y = level.getHeight(
          Heightmap.Types.MOTION_BLOCKING,
          at.getX(),
          at.getZ()
        );
        if (y > level.getMinBuildHeight()) return at.atY(y);
      }
    }
    return death.atY(
      Math.clamp(
        death.getY(),
        level.getMinBuildHeight() + 1,
        level.getMaxBuildHeight() - 2
      )
    );
  }

  @SubscribeEvent
  static void onRespawn(PlayerEvent.Clone event) {
    Player player = event.getEntity();
    Player old = event.getOriginal();
    if (!event.isWasDeath() || isOff(player)) return;
    for (EquipmentSlot slot : EquipmentSlot.values()) {
      if (slot == EquipmentSlot.BODY) continue;
      ItemStack stack = old.getItemBySlot(slot);
      if (stack.isEmpty()) continue;
      if (slot == EquipmentSlot.MAINHAND) {
        player.getInventory().setItem(old.getInventory().selected, stack);
      } else {
        player.setItemSlot(slot, stack);
      }
    }
  }

  private Graves() {}
}
