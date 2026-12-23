package com.nexolith.fallencrowns.quest;

import com.nexolith.fallencrowns.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** The five people of the town: they talk, trade and hand out quests. */
public class Townsfolk extends AbstractVillager implements GeoEntity {

  private static final int HOME_RANGE = 10;
  private static final int RESTOCK_TICKS = 24000;

  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);

  @Nullable
  private BlockPos home;

  public Townsfolk(EntityType<? extends Townsfolk> type, Level level) {
    super(type, level);
    setPersistenceRequired();
  }

  public static AttributeSupplier.Builder attributes() {
    return Mob.createMobAttributes()
      .add(Attributes.MAX_HEALTH, 40)
      .add(Attributes.MOVEMENT_SPEED, 0.5);
  }

  /** captain, blacksmith, innkeeper, merchant or scholar. */
  public String role() {
    return EntityType.getKey(getType()).getPath().substring("npc_".length());
  }

  private String work() {
    return switch (role()) {
      case "blacksmith" -> "work_hammer";
      case "innkeeper" -> "work_serve";
      case "scholar" -> "work_read";
      case "merchant" -> "work_haggle";
      default -> "salute";
    };
  }

  @Override
  protected void registerGoals() {
    goalSelector.addGoal(0, new FloatGoal(this));
    goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
    goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
    goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.5));
    goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.4));
    goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
    goalSelector.addGoal(7, new RandomLookAroundGoal(this));
  }

  @Override
  public void aiStep() {
    super.aiStep();
    if (level().isClientSide) return;
    if (home == null) home = blockPosition();
    if (tickCount % 100 == 1) restrictTo(home, HOME_RANGE);
    if (tickCount % RESTOCK_TICKS == 0) {
      getOffers().forEach(MerchantOffer::resetUses);
    }
    if (tickCount % 500 == 250 && !isTrading() && getNavigation().isDone()) {
      triggerAnim("main", work());
      if (role().equals("blacksmith")) {
        playSound(SoundEvents.ANVIL_USE, 0.4F, 1.2F);
      }
    }
  }

  @Override
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    if (hand == InteractionHand.OFF_HAND || !isAlive() || isTrading()) {
      return super.mobInteract(player, hand);
    }
    if (player instanceof ServerPlayer server) {
      getNavigation().stop();
      getLookControl().setLookAt(player);
      triggerAnim("main", "talk");
      playSound(SoundEvents.VILLAGER_AMBIENT, 1, getVoicePitch());
      Dialogue.open(server, this);
    }
    return InteractionResult.sidedSuccess(level().isClientSide);
  }

  void trade(ServerPlayer player) {
    if (isTrading() || getOffers().isEmpty()) return;
    setTradingPlayer(player);
    openTradingScreen(player, getDisplayName(), 1);
  }

  void nod() {
    triggerAnim("main", "nod");
  }

  // ---- what they sell ----

  @Override
  protected void updateTrades() {
    switch (role()) {
      case "captain" -> {
        sell("kingsteel_arrow", 16, "crown_coin", 3);
        sell("iron_shield", 1, "crown_coin", 5);
        sell("iron_greatsword", 1, "crown_coin", 7);
        sell("war_horn", 1, "crown_coin", 24);
        sell("crown_shard", 1, "crown_coin", 32);
      }
      case "blacksmith" -> {
        sell("common_whetstone", 3, "crown_coin", 3);
        sell("fine_whetstone", 2, "crown_coin", 6);
        sell("royal_forge", 1, "crown_coin", 20);
        sell("kingsteel_ingot", 4, "crown_coin", 6);
        sell("wayfarer_helmet", 1, "crown_coin", 4);
        sell("wayfarer_chestplate", 1, "crown_coin", 7);
        sell("wayfarer_leggings", 1, "crown_coin", 6);
        sell("wayfarer_boots", 1, "crown_coin", 4);
        buy("raw_kingsteel", 8, 3);
        buy("raw_cindersteel", 8, 4);
      }
      case "innkeeper" -> {
        sell("honey_bread", 3, "silver_coin", 5);
        sell("spiced_tea", 2, "silver_coin", 6);
        sell("hunters_stew", 2, "crown_coin", 2);
        sell("kings_roast", 1, "crown_coin", 5);
        sell("expedition_campfire", 1, "crown_coin", 6);
        buy("minecraft:wheat", 24, 1);
        buy("minecraft:beef", 12, 1);
      }
      case "merchant" -> {
        sell("crown_coin", 1, "silver_coin", 9);
        sell("silver_coin", 8, "crown_coin", 1);
        sell("travelers_rations", 4, "silver_coin", 4);
        sell("healing_flask", 2, "crown_coin", 3);
        sell("lockpick", 2, "crown_coin", 3);
        sell("fire_bomb", 4, "crown_coin", 3);
        sell("recall_scroll", 1, "crown_coin", 5);
        sell("compass_of_crowns", 1, "crown_coin", 14);
        buy("minecraft:emerald", 1, 1);
      }
      case "scholar" -> {
        sell("realm_map", 1, "crown_coin", 6);
        sell("quest_scroll", 1, "crown_coin", 3);
        sell("stamina_tonic", 2, "crown_coin", 3);
        sell("warding_potion", 1, "crown_coin", 4);
        sell("purifying_draught", 1, "crown_coin", 4);
        sell("awakening_dust", 1, "crown_coin", 9);
        sell("kingsteel_tome", 1, "crown_coin", 26);
        buy("spectral_essence", 4, 3);
        buy("wraith_silk", 3, 5);
      }
      default -> {
      }
    }
  }

  private void sell(String item, int count, String coin, int price) {
    offer(new ItemCost(ModItems.get(coin), price), item(item, count));
  }

  private void buy(String item, int count, int crowns) {
    offer(
      new ItemCost(item(item, 1).getItem(), count),
      item("crown_coin", crowns)
    );
  }

  private void offer(ItemCost cost, ItemStack result) {
    getOffers().add(new MerchantOffer(cost, result, 12, 2, 0));
  }

  private static ItemStack item(String name, int count) {
    return new ItemStack(
      name.contains(":")
        ? BuiltInRegistries.ITEM.get(ResourceLocation.parse(name))
        : ModItems.get(name),
      count
    );
  }

  @Override
  protected void rewardTradeXp(MerchantOffer offer) {}

  @Override
  public boolean showProgressBar() {
    return false;
  }

  @Nullable
  @Override
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return null;
  }

  @Override
  public boolean isInvulnerableTo(DamageSource source) {
    return (
      super.isInvulnerableTo(source) ||
      !(
        source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ||
        source.isCreativePlayer()
      )
    );
  }

  @Override
  public boolean removeWhenFarAway(double distance) {
    return false;
  }

  @Override
  protected SoundEvent getAmbientSound() {
    return null;
  }

  @Override
  public void addAdditionalSaveData(CompoundTag tag) {
    super.addAdditionalSaveData(tag);
    if (home != null) tag.putLong("Home", home.asLong());
  }

  @Override
  public void readAdditionalSaveData(CompoundTag tag) {
    super.readAdditionalSaveData(tag);
    if (tag.contains("Home")) home = BlockPos.of(tag.getLong("Home"));
  }

  // ---- animation ----

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    AnimationController<Townsfolk> main = new AnimationController<>(
      this,
      "main",
      5,
      state ->
        state.setAndContinue(
          RawAnimation.begin().thenLoop(
            walkAnimation.speed() > 0.1F ? "walk" : "idle"
          )
        )
    );
    for (String name : new String[] { "talk", "wave", "nod", work() }) {
      main.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
    }
    // The marks in the animation files are only notes.
    main.setCustomInstructionKeyframeHandler(mark -> {});
    controllers.add(main);
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
