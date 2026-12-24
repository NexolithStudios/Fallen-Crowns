package com.nexolith.fallencrowns.block;

import com.nexolith.fallencrowns.block.entity.DragonEggBlockEntity;
import com.nexolith.fallencrowns.block.entity.ModBlockEntities;
import com.nexolith.fallencrowns.mount.Dragon;
import com.nexolith.fallencrowns.mount.DragonBreed;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Hatches once somebody has put it where it feels at home. */
public class DragonEggBlock
  extends RealmBlock
  implements SimpleWaterloggedBlock
{

  public static final IntegerProperty CRACKS = IntegerProperty.create(
    "cracks",
    0,
    2
  );
  private static final BooleanProperty WET = BlockStateProperties.WATERLOGGED;
  private static final double HEARD_BY_ITS_MOTHER = 32;

  public final DragonBreed breed;

  public DragonEggBlock(DragonBreed breed, Properties properties) {
    super(properties, Block.box(3, 0, 3, 13, 14, 13), false);
    this.breed = breed;
    registerDefaultState(
      defaultBlockState().setValue(CRACKS, 0).setValue(WET, false)
    );
  }

  /** Brighter with every crack. Only the void dragon wants to lie in the dark. */
  static int glow(DragonBreed breed, BlockState state) {
    return breed == DragonBreed.VOID ? 0 : 3 + 4 * state.getValue(CRACKS);
  }

  @Override
  protected void createBlockStateDefinition(
    StateDefinition.Builder<Block, BlockState> builder
  ) {
    super.createBlockStateDefinition(builder);
    builder.add(CRACKS, WET);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    boolean wet =
      context.getLevel().getFluidState(context.getClickedPos()).getType() ==
      Fluids.WATER;
    return super.getStateForPlacement(context).setValue(WET, wet);
  }

  @Override
  protected FluidState getFluidState(BlockState state) {
    return state.getValue(WET)
      ? Fluids.WATER.getSource(false)
      : super.getFluidState(state);
  }

  @Override
  protected BlockState updateShape(
    BlockState state,
    Direction side,
    BlockState neighbor,
    LevelAccessor level,
    BlockPos pos,
    BlockPos neighborPos
  ) {
    if (state.getValue(WET)) {
      level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
    }
    return super.updateShape(state, side, neighbor, level, pos, neighborPos);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new DragonEggBlockEntity(pos, state);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
    Level level,
    BlockState state,
    BlockEntityType<T> type
  ) {
    return level.isClientSide
      ? null
      : createTickerHelper(
          type,
          ModBlockEntities.DRAGON_EGG.get(),
          DragonEggBlockEntity::tick
        );
  }

  // The eggs in a wild nest wait. Yours starts to grow.
  @Override
  public void setPlacedBy(
    Level level,
    BlockPos pos,
    BlockState state,
    @Nullable LivingEntity placer,
    ItemStack stack
  ) {
    super.setPlacedBy(level, pos, state, placer, stack);
    if (
      placer instanceof Player player &&
      level.getBlockEntity(pos) instanceof DragonEggBlockEntity egg
    ) egg.setOwner(player);
  }

  @Override
  protected InteractionResult useWithoutItem(
    BlockState state,
    Level level,
    BlockPos pos,
    Player player,
    BlockHitResult hit
  ) {
    if (level.isClientSide) return InteractionResult.SUCCESS;
    if (level.getBlockEntity(pos) instanceof DragonEggBlockEntity egg) {
      player.displayClientMessage(
        !egg.isOwned()
          ? Component.translatable("message.fallencrowns.egg.wild")
          : breed.likes(level, pos)
            ? Component.translatable(
                "message.fallencrowns.egg.grows",
                egg.percent()
              )
            : Component.translatable("message.fallencrowns.egg.waits", wish()),
        true
      );
    }
    return InteractionResult.CONSUME;
  }

  private Component wish() {
    return Component.translatable("dragon.fallencrowns." + breed.id + ".wish");
  }

  // Its mother notices.
  @Override
  public BlockState playerWillDestroy(
    Level level,
    BlockPos pos,
    BlockState state,
    Player player
  ) {
    if (!level.isClientSide) alarm(level, pos, player);
    return super.playerWillDestroy(level, pos, state, player);
  }

  @Override
  protected void attack(
    BlockState state,
    Level level,
    BlockPos pos,
    Player player
  ) {
    if (!level.isClientSide) alarm(level, pos, player);
  }

  private static void alarm(Level level, BlockPos pos, Player thief) {
    for (Dragon dragon : level.getEntitiesOfClass(
      Dragon.class,
      new AABB(pos).inflate(HEARD_BY_ITS_MOTHER)
    ))
      dragon.onEggTouched(thief);
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    Item.TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    lines.add(wish().copy().withStyle(ChatFormatting.GRAY));
  }
}
