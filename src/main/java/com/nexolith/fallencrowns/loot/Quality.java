package com.nexolith.fallencrowns.loot;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/** How good a find is: how many bonuses it has and how strong they are. */
public enum Quality implements StringRepresentable {
  UNCOMMON(0x7BD66B, 1, 1.0F, 0),
  RARE(0x5AA6FF, 2, 1.2F, 1),
  EPIC(0xC77BFF, 3, 1.45F, 2),
  LEGENDARY(0xFFB43C, 4, 1.75F, 5),
  MYTHIC(0xFF5548, 5, 2.15F, 12);

  /** Where a find comes from, and the odds from nothing to legendary. */
  public enum Source {
    MOB(50, 32, 14, 3.5F, 0.5F),
    CHEST(35, 36, 20, 7.5F, 1.5F),
    TREASURE(0, 40, 38, 17, 5),
    BOSS(0, 0, 50, 38, 12);

    private final float[] odds;

    Source(float... odds) {
      this.odds = odds;
    }
  }

  /** How much more likely the better ones are in every new age. */
  private static final float LUCK_PER_AGE = 0.25F;

  public static final Codec<Quality> CODEC = StringRepresentable.fromEnum(
    Quality::values
  );
  public static final StreamCodec<ByteBuf, Quality> STREAM_CODEC =
    ByteBufCodecs.VAR_INT.map(i -> values()[i], Quality::ordinal);

  public final String id = name().toLowerCase(Locale.ROOT);
  public final int color;
  public final int bonuses;
  final float strength;

  /** Awakening dust you get back at a forge. */
  public final int dust;

  Quality(int color, int bonuses, float strength, int dust) {
    this.color = color;
    this.bonuses = bonuses;
    this.strength = strength;
    this.dust = dust;
  }

  /**
   * Null means it stays a plain one. Fortune makes the better ones likelier, and
   * so does the age of the world. Mythic ones only exist from the second age on.
   */
  @Nullable
  static Quality roll(
    RandomSource random,
    Source source,
    float fortune,
    int age
  ) {
    float[] odds = Arrays.copyOf(source.odds, values().length + 1);
    odds[MYTHIC.ordinal() + 1] = odds[LEGENDARY.ordinal() + 1] * age * 0.25F;
    float sum = 0;
    for (int i = 0; i < odds.length; i++) {
      odds[i] *= 1 + (fortune + age * LUCK_PER_AGE) * i;
      sum += odds[i];
    }
    float at = random.nextFloat() * sum;
    for (int i = 0; i < odds.length; i++) {
      at -= odds[i];
      if (at < 0) return i == 0 ? null : values()[i - 1];
    }
    return null;
  }

  /** Awakening dust for new bonuses at an altar. */
  public int rerollPrice() {
    return bonuses;
  }

  public boolean isBest() {
    return this == MYTHIC;
  }

  /** What an altar wants for the next better quality. */
  public String upgradeItem() {
    return this == LEGENDARY ? "crownlight" : "crown_shard";
  }

  public int upgradePrice() {
    return this == LEGENDARY ? 3 : 1 << ordinal();
  }

  public MutableComponent title() {
    return Component.translatable("quality.fallencrowns." + id).withColor(
      color
    );
  }

  @Override
  public String getSerializedName() {
    return id;
  }
}
