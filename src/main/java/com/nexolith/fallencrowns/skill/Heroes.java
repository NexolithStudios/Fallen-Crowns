package com.nexolith.fallencrowns.skill;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.loot.Bonus;
import com.nexolith.fallencrowns.loot.Gear;
import com.nexolith.fallencrowns.net.SkillPayload;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.story.Tales;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Levels up players and lets them spend their points. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Heroes {

  /** Coins for taking back every point. */
  public static final int RESET_PRICE = 10;

  private static final int LEVELS_PER_HEALTH = 5;

  private static final float RESTED = 0.2F; // more experience after a good night

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Hero>
  > HERO = ATTACHMENTS.register("hero", () ->
    AttachmentType.builder(() -> Hero.NEW)
      .serialize(Hero.CODEC)
      .copyOnDeath()
      .sync(Hero.STREAM_CODEC)
      .build()
  );

  public static Hero of(Player player) {
    return player.getData(HERO);
  }

  public static boolean has(Player player, Skill skill) {
    return of(player).rank(skill) > 0;
  }

  /** What all ranks of a skill give together. */
  public static int bonus(Player player, Skill skill) {
    return of(player).rank(skill) * skill.amount;
  }

  /** The same for skills that are described in percent. */
  public static float percent(Player player, Skill skill) {
    return bonus(player, skill) / 100F;
  }

  static void set(ServerPlayer player, Hero hero) {
    player.setData(HERO, hero);
    applyAttributes(player);
  }

  public static void addXp(ServerPlayer player, int amount) {
    Hero hero = of(player);
    if (hero.level() >= Hero.MAX_LEVEL || amount <= 0) return;
    float wisdom = Gear.percent(player, Bonus.WISDOM);
    if (player.hasEffect(ModEffects.RESTED)) wisdom += RESTED;
    Hero after = hero.gain(Math.round(amount * (1 + wisdom)));
    set(player, after);
    if (after.level() > hero.level()) celebrate(player);
    if (after.level() == Hero.MAX_LEVEL) award(player, "level_50");
  }

  /** For the advancements that the game can't find out by itself. */
  public static void award(ServerPlayer player, String advancement) {
    AdvancementHolder holder = player.server
      .getAdvancements()
      .get(FallenCrowns.id(advancement));
    if (holder != null) player.getAdvancements().award(holder, "done");
    Tales.deed(player, advancement);
  }

  private static void celebrate(ServerPlayer player) {
    player.heal(player.getMaxHealth());
    ParticleOptions spark = ModParticles.of(Realm.HOLD, "spark");
    for (int i = 0; i < 48; i++) {
      double turn = (i * Math.PI) / 8;
      player
        .serverLevel()
        .sendParticles(
          spark,
          player.getX() + Math.cos(turn) * 0.9,
          player.getY() + i * 0.045,
          player.getZ() + Math.sin(turn) * 0.9,
          1,
          0,
          0,
          0,
          0
        );
    }
  }

  /** The skill screen: learn this, or take everything back. */
  public static void onRequest(ServerPlayer player, SkillPayload payload) {
    if (payload.skill() == SkillPayload.RESET) {
      reset(player);
      return;
    }
    if (payload.skill() < 0 || payload.skill() >= Skill.values().length) return;
    Skill skill = Skill.values()[payload.skill()];
    if (!of(player).canLearn(skill)) return;

    set(player, of(player).learn(skill));
    award(player, "first_skill");
    if (skill.art != null) {
      Powers.learn(player, skill.art);
      award(player, "first_art");
    }
  }

  private static void reset(ServerPlayer player) {
    if (of(player).ranks().isEmpty()) return;
    if (!player.isCreative()) {
      if (
        player.getInventory().countItem(ModItems.get("crown_coin")) <
        RESET_PRICE
      ) return;
      player
        .getInventory()
        .clearOrCountMatchingItems(
          stack -> stack.is(ModItems.get("crown_coin")),
          RESET_PRICE,
          player.inventoryMenu.getCraftSlots()
        );
    }
    forget(player);
    play(player, SoundEvents.GRINDSTONE_USE, 1);
  }

  private static void forget(ServerPlayer player) {
    set(player, of(player).forgetAll());
    Powers.forgetArts(player);
  }

  private static void play(ServerPlayer player, SoundEvent sound, float pitch) {
    player
      .level()
      .playSound(
        null,
        player.blockPosition(),
        sound,
        SoundSource.PLAYERS,
        1,
        pitch
      );
  }

  // ---- what makes the player itself stronger ----

  private static void applyAttributes(ServerPlayer player) {
    Hero hero = of(player);
    put(
      player,
      Attributes.MAX_HEALTH,
      hero.level() / LEVELS_PER_HEALTH + bonus(player, Skill.VIGOR),
      Operation.ADD_VALUE
    );
    put(
      player,
      Attributes.KNOCKBACK_RESISTANCE,
      percent(player, Skill.STEADFAST),
      Operation.ADD_VALUE
    );
    put(
      player,
      Attributes.MOVEMENT_SPEED,
      percent(player, Skill.LIGHT_FEET),
      Operation.ADD_MULTIPLIED_BASE
    );
    put(
      player,
      Attributes.BLOCK_BREAK_SPEED,
      percent(player, Skill.MINER),
      Operation.ADD_MULTIPLIED_BASE
    );
    put(
      player,
      Attributes.FALL_DAMAGE_MULTIPLIER,
      -percent(player, Skill.FEATHER_FEET),
      Operation.ADD_MULTIPLIED_BASE
    );
    player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
  }

  private static void put(
    ServerPlayer player,
    Holder<Attribute> attribute,
    double amount,
    Operation operation
  ) {
    // Saved with the player, or logging in would cut off the extra health.
    player
      .getAttribute(attribute)
      .addOrReplacePermanentModifier(
        new AttributeModifier(FallenCrowns.id("skills"), amount, operation)
      );
  }

  @SubscribeEvent
  static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      applyAttributes(player);
    }
  }

  @SubscribeEvent
  static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
    if (event.getEntity() instanceof ServerPlayer player) {
      applyAttributes(player);
      if (!event.isEndConquered()) player.setHealth(player.getMaxHealth());
    }
  }

  // /fallencrowns level 20 is for testing. It gives all points back.
  @SubscribeEvent
  static void onCommands(RegisterCommandsEvent event) {
    event.getDispatcher().register(
      Commands.literal(FallenCrowns.MOD_ID)
        .requires(source -> source.hasPermission(2))
        .then(
          Commands.literal("level").then(
            Commands.argument(
              "level",
              IntegerArgumentType.integer(1, Hero.MAX_LEVEL)
            ).executes(context -> {
              ServerPlayer player = context.getSource().getPlayerOrException();
              forget(player);
              int level = IntegerArgumentType.getInteger(context, "level");
              set(player, of(player).at(level, 0));
              return level;
            })
          )
        )
    );
  }

  private Heroes() {}
}
