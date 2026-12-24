package com.nexolith.fallencrowns.client.screen;

import com.mojang.math.Axis;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.net.SkillPayload;
import com.nexolith.fallencrowns.skill.Hero;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.skill.Path;
import com.nexolith.fallencrowns.skill.Skill;
import com.nexolith.fallencrowns.sound.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Six constellations. Every star is a skill, and a click learns it. */
public class SkillScreen extends Screen {

  private static final int WIDTH = 304;
  private static final int HEIGHT = 208;
  private static final int SKY_X = 34;
  private static final int SKY_Y = 30;
  private static final int TAB_X = 6;
  private static final int TAB = 24;
  private static final int TAB_STEP = 26;
  private static final int FOOTER = 192;
  private static final int BAR = 110;
  private static final int TOOLTIP_WIDTH = 170;
  private static final int GOLD = 0xFFD76A;
  private static final int PALE = 0xC9C2DC;
  private static final int FADED = 0x6F6889;

  /** Opens where you left it. */
  private static Path path = Path.BLADE;

  private int left;
  private int top;
  private long resetAsked;

  public SkillScreen() {
    super(Component.translatable("gui.fallencrowns.skills"));
  }

  private Hero hero() {
    return Heroes.of(minecraft.player);
  }

  private static ResourceLocation sprite(String name) {
    return FallenCrowns.id("skill/" + name);
  }

  @Override
  protected void init() {
    left = (width - WIDTH) / 2;
    top = (height - HEIGHT) / 2;
  }

  @Override
  public void renderBackground(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    renderTransparentBackground(graphics);
    graphics.blit(
      FallenCrowns.id("textures/gui/screen/skills_" + path.id + ".png"),
      left,
      top,
      0,
      0,
      WIDTH,
      HEIGHT,
      WIDTH,
      HEIGHT
    );
  }

  @Override
  public void render(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    super.render(graphics, mouseX, mouseY, partialTick);
    drawHeader(graphics);
    for (Path tab : Path.values()) drawTab(graphics, tab);
    for (Skill skill : path.skills()) drawLines(graphics, skill);
    for (Skill skill : path.skills()) {
      drawStar(graphics, skill, skill == skillAt(mouseX, mouseY));
    }
    drawFooter(graphics, mouseX, mouseY);
    drawTooltip(graphics, mouseX, mouseY);
  }

  private void drawHeader(GuiGraphics graphics) {
    Hero hero = hero();
    boolean done = hero.level() >= Hero.MAX_LEVEL;
    int needed = Hero.needed(hero.level());
    graphics.blitSprite(
      FallenCrowns.id("hud/level_crest"),
      left + 6,
      top + 2,
      26,
      26
    );
    graphics.drawCenteredString(
      font,
      String.valueOf(hero.level()),
      left + 19,
      top + 10,
      0xFFFFFF
    );
    graphics.drawString(
      font,
      Component.translatable("gui.fallencrowns.skills.level", hero.level()),
      left + 38,
      top + 11,
      GOLD
    );

    int x = left + 96;
    int y = top + 9;
    int filled = done ? BAR : (BAR * hero.xp()) / needed;
    graphics.blitSprite(FallenCrowns.id("hud/xp_frame"), x, y, 126, 12);
    graphics.blitSprite(
      FallenCrowns.id("hud/xp_fill"),
      BAR,
      4,
      0,
      0,
      x + 8,
      y + 4,
      filled,
      4
    );
    Component points = Component.translatable(
      "gui.fallencrowns.skills.points",
      hero.points()
    );
    graphics.drawString(
      font,
      points,
      left + WIDTH - 9 - font.width(points),
      top + 11,
      hero.points() > 0 ? 0xFFF2B0 : FADED
    );
  }

  private void drawTab(GuiGraphics graphics, Path tab) {
    int x = left + TAB_X;
    int y = top + SKY_Y + tab.ordinal() * TAB_STEP;
    graphics.blitSprite(
      sprite(tab == path ? "tab_selected" : "tab"),
      x,
      y,
      TAB,
      TAB
    );
    graphics.blitSprite(sprite("path_" + tab.id), x + 4, y + 4, 16, 16);
    int spent = hero().spent(tab);
    if (spent == 0) return;
    String text = String.valueOf(spent);
    graphics.pose().pushPose();
    graphics.pose().translate(0, 0, 200);
    graphics.drawString(
      font,
      text,
      x + TAB - 2 - font.width(text),
      y + TAB - 9,
      tab.color
    );
    graphics.pose().popPose();
  }

  // ---- the constellation ----

  private int starX(Skill skill) {
    return left + SKY_X + skill.x;
  }

  private int starY(Skill skill) {
    return top + SKY_Y + skill.y;
  }

