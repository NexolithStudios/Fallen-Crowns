package com.nexolith.fallencrowns.client.screen.journal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.mount.Dragon;
import com.nexolith.fallencrowns.story.Bestiary;
import com.nexolith.fallencrowns.story.Bestiary.Knowledge;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Every creature a hero can meet. The ones they never beat are shadows. */
class CreatureTab extends JournalTab {

  private static final int GROUPS = Realm.values().length + 1;
  private static final int GROUP = 14;
  private static final int LIST_TOP = 34;
  private static final int ROW = 13;
  private static final int VIEW = 66;
  private static final int WORDS_TOP = VIEW + 26;
  private static final ResourceLocation HEART =
    ResourceLocation.withDefaultNamespace("hud/heart/full");

  /** A realm, or everybody else. Stays where you left it. */
  private static int group;

  private final LongText words = new LongText();
  private EntityType<?> chosen;
  private LivingEntity model;
  private int age;

  private static List<EntityType<?>> creatures() {
    return group < Realm.values().length
      ? Bestiary.of(Realm.values()[group])
      : Bestiary.others();
  }

  private static Component groupName() {
    return group < Realm.values().length
      ? Component.translatable("realm.fallencrowns." + Realm.values()[group].id)
      : text("journal.creatures.others");
  }

  private EntityType<?> chosen() {
    List<EntityType<?>> creatures = creatures();
    return creatures.contains(chosen) ? chosen : creatures.getFirst();
  }

  private Knowledge about(EntityType<?> type) {
    return Bestiary.about(player(), type);
  }

  private Component name(EntityType<?> type) {
    return about(type) == Knowledge.UNKNOWN
      ? text("journal.unknown")
      : type.getDescription();
  }

  @Override
  void tick() {
    age++;
    if (model != null) model.tickCount++;
  }

  @Override
  void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    for (int i = 0; i < GROUPS; i++) {
      int x = left + i * GROUP;
      boolean lit = i == group || isOver(mouseX, mouseY, x, top, GROUP, GROUP);
      if (i == group) graphics.fill(x, top - 1, x + 13, top + 12, 0x40A07020);
      graphics.setColor(1, 1, 1, lit ? 1 : 0.55F);
      RenderSystem.enableBlend();
      graphics.blitSprite(
        FallenCrowns.id(
          "journal/" +
            (i < Realm.values().length ? Realm.values()[i].id : "others")
        ),
        x,
        top - 1,
        13,
        13
      );
      graphics.setColor(1, 1, 1, 1);
    }
    center(graphics, groupName(), left, top + 18, INK);

