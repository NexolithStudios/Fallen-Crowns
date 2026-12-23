package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.menu.StationMenu;
import com.nexolith.fallencrowns.recipe.StationRecipe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * The recipes next to the forge and the campfire. What you can make right now
 * comes first, and clicking it puts the ingredients in.
 */
final class RecipePanel {

  static final int WIDTH = 120;
  private static final int ROWS = 7;
  private static final int ROW = 19;
  private static final int LIST_TOP = 22;
  private static final int RESULT_X = 92;
  private static final int REFRESH_TICKS = 5;

  private record Entry(int index, StationRecipe recipe, boolean ready) {}

  private final Minecraft mc = Minecraft.getInstance();
  private final StationMenu menu;
  private final List<StationRecipe> recipes;
  private final ResourceLocation background;
  private final int left;
  private final int top;
  private final int height;
  private List<Entry> entries = List.of();
  private int scrolled;
  private int ticks;

  RecipePanel(StationMenu menu, int left, int top, int height) {
    this.menu = menu;
    this.left = left;
    this.top = top;
    this.height = height;
    recipes = menu.station().recipes.all(mc.level);
    background = FallenCrowns.id("container/" + menu.station().id + "/recipes");
    refresh();
  }

  void tick() {
    if (++ticks % REFRESH_TICKS == 0) refresh();
  }

  // Once something is in the forge, only recipes that use it are left.
  private void refresh() {
    List<ItemStack> inputs = menu.inputs();
    List<ItemStack> owned = new ArrayList<>(inputs);
    owned.addAll(mc.player.getInventory().items);

    List<Entry> fitting = new ArrayList<>();
    for (int i = 0; i < recipes.size(); i++) {
      StationRecipe recipe = recipes.get(i);
      if (inputs.stream().allMatch(stack -> uses(recipe, stack))) {
        fitting.add(new Entry(i, recipe, isReady(recipe, owned)));
      }
    }
    fitting.sort(Comparator.comparing(entry -> !entry.ready()));
    entries = fitting;
    scrolled = Mth.clamp(scrolled, 0, maxScroll());
  }

  private static boolean uses(StationRecipe recipe, ItemStack stack) {
    return recipe
      .ingredients()
      .stream()
      .anyMatch(needed -> needed.ingredient().test(stack));
  }

  private static boolean isReady(StationRecipe recipe, List<ItemStack> owned) {
    return recipe
      .ingredients()
      .stream()
      .allMatch(
        needed ->
          owned
            .stream()
            .filter(needed.ingredient())
            .mapToInt(ItemStack::getCount)
            .sum() >= needed.count()
      );
  }

  private int maxScroll() {
    return Math.max(0, entries.size() - ROWS);
  }

  boolean contains(double mouseX, double mouseY) {
    return (
      mouseX >= left &&
      mouseX < left + WIDTH &&
      mouseY >= top &&
      mouseY < top + height
    );
  }

  boolean scroll(double mouseX, double mouseY, double amount) {
    if (!contains(mouseX, mouseY)) return false;
    scrolled = Mth.clamp(scrolled - (int) Math.signum(amount), 0, maxScroll());
    return true;
  }

  boolean click(double mouseX, double mouseY) {
    if (!contains(mouseX, mouseY)) return false;
    Entry entry = entryAt(mouseX, mouseY);
    if (entry != null && entry.ready()) {
      mc.gameMode.handleInventoryButtonClick(menu.containerId, entry.index());
      mc.getSoundManager().play(
        SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1)
      );
    }
    return true;
  }

  private Entry entryAt(double mouseX, double mouseY) {
    if (!contains(mouseX, mouseY)) return null;
    int row = Mth.floor((mouseY - top - LIST_TOP) / ROW);
    int place = row + scrolled;
    return row < 0 || row >= ROWS || place >= entries.size()
      ? null
      : entries.get(place);
  }

  void render(GuiGraphics graphics, int mouseX, int mouseY) {
    graphics.blitSprite(background, left, top, WIDTH, height);
    graphics.drawString(
      mc.font,
      Component.translatable("gui.fallencrowns.recipes"),
      left + 9,
      top + 9,
      0xFFE9B0
    );

    ItemStack hovered = ItemStack.EMPTY;
    Entry pointed = entryAt(mouseX, mouseY);
    for (int row = 0; row < Math.min(ROWS, entries.size()); row++) {
      Entry entry = entries.get(row + scrolled);
      int y = top + LIST_TOP + row * ROW;
      graphics.fill(
        left + 7,
        y,
        left + WIDTH - 11,
        y + ROW - 1,
        entry == pointed ? 0x60FFE9B0 : 0x60101018
      );
      int x = left + 8;
      for (SizedIngredient needed : entry.recipe().ingredients()) {
        ItemStack stack = needed.getItems()[0];
        if (item(graphics, stack, x, y + 1, entry, mouseX, mouseY)) {
          hovered = stack;
        }
        x += 19;
      }
      graphics.drawString(
        mc.font,
        ">",
        left + RESULT_X - 8,
        y + 6,
        entry.ready() ? 0xFFE9B0 : 0x77747F
      );
      ItemStack made = entry.recipe().result();
      if (item(graphics, made, left + RESULT_X, y + 1, entry, mouseX, mouseY)) {
        hovered = made;
      }
    }
    scrollBar(graphics);
    if (!hovered.isEmpty() && menu.getCarried().isEmpty()) {
      graphics.renderTooltip(mc.font, hovered, mouseX, mouseY);
    }
  }

  /** Draws one item. True if the mouse is on it. */
  private boolean item(
    GuiGraphics graphics,
    ItemStack stack,
    int x,
    int y,
    Entry entry,
    int mouseX,
    int mouseY
  ) {
    graphics.renderItem(stack, x, y);
    if (!entry.ready()) {
      graphics.fill(
        RenderType.guiGhostRecipeOverlay(),
        x,
        y,
        x + 16,
        y + 16,
        0xA0202230
      );
    }
    graphics.renderItemDecorations(mc.font, stack, x, y);
    return mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
  }

  private void scrollBar(GuiGraphics graphics) {
    if (maxScroll() == 0) return;
    int x = left + WIDTH - 9;
    int y = top + LIST_TOP;
    int length = ROWS * ROW - 1;
    int handle = Math.max(10, (length * ROWS) / entries.size());
    int place = ((length - handle) * scrolled) / maxScroll();
    graphics.fill(x, y, x + 2, y + length, 0x80101018);
    graphics.fill(x, y + place, x + 2, y + place + handle, 0xFFD8A23A);
  }
}
