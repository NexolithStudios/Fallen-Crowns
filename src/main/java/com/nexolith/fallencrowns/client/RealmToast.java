package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.net.ToastPayload;
import com.nexolith.fallencrowns.quest.Quest;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Crown claimed, realm cleared, horn sounded or quest updated. */
public class RealmToast implements Toast {

  private static final int SHOWN_FOR = 5000;

  private final ResourceLocation background;
  private final Component title;
  private final Component text;

  public RealmToast(ToastPayload payload) {
    background = FallenCrowns.id("toast/" + payload.kind());
    title = Component.translatable("toast.fallencrowns." + payload.kind());
    text = payload.kind().equals("quest_updated")
      ? Quest.byIndex(Integer.parseInt(payload.text())).title()
      : Component.translatable("realm.fallencrowns." + payload.text());
  }

  public RealmToast(String picture, Component title, Component text) {
    background = FallenCrowns.id("toast/" + picture);
    this.title = title;
    this.text = text;
  }

  @Override
  public Visibility render(
    GuiGraphics graphics,
    ToastComponent toasts,
    long shown
  ) {
    var font = toasts.getMinecraft().font;
    graphics.blitSprite(background, 0, 0, width(), height());
    graphics.drawString(font, title, 30, 7, 0xFFD76A, false);
    graphics.drawString(
      font,
      Language.getInstance().getVisualOrder(font.ellipsize(text, width() - 36)),
      30,
      18,
      0xFFFFFF,
      false
    );
    return shown >= SHOWN_FOR * toasts.getNotificationDisplayTimeMultiplier()
      ? Visibility.HIDE
      : Visibility.SHOW;
  }
}
