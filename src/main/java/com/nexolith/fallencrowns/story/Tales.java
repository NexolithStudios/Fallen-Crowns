package com.nexolith.fallencrowns.story;

import com.nexolith.fallencrowns.FallenCrowns;
import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.entity.MobKind;
import com.nexolith.fallencrowns.entity.RealmMob;
import com.nexolith.fallencrowns.net.StorybookPayload;
import com.nexolith.fallencrowns.net.TalePayload;
import com.nexolith.fallencrowns.power.Power;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.skill.Heroes;
import com.nexolith.fallencrowns.story.Journal.Progress;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Moves every hero through their story and their side quests. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
public final class Tales {

  private static final int CHECK_EVERY = 20;
  private static final double SHARE_RANGE = 48;
  private static final int PAGE_XP = 25;

  /** Every realm left three pages behind. The ruler carries the last one. */
  public static final int PAGES = 3;

  public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
    DeferredRegister.create(
      NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
      FallenCrowns.MOD_ID
    );

  private static final DeferredHolder<
    AttachmentType<?>,
    AttachmentType<Journal>
  > JOURNAL = ATTACHMENTS.register("journal", () ->
    AttachmentType.builder(() -> Journal.EMPTY)
      .serialize(Journal.CODEC)
      .copyOnDeath()
      .sync(
        (holder, viewer) -> holder == viewer,
        ByteBufCodecs.fromCodec(Journal.CODEC)
      )
      .build()
  );

  static {
    Bestiary.init();
    Guide.init();
  }

  public static Journal of(Player player) {
    return player.getData(JOURNAL);
  }

  private static void set(ServerPlayer player, Journal journal) {
    player.setData(JOURNAL, journal);
  }

  public static Registry<Tale> all(Level level) {
    return level.registryAccess().registryOrThrow(Tale.REGISTRY);
  }

  // ---- what both sides want to know ----

  /** Not begun yet, but it could. */
  public static boolean isOpen(Player player, ResourceLocation id, Tale tale) {
    Journal journal = of(player);
    return (
      !journal.active().containsKey(id) &&
      !journal.done().contains(id) &&
      journal.done().containsAll(tale.after().stream().toList()) &&
      Heroes.of(player).level() >= tale.level()
    );
  }

  /** The side quests somebody could tell this hero about. */
  public static List<ResourceLocation> offers(Player player, String person) {
    return all(player.level())
      .entrySet()
      .stream()
      .filter(entry -> entry.getValue().giver().equals(person))
      .filter(entry ->
        isOpen(player, entry.getKey().location(), entry.getValue())
      )
      .map(entry -> entry.getKey().location())
      .sorted()
      .toList();
  }

  /** The step a hero is at, or null if they are not in that tale. */
  public static Step step(Player player, ResourceLocation id) {
    Progress progress = of(player).active().get(id);
    Tale tale = all(player.level()).get(id);
    return progress == null ||
      tale == null ||
      progress.step() >= tale.steps().size()
      ? null
      : tale.steps().get(progress.step());
  }

  /** The tales that wait for a word with this person, the story first. */
  public static List<ResourceLocation> waitingFor(
    Player player,
    String person
  ) {
    Registry<Tale> tales = all(player.level());
    return of(player)
      .active()
      .keySet()
      .stream()
      .filter(id -> {
        Step step = step(player, id);
        return step != null && step.isSpeech() && step.who().equals(person);
      })
      .sorted(
        Comparator.comparing(
          (ResourceLocation id) -> !tales.get(id).isStory()
        ).thenComparing(Comparator.naturalOrder())
      )
      .toList();
  }

  /** Whether the hero has what that person wants. */
  public static boolean isReady(Player player, Step step) {
    return (
      step.goal() != Goal.BRING ||
      player.getInventory().countItem(item(step)) >= step.count()
    );
  }

  public static Item item(Step step) {
    return BuiltInRegistries.ITEM.get(ResourceLocation.parse(step.what()));
  }

  // ---- step by step ----

  @SubscribeEvent
  static void onPlayerTick(PlayerTickEvent.Post event) {
    if (
      !(event.getEntity() instanceof ServerPlayer player) ||
      (player.tickCount + player.getId()) % CHECK_EVERY != 0 ||
      !player.isAlive()
    ) return;
    all(player.level())
      .entrySet()
      .forEach(entry -> {
        ResourceLocation id = entry.getKey().location();
        if (
          entry.getValue().isStory() && isOpen(player, id, entry.getValue())
        ) {
          begin(player, id);
        }
      });
    List.copyOf(of(player).active().keySet()).forEach(id -> check(player, id));
    Guide.follow(player);
  }

