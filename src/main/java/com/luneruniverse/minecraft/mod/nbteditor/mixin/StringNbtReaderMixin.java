package com.luneruniverse.minecraft.mod.nbteditor.mixin;

import org.spongepowered.asm.mixin.Mixin;

import net.minecraft.nbt.StringNbtReader;

// 1.21.11: StringNbtReader now uses PackratParser internally
// The parsePrimitive method no longer exists - NBT parsing is completely refactored
// Special numbers feature (NaN, Infinity) is not available in this version
@Mixin(StringNbtReader.class)
public class StringNbtReaderMixin {
	// No injections available in 1.21.11 - the parsing architecture changed
}
