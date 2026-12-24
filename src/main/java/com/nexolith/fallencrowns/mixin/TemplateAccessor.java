package com.nexolith.fallencrowns.mixin;

import java.util.List;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets us read which creatures belong into a castle. */
@Mixin(StructureTemplate.class)
public interface TemplateAccessor {
  @Accessor("entityInfoList")
  List<StructureTemplate.StructureEntityInfo> entities();
}
