package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.block.CampfireBlock;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.story.Tales;
import com.nexolith.fallencrowns.survival.Drink;
import com.nexolith.fallencrowns.survival.Survival;
import com.nexolith.fallencrowns.survival.Wells;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Five good gulps. Fill it anywhere, and boil it over a campfire. */
public class WaterskinItem extends Item {

  public static final int SIPS = 5;

  private static final int WATER = 6; // three drops
  private static final float COOLS = -1;
  private static final int CLEAN_COLOR = 0x4FA8F0;
  private static final int RAW_COLOR = 0x7FA05A;

  public WaterskinItem(Properties properties) {
    super(properties);
  }

  public static int sips(ItemStack stack) {
    return stack.getOrDefault(ModComponents.SIPS, 0);
  }

  public static boolean isRaw(ItemStack stack) {
    return sips(stack) > 0 && stack.getOrDefault(ModComponents.RAW, false);
  }

  // ---- filling ----

  private static void fill(
    ServerPlayer player,
    ItemStack stack,
    boolean clean
  ) {
    stack.set(ModComponents.SIPS, SIPS);
    stack.set(ModComponents.RAW, !clean);
    play(player, ModSounds.FILL.get(), 1);
    player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
    Level level,
    Player player,
    InteractionHand hand
  ) {
    ItemStack stack = player.getItemInHand(hand);
    BlockPos water = Wells.inFrontOf(player);
    boolean full = sips(stack) == SIPS;
    if (water != null && !full && level.mayInteract(player, water)) {
      if (player instanceof ServerPlayer server) {
        fill(server, stack, Wells.isClean(server.serverLevel(), water));
      }
      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    if (sips(stack) == 0) return InteractionResultHolder.pass(stack);
    return ItemUtils.startUsingInstantly(level, player, hand);
  }

  /**
   * A cauldron holds rain, and rain is clean. A fire boils the rest. Comes
   * before the menu of our own campfire.
   */
  @Override
  public InteractionResult onItemUseFirst(
    ItemStack stack,
    UseOnContext context
  ) {
    Level level = context.getLevel();
    BlockPos at = context.getClickedPos();
    BlockState state = level.getBlockState(at);
    boolean fills = state.is(Blocks.WATER_CAULDRON) && sips(stack) < SIPS;
    boolean boils = isFire(state) && isRaw(stack);
    if (!fills && !boils) return InteractionResult.PASS;
    if (context.getPlayer() instanceof ServerPlayer player) {
      if (boils) boil(player, stack, at);
      else {
        fill(player, stack, true);
        LayeredCauldronBlock.lowerFillLevel(state, level, at);
      }
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  private static boolean isFire(BlockState state) {
    return (
      (state.is(BlockTags.CAMPFIRES) ||
        state.getBlock() instanceof CampfireBlock) &&
      state.getValue(BlockStateProperties.LIT)
    );
  }

  private static void boil(
    ServerPlayer player,
    ItemStack stack,
    BlockPos fire
  ) {
    stack.set(ModComponents.RAW, false);
    play(player, ModSounds.BOIL.get(), 1);
    ServerLevel level = player.serverLevel();
    level.sendParticles(
      ParticleTypes.CLOUD,
      fire.getX() + 0.5,
      fire.getY() + 0.9,
      fire.getZ() + 0.5,
      12,
      0.2,
      0.2,
      0.2,
      0.02
    );
    Tales.deed(player, "boil");
  }

  private static void play(ServerPlayer player, SoundEvent sound, float loud) {
    player
      .level()
      .playSound(
        null,
        player.blockPosition(),
        sound,
        SoundSource.PLAYERS,
        loud,
        1
      );
  }

  // ---- drinking ----

  @Override
  public int getUseDuration(ItemStack stack, LivingEntity entity) {
    return 28;
  }

  @Override
  public UseAnim getUseAnimation(ItemStack stack) {
    return UseAnim.DRINK;
  }

  @Override
  public SoundEvent getDrinkingSound() {
    return ModSounds.SIP.get();
  }

  @Override
  public ItemStack finishUsingItem(
    ItemStack stack,
    Level level,
    LivingEntity user
  ) {
    if (user instanceof ServerPlayer player) {
      Survival.drink(player, Drink.water(WATER, COOLS, isRaw(stack)));
      player.awardStat(Stats.ITEM_USED.get(this));
      if (!player.isCreative()) {
        stack.set(ModComponents.SIPS, sips(stack) - 1);
      }
    }
    return stack;
  }

  // ---- how it looks ----

  @Override
  public boolean isBarVisible(ItemStack stack) {
    return sips(stack) > 0;
  }

  @Override
  public int getBarWidth(ItemStack stack) {
    return Math.round((13F * sips(stack)) / SIPS);
  }

  @Override
  public int getBarColor(ItemStack stack) {
    return isRaw(stack) ? RAW_COLOR : CLEAN_COLOR;
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    int sips = sips(stack);
    lines.add(
      Component.translatable(
        getDescriptionId() + (sips == 0 ? ".empty" : ".sips"),
        sips,
        SIPS
      ).withStyle(ChatFormatting.GRAY)
    );
    if (sips == 0) return;
    lines.add(
      isRaw(stack)
        ? Component.translatable(getDescriptionId() + ".raw").withColor(
            RAW_COLOR
          )
        : Component.translatable(getDescriptionId() + ".clean").withColor(
            CLEAN_COLOR
          )
    );
  }
}
