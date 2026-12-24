package com.nexolith.fallencrowns.quest;

import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.net.DialogueChoicePayload;
import com.nexolith.fallencrowns.net.DialoguePayload;
import com.nexolith.fallencrowns.net.DialoguePayload.Line;
import com.nexolith.fallencrowns.net.DialoguePayload.Topic;
import com.nexolith.fallencrowns.raid.Raids;
import com.nexolith.fallencrowns.raid.Town;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.story.Step;
import com.nexolith.fallencrowns.story.Tale;
import com.nexolith.fallencrowns.story.Tales;
import com.nexolith.fallencrowns.survival.Survival;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;

/** What the townsfolk have to say. */
public final class Dialogue {

  private static final double EARSHOT = 8;
  private static final int MAX_OFFERS = 2;
  private static final int RUMORS = 5; // for every person

  private static final int BED_PRICE = 3;
  private static final int RESTED_TICKS = 24000;
  private static final int MORNING = 1000;

  static void open(ServerPlayer player, Townsfolk folk) {
    if (!speak(player, folk)) menu(player, folk, words(folk, "hello"));
  }

  /** If a tale has waited for exactly this person, they start right away. */
  private static boolean speak(ServerPlayer player, Townsfolk folk) {
    for (ResourceLocation tale : Tales.waitingFor(player, folk.person())) {
      Step step = Tales.step(player, tale);
      if (step.say() == 0 || !Tales.isReady(player, step)) continue;
      int number = Tales.of(player).active().get(tale).step() + 1;
      String key = Tale.key(tale) + "." + number + ".say.";
      say(
        player,
        folk,
        lines(key, step.say()),
        List.of(
          new Topic("heard " + tale, answer(key, step.say()), Topic.STORY)
        )
      );
      return true;
    }
    return false;
  }

  private static List<Line> lines(String key, int count) {
    List<Line> lines = new ArrayList<>();
    for (int i = 1; i <= count; i++) {
      lines.add(new Line(Component.translatable(key + i), answer(key, i)));
    }
    return lines;
  }

  private static Component answer(String key, int line) {
    return Component.translatable(key + line + ".answer");
  }

  private static Component words(Townsfolk folk, String what, Object... more) {
    return Component.translatable(
      "dialogue.fallencrowns." + folk.person() + "." + what,
      more
    );
  }

  private static void say(
    ServerPlayer player,
    Townsfolk folk,
    List<Line> lines,
    List<Topic> topics
  ) {
    PacketDistributor.sendToPlayer(
      player,
      new DialoguePayload(folk.getId(), lines, topics)
    );
  }

  private static void end(ServerPlayer player, Townsfolk folk) {
    say(player, folk, List.of(), List.of());
  }

  // ---- everything you can ask them about ----

  private static void menu(
    ServerPlayer player,
    Townsfolk folk,
    Component text
  ) {
    say(
      player,
      folk,
      List.of(new Line(text, Component.empty())),
      topics(player, folk)
    );
  }

  private static List<Topic> topics(ServerPlayer player, Townsfolk folk) {
    List<Topic> topics = new ArrayList<>();
    String person = folk.person();
    for (ResourceLocation tale : Tales.waitingFor(player, person)) {
      topics.add(new Topic("remind " + tale, Tale.title(tale), Topic.STORY));
    }
    Tales.offers(player, person)
      .stream()
      .limit(MAX_OFFERS)
      .forEach(tale ->
        topics.add(new Topic("offer " + tale, Tale.title(tale), Topic.NEW))
      );
    Quest quest = quest(player, folk);
    if (quest != null) {
      boolean ready =
        Quests.isActive(player, quest) && Quests.isReady(player, quest);
      topics.add(
        new Topic("quest", quest.title(), ready ? Topic.DONE : Topic.PLAIN)
      );
    }
    if (folk.isTrader()) topics.add(topic("trade"));
    if (person.equals("innkeeper")) topics.add(topic("rest"));
    if (person.equals("captain") && canFight(player, folk)) {
      topics.add(topic("fight"));
    }
    topics.add(topic("rumor"));
    topics.add(topic("goodbye"));
    return topics;
  }

  private static Topic topic(String choice) {
    return new Topic(
      choice,
      Component.translatable("gui.fallencrowns.talk." + choice),
      Topic.PLAIN
    );
  }

  /** The everyday quest they have for this hero. Null for a hermit. */
  private static Quest quest(ServerPlayer player, Townsfolk folk) {
    return folk.person().equals(folk.role())
      ? Quests.next(player, folk.role())
      : null;
  }