    EntityType<?> open = chosen();
    int y = top + LIST_TOP;
    for (EntityType<?> type : creatures()) {
      if (type == open) highlight(graphics, left, y - 2, ROW - 1);
      drawRow(graphics, type, y);
      y += ROW;
    }
    drawModel(graphics, open, partialTick);
    drawFacts(graphics, open);
    drawWords(graphics, open);
  }

  private void drawRow(GuiGraphics graphics, EntityType<?> type, int y) {
    Knowledge about = about(type);
    draw(
      graphics,
      name(type),
      left + 2,
      y,
      JournalScreen.PAGE_WIDTH - 23,
      about == Knowledge.UNKNOWN ? 0xC4AE82 : INK
    );
    // Three lamps: met, studied, known by heart.
    for (int i = 1; i < Knowledge.values().length; i++) {
      int x = left + JournalScreen.PAGE_WIDTH - 26 + i * 6;
      boolean lit = about.ordinal() >= i;
      graphics.fill(x, y + 2, x + 4, y + 6, 0xFF6A4A20);
      graphics.fill(x + 1, y + 3, x + 3, y + 5, lit ? 0xFFFFC24A : 0xFFD8C493);
    }
  }

  private void drawModel(
    GuiGraphics graphics,
    EntityType<?> type,
    float partialTick
  ) {
    int x = right;
    int y = top - 2;
    int width = JournalScreen.PAGE_WIDTH;
    graphics.blitSprite(FallenCrowns.id("journal/window"), x, y, width, VIEW);
    if (model == null || model.getType() != type) {
      if (!(type.create(minecraft.level) instanceof LivingEntity made)) return;
      model = made;
    }
    float turn = 180 + 28 * Mth.sin((age + partialTick) * 0.03F);
    model.yBodyRot = turn;
    model.yBodyRotO = turn;
    model.setYRot(turn);
    model.yRotO = turn;
    model.yHeadRot = turn;
    model.yHeadRotO = turn;
    float size = Math.max(
      model.getBbWidth() * 1.7F,
      model.getBbHeight() * 1.25F
    );
    if (model instanceof Dragon) size *= 1.6F;
    Quaternionf pose = new Quaternionf().rotateZ(Mth.PI);
    Quaternionf camera = new Quaternionf().rotateX(-8 * Mth.DEG_TO_RAD);
    pose.mul(camera);
    boolean unknown = about(type) == Knowledge.UNKNOWN;
    if (unknown) graphics.setColor(0, 0, 0, 1);
    graphics.enableScissor(x + 3, y + 3, x + width - 3, y + VIEW - 3);
    InventoryScreen.renderEntityInInventory(
      graphics,
      x + width / 2F,
      y + VIEW / 2F,
      VIEW / size,
      new Vector3f(0, model.getBbHeight() * 0.52F, 0),
      pose,
      camera,
      model
    );
    graphics.disableScissor();
    if (unknown) graphics.setColor(1, 1, 1, 1);
  }

  /** How much it can take, and how hard it hits. */
  private void drawFacts(GuiGraphics graphics, EntityType<?> type) {
    MobKind kind = Bestiary.kind(type);
    if (
      kind == null || about(type).ordinal() < Knowledge.STUDIED.ordinal()
    ) return;
    int y = top - 2 + VIEW - 14;
    graphics.blitSprite(HEART, right + 5, y, 9, 9);
    drawNumber(graphics, kind.health, right + 16, y + 1);
    String damage = String.valueOf(Math.round(kind.damage));
    int x = right + JournalScreen.PAGE_WIDTH - 16 - font.width(damage);
    graphics.blitSprite(FallenCrowns.id("journal/blade"), x, y, 9, 9);
    drawNumber(graphics, kind.damage, x + 11, y + 1);
  }

  private void drawNumber(GuiGraphics graphics, double number, int x, int y) {
    graphics.drawString(
      font,
      String.valueOf(Math.round(number)),
      x,
      y,
      INK,
      false
    );
  }

  private void drawWords(GuiGraphics graphics, EntityType<?> type) {
    Knowledge about = about(type);
    int wins = Bestiary.wins(player(), type);
    center(graphics, name(type), right, top + VIEW + 2, INK);
    center(
      graphics,
      about == Knowledge.UNKNOWN
        ? text("journal.creatures.never")
        : text("journal.creatures.wins", wins),
      right,
      top + VIEW + 13,
      FADED
    );
    words.clear();
    if (about != Knowledge.UNKNOWN) {
      words.add(
        Component.translatable(
          "creature.fallencrowns." + EntityType.getKey(type).getPath()
        ),
        INK,
        0
      );
      if (Bestiary.kind(type) != null) addKnowledge(about, wins);
    }
    words.draw(
      graphics,
      right,
      top + WORDS_TOP,
      JournalScreen.PAGE_WIDTH,
      bottom - top - WORDS_TOP
    );
  }

  private void addKnowledge(Knowledge about, int wins) {
    if (about == Knowledge.MASTERED) {
      words.add(
        text("journal.creatures.mastered", Math.round(Bestiary.MASTERY * 100)),
        GREEN,
        0
      );
    } else {
      int next = Knowledge.values()[about.ordinal() + 1].wins;
      words.add(text("journal.creatures.next", next - wins), FADED, 0);
    }
  }

  @Override
  boolean click(double mouseX, double mouseY) {
    if (isOver(mouseX, mouseY, left, top - 1, GROUPS * GROUP, GROUP)) {
      group = (int) ((mouseX - left) / GROUP);
      chosen = null;
      words.toTop();
      JournalScreen.rustle();
      return true;
    }
    List<EntityType<?>> creatures = creatures();
    int row = (int) Math.floor((mouseY - top - LIST_TOP + 2) / ROW);
    if (
      !isOver(mouseX, mouseY, left, top, JournalScreen.PAGE_WIDTH, 200) ||
      row < 0 ||
      row >= creatures.size()
    ) return false;
    chosen = creatures.get(row);
    words.toTop();
    JournalScreen.rustle();
    return true;
  }

  @Override
  void scroll(double mouseX, double mouseY, double amount) {
    words.scroll(amount);
  }
}
