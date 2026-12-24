package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** What a boss leaves behind can't burn, blow up or rot away. */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
final class BossLoot {

  @SubscribeEvent(priority = EventPriority.HIGH)
  static void onDrops(LivingDropsEvent event) {
    if (
      !(event.getEntity() instanceof RealmMob mob) || !mob.kind().isBoss()
    ) return;
    for (ItemEntity drop : event.getDrops()) {
      drop.setInvulnerable(true);
      drop.setUnlimitedLifetime();
    }
  }

  private BossLoot() {}
}
