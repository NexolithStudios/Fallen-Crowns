package com.nexolith.fallencrowns.entity;

import com.nexolith.fallencrowns.Realm;
import com.nexolith.fallencrowns.effect.ModEffects;
import com.nexolith.fallencrowns.entity.MobKind.Movement;
import com.nexolith.fallencrowns.entity.MobKind.Rank;
import com.nexolith.fallencrowns.magic.Spell;
import com.nexolith.fallencrowns.sound.Voice;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.effect.MobEffects;

/**
 * All 45 creatures. First line: size, health, damage, speed, armor.
 * Attacks: animation, length, distance from and to, how often, cooldown,
 * then what happens on which tick.
 */
public final class MobKinds {

  private static final Map<String, MobKind> ALL = new LinkedHashMap<>();

  /** The First King calls a realm whenever it is time, not by chance. */
  static final Attack CALL_REALM = new Attack(
    "call_realm",
    52,
    0,
    0,
    0,
    0,
    false,
    List.of(new Attack.Step(34, 34, 1, mob -> ((FirstKing) mob).call()))
  );

  /** What each boss plays when it gets angry at half health. */
  static final Map<String, Attack> ENRAGE = new HashMap<>();

  // prettier-ignore
  static {
    add("hold_soldier", Realm.HOLD, Rank.MOB, Movement.WALK, 0.6F, 2.35F, 28, 4.9, 0.25, 2)
      .moves("walk", 1.01, "run", 2.62)
      .lasts(44, 30)
      .also("spawn")
      .attack("attack_slash", 21, 0, 3.2, 10, 0).hit(10, 2.9, 130, 1)
      .attack("attack_overhead", 25, 0, 3.2, 10, 0).hit(12, 2.9, 80, 1.4F)
      .attack("attack_thrust", 19, 0, 3.2, 10, 0).hit(8, 2.9, 70, 1.15F);
    add("hold_shieldbearer", Realm.HOLD, Rank.MOB, Movement.WALK, 0.75F, 2.3F, 42, 4.9, 0.2, 2)
      .moves("walk", 0.7, "", 1)
      .lasts(48, 30)
      .also("spawn")
      .attack("shield_bash", 22, 0, 3.23, 10, 0).hit(9, 2.93, 130, 1)
      .attack("attack_mace", 29, 0, 3.23, 10, 0).hit(15, 2.93, 80, 1.4F)
      .attack("attack_slash", 24, 0, 3.23, 10, 0).hit(12, 2.93, 130, 1);
    add("hold_hexer", Realm.HOLD, Rank.MOB, Movement.WALK, 0.8F, 2.4F, 22, 5.4, 0.21, 2)
      .moves("walk", 0.27, "", 1)
      .lasts(48, 30)
      .also("spawn")
      .attack("cast_bolt", 26, 0, 18, 10, 30).shoot(14, Spell.SPECTRAL_BLADE, 1, 0, 1)
      .attack("cast_ritual", 52, 4, 18, 5, 160).cast(41, Spell.KINGS_FALL, 1, 1.6F)
      .attack("teleport", 24, 0, 4, 8, 120).blink(12);
    add("horn_knight", Realm.HOLD, Rank.MINI_BOSS, Movement.WALK, 0.95F, 2.7F, 185, 8.2, 0.27, 6)
      .moves("walk", 0.95, "run", 2.92)
      .lasts(76, 44)
      .also("spawn")
      .attack("attack_sweep", 27, 0, 3.5, 10, 0).hit(13, 3.2, 170, 1)
      .attack("attack_backsweep", 26, 0, 3.5, 10, 0).hit(11, 3.2, 170, 1)
      .attack("attack_overhead", 31, 0, 3.5, 10, 0).hit(16, 3.2, 80, 1.4F)
      .attack("attack_thrust", 24, 0, 3.5, 10, 0).hit(11, 3.2, 70, 1.15F)
      .attack("attack_leap", 44, 4, 12, 7, 80).leap(11, 28).slam(28, 3.04, 1.4F)
      .attack("horn_blow", 60, 0, 30, 2, 900).horn(23)
      .enrages();
    add("fallen_king", Realm.HOLD, Rank.BOSS, Movement.WALK, 1.6F, 4, 350, 9.9, 0.27, 9)
      .moves("walk", 1.33, "", 1)
      .lasts(92, 60)
      .sleeps("throne", "entrance", 184)
      .attack("attack_cleave", 34, 0, 4.34, 10, 0).hit(17, 4.04, 130, 1)
      .attack("attack_backcleave", 32, 0, 4.34, 10, 0).hit(14, 4.04, 130, 1)
      .attack("attack_ground_split", 40, 0, 14, 8, 60).hit(22, 4.4, 70, 1.4F).shoot(23, Spell.BLADE_WAVE, 1, 0, 1)
      .attack("attack_impale", 32, 0, 4.34, 10, 0).hit(15, 4.04, 70, 1.15F)
      .attack("attack_kings_fall", 54, 5, 16, 7, 120).leap(11, 28).slam(28, 4.6, 1.7F)
      .attack("summon_guard", 56, 0, 24, 2, 700).summon(32, "hold_soldier", 2)
      .attack("attack_stomp", 30, 0, 4.34, 7, 40).slam(14, 3.84, 1.4F)
      .attack("attack_stomp", 30, 0, 16, 6, 140).slam(14, 4, 1).cast(18, Spell.KINGS_FALL, 3, 1.1F).whenEnraged()
      .enrages();
    add("bandit", Realm.HOLD, Rank.MOB, Movement.WALK, 0.6F, 2.05F, 24, 4.4, 0.25, 1)
      .bandit()
      .moves("walk", 1.1, "run", 2.86)
      .lasts(44, 30)
      .also("taunt")
      .attack("attack_slash", 19, 0, 3, 10, 0).hit(9, 2.7, 130, 1)
      .attack("attack_backslash", 20, 0, 3, 8, 0).hit(9, 2.7, 130, 1)
      .attack("attack_thrust", 18, 0, 3.1, 8, 0).hit(8, 2.8, 70, 1.15F);
    add("bandit_archer", Realm.HOLD, Rank.MOB, Movement.WALK, 0.6F, 2.1F, 18, 4.2, 0.25, 0)
      .bandit()
      .moves("walk", 1.1, "run", 2.77)
      .lasts(44, 30)
      .attack("attack_shoot", 34, 0, 22, 10, 26).arrows(22, 1, 0);
    add("bandit_brute", Realm.HOLD, Rank.MOB, Movement.WALK, 0.9F, 2.25F, 48, 6.6, 0.21, 3)
      .bandit()
      .moves("walk", 0.71, "", 1)
      .lasts(48, 30)
      .attack("attack_overhead", 31, 0, 3.3, 10, 0).hit(16, 3, 70, 1.4F)
      .attack("attack_sweep", 27, 0, 3.3, 10, 0).hit(13, 3, 170, 1)
      .attack("attack_kick", 20, 0, 2.6, 5, 60).slam(8, 2.6, 0.7F);
    add("bandit_chief", Realm.HOLD, Rank.MINI_BOSS, Movement.WALK, 0.75F, 2.4F, 165, 7.6, 0.27, 5)
      .bandit()
      .moves("walk", 1.06, "run", 2.69)
      .lasts(52, 40)
      .attack("attack_slash", 23, 0, 3.4, 10, 0).hit(11, 3.1, 150, 1)
      .attack("attack_backslash", 23, 0, 3.4, 10, 0).hit(10, 3.1, 150, 1)
      .attack("attack_overhead", 27, 0, 3.4, 10, 0).hit(14, 3.1, 80, 1.4F)
      .attack("attack_thrust", 21, 0, 3.6, 8, 0).hit(10, 3.4, 60, 1.15F)
      .attack("attack_leap_slam", 48, 4, 12, 7, 90).leap(12, 28).slam(28, 3.2, 1.4F)
      .attack("rally", 48, 0, 24, 3, 500).rally(10).summon(30, "bandit", 2);
    add("ember_imp", Realm.EMBER, Rank.MOB, Movement.FLY, 0.8F, 1.55F, 19, 4.6, 0.28, 3)
      .moves("fly", 1.6, "", 1)
      .lasts(32, 30)
      .attack("attack_claw", 16, 0, 2.92, 10, 0).hit(7, 2.62, 130, 1)
      .attack("cast_fireball", 24, 3, 16, 10, 30).shoot(14, Spell.EMBER_BOLT, 1, 0, 1);
    add("cinder_hound", Realm.EMBER, Rank.MOB, Movement.WALK, 0.9F, 1.7F, 27, 5.2, 0.34, 3)
      .sounds(Voice.BEAST)
      .moves("walk", 1.06, "run", 3.02)
      .lasts(40, 30)
      .attack("attack_bite", 18, 0, 3.02, 10, 0).hit(8, 2.73, 70, 1.15F)
      .attack("attack_pounce", 28, 4, 12, 7, 80).leap(9, 19).hit(19, 2.73, 130, 1.4F)
      .attack("howl", 52, 4, 20, 2, 400).rally(22);
    add("ash_zealot", Realm.EMBER, Rank.MOB, Movement.WALK, 0.85F, 2.25F, 37, 6.4, 0.23, 3)
      .moves("walk", 0.23, "", 1)
      .lasts(44, 30)
      .also("spawn")
      .attack("attack_flail", 26, 0, 3.25, 10, 0).hit(13, 2.95, 130, 1)
      .attack("attack_swing", 23, 0, 3.25, 10, 0).hit(11, 2.95, 130, 1)
      .attack("attack_spin", 34, 0, 3.25, 10, 0).hit(12, 2.95, 360, 0.7F).hit(18, 2.95, 360, 0.7F).hit(24, 2.95, 360, 0.7F)
      .attack("cast_embers", 28, 3, 14, 7, 80).shoot(16, Spell.EMBER_BOLT, 3, 14, 0.8F);
    add("forgemaster", Realm.EMBER, Rank.MINI_BOSS, Movement.WALK, 1.75F, 3.65F, 264, 10.3, 0.22, 7)
      .moves("walk", 1.6, "", 1)
      .lasts(76, 48)
      .also("spawn")
      .attack("attack_hammer_slam", 38, 0, 4.24, 7, 40).slam(20, 3.75, 1.4F)
      .attack("attack_sweep", 34, 0, 4.24, 10, 0).hit(16, 3.94, 170, 1)
      .attack("attack_furnace_blast", 52, 0, 9, 7, 120).breath(20, 40, 8, 60, 0.4F)
      .attack("attack_ember_toss", 30, 4, 20, 8, 70).shoot(16, Spell.EMBER_BOLT, 5, 12, 0.7F)
      .enrages();
    add("ashen_dragon", Realm.EMBER, Rank.BOSS, Movement.WALK, 3.2F, 4.2F, 506, 11.9, 0.27, 10)
      .sounds(Voice.DRAGON)
      .moves("walk", 1.02, "", 1)
      .lasts(84, 40)
      .sleeps("sleep", "entrance", 188)
      .attack("attack_bite", 26, 0, 5.07, 10, 0).hit(12, 4.77, 70, 1.15F)
      .attack("attack_claw", 30, 0, 5.07, 10, 0).hit(15, 4.77, 130, 1)
      .attack("attack_tail_sweep", 36, 0, 5.5, 8, 40).hit(19, 5.6, 360, 1.2F)
      .attack("attack_fire_breath", 64, 0, 11, 8, 120).breath(22, 54, 10, 55, 0.35F)
      .attack("attack_wing_gust", 40, 0, 8, 5, 140).roar(17).hit(17, 6, 170, 0.6F)
      .attack("roar", 60, 4, 24, 5, 260).cast(20, Spell.METEOR, 4, 1.1F).whenEnraged()
      .enrages();
    add("drowned_guard", Realm.TIDE, Rank.MOB, Movement.WALK, 0.7F, 2.3F, 40, 6.7, 0.25, 4)
      .moves("walk", 1.04, "run", 2.63)
      .lasts(44, 30)
      .also("spawn")
      .attack("attack_thrust", 20, 0, 3.21, 10, 0).hit(9, 2.91, 70, 1.15F)
      .attack("attack_sweep", 23, 0, 3.21, 10, 0).hit(11, 2.91, 170, 1)
      .attack("throw_trident", 28, 4, 18, 8, 60).shoot(14, Spell.WATER_ORB, 1, 0, 1.1F);
    add("abyssal_angler", Realm.TIDE, Rank.MOB, Movement.SWIM, 1.4F, 1.4F, 40, 8, 0.85, 4)
      .moves("swim", 1.6, "", 1)
      .lasts(40, 30)
      .attack("attack_bite", 20, 0, 3.09, 10, 0).hit(12, 2.79, 70, 1.15F)
      .attack("lure_flash", 36, 0, 8, 5, 200).curse(18, MobEffects.BLINDNESS, 7, 3);
    add("reef_crab", Realm.TIDE, Rank.MOB, Movement.WALK, 1.9F, 1.3F, 68, 7.4, 0.2, 4)
      .sounds(Voice.INSECT)
      .moves("walk", 1.6, "", 1)
      .lasts(36, 30)
      .attack("attack_snap", 20, 0, 3.25, 10, 0).hit(10, 2.95, 70, 1.15F)
      .attack("attack_slam", 28, 0, 3.25, 7, 40).slam(15, 2.8, 1.4F);
    add("tidebreaker", Realm.TIDE, Rank.MINI_BOSS, Movement.WALK, 2.5F, 3.4F, 275, 10.6, 0.26, 7)
      .moves("walk", 0.83, "", 1)
      .lasts(76, 48)
      .also("spawn")
      .attack("attack_anchor_slam", 34, 0, 4.43, 10, 0).hit(18, 4.13, 80, 1.4F)
      .attack("attack_anchor_sweep", 30, 0, 4.43, 10, 0).hit(15, 4.13, 170, 1)
      .attack("attack_claw_crush", 32, 0, 4.43, 10, 0).hit(18, 4.13, 80, 1.4F)
      .attack("attack_tidal_stomp", 36, 0, 14, 6, 140).slam(19, 4, 1.2F).cast(20, Spell.TIDAL_WAVE, 1, 0.9F)
      .enrages();
    add("drowned_queen", Realm.TIDE, Rank.BOSS, Movement.WALK, 2, 3.9F, 530, 12.7, 0.27, 11)
      .sounds(Voice.WRAITH)
      .moves("move", 1.6, "", 1)
      .lasts(84, 48)
      .sleeps("idle", "entrance", 176)
      .hides()
      .attack("attack_trident_thrust", 34, 0, 4.46, 10, 0).hit(17, 4.16, 70, 1.15F)
      .attack("attack_tentacle_slam", 44, 0, 14, 8, 80).slam(22, 4, 1.4F).cast(23, Spell.ABYSS_TENTACLE, 1, 0.7F)
      .attack("attack_tentacle_sweep", 40, 0, 4.46, 10, 0).hit(18, 4.16, 170, 0.7F).hit(24, 4.16, 170, 0.7F)
      .attack("cast_water_orb", 40, 4, 24, 8, 60).shoot(21, Spell.WATER_ORB, 5, 13, 0.8F)
      .attack("cast_maelstrom", 68, 0, 14, 5, 260).pull(18, 56, 13, 0.13).slam(58, 5, 1.8F)
      .enrages();
    add("frost_raider", Realm.FROST, Rank.MOB, Movement.WALK, 0.7F, 2.35F, 46, 7.6, 0.25, 5)
      .sounds(Voice.UNDEAD)
      .moves("walk", 1.01, "run", 2.62)
      .lasts(44, 30)
      .also("spawn")
      .attack("attack_slash", 21, 0, 3.24, 10, 0).hit(10, 2.94, 130, 1)
      .attack("attack_overhead", 25, 0, 3.24, 10, 0).hit(12, 2.94, 80, 1.4F)
      .attack("attack_frenzy", 32, 0, 3.24, 10, 0).hit(8, 2.94, 170, 0.7F).hit(20, 2.94, 170, 0.7F);
    add("rimefang", Realm.FROST, Rank.MOB, Movement.WALK, 0.9F, 1.7F, 37, 7.2, 0.34, 5)
      .sounds(Voice.BEAST)
      .moves("walk", 1.01, "run", 3.01)
      .lasts(40, 30)
      .attack("attack_bite", 18, 0, 3.02, 10, 0).hit(8, 2.73, 70, 1.15F)
      .attack("attack_pounce", 28, 4, 12, 7, 80).leap(9, 19).hit(19, 2.73, 130, 1.4F)
      .attack("howl", 56, 4, 20, 2, 400).rally(22)
      .attack("attack_frost_breath", 36, 1, 6, 7, 100).breath(14, 28, 6, 50, 0.35F);
    add("frost_wraith", Realm.FROST, Rank.MOB, Movement.WALK, 1, 2.7F, 37, 7.6, 0.28, 5)
      .moves("move", 1.6, "", 1)
      .lasts(36, 30)
      .also("spawn")
      .attack("attack_slash", 21, 0, 3.52, 10, 0).hit(10, 3.22, 130, 1)
      .attack("cast_frost", 28, 3, 16, 9, 50).shoot(16, Spell.ICE_LANCE, 1, 0, 1)
      .attack("attack_dash", 24, 3, 9, 7, 80).dash(6, 13, 0.7).hit(12, 2.6, 120, 1.1F);
    add("rime_colossus", Realm.FROST, Rank.MINI_BOSS, Movement.WALK, 1.75F, 3.6F, 384, 13, 0.21, 8)
      .sounds(Voice.BEAST)
      .moves("walk", 0.56, "", 1)
      .lasts(76, 52)
      .also("spawn")
      .attack("attack_double_slam", 40, 0, 4.22, 10, 0).hit(21, 3.92, 80, 1.4F)
      .attack("attack_leap_crush", 52, 4, 12, 7, 80).leap(11, 28).slam(28, 3.72, 1.4F)
      .attack("attack_punch", 30, 0, 4.22, 10, 0).hit(16, 3.92, 70, 1.15F)
      .attack("attack_shard_volley", 44, 4, 20, 8, 90).shoot(20, Spell.ICE_LANCE, 5, 11, 0.7F)
      .enrages();
    add("winter_king", Realm.FROST, Rank.BOSS, Movement.WALK, 2.2F, 5, 620, 14.1, 0.27, 12)
      .sounds(Voice.UNDEAD)
      .moves("walk", 1.19, "", 1)
      .lasts(88, 56)
      .sleeps("frozen", "entrance", 172)
      .attack("attack_claw_right", 30, 0, 5.03, 10, 0).hit(14, 4.73, 130, 1)
      .attack("attack_claw_left", 30, 0, 5.03, 10, 0).hit(14, 4.73, 130, 1)
      .attack("attack_double_slam", 38, 0, 5.03, 10, 0).hit(20, 4.73, 80, 1.4F)
      .attack("attack_antler_gore", 32, 0, 5.03, 10, 0).hit(16, 4.73, 70, 1.15F)
      .attack("attack_ice_breath", 60, 0, 10, 8, 120).breath(22, 50, 10, 55, 0.35F)
      .attack("howl_summon", 60, 0, 24, 2, 700).rally(24).summon(25, "rimefang", 2)
      .attack("attack_leap_crush", 52, 4, 12, 7, 80).leap(11, 28).slam(28, 4.49, 1.4F)
      .attack("attack_double_slam", 38, 0, 16, 5, 160).slam(20, 4.4, 1.3F).cast(21, Spell.ICE_TOMB, 2, 0.8F).whenEnraged()
      .enrages();
    add("briarling", Realm.BRIAR, Rank.MOB, Movement.WALK, 0.6F, 1.65F, 31, 6.8, 0.33, 6)
      .moves("walk", 0.93, "run", 2.02)
      .lasts(32, 30)
      .also("spawn")
      .attack("attack_stab", 16, 0, 2.88, 10, 0).hit(7, 2.58, 70, 1.15F)
      .attack("attack_leap", 20, 4, 12, 7, 80).leap(6, 14).hit(14, 2.58, 130, 1.4F);
    add("thornback", Realm.BRIAR, Rank.MOB, Movement.WALK, 1, 1.55F, 78, 9.4, 0.26, 6)
      .sounds(Voice.BEAST)
      .moves("walk", 0.73, "", 1)
      .lasts(40, 30)
      .attack("attack_gore", 20, 0, 3, 10, 0).hit(9, 2.7, 70, 1.15F)
      .attack("attack_thorn_burst", 32, 0, 7, 5, 120).shoot(16, Spell.THORN_BOLT, 8, 45, 0.7F);
    add("spore_shambler", Realm.BRIAR, Rank.MOB, Movement.WALK, 1.2F, 2.45F, 83, 9.4, 0.19, 6)
      .moves("walk", 1.6, "", 1)
      .lasts(44, 30)
      .also("spawn")
      .attack("attack_slam", 30, 0, 3.48, 10, 0).hit(16, 3.18, 80, 1.4F)
      .attack("attack_swipe", 24, 0, 3.48, 10, 0).hit(11, 3.18, 130, 1)
      .attack("attack_spore_cloud", 40, 0, 5, 5, 160).curse(19, MobEffects.POISON, 5, 6);
    add("elderwood_guardian", Realm.BRIAR, Rank.MINI_BOSS, Movement.WALK, 2.1F, 4.8F, 474, 14.3, 0.21, 9)
      .moves("walk", 0.73, "", 1)
      .lasts(80, 52)
      .attack("attack_double_slam", 40, 0, 4.9, 10, 0).hit(21, 4.6, 80, 1.4F)
      .attack("attack_swipe_right", 32, 0, 4.9, 10, 0).hit(15, 4.6, 130, 1)
      .attack("attack_swipe_left", 32, 0, 4.9, 10, 0).hit(15, 4.6, 130, 1)
      .attack("attack_root_eruption", 48, 3, 18, 7, 140).cast(22, Spell.ROOT_SNARE, 3, 0.8F)
      .attack("heal_bloom", 60, 0, 24, 2, 700).heal(18, 0.1F)
      .enrages();
    add("briar_queen", Realm.BRIAR, Rank.BOSS, Movement.WALK, 3.55F, 3.6F, 781, 15.5, 0.2, 13)
      .moves("move", 1.6, "", 1)
      .lasts(88, 52)
      .sleeps("bud", "entrance", 176)
      .attack("bloom_burst", 40, 0, 14, 6, 120).shoot(15, Spell.THORN_BOLT, 12, 30, 0.7F)
      .attack("attack_whip_right", 34, 0, 4.94, 10, 0).hit(18, 4.64, 130, 1)
      .attack("attack_whip_left", 34, 0, 4.94, 10, 0).hit(18, 4.64, 130, 1)
      .attack("attack_double_whip", 44, 0, 4.94, 7, 40).slam(24, 4.41, 1.4F)
      .attack("attack_flytrap", 32, 0, 4.94, 10, 0).hit(16, 4.64, 130, 0.7F).hit(18, 4.64, 130, 0.7F)
      .attack("cast_root_eruption", 48, 3, 20, 7, 140).cast(22, Spell.ROOT_SNARE, 4, 0.7F)
      .enrages();
    add("tomb_guard", Realm.SUN, Rank.MOB, Movement.WALK, 0.6F, 2.25F, 58, 9.4, 0.25, 6)
      .moves("walk", 0.71, "run", 2.43)
      .lasts(44, 30)
      .also("spawn")
      .attack("attack_slash", 21, 0, 3.15, 10, 0).hit(10, 2.85, 130, 1)
      .attack("attack_backslash", 22, 0, 3.15, 10, 0).hit(9, 2.85, 130, 1)
      .attack("attack_overhead", 25, 0, 3.15, 10, 0).hit(12, 2.85, 80, 1.4F);
    add("dune_scarab", Realm.SUN, Rank.MOB, Movement.WALK, 1.8F, 0.95F, 70, 9.4, 0.25, 6)
      .sounds(Voice.INSECT)
      .moves("walk", 1.6, "", 1)
      .lasts(34, 30)
      .attack("attack_horn", 20, 0, 3.05, 10, 0).hit(10, 2.75, 70, 1.15F);
    add("sand_wraith", Realm.SUN, Rank.MOB, Movement.WALK, 0.95F, 2.4F, 49, 9.4, 0.29, 6)
      .sounds(Voice.WRAITH)
      .moves("move", 1.6, "", 1)
      .lasts(36, 30)
      .attack("attack_slash", 19, 0, 3.36, 10, 0).hit(8, 3.06, 130, 1)
      .attack("attack_backslash", 19, 0, 3.36, 10, 0).hit(8, 3.06, 130, 1)
      .attack("attack_whirlwind", 36, 0, 3.36, 10, 0).hit(14, 3.06, 360, 0.7F).hit(20, 3.06, 360, 0.7F).hit(26, 3.06, 360, 0.7F)
      .attack("cast_sandblast", 28, 3, 16, 9, 50).shoot(16, Spell.SUN_DISC, 1, 0, 1);
    add("tomb_warden", Realm.SUN, Rank.MINI_BOSS, Movement.WALK, 1.1F, 3.75F, 410, 14.2, 0.26, 10)
      .moves("walk", 1.15, "", 1)
      .lasts(76, 48)
      .sleeps("statue", "awaken", 48)
      .attack("attack_axe_sweep", 30, 0, 4.03, 10, 0).hit(15, 3.73, 170, 1)
      .attack("attack_axe_return", 28, 0, 4.03, 10, 0).hit(12, 3.73, 130, 1)
      .attack("attack_axe_slam", 34, 0, 4.03, 10, 0).hit(18, 3.73, 80, 1.4F)
      .attack("attack_leap", 46, 4, 12, 7, 80).leap(11, 28).slam(28, 3.54, 1.4F)
      .attack("summon_guards", 48, 0, 24, 2, 600).summon(32, "tomb_guard", 2)
      .enrages();
    add("sun_tyrant", Realm.SUN, Rank.BOSS, Movement.WALK, 1.6F, 4.4F, 800, 16.9, 0.27, 14)
      .moves("walk", 1.18, "", 1)
      .lasts(92, 56)
      .sleeps("statue", "entrance", 184)
      .attack("attack_khopesh", 30, 0, 4.52, 10, 0).hit(14, 4.22, 130, 1)
      .attack("attack_khopesh_return", 28, 0, 4.52, 10, 0).hit(12, 4.22, 130, 1)
      .attack("attack_four_hand_slam", 42, 0, 4.52, 7, 40).slam(22, 4.01, 1.4F)
      .attack("cast_sunbeam", 68, 4, 24, 6, 180).cast(24, Spell.SUNBEAM, 3, 0.6F)
      .attack("attack_sun_disc", 34, 4, 24, 8, 60).shoot(16, Spell.SUN_DISC, 3, 16, 0.9F)
      .attack("cast_solar_flare", 60, 0, 8, 6, 160).slam(26, 6.5, 1.3F).curse(27, ModEffects.BURNING_CURSE, 8, 5)
      .attack("summon_guards", 52, 0, 24, 2, 700).summon(32, "tomb_guard", 2)
      .enrages();
    add("harpy", Realm.STORM, Rank.MOB, Movement.FLY, 1.3F, 2.3F, 51, 9.8, 0.3, 7)
      .moves("fly", 1.6, "", 1)
      .lasts(36, 30)
      .attack("attack_talon", 20, 0, 3.45, 10, 0).hit(10, 3.15, 130, 1)
      .attack("attack_dive", 26, 3, 12, 9, 60).dash(8, 16, 0.75).hit(16, 2.6, 160, 1.4F)
      .attack("screech", 32, 0, 8, 4, 200).curse(14, MobEffects.WEAKNESS, 8, 5);
    add("storm_gargoyle", Realm.STORM, Rank.MOB, Movement.WALK, 1.1F, 1.95F, 90, 11.3, 0.24, 7)
      .sounds(Voice.BEAST)
      .moves("walk", 0.77, "", 1)
      .lasts(40, 30)
      .sleeps("perched", "awaken", 38)
      .attack("attack_claw", 22, 0, 3.22, 10, 0).hit(10, 2.92, 130, 1)
      .attack("attack_dive_slam", 40, 4, 12, 7, 80).leap(11, 28).slam(28, 2.77, 1.4F)
      .attack("screech", 36, 0, 8, 4, 200).curse(14, MobEffects.WEAKNESS, 8, 5);
    add("stormling", Realm.STORM, Rank.MOB, Movement.WALK, 1.05F, 1.75F, 45, 10.3, 0.28, 7)
      .moves("move", 1.6, "", 1)
      .lasts(32, 30)
      .attack("attack_zap", 26, 0, 16, 10, 40).shoot(14, Spell.LIGHTNING_SPEAR, 1, 0, 1)
      .attack("attack_burst", 36, 0, 4, 8, 90).slam(20, 3.4, 1.3F);
    add("storm_valkyrie", Realm.STORM, Rank.MINI_BOSS, Movement.WALK, 0.95F, 2.9F, 410, 15.4, 0.31, 11)
      .sounds(Voice.UNDEAD)
      .moves("walk", 1.22, "", 1)
      .lasts(72, 44)
      .attack("attack_lance", 23, 0, 3.58, 10, 0).hit(10, 3.29, 70, 1.15F)
      .attack("attack_lance_sweep", 26, 0, 3.58, 10, 0).hit(12, 3.29, 170, 1)
      .attack("attack_charge", 40, 4, 14, 9, 80).dash(16, 29, 0.85).hit(20, 3.4, 100, 1.4F).hit(28, 3.4, 100, 0.8F)
      .attack("shield_bash", 22, 0, 3.58, 10, 0).hit(10, 3.29, 130, 1)
      .attack("call_lightning", 44, 3, 20, 6, 160).cast(32, Spell.THUNDER_STRIKE, 4, 1)
      .enrages();
    add("storm_gryphon", Realm.STORM, Rank.BOSS, Movement.WALK, 2.4F, 3.5F, 890, 18.3, 0.27, 15)
      .sounds(Voice.GRYPHON)
      .moves("walk", 1.63, "run", 5.32)
      .lasts(56, 38)
      .sleeps("idle", "entrance", 192)
      .hides()
      .attack("attack_peck", 22, 0, 4.43, 10, 0).hit(11, 4.13, 70, 1.15F)
      .attack("attack_claw", 28, 0, 4.43, 10, 0).hit(14, 4.13, 130, 1)
      .attack("attack_wing_gust", 38, 0, 8, 5, 140).roar(17).hit(17, 6, 170, 0.6F)
      .attack("cast_lightning_storm", 64, 0, 24, 5, 220).cast(24, Spell.THUNDER_STRIKE, 5, 0.9F).slam(52, 5, 1.2F)
      .attack("attack_dive", 40, 5, 16, 8, 100).leap(6, 25).slam(25, 4.2, 1.6F)
      .enrages();
    add("voidling", Realm.VOID, Rank.MOB, Movement.WALK, 0.65F, 1.35F, 42, 10.1, 0.29, 8)
      .moves("walk", 1.6, "", 1)
      .lasts(28, 30)
      .attack("attack_leap", 22, 4, 12, 7, 80).leap(7, 15).hit(15, 2.47, 130, 1.4F)
      .attack("attack_gaze", 32, 0, 14, 8, 70).shoot(16, Spell.VOID_ORB, 1, 0, 1);
    add("rift_stalker", Realm.VOID, Rank.MOB, Movement.WALK, 0.6F, 2.75F, 77, 13.4, 0.33, 8)
      .moves("walk", 1.33, "run", 4.9)
      .lasts(40, 30)
      .attack("attack_slash_right", 18, 0, 3.38, 10, 0).hit(8, 3.08, 130, 1)
      .attack("attack_slash_left", 18, 0, 3.38, 10, 0).hit(8, 3.08, 130, 1)
      .attack("attack_cross_slash", 24, 0, 3.38, 10, 0).hit(12, 3.08, 130, 1)
      .attack("teleport", 20, 3, 16, 8, 90).blink(10);
    add("hollow_acolyte", Realm.VOID, Rank.MOB, Movement.WALK, 0.75F, 2.65F, 63, 12.9, 0.2, 8)
      .moves("move", 1.6, "", 1)
      .lasts(36, 30)
      .attack("cast_void_orb", 28, 0, 18, 10, 40).shoot(16, Spell.VOID_ORB, 1, 0, 1)
      .attack("cast_rift", 44, 3, 20, 3, 400).summon(34, "voidling", 2);
    add("crown_devourer", Realm.VOID, Rank.MINI_BOSS, Movement.WALK, 1.8F, 3.15F, 550, 18.3, 0.26, 11)
      .moves("walk", 1.01, "", 1)
      .lasts(56, 40)
      .attack("attack_bite", 26, 0, 4.04, 10, 0).hit(12, 3.74, 70, 1.15F)
      .attack("attack_leap_crush", 36, 4, 12, 7, 80).leap(9, 19).hit(19, 3.74, 80, 1.4F)
      .attack("attack_double_smash", 38, 0, 4.04, 7, 40).slam(20, 3.55, 1.4F)
      .attack("attack_tongue_grab", 36, 4, 11, 8, 100).pull(14, 27, 11, 0.22).hit(28, 4, 100, 1.5F)
      .attack("devour", 56, 0, 9, 4, 260).pull(16, 46, 9, 0.12).heal(47, 0.04F).hit(48, 4, 160, 1.6F)
      .enrages();
    add("hollow_sovereign", Realm.VOID, Rank.BOSS, Movement.WALK, 2.4F, 5.4F, 1000, 20.7, 0.26, 16)
      .moves("move", 1.6, "", 1)
      .lasts(100, 56)
      .sleeps("idle", "entrance", 196)
      .hides()
      .attack("attack_crownsplitter", 32, 0, 5.29, 10, 0).hit(16, 4.99, 130, 1)
      .attack("attack_crownsplitter_return", 30, 0, 5.29, 10, 0).hit(13, 4.99, 130, 1)
      .attack("attack_execution", 42, 0, 5.29, 10, 0).hit(23, 4.99, 80, 1.4F)
      .attack("attack_impale", 30, 0, 5.29, 10, 0).hit(14, 4.99, 70, 1.15F)
      .attack("attack_hand_slam", 44, 0, 5.29, 7, 40).slam(22, 4.74, 1.4F)
      .attack("attack_hand_clap", 38, 0, 5.29, 10, 0).hit(19, 4.99, 170, 1)
      .attack("cast_void_beam", 68, 3, 16, 7, 160).breath(24, 54, 14, 26, 0.4F)
      .attack("cast_crown_storm", 72, 0, 20, 6, 220).shoot(28, Spell.VOID_ORB, 8, 45, 0.7F).shoot(56, Spell.VOID_ORB, 8, 45, 0.7F)
      .attack("teleport", 28, 5, 24, 7, 120).blink(14)
      .attack("open_rift", 56, 0, 24, 2, 700).summon(32, "voidling", 3)
      .attack("attack_hand_slam", 44, 0, 18, 6, 180).slam(21, 4.6, 1.4F).cast(22, Spell.VOID_HAND, 2, 0.6F).whenEnraged()
      .enrages();

    add("first_king", Realm.VOID, Rank.BOSS, Movement.WALK, 1.9F, 4.9F, 1600, 23, 0.29, 18)
      .sounds(Voice.UNDEAD)
      .moves("walk", 1.71, "", 1)
      .lasts(120, 60)
      .sleeps("throne", "entrance", 188)
      .also("call_realm")
      .attack("attack_cleave", 32, 0, 5, 10, 0).hit(16, 4.9, 140, 1)
      .attack("attack_backcleave", 30, 0, 5, 10, 0).hit(13, 4.9, 140, 1)
      .attack("attack_impale", 32, 0, 5.4, 9, 0).hit(15, 5.4, 60, 1.2F)
      .attack("attack_judgement", 42, 0, 16, 8, 70).slam(22, 4.4, 1.5F).shoot(23, Spell.BLADE_WAVE, 3, 26, 0.8F)
      .attack("attack_whirl", 44, 0, 5, 8, 90).hit(18, 5.2, 360, 0.9F).hit(24, 5.2, 360, 0.9F)
      .attack("attack_kings_fall", 54, 6, 26, 9, 100).leap(11, 28).slam(28, 5.4, 1.8F)
      .attack("cast_crownfire", 48, 5, 40, 8, 110).king(26, FirstKing::crownfire)
      .attack("summon_echoes", 56, 0, 40, 5, 600).king(32, king -> king.echoes(3)).whenEnraged()
      .enrages();

    enrage("horn_knight", "horn_blow", 60, 23);
    enrage("fallen_king", "phase_two", 60, 14);
    enrage("forgemaster", "roar", 44, 14);
    enrage("ashen_dragon", "roar", 60, 20);
    enrage("tidebreaker", "roar", 48, 14);
    enrage("drowned_queen", "phase_two", 60, 20);
    enrage("rime_colossus", "roar", 48, 14);
    enrage("winter_king", "phase_two", 60, 14);
    enrage("elderwood_guardian", "roar", 48, 14);
    enrage("briar_queen", "phase_two", 64, 26);
    enrage("tomb_warden", "roar", 44, 14);
    enrage("sun_tyrant", "phase_two", 60, 14);
    enrage("storm_valkyrie", "call_lightning", 44, 32);
    enrage("storm_gryphon", "roar", 56, 20);
    enrage("crown_devourer", "roar", 48, 16);
    enrage("hollow_sovereign", "phase_two", 68, 14);
    enrage("first_king", "phase_two", 64, 14);
  }

  public static MobKind get(String id) {
    return ALL.get(id);
  }

  public static Collection<MobKind> all() {
    return ALL.values();
  }

  private static MobKind add(
    String id,
    Realm realm,
    Rank rank,
    Movement movement,
    float width,
    float height,
    double health,
    double damage,
    double speed,
    double armor
  ) {
    MobKind kind = new MobKind(
      id,
      realm,
      rank,
      movement,
      width,
      height,
      health,
      damage,
      speed,
      armor
    );
    ALL.put(id, kind);
    return kind;
  }

  private static void enrage(
    String id,
    String animation,
    int length,
    int roar
  ) {
    ENRAGE.put(
      id,
      new Attack(
        animation,
        length,
        0,
        0,
        0,
        0,
        true,
        List.of(
          new Attack.Step(roar, roar, 1, mob -> MobActions.roar(mob, 1.6))
        )
      )
    );
  }

  private MobKinds() {}
}