  public static void begin(ServerPlayer player, ResourceLocation id) {
    Tale tale = all(player.level()).get(id);
    if (tale == null || !isOpen(player, id, tale)) return;
    Journal journal = of(player).with(id, 0, 0);
    if (tale.isStory() || journal.tracked().isEmpty()) {
      journal = journal.track(Optional.of(id));
    }
    set(player, journal);
    tell(player, id, TalePayload.BEGUN);
    tale.opening().ifPresent(book -> show(player, book));
    check(player, id);
  }

  /** Some steps are over without a sound, others only end in a conversation. */
  private static void check(ServerPlayer player, ResourceLocation id) {
    Tale tale = all(player.level()).get(id);
    Step step = step(player, id);
    if (step == null) {
      // The data pack it came from is gone.
      set(player, of(player).without(id));
      return;
    }
    if (step.isSpeech()) return;
    Progress progress = of(player).active().get(id);
    int count = isOvertaken(player, tale, progress.step())
      ? step.count()
      : measure(player, tale, step, progress.count());
    count = Math.min(count, step.count());
    if (count != progress.count()) {
      set(player, of(player).with(id, progress.step(), count));
    }
    if (count >= step.count()) complete(player, id);
  }

  private static int measure(
    ServerPlayer player,
    Tale tale,
    Step step,
    int counted
  ) {
    return switch (step.goal()) {
      case VISIT -> step.at().filter(of(player).places()::contains).isPresent()
        ? step.count()
        : 0;
      case CROWN -> Powers.of(player).has(Power.of(realm(step)))
        ? step.count()
        : 0;
      case OWN -> player.getInventory().countItem(item(step));
      case KNOW -> Bestiary.known(player);
      case PAGES -> of(player).pages().size();
      // The story doesn't ask for things twice, side quests do.
      case SLAY -> tale.isStory()
        ? Math.max(counted, wins(player, step.what()))
        : counted;
      case DEED -> tale.isStory() && isDone(player, step.what())
        ? step.count()
        : counted;
      default -> counted;
    };
  }

  private static Realm realm(Step step) {
    for (Realm realm : Realm.values()) {
      if (realm.id.equals(step.what())) return realm;
    }
    throw new IllegalArgumentException("No realm is called " + step.what());
  }

  // Whoever went ahead and already has the crown doesn't have to go back for
  // everything before it.
  private static boolean isOvertaken(ServerPlayer player, Tale tale, int now) {
    if (!tale.isStory()) return false;
    for (Step later : tale.steps().subList(now + 1, tale.steps().size())) {
      if (later.isSpeech()) return false;
      if (
        (later.goal() == Goal.CROWN || later.goal() == Goal.DEED) &&
        measure(player, tale, later, 0) >= later.count()
      ) return true;
    }
    return false;
  }

  private static boolean isDone(ServerPlayer player, String advancement) {
    AdvancementHolder holder = player.server
      .getAdvancements()
      .get(FallenCrowns.id(advancement));
    return (
      holder != null &&
      player.getAdvancements().getOrStartProgress(holder).isDone()
    );
  }

  private static int wins(Player player, String what) {
    return BuiltInRegistries.ENTITY_TYPE.stream()
      .filter(type -> matches(type, what))
      .mapToInt(type -> Bestiary.wins(player, type))
      .sum();
  }

  private static boolean matches(EntityType<?> type, String what) {
    return what.startsWith("#")
      ? type.is(
          TagKey.create(
            Registries.ENTITY_TYPE,
            ResourceLocation.parse(what.substring(1))
          )
        )
      : EntityType.getKey(type).equals(ResourceLocation.parse(what));
  }

  private static void complete(ServerPlayer player, ResourceLocation id) {
    Tale tale = all(player.level()).get(id);
    int now = of(player).active().get(id).step();
    Step step = tale.steps().get(now);
    step.gives().forEach(item -> give(player, item));
    if (!step.page().isEmpty()) find(player, step.page());
    if (now + 1 < tale.steps().size()) {
      set(player, of(player).with(id, now + 1, 0));
      tell(player, id, now);
      Step next = tale.steps().get(now + 1);
      if (next.isSpeech()) {
        next.at().ifPresent(place -> Guide.forget(player, place));
      }
      check(player, id);
      return;
    }
    set(player, of(player).finish(id));
    tale.rewards().forEach(item -> give(player, item));
    Heroes.addXp(player, tale.xp());
    tell(player, id, TalePayload.DONE);
    tale.closing().ifPresent(book -> show(player, book));
  }

