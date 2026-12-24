package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.client.screen.PowerScreen;
import com.nexolith.fallencrowns.client.screen.SkillScreen;
import com.nexolith.fallencrowns.client.screen.journal.JournalScreen;
import com.nexolith.fallencrowns.net.OpenHeroPayload;
import com.nexolith.fallencrowns.net.PowerPayload;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class Keys {

  public static final List<KeyMapping> POWERS = List.of(
    key("power_1", GLFW.GLFW_KEY_Z),
    key("power_2", GLFW.GLFW_KEY_X),
    key("power_3", GLFW.GLFW_KEY_C),
    key("power_4", GLFW.GLFW_KEY_V)
  );
  static final KeyMapping SKILLS = key("skills", GLFW.GLFW_KEY_H);
  private static final KeyMapping HERO = key("hero", GLFW.GLFW_KEY_I);
  private static final KeyMapping POWER_SCREEN = key("powers", GLFW.GLFW_KEY_K);
  private static final KeyMapping QUEST_LOG = key("quests", GLFW.GLFW_KEY_J);

  private static KeyMapping key(String name, int key) {
    return new KeyMapping(
      "key.fallencrowns." + name,
      key,
      "key.categories.fallencrowns"
    );
  }

  public static void register(RegisterKeyMappingsEvent event) {
    event.register(DodgeClient.KEY);
    POWERS.forEach(event::register);
    event.register(SKILLS);
    event.register(HERO);
    event.register(POWER_SCREEN);
    event.register(QUEST_LOG);
    MountClient.registerKeys(event);
  }

  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null) return;
    for (int slot = 0; slot < POWERS.size(); slot++) {
      while (POWERS.get(slot).consumeClick()) {
        PacketDistributor.sendToServer(
          new PowerPayload(slot, PowerPayload.USE)
        );
      }
    }
    while (HERO.consumeClick()) {
      PacketDistributor.sendToServer(new OpenHeroPayload());
    }
    while (SKILLS.consumeClick()) mc.setScreen(new SkillScreen());
    while (POWER_SCREEN.consumeClick()) mc.setScreen(new PowerScreen());
    while (QUEST_LOG.consumeClick()) mc.setScreen(new JournalScreen());
  }

  private Keys() {}
}