  private void drawLines(GuiGraphics graphics, Skill skill) {
    Hero hero = hero();
    for (Skill before : skill.after) {
      boolean lit = hero.rank(before) > 0;
      boolean walked = lit && hero.rank(skill) > 0;
      int x = starX(before);
      int y = starY(before);
      double dx = starX(skill) - x;
      double dy = starY(skill) - y;
      int length = (int) Math.round(Math.hypot(dx, dy));
      int color = walked ? path.color : lit ? 0xA9A4C4 : 0x4A4668;
      graphics.pose().pushPose();
      graphics.pose().translate(x, y, 0);
      graphics.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
      if (walked) graphics.fill(0, -2, length, 2, 0x50000000 | color);
      graphics.fill(0, -1, length, walked ? 1 : 0, 0xFF000000 | color);
      graphics.pose().popPose();
    }
  }

  private void drawStar(GuiGraphics graphics, Skill skill, boolean hovered) {
    Hero hero = hero();
    int rank = hero.rank(skill);
    boolean open = hero.isOpen(skill);
    String state =
      rank == skill.ranks
        ? "full"
        : rank > 0
          ? "learned"
          : open
            ? "open"
            : "locked";
    boolean art = skill.art != null;
    int inner = art ? 24 : 20;
    int outer = art ? 40 : 30;
    int x = starX(skill);
    int y = starY(skill);

    float light = rank > 0 || (open && hero.points() > 0) ? 1 : 0.35F;
    if (hovered) light = Math.min(1, light + 0.3F);
    graphics.setColor(light, light, light, 1);
    graphics.blitSprite(
      sprite(skill.id),
      x - inner / 2,
      y - inner / 2,
      inner,
      inner
    );
    if (state.equals("learned")) tint(graphics, path.color, 1);
    else if (hero.canLearn(skill)) {
      // Stars you can learn right now twinkle.
      float glow = 0.75F + 0.25F * (float) Math.sin(Util.getMillis() / 220.0);
      graphics.setColor(glow, glow, glow, 1);
    } else graphics.setColor(1, 1, 1, 1);
    graphics.blitSprite(
      sprite((art ? "art_" : "node_") + state),
      x - outer / 2,
      y - outer / 2,
      outer,
      outer
    );
    graphics.setColor(1, 1, 1, 1);
    if (!art && skill.ranks > 1) drawRanks(graphics, skill, rank, x, y + 14);
  }

  private static void tint(GuiGraphics graphics, int color, float light) {
    graphics.setColor(
      (((color >> 16) & 255) / 255F) * light,
      (((color >> 8) & 255) / 255F) * light,
      ((color & 255) / 255F) * light,
      1
    );
  }

  // One little lamp for every rank.
  private void drawRanks(
    GuiGraphics graphics,
    Skill skill,
    int rank,
    int x,
    int y
  ) {
    int start = x - (skill.ranks * 5 - 1) / 2;
    for (int i = 0; i < skill.ranks; i++) {
      int at = start + i * 5;
      graphics.fill(at - 1, y - 1, at + 4, y + 4, 0xFF120F1C);
      graphics.fill(
        at,
        y,
        at + 3,
        y + 3,
        i < rank ? 0xFF000000 | GOLD : 0xFF3A3654
      );
    }
  }

  // ---- words ----

  private void drawFooter(GuiGraphics graphics, int mouseX, int mouseY) {
    graphics.drawString(
      font,
      Component.translatable(
        "gui.fallencrowns.skills.path",
        path.title(),
        hero().spent(path)
      ),
      left + SKY_X,
      top + FOOTER,
      path.color
    );
    if (hero().ranks().isEmpty()) return;
    Component reset = resetText();
    int x = left + WIDTH - 9 - font.width(reset);
    boolean hovered = isOverReset(mouseX, mouseY);
    int color = hovered ? 0xFFFFFF : isSure() ? 0xFF8A7A : PALE;
    graphics.drawString(font, reset, x, top + FOOTER, canPay() ? color : FADED);
  }

  private boolean canPay() {
    return (
      minecraft.player.isCreative() ||
      minecraft.player.getInventory().countItem(ModItems.get("crown_coin")) >=
        Heroes.RESET_PRICE
    );
  }

  private boolean isSure() {
    return Util.getMillis() - resetAsked < 4000;
  }

  private Component resetText() {
    if (isSure()) {
      return Component.translatable("gui.fallencrowns.skills.reset.sure");
    }
    return minecraft.player.isCreative()
      ? Component.translatable("gui.fallencrowns.skills.reset.free")
      : Component.translatable(
          "gui.fallencrowns.skills.reset",
          Heroes.RESET_PRICE
        );
  }

