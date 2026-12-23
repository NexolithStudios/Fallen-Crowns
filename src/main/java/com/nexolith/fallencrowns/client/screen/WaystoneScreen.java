package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.net.TravelPayload;
import com.nexolith.fallencrowns.travel.Waystone;
import com.nexolith.fallencrowns.travel.Waystones;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** A map of all waystones you know on the left, their names on the right. */
public class WaystoneScreen extends Screen {

  private static final ResourceLocation BACKGROUND = FallenCrowns.id(
    "textures/gui/screen/waystones.png"
  );
  private static final ResourceLocation KNOWN = FallenCrowns.id(
    "hud/waypoint_known"
  );
  private static final ResourceLocation HERE = FallenCrowns.id(
    "hud/waypoint_here"
  );
  private static final int WIDTH = 304;
  private static final int HEIGHT = 190;
  private static final int MAP_LEFT = 12;
  private static final int LIST_LEFT = 174;
  private static final int TOP = 30;
  private static final int MAP_WIDTH = 154;
  private static final int LIST_WIDTH = 118;
  private static final int INNER = 146;
  private static final int ROW = 24;
  private static final int PIN = 13;
  private static final int GOLD = 0xFFE9B0;
  private static final int GREY = 0x9C94B4;
  private static final int CLOSEST_VIEW = 200; // blocks to the edge

  private final BlockPos here;
  private final List<Waystone> goals = new ArrayList<>();

  @Nullable
  private Component hereName;

  @Nullable
  private Waystone hovered;

  private double scroll;
  private int left;
  private int top;

  public WaystoneScreen(BlockPos here) {
    super(Component.translatable("gui.fallencrowns.waystones"));
    this.here = here;
  }

  @Override
  protected void init() {
    left = (width - WIDTH) / 2;
    top = (height - HEIGHT) / 2;
    goals.clear();
    for (Waystone stone : Waystones.of(minecraft.player)) {
      if (stone.isAt(dimension(), here)) hereName = stone.name();
      else goals.add(stone);
    }
    goals.sort(
      Comparator.comparing((Waystone stone) -> !isNear(stone)).thenComparing(
        stone -> isNear(stone) ? stone.pos().distSqr(here) : 0
      )
    );
  }

  private ResourceKey<Level> dimension() {
    return minecraft.level.dimension();
  }

  private boolean isNear(Waystone stone) {
    return stone.dimension() == dimension();
  }

  @Override
  public void renderBackground(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    renderTransparentBackground(graphics);
    graphics.blit(BACKGROUND, left, top, 0, 0, WIDTH, HEIGHT, 512, 256);
  }

  @Override
  public void render(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    super.render(graphics, mouseX, mouseY, partialTick);
    graphics.drawCenteredString(font, title, width / 2, top + 13, GOLD);
    hovered = rowAt(mouseX, mouseY);
    if (hovered == null) hovered = pinAt(mouseX, mouseY);
    drawMap(graphics);
    drawList(graphics);
    if (hovered != null) {
      graphics.renderTooltip(font, hovered.name(), mouseX, mouseY);
    }
  }

  private void drawMap(GuiGraphics graphics) {
    for (Waystone stone : goals) {
      if (!isNear(stone)) continue;
      int x = mapX(stone.pos());
      int y = mapY(stone.pos());
      if (stone == hovered) {
        graphics.fill(x - 8, y - 8, x + 9, y + 9, 0x50C08A28);
      }
      graphics.blitSprite(KNOWN, x - PIN / 2, y - PIN / 2, PIN, PIN);
    }
    graphics.blitSprite(
      HERE,
      mapX(here) - PIN / 2,
      mapY(here) - PIN / 2,
      PIN,
      PIN
    );
    if (hereName != null) {
      graphics.drawWordWrap(
        font,
        Component.translatable("gui.fallencrowns.waystones.here", hereName),
        left + MAP_LEFT + 10,
        top + TOP + 9,
        MAP_WIDTH - 20,
        0x5A4424
      );
    }
  }

