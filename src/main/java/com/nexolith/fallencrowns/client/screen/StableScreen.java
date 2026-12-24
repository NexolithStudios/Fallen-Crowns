package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.mount.Dragon;
import com.nexolith.fallencrowns.mount.DragonBreed;
import com.nexolith.fallencrowns.mount.ModMounts;
import com.nexolith.fallencrowns.mount.Mount;
import com.nexolith.fallencrowns.mount.MountKind;
import com.nexolith.fallencrowns.net.StableActionPayload;
import com.nexolith.fallencrowns.net.StableActionPayload.Action;
import com.nexolith.fallencrowns.net.StablePayload;
import com.nexolith.fallencrowns.net.StablePayload.Entry;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** All your mounts on the left, the chosen one on the right. */
public class StableScreen extends Screen {

  private static final ResourceLocation BACKGROUND = FallenCrowns.id(
    "textures/gui/screen/stable.png"
  );
  private static final int WIDTH = 304;
  private static final int HEIGHT = 190;
  private static final int LIST_LEFT = 12;
  private static final int LIST_WIDTH = 112;
  private static final int VIEW_LEFT = 132;
  private static final int VIEW_WIDTH = 160;
  private static final int VIEW_HEIGHT = 84;
  private static final int TOP = 30;
  private static final int INNER = 146;
  private static final int ROW = 24;
  private static final int BAR = 90;
  private static final int GOLD = 0xFFE9B0;
  private static final int GREY = 0x9C94B4;
  private static final int WHITE = 0xF4EFE2;

  private List<Entry> mounts;
  private int chosen;

  @Nullable
  private Mount model;

  private RealmButton call;
  private RealmButton home;
  private RealmButton free;
  private double scroll;
  private int left;
  private int top;
  private int age;
  private int sure; // ticks left to press "set free" a second time

  public StableScreen(StablePayload payload) {
    super(Component.translatable("gui.fallencrowns.stable"));
    mounts = payload.mounts();
  }

  /** Something changed while the stable was open. */
  public void update(StablePayload payload) {
    mounts = payload.mounts();
    chosen = Mth.clamp(chosen, 0, Math.max(0, mounts.size() - 1));
    choose(chosen);
  }

  @Override
  protected void init() {
    left = (width - WIDTH) / 2;
    top = (height - HEIGHT) / 2;
    int y = top + TOP + INNER - 18;
    call = addRenderableWidget(
      button(VIEW_LEFT, 52, y, "call", () -> act(Action.CALL, true))
    );
    home = addRenderableWidget(
      button(VIEW_LEFT + 54, 52, y, "home", () -> act(Action.HOME, false))
    );
    free = addRenderableWidget(
      button(VIEW_LEFT + 108, 52, y, "free", this::setFree)
    );
    choose(chosen);
  }

  private RealmButton button(
    int x,
    int width,
    int y,
    String name,
    Runnable action
  ) {
    return new RealmButton(
      left + x,
      y,
      width,
      18,
      Component.translatable("gui.fallencrowns.stable." + name),
      action
    );
  }

  private void act(Action action, boolean close) {
    PacketDistributor.sendToServer(
      new StableActionPayload(action, mounts.get(chosen).id())
    );
    if (close) onClose();
  }

  // One click too many must not cost you a dragon.
  private void setFree() {
    if (sure > 0) {
      act(Action.FREE, false);
      sure = 0;
      return;
    }
    sure = 80;
    free.setMessage(Component.translatable("gui.fallencrowns.stable.sure"));
  }

  private void choose(int index) {
    chosen = index;
    sure = 0;
    model = null;
    boolean any = index < mounts.size();
    call.visible = home.visible = free.visible = any;
    if (!any) return;
    Entry entry = mounts.get(index);
    call.active = entry.recovers() == 0 && entry.place() != StablePayload.NEAR;
    home.active = entry.place() != StablePayload.HOME;
    free.setMessage(Component.translatable("gui.fallencrowns.stable.free"));
    model = entry.kind().equals(MountKind.DRAGON.id)
      ? ModMounts.DRAGON.get().create(minecraft.level)
      : ModMounts.BEASTS.get(entry.kind()).get().create(minecraft.level);
    CompoundTag tag = new CompoundTag();
    tag.putBoolean("Saddled", entry.saddled());
    if (model instanceof Dragon) {
      tag.putString("Breed", DragonBreed.byIndex(entry.breed()).id);
      tag.putInt("Grown", entry.grown());
    }
    model.readAdditionalSaveData(tag);
  }

  @Override
  public void tick() {
    age++;
    if (model != null) model.tickCount++;
    if (sure > 0 && --sure == 0) {
      free.setMessage(Component.translatable("gui.fallencrowns.stable.free"));
    }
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
    if (mounts.isEmpty()) {
      graphics.drawWordWrap(
        font,
        Component.translatable("gui.fallencrowns.stable.empty"),
        left + VIEW_LEFT + 8,
        top + TOP + 30,
        VIEW_WIDTH - 16,
        GREY
      );
      return;
    }
    drawList(graphics, mouseX, mouseY);
    if (model != null) drawModel(graphics, partialTick);
    drawChosen(graphics, mounts.get(chosen));
  }