  private static void give(ServerPlayer player, ItemStack item) {
    ItemStack gift = item.copy();
    if (!player.getInventory().add(gift)) player.drop(gift, false);
  }

  private static void tell(ServerPlayer player, ResourceLocation id, int what) {
    PacketDistributor.sendToPlayer(player, new TalePayload(id, what));
  }

  private static void show(ServerPlayer player, String book) {
    PacketDistributor.sendToPlayer(player, new StorybookPayload(book));
  }

  // ---- what happens in the world ----

  /** The hero listened to the end. */
  public static void heard(ServerPlayer player, ResourceLocation id) {
    Step step = step(player, id);
    if (step == null || !step.isSpeech() || !isReady(player, step)) return;
    if (step.goal() == Goal.BRING) {
      Item item = item(step);
      player
        .getInventory()
        .clearOrCountMatchingItems(
          stack -> stack.is(item),
          step.count(),
          player.inventoryMenu.getCraftSlots()
        );
    }
    complete(player, id);
  }

  /** The hero did something that only the rest of the mod knows about. */
  public static void deed(ServerPlayer player, String deed) {
    count(player, step -> step.goal() == Goal.DEED && step.what().equals(deed));
  }

  public static void visit(ServerPlayer player, ResourceLocation place) {
    if (of(player).places().contains(place)) return;
    set(player, of(player).visit(place));
    List.copyOf(of(player).active().keySet()).forEach(id -> check(player, id));
  }

  private static void count(ServerPlayer player, Predicate<Step> counts) {
    for (ResourceLocation id : List.copyOf(of(player).active().keySet())) {
      Step step = step(player, id);
      if (step == null || !counts.test(step)) continue;
      Progress progress = of(player).active().get(id);
      set(player, of(player).with(id, progress.step(), progress.count() + 1));
      check(player, id);
    }
  }

  // Everybody who was there has something to write down.
  @SubscribeEvent
  static void onDeath(LivingDeathEvent event) {
    LivingEntity body = event.getEntity();
    if (
      body.level().isClientSide ||
      body instanceof Player ||
      !(body.getKillCredit() instanceof ServerPlayer)
    ) return;
    for (Player near : List.copyOf(body.level().players())) {
      if (
        near instanceof ServerPlayer player &&
        !player.isSpectator() &&
        player.distanceTo(body) <= SHARE_RANGE
      ) won(player, body);
    }
  }

  private static void won(ServerPlayer player, LivingEntity body) {
    EntityType<?> type = body.getType();
    if (body instanceof RealmMob mob) {
      Bestiary.win(player, type);
      if (
        mob.kind().rank == MobKind.Rank.BOSS &&
        mob.kind().realm.boss.equals(mob.kind().id)
      ) {
        find(player, mob.kind().realm.id + "_" + PAGES);
      }
    }
    count(
      player,
      step -> step.goal() == Goal.SLAY && matches(type, step.what())
    );
  }

  /** Dragons and other mounts: there is no need to fight them to know them. */
  public static void meet(ServerPlayer player, EntityType<?> type) {
    if (Bestiary.wins(player, type) == 0) Bestiary.win(player, type);
  }

  /** False if the hero has read it already. */
  public static boolean find(ServerPlayer player, String page) {
    if (of(player).pages().contains(page)) return false;
    set(player, of(player).find(page));
    Heroes.addXp(player, PAGE_XP);
    PacketDistributor.sendToPlayer(
      player,
      new TalePayload(FallenCrowns.id(page), TalePayload.PAGE)
    );
    return true;
  }

  /** The hero chose another tale to follow, or none. */
  public static void track(
    ServerPlayer player,
    Optional<ResourceLocation> tale
  ) {
    if (
      tale.isPresent() && !of(player).active().containsKey(tale.get())
    ) return;
    set(player, of(player).track(tale));
    Guide.follow(player);
  }

  // ---- for testers ----

  /** One step further in the tale that the hero follows. */
  static int skip(ServerPlayer player) {
    ResourceLocation id = of(player).tracked().orElse(null);
    if (id == null || step(player, id) == null) return 0;
    complete(player, id);
    return 1;
  }

  /** An empty journal. The story begins again by itself. */
  static int reset(ServerPlayer player) {
    set(player, Journal.EMPTY);
    return 1;
  }

  private Tales() {}
}