  private void drawList(GuiGraphics graphics) {
    int x = left + LIST_LEFT;
    int y = top + TOP;
    if (goals.isEmpty()) {
      graphics.drawWordWrap(
        font,
        Component.translatable("gui.fallencrowns.waystones.none"),
        x + 6,
        y + 6,
        LIST_WIDTH - 12,
        GREY
      );
      return;
    }
    graphics.enableScissor(x, y, x + LIST_WIDTH, y + INNER);
    for (int i = 0; i < goals.size(); i++) {
      Waystone stone = goals.get(i);
      int row = y + i * ROW - (int) scroll;
      if (row + ROW < y || row > y + INNER) continue;
      boolean bright = stone == hovered;
      if (bright) {
        graphics.fill(x, row, x + LIST_WIDTH, row + ROW - 1, 0x60C08A28);
      }
      graphics.drawString(
        font,
        Language.getInstance().getVisualOrder(
          font.ellipsize(stone.name(), LIST_WIDTH - 10)
        ),
        x + 5,
        row + 3,
        bright ? 0xFFFFFF : GOLD
      );
      graphics.drawString(font, away(stone), x + 5, row + 13, GREY);
    }
    graphics.disableScissor();
    int most = most();
    if (most > 0) {
      int length = (INNER * INNER) / (goals.size() * ROW);
      int at = y + (int) (((INNER - length) * scroll) / most);
      int side = x + LIST_WIDTH - 2;
      graphics.fill(side, at, side + 2, at + length, 0xFFC08A28);
    }
  }

  private Component away(Waystone stone) {
    if (!isNear(stone)) {
      return Component.translatableWithFallback(
        stone.dimension().location().toLanguageKey("dimension"),
        stone.dimension().location().getPath()
      );
    }
    double dx = stone.pos().getX() - here.getX();
    double dz = stone.pos().getZ() - here.getZ();
    int side = Math.floorMod(
      Math.round((float) (Math.atan2(dx, -dz) / Math.PI) * 4),
      8
    );
    return Component.translatable(
      "gui.fallencrowns.waystones.away",
      (int) Math.hypot(dx, dz),
      Component.translatable("gui.fallencrowns.direction." + side)
    );
  }

  // ---- the map always shows all of them, with you in the middle ----

  private double scale() {
    double far = CLOSEST_VIEW;
    for (Waystone stone : goals) {
      if (!isNear(stone)) continue;
      BlockPos pos = stone.pos();
      far = Math.max(far, Math.abs(pos.getX() - here.getX()));
      far = Math.max(far, Math.abs(pos.getZ() - here.getZ()));
    }
    return (INNER / 2.0 - 14) / far;
  }

  private int mapX(BlockPos pos) {
    double out = (pos.getX() - here.getX()) * scale();
    return left + MAP_LEFT + MAP_WIDTH / 2 + (int) Math.round(out);
  }

  private int mapY(BlockPos pos) {
    double out = (pos.getZ() - here.getZ()) * scale();
    return top + TOP + INNER / 2 + (int) Math.round(out);
  }

  // ---- the mouse ----

  @Nullable
  private Waystone rowAt(double mouseX, double mouseY) {
    double x = mouseX - left - LIST_LEFT;
    double y = mouseY - top - TOP;
    if (x < 0 || x >= LIST_WIDTH || y < 0 || y >= INNER) return null;
    int row = (int) ((y + scroll) / ROW);
    return row < goals.size() ? goals.get(row) : null;
  }

  @Nullable
  private Waystone pinAt(double mouseX, double mouseY) {
    for (Waystone stone : goals) {
      if (
        isNear(stone) &&
        Math.abs(mapX(stone.pos()) - mouseX) < 7 &&
        Math.abs(mapY(stone.pos()) - mouseY) < 7
      ) return stone;
    }
    return null;
  }

  private int most() {
    return Math.max(0, goals.size() * ROW - INNER);
  }

  @Override
  public boolean mouseScrolled(double x, double y, double dx, double dy) {
    scroll = Mth.clamp(scroll - dy * ROW, 0, most());
    return true;
  }

  @Override
  public boolean mouseClicked(double x, double y, int button) {
    Waystone stone = rowAt(x, y);
    if (stone == null) stone = pinAt(x, y);
    if (stone == null || button != 0) return super.mouseClicked(x, y, button);
    PacketDistributor.sendToServer(
      new TravelPayload(here, stone.dimension(), stone.pos())
    );
    minecraft
      .getSoundManager()
      .play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F));
    onClose();
    return true;
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }
}
