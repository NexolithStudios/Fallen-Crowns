package com.nexolith.fallencrowns.client.screen;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.screen.journal.JournalScreen;
import com.nexolith.fallencrowns.combat.Stamina;
import com.nexolith.fallencrowns.loot.Bonus;
import com.nexolith.fallencrowns.loot.Gear;
import com.nexolith.fallencrowns.menu.HeroMenu;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.skill.Skill;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

/** Everything you wear on the left, what it adds up to on the right. */
public class HeroScreen extends AbstractContainerScreen<HeroMenu> {

  private static final ResourceLocation BACKGROUND = FallenCrowns.id(
    "textures/gui/container/hero.png"
  );
  private static final int GOLD = 0xFFE9B0;
  private static final int STATS_X = 110;
  private static final int STATS_Y = 20;
  private static final int STAT_WIDTH = 72;
  private static final int STAT_HEIGHT = 11;
  private static final int TOOLTIP_WIDTH = 170;

  private final List<Stat> stats = new ArrayList<>();

  private record Stat(String id, String value) {}

  public HeroScreen(HeroMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
    imageWidth = 260;
    imageHeight = 204;
  }

  @Override
  protected void init() {
    super.init();
    addPage(0, "gui.fallencrowns.skills", SkillScreen::new);
    addPage(1, "gui.fallencrowns.powers.short", PowerScreen::new);
    addPage(2, "gui.fallencrowns.journal", JournalScreen::new);
  }

  private void addPage(int row, String name, Supplier<Screen> screen) {
    addRenderableWidget(
      new RealmButton(
        leftPos + 178,
        topPos + 126 + row * 24,
        74,
        20,
        Component.translatable(name),
        () -> {
          minecraft.player.closeContainer();
          minecraft.setScreen(screen.get());
        }
      )
    );
  }

  // ---- the numbers ----

  private void count(Player player) {
    stats.clear();
    add("health", Math.round(player.getMaxHealth()));
    add("armor", player.getArmorValue());
    add("stamina", Math.round(Stamina.max(player)));
    percent("ward", Gear.bonus(player, Bonus.WARD), Skill.IRON_SKIN);
    percent("healing", Gear.bonus(player, Bonus.HEALING), Skill.RENEWAL);
    add("thorns", Gear.bonus(player, Bonus.THORNS));
    double speed =
      player.getAttributeValue(Attributes.MOVEMENT_SPEED) /
      (player.isSprinting() ? 0.13 : 0.1);
    stats.add(new Stat("speed", Math.round(speed * 100) + "%"));
    percent("wisdom", Gear.bonus(player, Bonus.WISDOM), null);
    percent("might", Gear.bonus(player, Bonus.MIGHT), null);
    percent("precision", Gear.bonus(player, Bonus.PRECISION), Skill.KEEN_EYE);
    percent("cruelty", 50 + Gear.bonus(player, Bonus.CRUELTY), null);
    percent("slaying", Gear.bonus(player, Bonus.SLAYING), null);
    percent("crushing", Gear.bonus(player, Bonus.CRUSHING), Skill.HEAVY_HAND);
    percent("leech", Gear.bonus(player, Bonus.LEECH), null);
    percent("magic", Gear.bonus(player, Bonus.MAGIC), Skill.SPELL_POWER);
    percent("focus", Gear.bonus(player, Bonus.FOCUS), Skill.QUICK_MIND);
  }

  private void add(String id, int value) {
    stats.add(new Stat(id, String.valueOf(value)));
  }

  private void percent(String id, int gear, Skill skill) {
    int skills = skill == null ? 0 : Heroes.bonus(minecraft.player, skill);
    stats.add(new Stat(id, gear + skills + "%"));
  }

  @Override
  protected void renderBg(
    GuiGraphics graphics,
    float partialTick,
    int mouseX,
    int mouseY
  ) {
    graphics.blit(
      BACKGROUND,
      leftPos,
      topPos,
      0,
      0,
      imageWidth,
      imageHeight,
      imageWidth,
      imageHeight
    );
    InventoryScreen.renderEntityInInventoryFollowsMouse(
      graphics,
      leftPos + 28,
      topPos + 20,
      leftPos + 80,
      topPos + 110,
      34,
      0.0625F,
      mouseX,
      mouseY,
      minecraft.player
    );
    count(minecraft.player);
    for (int i = 0; i < stats.size(); i++) {
      Stat stat = stats.get(i);
      int x = statX(i);
      int y = statY(i);
      graphics.blitSprite(FallenCrowns.id("stat/" + stat.id()), x, y, 9, 9);
      graphics.drawString(font, stat.value(), x + 13, y + 1, 0xE8E2F4);
    }
  }

  private int statX(int i) {
    return leftPos + STATS_X + (i / 8) * STAT_WIDTH;
  }

  private int statY(int i) {
    return topPos + STATS_Y + (i % 8) * STAT_HEIGHT;
  }

  // Minecraft's dark labels can't be read on this dark background.
  @Override
  protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    graphics.drawString(font, title, 10, 7, GOLD);
    Component level = Component.translatable(
      "gui.fallencrowns.skills.level",
      Heroes.of(minecraft.player).level()
    );
    graphics.drawString(font, level, 250 - font.width(level), 7, GOLD);
  }

  @Override
  public void render(
    GuiGraphics graphics,
    int mouseX,
    int mouseY,
    float partialTick
  ) {
    super.render(graphics, mouseX, mouseY, partialTick);
    renderTooltip(graphics, mouseX, mouseY);
    for (int i = 0; i < stats.size(); i++) {
      if (
        mouseX >= statX(i) &&
        mouseX < statX(i) + STAT_WIDTH - 6 &&
        mouseY >= statY(i) &&
        mouseY < statY(i) + STAT_HEIGHT
      ) explain(graphics, stats.get(i), mouseX, mouseY);
    }
  }

  private void explain(GuiGraphics graphics, Stat stat, int x, int y) {
    String key = "stat.fallencrowns." + stat.id();
    graphics.renderTooltip(
      font,
      List.of(
        Component.translatable(key),
        Component.translatable(key + ".desc").withStyle(ChatFormatting.GRAY)
      )
        .stream()
        .flatMap(line -> font.split(line, TOOLTIP_WIDTH).stream())
        .toList(),
      x,
      y
    );
  }
}
