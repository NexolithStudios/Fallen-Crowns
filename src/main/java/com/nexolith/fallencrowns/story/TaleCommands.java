package com.nexolith.fallencrowns.story;

import com.nexolith.fallencrowns.FallenCrowns;
import net.minecraft.commands.Commands;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * To test the story without all the walking. /fallencrowns story next does what
 * the followed tale asks for, /fallencrowns story reset starts a new journal.
 */
@EventBusSubscriber(modid = FallenCrowns.MOD_ID)
final class TaleCommands {

  @SubscribeEvent
  static void onCommands(RegisterCommandsEvent event) {
    event.getDispatcher().register(
      Commands.literal(FallenCrowns.MOD_ID)
        .requires(source -> source.hasPermission(2))
        .then(
          Commands.literal("story")
            .then(
              Commands.literal("next").executes(context ->
                Tales.skip(context.getSource().getPlayerOrException())
              )
            )
            .then(
              Commands.literal("reset").executes(context ->
                Tales.reset(context.getSource().getPlayerOrException())
              )
            )
        )
    );
  }

  private TaleCommands() {}
}