  private void drawList(GuiGraphics graphics, int mouseX, int mouseY) {
    int x = left + LIST_LEFT;
    int y = top + TOP;
    graphics.enableScissor(x, y, x + LIST_WIDTH, y + INNER);
    for (int i = 0; i < mounts.size(); i++) {
      Entry entry = mounts.get(i);
      int row = y + i * ROW - (int) scroll;
      boolean lit = i == chosen || rowAt(mouseX, mouseY) == i;
      if (lit) {
        graphics.fill(x, row, x + LIST_WIDTH, row + ROW - 1, 0x50C08A28);
      }
      String name = font.plainSubstrByWidth(
        entry.name().getString(),
        LIST_WIDTH - 8
      );
      graphics.drawString(font, name, x + 4, row + 3, lit ? GOLD : WHITE);
      graphics.drawString(font, place(entry), x + 4, row + 13, GREY);
    }
    graphics.disableScissor();
  }

  private static Component place(Entry entry) {
    if (entry.recovers() > 0) {
      int seconds = entry.recovers() / 20;
      return Component.translatable(
        "gui.fallencrowns.stable.recovers",
        String.format("%d:%02d", seconds / 60, seconds % 60)
      );
    }
    return Component.translatable(
      "gui.fallencrowns.stable." +
        switch (entry.place()) {
          case StablePayload.NEAR -> "near";
          case StablePayload.AWAY -> "away";
          default -> "at_home";
        }
    );
  }

  private void drawModel(GuiGraphics graphics, float partialTick) {
    int x = left + VIEW_LEFT;
    int y = top + TOP;
    float turn = (age + partialTick) * 0.8F;
    model.yBodyRot = 180 + turn;
    model.yBodyRotO = model.yBodyRot;
    model.setYRot(model.yBodyRot);
    model.yHeadRot = model.yBodyRot;
    model.yHeadRotO = model.yBodyRot;
    float wide = Math.max(
      model.getBbWidth() * 2.6F,
      model.getBbHeight() * 1.5F
    );
    if (model instanceof Dragon) wide *= 1.5F; // for its neck and its tail
    float scale = VIEW_HEIGHT / wide;
    Quaternionf pose = new Quaternionf().rotateZ(Mth.PI);
    Quaternionf camera = new Quaternionf().rotateX(-14 * Mth.DEG_TO_RAD);
    pose.mul(camera);
    graphics.enableScissor(x, y, x + VIEW_WIDTH, y + VIEW_HEIGHT);
    InventoryScreen.renderEntityInInventory(
      graphics,
      x + VIEW_WIDTH / 2F,
      y + VIEW_HEIGHT / 2F,
      scale,
      new Vector3f(0, model.getBbHeight() * 0.62F, 0),
      pose,
      camera,
      model
    );
    graphics.disableScissor();
  }

  private void drawChosen(GuiGraphics graphics, Entry entry) {
    int x = left + VIEW_LEFT;
    int y = top + TOP + VIEW_HEIGHT + 4;
    graphics.blitSprite(FallenCrowns.id("hud/bond_crest"), x, y, 21, 21);
    graphics.drawCenteredString(
      font,
      String.valueOf(entry.bond()),
      x + 11,
      y + 6,
      0xFFFFFF
    );
    int right = x + 26;
    line(
      graphics,
      right,
      y + 1,
      "mount_health",
      entry.health() / entry.maxHealth(),
      Math.round(entry.health()) + " / " + Math.round(entry.maxHealth())
    );
    line(
      graphics,
      right,
      y + 11,
      "mount_bond",
      entry.bondProgress(),
      Component.translatable("gui.fallencrowns.stable.bond").getString()
    );
    if (
      entry.kind().equals(MountKind.DRAGON.id) &&
      entry.grown() < Dragon.ADULT_AT
    ) {
      line(
        graphics,
        right,
        y + 21,
        "mount_breath",
        entry.grown() / (float) Dragon.ADULT_AT,
        Component.translatable("gui.fallencrowns.stable.grows").getString()
      );
    }
  }

  private void line(
    GuiGraphics graphics,
    int x,
    int y,
    String bar,
    float full,
    String text
  ) {
    graphics.blitSprite(FallenCrowns.id("hud/mount_bar"), x, y, BAR + 2, 6);
    graphics.blitSprite(
      FallenCrowns.id("hud/" + bar),
      BAR,
      4,
      0,
      0,
      x + 1,
      y + 1,
      Math.round(BAR * Mth.clamp(full, 0, 1)),
      4
    );
    graphics.pose().pushPose();
    graphics.pose().translate(x + BAR + 5, y, 0);
    graphics.pose().scale(0.75F, 0.75F, 1);
    graphics.drawString(font, text, 0, 0, WHITE);
    graphics.pose().popPose();
  }

  private int rowAt(double mouseX, double mouseY) {
    double x = mouseX - left - LIST_LEFT;
    double y = mouseY - top - TOP;
    if (x < 0 || x >= LIST_WIDTH || y < 0 || y >= INNER) return -1;
    int row = (int) ((y + scroll) / ROW);
    return row < mounts.size() ? row : -1;
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    int row = rowAt(mouseX, mouseY);
    if (row >= 0) {
      choose(row);
      return true;
    }
    return super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  public boolean mouseScrolled(
    double mouseX,
    double mouseY,
    double across,
    double down
  ) {
    int most = Math.max(0, mounts.size() * ROW - INNER);
    scroll = Mth.clamp(scroll - down * ROW, 0, most);
    return true;
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }
}
