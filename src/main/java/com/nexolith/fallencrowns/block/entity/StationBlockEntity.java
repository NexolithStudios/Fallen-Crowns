package com.nexolith.fallencrowns.block.entity;

import com.nexolith.fallencrowns.block.CampfireBlock;
import com.nexolith.fallencrowns.menu.StationMenu;
import com.nexolith.fallencrowns.recipe.StationRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** The Royal Forge and the campfire. The forge never needs fuel. */
public class StationBlockEntity extends BlockEntity implements MenuProvider {

  public enum Station {
    FORGE("royal_forge", 3, false, StationRecipe.Kind.FORGING),
    CAMPFIRE("expedition_campfire", 4, true, StationRecipe.Kind.CAMP_COOKING);

    public final String id;
    public final int inputs;
    public final boolean burns;
    public final StationRecipe.Kind recipes;

    Station(String id, int inputs, boolean burns, StationRecipe.Kind recipes) {
      this.id = id;
      this.inputs = inputs;
      this.burns = burns;
      this.recipes = recipes;
    }

    /** Inputs first, then the fuel if it has any, then the output. */
    public int slots() {
      return inputs + (burns ? 2 : 1);
    }

    public int output() {
      return slots() - 1;
    }
  }

  private static final int HEAL_EVERY = 60;

  private final Station station;
  private final ItemStackHandler items;
  private RecipeManager.CachedCheck<StationRecipe.Input, StationRecipe> check;
  private int progress;
  private int duration;
  private int burn;
  private int burnTotal;

  private final ContainerData data = new ContainerData() {
    @Override
    public int get(int index) {
      return switch (index) {
        case 0 -> progress;
        case 1 -> duration;
        case 2 -> burn;
        default -> burnTotal;
      };
    }

    @Override
    public void set(int index, int value) {
      switch (index) {
        case 0 -> progress = value;
        case 1 -> duration = value;
        case 2 -> burn = value;
        default -> burnTotal = value;
      }
    }

    @Override
    public int getCount() {
      return 4;
    }
  };

  public StationBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntities.STATION.get(), pos, state);
    station =
      state.getBlock() instanceof CampfireBlock
        ? Station.CAMPFIRE
        : Station.FORGE;
    items = new ItemStackHandler(station.slots()) {
      @Override
      protected void onContentsChanged(int slot) {
        setChanged();
      }

      @Override
      public boolean isItemValid(int slot, ItemStack stack) {
        if (slot == station.output()) return false;
        return (
          !station.burns ||
          slot != station.inputs ||
          stack.getBurnTime(RecipeType.SMELTING) > 0
        );
      }
    };
  }

  public Station station() {
    return station;
  }

  public ItemStackHandler items() {
    return items;
  }

  /** Lights a campfire by hand. */
  public void light(int ticks) {
    burn = Math.max(burn, ticks);
    burnTotal = burn;
    updateLit();
  }

  public static void tick(
    Level level,
    BlockPos pos,
    BlockState state,
    StationBlockEntity station
  ) {
    station.serverTick(level, pos);
  }

  private void serverTick(Level level, BlockPos pos) {
    if (burn > 0) burn--;
    StationRecipe.Input input = input();
    StationRecipe recipe = recipe(level, input);
    ItemStack made =
      recipe == null
        ? ItemStack.EMPTY
        : recipe.assemble(input, level.registryAccess());
    duration = recipe == null ? 0 : recipe.time();

    if (recipe == null || !fits(made)) {
      progress = 0;
    } else if (station.burns && burn == 0 && !takeFuel()) {
      progress = Math.max(0, progress - 2);
    } else if (++progress >= duration) {
      progress = 0;
      use(recipe, input);
      items.setStackInSlot(station.output(), merged(made));
    }
    if (station.burns) {
      updateLit();
      if (burn > 0 && level.getGameTime() % HEAL_EVERY == 0) warm(level, pos);
    }
  }

  private void updateLit() {
    if (level == null || !station.burns) return;
    BlockState state = getBlockState();
    if (state.getValue(BlockStateProperties.LIT) != burn > 0) {
      level.setBlock(
        worldPosition,
        state.setValue(BlockStateProperties.LIT, burn > 0),
        3
      );
      setChanged();
    }
  }

  // Everyone close to the fire slowly heals.
  private static void warm(Level level, BlockPos pos) {
    level
      .getEntitiesOfClass(Player.class, new AABB(pos).inflate(5))
      .forEach(player -> player.heal(1));
  }

  private StationRecipe.Input input() {
    List<ItemStack> stacks = new ArrayList<>();
    for (int i = 0; i < station.inputs; i++) {
      stacks.add(items.getStackInSlot(i));
    }
    return new StationRecipe.Input(stacks);
  }

  @Nullable
  private StationRecipe recipe(Level level, StationRecipe.Input input) {
    if (input.items().stream().allMatch(ItemStack::isEmpty)) return null;
    if (check == null) {
      check = RecipeManager.createCheck(station.recipes.type());
    }
    return check
      .getRecipeFor(input, level)
      .map(RecipeHolder::value)
      .orElse(null);
  }

  private boolean fits(ItemStack made) {
    ItemStack there = items.getStackInSlot(station.output());
    return (
      there.isEmpty() ||
      (ItemStack.isSameItemSameComponents(there, made) &&
        there.getCount() + made.getCount() <= there.getMaxStackSize())
    );
  }

  private ItemStack merged(ItemStack made) {
    ItemStack there = items.getStackInSlot(station.output());
    return made.copyWithCount(made.getCount() + there.getCount());
  }

  private void use(StationRecipe recipe, StationRecipe.Input input) {
    int[] slots = recipe.slots(input.items());
    if (slots == null) return;
    for (int i = 0; i < slots.length; i++) {
      items.extractItem(slots[i], recipe.ingredients().get(i).count(), false);
    }
  }

  private boolean takeFuel() {
    ItemStack fuel = items.getStackInSlot(station.inputs);
    int ticks = fuel.getBurnTime(RecipeType.SMELTING);
    if (ticks <= 0) return false;
    burn = ticks;
    burnTotal = ticks;
    ItemStack left = fuel.getCraftingRemainingItem();
    items.extractItem(station.inputs, 1, false);
    if (items.getStackInSlot(station.inputs).isEmpty() && !left.isEmpty()) {
      items.setStackInSlot(station.inputs, left);
    }
    return true;
  }

  public void dropContents() {
    if (level == null) return;
    for (int i = 0; i < items.getSlots(); i++) {
      Containers.dropItemStack(
        level,
        worldPosition.getX(),
        worldPosition.getY(),
        worldPosition.getZ(),
        items.getStackInSlot(i)
      );
    }
  }

  @Override
  public Component getDisplayName() {
    return Component.translatable("container.fallencrowns." + station.id);
  }

  @Override
  public AbstractContainerMenu createMenu(
    int id,
    Inventory inventory,
    Player player
  ) {
    return new StationMenu(id, inventory, this, data);
  }

  @Override
  protected void saveAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.saveAdditional(tag, registries);
    tag.put("Items", items.serializeNBT(registries));
    tag.putInt("Progress", progress);
    tag.putInt("Burn", burn);
    tag.putInt("BurnTotal", burnTotal);
  }

  @Override
  protected void loadAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.loadAdditional(tag, registries);
    if (tag.contains("Items")) {
      items.deserializeNBT(registries, tag.getCompound("Items"));
    }
    progress = tag.getInt("Progress");
    burn = tag.getInt("Burn");
    burnTotal = tag.getInt("BurnTotal");
  }
}
