package com.nexolith.fallencrowns.item;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.magic.Casting;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.magic.SpellEntity;
import com.nexolith.fallencrowns.skill.Skill;
import com.nexolith.fallencrowns.skill.SkillEffects;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Right click shoots, sneaking and right clicking hits everything around. */
public class StaffItem extends GeoMagicItem {

  private static final int BOLT_COOLDOWN = 18;
  private static final int AREA_COOLDOWN = 110;

  public StaffItem(Realm realm, Properties properties) {
    super(realm, properties.durability(300 + realm.tier() * 80));
  }

  @Override
  public InteractionResultHolder<ItemStack> use(
    Level level,
    Player player,
    InteractionHand hand
  ) {
    ItemStack stack = player.getItemInHand(hand);
    if (!(player instanceof ServerPlayer caster)) {
      return InteractionResultHolder.consume(stack);
    }

    boolean area = player.isShiftKeyDown();
    boolean started = area
      ? Casting.begin(caster, "staff_cast_area", 26, 16, this::shake)
      : Casting.begin(caster, "staff_cast_bolt", 16, 8, this::shoot);
    if (!started) return InteractionResultHolder.pass(stack);

    playCast(caster, stack);
    stack.hurtAndBreak(area ? 3 : 1, player, LivingEntity.getSlotForHand(hand));
    player
      .getCooldowns()
      .addCooldown(
        this,
        SkillEffects.recharge(player, area ? AREA_COOLDOWN : BOLT_COOLDOWN)
      );
    return InteractionResultHolder.consume(stack);
  }

  private void shoot(ServerPlayer player) {
    Spell bolt = Spell.bolt(realm);
    Vec3 look = player.getLookAngle();
    SpellEntity.shoot(bolt, realm, player, look, bolt.damage);
    if (SkillEffects.isLucky(player, Skill.TWIN_BOLT)) {
      SpellEntity.shoot(bolt, realm, player, look.yRot(0.09F), bolt.damage);
    }
  }

  // Eight bolts of the realm in every direction.
  private void shake(ServerPlayer player) {
    SpellEntity.show(Spell.SHOCKWAVE, realm, player, player.position());
    Spell bolt = Spell.bolt(realm);
    for (int i = 0; i < 8; i++) {
      SpellEntity.shoot(
        bolt,
        realm,
        player,
        Vec3.directionFromRotation(0, player.getYRot() + i * 45),
        bolt.damage * 0.8F
      );
    }
  }

  @Override
  public void appendHoverText(
    ItemStack stack,
    TooltipContext context,
    List<Component> lines,
    TooltipFlag flag
  ) {
    lines.add(
      Component.translatable(
        "spell.fallencrowns." + Spell.bolt(realm).id
      ).withColor(realm.color)
    );
    lines.add(
      Component.translatable("tooltip.fallencrowns.staff").withStyle(
        ChatFormatting.GRAY
      )
    );
  }
}