  public static void onChoice(
    ServerPlayer player,
    DialogueChoicePayload payload
  ) {
    if (
      !(player.level().getEntity(payload.entityId()) instanceof
        Townsfolk folk) ||
      folk.distanceTo(player) > EARSHOT
    ) return;
    String[] choice = payload.choice().split(" ", 2);
    if (choice.length == 2) {
      ResourceLocation tale = ResourceLocation.tryParse(choice[1]);
      if (tale != null) onTale(player, folk, choice[0], tale);
      return;
    }
    switch (choice[0]) {
      case "quest" -> onQuest(player, folk);
      case "accept" -> {
        Quest quest = quest(player, folk);
        if (quest != null && Quests.accept(player, quest)) folk.nod();
        end(player, folk);
      }
      case "trade" -> {
        end(player, folk);
        if (folk.isTrader()) folk.trade(player);
      }
      case "rest" -> {
        if (!folk.person().equals("innkeeper")) return;
        folk.nod();
        menu(player, folk, words(folk, rest(player) ? "rested" : "poor"));
      }
      case "fight" -> {
        if (!canFight(player, folk)) return;
        Town town = Town.at(player.serverLevel(), folk.blockPosition());
        Raids.start(player.serverLevel(), town, player);
        folk.nod();
        menu(player, folk, words(folk, "raid"));
      }
      case "rumor" -> menu(
        player,
        folk,
        words(folk, "rumor." + (1 + player.getRandom().nextInt(RUMORS)))
      );
      default -> end(player, folk);
    }
  }

  private static void onTale(
    ServerPlayer player,
    Townsfolk folk,
    String choice,
    ResourceLocation id
  ) {
    boolean waits = Tales.waitingFor(player, folk.person()).contains(id);
    boolean offers = Tales.offers(player, folk.person()).contains(id);
    switch (choice) {
      case "heard" -> {
        if (!waits) return;
        Tales.heard(player, id);
        folk.nod();
        if (!speak(player, folk)) end(player, folk);
      }
      case "remind" -> {
        if (!waits) return;
        int step = Tales.of(player).active().get(id).step();
        menu(player, folk, Tale.goal(id, step));
      }
      case "offer" -> {
        if (!offers) return;
        String key = Tale.key(id) + ".offer.";
        int count = Tales.all(player.level()).get(id).offer();
        say(
          player,
          folk,
          lines(key, count),
          List.of(
            new Topic("begin " + id, answer(key, count), Topic.NEW),
            topic("later")
          )
        );
      }
      case "begin" -> {
        if (!offers) return;
        Tales.begin(player, id);
        folk.nod();
        end(player, folk);
      }
      default -> {
      }
    }
  }

  private static void onQuest(ServerPlayer player, Townsfolk folk) {
    Quest quest = quest(player, folk);
    if (quest == null) return;
    if (!Quests.isActive(player, quest)) {
      say(
        player,
        folk,
        List.of(
          new Line(words(folk, "offer", quest.description()), Component.empty())
        ),
        List.of(topic("accept"), topic("later"))
      );
    } else if (Quests.finish(player, quest)) {
      folk.nod();
      menu(player, folk, words(folk, "thanks"));
    } else {
      menu(player, folk, words(folk, "waiting", quest.title()));
    }
  }

  // ---- a bed and a battle ----

  /** The captain calls the enemy if the town is ready. */
  private static boolean canFight(ServerPlayer player, Townsfolk folk) {
    if (!folk.person().equals("captain")) return false;
    ServerLevel level = player.serverLevel();
    Town town = Town.at(level, folk.blockPosition());
    return town != null && Raids.canStart(level, town);
  }

  /** Healthy, well fed and full of ideas. You also wake up here from now on. */
  private static boolean rest(ServerPlayer player) {
    Item coin = ModItems.get("silver_coin");
    if (player.getInventory().countItem(coin) < BED_PRICE) return false;
    player
      .getInventory()
      .clearOrCountMatchingItems(
        stack -> stack.is(coin),
        BED_PRICE,
        player.inventoryMenu.getCraftSlots()
      );
    player.heal(player.getMaxHealth());
    player.getFoodData().eat(8, 0.6F);
    Survival.recover(player);
    player.addEffect(new MobEffectInstance(ModEffects.RESTED, RESTED_TICKS));
    player.addEffect(
      new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false)
    );
    ServerLevel level = player.serverLevel();
    player.setRespawnPosition(
      level.dimension(),
      player.blockPosition(),
      player.getYRot(),
      true,
      true
    );
    player.playNotifySound(ModSounds.INN.get(), SoundSource.MUSIC, 1, 1);
    Tales.deed(player, "rest");
    // Whoever travels alone sleeps until the sun is up.
    if (level.isNight() && level.players().size() == 1) {
      long day = level.getDayTime() / 24000 + 1;
      level.setDayTime(day * 24000 + MORNING);
    }
    return true;
  }

  private Dialogue() {}
}
