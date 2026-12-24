package com.nexolith.fallencrowns.client.screen;

import net.minecraft.util.FormattedCharSequence;

/** For words that appear letter by letter. */
final class Typed {

  static FormattedCharSequence first(FormattedCharSequence line, int letters) {
    return sink -> {
      int[] left = { letters };
      line.accept(
        (index, style, letter) ->
          left[0]-- > 0 && sink.accept(index, style, letter)
      );
      return true;
    };
  }

  static int length(FormattedCharSequence line) {
    int[] length = { 0 };
    line.accept((index, style, letter) -> {
      length[0]++;
      return true;
    });
    return length[0];
  }

  private Typed() {}
}
