package com.nexolith.fallencrowns.trinket;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.item.ModItems;
import com.nexolith.fallencrowns.loot.Bonus;
import com.nexolith.fallencrowns.loot.Gear;
import com.nexolith.fallencrowns.loot.LootQuality;
import com.nexolith.fallencrowns.loot.Quality;
import com.nexolith.fallencrowns.particle.ModParticles;
import com.nexolith.fallencrowns.power.Power;
import com.nexolith.fallencrowns.power.Powers;
import com.nexolith.fallencrowns.sound.ModSounds;
import com.nexolith.fallencrowns.world.age.WorldAge;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Nobody knows what's inside until somebody breaks the seal. */
public class SealedRelicItem extends Item {

  public SealedRelicItem(Properties properties) {
    super(properties);
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
    Level level,
    Player player,
    InteractionHand hand
  ) {
    ItemStack stack = player.getItemInHand(hand);
    if (player instanceof ServerPlayer finder) {
      open(finder);
      stack.consume(1, player);
      player.getCooldowns().addCooldown(this, 20);
    }
    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
  }

  private static void open(ServerPlayer player) {
    Realm realm = reach(player);
    List<Trinket> possible = Arrays.stream(Trinket.values())
      .filter(trinket -> trinket.realm == realm)
      .toList();
    Trinket trinket = possible.get(player.getRandom().nextInt(possible.size()));
    ItemStack found = new ItemStack(ModItems.get(trinket.id));
    LootQuality.improve(
      found,
      Quality.Source.TREASURE,
      Gear.percent(player, Bonus.FORTUNE),
      WorldAge.of(player.level()),
      player.getRandom()
    );
    player.displayClientMessage(found.getHoverName(), true);
    if (!player.getInventory().add(found)) player.drop(found, false);
    player
      .level()
      .playSound(
        null,
        player.blockPosition(),
        ModSounds.RELIC.get(),
        SoundSource.PLAYERS,
        1,
        1
      );
    player
      .serverLevel()
      .sendParticles(
        ModParticles.of(realm, "spark"),
        player.getX(),
        player.getEyeY() - 0.3,
        player.getZ(),
        24,
        0.4,
        0.3,
        0.4,
        0.05
      );
  }

  // Up to one realm past the last crown, like the hunts on a quest board.
  private static Realm reach(ServerPlayer player) {
    int reach = 1;
    for (Realm realm : Realm.values()) {
      if (Powers.of(player).has(Power.of(realm))) reach = realm.tier() + 1;
    }
    int most = Math.min(reach, Realm.values().length);
    return Realm.byIndex(player.getRandom().nextInt(most));
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    lines.add(
      Component.translatable("item.fallencrowns.sealed_relic.desc").withStyle(
        ChatFormatting.GRAY
      )
    );
  }
}
