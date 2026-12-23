package com.nexolith.fallencrowns.menu;

import com.nexolith.fallencrowns.FallenCrowns;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {

  public static final DeferredRegister<MenuType<?>> MENUS =
    DeferredRegister.create(Registries.MENU, FallenCrowns.MOD_ID);

  public static final DeferredHolder<
    MenuType<?>,
    MenuType<StationMenu>
  > STATION = MENUS.register("station", () ->
    IMenuTypeExtension.create(StationMenu::new)
  );
  public static final DeferredHolder<MenuType<?>, MenuType<AltarMenu>> ALTAR =
    MENUS.register("altar", () -> IMenuTypeExtension.create(AltarMenu::new));
  public static final DeferredHolder<
    MenuType<?>,
    MenuType<RealmChestMenu>
  > CHEST = MENUS.register("realm_chest", () ->
    IMenuTypeExtension.create(RealmChestMenu::new)
  );

  public static final DeferredHolder<MenuType<?>, MenuType<HeroMenu>> HERO =
    MENUS.register("hero", () ->
      new MenuType<>(HeroMenu::new, FeatureFlags.DEFAULT_FLAGS)
    );

  /** The player's 36 slots, three rows and the hotbar. */
  static void addInventory(Consumer<Slot> add, Inventory inventory, int top) {
    for (int row = 0; row < 3; row++) {
      for (int column = 0; column < 9; column++) {
        add.accept(
          new Slot(
            inventory,
            column + row * 9 + 9,
            8 + column * 18,
            top + row * 18
          )
        );
      }
    }
    for (int column = 0; column < 9; column++) {
      add.accept(new Slot(inventory, column, 8 + column * 18, top + 58));
    }
  }

  static boolean isClose(BlockEntity block, Player player) {
    return (
      !block.isRemoved() &&
      player.distanceToSqr(block.getBlockPos().getCenter()) < 64
    );
  }

  private ModMenus() {}
}
