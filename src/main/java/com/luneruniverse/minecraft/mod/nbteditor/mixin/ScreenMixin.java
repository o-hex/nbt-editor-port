package com.luneruniverse.minecraft.mod.nbteditor.mixin;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.luneruniverse.minecraft.mod.nbteditor.screens.ImportScreen;
import com.luneruniverse.minecraft.mod.nbteditor.screens.widgets.CreativeTabWidget;

import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;

@Mixin(Screen.class)
public class ScreenMixin {
	@Inject(method = "clearChildren", at = @At("RETURN"))
	private void clearChildren(CallbackInfo info) {
		CreativeTabWidget.addCreativeTabs((Screen) (Object) this);
	}

	// 1.21.11: init(int width, int height) - no MinecraftClient parameter
	// Changed from INVOKE target to RETURN since Screen.init() call was removed in 1.21.11
	@Inject(method = "init(II)V", at = @At("RETURN"))
	private void init(int width, int height, CallbackInfo info) {
		CreativeTabWidget.addCreativeTabs((Screen) (Object) this);
	}

	@Inject(method = "onFilesDropped", at = @At("HEAD"))
	private void onFilesDropped(List<Path> paths, CallbackInfo info) {
		Screen source = (Screen) (Object) this;
		if (source instanceof HandledScreen || source instanceof GameMenuScreen)
			ImportScreen.importFiles(paths, Optional.empty());
	}
}
