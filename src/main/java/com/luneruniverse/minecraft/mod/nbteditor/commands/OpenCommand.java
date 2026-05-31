package com.luneruniverse.minecraft.mod.nbteditor.commands;

import com.luneruniverse.minecraft.mod.nbteditor.containers.ContainerIO;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.TextInst;
import com.luneruniverse.minecraft.mod.nbteditor.multiversion.commands.FabricClientCommandSource;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReference;
import com.luneruniverse.minecraft.mod.nbteditor.nbtreferences.NBTReferenceFilter;
import com.luneruniverse.minecraft.mod.nbteditor.screens.containers.ContainerScreen;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

public class OpenCommand extends ClientCommand {
	
	public static final OpenCommand INSTANCE = new OpenCommand();
	
	public static final NBTReferenceFilter CONTAINER_FILTER = NBTReferenceFilter.create(
			ref -> ContainerIO.isContainer(ref.getLocalNBT()),
			TextInst.translatable("nbteditor.no_ref.container"),
			TextInst.translatable("nbteditor.no_hand.no_item.container"));
	
	private OpenCommand() {
		
	}
	
	@Override
	public String getName() {
		return "open";
	}
	
	@Override
	public String getExtremeAlias() {
		return "o";
	}
	
	@Override
	public void register(LiteralArgumentBuilder<FabricClientCommandSource> builder, String path) {
		builder.executes(context -> {
			NBTReference.getReference(CONTAINER_FILTER, false, ContainerScreen::show);
			return Command.SINGLE_SUCCESS;
		});
	}
	
}
