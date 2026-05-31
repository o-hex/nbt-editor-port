package com.luneruniverse.minecraft.mod.nbteditor.multiversion.mixin.toggled;

import org.spongepowered.asm.mixin.Mixin;

import net.minecraft.client.gui.screen.Screen;

// 1.21.11: setTooltip method no longer exists in Screen class
// Tooltip handling has been refactored in 1.21.11
@Mixin(Screen.class)
public class ScreenMixin {
	// No injections available in 1.21.11
}
