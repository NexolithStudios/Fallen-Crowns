package com.nexolith.fallencrowns.client;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.combat.Move;
import com.nexolith.fallencrowns.combat.Swing;
import com.nexolith.fallencrowns.item.TomeItem;
import com.nexolith.fallencrowns.item.WeaponItem;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.animation.PlayerRawAnimationBuilder;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

/** One layer for everything: moves play once, then the stance comes back. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID, value = Dist.CLIENT)
public final class PlayerAnimations {

  private static final ResourceLocation LAYER = FallenCrowns.id("combat");
  private static final Map<AbstractClientPlayer, State> STATES =
    new WeakHashMap<>();

  /** Has to run inside FMLClientSetupEvent.enqueueWork. */
  public static void register() {
    PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
      LAYER,
      1500,
      player -> {
        PlayerAnimationController controller = new PlayerAnimationController(
          player,
          (c, state, setter) -> PlayState.STOP
        );
        controller.setFirstPersonModeHandler(c ->
          state(player).firstPerson
            ? FirstPersonMode.THIRD_PERSON_MODEL
            : FirstPersonMode.NONE
        );
        controller.setFirstPersonConfiguration(
          new FirstPersonConfiguration(true, true, true, true)
        );
        return controller;
      }
    );
  }

  public static void play(
    AbstractClientPlayer player,
    String name,
    int ticks,
    boolean firstPerson
  ) {
    State state = state(player);
    state.moveTicks = ticks;
    state.stance = null;
    state.firstPerson = firstPerson;
    fadeTo(player, name, 2);
  }

  @SubscribeEvent
  static void onTick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null || mc.isPaused()) return;

    for (AbstractClientPlayer player : mc.level.players()) {
      State state = state(player);
      if (state.moveTicks > 0 && --state.moveTicks > 0) continue;

      state.firstPerson = Swing.active(player) != Move.NONE;
      String stance = stance(player);
      if (Objects.equals(stance, state.stance)) continue;
      state.stance = stance;
      fadeTo(player, stance, 4);
    }
  }

  @Nullable
  private static String stance(AbstractClientPlayer player) {
    Move move = Swing.active(player);
    if (move.isCharge() && !move.animation.isEmpty()) return move.animation;
    if (
      player.getPose() != Pose.STANDING ||
      player.isPassenger() ||
      player.isUsingItem()
    ) return null;

    Item item = player.getMainHandItem().getItem();
    if (item instanceof TomeItem) return "tome_idle";
    if (!(item instanceof WeaponItem weapon)) return null;
    boolean walking = player.walkAnimation.speed() > 0.15F;
    return switch (weapon.type) {
      case GREATSWORD, BATTLEAXE, WARHAMMER, SCYTHE -> walking
        ? "greatsword_walk"
        : "greatsword_idle";
      case SPEAR -> walking ? null : "spear_idle";
      case SWORD, DAGGER -> null;
    };
  }

  private static void fadeTo(
    AbstractClientPlayer player,
    @Nullable String name,
    int fadeTicks
  ) {
    if (
      !(PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER) instanceof
        PlayerAnimationController controller)
    ) return;

    AbstractFadeModifier fade = AbstractFadeModifier.standardFadeIn(
      fadeTicks,
      EasingType.EASE_IN_OUT_SINE
    );
    if (name == null) {
      controller.replaceAnimationWithFade(fade, (RawAnimation) null);
      controller.stopTriggeredAnimation();
    } else {
      controller.replaceAnimationWithFade(
        fade,
        PlayerRawAnimationBuilder.begin()
          .thenPlay(FallenCrowns.id(name))
          .build()
      );
    }
  }

  private static State state(AbstractClientPlayer player) {
    return STATES.computeIfAbsent(player, p -> new State());
  }

  private static final class State {

    private String stance;
    private int moveTicks;
    private boolean firstPerson;
  }

  private PlayerAnimations() {}
}