  private boolean isOverReset(double mouseX, double mouseY) {
    return (
      !hero().ranks().isEmpty() &&
      mouseX >= left + WIDTH - 9 - font.width(resetText()) &&
      mouseX <= left + WIDTH - 9 &&
      mouseY >= top + FOOTER - 3 &&
      mouseY <= top + FOOTER + 10
    );
  }

  private void drawTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
    Path tab = tabAt(mouseX, mouseY);
    if (tab != null) {
      graphics.renderTooltip(
        font,
        split(
          List.of(
            tab.title().copy().withColor(tab.color),
            Component.translatable(
              "path.fallencrowns." + tab.id + ".desc"
            ).withStyle(ChatFormatting.GRAY)
          )
        ),
        mouseX,
        mouseY
      );
      return;
    }
    Skill skill = skillAt(mouseX, mouseY);
    if (skill != null) {
      graphics.renderTooltip(font, split(describe(skill)), mouseX, mouseY);
    }
  }

  private List<FormattedCharSequence> split(List<Component> lines) {
    return lines
      .stream()
      .flatMap(line -> font.split(line, TOOLTIP_WIDTH).stream())
      .toList();
  }

  private List<Component> describe(Skill skill) {
    Hero hero = hero();
    int rank = hero.rank(skill);
    List<Component> lines = new ArrayList<>();
    lines.add(skill.title().withColor(path.color));
    if (skill.art != null) {
      lines.add(
        text("art").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC)
      );
    } else {
      lines.add(
        text("rank", rank, skill.ranks).withStyle(ChatFormatting.DARK_GRAY)
      );
    }
    lines.add(
      skill.description(Math.max(rank, 1)).withStyle(ChatFormatting.GRAY)
    );
    if (rank > 0 && rank < skill.ranks && skill.amount > 1) {
      lines.add(
        text("next", skill.description(rank + 1)).withStyle(
          ChatFormatting.DARK_AQUA
        )
      );
    }
    if (rank < skill.ranks) lines.add(howToLearn(skill));
    return lines;
  }

  private Component howToLearn(Skill skill) {
    Hero hero = hero();
    if (hero.canLearn(skill)) {
      return text("learn").withStyle(ChatFormatting.GREEN);
    }
    if (hero.isOpen(skill)) {
      return text("no_points").withStyle(ChatFormatting.RED);
    }
    boolean known = skill.after
      .stream()
      .anyMatch(before -> hero.rank(before) > 0);
    return (
      known
        ? text("needs_points", Skill.ART_POINTS, path.title())
        : text("needs_skill", skill.after.getFirst().title())
    ).withStyle(ChatFormatting.RED);
  }

  private static MutableComponent text(String key, Object... args) {
    return Component.translatable("gui.fallencrowns.skills." + key, args);
  }

  // ---- clicks ----

  @Nullable
  private Path tabAt(double mouseX, double mouseY) {
    double x = mouseX - left - TAB_X;
    double y = mouseY - top - SKY_Y;
    if (x < 0 || x >= TAB || y < 0 || y % TAB_STEP >= TAB) return null;
    int index = (int) (y / TAB_STEP);
    return index < Path.values().length ? Path.values()[index] : null;
  }

  @Nullable
  private Skill skillAt(double mouseX, double mouseY) {
    for (Skill skill : path.skills()) {
      int reach = skill.art == null ? 12 : 15;
      if (
        Math.abs(mouseX - starX(skill)) <= reach &&
        Math.abs(mouseY - starY(skill)) <= reach
      ) return skill;
    }
    return null;
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    Path tab = tabAt(mouseX, mouseY);
    if (tab != null) {
      path = tab;
      play(SoundEvents.UI_BUTTON_CLICK.value(), 1);
      return true;
    }
    Skill skill = skillAt(mouseX, mouseY);
    if (skill != null) {
      if (hero().canLearn(skill)) {
        PacketDistributor.sendToServer(new SkillPayload(skill.ordinal()));
        play(ModSounds.SKILL.get(), 1);
      }
      return true;
    }
    if (isOverReset(mouseX, mouseY)) {
      askReset();
      return true;
    }
    return super.mouseClicked(mouseX, mouseY, button);
  }

  // The first click only asks.
  private void askReset() {
    if (!canPay()) return;
    play(SoundEvents.UI_BUTTON_CLICK.value(), 1);
    if (!isSure()) {
      resetAsked = Util.getMillis();
      return;
    }
    resetAsked = 0;
    PacketDistributor.sendToServer(new SkillPayload(SkillPayload.RESET));
  }

  private void play(SoundEvent sound, float pitch) {
    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
  }

  @Override
  public boolean mouseScrolled(double x, double y, double dx, double dy) {
    path = Path.values()[
      Math.floorMod(
        path.ordinal() - (int) Math.signum(dy),
        Path.values().length
      )
    ];
    return true;
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }
}
