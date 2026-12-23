package com.nexolith.fallencrowns.block.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.ModComponents;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.item.RealmBowItem;
import com.nexolith.fallencrowns.item.RealmShieldItem;
import com.nexolith.fallencrowns.item.WeaponItem;
import com.nexolith.fallencrowns.menu.AltarMenu;
import com.nexolith.fallencrowns.particle.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Wakes up a weapon with raw ore of its own metal, four in every slot. */
public class AltarBlockEntity
  extends BlockEntity
  implements MenuProvider, GeoBlockEntity
{

  public static final int ORE_PER_SLOT = 4;
  private static final int AWAKEN_TICKS = 64;
  private static final int FLASH_TICK = 52;

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);
  private final ItemStackHandler items = new ItemStackHandler(5) {
    @Override
    protected void onContentsChanged(int slot) {
      setChanged();
    }

    @Override
    public int getSlotLimit(int slot) {
      return slot == 0 ? 1 : ORE_PER_SLOT;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
      return slot != 0 || realmOf(stack) != null;
    }
  };
  private int progress;

  private final ContainerData data = new ContainerData() {
    @Override
    public int get(int index) {
      return progress;
    }

    @Override
    public void set(int index, int value) {
      progress = value;
    }

    @Override
    public int getCount() {
      return 1;
    }
  };

  public AltarBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntities.ALTAR.get(), pos, state);
  }

  /** The realm of a weapon that can be awakened, or null. */
  @Nullable
  public static Realm realmOf(ItemStack stack) {
    return switch (stack.getItem()) {
      case WeaponItem weapon -> weapon.realm;
      case RealmBowItem bow -> bow.realm;
      case RealmShieldItem shield -> shield.realm;
      default -> null;
    };
  }

  public static boolean isReady(ItemStackHandler items) {
    ItemStack weapon = items.getStackInSlot(0);
    Realm realm = realmOf(weapon);
    if (realm == null || WeaponItem.isAwakened(weapon)) return false;
    for (int slot = 1; slot < 5; slot++) {
      if (!isOffering(items.getStackInSlot(slot), realm)) return false;
    }
    return true;
  }

  // One awakening dust does the same as four ores.
  private static boolean isOffering(ItemStack stack, Realm realm) {
    return (
      stack.is(ModItems.get("awakening_dust")) ||
      (stack.is(ModItems.get("raw_" + realm.metal)) &&
        stack.getCount() >= ORE_PER_SLOT)
    );
  }

  public ItemStackHandler items() {
    return items;
  }

  public static void tick(
    Level level,
    BlockPos pos,
    BlockState state,
    AltarBlockEntity altar
  ) {
    if (!isReady(altar.items)) {
      altar.progress = 0;
      return;
    }
    if (altar.progress == 0) {
      altar.triggerAnim("main", "awaken");
      altar.play(SoundEvents.BEACON_ACTIVATE, 1);
    }
    altar.progress++;
    if (altar.progress == FLASH_TICK && level instanceof ServerLevel server) {
      Realm realm = realmOf(altar.items.getStackInSlot(0));
      server.sendParticles(
        ModParticles.of(realm, "rune"),
        pos.getX() + 0.5,
        pos.getY() + 1.6,
        pos.getZ() + 0.5,
        40,
        0.4,
        0.5,
        0.4,
        0.1
      );
    }
    if (altar.progress >= AWAKEN_TICKS) altar.awaken();
  }

  private void awaken() {
    progress = 0;
    ItemStack weapon = items.getStackInSlot(0).copy();
    weapon.set(ModComponents.AWAKENED.get(), true);
    items.setStackInSlot(0, weapon);
    for (int slot = 1; slot < 5; slot++) {
      boolean dust = items
        .getStackInSlot(slot)
        .is(ModItems.get("awakening_dust"));
      items.extractItem(slot, dust ? 1 : ORE_PER_SLOT, false);
    }
    play(SoundEvents.PLAYER_LEVELUP, 0.7F);
  }

  private void play(SoundEvent sound, float pitch) {
    level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1, pitch);
  }

  public void dropContents() {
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
    return Component.translatable("container.fallencrowns.awakening_altar");
  }

  @Override
  public AbstractContainerMenu createMenu(
    int id,
    Inventory inventory,
    Player player
  ) {
    return new AltarMenu(id, inventory, this, data);
  }

  @Override
  protected void saveAdditional(
    CompoundTag tag,
    HolderLookup.Provider registries
  ) {
    super.saveAdditional(tag, registries);
    tag.put("Items", items.serializeNBT(registries));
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
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "main", 5, state ->
        state.setAndContinue(RawAnimation.begin().thenLoop("idle"))
      )
        .triggerableAnim("awaken", RawAnimation.begin().thenPlay("awaken"))
        // The marks in the animation files are only notes.
        .setCustomInstructionKeyframeHandler(mark -> {})
    );
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
